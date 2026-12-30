package id.prtflio.finance.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Transaction::class, Budget::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
  abstract fun transactionDao(): TransactionDao
  abstract fun budgetDao(): BudgetDao

  companion object {
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS budgets (" +
            "id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, " +
            "month TEXT NOT NULL, " +
            "category TEXT NOT NULL, " +
            "maxAmount INTEGER NOT NULL, " +
            "UNIQUE (month, category))"
        )
      }
    }

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun get(context: Context): AppDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "finance.db"
        ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
      }
  }
}
