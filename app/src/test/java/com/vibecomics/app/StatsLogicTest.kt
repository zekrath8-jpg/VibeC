package com.vibecomics.app

import com.vibecomics.app.data.StatsStore
import com.vibecomics.app.data.computeBadges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class StatsLogicTest {
    private fun key(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return StatsStore.dayKey(cal.timeInMillis)
    }

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val daily = mapOf(key(0) to 4, key(1) to 3, key(2) to 5, key(4) to 2)
        assertEquals(3, StatsStore.streak(daily))
    }

    @Test
    fun streakFallsBackToYesterday() {
        val daily = mapOf(key(1) to 3, key(2) to 5)
        assertEquals(2, StatsStore.streak(daily))
    }

    @Test
    fun lastDaysReturnsOldestFirst() {
        val days = StatsStore.lastDays(mapOf(key(0) to 7, key(2) to 3), 7)
        assertEquals(7, days.size)
        assertEquals(key(6), days.first().first)
        assertEquals(7, days.last().second)
        assertEquals(3, days[4].second)
    }

    @Test
    fun streakIsZeroWhenNoReading() {
        assertEquals(0, StatsStore.streak(emptyMap()))
    }

    @Test
    fun longestStreakFindsBestRun() {
        val daily = mapOf(
            key(0) to 1,
            key(1) to 2,
            key(4) to 1,
            key(5) to 1,
            key(6) to 1,
        )
        assertEquals(3, StatsStore.longestStreak(daily))
        assertEquals(0, StatsStore.longestStreak(emptyMap()))
    }

    @Test
    fun badgesUnlockAtTargets() {
        val locked = computeBadges(0, 0L, 0, 0, 0, 0, 0)
        assertTrue(locked.none { it.unlocked })
        assertFalse(locked.first().unlocked)

        val unlocked = computeBadges(
            totalPages = 1000,
            totalMillis = 10 * 60 * 60 * 1000L,
            streak = 30,
            bestStreak = 30,
            finished = 5,
            sessions = 10,
            bestDay = 50,
        )
        assertTrue(unlocked.all { it.unlocked })
    }

    @Test
    fun badgeProgressIsPartialAndClamped() {
        val badges = computeBadges(50, 30 * 60 * 1000L, 2, 2, 0, 10, 50)
        val pages100 = badges.first { it.id == "pages_100" }
        assertEquals(0.5f, pages100.fraction, 0.001f)
        assertFalse(pages100.unlocked)
        val sessions = badges.first { it.id == "sessions_10" }
        assertTrue(sessions.unlocked)
        val first = badges.first { it.id == "first_page" }
        assertEquals(1f, first.fraction, 0.001f)
    }
}
