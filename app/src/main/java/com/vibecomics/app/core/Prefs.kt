package com.vibecomics.app.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Persisted app preferences and reader defaults.
 * Every field is backed by Compose state, so toggling a setting updates all screens live.
 */
class AppPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("vibe_prefs", Context.MODE_PRIVATE)

    var lang by mutableStateOf(if (sp.getString("lang", null) == Lang.EN.name) Lang.EN else Lang.FA)
        private set
    @kotlin.jvm.JvmName("applyLang")
    fun setLang(v: Lang) {
        lang = v
        sp.edit().putString("lang", v.name).apply()
    }

    var onboarded by mutableStateOf(sp.getBoolean("onboarded", false))
        private set
    fun completeOnboarding() {
        onboarded = true
        sp.edit().putBoolean("onboarded", true).apply()
    }

    var rtl by mutableStateOf(sp.getBoolean("rtl", false))
        private set
    @kotlin.jvm.JvmName("applyRtl")
    fun setRtl(v: Boolean) {
        rtl = v
        sp.edit().putBoolean("rtl", v).apply()
    }

    var layout by mutableStateOf(enum(sp, "layout", ReadLayout.SINGLE))
        private set
    @kotlin.jvm.JvmName("applyLayout")
    fun setLayout(v: ReadLayout) {
        layout = v
        sp.edit().putString("layout", v.name).apply()
    }

    var fit by mutableStateOf(enum(sp, "fit", FitMode.HEIGHT))
        private set
    @kotlin.jvm.JvmName("applyFit")
    fun setFit(v: FitMode) {
        fit = v
        sp.edit().putString("fit", v.name).apply()
    }

    var coverAlone by mutableStateOf(sp.getBoolean("coverAlone", true))
        private set
    @kotlin.jvm.JvmName("applyCoverAlone")
    fun setCoverAlone(v: Boolean) {
        coverAlone = v
        sp.edit().putBoolean("coverAlone", v).apply()
    }

    var crop by mutableStateOf(sp.getBoolean("crop", false))
        private set
    @kotlin.jvm.JvmName("applyCrop")
    fun setCrop(v: Boolean) {
        crop = v
        sp.edit().putBoolean("crop", v).apply()
    }

    var filter by mutableStateOf(enum(sp, "filter", FilterMode.NONE))
        private set
    @kotlin.jvm.JvmName("applyFilter")
    fun setFilter(v: FilterMode) {
        filter = v
        sp.edit().putString("filter", v.name).apply()
    }

    var brightness by mutableStateOf(sp.getInt("brightness", 50))
        private set
    @kotlin.jvm.JvmName("applyBrightness")
    fun setBrightness(v: Int) {
        val clamped = v.coerceIn(0, 100)
        brightness = clamped
        sp.edit().putInt("brightness", clamped).apply()
    }

    var bg by mutableStateOf(enum(sp, "bg", BgMode.BLACK))
        private set
    @kotlin.jvm.JvmName("applyBg")
    fun setBg(v: BgMode) {
        bg = v
        sp.edit().putString("bg", v.name).apply()
    }

    var keepOn by mutableStateOf(sp.getBoolean("keepOn", true))
        private set
    @kotlin.jvm.JvmName("applyKeepOn")
    fun setKeepOn(v: Boolean) {
        keepOn = v
        sp.edit().putBoolean("keepOn", v).apply()
    }

    var fullscreen by mutableStateOf(sp.getBoolean("fullscreen", true))
        private set
    @kotlin.jvm.JvmName("applyFullscreen")
    fun setFullscreen(v: Boolean) {
        fullscreen = v
        sp.edit().putBoolean("fullscreen", v).apply()
    }

    var volumeKeys by mutableStateOf(sp.getBoolean("volumeKeys", true))
        private set
    @kotlin.jvm.JvmName("applyVolumeKeys")
    fun setVolumeKeys(v: Boolean) {
        volumeKeys = v
        sp.edit().putBoolean("volumeKeys", v).apply()
    }

    var gaps by mutableStateOf(sp.getBoolean("gaps", true))
        private set
    @kotlin.jvm.JvmName("applyGaps")
    fun setGaps(v: Boolean) {
        gaps = v
        sp.edit().putBoolean("gaps", v).apply()
    }

    var browserGrid by mutableStateOf(sp.getBoolean("browserGrid", true))
        private set
    @kotlin.jvm.JvmName("applyBrowserGrid")
    fun setBrowserGrid(v: Boolean) {
        browserGrid = v
        sp.edit().putBoolean("browserGrid", v).apply()
    }

    var browserSort by mutableStateOf(enum(sp, "browserSort", SortMode.NAME_ASC))
        private set
    @kotlin.jvm.JvmName("applyBrowserSort")
    fun setBrowserSort(v: SortMode) {
        browserSort = v
        sp.edit().putString("browserSort", v.name).apply()
    }

    var libraryFilter by mutableStateOf(sp.getInt("libraryFilter", 0))
        private set
    @kotlin.jvm.JvmName("applyLibraryFilter")
    fun setLibraryFilter(v: Int) {
        libraryFilter = v
        sp.edit().putInt("libraryFilter", v).apply()
    }

    var autoScroll by mutableStateOf(sp.getBoolean("autoScroll", false))
        private set
    @kotlin.jvm.JvmName("applyAutoScroll")
    fun setAutoScroll(v: Boolean) {
        autoScroll = v
        sp.edit().putBoolean("autoScroll", v).apply()
    }

    var autoScrollSpeed by mutableStateOf(sp.getInt("autoScrollSpeed", 4).coerceIn(1, 10))
        private set
    @kotlin.jvm.JvmName("applyAutoScrollSpeed")
    fun setAutoScrollSpeed(v: Int) {
        val clamped = v.coerceIn(1, 10)
        autoScrollSpeed = clamped
        sp.edit().putInt("autoScrollSpeed", clamped).apply()
    }

    var dailyGoal by mutableStateOf(sp.getInt("dailyGoal", 20).coerceIn(5, 200))
        private set
    @kotlin.jvm.JvmName("applyDailyGoal")
    fun setDailyGoal(v: Int) {
        val clamped = v.coerceIn(5, 200)
        dailyGoal = clamped
        sp.edit().putInt("dailyGoal", clamped).apply()
    }

    /** Slideshow for paged modes: automatically turn pages after a few seconds. */
    var autoNext by mutableStateOf(sp.getBoolean("autoNext", false))
        private set
    @kotlin.jvm.JvmName("applyAutoNext")
    fun setAutoNext(v: Boolean) {
        autoNext = v
        sp.edit().putBoolean("autoNext", v).apply()
    }

    /** Library sort: 0 = last read, 1 = name, 2 = progress. */
    var librarySort by mutableStateOf(sp.getInt("librarySort", 0))
        private set
    @kotlin.jvm.JvmName("applyLibrarySort")
    fun setLibrarySort(v: Int) {
        val clamped = v.coerceIn(0, 2)
        librarySort = clamped
        sp.edit().putInt("librarySort", clamped).apply()
    }

    /** Image quality enhancement: off by default, level 1 = standard, 2 = ultra. */
    var qualityEnhance by mutableStateOf(sp.getBoolean("qualityEnhance", false))
        private set
    @kotlin.jvm.JvmName("applyQualityEnhance")
    fun setQualityEnhance(v: Boolean) {
        qualityEnhance = v
        sp.edit().putBoolean("qualityEnhance", v).apply()
    }

    var qualityLevel by mutableStateOf(sp.getInt("qualityLevel", 1).coerceIn(1, 3))
        private set
    @kotlin.jvm.JvmName("applyQualityLevel")
    fun setQualityLevel(v: Int) {
        val clamped = v.coerceIn(1, 3)
        qualityLevel = clamped
        sp.edit().putInt("qualityLevel", clamped).apply()
    }

    /** Extra page contrast for the reader: 50 = neutral, 0..100 (subtle, never clips the art). */
    var contrast by mutableStateOf(sp.getInt("contrast", 50).coerceIn(0, 100))
        private set
    @kotlin.jvm.JvmName("applyContrast")
    fun setContrast(v: Int) {
        val clamped = v.coerceIn(0, 100)
        contrast = clamped
        sp.edit().putInt("contrast", clamped).apply()
    }

    /** Webtoon gap size: 0 = none, 1 = small, 2 = medium, 3 = large. */
    var gapSize by mutableStateOf(sp.getInt("gapSize", 1).coerceIn(0, 3))
        private set
    @kotlin.jvm.JvmName("applyGapSize")
    fun setGapSize(v: Int) {
        val clamped = v.coerceIn(0, 3)
        gapSize = clamped
        sp.edit().putInt("gapSize", clamped).apply()
    }

    /** Hide reader controls automatically after a few seconds of reading. */
    var autoHide by mutableStateOf(sp.getBoolean("autoHide", true))
        private set
    @kotlin.jvm.JvmName("applyAutoHide")
    fun setAutoHide(v: Boolean) {
        autoHide = v
        sp.edit().putBoolean("autoHide", v).apply()
    }

    /** Preload upcoming pages in the background for smoother reading. */
    var prefetch by mutableStateOf(sp.getBoolean("prefetch", true))
        private set
    @kotlin.jvm.JvmName("applyPrefetch")
    fun setPrefetch(v: Boolean) {
        prefetch = v
        sp.edit().putBoolean("prefetch", v).apply()
    }

    /** OCR + translation overlay for page text. Needs internet for the translation step. */
    var translateEnabled by mutableStateOf(sp.getBoolean("translateEnabled", false))
        private set
    @kotlin.jvm.JvmName("applyTranslateEnabled")
    fun setTranslateEnabled(v: Boolean) {
        translateEnabled = v
        sp.edit().putBoolean("translateEnabled", v).apply()
    }

    var translateScript by mutableStateOf(enum(sp, "translateScript", OcrScript.AUTO))
        private set
    @kotlin.jvm.JvmName("applyTranslateScript")
    fun setTranslateScript(v: OcrScript) {
        translateScript = v
        sp.edit().putString("translateScript", v.name).apply()
    }

    /** Output language for OCR translation. Default is Persian ("fa"). */
    var translateTarget by mutableStateOf(sp.getString("translateTarget", "fa")?.takeIf { it.isNotBlank() } ?: "fa")
        private set
    @kotlin.jvm.JvmName("applyTranslateTarget")
    fun setTranslateTarget(v: String) {
        val code = if (v.isBlank()) "fa" else v
        translateTarget = code
        sp.edit().putString("translateTarget", code).apply()
    }

    /** The user confirmed they are 18 or older. */
    var adultConfirmed by mutableStateOf(sp.getBoolean("adultConfirmed", false))
        private set
    @kotlin.jvm.JvmName("applyAdultConfirmed")
    fun setAdultConfirmed(v: Boolean) {
        adultConfirmed = v
        sp.edit().putBoolean("adultConfirmed", v).apply()
    }

    /** The 18+ section of Explore. It can only be on after the age check. */
    var adultMode by mutableStateOf(sp.getBoolean("adultMode", false) && sp.getBoolean("adultConfirmed", false))
        private set
    @kotlin.jvm.JvmName("applyAdultMode")
    fun setAdultMode(v: Boolean) {
        val on = v && adultConfirmed
        adultMode = on
        sp.edit().putBoolean("adultMode", on).apply()
    }

    /** Use public backup routes when an online source is blocked. */
    var onlineRelay by mutableStateOf(sp.getBoolean("onlineRelay", true))
        private set
    @kotlin.jvm.JvmName("applyOnlineRelay")
    fun setOnlineRelay(v: Boolean) {
        onlineRelay = v
        sp.edit().putBoolean("onlineRelay", v).apply()
    }

    /** Optional user proxy URL / template. */
    var onlineProxy by mutableStateOf(sp.getString("onlineProxy", "") ?: "")
        private set
    @kotlin.jvm.JvmName("applyOnlineProxy")
    fun setOnlineProxy(v: String) {
        val clean = v.trim()
        onlineProxy = clean
        sp.edit().putString("onlineProxy", clean).apply()
    }

    /** Accent color theme (personalization). */
    var accentTheme by mutableStateOf(AccentTheme.fromKey(sp.getString("accentKey", null)))
        private set
    @kotlin.jvm.JvmName("applyAccentTheme")
    fun setAccentTheme(v: AccentTheme) {
        accentTheme = v
        sp.edit().putString("accentKey", v.key).apply()
    }

    /** Background style: Aurora, Calm, AMOLED, Gradient, Neon or Mesh. */
    var bgStyle by mutableStateOf(enum(sp, "bgStyle", BgStyle.CALM))
        private set
    @kotlin.jvm.JvmName("applyBgStyle")
    fun setBgStyle(v: BgStyle) {
        bgStyle = v
        sp.edit().putString("bgStyle", v.name).apply()
    }

    /** Custom accent color (ARGB). 0 means "use the preset" [accentTheme]. */
    var customAccent by mutableStateOf(sp.getLong("customAccent", 0L))
        private set
    @kotlin.jvm.JvmName("applyCustomAccent")
    fun setCustomAccent(argb: Long) {
        customAccent = argb
        sp.edit().putLong("customAccent", argb).apply()
    }
    fun clearCustomAccent() {
        customAccent = 0L
        sp.edit().remove("customAccent").apply()
    }

    /** Glow / glass intensity of the theme background, 0..100 (default 70). */
    var themeOpacity by mutableStateOf(sp.getInt("themeOpacity", 70).coerceIn(0, 100))
        private set
    @kotlin.jvm.JvmName("applyThemeOpacity")
    fun setThemeOpacity(v: Int) {
        val c = v.coerceIn(0, 100)
        themeOpacity = c
        sp.edit().putInt("themeOpacity", c).apply()
    }

    /** Returns the theme to the default look: preset indigo, calm background, 70% glow. */
    fun resetThemeDefaults() {
        clearCustomAccent()
        setAccentTheme(AccentTheme.INDIGO)
        setBgStyle(BgStyle.CALM)
        setThemeOpacity(70)
    }

    /** Resource profile for image enhancement (low / balanced / high). */
    var qualityResource by mutableStateOf(enum(sp, "qualityResource", QualityResource.BALANCED))
        private set
    @kotlin.jvm.JvmName("applyQualityResource")
    fun setQualityResource(v: QualityResource) {
        qualityResource = v
        sp.edit().putString("qualityResource", v.name).apply()
    }

    // ---------------- Optional AI translator (OpenAI-compatible) ----------------
    var aiTranslateUrl by mutableStateOf(sp.getString("aiTranslateUrl", "") ?: "")
        private set
    @kotlin.jvm.JvmName("applyAiTranslateUrl")
    fun setAiTranslateUrl(v: String) {
        val clean = v.trim()
        aiTranslateUrl = clean
        sp.edit().putString("aiTranslateUrl", clean).apply()
    }

    var aiTranslateKey by mutableStateOf(sp.getString("aiTranslateKey", "") ?: "")
        private set
    @kotlin.jvm.JvmName("applyAiTranslateKey")
    fun setAiTranslateKey(v: String) {
        val clean = v.trim()
        aiTranslateKey = clean
        sp.edit().putString("aiTranslateKey", clean).apply()
    }

    var aiTranslateModel by mutableStateOf(sp.getString("aiTranslateModel", "") ?: "")
        private set
    @kotlin.jvm.JvmName("applyAiTranslateModel")
    fun setAiTranslateModel(v: String) {
        val clean = v.trim()
        aiTranslateModel = clean
        sp.edit().putString("aiTranslateModel", clean).apply()
    }

    /** Optional glossary: "term=ترجمه" per line, applied by the translator. */
    var translatorGlossary by mutableStateOf(sp.getString("translatorGlossary", "") ?: "")
        private set
    @kotlin.jvm.JvmName("applyTranslatorGlossary")
    fun setTranslatorGlossary(v: String) {
        translatorGlossary = v
        sp.edit().putString("translatorGlossary", v).apply()
    }

    /** Translation engine: GEMINI_AI (default), ONLINE_GOOGLE, or CUSTOM_AI. */
    var translateEngine by mutableStateOf(enum(sp, "translateEngine", TranslationEngine.GEMINI_AI))
        private set
    @kotlin.jvm.JvmName("applyTranslateEngine")
    fun setTranslateEngine(v: TranslationEngine) {
        translateEngine = v
        sp.edit().putString("translateEngine", v.name).apply()
    }

    /** Optional custom system prompt for AI translation (blank = built-in natural tone prompt). */
    var aiTranslatePrompt by mutableStateOf(sp.getString("aiTranslatePrompt", "") ?: "")
        private set
    @kotlin.jvm.JvmName("applyAiTranslatePrompt")
    fun setAiTranslatePrompt(v: String) {
        aiTranslatePrompt = v
        sp.edit().putString("aiTranslatePrompt", v).apply()
    }

    // ---------------- App lock ----------------
    private var pinHash by mutableStateOf(sp.getString("pinHash", "") ?: "")
    private var pinSalt by mutableStateOf(sp.getString("pinSalt", "") ?: "")
    var lockEnabled by mutableStateOf(sp.getBoolean("lockEnabled", false) && pinHash.isNotEmpty())
        private set
    var lockOnBackground by mutableStateOf(sp.getBoolean("lockOnBackground", true))
        private set
    var biometricUnlock by mutableStateOf(sp.getBoolean("biometricUnlock", false))
        private set

    val hasPin: Boolean get() = pinHash.isNotEmpty()

    private fun hashPin(salt: String, pin: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** Saves a new PIN (4-6 digits) and turns the app lock on. */
    fun setPin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        val hash = hashPin(salt, pin)
        pinSalt = salt
        pinHash = hash
        lockEnabled = true
        sp.edit().putString("pinSalt", salt).putString("pinHash", hash).putBoolean("lockEnabled", true).apply()
    }

    fun verifyPin(pin: String): Boolean = pinHash.isNotEmpty() && hashPin(pinSalt, pin) == pinHash

    /** Turns the app lock off and forgets the PIN. */
    fun clearLock() {
        pinHash = ""
        pinSalt = ""
        lockEnabled = false
        biometricUnlock = false
        sp.edit().remove("pinHash").remove("pinSalt").putBoolean("lockEnabled", false).putBoolean("biometricUnlock", false).apply()
    }

    fun enableLock(v: Boolean) {
        if (v && !hasPin) return
        lockEnabled = v
        sp.edit().putBoolean("lockEnabled", v).apply()
    }

    @kotlin.jvm.JvmName("applyLockOnBackground")
    fun setLockOnBackground(v: Boolean) {
        lockOnBackground = v
        sp.edit().putBoolean("lockOnBackground", v).apply()
    }

    @kotlin.jvm.JvmName("applyBiometricUnlock")
    fun setBiometricUnlock(v: Boolean) {
        biometricUnlock = v
        sp.edit().putBoolean("biometricUnlock", v).apply()
    }

    var hintShown by mutableStateOf(sp.getBoolean("hintShown", false))
        private set
    fun markHintShown() {
        if (!hintShown) {
            hintShown = true
            sp.edit().putBoolean("hintShown", true).apply()
        }
    }

    fun resetReaderDefaults() {
        setRtl(false)
        setLayout(ReadLayout.SINGLE)
        setFit(FitMode.HEIGHT)
        setCoverAlone(true)
        setCrop(false)
        setFilter(FilterMode.NONE)
        setBrightness(50)
        setBg(BgMode.BLACK)
        setKeepOn(true)
        setVolumeKeys(true)
        setGaps(true)
        setAutoScroll(false)
        setAutoScrollSpeed(4)
        setAutoNext(false)
        setContrast(50)
        setGapSize(1)
        setAutoHide(true)
        setPrefetch(true)
        setTranslateScript(OcrScript.AUTO)
        setTranslateTarget("fa")
    }

    private inline fun <reified T : Enum<T>> enum(sp: android.content.SharedPreferences, key: String, default: T): T {
        val raw = sp.getString(key, null) ?: return default
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
    }
}
