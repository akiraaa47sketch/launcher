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
}
