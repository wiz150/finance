package id.prtflio.finance

import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import id.prtflio.finance.security.PinVault

class LockActivity : FragmentActivity() {
  private lateinit var etPin: EditText
  private lateinit var etConfirm: EditText
  private lateinit var btnLock: Button
  private lateinit var btnBiometric: Button
  private lateinit var tvStatus: TextView
  private var setup = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    window.setFlags(
      WindowManager.LayoutParams.FLAG_SECURE,
      WindowManager.LayoutParams.FLAG_SECURE
    )
    setContentView(R.layout.activity_lock)
    etPin = findViewById(R.id.etPin)
    etConfirm = findViewById(R.id.etPinConfirm)
    btnLock = findViewById(R.id.btnLock)
    btnBiometric = findViewById(R.id.btnBiometric)
    tvStatus = findViewById(R.id.tvStatus)

    setup = !PinVault.hasPin(this)
    if (setup) {
      etConfirm.visibility = android.view.View.VISIBLE
      btnLock.text = "Setel PIN"
      tvStatus.text = "Buat PIN 4-6 digit untuk melindungi data."
      btnBiometric.visibility = android.view.View.GONE
    } else {
      etConfirm.visibility = android.view.View.GONE
      btnLock.text = "Buka"
      tvStatus.text = "Masukkan PIN untuk membuka aplikasi."
      val canBiometric = BiometricManager.from(this)
        .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
        BiometricManager.BIOMETRIC_SUCCESS
      if (canBiometric) {
        btnBiometric.visibility = android.view.View.VISIBLE
        btnBiometric.setOnClickListener { authenticateWithBiometric() }
      } else {
        btnBiometric.visibility = android.view.View.GONE
      }
    }

    btnLock.setOnClickListener { submit() }
  }

  private fun submit() {
    val pin = etPin.text.toString()
    if (!PinVault.isValidPin(pin)) {
      tvStatus.text = "PIN 4-6 digit angka"
      return
    }
    if (setup) {
      val confirm = etConfirm.text.toString()
      if (pin != confirm) {
        tvStatus.text = "Konfirmasi PIN tidak cocok"
        return
      }
      PinVault.setupPin(this, pin)
      AppLock.unlock()
      finish()
      return
    }

    if (PinVault.verifyPin(this, pin)) {
      AppLock.unlock()
      finish()
    } else {
      tvStatus.text = "PIN salah"
      etPin.setText("")
      etPin.requestFocus()
    }
  }

  private fun authenticateWithBiometric() {
    val promptInfo = BiometricPrompt.PromptInfo.Builder()
      .setTitle("Buka Finance")
      .setSubtitle("Gunakan sidikji/face")
      .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
      .setNegativeButtonText("PIN")
      .build()

    BiometricPrompt(
      this,
      ContextCompat.getMainExecutor(this),
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          AppLock.unlock()
          finish()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          tvStatus.text = errString.toString()
        }
      }
    ).authenticate(promptInfo)
  }

  @Deprecated("Use OnBackPressedDispatcher")
  override fun onBackPressed() {
    moveTaskToBack(true)
  }
}