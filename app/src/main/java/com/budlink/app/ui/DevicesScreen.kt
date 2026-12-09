package com.budlink.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryUnknown
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.budlink.app.Device
import com.budlink.app.UiState

@Composable
fun DevicesScreen(
    state: UiState,
    granted: Boolean,
    shizukuReady: Boolean,
    onAllow: () -> Unit,
    onTurnOn: () -> Unit,
    onConnect: (Device) -> Unit,
    onDisconnect: (Device) -> Unit,
    onFavourite: (Device) -> Unit,
    onRename: (Device, String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by remember { mutableStateOf<Device?>(null) }

    Column(modifier.padding(horizontal = 16.dp)) {
        Text("Devices", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
        when {
            !granted -> Hero(
                icon = { Icon(Icons.Rounded.Bluetooth, null, Modifier.size(40.dp)) },
                title = "Allow nearby devices",
                body = "BudLink needs this permission to find and connect to your earbuds.",
                action = "Allow",
                onAction = onAllow,
            )
            state.loaded && !state.bluetoothOn -> Hero(
                icon = { Icon(Icons.Rounded.BluetoothDisabled, null, Modifier.size(40.dp)) },
                title = "Bluetooth is off",
                body = "Turn it on to see and connect your earbuds.",
                action = "Turn on",
                onAction = onTurnOn,
            )
            else -> {
                if (state.devices.isEmpty() && state.loaded) {
                    Hero(
                        icon = { Icon(Icons.Rounded.Headphones, null, Modifier.size(40.dp)) },
                        title = "No earbuds yet",
                        body = "Tap Add device to pair your first pair.",
                        action = null,
                        onAction = {},
                    )
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 96.dp),
                ) {
                    items(state.devices, key = { it.address }) { device ->
                        DeviceCard(
                            device = device,
                            shizukuReady = shizukuReady,
                            onToggle = { if (device.connected) onDisconnect(device) else onConnect(device) },
                            onFavourite = { onFavourite(device) },
                            onRename = { renaming = device },
                        )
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
            confirmButton = { TextButton(onClick = { onRename(device, name); renaming = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AddDeviceButton(onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        icon = { Icon(Icons.Rounded.Add, null) },
        text = { Text("Add device") },
    )
}

@Composable
private fun Hero(
    icon: @Composable () -> Unit,
    title: String,
    body: String,
    action: String?,
    onAction: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            icon()
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction) { Text(action) }
            }
        }
    }
}

@Composable
private fun DeviceCard(
    device: Device,
    shizukuReady: Boolean,
    onToggle: () -> Unit,
    onFavourite: () -> Unit,
    onRename: () -> Unit,
) {
    val container = if (device.connected) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHigh
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = container)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Headphones, null, Modifier.size(36.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(device.name, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Text(
                        if (device.connected) "Connected" else "Not connected",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(onClick = onFavourite) {
                    Icon(if (device.favourite) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favourite")
                }
                IconButton(onClick = onRename) { Icon(Icons.Rounded.Edit, "Rename") }
            }
            if (device.connected) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (device.battery != null) Icons.Rounded.BatteryFull else Icons.Rounded.BatteryUnknown,
                        null,
                        Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        device.battery?.let { "$it%" } ?: "Battery not reported by these earbuds",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            FilledTonalButton(onClick = onToggle, enabled = !device.busy, modifier = Modifier.fillMaxWidth()) {
                if (device.busy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Please wait")
                } else {
                    val verb = if (device.connected) "Disconnect" else "Connect"
                    Text(if (shizukuReady) verb else "$verb in settings")
                }
            }
        }
    }
}
