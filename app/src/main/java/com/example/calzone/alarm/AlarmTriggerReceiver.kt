package com.example.calzone.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import com.example.calzone.RingingActivity
import com.example.calzone.data.db.AlertEntity
import com.example.calzone.data.db.AlertStatus
import com.example.calzone.data.db.AlertStyle
import com.example.calzone.data.db.CalzoneDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver that fires when an alarm triggers.
 *
 * Responsibilities (executed in strict order):
 * 1. Acquire a short-lived WakeLock (max 3 s) to keep the CPU alive while we do DB work.
 * 2. Fetch the alert row from Room; mark it FIRED.
 * 3. Daisy-chain: call [AlarmScheduler.scheduleNextAlert] to queue the following alert.
 * 4. Dispatch the alert: push a heads-up notification or launch [RingingActivity].
 * 5. Release WakeLock.
 */
class AlarmTriggerReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_FIRE_ALERT = "com.example.calzone.ACTION_FIRE_ALERT"
        const val EXTRA_ALERT_ID   = "extra_alert_id"
        const val CHANNEL_ID_HEADS_UP = "calzone_heads_up"
        const val CHANNEL_ID_ALARM    = "calzone_alarm"
        private const val TAG = "AlarmTriggerReceiver"
        private const val WAKELOCK_TAG = "calzone:AlarmWakeLock"
        private const val WAKELOCK_TIMEOUT_MS = 3_000L
    }

    // A coroutine scope tied to the receiver's lifetime.
    // Using SupervisorJob so child failures don't cancel siblings.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE_ALERT) return

        val alertId = intent.getLongExtra(EXTRA_ALERT_ID, -1L)
        if (alertId == -1L) {
            Log.e(TAG, "Received intent with no alert ID — ignoring.")
            return
        }

        // Grab a WakeLock BEFORE launching the coroutine so the CPU stays awake
        // for the duration of the async work.
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            WAKELOCK_TAG
        ).apply { acquire(WAKELOCK_TIMEOUT_MS) }

        // Use goAsync() to extend the BroadcastReceiver window while we do DB I/O.
        val pendingResult = goAsync()

        scope.launch {
            try {
                handleAlert(context, alertId)
            } finally {
                pendingResult.finish()
                if (wakeLock.isHeld) wakeLock.release()
            }
        }
    }

    private suspend fun handleAlert(context: Context, alertId: Long) {
        val dao = CalzoneDatabase.getInstance(context).calzoneDao()

        val alert = dao.getAlertById(alertId) ?: run {
            Log.e(TAG, "Alert id=$alertId not found in DB.")
            return
        }

        if (alert.status != AlertStatus.PENDING) {
            Log.w(TAG, "Alert id=$alertId already in state ${alert.status} — skipping dispatch.")
            // Still daisy-chain in case earlier scheduling was off.
            AlarmScheduler.scheduleNextAlert(context)
            return
        }

        // 1. Mark fired
        dao.markAlertFired(alertId)

        // 2. Daisy-chain — schedule the next pending alert immediately
        AlarmScheduler.scheduleNextAlert(context)

        // 3. Dispatch
        when (alert.alertStyle) {
            AlertStyle.HEADS_UP   -> dispatchHeadsUpNotification(context, alert)
            AlertStyle.FULL_SCREEN -> dispatchFullScreenAlarm(context, alert)
            else -> {
                Log.w(TAG, "Unknown alert_style '${alert.alertStyle}' — defaulting to heads-up.")
                dispatchHeadsUpNotification(context, alert)
            }
        }
    }

    // ─── Heads-Up Notification ───────────────────────────────────────────────────

    private fun dispatchHeadsUpNotification(context: Context, alert: AlertEntity) {
        ensureNotificationChannel(context)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = Notification.Builder(context, CHANNEL_ID_HEADS_UP)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Calzone Reminder")
            .setContentText(alert.message)
            .setAutoCancel(true)
            .setPriority(Notification.PRIORITY_HIGH)
            // Heads-up requires HIGH priority + sound/vibration on the channel
            .build()

        nm.notify(alert.id.toInt(), notification)

        // Vibrate if a pattern was specified
        triggerVibration(context, alert)

        Log.i(TAG, "Heads-up notification posted for alert id=${alert.id}")
    }

    // ─── Full-Screen Alarm (Samsung One UI style) ────────────────────────────────

    private fun dispatchFullScreenAlarm(context: Context, alert: AlertEntity) {
        ensureAlarmChannel(context)

        // Post a full-screen-intent notification — this is what triggers RingingActivity
        // even from a lock screen or Doze on API 36.
        val fullScreenIntent = Intent(context, RingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(RingingActivity.EXTRA_ALERT_ID, alert.id)
            putExtra(RingingActivity.EXTRA_MESSAGE, alert.message)
            putExtra(RingingActivity.EXTRA_VIBRATE_CSV, alert.vibratePatternCsv)
            putExtra(RingingActivity.EXTRA_BYPASS_DND, alert.bypassDnd)
        }

        val fullScreenPi = PendingIntent.getActivity(
            context,
            alert.id.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = Notification.Builder(context, CHANNEL_ID_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Calzone Alarm")
            .setContentText(alert.message)
            .setCategory(Notification.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPi, /* highPriority= */ true)
            .setOngoing(true)
            .build()

        nm.notify(alert.id.toInt(), notification)

        triggerVibration(context, alert)

        Log.i(TAG, "Full-screen alarm dispatched for alert id=${alert.id}")
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────────

    private fun triggerVibration(context: Context, alert: AlertEntity) {
        val patternCsv = alert.vibratePatternCsv ?: return
        val pattern = patternCsv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toLongArray()
        if (pattern.isEmpty()) return

        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        vibrator.vibrate(VibrationEffect.createWaveform(pattern, /* repeat= */ -1))
    }

    private fun ensureNotificationChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID_HEADS_UP) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID_HEADS_UP,
            "Calzone Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Heads-up reminders for scheduled events"
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }

    private fun ensureAlarmChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ID_ALARM) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID_ALARM,
            "Calzone Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen alarm for critical events"
            setBypassDnd(true)
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(channel)
    }
}

