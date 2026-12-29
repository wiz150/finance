package id.prtflio.finance.data

import android.content.Context

class FinanceRepository(private val dao: TransactionDao) {
  companion object {
    fun create(context: Context): FinanceRepository =
      FinanceRepository(AppDatabase.get(context).transactionDao())
  }

  suspend fun getAll(): List<Transaction> = dao.getAll()

  suspend fun getById(id: Long): Transaction? = dao.getById(id)

  suspend fun balance(): Long = dao.getBalance()

  suspend fun monthSummary(prefix: String): Pair<Long, Long> =
    dao.getIncomeForMonth(prefix) to dao.getExpenseForMonth(prefix)

  suspend fun save(transaction: Transaction) {
    if (transaction.id == 0L) dao.insert(transaction) else dao.update(transaction)
  }

  suspend fun delete(transaction: Transaction) = dao.delete(transaction)
}
