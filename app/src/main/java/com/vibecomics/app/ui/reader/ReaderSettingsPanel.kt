package com.vibecomics.app.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.core.AppPrefs
import com.vibecomics.app.core.BgMode
import com.vibecomics.app.core.FilterMode
import com.vibecomics.app.core.FitMode
import com.vibecomics.app.core.L
import com.vibecomics.app.core.OcrScript
import com.vibecomics.app.core.QualityResource
import com.vibecomics.app.core.ReadLayout
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.data.Translator
import com.vibecomics.app.ui.components.ChipFlow
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.pressable
import com.vibecomics.app.ui.theme.Accent
import com.vibecomics.app.ui.theme.AccentDeep
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.BrandGradient
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.Line
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import kotlin.math.roundToInt

fun filterLabel(mode: FilterMode): L = when (mode) {
    FilterMode.NONE -> Str.filterNone
    FilterMode.SEPIA -> Str.filterSepia
    FilterMode.GRAY -> Str.filterGray
    FilterMode.INVERT -> Str.filterInvert
    FilterMode.WARM -> Str.filterWarm
    FilterMode.COOL -> Str.filterCool
    FilterMode.CONTRAST -> Str.filterContrast
}

private fun filterSwatch(mode: FilterMode): Color = when (mode) {
    FilterMode.NONE -> Color(0xFFD8DAE8)
    FilterMode.SEPIA -> Color(0xFFD9B382)
    FilterMode.GRAY -> Color(0xFF8C8FA0)
    FilterMode.INVERT -> Color(0xFF282B3A)
    FilterMode.WARM -> Color(0xFFFFB27D)
    FilterMode.COOL -> Color(0xFF82B8FF)
    FilterMode.CONTRAST -> Color(0xFFFFFFFF)
}

fun bgLabel(mode: BgMode): L = when (mode) {
    BgMode.BLACK -> Str.bgBlack
    BgMode.CHARCOAL -> Str.bgCharcoal
    BgMode.WHITE -> Str.bgWhite
}

private fun bgSwatch(mode: BgMode): Color = when (mode) {
    BgMode.BLACK -> Color(0xFF050508)
    BgMode.CHARCOAL -> Color(0xFF23242E)
    BgMode.WHITE -> Color(0xFFF3F3F7)
}

fun scriptLabel(script: OcrScript): L = when (script) {
    OcrScript.AUTO -> Str.scriptAuto
    OcrScript.LATIN -> Str.scriptLatin
    OcrScript.JAPANESE -> Str.scriptJapanese
    OcrScript.KOREAN -> Str.scriptKorean
    OcrScript.CHINESE -> Str.scriptChinese
}

fun targetLabel(code: String): L = when (code) {
    "fa" -> Str.langPersian
    "en" -> Str.langEnglish
    "ar" -> Str.langArabic
    "tr" -> Str.langTurkish
    "ja" -> Str.langJapanese
    "ko" -> Str.langKorean
    "zh-CN" -> Str.langChinese
    "ru" -> Str.langRussian
    "fr" -> Str.langFrench
    "de" -> Str.langGerman
    "es" -> Str.langSpanish
    "id" -> Str.langIndonesian
    else -> L(code, code)
}

@Composable
private fun GroupTitle(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 2.dp),
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 13.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(BrandGradient))
        )
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = AccentSoft.copy(alpha = 0.94f),
        )
    }
}

@Composable
private fun SettingsGroupCard(
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Line, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    accent: Color = AccentSoft,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Accent,
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = Color.White.copy(alpha = 0.08f),
                uncheckedBorderColor = LineStrong,
            ),
        )
    }
}

/**
 * Organized, tabbed reader controls shared by the in-reader bottom sheet and Settings screen.
 * Splits ~40 controls into 4 calm, scannable tabs with smooth animated transitions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderSettingsPanel(prefs: AppPrefs, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    val layout = prefs.layout
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    val tabs = listOf(
        Triple(0, t(L("مطالعه", "Reading")), Icons.Rounded.MenuBook),
        Triple(1, t(L("نمایش", "Display")), Icons.Rounded.Palette),
        Triple(2, t(L("ترمیم", "Restore")), Icons.Rounded.AutoFixHigh),
        Triple(3, t(L("ترجمه", "Translate")), Icons.Rounded.Translate),
    )

    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Segmented glass tab switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.045f))
                .border(1.dp, Line, RoundedCornerShape(18.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tabs.forEach { (id, label, icon) ->
                val selected = activeTab == id
                val contentColor by animateColorAsState(
                    targetValue = if (selected) Color.White else Muted,
                    animationSpec = tween(180),
                    label = "settingsTabColor",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("reader_settings_tab_$id")
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) Brush.linearGradient(listOf(AccentDeep, Accent))
                            else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .border(
                            1.dp,
                            if (selected) AccentSoft.copy(alpha = 0.45f) else Color.Transparent,
                            RoundedCornerShape(14.dp),
                        )
                        .pressable(onClick = { activeTab = id }, scaleDown = 0.94f)
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                val forward = targetState > initialState
                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (forward) it / 16 else -it / 16 }) togetherWith
                    (fadeOut(tween(130)) +
                        slideOutHorizontally(tween(170)) { if (forward) -it / 20 else it / 20 })
            },
            label = "readerSettingsTabContent",
        ) { tab ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (tab) {
                    // ---------------- Tab 0: Reading layout & behavior ----------------
                    0 -> {
                        SettingsGroupCard {
                            GroupTitle(t(Str.readingMode))
                            ChipFlow {
                                SelectChip(t(Str.modeSingle), layout == ReadLayout.SINGLE, { prefs.setLayout(ReadLayout.SINGLE) })
                                SelectChip(t(Str.modeDouble), layout == ReadLayout.DOUBLE, { prefs.setLayout(ReadLayout.DOUBLE) })
                                SelectChip(t(Str.modeVertical), layout == ReadLayout.VERTICAL, { prefs.setLayout(ReadLayout.VERTICAL) })
                            }
                            if (layout != ReadLayout.VERTICAL) {
                                GroupTitle(t(Str.direction))
                                ChipFlow {
                                    SelectChip(t(Str.ltr), !prefs.rtl, { prefs.setRtl(false) })
                                    SelectChip(t(Str.rtl), prefs.rtl, { prefs.setRtl(true) })
                                }
                                GroupTitle(t(Str.fitMode))
                                ChipFlow {
                                    SelectChip(t(Str.fitHeight), prefs.fit == FitMode.HEIGHT, { prefs.setFit(FitMode.HEIGHT) })
                                    SelectChip(t(Str.fitWidth), prefs.fit == FitMode.WIDTH, { prefs.setFit(FitMode.WIDTH) })
                                    SelectChip(t(Str.fitScreen), prefs.fit == FitMode.SCREEN, { prefs.setFit(FitMode.SCREEN) })
                                }
                            } else {
                                Text(t(Str.webtoonScrollHint), style = MaterialTheme.typography.labelSmall, color = Muted)
                            }
                        }

                        SettingsGroupCard {
                            if (layout != ReadLayout.VERTICAL) {
                                SettingsToggleRow(
                                    title = t(Str.slideshow),
                                    subtitle = t(Str.slideshowHint),
                                    checked = prefs.autoNext,
                                    onToggle = { prefs.setAutoNext(it) },
                                )
                            } else {
                                SettingsToggleRow(
                                    title = t(Str.autoScroll),
                                    checked = prefs.autoScroll,
                                    onToggle = { prefs.setAutoScroll(it) },
                                )
                                AnimatedVisibility(
                                    visible = prefs.autoScroll,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut(),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Speed, null, tint = AccentSoft, modifier = Modifier.size(18.dp))
                                        Slider(
                                            value = (prefs.autoScrollSpeed - 1) / 9f,
                                            onValueChange = { prefs.setAutoScrollSpeed((it * 9f).roundToInt() + 1) },
                                            valueRange = 0f..1f,
                                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                            colors = vibeSliderColors(),
                                        )
                                        Text(
                                            text = "${prefs.autoScrollSpeed}x",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AccentSoft,
                                            modifier = Modifier.width(34.dp),
                                        )
                                    }
                                }
                            }
                        }

                        SettingsGroupCard {
                            GroupTitle(t(Str.engineExtras))
                            ChipFlow {
                                SelectChip(t(Str.cropMargins), prefs.crop, { prefs.setCrop(!prefs.crop) })
                                if (layout == ReadLayout.DOUBLE) {
                                    SelectChip(t(Str.coverAlone), prefs.coverAlone, { prefs.setCoverAlone(!prefs.coverAlone) })
                                }
                                SelectChip(t(Str.pageGaps), prefs.gaps, { prefs.setGaps(!prefs.gaps) })
                                SelectChip(t(Str.autoHideUi), prefs.autoHide, { prefs.setAutoHide(!prefs.autoHide) })
                                SelectChip(t(Str.prefetchLabel), prefs.prefetch, { prefs.setPrefetch(!prefs.prefetch) })
                                SelectChip(t(Str.keepOn), prefs.keepOn, { prefs.setKeepOn(!prefs.keepOn) })
                                SelectChip(t(Str.volumeKeys), prefs.volumeKeys, { prefs.setVolumeKeys(!prefs.volumeKeys) })
                                SelectChip(t(Str.fullscreenLabel), prefs.fullscreen, { prefs.setFullscreen(!prefs.fullscreen) })
                            }
                            if (prefs.gaps && layout == ReadLayout.VERTICAL) {
                                GroupTitle(t(Str.pageGap))
                                ChipFlow {
                                    SelectChip(t(Str.gapNone), prefs.gapSize == 0, { prefs.setGapSize(0) })
                                    SelectChip(t(Str.gapSmall), prefs.gapSize == 1, { prefs.setGapSize(1) })
                                    SelectChip(t(Str.gapMedium), prefs.gapSize == 2, { prefs.setGapSize(2) })
                                    SelectChip(t(Str.gapLarge), prefs.gapSize == 3, { prefs.setGapSize(3) })
                                }
                            }
                        }
                    }

                    // ---------------- Tab 1: Color, Brightness, Contrast & Background ----------------
                    1 -> {
                        SettingsGroupCard {
                            GroupTitle(t(Str.colorFilter))
                            ChipFlow {
                                FilterMode.entries.forEach { mode ->
                                    val selected = prefs.filter == mode
                                    Row(
                                        modifier = Modifier
                                            .pressable(onClick = { prefs.setFilter(mode) }, scaleDown = 0.94f)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (selected) Brush.linearGradient(listOf(AccentSoft, Accent, AccentDeep))
                                                else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.075f), Color.White.copy(alpha = 0.025f)))
                                            )
                                            .border(1.dp, if (selected) Color.White.copy(alpha = 0.26f) else Line, RoundedCornerShape(50))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(filterSwatch(mode))
                                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        )
                                        Text(
                                            text = t(filterLabel(mode)),
                                            color = if (selected) Color.White else Ink,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        SettingsGroupCard {
                            GroupTitle(t(Str.brightness))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Brightness6, null, tint = Amber, modifier = Modifier.size(18.dp))
                                Slider(
                                    value = prefs.brightness / 100f,
                                    onValueChange = { prefs.setBrightness((it * 100).roundToInt()) },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                    colors = vibeSliderColors(),
                                )
                                Text(
                                    text = "${prefs.brightness}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Ink,
                                    modifier = Modifier.width(44.dp),
                                )
                            }
                            GroupTitle(t(Str.contrast))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Contrast, null, tint = Ice, modifier = Modifier.size(18.dp))
                                Slider(
                                    value = prefs.contrast / 100f,
                                    onValueChange = { prefs.setContrast((it * 100).roundToInt()) },
                                    valueRange = 0f..1f,
                                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                    colors = vibeSliderColors(),
                                )
                                Text(
                                    text = if (prefs.contrast == 50) "0" else "${prefs.contrast - 50}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Ink,
                                    modifier = Modifier.width(44.dp),
                                )
                            }
                        }

                        SettingsGroupCard {
                            GroupTitle(t(Str.background))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                BgMode.entries.forEach { mode ->
                                    val selected = prefs.bg == mode
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .pressable(onClick = { prefs.setBg(mode) }, scaleDown = 0.94f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) Accent.copy(alpha = 0.22f)
                                                else Color.White.copy(alpha = 0.045f)
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) AccentSoft.copy(alpha = 0.60f) else Line,
                                                RoundedCornerShape(14.dp),
                                            )
                                            .padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Box(
                                            Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(bgSwatch(mode))
                                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = t(bgLabel(mode)),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) Ink else Muted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ---------------- Tab 2: Pro Restoration & Upscaling ----------------
                    2 -> {
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = t(Str.imageQuality),
                                subtitle = t(L(
                                    "ترمیم هوشمند بدون سوختگی نور و بدون هاله دور خطوط",
                                    "Exposure-safe restoration with halo-free edge recovery",
                                )),
                                checked = prefs.qualityEnhance,
                                onToggle = { prefs.setQualityEnhance(it) },
                            )
                        }

                        AnimatedVisibility(
                            visible = prefs.qualityEnhance,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SettingsGroupCard {
                                    GroupTitle(t(L("شدت ترمیم", "Restoration strength")))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(
                                            1 to t(Str.qualityStd),
                                            2 to t(Str.qualityHigh),
                                            3 to t(Str.qualityUltra),
                                        ).forEach { (lvl, label) ->
                                            val selected = prefs.qualityLevel == lvl
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .pressable(onClick = { prefs.setQualityLevel(lvl) }, scaleDown = 0.94f)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(
                                                        if (selected) Brush.linearGradient(listOf(AccentDeep, Accent))
                                                        else Brush.linearGradient(listOf(Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.02f)))
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (selected) AccentSoft.copy(alpha = 0.55f) else Line,
                                                        RoundedCornerShape(16.dp),
                                                    )
                                                    .padding(vertical = 11.dp, horizontal = 6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    ),
                                                    color = if (selected) Color.White else Ink,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = when (prefs.qualityLevel) {
                                            1 -> t(L("ملایم و کاملاً وفادار به نسخه اصلی، مناسب صفحات سالم.", "Gentle clean-up, stays faithful to crisp pages."))
                                            2 -> t(L("متعادل: حذف نویز سبک، کنتراست سینمایی نرم و شفاف‌سازی بدون هاله.", "Balanced: soft denoise, filmic S-curve, zero-halo sharpening."))
                                            else -> t(L("استودیویی: ترمیم عمیق اسکن‌های قدیمی، حذف نویز رنگی و بازسازی خطوط.", "Studio: deep luma+chroma denoise & crisp detail recovery."))
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Muted,
                                    )
                                }

                                SettingsGroupCard {
                                    GroupTitle(t(Str.qualityResourceLabel))
                                    ChipFlow {
                                        SelectChip(t(Str.resourceLow), prefs.qualityResource == QualityResource.LOW, {
                                            prefs.setQualityResource(QualityResource.LOW)
                                            app.syncEngineConfig()
                                        })
                                        SelectChip(t(Str.resourceBalanced), prefs.qualityResource == QualityResource.BALANCED, {
                                            prefs.setQualityResource(QualityResource.BALANCED)
                                            app.syncEngineConfig()
                                        })
                                        SelectChip(t(Str.resourceHigh), prefs.qualityResource == QualityResource.HIGH, {
                                            prefs.setQualityResource(QualityResource.HIGH)
                                            app.syncEngineConfig()
                                        })
                                    }
                                    Text(t(Str.resourceHint), style = MaterialTheme.typography.labelSmall, color = Muted)
                                }
                            }
                        }
                    }

                    // ---------------- Tab 3: OCR & Translation ----------------
                    else -> {
                        SettingsGroupCard {
                            SettingsToggleRow(
                                title = t(Str.translateOcr),
                                subtitle = t(Str.translateAutoDetect),
                                checked = prefs.translateEnabled,
                                onToggle = { prefs.setTranslateEnabled(it) },
                            )
                        }

                        AnimatedVisibility(
                            visible = prefs.translateEnabled,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                SettingsGroupCard {
                                    GroupTitle(t(Str.translateEngineLabel))
                                    ChipFlow {
                                        val app = com.vibecomics.app.LocalApp.current
                                        SelectChip(
                                            t(Str.engineGeminiAi),
                                            prefs.translateEngine == com.vibecomics.app.core.TranslationEngine.GEMINI_AI,
                                            {
                                                prefs.setTranslateEngine(com.vibecomics.app.core.TranslationEngine.GEMINI_AI)
                                                app.syncEngineConfig()
                                            },
                                        )
                                        SelectChip(
                                            t(Str.engineGoogleOnline),
                                            prefs.translateEngine == com.vibecomics.app.core.TranslationEngine.ONLINE_GOOGLE,
                                            {
                                                prefs.setTranslateEngine(com.vibecomics.app.core.TranslationEngine.ONLINE_GOOGLE)
                                                app.syncEngineConfig()
                                            },
                                        )
                                        SelectChip(
                                            t(Str.engineCustomAi),
                                            prefs.translateEngine == com.vibecomics.app.core.TranslationEngine.CUSTOM_AI,
                                            {
                                                prefs.setTranslateEngine(com.vibecomics.app.core.TranslationEngine.CUSTOM_AI)
                                                app.syncEngineConfig()
                                            },
                                        )
                                    }
                                    Text(t(Str.engineGeminiSub), style = MaterialTheme.typography.labelSmall, color = Muted)
                                }
                                SettingsGroupCard {
                                    GroupTitle(t(Str.translateInto))
                                    ChipFlow {
                                        Translator.TARGETS.forEach { (code, _) ->
                                            SelectChip(
                                                t(targetLabel(code)),
                                                prefs.translateTarget == code,
                                                { prefs.setTranslateTarget(code) },
                                            )
                                        }
                                    }
                                }
                                SettingsGroupCard {
                                    GroupTitle(t(Str.translateScript))
                                    ChipFlow {
                                        OcrScript.entries.forEach { script ->
                                            SelectChip(
                                                t(scriptLabel(script)),
                                                prefs.translateScript == script,
                                                { prefs.setTranslateScript(script) },
                                            )
                                        }
                                    }
                                    Text(t(Str.translateSmartHint), style = MaterialTheme.typography.labelSmall, color = Muted)
                                    Text(t(Str.translateContextHint), style = MaterialTheme.typography.labelSmall, color = Muted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun vibeSliderColors() = SliderDefaults.colors(
    thumbColor = AccentSoft,
    activeTrackColor = Accent,
    inactiveTrackColor = Color.White.copy(alpha = 0.14f),
)

/** Convenience wrapper for settings screens outside the reader. */
@Composable
fun ReaderDefaultsBlock(prefs: AppPrefs, modifier: Modifier = Modifier) {
    ReaderSettingsPanel(prefs, modifier.fillMaxWidth())
}
