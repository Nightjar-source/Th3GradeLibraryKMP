package com.Nightjar.Th3GradeLibraryKMP

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object HeartbeatScheduler {
    fun scheduleHeartbeat(context: Context) {
        try {
            val syncInterval = com.Nightjar.Th3GradeLibraryKMP.network.SyncEngine.appSettings.value.syncInterval
            if (syncInterval == "on_open") {
                cancelHeartbeat(context)
                return
            }

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, HeartbeatReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                2002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val baseMinutes = when (syncInterval) {
                "15m" -> 15L
                "30m" -> 30L
                "1h"  -> 60L
                "6h"  -> 360L
                "12h" -> 720L
                "24h" -> 1440L
                else  -> 30L
            }

            // Dead Man's Switch offset (3-7 mins) so WorkManager runs first when healthy,
            // while waking the device from Doze/App Standby if WorkManager is deferred.
            val intervalMillis = (baseMinutes + (3..7).random()) * 60_000L
            val triggerAtMillis = System.currentTimeMillis() + intervalMillis

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: Exception) {}
    }

    fun cancelHeartbeat(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(context, HeartbeatReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                2002,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        } catch (_: Exception) {}
    }
}
