package com.budlink.app

import android.annotation.SuppressLint
import android.app.Application
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.budlink.app.shizuku.ShizukuBridge
import com.budlink.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class Device(
    val address: String,
    val name: String,
    val connected: Boolean,
    val favourite: Boolean,
    /** Battery percent, or null when the earbuds do not report it. */
    val battery: Int?,
    val busy: Boolean,
)

data class Found(val address: String, val name: String, val isAudio: Boolean, val pairing: Boolean)

data class UiState(
    val loaded: Boolean = false,
    val bluetoothOn: Boolean = false,
    val devices: List<Device> = emptyList(),
    val scanning: Boolean = false,
    val found: List<Found> = emptyList(),
    val autoEnable: Boolean = true,
    val message: String? = null,
)

private const val ACTION_BATTERY = "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED"
private const val EXTRA_BATTERY = "android.bluetooth.device.extra.BATTERY_LEVEL"

/** Permissions are checked by the UI before start() is called. */
@SuppressLint("MissingPermission")
class BluetoothViewModel(app: Application) : AndroidViewModel(app) {
    private val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter
    private val prefs = app.getSharedPreferences("devices", Context.MODE_PRIVATE)
    private val proxies = mutableMapOf<Int, BluetoothProfile>()
    private val batteryCache = mutableMapOf<String, Int>()
    private val foundMap = linkedMapOf<String, Found>()
    private val busy = mutableSetOf<String>()
    private val _state = MutableStateFlow(UiState(autoEnable = prefs.getBoolean("auto_enable", true)))
    val state = _state.asStateFlow()
    private var started = false
    private var cleared = false
    private var pollJob: Job? = null
    private var widgetKey = ""

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> if (device != null) onFound(device, intent)
                "android.bluetooth.adapter.action.DISCOVERY_STARTED" -> _state.update { it.copy(scanning = true) }
                "android.bluetooth.adapter.action.DISCOVERY_FINISHED" -> _state.update { it.copy(scanning = false) }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> if (device != null) onBond(device, intent)
                ACTION_BATTERY -> {
                    val level = intent.getIntExtra(EXTRA_BATTERY, -1)
                    if (device != null && level in 0..100) batteryCache[device.address] = level
                    publish()
                }
                else -> refresh()
            }
        }
    }

    private val listener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (cleared) {
                adapter?.closeProfileProxy(profile, proxy)
                return
            }
            proxies[profile] = proxy
            refresh()
        }

        override fun onServiceDisconnected(profile: Int) {
            proxies.remove(profile)
            refresh()
        }
    }

    fun start() {
        if (!started) {
            started = true
            val filter = IntentFilter().apply {
                addAction("android.bluetooth.adapter.action.STATE_CHANGED")
                addAction("android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED")
                addAction("android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED")
                addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction("android.bluetooth.adapter.action.DISCOVERY_STARTED")
                addAction("android.bluetooth.adapter.action.DISCOVERY_FINISHED")
                addAction(ACTION_BATTERY)
            }
            ContextCompat.registerReceiver(getApplication(), receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }
        for (profile in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            if (profile !in proxies) adapter?.getProfileProxy(getApplication(), listener, profile)
        }
        refresh()
    }

    /** While the app is on screen, re-check every 15 seconds so battery levels stay fresh. */
    fun setActive(active: Boolean) {
        pollJob?.cancel()
        pollJob = if (active) viewModelScope.launch {
            while (true) {
                delay(15_000)
                if (started) refresh()
            }
        } else null
    }

    fun refresh() {
        publish()
        val svc = ShizukuBridge.service ?: return
        val addresses = _state.value.devices.filter { it.connected }.map { it.address }
        if (addresses.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            var changed = false
            for (address in addresses) {
                val level = try { svc.batteryLevel(address) } catch (e: Exception) { -1 }
                if (level in 0..100 && batteryCache[address] != level) {
                    batteryCache[address] = level
                    BatteryStore.save(getApplication(), address, level)
                    changed = true
                }
            }
            if (changed) withContext(Dispatchers.Main) { publish() }
        }
    }

    private fun publish() {
        val on = adapter?.isEnabled == true
        val connected = proxies.values.flatMap { it.connectedDevices }.map { it.address }.toSet()
        val favourite = prefs.getString("favourite", null)
        val devices = if (!on) emptyList() else adapter?.bondedDevices.orEmpty()
            .filter { it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO }
            .map {
                val isConnected = it.address in connected
                Device(
                    address = it.address,
                    name = prefs.getString("name_${it.address}", null) ?: it.name ?: it.address,
                    connected = isConnected,
                    favourite = it.address == favourite,
                    battery = if (isConnected) batteryOf(it) else null,
                    busy = it.address in busy,
                )
            }
            .sortedWith(
                compareByDescending<Device> { it.connected }
                    .thenByDescending { it.favourite }
                    .thenBy { it.name.lowercase() }
            )
        _state.update {
            it.copy(
                loaded = true,
                bluetoothOn = on,
                devices = devices,
                found = foundMap.values.toList(),
                scanning = if (on) it.scanning else false,
            )
        }
        // Keep the home screen widget in step with what the app sees.
        val key = devices.filter { it.connected }.joinToString { "${it.address}:${it.battery}" } + on
        if (key != widgetKey) {
            widgetKey = key
            WidgetUpdater.refresh(getApplication())
        }
    }

    /** Asks Android for the battery level. Many earbuds, especially cheap ones, never report it. */
    private fun batteryOf(device: BluetoothDevice): Int? {
        val direct = try {
            device.javaClass.getMethod("getBatteryLevel").invoke(device) as? Int ?: -1
        } catch (e: Throwable) {
            -1
        }
        if (direct in 0..100) {
            BatteryStore.save(getApplication(), device.address, direct)
            return direct
        }
        return batteryCache[device.address]
    }

    // ---- Turning Bluetooth on ----

    fun setAutoEnable(value: Boolean) {
        prefs.edit().putBoolean("auto_enable", value).apply()
        _state.update { it.copy(autoEnable = value) }
    }

    /** Tries to switch Bluetooth on through Shizuku. Returns false if that is not possible. */
    suspend fun enableWithShizuku(): Boolean {
        if (ShizukuBridge.status.value != ShizukuBridge.Status.READY) return false
        val svc = withTimeoutOrNull(3_000) { ShizukuBridge.serviceReady.first { it } }
            ?.let { ShizukuBridge.service } ?: return false
        val ok = withContext(Dispatchers.IO) { try { svc.enableBluetooth() } catch (e: Exception) { false } }
        delay(1_500)
        refresh()
        return ok
    }

    // ---- Connecting ----

    /** [fallback] runs when Shizuku is not available, so the caller can open Android's own settings. */
    fun connect(device: Device, fallback: () -> Unit) = control(device, true, fallback)

    fun disconnect(device: Device, fallback: () -> Unit) = control(device, false, fallback)

    private fun control(device: Device, connect: Boolean, fallback: () -> Unit) {
        val svc = ShizukuBridge.service
        if (svc == null) {
            fallback()
            return
        }
        busy += device.address
        publish()
        viewModelScope.launch {
            val results = withContext(Dispatchers.IO) {
                try {
                    if (connect) svc.connectDevice(device.address) else svc.disconnectDevice(device.address)
                } catch (e: Exception) {
                    intArrayOf(-1, -1)
                }
            }
            delay(1_500)
            busy -= device.address
            refresh()
            if (results.none { it == 1 }) {
                say(
                    if (connect) "Could not connect to ${device.name}. Check that it is on and close by."
                    else "Could not disconnect ${device.name}."
                )
            }
        }
    }

    // ---- Names and favourite ----

    fun rename(address: String, name: String) {
        val key = "name_$address"
        prefs.edit().apply { if (name.isBlank()) remove(key) else putString(key, name.trim()) }.apply()
        publish()
    }

    fun toggleFavourite(device: Device) {
        prefs.edit().putString("favourite", if (device.favourite) null else device.address).apply()
        publish()
    }

    // ---- Pairing ----

    fun startScan() {
        val ad = adapter ?: return
        if (!ad.isEnabled) return
        foundMap.clear()
        ad.cancelDiscovery()
        if (ad.startDiscovery()) _state.update { it.copy(scanning = true, found = emptyList()) }
        else say("Could not start scanning.")
    }

    fun stopScan() {
        adapter?.cancelDiscovery()
        _state.update { it.copy(scanning = false) }
    }

    private fun onFound(device: BluetoothDevice, intent: Intent) {
        if (device.bondState == BluetoothDevice.BOND_BONDED) return
        val name = intent.getStringExtra(BluetoothDevice.EXTRA_NAME) ?: device.name
        val isAudio = device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
        if (name == null && !isAudio) return
        val pairing = foundMap[device.address]?.pairing == true
        foundMap[device.address] = Found(device.address, name ?: "Unnamed audio device", isAudio, pairing)
        // Audio devices first.
        val sorted = foundMap.values.sortedByDescending { it.isAudio }
        foundMap.clear()
        sorted.forEach { foundMap[it.address] = it }
        publish()
    }

    fun pair(item: Found) {
        val ad = adapter ?: return
        ad.cancelDiscovery()
        val device = try { ad.getRemoteDevice(item.address) } catch (e: Exception) { return }
        foundMap[item.address] = item.copy(pairing = true)
        publish()
        if (!device.createBond()) {
            foundMap[item.address] = item.copy(pairing = false)
            publish()
            say("Could not start pairing with ${item.name}.")
        }
    }

    private fun onBond(device: BluetoothDevice, intent: Intent) {
        val state = intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, BluetoothDevice.ERROR)
        val item = foundMap[device.address]
        when (state) {
            BluetoothDevice.BOND_BONDED -> {
                foundMap.remove(device.address)
                if (item != null) say("Paired with ${item.name}.")
                publish()
                val svc = ShizukuBridge.service
                if (svc != null) {
                    viewModelScope.launch {
                        delay(2_000)
                        withContext(Dispatchers.IO) { try { svc.connectDevice(device.address) } catch (e: Exception) { } }
                        delay(1_500)
                        refresh()
                    }
                }
            }
            BluetoothDevice.BOND_NONE -> if (item != null && item.pairing) {
                foundMap[device.address] = item.copy(pairing = false)
                say("Pairing with ${item.name} failed or was cancelled.")
                publish()
            }
        }
    }

    // ---- Messages ----

    private fun say(text: String) = _state.update { it.copy(message = text) }

    fun messageShown() = _state.update { it.copy(message = null) }

    override fun onCleared() {
        cleared = true
        pollJob?.cancel()
        if (started) getApplication<Application>().unregisterReceiver(receiver)
        proxies.forEach { (profile, proxy) -> adapter?.closeProfileProxy(profile, proxy) }
    }
}
