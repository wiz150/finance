package id.prtflio.finance.security

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinVault {
  private const val PREFS = "lock"
  private const val KEY_SALT = "salt"
  private const val KEY_HASH = "hash"
  private const val ITERATIONS = 120_000

  fun hasPin(context: Context): Boolean =
    prefs(context).contains(KEY_HASH)

  fun isValidPin(pin: String): Boolean = isPin(pin)

  fun setupPin(context: Context, pin: String) {
    require(isPin(pin)) { "PIN must be 4-6 digits" }
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    prefs(context).edit()
      .putString(KEY_SALT, hex(salt))
      .putString(KEY_HASH, hash(pin, salt))
      .apply()
  }

  fun verifyPin(context: Context, pin: String): Boolean {
    if (!hasPin(context) || !isPin(pin)) return false
    val saltHex = prefs(context).getString(KEY_SALT, "") ?: return false
    val expected = prefs(context).getString(KEY_HASH, "") ?: return false
    if (saltHex.length != 32) return false
    val salt = hexToBytes(saltHex)
    return MessageDigest.isEqual(
      hash(pin, salt).toByteArray(),
      expected.toByteArray()
    )
  }

  private fun isPin(pin: String): Boolean =
    pin.length in 4..6 && pin.all { it.isDigit() }

  private fun hash(pin: String, salt: ByteArray): String {
    val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256)
    val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
      .generateSecret(spec)
      .encoded
    spec.clearPassword()
    return hex(derived)
  }

  private fun hex(bytes: ByteArray): String = buildString {
    for (b in bytes) append("%02x".format(b.toInt() and 0xff))
  }

  private fun hexToBytes(hex: String): ByteArray {
    val clean = hex.lowercase()
    val out = ByteArray(clean.length / 2)
    for (i in out.indices) {
      out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
    }
    return out
  }

  private fun prefs(context: Context) =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}