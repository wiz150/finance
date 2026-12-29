package id.prtflio.finance.ui

import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val numberFormat: NumberFormat = NumberFormat.getNumberInstance(Locale("id", "ID")).apply {
  minimumFractionDigits = 0
  maximumFractionDigits = 0
}

private val displayDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("id"))

fun rupiah(value: Long): String = "Rp ${numberFormat.format(value)}"

fun signed(amount: Long, type: String): String =
  if (type == "INCOME") "+ ${rupiah(amount)}" else "- ${rupiah(amount)}"

fun formatDate(iso: String?): String {
  if (iso.isNullOrBlank()) return "-"
  return runCatching { LocalDate.parse(iso).format(displayDate) }.getOrDefault(iso)
}
