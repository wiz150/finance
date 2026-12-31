package id.prtflio.finance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvImportTest {

  @Test
  fun parsesExportCsvWithQuotedComma() {
    val csv = """
      tanggal,tipe,jumlah_rupiah,kategori,catatan,foto
      2026-12-31,Pengeluaran,25000,Belanja,"uji, belanja",
      2026-12-30,Pemasukan,500000,Gaji,Gaji,
    """.trimIndent()

    val result = CsvImport.parse(csv)

    assertEquals(2, result.rows.size)
    assertEquals(0, result.skipped)
    assertEquals(LocalDate.of(2026, 12, 31), result.rows[0].date)
    assertEquals("EXPENSE", result.rows[0].type)
    assertEquals(25_000L, result.rows[0].amount)
    assertEquals("Belanja", result.rows[0].category)
    assertEquals("uji, belanja", result.rows[0].note)
    assertEquals(LocalDate.of(2026, 12, 30), result.rows[1].date)
    assertEquals("INCOME", result.rows[1].type)
    assertEquals(500_000L, result.rows[1].amount)
  }

  @Test
  fun parsesIndonesianDateAndRpAmount() {
    val csv = """
      tanggal,tipe,jumlah_rupiah,kategori,catatan,foto
      31/12/2026,Pengeluaran,"Rp 12.500",Transport,"bensin, olah",
    """.trimIndent()

    val result = CsvImport.parse(csv)

    assertEquals(1, result.rows.size)
    assertEquals(LocalDate.of(2026, 12, 31), result.rows[0].date)
    assertEquals(12_500L, result.rows[0].amount)
    assertEquals("bensin, olah", result.rows[0].note)
  }

  @Test
  fun skipsRowsWithBadDateAmountOrType() {
    val csv = """
      tanggal,tipe,jumlah_rupiah,kategori,catatan,foto
      not-a-date,Pengeluaran,1000,Makan,x,
      2026-12-31,Pemasukan,abc,Makan,x,
      2026-12-31,Saldo,1000,Makan,x,
      2026-12-31,Pengeluaran,2000,Makan,ok,
    """.trimIndent()

    val result = CsvImport.parse(csv)

    assertEquals(1, result.rows.size)
    assertEquals(3, result.skipped)
    assertEquals("ok", result.rows[0].note)
  }

  @Test
  fun defaultsBlankCategoryAndKeepsEmptyNote() {
    val csv = """
      tanggal,tipe,jumlah_rupiah,kategori,catatan,foto
      2026-12-31,Pengeluaran,1000,,,
    """.trimIndent()

    val result = CsvImport.parse(csv)

    assertEquals(1, result.rows.size)
    assertEquals("Lainnya", result.rows[0].category)
    assertEquals("", result.rows[0].note)
    assertTrue(result.rows[0].note.isEmpty())
  }
}