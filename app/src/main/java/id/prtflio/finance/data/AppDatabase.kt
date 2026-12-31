package id.prtflio.finance.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [Transaction::class, Budget::class, RecurringTransaction::class],
  version = 3,
  exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun transactionDao(): TransactionDao
  abstract fun budgetDao(): BudgetDao
  abstract fun recurringDao(): RecurringDao

  companion object {
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS budgets")
        db.execSQL(
          "CREATE TABLE budgets (" +
            "id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, " +
            "month TEXT NOT NULL, " +
            "category TEXT NOT NULL, " +
            "maxAmount INTEGER NOT NULL)"
        )
        // Room entity expects this exact index name.
        db.execSQL(
          "CREATE UNIQUE INDEX IF NOT EXISTS index_budgets_month_category " +
            "ON budgets(month, category)"
        )
      }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          "CREATE TABLE IF NOT EXISTS recurring (" +
            "id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, " +
            "amount INTEGER NOT NULL, " +
            "type TEXT NOT NULL, " +
            "category TEXT NOT NULL, " +
            "note TEXT NOT NULL, " +
            "day INTEGER NOT NULL, " +
            "active INTEGER NOT NULL, " +
            "lastMonth TEXT)"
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
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
      }
  }
}
