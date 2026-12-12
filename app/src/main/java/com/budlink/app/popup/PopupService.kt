package com.budlink.app.popup

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import com.budlink.app.MainActivity
import com.budlink.app.Perms
import com.budlink.app.R

/**
 * Keeps BudLink awake and listening, so the popup does not wait for Android to start the app first.
 * Android requires a notification while this runs.
 */
class PopupService : Service() {
    private val receiver = PopupReceiver()
    private var listening = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
            } else {
                startForeground(ID, notification())
            }
        } catch (e: Exception) {
            Log.w("PopupService", "could not stay in the foreground", e)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!wanted(this)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!listening) {
            ContextCompat.registerReceiver(
                this, receiver, IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED), ContextCompat.RECEIVER_EXPORTED,
            )
            listening = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        if (listening) unregisterReceiver(receiver)
        super.onDestroy()
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Instant popup", NotificationManager.IMPORTANCE_MIN)
        )
        val open = PendingIntent.getActivity(
            this, 11, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_widget_headphones)
            .setContentTitle("BudLink is ready for your earbuds")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "instant_popup"
        private const val ID = 2

        private fun wanted(c: Context) = Popup.enabled(c) && Popup.instant(c) && Perms.granted(c)

        /** Starts or stops the service to match the settings. */
        fun sync(context: Context) {
            val intent = Intent(context, PopupService::class.java)
            try {
                if (wanted(context)) ContextCompat.startForegroundService(context, intent)
                else context.stopService(intent)
            } catch (e: Exception) {
                Log.w("PopupService", "could not start", e)
            }
        }
    }
}

/** Starts listening again after the phone restarts or BudLink is updated. */
class PopupBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            PopupService.sync(context)
        }
    }
}
