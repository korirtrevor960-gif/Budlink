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
import com.budlink.app.MainActivity
import com.budlink.app.Perms
import com.budlink.app.shizuku.ShizukuBridge
import com.budlink.app.ui.BatteryRow
import com.budlink.app.ui.BudLinkTheme
import com.budlink.app.ui.HeroArt
import com.budlink.app.ui.filledOutline
import com.budlink.app.ui.outline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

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
        // Filled in on the very first frame, so the card never appears empty.
        var name by remember { mutableStateOf(device()?.let(::nameOf) ?: "Your earbuds") }
        var connected by remember { mutableStateOf(false) }
        var battery by remember { mutableStateOf<Int?>(null) }
        var working by remember { mutableStateOf(false) }

        LaunchedEffect(address) {
            while (true) {
                device()?.let { d ->
                    name = nameOf(d)
                    connected = isConnected(d)
                    battery = if (connected) batteryOf(d) else null
                }
                delay(300)
            }
        }

        // Close by itself so it never stays in the way.
        LaunchedEffect(address, working) {
            if (!working) {
                delay(20_000)
                finish()
            }
        }

        LaunchedEffect(working) {
            if (!working) return@LaunchedEffect
            val d = device()
            if (d == null || isConnected(d)) {
                openBudLink()
                return@LaunchedEffect
            }
            // Shizuku's helper can still be starting when the popup has only just appeared.
            val svc = if (ShizukuBridge.status.value == ShizukuBridge.Status.READY) {
                withTimeoutOrNull(3_000) { ShizukuBridge.serviceReady.first { it } }?.let { ShizukuBridge.service }
            } else null
            if (svc == null) {
                // Without Shizuku, Android only allows connecting from its own Bluetooth screen.
                startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                finish()
                return@LaunchedEffect
            }
            val results = withContext(Dispatchers.IO) {
                try {
                    svc.connectDevice(d.address)
                } catch (e: Exception) {
                    intArrayOf(-1, -1)
                }
            }
            if (results.none { it == 1 }) {
                Toast.makeText(this@PopupActivity, "Could not connect to $name.", Toast.LENGTH_LONG).show()
                working = false
            } else {
                openBudLink()
            }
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
                    HeroArt(playing = connected, modifier = Modifier.height(140.dp))
                    Text(
                        if (working) "Connecting…" else "Do you want to connect to BudLink?",
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    if (connected) BatteryRow(battery)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { finish() },
                            border = outline(),
                            modifier = Modifier.weight(1f),
                        ) { Text("Not now") }
                        Button(
                            onClick = { working = true },
                            enabled = !working,
                            border = filledOutline(),
                            modifier = Modifier.weight(1f),
                        ) { Text("Connect") }
                    }
                }
            }
        }
    }

    private fun nameOf(d: BluetoothDevice): String =
        getSharedPreferences("devices", Context.MODE_PRIVATE).getString("name_${d.address}", null) ?: d.name ?: d.address

    private fun openBudLink() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        const val EXTRA_ADDRESS = "address"
    }
}
