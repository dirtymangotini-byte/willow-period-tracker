package com.mangotini.willow.ui

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.mangotini.willow.LockUiState
import com.mangotini.willow.R
import com.mangotini.willow.security.PinLock
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.theme.WillowColors

/**
 * Full-screen lock shown on open and after the idle time. Unlocks with the PIN, or with the
 * phone's own fingerprint or face prompt when the user turned that on.
 */
@Composable
fun AppLockScreen(
    lock: LockUiState,
    onTryPin: (String) -> Boolean,
    onBiometricUnlocked: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val prompt = remember(activity) {
        activity?.let { act ->
            BiometricPrompt(
                act,
                ContextCompat.getMainExecutor(act),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onBiometricUnlocked()
                    }
                }
            )
        }
    }

    val bioTitle = stringResource(R.string.lock_biometric_title)
    val bioSubtitle = stringResource(R.string.lock_biometric_subtitle)
    val bioNegative = stringResource(R.string.lock_biometric_negative)
    val wrongPin = stringResource(R.string.lock_wrong_pin)

    fun showBiometric() {
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(bioTitle)
            .setSubtitle(bioSubtitle)
            .setNegativeButtonText(bioNegative)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        runCatching { prompt?.authenticate(info) }
    }

    // Offer the phone's biometric prompt straight away when it is turned on.
    LaunchedEffect(lock.biometricAvailable) {
        if (lock.biometricAvailable) showBiometric()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WillowColors.Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LogoMark(modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.lock_title),
            style = MaterialTheme.typography.headlineMedium,
            color = WillowColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Text(
            text = stringResource(R.string.lock_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp)
        )
        Spacer(modifier = Modifier.height(22.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = { input ->
                pin = input.filter { it.isDigit() }.take(PinLock.MAX_PIN_LENGTH)
                error = null
            },
            label = { Text(stringResource(R.string.lock_pin_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            isError = error != null,
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                if (onTryPin(pin)) {
                    pin = ""
                    error = null
                } else {
                    pin = ""
                    error = wrongPin
                }
            },
            enabled = pin.length >= PinLock.MIN_PIN_LENGTH,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text(stringResource(R.string.lock_unlock))
        }
        if (lock.biometricAvailable) {
            TextButton(
                onClick = { showBiometric() },
                modifier = Modifier.padding(top = 8.dp).height(48.dp)
            ) {
                Text(stringResource(R.string.lock_unlock_biometric), color = WillowColors.Plum)
            }
        }
        Text(
            text = stringResource(R.string.lock_forgot),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 22.dp)
        )
    }
}
