package id.prtflio.finance.data

import java.time.YearMonth

data class CategoryReport(
  val category: String,
  val total: Long
)

data class MonthReport(
  val income: Long,
  val expense: Long,
  val balance: Long,
  val expensesByCategory: List<CategoryReport>
)

object ReportCalculator {
  fun forMonth(transactions: List<Transaction>, month: YearMonth): MonthReport {
    val prefix = month.toString()
    val inMonth = transactions.filter { it.date.startsWith(prefix) }
    val income = inMonth.filter { it.type == "INCOME" }.sumOf { it.amount }
    val expenses = inMonth.filter { it.type == "EXPENSE" }
    val expense = expenses.sumOf { it.amount }
    val grouped = expenses
      .groupBy { it.category }
      .map { (category, items) -> CategoryReport(category, items.sumOf { it.amount }) }
      .sortedWith(
        compareByDescending<CategoryReport> { it.total }
          .thenBy { it.category }
      )

    return MonthReport(
      income = income,
      expense = expense,
      balance = income - expense,
      expensesByCategory = grouped
    )
  }
}