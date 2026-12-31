package id.prtflio.finance.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class CsvTransaction(
  val date: LocalDate,
  val type: String, // INCOME / EXPENSE
  val amount: Long,
  val category: String,
  val note: String
)

data class CsvImportResult(
  val rows: List<CsvTransaction>,
  val skipped: Int
)

object CsvImport {
  private val DATE_FORMATS = listOf(
    DateTimeFormatter.ISO_LOCAL_DATE,
    DateTimeFormatter.ofPattern("dd/MM/yyyy"),
    DateTimeFormatter.ofPattern("dd-MM-yyyy"),
    DateTimeFormatter.ofPattern("dd/MM/yy")
  )

  fun parse(text: String): CsvImportResult {
    val records = parseRecords(text)
    if (records.isEmpty()) return CsvImportResult(emptyList(), 0)

    val header = records.first().map { it.trim().removePrefix("\uFEFF").lowercase() }
    val hasHeader = header.any { it == "tanggal" || it == "tipe" }
    val start = if (hasHeader) 1 else 0
    val index = { name: String, fallback: Int ->
      header.indexOf(name).takeIf { it >= 0 } ?: if (hasHeader) -1 else fallback
    }
    val dateCol = index("tanggal", 0)
    val typeCol = index("tipe", 1)
    val amountCol = index("jumlah_rupiah", 2)
    val categoryCol = index("kategori", 3)
    val noteCol = index("catatan", 4)

    val rows = mutableListOf<CsvTransaction>()
    var skipped = 0
    for (i in start until records.size) {
      val item = parseRow(records[i], dateCol, typeCol, amountCol, categoryCol, noteCol)
      if (item == null) skipped++ else rows += item
    }
    return CsvImportResult(rows, skipped)
  }

  private fun parseRecords(text: String): List<List<String>> {
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < text.length) {
      val c = text[i]
      if (inQuotes) {
        if (c == '"') {
          if (i + 1 < text.length && text[i + 1] == '"') {
            field.append('"')
            i++
          } else {
            inQuotes = false
          }
        } else {
          field.append(c)
        }
      } else {
        when (c) {
          '"' -> inQuotes = true
          ',' -> {
            row.add(field.toString())
            field.clear()
          }
          '\n' -> {
            row.add(field.toString())
            field.clear()
            rows.add(row.toList())
            row.clear()
          }
          '\r' -> {
            if (i + 1 < text.length && text[i + 1] == '\n') i++
            row.add(field.toString())
            field.clear()
            rows.add(row.toList())
            row.clear()
          }
          else -> field.append(c)
        }
      }
      i++
    }
    if (field.isNotEmpty() || row.isNotEmpty()) {
      row.add(field.toString())
      rows.add(row)
    }
    return rows
  }

  private fun parseRow(
    cells: List<String>,
    dateCol: Int,
    typeCol: Int,
    amountCol: Int,
    categoryCol: Int,
    noteCol: Int
  ): CsvTransaction? {
    val date = parseDate(cells.getOrNull(dateCol) ?: "") ?: return null
    val type = parseType(cells.getOrNull(typeCol) ?: "") ?: return null
    val amount = parseAmount(cells.getOrNull(amountCol) ?: "") ?: return null
    val category = cells.getOrNull(categoryCol)?.trim().orEmpty().ifBlank { "Lainnya" }
    val note = cells.getOrNull(noteCol)?.trim().orEmpty()
    return CsvTransaction(date, type, amount, category, note)
  }

  private fun parseDate(raw: String): LocalDate? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    for (formatter in DATE_FORMATS) {
      runCatching { return LocalDate.parse(value, formatter) }
    }
    return null
  }

  private fun parseType(raw: String): String? {
    return when (raw.trim().uppercase()) {
      "PEMASUKAN", "INCOME" -> "INCOME"
      "PENGELUARAN", "EXPENSE" -> "EXPENSE"
      else -> null
    }
  }

  private fun parseAmount(raw: String): Long? {
    val value = raw.trim().replace("Rp", "").replace(" ", "")
    if (value.isEmpty()) return null
    val digits = value.filter { it.isDigit() }
    return digits.toLongOrNull()
  }
}