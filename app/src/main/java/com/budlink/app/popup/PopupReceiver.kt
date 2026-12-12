package com.budlink.app.popup

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.content.IntentCompat
import com.budlink.app.Perms
import com.budlink.app.R

/** Settings and shared state for the "earbuds are here" popup. */
object Popup {
    private const val PREFS = "popup"
    private const val CHANNEL = "popup"
    const val NOTIFICATION_ID = 77

    /** True while BudLink's main screen is showing, where a popup would only get in the way. */
    @Volatile var appOnScreen = false

    fun enabled(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("enabled", true)

    fun setEnabled(c: Context, on: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("enabled", on).apply()
    }

    fun instant(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("instant", true)

    fun setInstant(c: Context, on: Boolean) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("instant", on).apply()
    }

    /** With "Display over other apps" allowed, Android lets BudLink open the popup from the background. */
    fun canPopUp(c: Context) = Settings.canDrawOverlays(c)

    fun intent(c: Context, address: String?): Intent =
        Intent(c, PopupActivity::class.java)
            .putExtra(PopupActivity.EXTRA_ADDRESS, address)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)

    /** Used when the popup is not allowed: a heads-up notification that opens it on tap. */
    fun notify(c: Context, address: String, name: String) {
        val manager = c.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Earbuds nearby", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            c, 10, intent(c, address), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_widget_headphones)
            .setContentTitle(name)
            .setContentText("Tap to connect to BudLink")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setTimeoutAfter(30_000)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}

/** Android wakes this when a Bluetooth device reaches the phone, even if BudLink is closed. */
class PopupReceiver : BroadcastReceiver() {

    @SuppressLint("MissingPermission")
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        if (!Popup.enabled(context) || !Perms.granted(context) || Popup.appOnScreen) return
        val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            ?: return
        try {
            if (device.bondState != BluetoothDevice.BOND_BONDED) return
            val type = device.bluetoothClass ?: return
            if (type.majorDeviceClass != BluetoothClass.Device.Major.AUDIO_VIDEO) return
            // A car stereo must never cover the map while driving.
            if (type.deviceClass == BluetoothClass.Device.AUDIO_VIDEO_CAR_AUDIO) return

            // Earbuds that drop and reconnect at once should only pop up once.
            val now = SystemClock.elapsedRealtime()
            if (device.address == lastAddress && now - lastAt < 10_000) return
            lastAddress = device.address
            lastAt = now

            if (Popup.canPopUp(context)) {
                context.startActivity(Popup.intent(context, device.address))
            } else {
                val name = context.getSharedPreferences("devices", Context.MODE_PRIVATE)
                    .getString("name_${device.address}", null) ?: device.name ?: "Your earbuds"
                Popup.notify(context, device.address, name)
            }
        } catch (e: Exception) {
            Log.w("PopupReceiver", "could not show the popup", e)
        }
    }

    private companion object {
        var lastAddress: String? = null
        var lastAt = 0L
    }
}
