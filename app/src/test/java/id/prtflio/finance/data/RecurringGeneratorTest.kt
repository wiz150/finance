package id.prtflio.finance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurringGeneratorTest {

  private fun recurring(
    day: Int,
    lastMonth: String? = null,
    active: Boolean = true,
    amount: Long = 500_000,
    type: String = "INCOME"
  ) = RecurringTransaction(
    amount = amount,
    type = type,
    category = "Gaji",
    note = "gaji bulanan",
    day = day,
    active = active,
    lastMonth = lastMonth
  )

  @Test
  fun generatesDueMonthlyRecurring() {
    val result = RecurringGenerator.generateDue(
      listOf(recurring(day = 5)),
      LocalDate.of(2026, 12, 15)
    )

    assertEquals(1, result.size)
    assertEquals("2026-12-05", result[0].transaction.date)
    assertEquals("INCOME", result[0].transaction.type)
    assertEquals(500_000L, result[0].transaction.amount)
    assertEquals("2026-12", result[0].updated.lastMonth)
  }

  @Test
  fun skipsWhenAlreadyGeneratedThisMonth() {
    val result = RecurringGenerator.generateDue(
      listOf(recurring(day = 5, lastMonth = "2026-12")),
      LocalDate.of(2026, 12, 15)
    )

    assertTrue(result.isEmpty())
  }

  @Test
  fun usesLastDayOfMonthWhenDayOutOfRange() {
    val result = RecurringGenerator.generateDue(
      listOf(recurring(day = 31)),
      LocalDate.of(2027, 2, 28)
    )

    assertEquals(1, result.size)
    assertEquals("2027-02-28", result[0].transaction.date)
  }

  @Test
  fun skipsInactive() {
    val result = RecurringGenerator.generateDue(
      listOf(recurring(day = 5, active = false)),
      LocalDate.of(2026, 12, 15)
    )

    assertTrue(result.isEmpty())
  }
}