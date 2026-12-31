package id.prtflio.finance

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner

class FinanceApp : Application() {
  override fun onCreate() {
    super.onCreate()
    ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
      override fun onStop(owner: LifecycleOwner) {
        AutoLock.onStop(this@FinanceApp)
      }

      override fun onStart(owner: LifecycleOwner) {
        AutoLock.onStart()
      }
    })
  }
}