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
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Device(
    val address: String,
    val name: String,
    val connected: Boolean,
    val favourite: Boolean,
)

data class UiState(val bluetoothOn: Boolean = false, val devices: List<Device> = emptyList())

/** Permission is checked by the UI before refresh() is called. */
@SuppressLint("MissingPermission")
class BluetoothViewModel(app: Application) : AndroidViewModel(app) {
    private val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter
    private val prefs = app.getSharedPreferences("devices", Context.MODE_PRIVATE)
    private val proxies = mutableMapOf<Int, BluetoothProfile>()
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()
    private var started = false
    private var cleared = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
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
            }
            ContextCompat.registerReceiver(
                getApplication(), receiver, filter, ContextCompat.RECEIVER_EXPORTED
            )
        }
        for (profile in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            if (profile !in proxies) adapter?.getProfileProxy(getApplication(), listener, profile)
        }
        refresh()
    }

    fun refresh() {
        val on = adapter?.isEnabled == true
        val connected = proxies.values.flatMap { it.connectedDevices }.map { it.address }.toSet()
        val favourite = prefs.getString("favourite", null)
        val devices = if (!on) emptyList() else adapter?.bondedDevices.orEmpty()
            .filter { it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO }
            .map {
                Device(
                    address = it.address,
                    name = prefs.getString("name_${it.address}", null) ?: it.name ?: it.address,
                    connected = it.address in connected,
                    favourite = it.address == favourite,
                )
            }
            .sortedWith(
                compareByDescending<Device> { it.connected }
                    .thenByDescending { it.favourite }
                    .thenBy { it.name.lowercase() }
            )
        _state.value = UiState(on, devices)
    }

    fun rename(address: String, name: String) {
        val key = "name_$address"
        prefs.edit().apply { if (name.isBlank()) remove(key) else putString(key, name.trim()) }.apply()
        refresh()
    }

    fun toggleFavourite(device: Device) {
        prefs.edit().putString("favourite", if (device.favourite) null else device.address).apply()
        refresh()
    }

    override fun onCleared() {
        cleared = true
        if (started) getApplication<Application>().unregisterReceiver(receiver)
        proxies.forEach { (profile, proxy) -> adapter?.closeProfileProxy(profile, proxy) }
    }
}
