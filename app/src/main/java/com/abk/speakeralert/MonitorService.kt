package com.abk.speakeralert

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager

class MonitorService : Service() {
    private lateinit var telephony: TelephonyManager
    private lateinit var audio: AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var inCall = false
    private var lastSpeakerState: Boolean? = null
    private var alertedThisCall = false

    private val poll = object : Runnable {
        override fun run() {
            if (inCall) {
                val speaker = isSpeakerSelected()
                if (speaker == true && lastSpeakerState != true && !alertedThisCall) {
                    notifySpeakerOn()
                    alertedThisCall = true
                }
                if (speaker == false) alertedThisCall = false
                if (speaker != null) lastSpeakerState = speaker
            } else {
                lastSpeakerState = null
                alertedThisCall = false
            }
            handler.postDelayed(this, 700)
        }
    }

    @Suppress("DEPRECATION")
    private val callListener = object : PhoneStateListener() {
        override fun onCallStateChanged(state: Int, phoneNumber: String?) {
            inCall = state != TelephonyManager.CALL_STATE_IDLE
            if (!inCall) {
                lastSpeakerState = null
                alertedThisCall = false
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        telephony = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        createChannel()
        startForeground(7, buildNotification("المراقبة نشطة"))
        @Suppress("DEPRECATION")
        telephony.listen(callListener, PhoneStateListener.LISTEN_CALL_STATE)
        handler.post(poll)
    }

    private fun isSpeakerSelected(): Boolean? {
        if (Build.VERSION.SDK_INT >= 31) {
            val device = audio.communicationDevice
            return device?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        }
        return null
    }

    private fun notifySpeakerOn() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(8, buildNotification("تم رصد اختيار مكبر الصوت أثناء المكالمة"))
    }

    private fun buildNotification(message: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) {
            Notification.Builder(this, "abk_monitor")
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("ABK - تنبيه السبيكر")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setOngoing(message == "المراقبة نشطة")
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                "abk_monitor",
                "مراقبة مكبر الصوت",
                NotificationManager.IMPORTANCE_HIGH
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacks(poll)
        @Suppress("DEPRECATION")
        telephony.listen(callListener, PhoneStateListener.LISTEN_NONE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
