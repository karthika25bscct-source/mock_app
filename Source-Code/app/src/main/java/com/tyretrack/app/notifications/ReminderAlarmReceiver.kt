package com.tyretrack.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "TyreTrack Reminder"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Check your vehicle tyres."
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001)
        NotificationHelper.showReminderNotification(context, notificationId, title, message)
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
