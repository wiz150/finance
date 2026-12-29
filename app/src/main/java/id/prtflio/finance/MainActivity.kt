package id.prtflio.finance

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import id.prtflio.finance.data.FinanceRepository
import id.prtflio.finance.data.Transaction
import id.prtflio.finance.ui.TransactionAdapter
import id.prtflio.finance.ui.rupiah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.time.LocalDate
import java.time.YearMonth

class MainActivity : ComponentActivity() {

  private lateinit var repo: FinanceRepository
  private lateinit var adapter: TransactionAdapter
  private lateinit var tvBalance: TextView
  private lateinit var tvMonth: TextView
  private lateinit var tvEmpty: TextView
  private lateinit var recycler: RecyclerView

  private val exportLauncher = registerForActivityResult(
    ActivityResultContracts.CreateDocument("text/csv")
  ) { uri ->
    if (uri == null) return@registerForActivityResult
    lifecycleScope.launch {
      val ok = writeExport(uri)
      Toast.makeText(
        this@MainActivity,
        if (ok) "CSV berhasil disimpan" else "Gagal menulis CSV",
        Toast.LENGTH_SHORT
      ).show()
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)

    repo = FinanceRepository.create(this)
    tvBalance = findViewById(R.id.tvBalance)
    tvMonth = findViewById(R.id.tvMonth)
    tvEmpty = findViewById(R.id.tvEmpty)
    recycler = findViewById(R.id.recycler)

    adapter = TransactionAdapter { transaction ->
      startActivity(
        Intent(this, EditActivity::class.java).putExtra("editId", transaction.id)
      )
    }
    recycler.layoutManager = LinearLayoutManager(this)
    recycler.adapter = adapter

    findViewById<Button>(R.id.btnScan).setOnClickListener {
      startActivity(
        Intent(this, EditActivity::class.java).putExtra("mode", "scan")
      )
    }
    findViewById<Button>(R.id.btnManual).setOnClickListener {
      startActivity(
        Intent(this, EditActivity::class.java).putExtra("mode", "manual")
      )
    }
    findViewById<Button>(R.id.btnExport).setOnClickListener {
      exportLauncher.launch("finance-export-${LocalDate.now()}.csv")
    }

    load()
  }

  override fun onResume() {
    super.onResume()
    load()
  }

  private fun load() {
    lifecycleScope.launch {
      val list = repo.getAll()
      val balance = repo.balance()
      val prefix = YearMonth.now().toString() + "%"
      val (income, expense) = repo.monthSummary(prefix)
      tvBalance.text = "Saldo ${rupiah(balance)}"
      tvMonth.text = "Bulan ini: ${rupiah(income)} / ${rupiah(expense)}"
      adapter.submitList(list)
      val empty = list.isEmpty()
      tvEmpty.visibility = if (empty) View.VISIBLE else View.GONE
      recycler.visibility = if (empty) View.GONE else View.VISIBLE
    }
  }

  private suspend fun writeExport(uri: Uri): Boolean {
    return withContext(Dispatchers.IO) {
      try {
        val list = repo.getAll()
        val output = contentResolver.openOutputStream(uri) ?: return@withContext false
        OutputStreamWriter(output, Charsets.UTF_8).use { writer ->
          writer.write("tanggal,tipe,jumlah_rupiah,kategori,catatan,foto\n")
          list.forEach { t ->
            val row = listOf(
              t.date,
              if (t.type == "INCOME") "Pemasukan" else "Pengeluaran",
              t.amount.toString(),
              t.category,
              t.note,
              t.imagePath ?: ""
            ).joinToString(",") { csvEscape(it) }
            writer.write(row)
            writer.write("\n")
          }
          writer.flush()
        }
        true
      } catch (e: Exception) {
        false
      }
    }
  }

  private fun csvEscape(value: String): String {
    val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
    return if (needsQuote) "\"" + value.replace("\"", "\"\"") + "\"" else value
  }
}
