package id.prtflio.finance

import android.content.Context
import android.os.Handler
import android.os.Looper

object AutoLock {
  private const val PREFS = "settings"
  private const val KEY_DELAY = "lock_delay_ms"
  private val handler = Handler(Looper.getMainLooper())
  private var pending: Runnable? = null

  fun delayMs(context: Context): Long =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .getLong(KEY_DELAY, 5 * 60 * 1000L)

  fun setDelay(context: Context, delayMs: Long) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
      .edit()
      .putLong(KEY_DELAY, delayMs)
      .apply()
  }

  fun onStop(context: Context) {
    val runnable = Runnable { AppLock.unlocked = false }
    pending = runnable
    handler.postDelayed(runnable, delayMs(context))
  }

  fun onStart() {
    pending?.let { handler.removeCallbacks(it) }
    pending = null
  }
}