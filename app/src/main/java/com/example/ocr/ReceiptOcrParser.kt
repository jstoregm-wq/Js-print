package com.example.ocr

import com.example.data.model.ReceiptCategory
import com.example.data.model.TokenNominalUtils

data class ParsedReceiptData(
  val category: ReceiptCategory,
  val customerId: String = "",
  val meterNumber: String = "",
  val customerName: String = "",
  val tariffPower: String = "",
  val tokenNumber: String = "",
  val kwhAmount: String = "",
  val billingPeriod: String = "",
  val standMeter: String = "",
  val detectedRawAmount: Long = 0L,
  val roundedNominalOrBayar: Long = 0L,
  val productTitle: String = "",
  val rawOcrText: String = "",
)

object ReceiptOcrParser {

  private val labelNoiseRegex = Regex("^[:\\-=\\s]+")

  fun parseOcrText(rawText: String): ParsedReceiptData {
    val lines =
      rawText
        .lines()
        .map { it.trim() }
        .filter { it.isNotBlank() }

    val lowerFull = rawText.lowercase()
    val token20 = extractToken20Digits(lines, rawText)
    val category = detectCategory(lowerFull, token20)

    var meterNumber = extractMeterNumber(lines)
    var customerId = extractCustomerId(lines, category)
    val customerName = extractCustomerName(lines)
    val tariffPower = extractTariffPower(lines, rawText)
    val kwhAmount = extractKwh(lines, rawText)
    val billingPeriod = extractBillingPeriod(lines)
    val standMeter = extractStandMeter(lines)

    // Smart fallback for Token Listrik: ensure meterNumber is populated from image digits if possible
    if (category == ReceiptCategory.TOKEN_LISTRIK) {
      if (meterNumber.isBlank() && customerId.isNotBlank() && customerId.length in 10..12) {
        meterNumber = customerId
      } else if (meterNumber.isBlank()) {
        val standaloneMeter = findStandaloneMeterOrId(lines, exclude = token20.filter { it.isDigit() })
        if (standaloneMeter.isNotBlank()) {
          meterNumber = standaloneMeter
        }
      }
      if (customerId.isBlank() && meterNumber.isNotBlank()) {
        val altId = findSecondCustomerNumber(lines, meterNumber, token20.filter { it.isDigit() })
        if (altId.isNotBlank()) customerId = altId
      }
    } else if (customerId.isBlank()) {
      customerId = findStandaloneMeterOrId(lines, exclude = token20.filter { it.isDigit() })
    }

    val detectedAmount = extractAmount(lines, rawText, category)
    val finalBaseAmount =
      if (category == ReceiptCategory.TOKEN_LISTRIK) {
        if (detectedAmount > 0L) TokenNominalUtils.roundToTokenNominal(detectedAmount) else 20_000L
      } else {
        detectedAmount
      }

    val productTitle =
      when (category) {
        ReceiptCategory.TOKEN_LISTRIK -> "Token PLN ${TokenNominalUtils.formatNumberOnly(finalBaseAmount)}"
        ReceiptCategory.PPOB -> detectPpobTitle(lowerFull)
        else -> category.label
      }

    return ParsedReceiptData(
      category = category,
      customerId = customerId,
      meterNumber = meterNumber,
      customerName = customerName,
      tariffPower = tariffPower,
      tokenNumber = token20,
      kwhAmount = kwhAmount,
      billingPeriod = billingPeriod,
      standMeter = standMeter,
      detectedRawAmount = detectedAmount,
      roundedNominalOrBayar = finalBaseAmount,
      productTitle = productTitle,
      rawOcrText = rawText,
    )
  }

  private fun detectCategory(lower: String, token20: String): ReceiptCategory {
    if (
      token20.isNotBlank() ||
        lower.contains("token") ||
        lower.contains("stroom") ||
        lower.contains("prabayar") ||
        lower.contains("no. meter") ||
        lower.contains("no meter") ||
        lower.contains("nomor meter") ||
        lower.contains("kwh")
    ) {
      return ReceiptCategory.TOKEN_LISTRIK
    }
    if (
      lower.contains("indihome") ||
        lower.contains("useetv") ||
        lower.contains("telkom") ||
        lower.contains("speedy")
    ) {
      return ReceiptCategory.INDIHOME
    }
    if (lower.contains("kartu halo") || lower.contains("telkomsel halo") || Regex("\\bhalo\\b").containsMatchIn(lower)) {
      return ReceiptCategory.KARTU_HALO
    }
    if (
      lower.contains("pdam") ||
        lower.contains("tirta") ||
        lower.contains("air minum") ||
        lower.contains("pam ") ||
        lower.contains("kubik")
    ) {
      return ReceiptCategory.PDAM
    }
    if (
      lower.contains("pln") ||
        lower.contains("listrik") ||
        lower.contains("pascabayar") ||
        lower.contains("idpel") ||
        lower.contains("bl/th") ||
        lower.contains("stand meter")
    ) {
      return ReceiptCategory.TAGIHAN_LISTRIK
    }
    return ReceiptCategory.PPOB
  }

  private fun extractToken20Digits(lines: List<String>, rawText: String): String {
    val groupedRegex = Regex("\\b(\\d{4}[\\s\\-.]+\\d{4}[\\s\\-.]+\\d{4}[\\s\\-.]+\\d{4}[\\s\\-.]+\\d{4})\\b")
    groupedRegex.find(rawText)?.let { match ->
      val formatted = TokenNominalUtils.formatToken20Digits(match.value)
      if (formatted.filter { it.isDigit() }.length == 20) return formatted
    }

    // Check labeled line or next line after "TOKEN" / "STROOM"
    for (i in lines.indices) {
      val line = lines[i]
      val lower = line.lowercase()
      if (
        lower.contains("token") ||
          lower.contains("stroom") ||
          lower.contains("kode voucher") ||
          lower.contains("sn")
      ) {
        val sameLineDigits = line.filter { it.isDigit() }
        if (sameLineDigits.length == 20) {
          return TokenNominalUtils.formatToken20Digits(sameLineDigits)
        }
        val combinedNext =
          buildString {
            append(sameLineDigits)
            if (i + 1 < lines.size) append(lines[i + 1].filter { it.isDigit() })
          }
        if (combinedNext.length == 20) {
          return TokenNominalUtils.formatToken20Digits(combinedNext)
        }
      }
    }

    // Fallback: any consecutive 20 digits on a line
    val consecutive20 = Regex("(?<!\\d)(\\d{20})(?!\\d)")
    consecutive20.find(rawText.replace(" ", "").replace("-", ""))?.let { m ->
      return TokenNominalUtils.formatToken20Digits(m.value)
    }

    // Fallback: any line whose digits total exactly 20
    for (line in lines) {
      val digits = line.filter { it.isDigit() }
      if (digits.length == 20) {
        return TokenNominalUtils.formatToken20Digits(digits)
      }
    }
    return ""
  }

  private fun extractMeterNumber(lines: List<String>): String {
    val labels = listOf("no. meter", "no meter", "nomor meter", "no.mtr", "no mtr", "meter")
    return extractValueByLabels(lines, labels) { candidate ->
      val digits = candidate.filter { it.isDigit() }
      if (digits.length in 9..14) digits else ""
    }
  }

  private fun extractCustomerId(lines: List<String>, category: ReceiptCategory): String {
    val labels =
      when (category) {
        ReceiptCategory.INDIHOME ->
          listOf("id pelanggan", "no. internet", "no internet", "nomor internet", "idpel", "no. pel", "no pel", "id")
        ReceiptCategory.KARTU_HALO ->
          listOf("no. hp", "no hp", "nomor halo", "no. halo", "no telp", "msisdn", "id pelanggan", "no. pel")
        ReceiptCategory.PDAM ->
          listOf("no. sambungan", "no sambungan", "id pelanggan", "idpel", "no. pel", "no pel", "nomor pelanggan")
        else ->
          listOf("idpel", "id pel", "id. pel", "id pelanggan", "no. pelanggan", "nomor pelanggan", "no. pel", "no pel")
      }
    return extractValueByLabels(lines, labels) { candidate ->
      val digits = candidate.filter { it.isDigit() }
      if (digits.length in 8..16) digits else ""
    }
  }

  private fun extractCustomerName(lines: List<String>): String {
    val labels = listOf("nama pelanggan", "nama", "atas nama", "pelanggan", "customer")
    val raw =
      extractValueByLabels(lines, labels) { candidate ->
        val cleaned =
          candidate
            .replace(Regex("(?i)\\b(tarif|daya|idpel|no\\.?\\s*meter).*"), "")
            .trim()
        if (cleaned.any { it.isLetter() } && cleaned.length >= 2) cleaned else ""
      }
    return raw
  }

  private fun extractTariffPower(lines: List<String>, rawText: String): String {
    val tariffRegex = Regex("(?i)\\b([RBIPS]\\d[A-Z0-9]*\\s*/\\s*\\d{3,6}\\s*(?:VA)?)\\b")
    tariffRegex.find(rawText)?.let { match ->
      return match.value.uppercase().replace(Regex("\\s+"), " ").replace("VA", " VA").replace("  ", " ").trim()
    }
    val labels = listOf("tarif/daya", "tarif / daya", "tarif daya", "tarif", "daya")
    return extractValueByLabels(lines, labels) { candidate ->
      if (candidate.contains("/") || candidate.contains("VA", ignoreCase = true) || candidate.any { it.isDigit() }) {
        candidate.uppercase().take(24)
      } else {
        ""
      }
    }
  }

  private fun extractKwh(lines: List<String>, rawText: String): String {
    // Explicit kWh unit match e.g. "33,4 kWh" or "45.20 kWh"
    val kwhUnitRegex = Regex("(?i)(\\d+(?:[.,]\\d+)?)\\s*kwh\\b")
    kwhUnitRegex.find(rawText)?.let { match ->
      return match.groupValues[1]
    }
    // Labeled kWh line where number has decimal or numeric value
    val labels = listOf("jml kwh", "jumlah kwh", "stroom/kwh", "kwh")
    return extractValueByLabels(lines, labels) { candidate ->
      val numRegex = Regex("(\\d+(?:[.,]\\d+)?)")
      numRegex.find(candidate)?.groupValues?.get(1) ?: ""
    }
  }

  private fun extractBillingPeriod(lines: List<String>): String {
    val labels = listOf("bl/th", "periode", "bulan", "tagihan bulan")
    return extractValueByLabels(lines, labels) { it.take(24) }
  }

  private fun extractStandMeter(lines: List<String>): String {
    val labels = listOf("stand meter", "stand mtr", "meter awal")
    return extractValueByLabels(lines, labels) { it.take(30) }
  }

  private fun extractAmount(
    lines: List<String>,
    rawText: String,
    category: ReceiptCategory,
  ): Long {
    // 1. Priority labels for base nominal / bill payment
    val priorityLabels =
      if (category == ReceiptCategory.TOKEN_LISTRIK) {
        listOf("nominal", "rp nominal", "nilai token", "rp stroom", "stroom", "harga", "total bayar", "total", "bayar")
      } else {
        listOf("rp tagihan", "tagihan", "rp bayar", "nominal", "jumlah tagihan", "subtotal", "total bayar", "total", "bayar")
      }

    for (label in priorityLabels) {
      for (i in lines.indices) {
        val line = lines[i]
        val lower = line.lowercase()
        if (lower.contains(label)) {
          // Skip admin lines when looking for base bill
          if (lower.contains("admin") && !label.contains("total")) continue
          parseCurrencyFromText(line)?.let { if (it >= 1000L) return it }
          if (i + 1 < lines.size) {
            parseCurrencyFromText(lines[i + 1])?.let { if (it >= 1000L) return it }
          }
        }
      }
    }

    // 2. Look for "20rb", "50k", "100rb" shorthand for token
    if (category == ReceiptCategory.TOKEN_LISTRIK) {
      val shortRegex = Regex("(?i)\\b(20|50|100|200|500|1000)\\s*(rb|ribu|k)\\b")
      shortRegex.find(rawText)?.let { m ->
        val num = m.groupValues[1].toLongOrNull() ?: 0L
        if (num > 0) return num * 1000L
      }
    }

    // 3. Fallback: scan all Rp amounts >= 5000 (excluding 11-20 digit IDs)
    val rpRegex = Regex("(?i)(?:rp\\.?\\s*)([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{2})?|[0-9]{4,7})")
    val candidates =
      rpRegex
        .findAll(rawText)
        .mapNotNull { m -> normalizeCurrencyString(m.groupValues[1]) }
        .filter { it in 2_000L..50_000_000L }
        .toList()

    if (candidates.isNotEmpty()) {
      return candidates.first()
    }

    // 4. Formatted thousands like 50.000 or 102.500
    val formattedThousandsRegex = Regex("\\b([0-9]{1,3}(?:\\.[0-9]{3})+)\\b")
    val formatted =
      formattedThousandsRegex
        .findAll(rawText)
        .mapNotNull { m -> normalizeCurrencyString(m.value) }
        .filter { it in 5_000L..50_000_000L }
        .toList()

    return formatted.firstOrNull() ?: 0L
  }

  private fun parseCurrencyFromText(text: String): Long? {
    val rpMatch =
      Regex("(?i)(?:rp\\.?\\s*)?([0-9]{1,3}(?:[.,][0-9]{3})+(?:[.,][0-9]{2})?|[0-9]{4,8})")
        .find(text)
    return rpMatch?.groupValues?.get(1)?.let { normalizeCurrencyString(it) }
  }

  private fun normalizeCurrencyString(raw: String): Long? {
    var clean = raw.trim()
    // Strip trailing ,00 or .00 decimals
    clean = clean.replace(Regex("[.,]00$"), "")
    val digitsOnly = clean.filter { it.isDigit() }
    return digitsOnly.toLongOrNull()
  }

  private fun extractValueByLabels(
    lines: List<String>,
    labels: List<String>,
    validator: (String) -> String,
  ): String {
    for (label in labels) {
      for (i in lines.indices) {
        val line = lines[i]
        val lower = line.lowercase()
        val idx = lower.indexOf(label)
        if (idx >= 0) {
          val afterLabel =
            line.substring(idx + label.length).replace(labelNoiseRegex, "").trim()
          if (afterLabel.isNotBlank()) {
            val validated = validator(afterLabel)
            if (validated.isNotBlank()) return validated
          }
          // Check next line if value wrapped onto next line
          if (i + 1 < lines.size) {
            val nextCandidate = lines[i + 1].replace(labelNoiseRegex, "").trim()
            val validatedNext = validator(nextCandidate)
            if (validatedNext.isNotBlank()) return validatedNext
          }
        }
      }
    }
    return ""
  }

  private fun findStandaloneMeterOrId(lines: List<String>, exclude: String): String {
    val idRegex = Regex("\\b(\\d{10,13})\\b")
    for (line in lines) {
      for (match in idRegex.findAll(line)) {
        val candidate = match.groupValues[1]
        if (candidate != exclude && !exclude.contains(candidate)) {
          return candidate
        }
      }
    }
    return ""
  }

  private fun findSecondCustomerNumber(
    lines: List<String>,
    first: String,
    excludeToken: String,
  ): String {
    val idRegex = Regex("\\b(\\d{10,13})\\b")
    for (line in lines) {
      for (match in idRegex.findAll(line)) {
        val candidate = match.groupValues[1]
        if (candidate != first && candidate != excludeToken && !excludeToken.contains(candidate)) {
          return candidate
        }
      }
    }
    return ""
  }

  private fun detectPpobTitle(lower: String): String {
    return when {
      lower.contains("bpjs") -> "Tagihan BPJS Kesehatan"
      lower.contains("fif") -> "Angsuran FIFGROUP"
      lower.contains("adira") -> "Angsuran Adira Finance"
      lower.contains("pgn") -> "Tagihan Gas PGN"
      lower.contains("pulsa") -> "Pembelian Pulsa"
      lower.contains("paket") -> "Paket Data"
      else -> "Tagihan PPOB"
    }
  }
}
