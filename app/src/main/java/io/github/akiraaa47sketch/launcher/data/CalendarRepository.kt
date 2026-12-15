package io.github.akiraaa47sketch.launcher.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

@Immutable
sealed interface CalendarState {
    data object NoPermission : CalendarState
    data object NoEvents : CalendarState
    data class Next(val title: String, val begin: Long, val allDay: Boolean) : CalendarState
}

/** An event of the agenda widget. All-day events begin at midnight UTC. */
@Immutable
data class AgendaEvent(val title: String, val begin: Long, val end: Long, val allDay: Boolean)

/** The next event of today, read from the phone's calendars. */
class CalendarRepository(private val context: Context) {

    fun hasPermission() =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    suspend fun nextEventToday(): CalendarState = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext CalendarState.NoPermission
        val now = System.currentTimeMillis()
        val end = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
        }.timeInMillis
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, start)
            ContentUris.appendId(it, end)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        runCatching {
            context.contentResolver.query(
                uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                var allDayEvent: CalendarState.Next? = null
                while (c.moveToNext()) {
                    val title = c.getString(0)?.takeIf { it.isNotBlank() } ?: "(Sem título)"
                    val begin = c.getLong(1)
                    val finish = c.getLong(2)
                    val allDay = c.getInt(3) == 1
                    if (allDay) {
                        if (allDayEvent == null) allDayEvent = CalendarState.Next(title, begin, true)
                        continue
                    }
                    if (finish > now) return@runCatching CalendarState.Next(title, begin, false)
                }
                allDayEvent ?: CalendarState.NoEvents
            } ?: CalendarState.NoEvents
        }.getOrDefault(CalendarState.NoEvents)
    }

    /** The events from now to [days] days ahead, at most [limit]. */
    suspend fun upcoming(days: Int = 7, limit: Int = 8): List<AgendaEvent> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()
        val now = System.currentTimeMillis()
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }.timeInMillis
        val end = now + days * 24L * 60 * 60 * 1000
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, start)
            ContentUris.appendId(it, end)
        }.build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
        )
        val utcOffset = java.util.TimeZone.getDefault().getOffset(now)
        runCatching {
            val events = mutableListOf<AgendaEvent>()
            context.contentResolver.query(
                uri, projection, null, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext() && events.size < limit) {
                    val title = c.getString(0)?.takeIf { it.isNotBlank() } ?: "(Sem título)"
                    val begin = c.getLong(1)
                    val finish = c.getLong(2)
                    val allDay = c.getInt(3) == 1
                    // all-day events end at midnight UTC of the next day
                    val finishLocal = if (allDay) finish - utcOffset else finish
                    if (finishLocal <= now) continue
                    events += AgendaEvent(title, begin, finish, allDay)
                }
            }
            events
        }.getOrDefault(emptyList())
    }
}
