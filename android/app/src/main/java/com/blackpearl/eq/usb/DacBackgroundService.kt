package com.blackpearl.eq.usb

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.blackpearl.eq.MainActivity
import com.blackpearl.eq.PearlApplication
import com.blackpearl.eq.R

/**
 * Lightweight foreground service that keeps the USB HID reader alive while
 * the TRN Black Pearl is connected so the hardware M button works in the
 * background and with the screen off. Stops automatically on disconnect.
 */
class DacBackgroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "pearlpeq_dac_connection"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_DISCONNECT = "com.blackpearl.eq.ACTION_DISCONNECT_DAC"

        fun start(context: Context) {
            val intent = Intent(context, DacBackgroundService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, DacBackgroundService::class.java))
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISCONNECT) {
            (application as? PearlApplication)?.dacController?.disconnectDevice()
            stopSelf()
            return START_NOT_STICKY
        }

        ensureChannel()
        val notification = buildNotification()
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        }.getOrDefault(false)

        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }

        (application as? PearlApplication)?.dacController?.ensureConnected()
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "USB DAC Connection",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps hardware M-button controls active while the DAC is connected"
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPi = PendingIntent.getActivity(this, 0, openIntent, piFlags)

        val disconnectIntent = Intent(this, DacBackgroundService::class.java).apply {
            action = ACTION_DISCONNECT
        }
        val disconnectPi = PendingIntent.getService(this, 1, disconnectIntent, piFlags)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("PearlPEQ")
            .setContentText("TRN Black Pearl connected · M-button active")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPi)
            .addAction(0, "Disconnect", disconnectPi)
            .build()
    }
}
