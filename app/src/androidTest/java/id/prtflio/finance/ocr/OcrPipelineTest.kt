package id.prtflio.finance.ocr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class OcrPipelineTest {

  @Test
  fun recognizesSyntheticPayslip() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val file = File(context.cacheDir, "test_payslip.png")
    createTextImage(
      file,
      listOf(
        "SLIP GAJI",
        "Gaji bersih Rp 12.500.000",
        "Tanggal 30/12/2026"
      )
    )

    val text = runBlocking {
      val scanner = OcrScanner(context)
      try {
        scanner.recognize(file)
      } finally {
        scanner.close()
      }
    }

    val parsed = OcrParser.parseOcr(text)
    assertEquals(12_500_000L, parsed.amount)
    assertEquals(LocalDate.of(2026, 12, 30), parsed.date)
    assertEquals("INCOME", parsed.type)
    file.delete()
  }

  private fun createTextImage(file: File, lines: List<String>) {
    val bitmap = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.WHITE)
    val paint = Paint().apply {
      color = Color.BLACK
      textSize = 54f
      setAntiAlias(true)
    }
    var y = 140f
    lines.forEach {
      canvas.drawText(it, 80f, y, paint)
      y += 120f
    }
    FileOutputStream(file).use { out ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
  }
}
