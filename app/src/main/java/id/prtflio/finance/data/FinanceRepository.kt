package id.prtflio.finance.data

import android.content.Context
import android.net.Uri
import java.time.LocalDate

data class ImportSummary(
  val imported: Int,
  val duplicates: Int
)

class FinanceRepository(
  private val appContext: Context,
  private val dao: TransactionDao,
  private val budgetDao: BudgetDao,
  private val recurringDao: RecurringDao
) {
  companion object {
    fun create(context: Context): FinanceRepository {
      val db = AppDatabase.get(context)
      return FinanceRepository(
        context.applicationContext,
        db.transactionDao(),
        db.budgetDao(),
        db.recurringDao()
      )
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

  suspend fun recurring(): List<RecurringTransaction> = recurringDao.getAll()

  suspend fun restoreBackup(uri: Uri, data: BackupData): Boolean =
    BackupManager.restore(appContext, uri, data, dao)

  suspend fun generateRecurring(today: LocalDate): Int {
    val generated = RecurringGenerator.generateDue(recurringDao.getAll(), today)
    if (generated.isEmpty()) return 0
    generated.forEach { item ->
      dao.insert(item.transaction)
      recurringDao.update(item.updated)
    }
    return generated.size
  }

  suspend fun saveRecurring(recurring: RecurringTransaction) {
    if (recurring.id == 0L) recurringDao.insert(recurring) else recurringDao.update(recurring)
  }

  suspend fun deleteRecurring(id: Long) {
    recurringDao.getAll().firstOrNull { it.id == id }?.let { recurringDao.delete(it) }
  }

  suspend fun importCsv(rows: List<CsvTransaction>): ImportSummary {
    val existing = dao.getAll()
    var keys = existing.map(::transactionKey).toSet()
    var imported = 0
    var duplicates = 0
    rows.forEach { row ->
      val transaction = Transaction(
        date = row.date.toString(),
        type = row.type,
        amount = row.amount,
        category = row.category,
        note = row.note
      )
      val key = transactionKey(transaction)
      if (key in keys) {
        duplicates++
      } else {
        dao.insert(transaction)
        keys += key
        imported++
      }
    }
    return ImportSummary(imported, duplicates)
  }

  private fun transactionKey(transaction: Transaction): String =
    listOf(
      transaction.date,
      transaction.type,
      transaction.amount.toString(),
      transaction.category,
      transaction.note
    ).joinToString("\u001f")
}
