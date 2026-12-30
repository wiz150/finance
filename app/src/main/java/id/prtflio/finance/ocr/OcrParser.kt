package id.prtflio.finance.ocr

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

data class ParsedOcr(
  val amount: Long?,
  val date: LocalDate?,
  val type: String?,
  val note: String?,
  val candidates: List<Long>
)

object OcrParser {
  private data class ScoredAmount(val value: Long, val score: Int)

  private val plainNumber = Regex("(?<![\\d.,])([0-9][0-9\\s.,]*[0-9]|[0-9])(?![\\d.,])")
  private val dateIso = Regex("(?<!\\d)(\\d{4})[/-](\\d{1,2})[/-](\\d{1,2})(?!\\d)")
  private val dateNumeric = Regex("(?<!\\d)(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})(?!\\d)")

  private val incomeKeywords = linkedMapOf(
    "slip gaji" to 4, "payslip" to 4, "take home" to 4, "gaji bersih" to 4,
    "gaji" to 2, "salary" to 2, "pemasukan" to 2, "income" to 2,
    "tunjangan" to 1, "bonus" to 1
  )
  private val expenseKeywords = linkedMapOf(
    "struk" to 4, "receipt" to 4, "belanja" to 3, "total" to 2,
    "bayar" to 2, "tagihan" to 2, "hpp" to 1, "transaksi" to 1, "cash" to 1
  )

  private val monthNumbers = mapOf(
    "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "mei" to 5, "may" to 5,
    "jun" to 6, "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12
  )

  fun parseOcr(text: String): ParsedOcr {
    if (text.isBlank()) {
      return ParsedOcr(null, null, null, null, emptyList())
    }

    val normalized = text.replace("\u00A0", " ")
    val ranges = mutableListOf<IntRange>()
    dateIso.findAll(normalized).forEach { ranges += it.range }
    dateNumeric.findAll(normalized).forEach { ranges += it.range }

    val scored = mutableListOf<ScoredAmount>()
    for (match in plainNumber.findAll(normalized)) {
      if (ranges.any { it.first <= match.range.first && match.range.last <= it.last }) continue
      val value = parseAmountToken(match.value)?.let { bd ->
        bd.setScale(0, RoundingMode.HALF_UP).toLong()
      } ?: continue
      if (value <= 0L) continue

      val before = normalized.substring(0, match.range.first).takeLast(80).lowercase(Locale.ROOT)
      var score = 0
      if (before.contains("total") || before.contains("grand total") ||
        before.contains("jumlah") || before.contains("tagihan") ||
        before.contains("take home") || before.contains("gaji bersih")
      ) score += 100
      if (before.contains("rp") || before.contains("idr")) score += 40
      if (match.value.contains(',') || match.value.contains('.')) score += 10
      scored += ScoredAmount(value, score)
    }

    val unique = scored.distinctBy { it.value }
    val maxScore = scored.maxOfOrNull { it.score } ?: 0
    val amount = scored.filter { it.score == maxScore }.maxOfOrNull { it.value }
    val candidates = unique.map { it.value }.distinct().sortedDescending()

    var incomeScore = 0
    var expenseScore = 0
    val lower = normalized.lowercase(Locale.ROOT)
    incomeKeywords.forEach { (keyword, weight) ->
      if (lower.contains(keyword)) incomeScore += weight
    }
    expenseKeywords.forEach { (keyword, weight) ->
      if (lower.contains(keyword)) expenseScore += weight
    }
    val type = when {
      incomeScore > expenseScore -> "INCOME"
      expenseScore > incomeScore -> "EXPENSE"
      else -> null
    }

    return ParsedOcr(
      amount = amount,
      date = parseDate(normalized),
      type = type,
      note = extractNote(normalized),
      candidates = candidates
    )
  }

  private fun parseAmountToken(raw: String): BigDecimal? {
    var value = raw.trim().replace("\u00A0", "").replace(" ", "")
    if (value.isEmpty()) return null
    value = value.replace("Rp", "").replace("IDR", "")

    val hasDot = value.contains('.')
    val hasComma = value.contains(',')

    val normalized = when {
      hasDot && hasComma -> {
        val lastDot = value.lastIndexOf('.')
        val lastComma = value.lastIndexOf(',')
        val decimal = if (lastComma > lastDot) ',' else '.'
        val thousand = if (decimal == ',') '.' else ','
        value.replace(thousand.toString(), "").replace(decimal.toString(), ".")
      }
      hasComma -> {
        val parts = value.split(',')
        if (parts.size == 2 && parts[1].length in 1..2) value.replace(',', '.')
        else value.replace(",", "")
      }
      hasDot -> {
        val parts = value.split('.')
        if (parts.size == 2 && parts[1].length in 1..2) value
        else if (parts.size > 2 || (parts.size == 2 && parts[1].length == 3)) value.replace(".", "")
        else value
      }
      else -> value
    }

    return normalized.toBigDecimalOrNull()
  }

  private fun parseDate(text: String): LocalDate? {
    val iso = dateIso.find(text)
    if (iso != null) {
      val year = iso.groupValues[1].toInt()
      val month = iso.groupValues[2].toInt()
      val day = iso.groupValues[3].toInt()
      return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    val numeric = dateNumeric.find(text)
    if (numeric != null) {
      val first = numeric.groupValues[1].toInt()
      val second = numeric.groupValues[2].toInt()
      val yearRaw = numeric.groupValues[3]
      val year = if (yearRaw.length == 2) 2000 + yearRaw.toInt() else yearRaw.toInt()
      val asDdMmyyyy = runCatching { LocalDate.of(year, second, first) }.getOrNull()
      val asMmyyyy = runCatching { LocalDate.of(year, first, second) }.getOrNull()
      return asDdMmyyyy ?: asMmyyyy
    }


    return null
  }

  private fun extractNote(text: String): String? {
    val lines = text.lines()
      .map { it.trim() }
      .filter { it.length in 3..80 && it.any { ch -> ch.isLetter() } }

    return lines.firstOrNull { line ->
      val withoutCurrency = line
        .replace("Rp", "", ignoreCase = true)
        .replace("IDR", "", ignoreCase = true)
        .trim()
      val numericOnly = withoutCurrency.all { it.isDigit() || it == '.' || it == ',' || it == '-' || it == '/' }
      !numericOnly && !dateIso.containsMatchIn(line) && !dateNumeric.containsMatchIn(line) && !isCodeLike(line)
    }
  }

  private fun isCodeLike(line: String): Boolean {
    val compact = line.replace(" ", "")
    return compact.length >= 8 &&
      compact.all { it.isLetterOrDigit() } &&
      compact.any { it.isDigit() } &&
      line.none { it.isWhitespace() }
  }
}
