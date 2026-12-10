package com.budlink.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper

/** The home screen widget. It only refreshes itself; button taps go to [WidgetActions]. */
class BudLinkWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        WidgetUpdater.refresh(context) { pending.finish() }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            "android.bluetooth.device.action.ACL_CONNECTED",
            "android.bluetooth.device.action.ACL_DISCONNECTED",
            "android.bluetooth.adapter.action.STATE_CHANGED" -> {
                // Give Android a moment to finish connecting the audio profiles first.
                val pending = goAsync()
                Handler(Looper.getMainLooper()).postDelayed({
                    WidgetUpdater.refresh(context) { pending.finish() }
                }, 2_500)
            }
        }
    }
}
