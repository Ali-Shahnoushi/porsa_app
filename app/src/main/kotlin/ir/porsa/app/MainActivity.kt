package ir.porsa.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import ir.porsa.app.domain.model.ThemePreference
import ir.porsa.app.ui.theme.PorsaTheme
import ir.porsa.app.ui.viewmodel.AppRootViewModel

class MainActivity : FragmentActivity() {

    private var biometricErrorState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PorsaApplication

        setContent {
            val rootVm: AppRootViewModel = viewModel(
                factory = AppRootViewModel.factory(
                    assetsRepo = app.assetsRepository,
                    dbRepo = app.databaseRepository,
                    prefsRepo = app.preferencesRepository,
                ),
            )
            val prefs by rootVm.preferences.collectAsState()
            val darkTheme = when (prefs.themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            PorsaTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    PorsaAppNavigation(
                        rootViewModel = rootVm,
                        biometricFailedMessage = biometricErrorState.value,
                        onRequestBiometric = { onUnlocked ->
                            authenticateUser(onUnlocked)
                        },
                    )
                }
            }
        }
    }

    private fun authenticateUser(onUnlocked: () -> Unit) {
        val manager = BiometricManager.from(this)
        val authenticators =
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onUnlocked()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    biometricErrorState.value = null
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    biometricErrorState.value = "احراز هویت انجام نشد ($errString)"
                }

                override fun onAuthenticationFailed() {
                    biometricErrorState.value = "اثر انگشت یا رمز تایید نشد. دوباره تلاش کنید."
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("ورود امن به پُرسا")
            .setSubtitle("برای مشاهده آزمون‌ها و نتایج روان‌سنجی هویت خود را تایید کنید")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}
