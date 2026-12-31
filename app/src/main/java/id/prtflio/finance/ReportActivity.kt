package id.prtflio.finance

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import id.prtflio.finance.data.CategoryReport
import id.prtflio.finance.data.FinanceRepository
import id.prtflio.finance.data.ReportCalculator
import id.prtflio.finance.ui.rupiah
import kotlinx.coroutines.launch
import java.time.YearMonth

class ReportActivity : ComponentActivity() {
  private lateinit var repo: FinanceRepository
  private lateinit var tvMonth: TextView
  private lateinit var tvIncome: TextView
  private lateinit var tvExpense: TextView
  private lateinit var tvBalance: TextView
  private lateinit var tvCategories: LinearLayout
  private lateinit var tvTrend: TextView
  private var month = YearMonth.now()
  private var lockStarted = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_report)
    repo = FinanceRepository.create(this)
    tvMonth = findViewById(R.id.tvReportMonth)
    tvIncome = findViewById(R.id.tvReportIncome)
    tvExpense = findViewById(R.id.tvReportExpense)
    tvBalance = findViewById(R.id.tvReportBalance)
    tvCategories = findViewById(R.id.reportCategories)
    tvTrend = findViewById(R.id.tvReportTrend)

    findViewById<Button>(R.id.btnReportPrev).setOnClickListener {
      month = month.minusMonths(1)
      load()
    }
    findViewById<Button>(R.id.btnReportNext).setOnClickListener {
      month = month.plusMonths(1)
      load()
    }
    findViewById<Button>(R.id.btnBackReport).setOnClickListener { finish() }
    load()

    if (!AppLock.unlocked) {
      lockStarted = true
      startActivity(android.content.Intent(this, LockActivity::class.java))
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
      startActivity(android.content.Intent(this, LockActivity::class.java))
    }
  }

  private fun load() {
    tvMonth.text = month.toString()
    lifecycleScope.launch {
      val all = repo.getAll()
      val report = ReportCalculator.forMonth(all, month)
      tvIncome.text = "Pemasukan ${rupiah(report.income)}"
      tvExpense.text = "Pengeluaran ${rupiah(report.expense)}"
      tvBalance.text = "Saldo ${rupiah(report.balance)}"
      tvCategories.removeAllViews()
      if (report.expensesByCategory.isEmpty()) {
        tvCategories.addView(
          TextView(this@ReportActivity).apply {
            text = "Belum ada pengeluaran di bulan ini"
            setTextColor(android.graphics.Color.GRAY)
          }
        )
      } else {
        report.expensesByCategory.forEach { addCategoryRow(it, report.expense) }
      }
      tvTrend.text = buildString {
        for (index in 5 downTo 0) {
          val current = month.minusMonths(index.toLong())
          val item = ReportCalculator.forMonth(all, current)
          append("${current.toString()}  +${rupiah(item.income)}  -${rupiah(item.expense)}\n")
        }
      }
    }
  }

  private fun addCategoryRow(item: CategoryReport, totalExpense: Long) {
    val view = layoutInflater.inflate(R.layout.item_report_category, tvCategories, false)
    val name = view.findViewById<TextView>(R.id.rcName)
    val amount = view.findViewById<TextView>(R.id.rcAmount)
    val bar = view.findViewById<View>(R.id.rcBar)
    val percent = if (totalExpense > 0) item.total * 100 / totalExpense else 0L
    name.text = "${item.category}  ($percent%)"
    amount.text = rupiah(item.total)
    val density = resources.displayMetrics.density
    val width = (percent * 260 * density).toInt()
    val height = (6 * density).toInt()
    bar.layoutParams = LinearLayout.LayoutParams(width, height)
    tvCategories.addView(view)
  }
}