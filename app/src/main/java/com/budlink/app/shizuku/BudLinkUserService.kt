// The way of reaching Bluetooth from Shizuku's shell process is adapted from
// Bluetooth Bouncer (https://github.com/harvzor/android-bluetooth-bouncer), GPL-3.0.
package com.budlink.app.shizuku

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.IBinder
import android.util.Log
import com.budlink.app.IBudLinkUserService
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

/** Runs in Shizuku's shell-user process, which is allowed to use hidden Bluetooth calls. */
class BudLinkUserService : IBudLinkUserService.Stub() {

    @Volatile private var adapter: BluetoothAdapter? = null
    @Volatile private var a2dp: CompletableFuture<BluetoothProfile?>? = null
    @Volatile private var headset: CompletableFuture<BluetoothProfile?>? = null

    @Synchronized
    private fun ensureInit(): BluetoothAdapter? {
        adapter?.let { return it }
        val ctx = appContext() ?: return null
        val ad = resolveAdapter(ctx) ?: return null
        adapter = ad
        a2dp = proxyFuture(ctx, ad, BluetoothProfile.A2DP)
        headset = proxyFuture(ctx, ad, BluetoothProfile.HEADSET)
        return ad
    }

    private fun proxyFuture(ctx: Context, ad: BluetoothAdapter, profile: Int): CompletableFuture<BluetoothProfile?> {
        val future = CompletableFuture<BluetoothProfile?>()
        val started = try {
            ad.getProfileProxy(ctx, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(p: Int, proxy: BluetoothProfile) { future.complete(proxy) }
                override fun onServiceDisconnected(p: Int) {}
            }, profile)
        } catch (e: Exception) {
            Log.w(TAG, "getProfileProxy($profile) failed", e)
            false
        }
        if (!started) future.complete(null)
        return future
    }

    override fun isAlive(): Boolean = true

    override fun connectDevice(macAddress: String): IntArray = forEachProfile(macAddress, "connect")

    override fun disconnectDevice(macAddress: String): IntArray = forEachProfile(macAddress, "disconnect")

    private fun forEachProfile(mac: String, method: String): IntArray {
        val ad = ensureInit() ?: return intArrayOf(-1, -1)
        val device = try { ad.getRemoteDevice(mac) } catch (e: Exception) { return intArrayOf(-1, -1) }
        val results = IntArray(2) { -1 }
        listOf(a2dp, headset).forEachIndexed { i, future ->
            try {
                val proxy = future?.get(PROXY_TIMEOUT_SEC, TimeUnit.SECONDS)
                if (proxy != null) {
                    val m = proxy.javaClass.getMethod(method, BluetoothDevice::class.java)
                    results[i] = if (m.invoke(proxy, device) as? Boolean == true) 1 else 0
                }
            } catch (e: Exception) {
                Log.w(TAG, "$method failed on profile $i", e)
                results[i] = 0
            }
        }
        return results
    }

    override fun enableBluetooth(): Boolean {
        if (run("cmd", "bluetooth_manager", "enable") == 0) return true
        return run("svc", "bluetooth", "enable") == 0
    }

    private fun run(vararg cmd: String): Int = try {
        val p = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        p.inputStream.readBytes()
        p.waitFor()
    } catch (e: Exception) {
        Log.w(TAG, "command failed: ${cmd.joinToString(" ")}", e)
        -1
    }

    override fun batteryLevel(macAddress: String): Int {
        val ad = ensureInit() ?: return -1
        return try {
            val device = ad.getRemoteDevice(macAddress)
            device.javaClass.getMethod("getBatteryLevel").invoke(device) as? Int ?: -1
        } catch (e: Exception) {
            -1
        }
    }

    companion object {
        private const val TAG = "BudLinkUserService"
        private const val PROXY_TIMEOUT_SEC = 8L

        @SuppressLint("PrivateApi")
        private fun appContext(): Context? {
            try {
                val app = Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null) as? Application
                if (app != null) return app
            } catch (e: Exception) {
                Log.w(TAG, "currentApplication failed: ${e.message}")
            }
            try {
                val at = Class.forName("android.app.ActivityThread")
                val thread = at.getDeclaredMethod("currentActivityThread").also { it.isAccessible = true }.invoke(null)
                if (thread != null) {
                    return at.getDeclaredMethod("getSystemContext").also { it.isAccessible = true }.invoke(thread) as? Context
                }
            } catch (e: Exception) {
                Log.w(TAG, "getSystemContext failed: ${e.message}")
            }
            return null
        }

        @SuppressLint("PrivateApi", "MissingPermission")
        private fun resolveAdapter(ctx: Context): BluetoothAdapter? {
            (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter?.let { return it }
            @Suppress("DEPRECATION")
            BluetoothAdapter.getDefaultAdapter()?.let { return it }
            return try {
                val binder = Class.forName("android.os.ServiceManager")
                    .getMethod("getService", String::class.java)
                    .invoke(null, "bluetooth_manager") as? IBinder ?: return null
                val manager = Class.forName("android.bluetooth.IBluetoothManager\$Stub")
                    .getMethod("asInterface", IBinder::class.java).invoke(null, binder)
                val managerIface = Class.forName("android.bluetooth.IBluetoothManager")
                val ad = try {
                    BluetoothAdapter::class.java.getDeclaredConstructor(managerIface)
                        .also { it.isAccessible = true }.newInstance(manager) as? BluetoothAdapter
                } catch (e: NoSuchMethodException) {
                    val attrClass = Class.forName("android.content.AttributionSource")
                    val attr = attrClass.getMethod("myAttributionSource").invoke(null)
                    BluetoothAdapter::class.java.getDeclaredConstructor(managerIface, attrClass)
                        .also { it.isAccessible = true }.newInstance(manager, attr) as? BluetoothAdapter
                }
                if (ad != null) {
                    try {
                        BluetoothAdapter::class.java.getDeclaredField("sAdapter")
                            .also { it.isAccessible = true }.set(null, ad)
                    } catch (e: Exception) {
                        Log.w(TAG, "could not set sAdapter: ${e.message}")
                    }
                }
                ad
            } catch (e: Exception) {
                Log.e(TAG, "adapter lookup failed", e)
                null
            }
        }
    }
}
