package id.prtflio.finance.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recurring")
data class RecurringTransaction(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val amount: Long,
  val type: String, // INCOME / EXPENSE
  val category: String,
  val note: String,
  val day: Int,
  val active: Boolean = true,
  val lastMonth: String? = null
)