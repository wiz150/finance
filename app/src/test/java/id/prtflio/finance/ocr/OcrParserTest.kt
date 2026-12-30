package id.prtflio.finance.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OcrParserTest {

  @Test
  fun parsesPayslipIncome() {
    val text = """
      SLIP GAJI
      Nama: Dana
      Periode: 30/12/2026
      Gaji bersih Rp 12.500.000
      Pajak Rp 1.000.000
    """.trimIndent()

    val parsed = OcrParser.parseOcr(text)

    assertEquals(12_500_000L, parsed.amount)
    assertEquals(LocalDate.of(2026, 12, 30), parsed.date)
    assertEquals("INCOME", parsed.type)
    assertNotNull(parsed.note)
  }

  @Test
  fun parsesReceiptTotal() {
    val text = """
      MINI MARKET
      Tanggal 01/01/2026
      Subtotal Rp 20.000
      Pajak Rp 2.000
      TOTAL Rp 22.000
    """.trimIndent()

    val parsed = OcrParser.parseOcr(text)

    assertEquals(22_000L, parsed.amount)
    assertEquals(LocalDate.of(2026, 1, 1), parsed.date)
    assertEquals("EXPENSE", parsed.type)
    assertEquals("MINI MARKET", parsed.note)
  }

  @Test
  fun parsesRupiahWithDecimalZero() {
    val parsed = OcrParser.parseOcr("TOTAL Rp 12.500,00")
    assertEquals(12_500L, parsed.amount)
    assertEquals("EXPENSE", parsed.type)
  }

  @Test
  fun returnsNullWhenNoAmount() {
    val parsed = OcrParser.parseOcr("Halo, tidak ada angka di sini")
    assertNull(parsed.amount)
    assertTrue(parsed.candidates.isEmpty())
    assertNull(parsed.type)
  }

  @Test
  fun handlesTwoDigitYear() {
    val parsed = OcrParser.parseOcr("TOTAL Rp 5.000 tanggal 31/12/26")
    assertEquals(5_000L, parsed.amount)
    assertEquals(LocalDate.of(2026, 12, 31), parsed.date)
  }

  @Test
  fun ambiguousTypeIsNull() {
    val parsed = OcrParser.parseOcr("Rp 10.000")
    assertEquals(10_000L, parsed.amount)
    assertNull(parsed.type)
  }

  @Test
  fun skipsBarcodeLikeNote() {
    val parsed = OcrParser.parseOcr("516160626EXPOS29\nMINI MARKET\nTOTAL Rp 22.000")
    assertEquals("MINI MARKET", parsed.note)
    assertTrue(parsed.candidates.contains(22_000L))
  }
}