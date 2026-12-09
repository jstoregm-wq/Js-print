package com.example.printer

import com.example.data.local.TransactionEntity
import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils
import com.example.data.preferences.AppSettings
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object EscPosReceiptFormatter {

  private val ESC_INIT = byteArrayOf(0x1B, 0x40)
  private val ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
  private val ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
  private val BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
  private val BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
  private val SIZE_NORMAL = byteArrayOf(0x1D, 0x21, 0x00)
  private val SIZE_DOUBLE_HEIGHT = byteArrayOf(0x1D, 0x21, 0x01)
  private val SIZE_DOUBLE_BOTH = byteArrayOf(0x1D, 0x21, 0x11)
  private val LF = byteArrayOf(0x0A)
  private val charset: Charset = Charsets.ISO_8859_1

  fun buildEscPosBytes(transaction: TransactionEntity, settings: AppSettings): ByteArray {
    val charsPerLine = if (settings.paperWidthMm >= 80) 48 else 32
    val out = ByteArrayOutputStream()

    fun writeBytes(bytes: ByteArray) = out.write(bytes)
    fun writeLine(text: String = "") {
      out.write(sanitizeAscii(text).toByteArray(charset))
      out.write(LF)
    }

    fun writeKeyValue(label: String, value: String) {
      val labelWidth = if (charsPerLine >= 48) 14 else 11
      val paddedLabel = label.take(labelWidth).padEnd(labelWidth, ' ')
      val prefix = "$paddedLabel: "
      val maxValWidth = (charsPerLine - prefix.length).coerceAtLeast(8)
      val cleanVal = value.trim().ifEmpty { "-" }
      if (cleanVal.length <= maxValWidth) {
        writeLine(prefix + cleanVal)
      } else {
        val chunks = cleanVal.chunked(maxValWidth)
        chunks.forEachIndexed { index, part ->
          if (index == 0) {
            writeLine(prefix + part)
          } else {
            writeLine(" ".repeat(prefix.length) + part)
          }
        }
      }
    }

    fun separator(char: Char = '-') {
      writeLine(char.toString().repeat(charsPerLine))
    }

    writeBytes(ESC_INIT)

    // Store Header
    writeBytes(ALIGN_CENTER)
    writeBytes(BOLD_ON)
    writeBytes(SIZE_DOUBLE_HEIGHT)
    writeLine(settings.storeName.ifEmpty { "JSPRINT PPOB" })
    writeBytes(SIZE_NORMAL)
    writeBytes(BOLD_OFF)
    if (settings.storeAddress.isNotBlank()) {
      settings.storeAddress.lines().forEach { writeLine(it.trim()) }
    }
    if (settings.storePhone.isNotBlank()) {
      writeLine("Telp: ${settings.storePhone}")
    }
    separator('=')

    // Receipt Title
    writeBytes(BOLD_ON)
    writeLine(transaction.category.receiptTitle)
    writeBytes(BOLD_OFF)
    writeBytes(ALIGN_LEFT)

    val dateStr =
      SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("in", "ID")).format(Date(transaction.createdAt))
    writeKeyValue("Tanggal", dateStr)
    writeKeyValue("No. Ref", transaction.invoiceNo)
    separator('-')

    if (transaction.category == ReceiptCategory.TOKEN_LISTRIK) {
      val formattedToken = TokenNominalUtils.formatToken20Digits(transaction.tokenNumber)
      val displayToken = formattedToken.ifEmpty { "---- ---- ---- ---- ----" }

      // Nomor Token 20 digit: dipisah per 4 digit dengan spasi, font double width & double height
      writeBytes(ALIGN_CENTER)
      writeLine("TOKEN LISTRIK")
      writeBytes(BOLD_ON)
      writeBytes(SIZE_DOUBLE_BOTH)
      if (charsPerLine >= 48) {
        // 80mm fits 24 double-width chars on one line
        writeLine(displayToken)
      } else {
        // 58mm holds 16 double-width chars/line: split cleanly between 3rd & 4th group
        val groups = displayToken.split(" ")
        if (groups.size > 3) {
          writeLine(groups.take(3).joinToString(" "))
          writeLine(groups.drop(3).joinToString(" "))
        } else {
          writeLine(displayToken)
        }
      }
      writeBytes(SIZE_NORMAL)
      writeBytes(BOLD_OFF)
      writeBytes(ALIGN_LEFT)
      separator('-')

      // Required exact order below token:
      // 1. Nominal token (rounded)
      writeKeyValue("Nominal", TokenNominalUtils.formatRupiah(transaction.baseAmount))
      // 2. Nama pelanggan
      writeKeyValue("Nama", transaction.customerName)
      // 3. Nomor meter
      writeKeyValue("No. Meter", transaction.meterNumber)
      // 4. ID Pelanggan
      writeKeyValue("ID Pel", transaction.customerId)
      // 5. Tarif / Daya
      writeKeyValue("Tarif/Daya", transaction.tariffPower)
      // 6. Jumlah kWh (jika ada dari gambar tampilkan, jika tidak ada baris dikosongkan saja)
      val kwhText = formatKwhDisplay(transaction.kwhAmount)
      if (kwhText.isNotBlank()) {
        writeKeyValue("Jml kWh", kwhText)
      } else {
        writeLine("")
      }

      if (settings.showAdminOnTokenReceipt) {
        separator('-')
        writeKeyValue("Admin", TokenNominalUtils.formatRupiah(transaction.adminFee))
        writeBytes(BOLD_ON)
        writeKeyValue("Total Bayar", TokenNominalUtils.formatRupiah(transaction.totalAmount))
        writeBytes(BOLD_OFF)
      }
    } else {
      // Tagihan & PPOB layout
      if (transaction.productTitle.isNotBlank() && transaction.category == ReceiptCategory.PPOB) {
        writeKeyValue("Produk", transaction.productTitle)
      }
      writeKeyValue("ID Pel", transaction.customerId)
      if (transaction.meterNumber.isNotBlank()) {
        writeKeyValue("No. Meter", transaction.meterNumber)
      }
      writeKeyValue("Nama", transaction.customerName)
      if (transaction.tariffPower.isNotBlank()) {
        writeKeyValue("Tarif/Daya", transaction.tariffPower)
      }
      if (transaction.billingPeriod.isNotBlank()) {
        writeKeyValue("Periode", transaction.billingPeriod)
      }
      if (transaction.standMeter.isNotBlank()) {
        writeKeyValue("Stand Mtr", transaction.standMeter)
      }
      if (transaction.notes.isNotBlank()) {
        writeKeyValue("Ket", transaction.notes)
      }
      separator('-')
      writeKeyValue("Rp Bayar", TokenNominalUtils.formatRupiah(transaction.baseAmount))
      writeKeyValue("Biaya Admin", TokenNominalUtils.formatRupiah(transaction.adminFee))
      separator('-')
      writeBytes(BOLD_ON)
      writeBytes(SIZE_DOUBLE_HEIGHT)
      writeKeyValue("TOTAL BAYAR", TokenNominalUtils.formatRupiah(transaction.totalAmount))
      writeBytes(SIZE_NORMAL)
      writeBytes(BOLD_OFF)
    }

    separator('=')
    writeBytes(ALIGN_CENTER)
    if (settings.receiptFooter.isNotBlank()) {
      settings.receiptFooter.lines().forEach { writeLine(it.trim()) }
    }
    writeLine("Dicetak via jsprint")

    repeat(settings.feedLines.coerceIn(1, 6)) { writeBytes(LF) }
    return out.toByteArray()
  }

  fun buildTestPrintBytes(settings: AppSettings): ByteArray {
    val charsPerLine = if (settings.paperWidthMm >= 80) 48 else 32
    val out = ByteArrayOutputStream()
    out.write(ESC_INIT)
    out.write(ALIGN_CENTER)
    out.write(BOLD_ON)
    out.write(SIZE_DOUBLE_BOTH)
    out.write("JSPRINT OK\n".toByteArray(charset))
    out.write(SIZE_NORMAL)
    out.write(BOLD_OFF)
    out.write("${settings.storeName}\n".let(::sanitizeAscii).toByteArray(charset))
    out.write("${"-".repeat(charsPerLine)}\n".toByteArray(charset))
    out.write("Kertas: ${settings.paperWidthMm}mm ($charsPerLine kolom)\n".toByteArray(charset))
    out.write("Koneksi Bluetooth Printer Siap\n".toByteArray(charset))
    out.write("${"-".repeat(charsPerLine)}\n".toByteArray(charset))
    repeat(settings.feedLines.coerceIn(1, 6)) { out.write(LF) }
    return out.toByteArray()
  }

  fun buildShareText(transaction: TransactionEntity, settings: AppSettings): String {
    val dateStr =
      SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("in", "ID")).format(Date(transaction.createdAt))
    return buildString {
      appendLine("*${settings.storeName}*")
      if (settings.storeAddress.isNotBlank()) appendLine(settings.storeAddress)
      appendLine("================================")
      appendLine("*${transaction.category.receiptTitle}*")
      appendLine("Tanggal  : $dateStr")
      appendLine("No. Ref  : ${transaction.invoiceNo}")
      appendLine("--------------------------------")
      if (transaction.category == ReceiptCategory.TOKEN_LISTRIK) {
        val token = TokenNominalUtils.formatToken20Digits(transaction.tokenNumber)
        appendLine("NOMOR TOKEN:")
        appendLine("*$token*")
        appendLine("--------------------------------")
        appendLine("Nominal    : ${TokenNominalUtils.formatRupiah(transaction.baseAmount)}")
        appendLine("Nama       : ${transaction.customerName.ifBlank { "-" }}")
        appendLine("No. Meter  : ${transaction.meterNumber.ifBlank { "-" }}")
        appendLine("ID Pel     : ${transaction.customerId.ifBlank { "-" }}")
        appendLine("Tarif/Daya : ${transaction.tariffPower.ifBlank { "-" }}")
        val kwh = formatKwhDisplay(transaction.kwhAmount)
        if (kwh.isNotBlank()) {
          appendLine("Jml kWh    : $kwh")
        } else {
          appendLine("")
        }
        if (settings.showAdminOnTokenReceipt) {
          appendLine("--------------------------------")
          appendLine("Admin      : ${TokenNominalUtils.formatRupiah(transaction.adminFee)}")
          appendLine("*Total Bayar: ${TokenNominalUtils.formatRupiah(transaction.totalAmount)}*")
        }
      } else {
        if (transaction.productTitle.isNotBlank() && transaction.category == ReceiptCategory.PPOB) {
          appendLine("Produk      : ${transaction.productTitle}")
        }
        appendLine("ID Pel      : ${transaction.customerId.ifBlank { "-" }}")
        if (transaction.meterNumber.isNotBlank()) {
          appendLine("No. Meter   : ${transaction.meterNumber}")
        }
        appendLine("Nama        : ${transaction.customerName.ifBlank { "-" }}")
        if (transaction.billingPeriod.isNotBlank()) {
          appendLine("Periode     : ${transaction.billingPeriod}")
        }
        appendLine("--------------------------------")
        appendLine("Rp Bayar    : ${TokenNominalUtils.formatRupiah(transaction.baseAmount)}")
        appendLine("Biaya Admin : ${TokenNominalUtils.formatRupiah(transaction.adminFee)}")
        appendLine("*TOTAL BAYAR: ${TokenNominalUtils.formatRupiah(transaction.totalAmount)}*")
      }
      appendLine("================================")
      if (settings.receiptFooter.isNotBlank()) appendLine(settings.receiptFooter)
    }
  }

  fun formatKwhDisplay(rawKwh: String): String {
    val clean = rawKwh.trim()
    if (clean.isEmpty()) return ""
    return if (clean.contains("kwh", ignoreCase = true)) clean else "$clean kWh"
  }

  private fun sanitizeAscii(input: String): String {
    return input.replace('\u2013', '-').replace('\u2014', '-').replace('\u00A0', ' ')
  }
}
