package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class WorkHoursWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAppWidget(context: Context, balance: Double = 0.0) {
            updateAllWidgets(context)
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, WorkHoursWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (appWidgetId in appWidgetIds) {
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }

        private fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_work_hours)

            // Click intent to open MainActivity
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)

            // Load balance and today's record asynchronously from database
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val records = db.workDayDao().getAllRecords().first()
                    val settings = db.appSettingsDao().getSettings().first()

                    val initialBalance = settings?.initialBalanceHours ?: 0
                    val totalDelta = records.sumOf { it.delta }
                    val currentBalance = initialBalance + totalDelta

                    val todayStr = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                    val todayRecord = db.workDayDao().getRecordByDateSync(todayStr)

                    val balanceFormatted = if (currentBalance > 0) {
                        "+$currentBalance ч"
                    } else if (currentBalance < 0) {
                        "$currentBalance ч"
                    } else {
                        "0 ч"
                    }

                    val balanceColor = if (currentBalance >= 0) {
                        Color.parseColor("#34D399") // Emerald
                    } else {
                        Color.parseColor("#F87171") // Rose/Coral
                    }

                    val todayInfoText = if (todayRecord != null) {
                        val workedFormatted = "${todayRecord.workedHours} ч"
                        val deltaFormatted = if (todayRecord.delta > 0) {
                            "(+${todayRecord.delta} ч)"
                        } else if (todayRecord.delta < 0) {
                            "(${todayRecord.delta} ч)"
                        } else {
                            "(норма)"
                        }
                        "Сегодня: $workedFormatted $deltaFormatted"
                    } else {
                        "Сегодня: не отмечено"
                    }

                    views.setTextViewText(R.id.widget_balance_value, balanceFormatted)
                    views.setTextColor(R.id.widget_balance_value, balanceColor)
                    views.setTextViewText(R.id.widget_today_info, todayInfoText)

                    appWidgetManager.updateAppWidget(appWidgetId, views)
                } catch (e: Exception) {
                    // Fallback
                    views.setTextViewText(R.id.widget_balance_value, "0 ч")
                    views.setTextViewText(R.id.widget_today_info, "Нажмите для открытия")
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }
}
