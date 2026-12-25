package com.vibecomics.app

import android.graphics.Color as GColor
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.SystemBarStyle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.vibecomics.app.core.KeyBus
import com.vibecomics.app.core.Lang
import com.vibecomics.app.core.LocalLang
import com.vibecomics.app.core.configureAppCheck
import com.vibecomics.app.ui.theme.VibeTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(GColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(GColor.TRANSPARENT),
        )
        val app = application as VibeApplication
        setContent {
            val lang = app.prefs.lang
            val accent = app.prefs.accentTheme
            val customAccent = app.prefs.customAccent
            val themeOpacity = app.prefs.themeOpacity
            val direction = if (lang == Lang.FA) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(
                LocalApp provides app,
                LocalLang provides lang,
                LocalLayoutDirection provides direction,
            ) {
                VibeTheme(lang, accent, customAccent, themeOpacity) {
                    VibeApp()
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val handled = KeyBus.handler?.invoke(event.keyCode) ?: false
            if (handled) return true
        }
        return super.dispatchKeyEvent(event)
    }
}
