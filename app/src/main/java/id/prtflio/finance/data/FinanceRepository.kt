package id.prtflio.finance.data

import android.content.Context

class FinanceRepository(
  private val dao: TransactionDao,
  private val budgetDao: BudgetDao
) {
  companion object {
    fun create(context: Context): FinanceRepository {
      val db = AppDatabase.get(context)
      return FinanceRepository(db.transactionDao(), db.budgetDao())
    }
  }

  suspend fun getAll(): List<Transaction> = dao.getAll()

  suspend fun getById(id: Long): Transaction? = dao.getById(id)

  suspend fun balance(): Long = dao.getBalance()

  suspend fun monthSummary(prefix: String): Pair<Long, Long> =
    dao.getIncomeForMonth(prefix) to dao.getExpenseForMonth(prefix)

  suspend fun budgets(month: String): List<Budget> = budgetDao.getForMonth(month)

  suspend fun setBudget(month: String, category: String, maxAmount: Long) {
    if (maxAmount <= 0L) {
      budgetDao.delete(month, category)
    } else {
      budgetDao.upsert(Budget(month = month, category = category, maxAmount = maxAmount))
    }
  }

  suspend fun expenseByCategory(prefix: String): Map<String, Long> =
    dao.expenseByCategory(prefix).associate { it.category to it.total }

  suspend fun save(transaction: Transaction) {
    if (transaction.id == 0L) dao.insert(transaction) else dao.update(transaction)
  }

  suspend fun delete(transaction: Transaction) = dao.delete(transaction)
}
