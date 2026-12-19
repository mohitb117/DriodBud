package com.example.sensors

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.model.CalendarEventItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val TAG = "CalendarReader"

class CalendarReader(private val context: Context) {

    fun hasCalendarPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadUpcomingEvents(hoursAhead: Long = 24L): List<CalendarEventItem> =
        withContext(Dispatchers.IO) {
            if (!hasCalendarPermission()) return@withContext emptyList()

            val now = System.currentTimeMillis()
            val endWindow = now + TimeUnit.HOURS.toMillis(hoursAhead)

            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, now - TimeUnit.MINUTES.toMillis(30))
            ContentUris.appendId(builder, endWindow)

            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.ALL_DAY
            )

            val events = mutableListOf<CalendarEventItem>()
            try {
                context.contentResolver.query(
                    builder.build(),
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                    val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                    val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                    val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                    val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                    val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)

                    while (cursor.moveToNext() && events.size < 20) {
                        val id = if (idIdx >= 0) cursor.getLong(idIdx) else 0L
                        val title = if (titleIdx >= 0) {
                            cursor.getString(titleIdx)?.trim().orEmpty().ifBlank { "Untitled Event" }
                        } else {
                            "Untitled Event"
                        }
                        val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else now
                        val end = if (endIdx >= 0) cursor.getLong(endIdx) else begin + 1800_000L
                        val location = if (locIdx >= 0) cursor.getString(locIdx).orEmpty() else ""
                        val allDay = if (allDayIdx >= 0) cursor.getInt(allDayIdx) == 1 else false

                        if (end >= now) {
                            events.add(
                                CalendarEventItem(
                                    id = id,
                                    title = title,
                                    startTimeMillis = begin,
                                    endTimeMillis = end,
                                    location = location,
                                    isAllDay = allDay,
                                    isOngoing = !allDay && now in begin..end
                                )
                            )
                        }
                    }
                }
            } catch (e: SecurityException) {
                Log.w(TAG, "Calendar permission revoked during query", e)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to query device calendar", e)
            }
            events
        }
}
