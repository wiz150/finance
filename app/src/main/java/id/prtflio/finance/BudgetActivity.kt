package id.prtflio.finance

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.content.Intent
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import id.prtflio.finance.data.CategoryStore
import id.prtflio.finance.data.FinanceRepository
import id.prtflio.finance.ui.rupiah
import kotlinx.coroutines.launch
import java.time.YearMonth

class BudgetActivity : ComponentActivity() {
  private lateinit var repo: FinanceRepository
  private lateinit var container: LinearLayout
  private lateinit var tvMonth: TextView
  private var lockStarted = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_budget)
    repo = FinanceRepository.create(this)
    container = findViewById(R.id.budgetContainer)
    tvMonth = findViewById(R.id.tvBudgetMonth)
    findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    load()

    if (!AppLock.unlocked) {
      lockStarted = true
      startActivity(Intent(this, LockActivity::class.java))
      return
    }
  }

  override fun onResume() {
    super.onResume()
    if (AppLock.unlocked) {
      lockStarted = false
      return
    }
    if (!lockStarted) {
      lockStarted = true
      startActivity(Intent(this, LockActivity::class.java))
    }
  }

  private fun load() {
    val month = YearMonth.now().toString()
    tvMonth.text = "Bulan: $month"
    lifecycleScope.launch {
      val budgets = repo.budgets(month)
      val spends = repo.expenseByCategory(month + "%")
      container.removeAllViews()
      for (category in CategoryStore.expenses(this@BudgetActivity)) {
        val budget = budgets.firstOrNull { it.category == category }
        val spent = spends[category] ?: 0L
        val view = layoutInflater.inflate(R.layout.item_budget, container, false)
        val btCategory = view.findViewById<TextView>(R.id.btCategory)
        val btDetail = view.findViewById<TextView>(R.id.btDetail)
        val btEdit = view.findViewById<Button>(R.id.btEdit)
        btCategory.text = category
        val limit = budget?.maxAmount ?: 0L
        btEdit.text = if (limit > 0) "Ubah" else "Setel"
        btDetail.text = when {
          limit <= 0 -> "Belum diatur"
          spent > limit -> "${rupiah(spent)} dari ${rupiah(limit)} (melebihi ${rupiah(spent - limit)})"
          else -> "${rupiah(spent)} dari ${rupiah(limit)} (${spent * 100 / limit}%)"
        }
        btDetail.setTextColor(if (limit > 0 && spent > limit) 0xB3261E.toInt() else Color.GRAY)
        btEdit.setOnClickListener { showBudgetDialog(category, limit) }
        container.addView(view)
      }
    }
  }

  private fun showBudgetDialog(category: String, current: Long) {
    val input = EditText(this).apply {
      hint = "Rp"
      inputType = InputType.TYPE_CLASS_NUMBER
      setText(if (current > 0) current.toString() else "")
    }
    AlertDialog.Builder(this)
      .setTitle("Budget $category")
      .setView(input)
      .setPositiveButton("Simpan") { _, _ ->
        val value = input.text.toString().toLongOrNull()
        if (value == null || value < 0) {
          toast("Masukkan angka valid")
          return@setPositiveButton
        }
        lifecycleScope.launch {
          repo.setBudget(YearMonth.now().toString(), category, value)
          load()
        }
      }
      .setNegativeButton("Batal", null)
      .show()
  }

  private fun toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
  }
}