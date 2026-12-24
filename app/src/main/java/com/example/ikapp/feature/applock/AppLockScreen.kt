package com.example.ikapp.feature.applock

import android.app.Activity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ikapp.core.designsystem.IkappIcons
import com.example.ikapp.core.designsystem.PastelGradientBackground
import com.example.ikapp.core.security.SecurityManager
import com.example.ikapp.ui.theme.ErrorRose
import com.example.ikapp.ui.theme.InkPrimary
import com.example.ikapp.ui.theme.InkSecondary
import com.example.ikapp.ui.theme.PrimaryCoral
import com.example.ikapp.ui.theme.PrimaryCoralSoft
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

enum class PinScreenMode {
    VERIFY,
    SETUP
}

/**
 * 4 haneli PIN ve Biyometrik kilit ekranı (doğrulama + kurulum).
 */
@Composable
fun AppLockScreen(
    mode: PinScreenMode,
    securityManager: SecurityManager,
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onPinCreated: (String) -> Unit,
    onUnlocked: () -> Unit,
    onCancelSetup: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var enteredPin by remember { mutableStateOf("") }
    var firstSetupPin by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    val shakeX = remember { Animatable(0f) }

    val showBioButton = mode == PinScreenMode.VERIFY &&
        biometricEnabled &&
        securityManager.canUseBiometrics() &&
        activity != null

    // Kilit açıldığında biyometrik doğrulamayı otomatik teklif et
    LaunchedEffect(showBioButton) {
        if (showBioButton) {
            securityManager.showBiometricPrompt(
                activity = activity,
                onSuccess = onUnlocked,
                onError = { /* PIN ile devam edilebilir */ }
            )
        }
    }

    fun triggerErrorShake(message: String) {
        errorText = message
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            listOf(18f, -18f, 12f, -12f, 6f, 0f).forEach { target ->
                shakeX.animateTo(target, tween(45))
            }
        }
    }

    fun onDigitPressed(digit: String) {
        if (enteredPin.length >= 4) return
        errorText = null
        val updated = enteredPin + digit
        enteredPin = updated

        if (updated.length == 4) {
            if (mode == PinScreenMode.VERIFY) {
                if (onVerifyPin(updated)) {
                    failedAttempts = 0
                    onUnlocked()
                } else {
                    failedAttempts += 1
                    enteredPin = ""
                    triggerErrorShake(
                        if (failedAttempts >= 5) "Çok fazla hatalı deneme, tekrar dene."
                        else "Hatalı PIN kodu"
                    )
                }
            } else {
                val first = firstSetupPin
                if (first == null) {
                    firstSetupPin = updated
                    enteredPin = ""
                } else if (first == updated) {
                    onPinCreated(updated)
                } else {
                    firstSetupPin = null
                    enteredPin = ""
                    triggerErrorShake("PIN kodları eşleşmedi, baştan gir.")
                }
            }
        }
    }

    val titleText = when {
        mode == PinScreenMode.VERIFY -> "Kilidi Aç"
        firstSetupPin == null -> "4 Haneli PIN Oluştur"
        else -> "PIN Kodunu Tekrar Gir"
    }
    val subtitleText = when {
        mode == PinScreenMode.VERIFY -> "Özel anılarına erişmek için PIN kodunu gir."
        firstSetupPin == null -> "Anılarını ve fotoğraflarını koru."
        else -> "Doğrulamak için aynı kodu tekrar yaz."
    }

    PastelGradientBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (mode == PinScreenMode.SETUP && onCancelSetup != null) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onCancelSetup) {
                        Text("Vazgeç", color = InkSecondary)
                    }
                }
            } else {
                Spacer(Modifier.height(32.dp))
            }

            Spacer(Modifier.weight(0.5f))

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(PrimaryCoralSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = IkappIcons.Lock,
                    contentDescription = null,
                    tint = PrimaryCoral,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(Modifier.height(20.dp))
            Text(text = titleText, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(6.dp))
            Text(text = subtitleText, style = MaterialTheme.typography.bodyMedium)

            Spacer(Modifier.height(28.dp))

            // PIN Noktaları
            Row(
                modifier = Modifier.offset { IntOffset(shakeX.value.roundToInt(), 0) },
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                repeat(4) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (filled) PrimaryCoral else Color.White.copy(alpha = 0.7f))
                            .border(1.5.dp, if (filled) PrimaryCoral else PrimaryCoral.copy(alpha = 0.35f), CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = errorText.orEmpty(),
                style = MaterialTheme.typography.labelMedium.copy(color = ErrorRose),
                modifier = Modifier.height(20.dp)
            )

            Spacer(Modifier.weight(0.6f))

            // Sayısal Tuş Takımı
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        row.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                onClick = { onDigitPressed(digit) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBioButton) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(PrimaryCoralSoft)
                                .clickable {
                                    securityManager.showBiometricPrompt(
                                        activity = activity,
                                        onSuccess = onUnlocked,
                                        onError = { msg -> errorText = msg }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IkappIcons.Fingerprint,
                                contentDescription = "Biyometrik doğrula",
                                tint = PrimaryCoral,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.size(72.dp))
                    }

                    PinKeyButton(
                        label = "0",
                        onClick = { onDigitPressed("0") }
                    )

                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IkappIcons.Backspace,
                            contentDescription = "Sil",
                            tint = InkSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .shadow(4.dp, CircleShape, ambientColor = Color(0x1EC88EA6))
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
    }
}
