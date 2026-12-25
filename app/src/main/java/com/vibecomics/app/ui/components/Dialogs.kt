package com.vibecomics.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Danger
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface1

@Composable
fun VibeInputDialog(
    title: String,
    initial: String = "",
    confirmLabel: String,
    hint: String = "",
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        shape = RoundedCornerShape(30.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = {
            BasicTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ink),
                cursorBrush = SolidColor(AccentSoft),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, LineStrong, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                decorationBox = { inner ->
                    if (value.isEmpty() && hint.isNotEmpty()) {
                        Text(hint, color = Muted, style = MaterialTheme.typography.bodyLarge)
                    }
                    inner()
                },
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GhostButton(text = t(Str.cancel), onClick = onDismiss)
                GradientButton(
                    text = confirmLabel,
                    onClick = { if (value.isNotBlank()) onConfirm(value.trim()) },
                )
            }
        },
    )
}

@Composable
fun VibeConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    danger: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface1,
        shape = RoundedCornerShape(30.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = Ink) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium, color = Muted) },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GhostButton(text = t(Str.cancel), onClick = onDismiss)
                if (danger) {
                    ConfirmDangerButton(text = confirmLabel, onClick = onConfirm)
                } else {
                    GradientButton(text = confirmLabel, onClick = onConfirm)
                }
            }
        },
    )
}

@Composable
private fun ConfirmDangerButton(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .pressable(onClick = onClick, scaleDown = 0.95f)
            .clip(RoundedCornerShape(50))
            .background(Danger.copy(alpha = 0.16f))
            .border(1.dp, Danger.copy(alpha = 0.50f), RoundedCornerShape(50))
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = Danger, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
