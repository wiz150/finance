package id.prtflio.finance

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import id.prtflio.finance.data.CategoryStore
import id.prtflio.finance.data.FinanceRepository
import id.prtflio.finance.data.ImageStore
import id.prtflio.finance.data.Transaction
import id.prtflio.finance.ocr.OcrParser
import id.prtflio.finance.ocr.OcrScanner
import id.prtflio.finance.ocr.ParsedOcr
import id.prtflio.finance.ui.formatDate
import id.prtflio.finance.ui.rupiah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.util.UUID

class EditActivity : ComponentActivity() {

  private lateinit var repo: FinanceRepository
  private lateinit var etAmount: EditText
  private lateinit var etNote: EditText
  private lateinit var spinnerCategory: Spinner
  private lateinit var rgType: RadioGroup
  private lateinit var radioIncome: RadioButton
  private lateinit var radioExpense: RadioButton
  private lateinit var tvDate: Button
  private lateinit var imagePreview: ImageView
  private lateinit var tvOcrStatus: TextView
  private lateinit var btnSave: Button
  private lateinit var btnDelete: Button

  private var editId: Long = 0L
  private var selectedDate: LocalDate = LocalDate.now()
  private var currentImagePath: String? = null
  private var existing: Transaction? = null
  private var busy = false
  private var lockStarted = false
  private var pendingCameraFile: File? = null

  private val galleryLauncher = registerForActivityResult(
    ActivityResultContracts.GetContent()
  ) { uri ->
    if (uri != null) loadFromUri(uri)
  }

  private val cameraLauncher = registerForActivityResult(
    ActivityResultContracts.TakePicture()
  ) { success ->
    val file = pendingCameraFile
    pendingCameraFile = null
    if (success && file != null && file.exists() && file.length() > 0) {
      currentImagePath = file.absolutePath
      showImage(file.absolutePath)
    } else {
      file?.delete()
      tvOcrStatus.text = "Kamera dibatalkan."
      tvOcrStatus.visibility = View.VISIBLE
    }
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_edit)

    repo = FinanceRepository.create(this)
    editId = savedInstanceState?.getLong("editId") ?: intent.getLongExtra("editId", 0L)
    selectedDate = LocalDate.now()

    etAmount = findViewById(R.id.etAmount)
    etNote = findViewById(R.id.etNote)
    spinnerCategory = findViewById(R.id.spinnerCategory)
    rgType = findViewById(R.id.rgType)
    radioIncome = findViewById(R.id.radioIncome)
    radioExpense = findViewById(R.id.radioExpense)
    tvDate = findViewById(R.id.tvDate)
    imagePreview = findViewById(R.id.imagePreview)
    tvOcrStatus = findViewById(R.id.tvOcrStatus)
    btnSave = findViewById(R.id.btnSave)
    btnDelete = findViewById(R.id.btnDelete)

    rgType.setOnCheckedChangeListener { _, _ -> updateCategories() }
    tvDate.setOnClickListener { showDatePicker() }

    findViewById<Button>(R.id.btnCamera).setOnClickListener { takePhoto() }
    findViewById<Button>(R.id.btnGallery).setOnClickListener {
      galleryLauncher.launch("image/*")
    }
    findViewById<Button>(R.id.btnClearImage).setOnClickListener {
      currentImagePath = null
      imagePreview.setImageDrawable(null)
      imagePreview.visibility = View.GONE
    }
    btnSave.setOnClickListener { save() }
    btnDelete.setOnClickListener { confirmDelete() }
    findViewById<android.widget.Button>(R.id.btnAddCategory).setOnClickListener { addCategory() }

    if (editId > 0L) {
      loadExisting()
    } else {
      updateDateButton()
      updateCategories()
    }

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

  private fun loadExisting() {
    lifecycleScope.launch {
      val transaction = repo.getById(editId)
      if (transaction == null) {
        toast("Transaksi tidak ditemukan")
        finish()
        return@launch
      }
      existing = transaction
      etAmount.setText(transaction.amount.toString())
      etNote.setText(transaction.note)
      selectedDate = LocalDate.parse(transaction.date)
      updateDateButton()
      radioIncome.isChecked = transaction.type == "INCOME"
      radioExpense.isChecked = transaction.type == "EXPENSE"
      updateCategories(transaction.category)
      currentImagePath = transaction.imagePath
      if (transaction.imagePath != null) showImage(transaction.imagePath)
      btnDelete.visibility = View.VISIBLE
    }
  }

  private fun showDatePicker() {
    val dialog = DatePickerDialog(
      this,
      { _, year, month, day ->
        selectedDate = LocalDate.of(year, month + 1, day)
        updateDateButton()
      },
      selectedDate.year,
      selectedDate.monthValue - 1,
      selectedDate.dayOfMonth
    )
    dialog.show()
  }

  private fun updateDateButton() {
    tvDate.text = formatDate(selectedDate.toString())
  }

  private fun updateCategories(preferred: String? = null) {
    val income = radioIncome.isChecked
    val options = if (income) CategoryStore.incomes(this) else CategoryStore.expenses(this)
    spinnerCategory.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, options)
    val index = if (preferred != null) options.indexOf(preferred) else -1
    spinnerCategory.setSelection(if (index >= 0) index else 0)
  }

  private fun addCategory() {
    val input = EditText(this).apply {
      hint = "Nama kategori"
      inputType = InputType.TYPE_CLASS_TEXT
    }
    val type = if (radioIncome.isChecked) "Pemasukan" else "Pengeluaran"
    android.app.AlertDialog.Builder(this)
      .setTitle("Tambah kategori $type")
      .setView(input)
      .setPositiveButton("Tambah") { _, _ ->
        val name = input.text.toString().trim()
        if (name.isEmpty()) {
          toast("Masukkan nama kategori")
          return@setPositiveButton
        }
        val existing = if (radioIncome.isChecked) CategoryStore.incomes(this) else CategoryStore.expenses(this)
        if (name in existing) {
          toast("Kategori sudah ada")
          return@setPositiveButton
        }
        if (radioIncome.isChecked) CategoryStore.addIncome(this, name) else CategoryStore.addExpense(this, name)
        updateCategories(name)
      }
      .setNegativeButton("Batal", null)
      .show()
  }

  private fun takePhoto() {
    val dir = File(filesDir, "receipts").apply { mkdirs() }
    val file = File(dir, "camera_${UUID.randomUUID()}.jpg")
    pendingCameraFile = file
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    cameraLauncher.launch(uri)
  }

  private fun loadFromUri(uri: Uri) {
    if (busy) return
    busy = true
    btnSave.isEnabled = false
    tvOcrStatus.visibility = View.VISIBLE
    tvOcrStatus.text = "Membaca teks dari foto..."

    lifecycleScope.launch {
      try {
        val file = withContext(Dispatchers.IO) {
          ImageStore.saveFromUri(this@EditActivity, uri)
        }
        currentImagePath = file.absolutePath
        showImage(file.absolutePath)

        val text = withContext(Dispatchers.IO) {
          val scanner = OcrScanner(this@EditActivity)
          try {
            scanner.recognize(file)
          } finally {
            scanner.close()
          }
        }
        applyParsed(OcrParser.parseOcr(text))
        tvOcrStatus.text = "OCR selesai. Periksa jumlah, tanggal, dan tipe sebelum menyimpan."
      } catch (e: Exception) {
        tvOcrStatus.text = "Gagal membaca foto: ${e.message ?: "unknown"}"
      } finally {
        busy = false
        btnSave.isEnabled = true
      }
    }
  }

  private fun applyParsed(parsed: ParsedOcr) {
    parsed.type?.let {
      radioIncome.isChecked = it == "INCOME"
      radioExpense.isChecked = it == "EXPENSE"
    }
    parsed.date?.let {
      selectedDate = it
      updateDateButton()
    }
    parsed.amount?.let {
      etAmount.setText(it.toString())
    }
    if (!parsed.note.isNullOrBlank()) {
      etNote.setText(parsed.note)
    }
    updateCategories()
    val desiredCategory = if (radioIncome.isChecked) "Gaji" else "Belanja"
    val adapter = spinnerCategory.adapter as? ArrayAdapter<String> ?: return
    val index = adapter.getPosition(desiredCategory)
    if (index >= 0) spinnerCategory.setSelection(index)

    if (parsed.candidates.size > 1) {
      showAmountDialog(parsed.candidates, parsed.amount)
    }
  }

  private fun showAmountDialog(candidates: List<Long>, selected: Long?) {
    val choices = (listOfNotNull(selected) + candidates).distinct().sortedDescending()
    val items = choices.map { rupiah(it) }.toTypedArray()
    android.app.AlertDialog.Builder(this)
      .setTitle("Pilih jumlah dari OCR")
      .setItems(items) { _, which -> etAmount.setText(choices[which].toString()) }
      .setNegativeButton("Batal", null)
      .show()
  }

  private fun save() {
    if (busy) return
    val amount = etAmount.text.toString().toLongOrNull()
    if (amount == null || amount <= 0L) {
      etAmount.error = "Masukkan jumlah lebih dari 0"
      return
    }
    val type = if (radioIncome.isChecked) "INCOME" else "EXPENSE"
    val category = spinnerCategory.selectedItem?.toString() ?: "Lainnya"
    val note = etNote.text.toString().trim()
    val transaction = Transaction(
      id = editId,
      date = selectedDate.toString(),
      type = type,
      amount = amount,
      category = category,
      note = note,
      imagePath = currentImagePath,
      createdAt = existing?.createdAt ?: System.currentTimeMillis()
    )
    lifecycleScope.launch {
      repo.save(transaction)
      setResult(RESULT_OK)
      finish()
    }
  }

  private fun confirmDelete() {
    val transaction = existing ?: return
    android.app.AlertDialog.Builder(this)
      .setTitle("Hapus transaksi")
      .setMessage("Yakin ingin menghapus transaksi ini?")
      .setPositiveButton("Hapus") { _, _ ->
        lifecycleScope.launch {
          repo.delete(transaction)
          setResult(RESULT_OK)
          finish()
        }
      }
      .setNegativeButton("Batal", null)
      .show()
  }

  private fun showImage(path: String) {
    val bitmap: Bitmap? = ImageStore.loadBitmap(path)
    if (bitmap != null) {
      imagePreview.setImageBitmap(bitmap)
      imagePreview.visibility = View.VISIBLE
    } else {
      imagePreview.visibility = View.GONE
    }
  }

  private fun toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
  }
}
