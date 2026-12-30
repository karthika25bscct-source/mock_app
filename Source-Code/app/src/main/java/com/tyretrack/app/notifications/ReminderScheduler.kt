package com.tyretrack.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

enum class ReminderKind(val titlePrefix: String) {
    PRESSURE("Tyre Pressure Check"),
    ROTATION("Tyre Rotation Due")
}

object ReminderScheduler {
    private const val PREFS_NAME = "tyretrack_scheduled_reminders"
    private const val KEY_IDS = "scheduled_keys"

    fun schedulePressureReminder(
        context: Context,
        vehicleId: String,
        vehicleName: String,
        triggerAtMillis: Long
    ) {
        scheduleReminder(
            context = context,
            key = "pressure_$vehicleId",
            kind = ReminderKind.PRESSURE,
            vehicleName = vehicleName,
            triggerAtMillis = triggerAtMillis
        )
    }

    fun scheduleRotationReminder(
        context: Context,
        vehicleId: String,
        vehicleName: String,
        triggerAtMillis: Long
    ) {
        scheduleReminder(
            context = context,
            key = "rotation_$vehicleId",
            kind = ReminderKind.ROTATION,
            vehicleName = vehicleName,
            triggerAtMillis = triggerAtMillis
        )
    }

    fun rescheduleAll(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val keys = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty()
        val now = System.currentTimeMillis()
        for (key in keys) {
            val triggerAt = prefs.getLong("${key}_time", 0L)
            val kindName = prefs.getString("${key}_kind", null) ?: continue
            val vehicleName = prefs.getString("${key}_vehicle", null) ?: continue
            val kind = runCatching { ReminderKind.valueOf(kindName) }.getOrNull() ?: continue
            if (triggerAt > now) {
                setAlarm(context, key, kind, vehicleName, triggerAt)
            }
        }
    }

    private fun scheduleReminder(
        context: Context,
        key: String,
        kind: ReminderKind,
        vehicleName: String,
        triggerAtMillis: Long
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val keys = prefs.getStringSet(KEY_IDS, emptySet()).orEmpty().toMutableSet()
        keys.add(key)
        prefs.edit()
            .putStringSet(KEY_IDS, keys)
            .putLong("${key}_time", triggerAtMillis)
            .putString("${key}_kind", kind.name)
            .putString("${key}_vehicle", vehicleName)
            .apply()

        setAlarm(context, key, kind, vehicleName, triggerAtMillis)
    }

    private fun setAlarm(
        context: Context,
        key: String,
        kind: ReminderKind,
        vehicleName: String,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderAlarmReceiver.EXTRA_TITLE, kind.titlePrefix)
            putExtra(
                ReminderAlarmReceiver.EXTRA_MESSAGE,
                when (kind) {
                    ReminderKind.PRESSURE -> "Time to check tyre pressure for $vehicleName."
                    ReminderKind.ROTATION -> "Tyre rotation is due for $vehicleName."
                }
            )
            putExtra(ReminderAlarmReceiver.EXTRA_NOTIFICATION_ID, key.hashCode())
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }
}
