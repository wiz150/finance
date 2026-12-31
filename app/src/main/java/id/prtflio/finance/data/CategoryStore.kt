package id.prtflio.finance.data

import android.content.Context

object CategoryStore {
  private const val PREFS = "categories"
  private const val EXPENSE = "expense"
  private const val INCOME = "income"

  val expenseBase = listOf("Belanja", "Makan", "Transport", "Tagihan", "Lainnya")
  val incomeBase = listOf("Gaji", "Bonus", "Lainnya")

  fun expenses(context: Context): List<String> = combine(expenseBase, context, EXPENSE)
  fun incomes(context: Context): List<String> = combine(incomeBase, context, INCOME)

  fun addExpense(context: Context, name: String) = add(context, EXPENSE, name)
  fun addIncome(context: Context, name: String) = add(context, INCOME, name)

  fun export(context: Context): Map<String, List<String>> = mapOf(
    EXPENSE to expenses(context),
    INCOME to incomes(context)
  )

  fun restore(context: Context, data: Map<String, List<String>>) {
    val expense = (data[EXPENSE] ?: emptyList())
      .filter { it !in expenseBase }
      .toMutableSet()
    val income = (data[INCOME] ?: emptyList())
      .filter { it !in incomeBase }
      .toMutableSet()
    prefs(context).edit()
      .putStringSet(EXPENSE, expense)
      .putStringSet(INCOME, income)
      .apply()
  }

  private fun combine(base: List<String>, context: Context, type: String): List<String> {
    val custom = custom(context, type)
    return (base + custom).distinct()
  }

  private fun custom(context: Context, type: String): List<String> =
    prefs(context).getStringSet(type, emptySet())?.orEmpty()?.sorted()?.toList()
      ?: emptyList()

  private fun add(context: Context, type: String, name: String) {
    val values = custom(context, type).toMutableSet()
    values.add(name)
    prefs(context).edit().putStringSet(type, values).apply()
  }

  private fun prefs(context: Context) =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}