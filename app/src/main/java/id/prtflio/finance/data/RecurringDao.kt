package id.prtflio.finance.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface RecurringDao {
  @Query("SELECT * FROM recurring ORDER BY id")
  suspend fun getAll(): List<RecurringTransaction>

  @Insert
  suspend fun insert(recurring: RecurringTransaction): Long

  @Update
  suspend fun update(recurring: RecurringTransaction)

  @Delete
  suspend fun delete(recurring: RecurringTransaction)
}