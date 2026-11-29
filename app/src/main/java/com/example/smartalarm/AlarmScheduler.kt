package com.example.smartalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    fun schedule(context: Context, item: AlarmItem) {
        cancel(context, item.id)
        if (!item.enabled || item.days.isEmpty()) return

        val now = Calendar.getInstance()
        var next: Calendar? = null

        for (day in item.days) {
            val candidate = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, item.hour)
                set(Calendar.MINUTE, item.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                val delta = (day - get(Calendar.DAY_OF_WEEK) + 7) % 7
                add(Calendar.DAY_OF_YEAR, delta)
                if (!after(now)) add(Calendar.DAY_OF_YEAR, 7)
            }
            if (next == null || candidate.before(next)) next = candidate
        }

        val trigger = next?.timeInMillis ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("alarm_id", item.id)
        }
        val pending = PendingIntent.getBroadcast(
            context, item.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
            } else {
                manager.setExact(AlarmManager.RTC_WAKEUP, trigger, pending)
            }
        } catch (_: SecurityException) {
            // The user must grant "Alarms & reminders" access in Android settings.
        }
    }

    fun cancel(context: Context, id: Int) {
        val intent = Intent(context, AlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        manager.cancel(pending)
        pending.cancel()
    }

    fun scheduleAll(context: Context) {
        AlarmStore.getAll(context).forEach { schedule(context, it) }
    }
}
