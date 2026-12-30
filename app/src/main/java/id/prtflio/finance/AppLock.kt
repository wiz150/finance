package id.prtflio.finance

object AppLock {
  @Volatile
  var unlocked = false

  fun unlock() {
    unlocked = true
  }

  fun lock() {
    unlocked = false
  }
}