package id.prtflio.finance.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

object ImageStore {
  private const val MAX_DIM = 1600

  fun saveFromUri(context: Context, uri: Uri): File {
    val dir = File(context.filesDir, "receipts").apply { mkdirs() }
    val target = File(dir, "${UUID.randomUUID()}.jpg")
    val temp = File.createTempFile("ocr_", ".jpg", context.cacheDir)
    var saved = false
    try {
      val resolver = context.contentResolver
      val descriptor = resolver.openAssetFileDescriptor(uri, "r")
      if (descriptor != null) {
        descriptor.use { fd ->
          FileInputStream(fd.fileDescriptor).use { input ->
            temp.outputStream().use { out -> input.copyTo(out) }
          }
        }
      } else {
        val input = resolver.openInputStream(uri)
          ?: throw IOException("Tidak bisa membuka foto")
        input.use { it.copyTo(temp.outputStream()) }
      }
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(temp.absolutePath, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        throw IOException("Gambar kosong atau rusak")
      }

      val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIM, MAX_DIM)
      val options = BitmapFactory.Options().apply { inSampleSize = sample }
      val bitmap = BitmapFactory.decodeFile(temp.absolutePath, options)
        ?: throw IOException("Gagal membuka gambar")

      FileOutputStream(target).use { out ->
        if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) {
          target.delete()
          throw IOException("Gagal menyimpan foto")
        }
      }
      bitmap.recycle()
      saved = true
      return target
    } finally {
      temp.delete()
      if (!saved) target.delete()
    }
  }

  fun loadBitmap(path: String, maxDim: Int = 1200): Bitmap? {
    val file = File(path)
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim, maxDim)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, options)
  }

  private fun calculateInSampleSize(width: Int, height: Int, reqWidth: Int, reqHeight: Int): Int {
    if (width <= 0 || height <= 0) return 1
    var sample = 1
    while (width / (sample * 2) >= reqWidth && height / (sample * 2) >= reqHeight) {
      sample *= 2
    }
    return sample
  }
}
