package id.prtflio.finance

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import id.prtflio.finance.data.CategoryStore
import id.prtflio.finance.data.FinanceRepository
import id.prtflio.finance.data.RecurringTransaction
import id.prtflio.finance.ui.rupiah
import kotlinx.coroutines.launch
import java.time.LocalDate

class RecurringActivity : ComponentActivity() {
  private lateinit var repo: FinanceRepository
  private lateinit var container: LinearLayout
  private lateinit var tvCount: TextView
  private var lockStarted = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_recurring)
    repo = FinanceRepository.create(this)
    container = findViewById(R.id.recurringContainer)
    tvCount = findViewById(R.id.tvRecurringCount)

    findViewById<Button>(R.id.btnAddRecurring).setOnClickListener { showDialog(null) }
    findViewById<Button>(R.id.btnGenerateRecurring).setOnClickListener {
      lifecycleScope.launch {
        val created = repo.generateRecurring(LocalDate.now())
        toast(if (created > 0) "$created transaksi jadwal dibuat" else "Tidak ada jadwal yang jatuh tempo")
        load()
      }
    }
    findViewById<Button>(R.id.btnBackRecurring).setOnClickListener { finish() }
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
    lifecycleScope.launch {
      val items = repo.recurring()
      tvCount.text = if (items.isEmpty()) "Belum ada jadwal" else "${items.size} jadwal"
      container.removeAllViews()
      items.forEach { item ->
        val view = layoutInflater.inflate(R.layout.item_recurring, container, false)
        val detail = view.findViewById<TextView>(R.id.rtDetail)
        val note = view.findViewById<TextView>(R.id.rtNote)
        val type = if (item.type == "INCOME") "Pemasukan" else "Pengeluaran"
        detail.text = "${rupiah(item.amount)} · $type · ${item.category} · hari ${item.day}"
        note.text = item.note.ifBlank { "Tanpa catatan" }
        view.findViewById<Button>(R.id.rtEdit).setOnClickListener { showDialog(item) }
        view.findViewById<Button>(R.id.rtDelete).setOnClickListener { confirmDelete(item) }
        container.addView(view)
      }
    }
  }

  private fun showDialog(existing: RecurringTransaction?) {
    val amount = EditText(this).apply {
      hint = "Rp"
      inputType = android.text.InputType.TYPE_CLASS_NUMBER
      setText(existing?.amount?.toString() ?: "")
    }
    val note = EditText(this).apply {
      hint = "Catatan"
      setText(existing?.note ?: "")
    }
    val day = NumberPicker(this).apply {
      minValue = 1
      maxValue = 31
      value = existing?.day ?: 1
    }
    val category = Spinner(this)
    val income = android.widget.RadioButton(this).apply {
      text = "Pemasukan"
      isChecked = existing?.type != "EXPENSE"
    }
    val expense = android.widget.RadioButton(this).apply {
      text = "Pengeluaran"
      isChecked = existing?.type == "EXPENSE"
    }
    val typeGroup = RadioGroup(this).apply {
      orientation = RadioGroup.HORIZONTAL
      addView(income)
      addView(expense)
    }

    fun bindCategories() {
      val list = if (income.isChecked) {
        CategoryStore.incomes(this@RecurringActivity)
      } else {
        CategoryStore.expenses(this@RecurringActivity)
      }
      category.adapter = ArrayAdapter(
        this@RecurringActivity,
        android.R.layout.simple_spinner_dropdown_item,
        list
      )
      val index = list.indexOf(existing?.category).coerceAtLeast(0)
      category.setSelection(index)
    }

    income.setOnCheckedChangeListener { _, _ -> bindCategories() }
    expense.setOnCheckedChangeListener { _, _ -> bindCategories() }
    bindCategories()

    val view = LinearLayout(this).apply {
      orientation = LinearLayout.VERTICAL
      setPadding(48, 24, 48, 24)
      addView(amount)
      addView(note)
      addView(typeGroup)
      addView(TextView(this@RecurringActivity).apply { text = "Hari" })
      addView(day)
      addView(TextView(this@RecurringActivity).apply { text = "Kategori" })
      addView(category)
    }

    android.app.AlertDialog.Builder(this)
      .setTitle(if (existing == null) "Tambah Jadwal" else "Ubah Jadwal")
      .setView(view)
      .setPositiveButton("Simpan") { _, _ ->
        val value = amount.text.toString().toLongOrNull()
        if (value == null || value <= 0) {
          toast("Masukkan jumlah valid")
          return@setPositiveButton
        }
        val item = RecurringTransaction(
          id = existing?.id ?: 0L,
          amount = value,
          type = if (income.isChecked) "INCOME" else "EXPENSE",
          category = category.selectedItem.toString(),
          note = note.text.toString(),
          day = day.value,
          active = true,
          lastMonth = existing?.lastMonth
        )
        lifecycleScope.launch {
          repo.saveRecurring(item)
          load()
        }
      }
      .setNegativeButton("Batal", null)
      .show()
  }

  private fun confirmDelete(item: RecurringTransaction) {
    android.app.AlertDialog.Builder(this)
      .setTitle("Hapus jadwal?")
      .setMessage("Jadwal ini akan dihapus. Transaksi yang sudah dibuat tidak ikut terhapus.")
      .setPositiveButton("Hapus") { _, _ ->
        lifecycleScope.launch {
          repo.deleteRecurring(item.id)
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