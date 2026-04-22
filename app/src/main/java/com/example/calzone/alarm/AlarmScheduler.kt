package com.example.calzone.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.calzone.data.db.CalzoneDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * AlarmScheduler — single responsibility: query Room for the next pending alert
 * and hand it to [AlarmManager.setExactAndAllowWhileIdle].
 *
 * Design decisions:
 * - Only ONE system alarm is live at any moment (daisy-chain pattern).
 *   When that alarm fires, [AlarmTriggerReceiver] immediately schedules the next one.
 *   This keeps the total number of registered alarms at 1 regardless of payload size,
 *   eliminating system-limit and memory-leak concerns.
 * - [setExactAndAllowWhileIdle] is used for Doze-mode wakeup.
 * - PendingIntent uses FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE.
 */
object AlarmScheduler {

    private const val TAG = "AlarmScheduler"

    /**
     * Query the DB for the next PENDING alert and schedule it.
     * Call this after inserting new alerts OR after each alarm fires.
     *
     * Must be called from a coroutine (it performs DB I/O on [Dispatchers.IO]).
     */
    suspend fun scheduleNextAlert(context: Context) = withContext(Dispatchers.IO) {
        val dao = CalzoneDatabase.getInstance(context).calzoneDao()
        val next = dao.getNextPendingAlert() ?: run {
            Log.d(TAG, "No pending alerts — nothing to schedule.")
            return@withContext
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Android 12+ requires SCHEDULE_EXACT_ALARM or USE_EXACT_ALARM permission.
        // We declare USE_EXACT_ALARM in the manifest (API 33+) — no runtime grant needed.
        if (!alarmManager.canScheduleExactAlarms()) {
            Log.w(TAG, "Cannot schedule exact alarms — permission not granted.")
            return@withContext
        }

        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = AlarmTriggerReceiver.ACTION_FIRE_ALERT
            putExtra(AlarmTriggerReceiver.EXTRA_ALERT_ID, next.id)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            PENDING_INTENT_REQUEST_CODE,   // single static code — we always replace
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            next.triggerEpochMillis,
            pendingIntent
        )

        Log.i(
            TAG,
            "Scheduled alert id=${next.id} style=${next.alertStyle} " +
                "at epochMillis=${next.triggerEpochMillis}"
        )
    }

    /**
     * Cancel any currently-queued system alarm (e.g. when all payloads are removed).
     */
    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = AlarmTriggerReceiver.ACTION_FIRE_ALERT
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            PENDING_INTENT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        pendingIntent?.let { alarmManager.cancel(it) }
        Log.i(TAG, "All scheduled alarms cancelled.")
    }

    private const val PENDING_INTENT_REQUEST_CODE = 0xCA170E  // "CALZONE" mnemonic
}


