package com.example.data.model

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

enum class ReceiptCategory(
  val label: String,
  val shortLabel: String,
  val receiptTitle: String,
  val defaultAdminFee: Long,
) {
  TOKEN_LISTRIK(
    label = "Token Listrik",
    shortLabel = "Token PLN",
    receiptTitle = "STRUK PEMBELIAN TOKEN LISTRIK",
    defaultAdminFee = 2500L,
  ),
  TAGIHAN_LISTRIK(
    label = "Tagihan Listrik",
    shortLabel = "PLN Pasca",
    receiptTitle = "STRUK PEMBAYARAN TAGIHAN LISTRIK",
    defaultAdminFee = 3000L,
  ),
  PDAM(
    label = "Tagihan PDAM",
    shortLabel = "PDAM",
    receiptTitle = "STRUK PEMBAYARAN TAGIHAN PDAM",
    defaultAdminFee = 3000L,
  ),
  INDIHOME(
    label = "Tagihan IndiHome",
    shortLabel = "IndiHome",
    receiptTitle = "STRUK PEMBAYARAN INDIHOME",
    defaultAdminFee = 3500L,
  ),
  KARTU_HALO(
    label = "Tagihan Halo",
    shortLabel = "Kartu Halo",
    receiptTitle = "STRUK PEMBAYARAN KARTU HALO",
    defaultAdminFee = 3000L,
  ),
  PPOB(
    label = "PPOB & Kasir",
    shortLabel = "PPOB",
    receiptTitle = "STRUK PEMBAYARAN PPOB",
    defaultAdminFee = 2500L,
  );

  companion object {
    fun fromName(name: String?): ReceiptCategory {
      return entries.firstOrNull { it.name == name } ?: TOKEN_LISTRIK
    }
  }
}

object TokenNominalUtils {
  val ALLOWED_NOMINALS = listOf(20_000L, 50_000L, 100_000L, 200_000L, 500_000L, 1_000_000L)

  /**
   * Rounds any detected price or nominal for Token Listrik to the nearest standard PLN denomination:
   * 20.000, 50.000, 100.000, 200.000, 500.000, or 1.000.000.
   */
  fun roundToTokenNominal(detectedAmount: Long): Long {
    if (detectedAmount <= 0L) return 20_000L
    return ALLOWED_NOMINALS.minByOrNull { abs(it - detectedAmount) } ?: 20_000L
  }

  /**
   * Formats 20-digit token into groups of 4 separated by spaces:
   * e.g., "1234 5678 9012 3456 7890"
   */
  fun formatToken20Digits(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(20)
    if (digits.isEmpty()) return ""
    return digits.chunked(4).joinToString(" ")
  }

  fun formatRupiah(amount: Long): String {
    val formatter = NumberFormat.getInstance(Locale("in", "ID"))
    return "Rp ${formatter.format(amount)}"
  }

  fun formatNumberOnly(amount: Long): String {
    val formatter = NumberFormat.getInstance(Locale("in", "ID"))
    return formatter.format(amount)
  }

  fun parseRupiahDigits(input: String): Long {
    val clean = input.filter { it.isDigit() }
    return clean.toLongOrNull() ?: 0L
  }
}
