package id.prtflio.finance

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import androidx.activity.ComponentActivity
import java.time.YearMonth

class SettingsActivity : ComponentActivity() {
  private val options = listOf(
    "Segera" to 0L,
    "30 detik" to 30_000L,
    "1 menit" to 60_000L,
    "5 menit" to 300_000L
  )

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_settings)

    val spinner = findViewById<Spinner>(R.id.spinnerLock)
    spinner.adapter = ArrayAdapter(
      this,
      android.R.layout.simple_spinner_dropdown_item,
      options.map { it.first }
    )
    val current = AutoLock.delayMs(this)
    spinner.setSelection(options.indexOfFirst { it.second == current }.coerceAtLeast(0))
    spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
      override fun onItemSelected(
        parent: AdapterView<*>?,
        view: View?,
        position: Int,
        id: Long
      ) {
        AutoLock.setDelay(this@SettingsActivity, options[position].second)
      }

      override fun onNothingSelected(parent: AdapterView<*>?) = Unit
    }

    findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
  }
}