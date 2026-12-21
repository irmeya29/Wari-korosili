package com.example.ui.security

import android.content.Context
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CoralError
import com.example.ui.theme.DarkOrangePrimary
import com.example.ui.theme.OnDarkMuted
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhiteSurface

enum class PinLockMode {
    UNLOCK,
    CREATE_PIN,
    VERIFY_TO_DISABLE
}

@Composable
fun PinLockScreen(
    mode: PinLockMode,
    canUseBiometric: Boolean = false,
    onVerifyPin: (String) -> Boolean,
    onPinCreated: (String) -> Unit = {},
    onUnlocked: () -> Unit = {},
    onCancel: (() -> Unit)? = null,
    onForgotPinSignOut: (() -> Unit)? = null
) {
    if (onCancel != null) {
        BackHandler(onBack = onCancel)
    }

    val context = LocalContext.current
    var entered by remember(mode) { mutableStateOf("") }
    var firstPin by remember(mode) { mutableStateOf<String?>(null) }
    var errorText by remember(mode) { mutableStateOf<String?>(null) }

    val triggerBiometric: () -> Unit = {
        if (canUseBiometric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            launchNativeBiometricPrompt(
                context = context,
                onSuccess = onUnlocked,
                onError = { msg -> errorText = msg }
            )
        }
    }

    LaunchedEffect(mode, canUseBiometric) {
        if (mode == PinLockMode.UNLOCK && canUseBiometric) {
            triggerBiometric()
        }
    }

    val titleText = when (mode) {
        PinLockMode.UNLOCK -> "Déverrouiller Korosili"
        PinLockMode.CREATE_PIN -> if (firstPin == null) "Créer un code PIN" else "Confirmez le code PIN"
        PinLockMode.VERIFY_TO_DISABLE -> "Confirmez votre code PIN"
    }

    val subtitleText = when (mode) {
        PinLockMode.UNLOCK -> "Saisissez votre code à 4 chiffres pour accéder à vos comptes."
        PinLockMode.CREATE_PIN -> if (firstPin == null) {
            "Protégez vos soldes et opérations à chaque ouverture."
        } else {
            "Saisissez à nouveau les 4 chiffres pour valider."
        }
        PinLockMode.VERIFY_TO_DISABLE -> "Saisissez votre code actuel pour désactiver le verrouillage."
    }

    fun handleDigit(digit: String) {
        if (entered.length >= 4) return
        errorText = null
        val next = entered + digit
        entered = next
        if (next.length == 4) {
            when (mode) {
                PinLockMode.UNLOCK, PinLockMode.VERIFY_TO_DISABLE -> {
                    if (onVerifyPin(next)) {
                        entered = ""
                        onUnlocked()
                    } else {
                        errorText = "Code PIN incorrect. Réessayez."
                        entered = ""
                    }
                }
                PinLockMode.CREATE_PIN -> {
                    val savedFirst = firstPin
                    if (savedFirst == null) {
                        firstPin = next
                        entered = ""
                    } else if (savedFirst == next) {
                        entered = ""
                        firstPin = null
                        onPinCreated(next)
                    } else {
                        errorText = "Les deux codes ne correspondent pas. Recommencez."
                        firstPin = null
                        entered = ""
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PitchBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("pin_lock_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (onCancel != null) {
                    IconButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("pin_cancel_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour",
                            tint = PureWhiteSurface
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CharcoalBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = DarkOrangePrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SÉCURITÉ KOROSILI",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhiteSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.size(48.dp))
            }

            // Center emblem + 4 PIN dots
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, DarkOrangePrimary),
                    modifier = Modifier.size(64.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_korosili_piggy_fg_1797851059823),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }

                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhiteSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnDarkMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 4-Digit PIN Indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("pin_dots_row")
                ) {
                    repeat(4) { index ->
                        val filled = index < entered.length
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (filled) DarkOrangePrimary else CharcoalSurface)
                        ) {
                            if (!filled) {
                                Surface(
                                    color = CharcoalSurface,
                                    shape = CircleShape,
                                    border = BorderStroke(1.5.dp, CharcoalBorder),
                                    modifier = Modifier.fillMaxSize()
                                ) {}
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier.height(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (errorText != null) {
                        Text(
                            text = errorText ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = CoralError,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Custom Flat Swiss Fintech Numeric Keypad
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { rowDigits ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        rowDigits.forEach { digit ->
                            PinDigitKey(
                                digit = digit,
                                onClick = { handleDigit(digit) }
                            )
                        }
                    }
                }

                // Bottom row: Biometric (if available) | 0 | Backspace
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (mode == PinLockMode.UNLOCK && canUseBiometric) {
                        Surface(
                            color = CharcoalSurface,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, DarkOrangePrimary),
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable(onClick = triggerBiometric)
                                .testTag("pin_biometric_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = "Déverrouiller par empreinte",
                                    tint = DarkOrangePrimary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(72.dp))
                    }

                    PinDigitKey(
                        digit = "0",
                        onClick = { handleDigit("0") }
                    )

                    Surface(
                        color = CharcoalSurface,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable(enabled = entered.isNotEmpty()) {
                                if (entered.isNotEmpty()) {
                                    entered = entered.dropLast(1)
                                    errorText = null
                                }
                            }
                            .testTag("pin_backspace_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Effacer",
                                tint = if (entered.isNotEmpty()) PureWhiteSurface else OnDarkMuted,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                if (mode == PinLockMode.UNLOCK && onForgotPinSignOut != null) {
                    TextButton(
                        onClick = onForgotPinSignOut,
                        modifier = Modifier.testTag("pin_forgot_signout_button")
                    ) {
                        Text(
                            text = "Code oublié ? Se déconnecter",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnDarkMuted
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: String,
    onClick: () -> Unit
) {
    Surface(
        color = CharcoalSurface,
        shape = CircleShape,
        border = BorderStroke(1.dp, CharcoalBorder),
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("pin_key_$digit")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                color = PureWhiteSurface
            )
        }
    }
}

@RequiresApi(Build.VERSION_CODES.P)
private fun launchNativeBiometricPrompt(
    context: Context,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    try {
        val executor = ContextCompat.getMainExecutor(context)
        val prompt = BiometricPrompt.Builder(context)
            .setTitle("Déverrouiller Korosili")
            .setSubtitle("Confirmez votre identité pour accéder à vos finances")
            .setNegativeButton("Utiliser le code PIN", executor) { _, _ -> }
            .build()

        prompt.authenticate(
            CancellationSignal(),
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED
                    ) {
                        onError(errString?.toString() ?: "Authentification biométrique indisponible.")
                    }
                }
            }
        )
    } catch (_: Exception) {
        onError("Utilisez votre code PIN à 4 chiffres.")
    }
}
