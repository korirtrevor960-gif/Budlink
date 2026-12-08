package com.budlink.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) { Home() }
            }
        }
    }
}

@Composable
private fun Home(vm: BluetoothViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    fun hasPermission() = Build.VERSION.SDK_INT < 31 || ContextCompat.checkSelfPermission(
        context, Manifest.permission.BLUETOOTH_CONNECT
    ) == PackageManager.PERMISSION_GRANTED

    var granted by remember { mutableStateOf(hasPermission()) }
    var renaming by remember { mutableStateOf<Device?>(null) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        if (it) vm.start()
    }
    LifecycleResumeEffect(Unit) {
        granted = hasPermission()
        if (granted) vm.start()
        onPauseOrDispose { }
    }
    fun openBluetooth() = context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

    Column(Modifier.safeDrawingPadding().padding(16.dp)) {
        Text("BudLink", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))
        when {
            !granted -> {
                Text("BudLink needs the Nearby devices permission to list your paired earpods.")
                Button(onClick = { ask.launch(Manifest.permission.BLUETOOTH_CONNECT) }) {
                    Text("Allow")
                }
                TextButton(onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", context.packageName, null)
                        )
                    )
                }) { Text("Open app settings") }
            }
            !state.bluetoothOn -> {
                Text("Bluetooth is off.")
                Button(onClick = ::openBluetooth) { Text("Turn on in settings") }
            }
            else -> {
                OutlinedButton(onClick = ::openBluetooth) { Text("Pair new device") }
                if (state.devices.isEmpty()) Text("No paired audio devices yet.")
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.devices, key = { it.address }) { device ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(device.name, style = MaterialTheme.typography.titleLarge)
                                Text(if (device.connected) "Connected" else "Not connected")
                                Button(onClick = ::openBluetooth) {
                                    Text(if (device.connected) "Disconnect in settings" else "Connect in settings")
                                }
                                Row {
                                    TextButton(onClick = { vm.toggleFavourite(device) }) {
                                        Text(if (device.favourite) "★ Favourite" else "☆ Favourite")
                                    }
                                    TextButton(onClick = { renaming = device }) { Text("Rename") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renaming?.let { device ->
        var name by remember(device.address) { mutableStateOf(device.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename device") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { vm.rename(device.address, name); renaming = null }) {
                    Text("Save")
                }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } },
        )
    }
}
