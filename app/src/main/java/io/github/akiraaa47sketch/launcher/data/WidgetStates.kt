package io.github.akiraaa47sketch.launcher.data

import androidx.compose.runtime.Immutable
import java.util.Calendar
import org.json.JSONObject

/**
 * The timer widget: the minutes chosen on its dial, and when the timer started
 * from it ends ([endsAt], wall clock ms; 0: not running). The alarm itself is the
 * clock app's: the widget only shows the time left.
 */
@Immutable
data class TimerWidgetState(val minutes: Int = 5, val endsAt: Long = 0L, val total: Long = 0L) {
    fun running(now: Long) = endsAt > now

    /** Done a moment ago: the widget celebrates for a minute. */
    fun justDone(now: Long) = endsAt in 1..now && now - endsAt < DONE_SHOWN_MS

    fun toJson(): String = JSONObject()
        .put("min", minutes)
        .apply { if (endsAt > 0) put("end", endsAt).put("total", total) }
        .toString()

    companion object {
        const val MAX_MINUTES = 60
        const val DONE_SHOWN_MS = 60_000L

        fun fromJson(json: String): TimerWidgetState = runCatching {
            val o = JSONObject(json)
            TimerWidgetState(
                minutes = o.optInt("min", 5).coerceIn(1, MAX_MINUTES),
                endsAt = o.optLong("end", 0L).coerceAtLeast(0L),
                total = o.optLong("total", 0L).coerceAtLeast(0L),
            )
        }.getOrDefault(TimerWidgetState())
    }
}

/** The water widget: the glasses drunk on [day] (yyyymmdd), out of [goal]. */
@Immutable
data class WaterState(val day: Int = 0, val count: Int = 0, val goal: Int = 8) {
    /** The glasses drunk today ([now]: wall clock ms): a new day starts at none. */
    fun countOn(now: Long): Int = if (day == dayOf(now)) count else 0

    fun added(now: Long, delta: Int): WaterState =
        copy(day = dayOf(now), count = (countOn(now) + delta).coerceIn(0, MAX_COUNT))

    /** The next goal of the ones offered (6, 8, 10, 12, then 6 again). */
    fun nextGoal(): WaterState = copy(goal = GOALS[(GOALS.indexOf(goal) + 1) % GOALS.size])

    fun toJson(): String = JSONObject().put("day", day).put("count", count).put("goal", goal).toString()

    companion object {
        const val GLASS_ML = 250
        const val MAX_COUNT = 30
        val GOALS = listOf(6, 8, 10, 12)

        fun dayOf(now: Long): Int {
            val c = Calendar.getInstance().apply { timeInMillis = now }
            return c.get(Calendar.YEAR) * 10_000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
        }

        fun fromJson(json: String): WaterState = runCatching {
            val o = JSONObject(json)
            WaterState(
                day = o.optInt("day", 0),
                count = o.optInt("count", 0).coerceIn(0, MAX_COUNT),
                goal = o.optInt("goal", 8).takeIf { it in GOALS } ?: 8,
            )
        }.getOrDefault(WaterState())
    }
}
