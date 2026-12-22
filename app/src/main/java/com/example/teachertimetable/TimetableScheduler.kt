package com.example.teachertimetable

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.io.BufferedReader
import java.util.Calendar
import java.util.Locale

object TimetableScheduler {

    fun scheduleTenMinBeforeAlarm(
        context: Context,
        subject: String,
        teacher: String,
        dayOfWeek: Int,
        hour: Int,
        minute: Int,
        reqCode: Int
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val now = Calendar.getInstance()
        val currentDayOfWeek = now.get(Calendar.DAY_OF_WEEK)

        var daysUntil = dayOfWeek - currentDayOfWeek
        if (daysUntil < 0) {
            daysUntil += 7
        }

        val classCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, daysUntil)
        }

        val reminderCalendar = (classCalendar.clone() as Calendar).apply {
            add(Calendar.MINUTE, -10)
        }

        val formattedTime = String.format(Locale.US, "%02d:%02d", hour, minute)
        val intent = Intent(context, ClassReminderReceiver::class.java).apply {
            putExtra("SUBJECT", if (teacher.isNotEmpty() && teacher != "Staff") "$subject ($teacher)" else subject)
            putExtra("TIME", formattedTime)
            putExtra("RAW_SUBJECT", subject)
            putExtra("RAW_TEACHER", teacher)
            putExtra("DAY_OF_WEEK", dayOfWeek)
            putExtra("HOUR", hour)
            putExtra("MINUTE", minute)
            putExtra("REQ_CODE", reqCode)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        var triggerTime = reminderCalendar.timeInMillis

        if (daysUntil == 0) {
            if (now.timeInMillis >= reminderCalendar.timeInMillis && now.timeInMillis < classCalendar.timeInMillis) {
                // Class starts in less than 10 minutes from now. Trigger alert immediately.
                triggerTime = now.timeInMillis + 1000
            } else if (now.timeInMillis >= classCalendar.timeInMillis) {
                // Today's class has already passed, schedule for next week
                reminderCalendar.add(Calendar.DAY_OF_YEAR, 7)
                triggerTime = reminderCalendar.timeInMillis
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                pendingIntent
            )
        }
    }

    fun rescheduleNextWeek(context: Context, intent: Intent) {
        val reqCode = intent.getIntExtra("REQ_CODE", -1)
        if (reqCode == -1) return

        val dayOfWeek = intent.getIntExtra("DAY_OF_WEEK", -1)
        val hour = intent.getIntExtra("HOUR", -1)
        val minute = intent.getIntExtra("MINUTE", -1)

        if (dayOfWeek == -1 || hour == -1 || minute == -1) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val classCalendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 7)
        }

        val reminderCalendar = (classCalendar.clone() as Calendar).apply {
            add(Calendar.MINUTE, -10)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderCalendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminderCalendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                reminderCalendar.timeInMillis,
                pendingIntent
            )
        }
    }

    fun processCsvReader(
        context: Context,
        reader: BufferedReader
    ): List<Triple<String, Int, Pair<Int, Int>>> {
        val allEntries = mutableListOf<Triple<String, Int, Pair<Int, Int>>>()

        reader.useLines { lines ->
            lines.forEach { line ->
                val parts = line.split(",")
                val subject: String
                val dayOfWeek: Int
                val hour: Int
                val minute: Int

                if (parts.size >= 5) {
                    subject = parts[0].trim()
                    dayOfWeek = parts[2].trim().toIntOrNull() ?: return@forEach
                    hour = parts[3].trim().toIntOrNull() ?: return@forEach
                    minute = parts[4].trim().toIntOrNull() ?: return@forEach
                } else if (parts.size >= 4) {
                    subject = parts[0].trim()
                    dayOfWeek = parts[1].trim().toIntOrNull() ?: return@forEach
                    hour = parts[2].trim().toIntOrNull() ?: return@forEach
                    minute = parts[3].trim().toIntOrNull() ?: return@forEach
                } else {
                    return@forEach
                }

                allEntries.add(Triple(subject, dayOfWeek, Pair(hour, minute)))
            }
        }

        val slotMap = allEntries.groupBy { Triple(it.second, it.third.first, it.third.second) }

        for ((slot, entries) in slotMap) {
            val subjects = entries.map { it.first }.distinct()
            if (subjects.size == 1) {
                val dayOfWeek = slot.first
                val hour = slot.second
                val minute = slot.third
                val reqCode = dayOfWeek * 10000 + hour * 100 + minute
                scheduleTenMinBeforeAlarm(context, subjects[0], "Staff", dayOfWeek, hour, minute, reqCode)
            }
        }

        return allEntries
    }
}
