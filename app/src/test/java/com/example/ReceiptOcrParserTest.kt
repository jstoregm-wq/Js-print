package com.example

import com.example.data.local.TransactionEntity
import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils
import com.example.data.preferences.AppSettings
import com.example.ocr.ReceiptOcrParser
import com.example.printer.EscPosReceiptFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptOcrParserTest {

  @Test
  fun `token listrik ocr parses meter, idpel, rounded nominal, and omits missing kwh`() {
    val sampleOcr =
      """
      STRUK PLN PRABAYAR
      No. Meter : 14201234567
      IDPEL : 538210123456
      Nama : BUDI SANTOSO
      Tarif/Daya : R1/900 VA
      Nominal : Rp 52.500
      Token : 1234-5678-9012-3456-7890
      """
        .trimIndent()

    val parsed = ReceiptOcrParser.parseOcrText(sampleOcr)

    assertEquals(ReceiptCategory.TOKEN_LISTRIK, parsed.category)
    assertEquals("14201234567", parsed.meterNumber)
    assertEquals("538210123456", parsed.customerId)
    assertEquals("BUDI SANTOSO", parsed.customerName)
    assertEquals("R1/900 VA", parsed.tariffPower)
    assertEquals("1234 5678 9012 3456 7890", parsed.tokenNumber)
    assertEquals(50_000L, parsed.roundedNominalOrBayar)
    assertEquals("", parsed.kwhAmount)
  }

  @Test
  fun `token listrik nominal rounds accurately to standard tiers`() {
    assertEquals(20_000L, TokenNominalUtils.roundToTokenNominal(22_500L))
    assertEquals(50_000L, TokenNominalUtils.roundToTokenNominal(49_500L))
    assertEquals(100_000L, TokenNominalUtils.roundToTokenNominal(103_000L))
    assertEquals(200_000L, TokenNominalUtils.roundToTokenNominal(202_500L))
    assertEquals(500_000L, TokenNominalUtils.roundToTokenNominal(505_000L))
    assertEquals(1_000_000L, TokenNominalUtils.roundToTokenNominal(1_003_000L))
  }

  @Test
  fun `token listrik ocr extracts kwh when present in image`() {
    val sampleOcr =
      """
      TOKEN LISTRIK PLN
      No Meter: 32109876543
      Nama: SITI AMINAH
      Tarif/Daya: R1M/900 VA
      Jml kWh: 33,4 kWh
      Harga: Rp 51.000
      1111 2222 3333 4444 5555
      """
        .trimIndent()

    val parsed = ReceiptOcrParser.parseOcrText(sampleOcr)
    assertEquals("33,4", parsed.kwhAmount)
    assertEquals(50_000L, parsed.roundedNominalOrBayar)
    assertEquals("1111 2222 3333 4444 5555", parsed.tokenNumber)
  }

  @Test
  fun `pdam and indihome categories are detected accurately`() {
    val pdam =
      ReceiptOcrParser.parseOcrText(
        "TAGIHAN PDAM TIRTA\nNo. Pelanggan: 88123456\nNama: ANDI\nRp Tagihan: 78.500",
      )
    assertEquals(ReceiptCategory.PDAM, pdam.category)
    assertEquals(78_500L, pdam.roundedNominalOrBayar)

    val indihome =
      ReceiptOcrParser.parseOcrText(
        "PEMBAYARAN INDIHOME TELKOM\nID Pelanggan: 122819901234\nNama: RINA\nTagihan: Rp 315.000",
      )
    assertEquals(ReceiptCategory.INDIHOME, indihome.category)
    assertEquals(315_000L, indihome.roundedNominalOrBayar)
  }

  @Test
  fun `esc pos bytes use double width height for token and omit kwh label when empty`() {
    val tx =
      TransactionEntity(
        invoiceNo = "JSP-261209-001",
        categoryName = ReceiptCategory.TOKEN_LISTRIK.name,
        productTitle = "Token PLN 50.000",
        customerId = "538210123456",
        meterNumber = "14201234567",
        customerName = "BUDI",
        tariffPower = "R1/900 VA",
        tokenNumber = "1234 5678 9012 3456 7890",
        kwhAmount = "",
        baseAmount = 50_000L,
        adminFee = 2_500L,
        totalAmount = 52_500L,
      )
    val bytes = EscPosReceiptFormatter.buildEscPosBytes(tx, AppSettings(paperWidthMm = 80))
    val text = String(bytes, Charsets.ISO_8859_1)

    assertTrue(text.contains("1234 5678 9012 3456 7890"))
    assertTrue(text.contains("Rp 50.000"))
    assertTrue(text.contains("BUDI"))
    assertTrue(text.contains("14201234567"))
    assertTrue(text.contains("538210123456"))
    assertTrue(text.contains("R1/900 VA"))
    assertFalse(text.contains("Jml kWh"))
    // Verify GS ! 0x11 command (0x1D, 0x21, 0x11) is present for double width & height
    val hasDoubleCommand =
      (0 until bytes.size - 2).any { i ->
        bytes[i] == 0x1D.toByte() && bytes[i + 1] == 0x21.toByte() && bytes[i + 2] == 0x11.toByte()
      }
    assertTrue(hasDoubleCommand)
  }
}
