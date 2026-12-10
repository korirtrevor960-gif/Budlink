package com.budlink.app.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.util.Log
import com.budlink.app.IBudLinkUserService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku

/** Keeps track of Shizuku and the privileged helper service. */
object ShizukuBridge {
    enum class Status { NOT_INSTALLED, NOT_RUNNING, NEEDS_PERMISSION, READY }

    private const val TAG = "ShizukuBridge"
    private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    private const val REQUEST_CODE = 4242

    private var appContext: Context? = null
    private val _status = MutableStateFlow(Status.NOT_INSTALLED)
    val status: StateFlow<Status> = _status.asStateFlow()
    private val _serviceReady = MutableStateFlow(false)
    val serviceReady: StateFlow<Boolean> = _serviceReady.asStateFlow()

    @Volatile var service: IBudLinkUserService? = null
        private set

    private val binderReceived = Shizuku.OnBinderReceivedListener { update() }
    private val binderDead = Shizuku.OnBinderDeadListener {
        service = null
        _serviceReady.value = false
        update()
    }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { _, _ -> update() }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                service = IBudLinkUserService.Stub.asInterface(binder)
                _serviceReady.value = true
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            _serviceReady.value = false
        }
    }

    fun init(context: Context) {
        if (appContext != null) return
        appContext = context.applicationContext
        Shizuku.addBinderReceivedListenerSticky(binderReceived)
        Shizuku.addBinderDeadListener(binderDead)
        Shizuku.addRequestPermissionResultListener(permissionResult)
        update()
    }

    fun update() {
        val running = try { Shizuku.pingBinder() } catch (e: Throwable) { false }
        val state = when {
            !running -> if (isInstalled()) Status.NOT_RUNNING else Status.NOT_INSTALLED
            try { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED } catch (e: Throwable) { false } -> Status.READY
            else -> Status.NEEDS_PERMISSION
        }
        _status.value = state
        appContext?.getSharedPreferences("widget", Context.MODE_PRIVATE)
            ?.edit()?.putBoolean("shizuku_ready", state == Status.READY)?.apply()
        if (state == Status.READY && service == null) bind()
    }

    fun requestPermission() {
        try { Shizuku.requestPermission(REQUEST_CODE) } catch (e: Throwable) { Log.w(TAG, "requestPermission failed", e) }
    }

    private fun bind() {
        val ctx = appContext ?: return
        try {
            val args = Shizuku.UserServiceArgs(ComponentName(ctx.packageName, BudLinkUserService::class.java.name))
                .processNameSuffix("budlink")
                .daemon(false)
                .version(1)
            Shizuku.bindUserService(args, connection)
        } catch (e: Throwable) {
            Log.w(TAG, "bindUserService failed", e)
        }
    }

    private fun isInstalled(): Boolean = try {
        appContext?.packageManager?.getPackageInfo(SHIZUKU_PACKAGE, 0) != null
    } catch (e: Exception) {
        false
    }
}
