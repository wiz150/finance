package id.prtflio.finance.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface BudgetDao {
  @Query("SELECT * FROM budgets WHERE month = :month ORDER BY category")
  suspend fun getForMonth(month: String): List<Budget>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(budget: Budget): Long

  @Query("DELETE FROM budgets WHERE month = :month AND category = :category")
  suspend fun delete(month: String, category: String)
}