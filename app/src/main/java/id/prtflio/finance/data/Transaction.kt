package id.prtflio.finance.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "transactions")
data class Transaction(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val date: String, // yyyy-MM-dd
  val type: String, // INCOME / EXPENSE
  val amount: Long, // rupiah
  val category: String,
  val note: String,
  val imagePath: String? = null,
  val createdAt: Long = System.currentTimeMillis()
)
