package id.prtflio.finance

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.hamcrest.Matchers.containsString

@RunWith(AndroidJUnit4::class)
class MainFlowTest {

  @Before
  fun clearDatabase() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    context.deleteDatabase("finance.db")
  }

  @Test
  fun addManualExpenseUpdatesBalance() {
    ActivityScenario.launch(MainActivity::class.java).use {
      onView(withId(R.id.btnManual)).perform(click())
      onView(withId(R.id.etAmount)).perform(typeText("25000"), closeSoftKeyboard())
      onView(withId(R.id.etNote)).perform(typeText("uji belanja"))
      onView(withId(R.id.btnSave)).perform(scrollTo(), click())
      onView(withId(R.id.tvBalance))
        .check(matches(withText(containsString("-25.000"))))
    }
  }
}
