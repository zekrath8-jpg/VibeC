package com.vibecomics.app.ui.lock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.graphicsLayer
import com.vibecomics.app.ui.components.ambientBreath
import com.vibecomics.app.ui.theme.LineStrong
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.ui.components.AuroraBackground
import com.vibecomics.app.ui.components.BrandMark
import com.vibecomics.app.ui.components.GhostButton
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.findActivity
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Danger
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1
import com.vibecomics.app.ui.theme.Surface2

fun isBiometricAvailable(context: android.content.Context): Boolean =
    runCatching {
        BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)

/** Full-screen lock: PIN keypad plus optional fingerprint / face unlock. */
@Composable
fun LockScreen(onUnlocked: () -> Unit) {
    val app = LocalApp.current
    val prefs = app.prefs
    val context = LocalContext.current
    val activity = context.findActivity()
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val canBio = remember { prefs.biometricUnlock && isBiometricAvailable(context) }
    val usePinLabel = t(Str.enterWithPin)
    val fingerprintLabel = t(Str.useFingerprint)
    val enterPinText = t(Str.enterPin)
    val wrongPinText = t(Str.wrongPin)
    val promptTitle = t(Str.biometricPromptTitle)
    val cancelText = t(Str.cancel)

    fun promptBiometric() {
        val host = activity as? FragmentActivity ?: return
        runCatching {
            val prompt = BiometricPrompt(
                host,
                ContextCompat.getMainExecutor(context),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onUnlocked()
                    }

                    override fun onAuthenticationFailed() {
                        error = true
                    }
                },
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(promptTitle)
                .setNegativeButtonText(cancelText)
                .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
                .build()
            prompt.authenticate(info)
        }
    }

    LaunchedEffect(Unit) {
        if (canBio) promptBiometric()
    }

    fun submitDigit(digit: String) {
        if (pin.length >= 6) return
        error = false
        val next = pin + digit
        pin = next
        if (next.length >= 4 && prefs.verifyPin(next)) {
            pin = ""
            onUnlocked()
        } else if (next.length >= 6) {
            error = true
            pin = ""
        }
    }

    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(error) {
        if (error) {
            for (target in listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f)) {
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.5f))
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .ambientBreath(minAlpha = 0.25f, maxAlpha = 0.68f, durationMs = 3000)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Accent.copy(alpha = 0.34f), Color.Transparent))),
                )
                BrandMark(size = 68.dp)
            }
            Spacer(Modifier.height(12.dp))
            GradientText(text = t(Str.appName), size = 24, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Accent.copy(alpha = 0.14f))
                    .border(1.dp, AccentSoft.copy(alpha = 0.38f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Lock, null, tint = AccentSoft, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(enterPinText, style = MaterialTheme.typography.titleSmall, color = Ink)
            Spacer(Modifier.height(16.dp))
            // PIN dots with spring pop and horizontal shake on wrong PIN
            Row(
                modifier = Modifier.graphicsLayer { translationX = shakeOffset.value },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(6) { index ->
                    val filled = index < pin.length
                    val dotScale by animateFloatAsState(
                        targetValue = if (filled) 1.18f else 1f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                        label = "dotScale$index",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = when {
                            error -> Danger.copy(alpha = 0.78f)
                            filled -> AccentSoft
                            else -> Color.White.copy(alpha = 0.12f)
                        },
                        animationSpec = tween(160),
                        label = "dotColor$index",
                    )
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer {
                                scaleX = dotScale
                                scaleY = dotScale
                            }
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(1.dp, if (filled) AccentSoft else LineStrong, CircleShape),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (error) wrongPinText else " ",
                color = Danger,
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.height(10.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("bio", "0", "del"),
                    )
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            row.forEach { key ->
                                KeypadKey(
                                    key = key,
                                    bioEnabled = canBio,
                                    onDigit = { submitDigit(it) },
                                    onDelete = { pin = pin.dropLast(1); error = false },
                                    onBio = { promptBiometric() },
                                )
                            }
                        }
                    }
                }
            }
            if (canBio) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .pressable(onClick = { promptBiometric() }, scaleDown = 0.94f)
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, Line, RoundedCornerShape(50))
                        .padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Fingerprint, null, tint = AccentSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(fingerprintLabel, color = Ink, style = MaterialTheme.typography.labelMedium)
                }
            }
            Spacer(Modifier.weight(1f))
            if (canBio) {
                Text(
                    text = usePinLabel,
                    color = Muted,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun KeypadKey(
    key: String,
    bioEnabled: Boolean,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onBio: () -> Unit,
) {
    val isDigit = key.length == 1 && key[0].isDigit()
    val visible = isDigit || key == "del" || (key == "bio" && bioEnabled)
    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .then(
                if (visible) {
                    Modifier
                        .pressable(
                            onClick = {
                                when {
                                    isDigit -> onDigit(key)
                                    key == "del" -> onDelete()
                                    else -> onBio()
                                }
                            },
                            scaleDown = 0.9f,
                        )
                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.03f))))
                        .border(1.dp, Brush.linearGradient(listOf(LineStrong, Line)), CircleShape)
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isDigit -> Text(key, color = Ink, style = MaterialTheme.typography.headlineSmall)
            key == "del" -> Icon(Icons.Rounded.Backspace, contentDescription = t(Str.delete), tint = Muted, modifier = Modifier.size(24.dp))
            key == "bio" && bioEnabled -> Icon(Icons.Rounded.Fingerprint, contentDescription = t(Str.useFingerprint), tint = AccentSoft, modifier = Modifier.size(26.dp))
        }
    }
}

/**
 * Dialog to set or change the app PIN. When [requireCurrent] is true the old PIN must match.
 * A valid PIN is 4 to 6 digits.
 */
@Composable
fun PinSetupDialog(
    requireCurrent: Boolean,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val prefs = LocalApp.current.prefs
    var current by remember { mutableStateOf("") }
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    val mismatch = t(Str.pinMismatch)
    val wrong = t(Str.wrongPin)
    val hint = t(Str.pinHint)
    val confirm = t(Str.pinConfirm)
    val currentLabel = t(Str.currentPin)
    val saveLabel = t(Str.save)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        shape = RoundedCornerShape(30.dp),
        title = { Text(t(if (requireCurrent) Str.changePin else Str.setPin), style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (requireCurrent) {
                    PinField(value = current, onValueChange = { current = it.filter(Char::isDigit).take(6); error = "" }, hint = currentLabel)
                }
                PinField(value = first, onValueChange = { first = it.filter(Char::isDigit).take(6); error = "" }, hint = hint)
                PinField(value = second, onValueChange = { second = it.filter(Char::isDigit).take(6); error = "" }, hint = confirm)
                if (error.isNotEmpty()) {
                    Text(error, color = Danger, style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GhostButton(text = t(Str.cancel), onClick = onDismiss)
                GradientButton(
                    text = saveLabel,
                    onClick = {
                        if (requireCurrent && !prefs.verifyPin(current)) {
                            error = wrong
                        } else if (first.length !in 4..6) {
                            error = hint
                        } else if (first != second) {
                            error = mismatch
                        } else {
                            prefs.setPin(first)
                            onSaved()
                        }
                    },
                )
            }
        },
    )
}

@Composable
private fun PinField(value: String, onValueChange: (String) -> Unit, hint: String) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
        cursorBrush = SolidColor(Accent),
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(hint, color = Muted, style = MaterialTheme.typography.bodyMedium)
                }
                inner()
            }
        },
    )
}
