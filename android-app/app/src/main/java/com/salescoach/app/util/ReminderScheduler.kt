package com.salescoach.app.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Feature 5 — Follow-up Reminder.
 * Schedules a local notification for the follow_up_date / follow_up_time
 * extracted by the backend's AI pipeline, per the SRD example:
 *   Customer says "Call me next Monday" -> Follow-up Date: Monday, Time: 10:00 AM
 *
 * Call this right after the AI Analysis Screen receives a CallDetail with
 * non-null follow_up_date / follow_up_time.
 */
object ReminderScheduler {

    fun scheduleFollowUp(
        context: Context,
        callId: String,
        followUpDate: String, // "YYYY-MM-DD"
        followUpTime: String, // "HH:MM"
    ) {
        val date = LocalDate.parse(followUpDate)
        val time = LocalTime.parse(followUpTime)
        val triggerAtMillis = LocalDateTime.of(date, time)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra("call_id", callId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            callId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }
}
