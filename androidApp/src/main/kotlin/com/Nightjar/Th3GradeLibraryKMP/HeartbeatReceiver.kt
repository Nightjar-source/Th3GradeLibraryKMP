@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.Nightjar.Th3GradeLibraryKMP

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

import android.os.PowerManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Constraints
import androidx.work.NetworkType

object WakeLockManager {
    private val lock = Any()
    @Volatile
    var activeWakeLock: PowerManager.WakeLock? = null
        private set

    fun acquire(context: Context, tag: String, timeoutMs: Long = 3 * 60 * 1000L) {
        synchronized(lock) {
            try {
                activeWakeLock?.let {
                    if (it.isHeld) it.release()
                }
            } catch (_: Exception) {}
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager
            val wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, tag)
            wakeLock.setReferenceCounted(false)
            wakeLock.acquire(timeoutMs)
            activeWakeLock = wakeLock
        }
    }

    fun release() {
        synchronized(lock) {
            try {
                activeWakeLock?.let {
                    if (it.isHeld) it.release()
                }
            } catch (_: Exception) {}
            activeWakeLock = null
        }
    }
}

class HeartbeatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Acquire a leak-free, non-reference-counted WakeLock for up to 3 minutes max;
        // released dynamically in BackgroundSyncWorker's finally block.
        WakeLockManager.acquire(context, "Th3Grade:HeartbeatWakeLock")

        // Enqueue a one-time work request to sync news immediately when the alarm fires
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
            
        val syncWork = OneTimeWorkRequestBuilder<BackgroundSyncWorker>()
            .setConstraints(constraints)
            .setExpedited(androidx.work.OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()
            
        WorkManager.getInstance(context).enqueue(syncWork)
        
        // Reschedule next exact heartbeat
        HeartbeatScheduler.scheduleHeartbeat(context)
    }
}
