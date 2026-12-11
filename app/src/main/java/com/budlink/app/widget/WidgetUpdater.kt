package com.budlink.app.widget

import android.view.View
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.RemoteViews
import com.budlink.app.BatteryStore
import com.budlink.app.MainActivity
import com.budlink.app.Perms
import com.budlink.app.R
import com.budlink.app.eq.EqStore
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

data class WidgetInfo(
    val permission: Boolean,
    val bluetoothOn: Boolean,
    val name: String?,
    val address: String?,
    val connected: Boolean,
    val battery: Int?,
    val eqOn: Boolean,
)

/** Works out what the widget should show, and draws it. */
object WidgetUpdater {
    private const val TIMEOUT_MS = 4_000L
    const val PREFS = "widget"
    const val KEY_SHIZUKU_READY = "shizuku_ready"

    /** Redraws every BudLink widget. [done] runs on the main thread afterwards. */
    fun refresh(context: Context, done: (() -> Unit)? = null) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val ids = manager.getAppWidgetIds(ComponentName(app, BudLinkWidget::class.java))
        if (ids.isEmpty()) {
            done?.invoke()
            return
        }
        collect(app) { info ->
            render(app, manager, ids, info)
            done?.invoke()
        }
    }

    @SuppressLint("MissingPermission")
    private fun collect(ctx: Context, callback: (WidgetInfo) -> Unit) {
        val eqOn = EqStore.enabled(ctx)
        val permission = Perms.granted(ctx)
        val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter
        val on = adapter?.isEnabled == true
        if (adapter == null || !permission || !on) {
            Handler(Looper.getMainLooper()).post { callback(WidgetInfo(permission, on, null, null, false, null, eqOn)) }
            return
        }
        val prefs = ctx.getSharedPreferences("devices", Context.MODE_PRIVATE)
        val connected = linkedSetOf<String>()
        val finished = AtomicBoolean(false)
        val pending = AtomicInteger(3) // two profiles plus one guard, so we finish only when all are accounted for
        val main = Handler(Looper.getMainLooper())

        fun finish() {
            if (!finished.compareAndSet(false, true)) return
            val bonded = adapter.bondedDevices.orEmpty().filter {
                it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
            }
            val live = bonded.firstOrNull { it.address in connected }
            val favourite = prefs.getString("favourite", null)
            val target = live ?: bonded.firstOrNull { it.address == favourite } ?: bonded.firstOrNull()
            val name = target?.let { prefs.getString("name_${it.address}", null) ?: it.name ?: it.address }
            callback(
                WidgetInfo(true, true, name, target?.address, live != null, live?.let { batteryOf(ctx, it) }, eqOn)
            )
        }

        val listener = object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                proxy.connectedDevices.forEach { connected += it.address }
                adapter.closeProfileProxy(profile, proxy)
                if (pending.decrementAndGet() == 0) finish()
            }

            override fun onServiceDisconnected(profile: Int) {}
        }
        for (profile in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            if (!adapter.getProfileProxy(ctx, listener, profile) && pending.decrementAndGet() == 0) {
                main.post { finish() }
            }
        }
        main.postDelayed({ finish() }, TIMEOUT_MS)
        if (pending.decrementAndGet() == 0) main.post { finish() }
    }

    @SuppressLint("MissingPermission")
    private fun batteryOf(ctx: Context, device: BluetoothDevice): Int? {
        val direct = try {
            device.javaClass.getMethod("getBatteryLevel").invoke(device) as? Int ?: -1
        } catch (e: Throwable) {
            -1
        }
        if (direct in 0..100) {
            BatteryStore.save(ctx, device.address, direct)
            return direct
        }
        return BatteryStore.recent(ctx, device.address)
    }

    private fun render(ctx: Context, manager: AppWidgetManager, ids: IntArray, info: WidgetInfo) {
        val views = RemoteViews(ctx.packageName, R.layout.widget_budlink)
        val immutable = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val openApp = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), immutable)
        val bluetoothSettings = PendingIntent.getActivity(ctx, 4, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), immutable)
        fun broadcast(code: Int, action: String, fill: Intent.() -> Unit = {}): PendingIntent =
            PendingIntent.getBroadcast(
                ctx, code, Intent(ctx, WidgetActions::class.java).setAction(action).apply(fill), immutable
            )

        views.setOnClickPendingIntent(R.id.w_root, openApp)
        views.setOnClickPendingIntent(R.id.w_info, broadcast(3, WidgetActions.ACTION_REFRESH))

        // Title and status
        val (title, status) = when {
            !info.permission -> "BudLink" to "Open the app to allow access"
            !info.bluetoothOn -> "Bluetooth is off" to "Tap to open BudLink"
            info.name == null -> "No earbuds yet" to "Pair some in BudLink"
            info.connected -> info.name to "Connected"
            else -> info.name to "Not connected"
        }
        views.setTextViewText(R.id.w_name, title)
        views.setTextViewText(R.id.w_status, status)
        // One row only: the battery takes the status line's place while connected.
        views.setViewVisibility(R.id.w_status, if (info.connected) View.GONE else View.VISIBLE)
        views.setViewVisibility(R.id.w_battery_row, if (info.connected) View.VISIBLE else View.GONE)

        // Battery segments, coloured like the in-app battery
        val segments = when {
            !info.connected || info.battery == null || info.battery <= 0 -> 0
            else -> Math.ceil(info.battery / 25.0).toInt().coerceIn(1, 4)
        }
        val fill = when (segments) {
            4 -> 0xFF739664.toInt()
            3 -> 0xFFA5D08A.toInt()
            2 -> 0xFFE08A3A.toInt()
            else -> 0xFFD15040.toInt()
        }
        val empty = ctx.getColor(R.color.widget_seg_empty)
        listOf(R.id.w_seg1, R.id.w_seg2, R.id.w_seg3, R.id.w_seg4).forEachIndexed { i, id ->
            views.setInt(id, "setColorFilter", if (i < segments) fill else empty)
        }
        views.setTextViewText(
            R.id.w_battery,
            when {
                !info.connected -> ""
                info.battery != null -> "${info.battery}%"
                else -> "?"
            },
        )

        // Connect button
        val canControl = info.permission && info.bluetoothOn && info.address != null
        val shizukuReady = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_SHIZUKU_READY, false)
        val verb = if (info.connected) "Disconnect" else "Connect"
        when {
            !canControl -> {
                views.setTextViewText(R.id.w_btn_connect, "Open")
                views.setOnClickPendingIntent(R.id.w_btn_connect, openApp)
            }
            shizukuReady -> {
                views.setTextViewText(R.id.w_btn_connect, verb)
                views.setOnClickPendingIntent(
                    R.id.w_btn_connect,
                    broadcast(1, WidgetActions.ACTION_TOGGLE_CONNECT) {
                        putExtra(WidgetActions.EXTRA_ADDRESS, info.address)
                        putExtra(WidgetActions.EXTRA_CONNECTED, info.connected)
                    },
                )
            }
            else -> {
                views.setTextViewText(R.id.w_btn_connect, verb)
                views.setOnClickPendingIntent(R.id.w_btn_connect, bluetoothSettings)
            }
        }

        // Equalizer button
        views.setTextViewText(R.id.w_btn_eq, "EQ")
        views.setInt(
            R.id.w_btn_eq, "setBackgroundResource",
            if (info.eqOn) R.drawable.widget_btn_primary else R.drawable.widget_btn_secondary,
        )
        views.setTextColor(
            R.id.w_btn_eq,
            ctx.getColor(if (info.eqOn) R.color.widget_on_primary else R.color.widget_ink),
        )
        views.setOnClickPendingIntent(R.id.w_btn_eq, broadcast(2, WidgetActions.ACTION_TOGGLE_EQ))

        manager.updateAppWidget(ids, views)
    }
}
