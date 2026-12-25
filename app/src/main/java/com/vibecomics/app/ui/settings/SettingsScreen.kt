package com.vibecomics.app.ui.settings

import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.vibecomics.app.BuildConfig
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.AccentTheme
import com.vibecomics.app.core.BgStyle
import com.vibecomics.app.core.L
import com.vibecomics.app.core.Lang
import com.vibecomics.app.core.StorageAccess
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.formatBytes
import com.vibecomics.app.core.t
import com.vibecomics.app.data.BackupManager
import com.vibecomics.app.data.OnlineImageCache
import com.vibecomics.app.data.PageCache
import com.vibecomics.app.ui.components.BrandMark
import com.vibecomics.app.ui.components.ChipFlow
import com.vibecomics.app.ui.components.GhostButton
import com.vibecomics.app.ui.components.GlassPanel
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.IconTile
import com.vibecomics.app.ui.components.VibeInputDialog
import com.vibecomics.app.ui.components.ambientBreath
import com.vibecomics.app.ui.components.findActivity
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.components.sheenSweep
import com.vibecomics.app.ui.components.staggeredReveal
import com.vibecomics.app.ui.lock.PinSetupDialog
import com.vibecomics.app.ui.lock.isBiometricAvailable
import com.vibecomics.app.ui.reader.ReaderDefaultsBlock
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Surface2
import com.vibecomics.app.ui.theme.Surface3
import kotlin.math.roundToInt

private fun accentLabel(theme: AccentTheme): L = when (theme) {
    AccentTheme.INDIGO -> Str.accentIndigo
    AccentTheme.ICE -> Str.accentIce
    AccentTheme.EMERALD -> Str.accentEmerald
    AccentTheme.GOLD -> Str.accentGold
    AccentTheme.CRIMSON -> Str.accentCrimson
    AccentTheme.AURORA -> Str.accentAurora
    AccentTheme.ROSE -> Str.accentRose
    AccentTheme.TEAL -> Str.accentTeal
    AccentTheme.SUNSET -> Str.accentSunset
    AccentTheme.MIDNIGHT -> Str.accentMidnight
    AccentTheme.LAVENDER -> Str.accentLavender
    AccentTheme.COBALT -> Str.accentCobalt
}

private fun bgStyleLabel(style: BgStyle): L = when (style) {
    BgStyle.AURORA -> Str.bgAurora
    BgStyle.CALM -> Str.bgCalm
    BgStyle.AMOLED -> Str.bgAmoled
    BgStyle.GRADIENT -> Str.bgGradient
    BgStyle.NEON -> Str.bgNeon
    BgStyle.MESH -> Str.bgMesh
}

/** Decorative header card at the top of Settings. */
@Composable
private fun SettingsHero() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredReveal(0)
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        AccentDeep.copy(alpha = 0.68f),
                        Color(0xFF10101F),
                        Color(0xFF07070D),
                    )
                )
            )
            .sheenSweep(durationMs = 4600)
            .border(
                1.dp,
                Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.65f), LineStrong, Color.Transparent)),
                RoundedCornerShape(30.dp),
            ),
    ) {
        Box(
            Modifier
                .size(190.dp)
                .align(Alignment.TopEnd)
                .ambientBreath(minAlpha = 0.25f, maxAlpha = 0.68f, durationMs = 3400)
                .clip(CircleShape)
                .background(Brush.radialGradient(listOf(Accent.copy(alpha = 0.36f), Color.Transparent)))
        )
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(size = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    GradientText(
                        text = t(Str.settings),
                        size = 26,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = t(Str.appName),
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentSoft.copy(alpha = 0.9f),
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Ink.copy(alpha = 0.88f),
                    maxLines = 1,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, LineStrong, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = t(Str.settingsHeroSub),
                style = MaterialTheme.typography.bodySmall,
                color = Ink.copy(alpha = 0.74f),
            )
        }
    }
}

@Composable
private fun GroupHeader(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint, 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** One titled group: header outside, glass panel with rows inside. */
@Composable
private fun SettingsGroup(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        GroupHeader(icon, tint, title, subtitle)
        GlassPanel(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp)) {
            Column(Modifier.fillMaxWidth()) { content() }
        }
    }
}

@Composable
private fun PanelDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .height(1.dp)
            .background(Brush.horizontalGradient(listOf(Color.Transparent, LineStrong.copy(alpha = 0.65f), Color.Transparent)))
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    subtitleColor: Color = Muted,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier
                    .pressable(onClick = onClick, scaleDown = 0.99f)
                    .clip(RoundedCornerShape(16.dp))
                else Modifier
            )
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onClick != null) Spacer(Modifier.width(6.dp))
        trailing()
    }
}

/** A label + description with wrapping chips underneath. Never squeezes the label. */
@Composable
private fun ChipRowBlock(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint, 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Ink)
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        content()
    }
}

@Composable
private fun VibeSwitch(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        enabled = enabled,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Accent,
            uncheckedThumbColor = Muted,
            uncheckedTrackColor = Surface3,
            disabledUncheckedThumbColor = Muted.copy(alpha = 0.5f),
            disabledUncheckedTrackColor = Surface2,
        ),
    )
}

@Composable
private fun Chevron() {
    Icon(
        Icons.Rounded.ChevronLeft,
        contentDescription = null,
        tint = Muted.copy(alpha = 0.75f),
        modifier = Modifier.size(20.dp),
    )
}

/** Small pill button used for inline actions (open picker, clear cache...). */
@Composable
private fun MiniAction(label: String, onClick: () -> Unit, primary: Boolean = false) {
    val shape = RoundedCornerShape(50)
    Text(
        text = label,
        color = if (primary) Color.White else Ink,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        maxLines = 1,
        modifier = Modifier
            .pressable(onClick = onClick, scaleDown = 0.94f)
            .clip(shape)
            .background(
                if (primary) Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft))
                else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.05f)))
            )
            .border(1.dp, if (primary) Color.White.copy(alpha = 0.20f) else LineStrong, shape)
            .padding(horizontal = 13.dp, vertical = 8.dp),
    )
}

@Composable
private fun AccentPicker(current: AccentTheme, onPick: (AccentTheme) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AccentTheme.entries.forEach { theme ->
            val selected = current == theme
            val ring by animateFloatAsState(if (selected) 1f else 0f, tween(200), label = "accentRing")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(66.dp)
                    .pressable(onClick = { onPick(theme) }, scaleDown = 0.93f),
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(theme.soft), Color(theme.primary), Color(theme.deep))
                            )
                        )
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color.White.copy(alpha = 0.95f) else Color.White.copy(alpha = 0.12f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ring > 0.05f) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = ring),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = t(accentLabel(theme)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Ink else Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BgStylePicker(current: BgStyle, onPick: (BgStyle) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BgStyle.entries.forEach { style ->
            val selected = current == style
            Column(
                modifier = Modifier
                    .weight(1f)
                    .pressable(onClick = { onPick(style) }, scaleDown = 0.96f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            when (style) {
                                BgStyle.AURORA -> Brush.linearGradient(
                                    listOf(Color(0xFF171A3A), Color(0xFF0A0A16), Color(0xFF1E1230))
                                )
                                BgStyle.CALM -> Brush.linearGradient(
                                    listOf(Color(0xFF10101C), Color(0xFF030309))
                                )
                                BgStyle.AMOLED -> Brush.linearGradient(
                                    listOf(Color.Black, Color.Black)
                                )
                                BgStyle.GRADIENT -> Brush.linearGradient(
                                    listOf(Color(0xFF2A1A5E), Color(0xFF0A0A14), Color(0xFF10405A))
                                )
                                BgStyle.NEON -> Brush.linearGradient(
                                    listOf(Color(0xFF081018), Color(0xFF020205), Color(0xFF160A2A))
                                )
                                BgStyle.MESH -> Brush.linearGradient(
                                    listOf(Color(0xFF3A1430), Color(0xFF0A0A14), Color(0xFF0F3A3A))
                                )
                            }
                        )
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) AccentSoft else Line,
                            shape = RoundedCornerShape(16.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Accent.copy(alpha = 0.92f))
                                .padding(4.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = t(bgStyleLabel(style)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Ink else Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val prefs = app.prefs
    val context = LocalContext.current
    val activity = context.findActivity()
    var hasAccess by remember { mutableStateOf(StorageAccess.hasAccess(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) hasAccess = StorageAccess.hasAccess(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val scope = rememberCoroutineScope()
    val storage by produceState<Pair<Long, Long>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val stat = StatFs(Environment.getExternalStorageDirectory().path)
                val total = stat.blockCountLong * stat.blockSizeLong
                val free = stat.availableBlocksLong * stat.blockSizeLong
                if (total > 0L) total to free else null
            }.getOrNull()
        }
    }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val resetDoneMsg = t(Str.resetDone)
    val cacheClearedMsg = t(Str.cacheCleared)
    val onlineClearedMsg = t(Str.onlineCacheCleared)
    var onlineCacheSize by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        onlineCacheSize = withContext(Dispatchers.IO) { OnlineImageCache.sizeBytes() }
    }
    val historyClearedMsg = t(Str.historyCleared)
    val pinSavedMsg = t(Str.pinSaved)
    val bioAvailable = remember { isBiometricAvailable(context) }
    var pinDialog by remember { mutableStateOf(false) }
    var pinDialogChange by remember { mutableStateOf(false) }
    var showProxyDialog by remember { mutableStateOf(false) }
    var showAiUrl by remember { mutableStateOf(false) }
    var showAiKey by remember { mutableStateOf(false) }
    var showAiModel by remember { mutableStateOf(false) }
    var showGlossary by remember { mutableStateOf(false) }
    var showPromptDialog by remember { mutableStateOf(false) }
    val proxySaved = t(Str.customProxySet)
    val backupDoneMsg = t(Str.backupDone)
    val restoreDoneMsg = t(Str.restoreDone)
    val restoreFailedMsg = t(Str.restoreFailed)
    val themeResetMsg = t(Str.themeResetDone)
    val failedMsg = t(Str.failed)

    if (pinDialog) {
        PinSetupDialog(
            requireCurrent = pinDialogChange,
            onDismiss = { pinDialog = false },
            onSaved = {
                pinDialog = false
                toast(pinSavedMsg)
            },
        )
    }
    if (showProxyDialog) {
        VibeInputDialog(
            title = t(Str.customProxy),
            initial = prefs.onlineProxy,
            confirmLabel = t(Str.save),
            hint = t(Str.customProxyHint),
            onConfirm = { value ->
                prefs.setOnlineProxy(value)
                com.vibecomics.app.data.Net.customProxy = value.trim()
                showProxyDialog = false
                toast(proxySaved)
            },
            onDismiss = { showProxyDialog = false },
        )
    }
    if (showAiUrl) {
        VibeInputDialog(
            title = t(Str.translateAiUrl),
            initial = prefs.aiTranslateUrl,
            confirmLabel = t(Str.save),
            hint = "https://…/v1/chat/completions",
            onConfirm = { value ->
                prefs.setAiTranslateUrl(value)
                app.syncEngineConfig()
                showAiUrl = false
            },
            onDismiss = { showAiUrl = false },
        )
    }
    if (showAiKey) {
        VibeInputDialog(
            title = t(Str.translateAiKey),
            initial = prefs.aiTranslateKey,
            confirmLabel = t(Str.save),
            hint = t(Str.translateAiKey),
            onConfirm = { value ->
                prefs.setAiTranslateKey(value)
                app.syncEngineConfig()
                showAiKey = false
            },
            onDismiss = { showAiKey = false },
        )
    }
    if (showAiModel) {
        VibeInputDialog(
            title = t(Str.translateAiModel),
            initial = prefs.aiTranslateModel,
            confirmLabel = t(Str.save),
            hint = "gpt-4o-mini",
            onConfirm = { value ->
                prefs.setAiTranslateModel(value)
                app.syncEngineConfig()
                showAiModel = false
            },
            onDismiss = { showAiModel = false },
        )
    }
    if (showGlossary) {
        VibeInputDialog(
            title = t(Str.translateGlossary),
            initial = prefs.translatorGlossary,
            confirmLabel = t(Str.save),
            hint = t(Str.translateGlossaryHint),
            onConfirm = { value ->
                prefs.setTranslatorGlossary(value)
                app.syncEngineConfig()
                showGlossary = false
            },
            onDismiss = { showGlossary = false },
        )
    }
    if (showPromptDialog) {
        VibeInputDialog(
            title = t(Str.translatePromptLabel),
            initial = prefs.aiTranslatePrompt.ifBlank { com.vibecomics.app.data.GeminiTranslator.DEFAULT_PROMPT },
            confirmLabel = t(Str.save),
            hint = t(Str.translatePromptSub),
            onConfirm = { value ->
                prefs.setAiTranslatePrompt(value.trim())
                app.syncEngineConfig()
                showPromptDialog = false
            },
            onDismiss = { showPromptDialog = false },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        SettingsHero()

        // ---------- General ----------
        SettingsGroup(
            icon = Icons.Rounded.Language,
            tint = Ice,
            title = t(Str.sectionGeneral),
            subtitle = t(Str.generalSub),
        ) {
            ChipRowBlock(
                icon = Icons.Rounded.Language,
                tint = Ice,
                title = t(Str.language),
                subtitle = if (prefs.lang == Lang.FA) t(Str.persian) else t(Str.english),
            ) {
                ChipFlow {
                    SelectablePill(
                        label = t(Str.persian),
                        selected = prefs.lang == Lang.FA,
                        onClick = { prefs.setLang(Lang.FA) },
                    )
                    SelectablePill(
                        label = t(Str.english),
                        selected = prefs.lang == Lang.EN,
                        onClick = { prefs.setLang(Lang.EN) },
                    )
                }
            }
        }

        // ---------- Appearance ----------
        SettingsGroup(
            icon = Icons.Rounded.Palette,
            tint = AccentSoft,
            title = t(Str.appearanceSection),
            subtitle = t(Str.appearanceSub),
        ) {
            ChipRowBlock(
                icon = Icons.Rounded.Palette,
                tint = AccentSoft,
                title = t(Str.accentColor),
                subtitle = t(accentLabel(prefs.accentTheme)),
            ) {
                AccentPicker(prefs.accentTheme) { prefs.setAccentTheme(it) }
            }
            PanelDivider()
            ChipRowBlock(
                icon = Icons.Rounded.Palette,
                tint = AccentSoft,
                title = t(Str.customColor),
                subtitle = if (prefs.customAccent != 0L) "#" + prefs.customAccent.toString(16).takeLast(6) else t(Str.notSet),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf(
                        0xFF7C86FF, 0xFFFF6B85, 0xFF3DDC97, 0xFFE6B25A, 0xFF9B7BFF,
                        0xFF4FC3F7, 0xFFFF9F5A, 0xFFC08BFF, 0xFF2DD4BF, 0xFF6C8CFF,
                    ).forEach { c ->
                        val selected = prefs.customAccent == c
                        Box(
                            modifier = Modifier
                                .size(if (selected) 36.dp else 32.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else LineStrong, CircleShape)
                                .pressable(onClick = { prefs.setCustomAccent(c) }, scaleDown = 0.92f),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(t(Str.customColorHint), style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            PanelDivider()
            ChipRowBlock(
                icon = Icons.Rounded.Wallpaper,
                tint = Ice,
                title = t(Str.backgroundStyle),
                subtitle = t(bgStyleLabel(prefs.bgStyle)),
            ) {
                BgStylePicker(prefs.bgStyle) { prefs.setBgStyle(it) }
            }
            PanelDivider()
            ChipRowBlock(
                icon = Icons.Rounded.Wallpaper,
                tint = AccentSoft,
                title = t(Str.themeOpacity),
                subtitle = "${prefs.themeOpacity}%",
            ) {
                Slider(
                    value = prefs.themeOpacity / 100f,
                    onValueChange = { prefs.setThemeOpacity((it * 100).roundToInt()) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = AccentSoft,
                        activeTrackColor = Accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                    ),
                )
                GhostButton(
                    text = t(Str.resetTheme),
                    onClick = {
                        prefs.resetThemeDefaults()
                        toast(themeResetMsg)
                    },
                    icon = Icons.Rounded.RestartAlt,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // ---------- Smart translator ----------
        SettingsGroup(
            icon = Icons.Rounded.Translate,
            tint = Ice,
            title = t(Str.translateAiSection),
            subtitle = t(Str.engineGeminiSub),
        ) {
            ChipRowBlock(
                icon = Icons.Rounded.Translate,
                tint = Ice,
                title = t(Str.translateEngineLabel),
                subtitle = when (prefs.translateEngine) {
                    com.vibecomics.app.core.TranslationEngine.GEMINI_AI -> t(Str.engineGeminiAi)
                    com.vibecomics.app.core.TranslationEngine.ONLINE_GOOGLE -> t(Str.engineGoogleOnline)
                    com.vibecomics.app.core.TranslationEngine.CUSTOM_AI -> t(Str.engineCustomAi)
                },
            ) {
                ChipFlow {
                    SelectablePill(
                        label = t(Str.engineGeminiAi),
                        selected = prefs.translateEngine == com.vibecomics.app.core.TranslationEngine.GEMINI_AI,
                        onClick = {
                            prefs.setTranslateEngine(com.vibecomics.app.core.TranslationEngine.GEMINI_AI)
                            app.syncEngineConfig()
                        },
                    )
                    SelectablePill(
                        label = t(Str.engineGoogleOnline),
                        selected = prefs.translateEngine == com.vibecomics.app.core.TranslationEngine.ONLINE_GOOGLE,
                        onClick = {
                            prefs.setTranslateEngine(com.vibecomics.app.core.TranslationEngine.ONLINE_GOOGLE)
                            app.syncEngineConfig()
                        },
                    )
                    SelectablePill(
                        label = t(Str.engineCustomAi),
                        selected = prefs.translateEngine == com.vibecomics.app.core.TranslationEngine.CUSTOM_AI,
                        onClick = {
                            prefs.setTranslateEngine(com.vibecomics.app.core.TranslationEngine.CUSTOM_AI)
                            app.syncEngineConfig()
                        },
                    )
                }
            }
            if (prefs.translateEngine != com.vibecomics.app.core.TranslationEngine.ONLINE_GOOGLE) {
                PanelDivider()
                SettingRow(
                    icon = Icons.Rounded.Translate,
                    tint = if (prefs.aiTranslatePrompt.isBlank()) Muted else AccentSoft,
                    title = t(Str.translatePromptLabel),
                    subtitle = if (prefs.aiTranslatePrompt.isBlank()) t(Str.translatePromptDefaultTag) else prefs.aiTranslatePrompt.take(56),
                    subtitleColor = if (prefs.aiTranslatePrompt.isBlank()) Muted else AccentSoft,
                    onClick = { showPromptDialog = true },
                ) { Chevron() }
                if (prefs.aiTranslatePrompt.isNotBlank()) {
                    GhostButton(
                        text = t(Str.translatePromptReset),
                        onClick = {
                            prefs.setAiTranslatePrompt("")
                            app.syncEngineConfig()
                        },
                        icon = Icons.Rounded.RestartAlt,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
            }
            if (prefs.translateEngine == com.vibecomics.app.core.TranslationEngine.CUSTOM_AI) {
                PanelDivider()
                SettingRow(
                    icon = Icons.Rounded.Translate,
                    tint = if (prefs.aiTranslateUrl.isBlank()) Muted else AccentSoft,
                    title = t(Str.translateAiUrl),
                    subtitle = prefs.aiTranslateUrl.ifBlank { t(Str.notSet) },
                    subtitleColor = if (prefs.aiTranslateUrl.isBlank()) Muted else AccentSoft,
                    onClick = { showAiUrl = true },
                ) { Chevron() }
                PanelDivider()
                SettingRow(
                    icon = Icons.Rounded.Translate,
                    tint = if (prefs.aiTranslateKey.isBlank()) Muted else AccentSoft,
                    title = t(Str.translateAiKey),
                    subtitle = if (prefs.aiTranslateKey.isBlank()) t(Str.notSet) else "••••••",
                    onClick = { showAiKey = true },
                ) { Chevron() }
                PanelDivider()
                SettingRow(
                    icon = Icons.Rounded.Translate,
                    tint = if (prefs.aiTranslateModel.isBlank()) Muted else AccentSoft,
                    title = t(Str.translateAiModel),
                    subtitle = prefs.aiTranslateModel.ifBlank { "gpt-4o-mini" },
                    onClick = { showAiModel = true },
                ) { Chevron() }
            }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.Translate,
                tint = if (prefs.translatorGlossary.isBlank()) Muted else AccentSoft,
                title = t(Str.translateGlossary),
                subtitle = if (prefs.translatorGlossary.isBlank()) t(Str.notSet) else "${prefs.translatorGlossary.lines().size}",
                onClick = { showGlossary = true },
            ) { Chevron() }
        }

        // ---------- Security ----------
        SettingsGroup(
            icon = Icons.Rounded.Lock,
            tint = Amber,
            title = t(Str.sectionSecurity),
            subtitle = t(Str.securitySub),
        ) {
            SettingRow(
                icon = Icons.Rounded.Lock,
                tint = if (prefs.lockEnabled) AccentSoft else Muted,
                title = t(Str.appLock),
                subtitle = t(Str.appLockSub),
            ) {
                VibeSwitch(
                    checked = prefs.lockEnabled,
                    onChange = { on ->
                        if (on) {
                            if (prefs.hasPin) prefs.enableLock(true)
                            else {
                                pinDialogChange = false
                                pinDialog = true
                            }
                        } else {
                            prefs.enableLock(false)
                        }
                    },
                )
            }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.Pin,
                tint = AccentSoft,
                title = t(if (prefs.hasPin) Str.changePin else Str.setPin),
                subtitle = t(Str.pinHint),
                onClick = {
                    pinDialogChange = prefs.hasPin
                    pinDialog = true
                },
            ) { Chevron() }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.Fingerprint,
                tint = if (prefs.biometricUnlock && bioAvailable) AccentSoft else Muted,
                title = t(Str.fingerprintUnlock),
                subtitle = if (bioAvailable) t(Str.fingerprintSub) else t(Str.biometricUnavailable),
            ) {
                VibeSwitch(
                    checked = prefs.biometricUnlock && bioAvailable,
                    enabled = prefs.lockEnabled && bioAvailable,
                    onChange = { prefs.setBiometricUnlock(it) },
                )
            }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.Lock,
                tint = if (prefs.lockOnBackground) AccentSoft else Muted,
                title = t(Str.lockOnBackground),
                subtitle = t(Str.lockOnBackgroundSub),
            ) {
                VibeSwitch(
                    checked = prefs.lockOnBackground && prefs.lockEnabled,
                    enabled = prefs.lockEnabled,
                    onChange = { prefs.setLockOnBackground(it) },
                )
            }
        }

        // ---------- Reader defaults ----------
        SettingsGroup(
            icon = Icons.Rounded.AutoAwesome,
            tint = AccentSoft,
            title = t(Str.sectionReader),
            subtitle = t(Str.readerSectionSub),
        ) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                ReaderDefaultsBlock(prefs)
            }
            Spacer(Modifier.height(6.dp))
            PanelDivider()
            Spacer(Modifier.height(10.dp))
            GhostButton(
                text = t(Str.resetDefaults),
                onClick = {
                    prefs.resetReaderDefaults()
                    toast(resetDoneMsg)
                },
                icon = Icons.Rounded.RestartAlt,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
        }

        // ---------- Network & performance ----------
        SettingsGroup(
            icon = Icons.Rounded.Speed,
            tint = AccentSoft,
            title = t(Str.networkSection),
            subtitle = t(Str.networkSub),
        ) {
            SettingRow(
                icon = Icons.Rounded.Speed,
                tint = if (prefs.onlineRelay) AccentSoft else Muted,
                title = t(Str.onlineRelay),
                subtitle = t(Str.onlineProxyHint),
            ) {
                VibeSwitch(
                    checked = prefs.onlineRelay,
                    onChange = {
                        prefs.setOnlineRelay(it)
                        com.vibecomics.app.data.Net.useRelay = it
                    },
                )
            }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.Storage,
                tint = if (prefs.onlineProxy.isBlank()) Muted else AccentSoft,
                title = t(Str.customProxy),
                subtitle = prefs.onlineProxy.ifBlank { t(Str.notSet) },
                subtitleColor = if (prefs.onlineProxy.isBlank()) Muted else AccentSoft,
                onClick = { showProxyDialog = true },
            ) { Chevron() }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.DeleteSweep,
                tint = AccentSoft,
                title = t(Str.cacheUsed),
                subtitle = formatBytes(onlineCacheSize),
                subtitleColor = AccentSoft,
            ) {
                MiniAction(
                    label = t(Str.clearOnlineCache),
                    onClick = {
                        scope.launch {
                            withContext(Dispatchers.IO) { OnlineImageCache.clear() }
                            onlineCacheSize = 0L
                            toast(onlineClearedMsg)
                        }
                    },
                )
            }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.DeleteSweep,
                tint = Amber,
                title = t(Str.clearCache),
                subtitle = t(Str.clearCacheSub),
                onClick = {
                    scope.launch {
                        onlineCacheSize = withContext(Dispatchers.IO) {
                            PageCache.clearAll()
                            OnlineImageCache.sizeBytes()
                        }
                        toast(cacheClearedMsg)
                    }
                },
            ) { Chevron() }
        }

        // ---------- Backup ----------
        SettingsGroup(
            icon = Icons.Rounded.Save,
            tint = Ice,
            title = t(Str.backupSection),
            subtitle = t(Str.backupSub),
        ) {
            SettingRow(
                icon = Icons.Rounded.Save,
                tint = AccentSoft,
                title = t(Str.backupNow),
                subtitle = t(Str.backupHint),
                onClick = {
                    val dir = BackupManager.backup(context)
                    toast(if (dir != null) backupDoneMsg + " · " + dir.absolutePath else failedMsg)
                },
            ) { Chevron() }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.RestartAlt,
                tint = Amber,
                title = t(Str.restoreNow),
                subtitle = BackupManager.latest(context)?.absolutePath ?: t(Str.notSet),
                onClick = {
                    val dir = BackupManager.restore(context)
                    toast(if (dir != null) restoreDoneMsg else restoreFailedMsg)
                },
            ) { Chevron() }
        }

        // ---------- Storage ----------
        SettingsGroup(
            icon = Icons.Rounded.Folder,
            tint = Ice,
            title = t(Str.sectionStorage),
            subtitle = t(Str.storageSectionSub),
        ) {
            SettingRow(
                icon = Icons.Rounded.Folder,
                tint = if (hasAccess) Ice else Amber,
                title = t(Str.storageAccess),
                subtitle = if (hasAccess) t(Str.granted) else t(Str.storageNeededTitle),
                subtitleColor = if (hasAccess) Ice else Amber,
            ) {
                MiniAction(
                    label = if (hasAccess) t(Str.manage) else t(Str.allow),
                    onClick = { activity?.let { StorageAccess.request(it) } },
                    primary = true,
                )
            }
            PanelDivider()
            ChipRowBlock(
                icon = Icons.Rounded.Save,
                tint = AccentSoft,
                title = t(Str.storageUsage),
                subtitle = t(Str.storageUsageSub),
            ) {
                val currentStorage = storage
                if (currentStorage != null) {
                    val total = currentStorage.first
                    val free = currentStorage.second
                    val used = (total - free).coerceAtLeast(0L)
                    val fraction = (used.toFloat() / total.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = Accent,
                        trackColor = Color.White.copy(alpha = 0.08f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            text = "${t(Str.usedLabel)}: ${formatBytes(used)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${t(Str.freeLabel)}: ${formatBytes(free)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.History,
                tint = AccentSoft,
                title = t(Str.clearFolderHistory),
                subtitle = t(Str.clearFolderHistorySub),
                onClick = {
                    app.folders.clearRecent()
                    toast(historyClearedMsg)
                },
            ) { Chevron() }
            PanelDivider()
            SettingRow(
                icon = Icons.Rounded.Tune,
                tint = Ice,
                title = t(Str.fileFormats),
                subtitle = t(Str.fileFormatsSub),
            )
        }

        // ---------- About ----------
        GlassPanel(accentBorder = true, padding = androidx.compose.foundation.layout.PaddingValues(18.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                BrandMark(size = 60.dp)
                Spacer(Modifier.height(10.dp))
                GradientText(text = t(Str.appName), size = 23, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = t(Str.aboutBody),
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                ChipFlow(modifier = Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${t(Str.version)} ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentSoft,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Accent.copy(alpha = 0.12f))
                                    .border(1.dp, Accent.copy(alpha = 0.30f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .border(1.dp, Line, RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Icon(Icons.Rounded.Info, null, tint = Muted, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(t(Str.aboutSub), style = MaterialTheme.typography.labelSmall, color = Muted, maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = t(Str.madeWith),
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                )
            }
        }
    }
}

/** Simple selectable pill used inside ChipFlow blocks. */
@Composable
private fun SelectablePill(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val bg = animateColorAsState(
        if (selected) Accent else Color.Transparent,
        tween(200),
        label = "pillBg",
    ).value
    Text(
        text = label,
        color = if (selected) Color.White else Ink.copy(alpha = 0.82f),
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) Brush.linearGradient(listOf(AccentDeep, Accent, AccentSoft))
                else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.04f)))
            )
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.24f) else Line, shape)
            .pressable(onClick = onClick, scaleDown = 0.95f)
            .padding(horizontal = 16.dp, vertical = 9.dp),
    )
}
