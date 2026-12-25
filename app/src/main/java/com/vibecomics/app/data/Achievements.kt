package com.vibecomics.app.data

import com.vibecomics.app.core.L
import com.vibecomics.app.core.Str

/** Progress towards one reading badge. Pure data so it can be unit-tested. */
data class BadgeProgress(
    val id: String,
    val title: L,
    val desc: L,
    val current: Int,
    val target: Int,
) {
    val unlocked: Boolean get() = current >= target
    val fraction: Float get() = (current.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

/** Builds the achievement list from current reading stats. */
fun computeBadges(
    totalPages: Int,
    totalMillis: Long,
    streak: Int,
    bestStreak: Int,
    finished: Int,
    sessions: Int,
    bestDay: Int,
): List<BadgeProgress> {
    val minutes = (totalMillis / 60000L).toInt().coerceAtLeast(0)
    return listOf(
        BadgeProgress("first_page", Str.badgeFirstTitle, Str.badgeFirstDesc, totalPages, 1),
        BadgeProgress("pages_100", Str.badge100Title, Str.badge100Desc, totalPages, 100),
        BadgeProgress("pages_500", Str.badge500Title, Str.badge500Desc, totalPages, 500),
        BadgeProgress("pages_1000", Str.badge1000Title, Str.badge1000Desc, totalPages, 1000),
        BadgeProgress("time_1h", Str.badgeHourTitle, Str.badgeHourDesc, minutes, 60),
        BadgeProgress("time_10h", Str.badgeTenHoursTitle, Str.badgeTenHoursDesc, minutes, 600),
        BadgeProgress("streak_3", Str.badgeStreak3Title, Str.badgeStreak3Desc, bestStreak, 3),
        BadgeProgress("streak_7", Str.badgeStreak7Title, Str.badgeStreak7Desc, bestStreak, 7),
        BadgeProgress("streak_30", Str.badgeStreak30Title, Str.badgeStreak30Desc, bestStreak, 30),
        BadgeProgress("finish_1", Str.badgeFinish1Title, Str.badgeFinish1Desc, finished, 1),
        BadgeProgress("finish_5", Str.badgeFinish5Title, Str.badgeFinish5Desc, finished, 5),
        BadgeProgress("big_day", Str.badgeBigDayTitle, Str.badgeBigDayDesc, bestDay, 50),
        BadgeProgress("sessions_10", Str.badgeSessionsTitle, Str.badgeSessionsDesc, sessions, 10),
    )
}
