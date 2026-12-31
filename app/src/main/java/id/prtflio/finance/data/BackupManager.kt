package id.prtflio.finance.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupTransaction(
  val id: Long,
  val date: String,
  val type: String,
  val amount: Long,
  val category: String,
  val note: String,
  val image: String?,
  val createdAt: Long
)

data class BackupData(
  val transactions: List<BackupTransaction>,
  val categories: Map<String, List<String>>
)

object BackupManager {
  fun write(
    output: OutputStream,
    transactions: List<Transaction>,
    categories: Map<String, List<String>>
  ) {
    ZipOutputStream(output).use { zip ->
      val root = JSONObject()
      root.put("version", 1)
      root.put("savedAt", System.currentTimeMillis())
      val array = JSONArray()
      transactions.forEach { t ->
        val item = JSONObject()
        item.put("id", t.id)
        item.put("date", t.date)
        item.put("type", t.type)
        item.put("amount", t.amount)
        item.put("category", t.category)
        item.put("note", t.note)
        item.put("image", t.imagePath?.let { File(it).name })
        item.put("createdAt", t.createdAt)
        array.put(item)
      }
      root.put("transactions", array)
      val categoriesJson = JSONObject()
      categories.forEach { (key, values) -> categoriesJson.put(key, JSONArray(values)) }
      root.put("categories", categoriesJson)
      zip.putNextEntry(ZipEntry("transactions.json"))
      zip.write(root.toString().toByteArray(Charsets.UTF_8))
      zip.closeEntry()

      transactions.forEach { t ->
        val path = t.imagePath ?: return@forEach
        val source = File(path)
        if (!source.exists()) return@forEach
        val name = source.name
        if (name.isEmpty()) return@forEach
        zip.putNextEntry(ZipEntry("images/$name"))
        source.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
      }
    }
  }

  fun read(input: InputStream): BackupData? {
    ZipInputStream(input).use { zip ->
      var json: InputStream? = null
      while (true) {
        val entry = zip.nextEntry ?: break
        if (entry.name == "transactions.json") {
          json = zip
          break
        }
        zip.closeEntry()
      }
      val text = json?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: return null
      val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
      val array = root.optJSONArray("transactions") ?: return null
      val transactions = buildList {
        for (i in 0 until array.length()) {
          val item = array.getJSONObject(i)
          add(
            BackupTransaction(
              id = item.optLong("id", 0L),
              date = item.optString("date"),
              type = item.optString("type"),
              amount = item.optLong("amount", 0L),
              category = item.optString("category"),
              note = item.optString("note"),
              image = item.optString("image").ifBlank { null },
              createdAt = item.optLong("createdAt", 0L)
            )
          )
        }
      }
      val categoriesRoot = root.optJSONObject("categories")
      val categories = if (categoriesRoot == null) {
        emptyMap()
      } else {
        listOf("expense", "income").associateWith { key ->
          categoriesRoot.optJSONArray(key)?.let { array ->
            buildList { for (i in 0 until array.length()) add(array.optString(i)) }
          } ?: emptyList()
        }
      }
      return BackupData(transactions, categories)
    }
  }

  suspend fun restore(
    context: Context,
    uri: Uri,
    data: BackupData,
    dao: TransactionDao
  ): Boolean {
    val receipts = File(context.filesDir, "receipts").apply { mkdirs() }
    receipts.listFiles()?.forEach { it.delete() }

    val restoredImages = mutableSetOf<String>()
    val opened = context.contentResolver.openInputStream(uri)
    if (opened == null) return false
    opened.use { input ->
      ZipInputStream(input).use { zip ->
        while (true) {
          val entry = zip.nextEntry ?: break
          if (entry.name.startsWith("images/")) {
            val name = File(entry.name).name
            if (name.isNotEmpty()) {
              val target = File(receipts, name)
              target.outputStream().use { out -> zip.copyTo(out) }
              restoredImages += name
            }
          }
          zip.closeEntry()
        }
      }
    }

    dao.deleteAll()
    data.transactions.forEach { item ->
      val image = item.image?.takeIf { it in restoredImages }
        ?.let { File(receipts, it).absolutePath }
      dao.insert(
        Transaction(
          id = item.id,
          date = item.date,
          type = item.type,
          amount = item.amount,
          category = item.category,
          note = item.note,
          imagePath = image,
          createdAt = item.createdAt
        )
      )
    }
    CategoryStore.restore(context, data.categories)
    return true
  }
}