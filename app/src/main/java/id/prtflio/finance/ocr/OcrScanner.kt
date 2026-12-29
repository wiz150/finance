package id.prtflio.finance.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class OcrScanner(private val context: Context) {
  private val recognizer: TextRecognizer =
    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

  suspend fun recognize(file: File): String = suspendCancellableCoroutine { continuation ->
    val image = InputImage.fromFilePath(context, Uri.fromFile(file))
    recognizer.process(image)
      .addOnSuccessListener { result -> continuation.resume(result.text) }
      .addOnFailureListener { error -> continuation.resumeWithException(error) }
  }

  fun close() {
    recognizer.close()
  }
}
