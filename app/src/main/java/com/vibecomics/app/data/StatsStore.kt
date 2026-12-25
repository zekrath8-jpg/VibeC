package com.vibecomics.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Reading statistics: pages per day, total pages and total reading time. */
class StatsStore(context: Context) {
    private val file = File(context.filesDir, "stats.json")
    private var lastSave = 0L

    var totalPages by mutableIntStateOf(0)
        private set
    var totalMillis by mutableLongStateOf(0L)
        private set
    var sessions by mutableIntStateOf(0)
        private set
    val daily = mutableStateMapOf<String, Int>()
    /** Reading time per day in milliseconds, keyed like [daily]. */
    val dailyMillis = mutableStateMapOf<String, Long>()

    init {
        load()
    }

    fun todayKey(): String = dayKey(System.currentTimeMillis())

    fun pagesToday(): Int = daily[todayKey()] ?: 0

    fun millisToday(): Long = dailyMillis[todayKey()] ?: 0L

    fun averageSessionMillis(): Long =
        if (sessions > 0) totalMillis / sessions else 0L

    fun bestDayMillis(): Long = dailyMillis.values.maxOrNull() ?: 0L

    fun activeDaysMillis(): Int = dailyMillis.count { it.value > 0L }

    fun streak(): Int = streak(daily, System.currentTimeMillis())

    fun bestDay(): Int = daily.values.maxOrNull() ?: 0

    fun activeDays(): Int = daily.count { it.value > 0 }

    fun bestStreak(): Int = longestStreak(daily)

    /** Counts one reading session (called when a comic opens). */
    fun addSession() {
        sessions += 1
        save()
    }

    fun addPages(count: Int) {
        if (count <= 0) return
        totalPages += count
        val key = todayKey()
        daily[key] = (daily[key] ?: 0) + count
        save()
    }

    /** Adds reading time in milliseconds. Writes to disk at most every 10 seconds. */
    fun addTime(millis: Long) {
        if (millis <= 0L) return
        totalMillis += millis
        val key = todayKey()
        dailyMillis[key] = (dailyMillis[key] ?: 0L) + millis
        val now = System.currentTimeMillis()
        if (now - lastSave > 5_000L) save()
    }

    fun reset() {
        totalPages = 0
        totalMillis = 0L
        sessions = 0
        daily.clear()
        dailyMillis.clear()
        save()
    }

    fun save() {
        runCatching {
            val root = JSONObject()
            root.put("totalPages", totalPages)
            root.put("totalMillis", totalMillis)
            root.put("sessions", sessions)
            val days = JSONObject()
            daily.forEach { (key, value) -> days.put(key, value) }
            root.put("daily", days)
            val times = JSONObject()
            dailyMillis.forEach { (key, value) -> times.put(key, value) }
            root.put("dailyMillis", times)
            file.writeText(root.toString())
            lastSave = System.currentTimeMillis()
        }
    }

    private fun load() {
        runCatching {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            totalPages = root.optInt("totalPages", 0).coerceAtLeast(0)
            totalMillis = root.optLong("totalMillis", 0L).coerceAtLeast(0L)
            sessions = root.optInt("sessions", 0).coerceAtLeast(0)
            root.optJSONObject("dailyMillis")?.let { times ->
                val copyTime = HashMap<String, Long>()
                val keys = times.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = times.optLong(key, 0L)
                    if (value > 0L) copyTime[key] = value
                }
                dailyMillis.clear()
                dailyMillis.putAll(copyTime)
            }
            val days = root.optJSONObject("daily") ?: return
            val copy = HashMap<String, Int>()
            val keys = days.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = days.optInt(key, 0)
                if (value > 0) copy[key] = value
            }
            daily.clear()
            daily.putAll(copy)
        }
    }

    companion object {
        fun dayKey(millis: Long): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

        /** Number of consecutive reading days that end today (or yesterday when today is still empty). */
        fun streak(daily: Map<String, Int>, now: Long = System.currentTimeMillis()): Int {
            val cal = Calendar.getInstance()
            cal.timeInMillis = now
            if ((daily[dayKey(cal.timeInMillis)] ?: 0) == 0) cal.add(Calendar.DAY_OF_YEAR, -1)
            var count = 0
            while ((daily[dayKey(cal.timeInMillis)] ?: 0) > 0) {
                count++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            return count
        }

        /** Longest run of consecutive reading days in the whole history. */
        fun longestStreak(daily: Map<String, Int>): Int {
            val keys = daily.filter { it.value > 0 }.keys.sorted()
            if (keys.isEmpty()) return 0
            var best = 1
            var run = 1
            for (i in 1 until keys.size) {
                val prev = keys[i - 1].split("-").mapNotNull { it.toIntOrNull() }
                val cur = keys[i].split("-").mapNotNull { it.toIntOrNull() }
                if (prev.size == 3 && cur.size == 3) {
                    val a = Calendar.getInstance().apply { set(prev[0], prev[1] - 1, prev[2]) }
                    val b = Calendar.getInstance().apply { set(cur[0], cur[1] - 1, cur[2]) }
                    a.add(Calendar.DAY_OF_YEAR, 1)
                    if (a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
                        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
                    ) {
                        run++
                        if (run > best) best = run
                        continue
                    }
                }
                run = 1
            }
            return best
        }

        /** Reading time (ms) for the last [days] days, oldest first. */
        fun lastDaysMillis(
            dailyMillis: Map<String, Long>,
            days: Int,
            now: Long = System.currentTimeMillis(),
        ): List<Pair<String, Long>> {
            val cal = Calendar.getInstance()
            cal.timeInMillis = now
            val out = ArrayList<Pair<String, Long>>(days)
            for (i in 0 until days) {
                val key = dayKey(cal.timeInMillis)
                out.add(key to (dailyMillis[key] ?: 0L))
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            out.reverse()
            return out
        }

        /** Page counts for the last [days] days, oldest first. */
        fun lastDays(
            daily: Map<String, Int>,
            days: Int,
            now: Long = System.currentTimeMillis(),
        ): List<Pair<String, Int>> {
            val cal = Calendar.getInstance()
            cal.timeInMillis = now
            val out = ArrayList<Pair<String, Int>>(days)
            for (i in 0 until days) {
                val key = dayKey(cal.timeInMillis)
                out.add(key to (daily[key] ?: 0))
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            out.reverse()
            return out
        }
    }
}
