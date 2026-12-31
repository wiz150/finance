package id.prtflio.finance.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

data class CategorySpend(val category: String, val total: Long)

@Dao
interface TransactionDao {
  @Insert
  suspend fun insert(transaction: Transaction): Long

  @Update
  suspend fun update(transaction: Transaction)

  @Delete
  suspend fun delete(transaction: Transaction)

  @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
  suspend fun getAll(): List<Transaction>

  @Query("SELECT * FROM transactions WHERE id = :id")
  suspend fun getById(id: Long): Transaction?

  @Query("SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END), 0) FROM transactions")
  suspend fun getBalance(): Long

  @Query("SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount ELSE 0 END), 0) FROM transactions WHERE date LIKE :prefix")
  suspend fun getIncomeForMonth(prefix: String): Long

  @Query("SELECT COALESCE(SUM(CASE WHEN type = 'EXPENSE' THEN amount ELSE 0 END), 0) FROM transactions WHERE date LIKE :prefix")
  suspend fun getExpenseForMonth(prefix: String): Long

  @Query("SELECT category, SUM(amount) AS total FROM transactions WHERE type = 'EXPENSE' AND date LIKE :prefix GROUP BY category")
  suspend fun expenseByCategory(prefix: String): List<CategorySpend>

  @Query("DELETE FROM transactions")
  suspend fun deleteAll()
}
