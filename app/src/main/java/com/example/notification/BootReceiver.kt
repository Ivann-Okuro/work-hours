package com.example.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val settings = db.appSettingsDao().getSettings().first()
                    if (settings != null && settings.eveningReminderEnabled) {
                        WorkReminderScheduler.scheduleDailyReminder(
                            context,
                            settings.reminderHour,
                            settings.reminderMinute
                        )
                    }
                } catch (ignored: Exception) {}
            }
        }
    }
}
