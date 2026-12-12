package com.budlink.app.popup

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.budlink.app.BatteryStore
import com.budlink.app.Perms
import com.budlink.app.shizuku.ShizukuBridge
import com.budlink.app.ui.BatteryRow
import com.budlink.app.ui.BudLinkTheme
import com.budlink.app.ui.HeroArt
import com.budlink.app.ui.filledOutline
import com.budlink.app.ui.outline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The card that slides up over whatever is on screen when earbuds are opened. */
@SuppressLint("MissingPermission")
class PopupActivity : ComponentActivity() {

    private val proxies = mutableMapOf<Int, BluetoothProfile>()
    private var address by mutableStateOf<String?>(null)
    private var closed = false

    private val adapter by lazy { getSystemService(BluetoothManager::class.java)?.adapter }

    private val listener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
            if (closed) adapter?.closeProfileProxy(profile, proxy) else proxies[profile] = proxy
        }

        override fun onServiceDisconnected(profile: Int) {
            proxies.remove(profile)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Perms.granted(this)) {
            finish()
            return
        }
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        address = intent.getStringExtra(EXTRA_ADDRESS)
        getSystemService(NotificationManager::class.java)?.cancel(Popup.NOTIFICATION_ID)
        ShizukuBridge.init(this)
        ShizukuBridge.update()
        for (profile in listOf(BluetoothProfile.A2DP, BluetoothProfile.HEADSET)) {
            adapter?.getProfileProxy(this, listener, profile)
        }
        val dark = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("dark", true)
        setContent { BudLinkTheme(dark) { Card() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        address = intent.getStringExtra(EXTRA_ADDRESS)
    }

    override fun onDestroy() {
        closed = true
        proxies.forEach { (profile, proxy) -> adapter?.closeProfileProxy(profile, proxy) }
        proxies.clear()
        super.onDestroy()
    }

    /** The device asked for, or for the preview button the first paired audio device. */
    private fun device(): BluetoothDevice? {
        val bonded = adapter?.bondedDevices.orEmpty()
        return bonded.firstOrNull { it.address == address }
            ?: if (address == null) bonded.firstOrNull {
                it.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
            } else null
    }

    private fun isConnected(d: BluetoothDevice) =
        proxies.values.any { p -> p.connectedDevices.any { it.address == d.address } }

    private fun batteryOf(d: BluetoothDevice): Int? {
        val direct = try {
            d.javaClass.getMethod("getBatteryLevel").invoke(d) as? Int ?: -1
        } catch (e: Throwable) {
            -1
        }
        if (direct in 0..100) {
            BatteryStore.save(this, d.address, direct)
            return direct
        }
        return BatteryStore.recent(this, d.address)
    }

    @androidx.compose.runtime.Composable
    private fun Card() {
        var name by remember { mutableStateOf("Your earbuds") }
        var connected by remember { mutableStateOf(false) }
        var battery by remember { mutableStateOf<Int?>(null) }
        // Android needs a few seconds after the first contact to finish connecting sound.
        var settling by remember { mutableStateOf(true) }
        var working by remember { mutableStateOf<Boolean?>(null) }

        LaunchedEffect(address) {
            var ticks = 0
            while (true) {
                device()?.let { d ->
                    name = getSharedPreferences("devices", Context.MODE_PRIVATE)
                        .getString("name_${d.address}", null) ?: d.name ?: d.address
                    connected = isConnected(d)
                    battery = if (connected) batteryOf(d) else null
                }
                if (connected || ticks >= 8) settling = false
                ticks++
                delay(500)
            }
        }

        // Close by itself so it never stays in the way.
        LaunchedEffect(address) {
            delay(20_000)
            finish()
        }

        LaunchedEffect(working) {
            val connect = working ?: return@LaunchedEffect
            val svc = ShizukuBridge.service
            val d = device()
            if (svc != null && d != null) {
                val results = withContext(Dispatchers.IO) {
                    try {
                        if (connect) svc.connectDevice(d.address) else svc.disconnectDevice(d.address)
                    } catch (e: Exception) {
                        intArrayOf(-1, -1)
                    }
                }
                delay(1_500)
                if (results.none { it == 1 }) {
                    Toast.makeText(
                        this@PopupActivity,
                        if (connect) "Could not connect to $name." else "Could not disconnect $name.",
                        Toast.LENGTH_LONG,
                    ).show()
                } else if (!connect) {
                    finish()
                }
            } else {
                // Without Shizuku, Android only allows this from its own Bluetooth screen.
                startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                finish()
            }
            working = null
        }

        val scheme = MaterialTheme.colorScheme
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                .clickable(remember { MutableInteractionSource() }, indication = null) { finish() },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier.navigationBarsPadding().padding(12.dp).fillMaxWidth()
                    // Taps on the card itself must not close it.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {},
                shape = RoundedCornerShape(36.dp),
                color = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurface,
                shadowElevation = 8.dp,
            ) {
                Column(
                    Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    HeroArt(playing = connected, modifier = Modifier.height(160.dp))
                    Text(
                        when {
                            working == true -> "Connecting…"
                            working == false -> "Disconnecting…"
                            connected -> "Connected"
                            settling -> "Connecting…"
                            else -> "Nearby, not connected"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (connected) BatteryRow(battery)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { if (connected) working = false else finish() },
                            enabled = working == null,
                            border = outline(),
                            modifier = Modifier.weight(1f),
                        ) { Text(if (connected) "Disconnect" else "Not now") }
                        Button(
                            onClick = { if (connected) finish() else working = true },
                            enabled = working == null && (connected || !settling),
                            border = filledOutline(),
                            modifier = Modifier.weight(1f),
                        ) { Text(if (connected) "Done" else "Connect") }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_ADDRESS = "address"
    }
}
