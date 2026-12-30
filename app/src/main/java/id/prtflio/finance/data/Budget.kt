package id.prtflio.finance.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "budgets",
  indices = [Index(value = ["month", "category"], unique = true)]
)
data class Budget(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val month: String, // yyyy-MM
  val category: String,
  val maxAmount: Long
)