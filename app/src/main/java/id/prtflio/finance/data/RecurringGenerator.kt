package id.prtflio.finance.data

import java.time.LocalDate
import java.time.YearMonth

data class GeneratedRecurring(
  val transaction: Transaction,
  val updated: RecurringTransaction
)

object RecurringGenerator {
  fun generateDue(
    recurring: List<RecurringTransaction>,
    today: LocalDate
  ): List<GeneratedRecurring> {
    val month = YearMonth.from(today)
    val monthKey = month.toString()
    val daysInMonth = month.lengthOfMonth()

    return recurring
      .filter { it.active && it.lastMonth != monthKey && today.dayOfMonth >= it.day.coerceAtMost(daysInMonth) }
      .map { item ->
        val day = item.day.coerceAtMost(daysInMonth)
        val date = month.atDay(day)
        GeneratedRecurring(
          transaction = Transaction(
            date = date.toString(),
            type = item.type,
            amount = item.amount,
            category = item.category,
            note = item.note,
            imagePath = null,
            createdAt = System.currentTimeMillis()
          ),
          updated = item.copy(lastMonth = monthKey)
        )
      }
  }
}