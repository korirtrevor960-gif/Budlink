package com.budlink.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.budlink.app.eq.EqService
import com.budlink.app.eq.EqStore
import com.budlink.app.shizuku.ShizukuBridge
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.concurrent.thread

/** Handles taps on the widget buttons. Not exported, so only BudLink's own widget can trigger it. */
class WidgetActions : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext
        thread {
            try {
                when (intent.action) {
                    ACTION_TOGGLE_EQ -> toggleEq(app)
                    ACTION_TOGGLE_CONNECT -> toggleConnect(
                        app,
                        intent.getStringExtra(EXTRA_ADDRESS),
                        intent.getBooleanExtra(EXTRA_CONNECTED, false),
                    )
                    else -> {}
                }
            } catch (e: Throwable) {
                Log.w(TAG, "widget action failed", e)
            }
            Handler(Looper.getMainLooper()).post { WidgetUpdater.refresh(app) { pending.finish() } }
        }
    }

    private fun toggleEq(ctx: Context) {
        val on = !EqStore.enabled(ctx)
        EqStore.setEnabled(ctx, on)
        if (on) EqService.start(ctx) else EqService.stop(ctx)
    }

    private fun toggleConnect(ctx: Context, address: String?, connected: Boolean) {
        if (address == null) return
        ShizukuBridge.init(ctx)
        val svc = runBlocking { withTimeoutOrNull(5_000) { ShizukuBridge.serviceReady.first { it } } }
            ?.let { ShizukuBridge.service } ?: return
        if (connected) svc.disconnectDevice(address) else svc.connectDevice(address)
        Thread.sleep(2_000)
    }

    companion object {
        private const val TAG = "WidgetActions"
        const val ACTION_REFRESH = "com.budlink.app.WIDGET_REFRESH"
        const val ACTION_TOGGLE_EQ = "com.budlink.app.WIDGET_TOGGLE_EQ"
        const val ACTION_TOGGLE_CONNECT = "com.budlink.app.WIDGET_TOGGLE_CONNECT"
        const val EXTRA_ADDRESS = "address"
        const val EXTRA_CONNECTED = "connected"
    }
}
