package com.example.calzone

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.calzone.data.db.AlertEntity
import com.example.calzone.data.db.CalzoneDatabase
import com.example.calzone.data.db.EventEntity
import com.example.calzone.ui.alarm.AlarmScreen
import com.example.calzone.ui.theme.CalzoneTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Full-screen alarm activity — Samsung One UI replica.
 *
 * Wakes the device / bypasses the lock screen, plays the default alarm ringtone
 * on loop, executes the JSON-defined vibration pattern, and presents the
 * [AlarmScreen] Compose UI with a drag-to-dismiss mechanic.
 */
class RingingActivity : ComponentActivity() {

    companion object {
        const val EXTRA_ALERT_ID    = "extra_alert_id"
        const val EXTRA_MESSAGE     = "extra_message"
        const val EXTRA_VIBRATE_CSV = "extra_vibrate_csv"
        const val EXTRA_BYPASS_DND  = "extra_bypass_dnd"
    }

    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    // Compose state — populated async from Room
    private var alertEntity  by mutableStateOf<AlertEntity?>(null)
    private var eventEntity  by mutableStateOf<EventEntity?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ── 1. Wake the device & bypass lock screen ───────────────────────────
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
        enableEdgeToEdge()

        // ── 2. Load entities from Room ────────────────────────────────────────
        val alertId = intent.getLongExtra(EXTRA_ALERT_ID, -1L)
        activityScope.launch(Dispatchers.IO) {
            val dao = CalzoneDatabase.getInstance(applicationContext).calzoneDao()
            val alert = if (alertId != -1L) dao.getAlertById(alertId) else null
            val event = alert?.let { dao.getEvent(it.payloadId) }
            launch(Dispatchers.Main) {
                alertEntity = alert
                eventEntity = event
            }
        }

        // ── 3. Audio engine ───────────────────────────────────────────────────
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setDataSource(applicationContext, alarmUri)
            isLooping = true
            prepare()
            start()
        }

        // ── 4. Haptic engine ──────────────────────────────────────────────────
        val vibrateCsv = intent.getStringExtra(EXTRA_VIBRATE_CSV)
        if (vibrateCsv != null) {
            val pattern = vibrateCsv.split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .toLongArray()
            if (pattern.isNotEmpty()) {
                vibrator = getSystemService(Vibrator::class.java)
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            }
        }

        // ── 5. Compose UI ─────────────────────────────────────────────────────
        setContent {
            CalzoneTheme {
                AlarmScreen(
                    alertEntity  = alertEntity,
                    eventEntity  = eventEntity,
                    onDismiss    = { dismissAlarm() }
                )
            }
        }
    }

    /** Stops audio + vibration and finishes the activity cleanly. */
    private fun dismissAlarm() {
        stopAudioAndHaptics()
        finish()
    }

    private fun stopAudioAndHaptics() {
        mediaPlayer?.run {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null

        vibrator?.cancel()
        vibrator = null
    }

    override fun onDestroy() {
        stopAudioAndHaptics()
        activityScope.cancel()
        super.onDestroy()
    }
}


