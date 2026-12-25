package com.vibecomics.app.ui.reader

import com.vibecomics.app.ui.theme.Bg
import com.vibecomics.app.core.BgMode
import androidx.compose.ui.graphics.Color

enum class TapZone { LEFT, CENTER, RIGHT }

fun tapZoneFor(xFraction: Float): TapZone = when {
    xFraction < 0.32f -> TapZone.LEFT
    xFraction > 0.68f -> TapZone.RIGHT
    else -> TapZone.CENTER
}

/** +1 means "next page", -1 means "previous page", 0 means "no page change". */
fun pageDeltaForZone(zone: TapZone, rtl: Boolean): Int = when (zone) {
    TapZone.CENTER -> 0
    TapZone.LEFT -> if (rtl) 1 else -1
    TapZone.RIGHT -> if (rtl) -1 else 1
}

/**
 * Groups pages into spreads for two-page mode.
 * With "cover alone", page 0 stands by itself and (1,2), (3,4)… follow.
 */
fun buildSpreads(pageCount: Int, coverAlone: Boolean): List<List<Int>> {
    if (pageCount <= 0) return emptyList()
    val result = ArrayList<List<Int>>()
    var i = 0
    if (coverAlone) {
        result.add(listOf(0))
        i = 1
    }
    while (i < pageCount) {
        if (i + 1 < pageCount) {
            result.add(listOf(i, i + 1))
            i += 2
        } else {
            result.add(listOf(i))
            i += 1
        }
    }
    return result
}

fun spreadIndexOfPage(spreads: List<List<Int>>, page: Int): Int {
    if (spreads.isEmpty()) return 0
    val idx = spreads.indexOfFirst { it.contains(page) }
    return if (idx >= 0) idx else 0
}

fun readerBackgroundColor(mode: BgMode): Color = when (mode) {
    BgMode.BLACK -> Color(0xFF000000)
    BgMode.CHARCOAL -> Color(0xFF15151B)
    BgMode.WHITE -> Color(0xFFF3F1EC)
}
