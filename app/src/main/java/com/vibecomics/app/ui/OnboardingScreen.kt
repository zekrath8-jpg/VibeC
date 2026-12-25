package com.vibecomics.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.vibecomics.app.LocalApp
import com.vibecomics.app.R
import com.vibecomics.app.core.Lang
import com.vibecomics.app.core.StorageAccess
import com.vibecomics.app.core.Str
import com.vibecomics.app.core.t
import com.vibecomics.app.ui.components.AuroraBackground
import com.vibecomics.app.ui.components.BrandMark
import com.vibecomics.app.ui.components.GlassCard
import com.vibecomics.app.ui.components.GradientButton
import com.vibecomics.app.ui.components.GradientText
import com.vibecomics.app.ui.components.IconTile
import com.vibecomics.app.ui.components.SelectChip
import com.vibecomics.app.ui.components.ambientBreath
import com.vibecomics.app.ui.components.findActivity
import com.vibecomics.app.ui.components.sheenSweep
import com.vibecomics.app.ui.components.staggeredReveal
import com.vibecomics.app.ui.theme.AccentSoft
import com.vibecomics.app.ui.theme.Amber
import com.vibecomics.app.ui.theme.Ice
import com.vibecomics.app.ui.theme.Ink
import com.vibecomics.app.ui.theme.LineStrong
import com.vibecomics.app.ui.theme.Muted
import com.vibecomics.app.ui.theme.Violet

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val app = LocalApp.current
    val prefs = app.prefs
    val context = LocalContext.current
    val activity = context.findActivity()

    AuroraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                SelectChip(t(Str.persian), prefs.lang == Lang.FA, { prefs.setLang(Lang.FA) })
                Spacer(Modifier.width(8.dp))
                SelectChip(t(Str.english), prefs.lang == Lang.EN, { prefs.setLang(Lang.EN) })
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .staggeredReveal(0)
                    .clip(RoundedCornerShape(32.dp))
                    .sheenSweep(durationMs = 4800)
                    .border(1.dp, Brush.linearGradient(listOf(AccentSoft.copy(alpha = 0.65f), LineStrong, LineStrong)), RoundedCornerShape(32.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hero_art),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xBD06060C), Color(0xF806060D)),
                                startY = 80f,
                            )
                        ),
                )
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .ambientBreath(minAlpha = 0.28f, maxAlpha = 0.72f, durationMs = 2800)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(AccentSoft.copy(alpha = 0.35f), Color.Transparent))),
                        )
                        BrandMark(size = 46.dp)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        GradientText(text = t(Str.appName), size = 28, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "CBZ · CBR · PDF · Webtoon",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
                // Floating accent badge for a premium first impression.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .ambientBreath(minAlpha = 0.82f, maxAlpha = 1f, durationMs = 2400)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(1.dp, AccentSoft.copy(alpha = 0.62f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("✦ Vibe", style = MaterialTheme.typography.labelSmall, color = AccentSoft)
                }
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = t(Str.onboardHeadline),
                style = MaterialTheme.typography.headlineMedium,
                color = Ink,
                modifier = Modifier.staggeredReveal(1),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = t(Str.onboardBody),
                style = MaterialTheme.typography.bodyLarge,
                color = Muted,
                modifier = Modifier.staggeredReveal(1),
            )
            Spacer(Modifier.height(22.dp))
            Box(Modifier.staggeredReveal(2)) { FeatureRow(Icons.Rounded.AutoStories, t(Str.featFormats), t(Str.featFormatsSub), AccentSoft) }
            Spacer(Modifier.height(9.dp))
            Box(Modifier.staggeredReveal(3)) { FeatureRow(Icons.Rounded.Tune, t(Str.featReader), t(Str.featReaderSub), Ice) }
            Spacer(Modifier.height(9.dp))
            Box(Modifier.staggeredReveal(4)) { FeatureRow(Icons.Rounded.Folder, t(Str.featLibrary), t(Str.featLibrarySub), Amber) }
            Spacer(Modifier.height(9.dp))
            Box(Modifier.staggeredReveal(5)) { FeatureRow(Icons.Rounded.Insights, t(Str.featStats), t(Str.featStatsSub), AccentSoft) }
            Spacer(Modifier.height(9.dp))
            Box(Modifier.staggeredReveal(6)) { FeatureRow(Icons.Rounded.Translate, t(Str.featOcr), t(Str.featOcrSub), Violet) }
            Spacer(Modifier.height(9.dp))
            Box(Modifier.staggeredReveal(7)) { FeatureRow(Icons.Rounded.AutoFixHigh, t(Str.featQuality), t(Str.featQualitySub), Violet) }
            Spacer(Modifier.height(9.dp))
            Box(Modifier.staggeredReveal(8)) { FeatureRow(Icons.Rounded.AutoStories, t(Str.featNextFile), t(Str.featNextFileSub), Ice) }
            Spacer(Modifier.height(26.dp))
            GradientButton(
                text = t(Str.getStarted),
                onClick = {
                    onDone()
                    if (!StorageAccess.hasAccess(context)) {
                        activity?.let { StorageAccess.request(it) }
                    }
                },
                modifier = Modifier.fillMaxWidth().staggeredReveal(9),
                icon = Icons.Rounded.Bolt,
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun FeatureRow(icon: ImageVector, title: String, subtitle: String, tint: Color) {
    GlassCard(
        shape = RoundedCornerShape(22.dp),
        contentPadding = PaddingValues(12.dp),
        onClick = null,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTile(icon, tint, 44.dp)
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Ink, maxLines = 2)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
    }
}
