package id.prtflio.finance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReportCalculatorTest {

  private fun tx(
    date: String,
    type: String,
    amount: Long,
    category: String,
    note: String = ""
  ) = Transaction(
    date = date,
    type = type,
    amount = amount,
    category = category,
    note = note
  )

  @Test
  fun sumsIncomeExpenseAndGroupsExpensesByCategory() {
    val transactions = listOf(
      tx("2026-12-01", "INCOME", 1_000_000, "Gaji"),
      tx("2026-12-02", "EXPENSE", 250_000, "Belanja"),
      tx("2026-12-03", "EXPENSE", 150_000, "Makan"),
      tx("2026-12-04", "EXPENSE", 50_000, "Belanja"),
      tx("2026-11-30", "EXPENSE", 999_999, "Lainnya")
    )

    val report = ReportCalculator.forMonth(transactions, YearMonth.of(2026, 12))

    assertEquals(1_000_000L, report.income)
    assertEquals(450_000L, report.expense)
    assertEquals(550_000L, report.balance)
    assertEquals(
      listOf(CategoryReport("Belanja", 300_000), CategoryReport("Makan", 150_000)),
      report.expensesByCategory
    )
  }

  @Test
  fun returnsEmptyReportForMonthWithNoData() {
    val report = ReportCalculator.forMonth(
      listOf(tx("2026-11-30", "EXPENSE", 10_000, "Makan")),
      YearMonth.of(2026, 12)
    )

    assertEquals(0L, report.income)
    assertEquals(0L, report.expense)
    assertEquals(0L, report.balance)
    assertTrue(report.expensesByCategory.isEmpty())
  }
}