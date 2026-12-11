package com.budlink.app.ui

import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.budlink.app.Device
import com.budlink.app.UiState
import com.budlink.app.VolumeUi
import kotlin.math.roundToInt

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
    volume: VolumeUi,
    onVolume: (Int) -> Unit,
    dark: Boolean,
    onDark: (Boolean) -> Unit,
    onNavigate: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var renaming by remember { mutableStateOf<Device?>(null) }
    val scheme = MaterialTheme.colorScheme
    val active = state.devices.firstOrNull { it.connected }

    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp),
        ) {
            item { Header(dark, onDark, onNavigate) }
            when {
                !granted -> item {
                    Notice(
                        title = "Let BudLink find your earbuds",
                        body = "Android asks for the Nearby devices permission before an app can see Bluetooth.",
                        action = "Allow",
                        onAction = onAllow,
                    )
                }
                state.loaded && !state.bluetoothOn -> item {
                    Notice(
                        title = "Bluetooth is resting",
                        body = "Switch it on to see and connect your earbuds.",
                        action = "Turn on",
                        onAction = onTurnOn,
                        icon = Icons.Rounded.BluetoothDisabled,
                    )
                }
                else -> {
                    item { Hero(active) }
                    item { VolumeCard(volume, onVolume) }
                    if (state.devices.isEmpty() && state.loaded) {
                        item {
                            Text(
                                "No earbuds paired yet. Tap Add device to begin.",
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    items(state.devices, key = { it.address }) { device ->
                        DeviceCard(
                            device = device,
                            shizukuReady = shizukuReady,
                            alt = state.devices.indexOf(device) % 2 == 1,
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
            title = { Text("Name these earbuds") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton(border = outline(), onClick = { onRename(device, name); renaming = null }) { Text("Save") } },
            dismissButton = { TextButton(border = outline(), onClick = { renaming = null }) { Text("Cancel") } },
        )
    }
}

@Composable
fun AddDeviceButton(onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = Modifier.border(filledOutline(), RoundedCornerShape(26.dp)),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(26.dp),
        icon = { Icon(Icons.Rounded.Add, null) },
        text = { Text("Add device") },
    )
}

/** Menu button, light/dark switch and the app name. */
@Composable
private fun Header(dark: Boolean, onDark: (Boolean) -> Unit, onNavigate: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box {
                OutlinedIconButton(onClick = { menu = true }, border = outline()) { Icon(Icons.Rounded.Menu, "Menu") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    listOf("Equalizer" to 1, "Settings and about" to 2).forEach { (label, tab) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; onNavigate(tab) })
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.border(outline(), CircleShape).padding(3.dp)) {
                for ((isDark, icon) in listOf(false to Icons.Rounded.LightMode, true to Icons.Rounded.DarkMode)) {
                    val on = dark == isDark
                    Box(
                        Modifier.size(width = 52.dp, height = 40.dp).clip(CircleShape)
                            .background(if (on) scheme.surfaceContainerHighest else Color.Transparent)
                            .clickable { onDark(isDark) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, if (isDark) "Dark mode" else "Light mode", tint = if (on) scheme.primary else scheme.onSurface)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Headphones, null, Modifier.size(56.dp), tint = scheme.primary)
            Spacer(Modifier.width(10.dp))
            Text(
                buildAnnotatedString {
                    append("Bud")
                    withStyle(SpanStyle(color = scheme.primary)) { append("Link") }
                },
                style = MaterialTheme.typography.displaySmall,
            )
        }
        Text("your earbuds, within reach", style = MaterialTheme.typography.titleMedium)
    }
}

/** The big picture at the top: headphones, with a wave that moves when something is connected. */
@Composable
private fun Hero(active: Device?) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        HeroArt(playing = active != null, modifier = Modifier.fillMaxWidth(0.72f))
        Spacer(Modifier.height(10.dp))
        Text(
            active?.name ?: "Nothing connected",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )
        if (active != null) {
            Spacer(Modifier.height(8.dp))
            BatteryRow(active.battery)
        } else {
            Text("Connect a pair below to see its battery.", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeCard(volume: VolumeUi, onVolume: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val max = volume.max.coerceAtLeast(1)
    val percent = (volume.current * 100f / max).roundToInt()
    Card(
        Modifier.fillMaxWidth(),
        shape = CardShapeAlt,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedIconButton(onClick = { onVolume(if (volume.current == 0) max / 2 else 0) }, border = outline()) {
                    Icon(if (volume.current == 0) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Mute")
                }
                Spacer(Modifier.width(14.dp))
                Text("Volume", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text("$percent%", style = MaterialTheme.typography.titleLarge, color = scheme.primary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedIconButton(onClick = { onVolume((volume.current - 1).coerceAtLeast(0)) }, border = outline()) {
                    Icon(Icons.Rounded.VolumeDown, "Quieter")
                }
                Slider(
                    value = volume.current.toFloat(),
                    onValueChange = { onVolume(it.roundToInt()) },
                    valueRange = 0f..max.toFloat(),
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    thumb = { Box(Modifier.size(26.dp).clip(CircleShape).background(scheme.primary)) },
                    track = {
                        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(scheme.surfaceVariant)) {
                            Box(Modifier.fillMaxWidth(volume.current.toFloat() / max).height(10.dp).background(scheme.primary))
                        }
                    },
                )
                OutlinedIconButton(onClick = { onVolume((volume.current + 1).coerceAtMost(max)) }, border = outline()) {
                    Icon(Icons.Rounded.VolumeUp, "Louder")
                }
            }
        }
    }
}

@Composable
private fun Notice(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Headphones,
) {
    Card(
        Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, Modifier.size(40.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(body, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Button(onClick = onAction, border = filledOutline()) { Text(action) }
        }
    }
}

@Composable
private fun DeviceCard(
    device: Device,
    shizukuReady: Boolean,
    alt: Boolean,
    onToggle: () -> Unit,
    onFavourite: () -> Unit,
    onRename: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = if (alt) CardShapeAlt else CardShape,
        colors = CardDefaults.cardColors(
            containerColor = if (device.connected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape)
                        .background(if (device.connected) scheme.primary else scheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Headphones, null,
                        tint = if (device.connected) scheme.onPrimary else scheme.primary,
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(device.name, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Text(
                        if (device.connected) "Connected" else "Paired, not connected",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                OutlinedIconButton(onClick = onFavourite, border = outline()) {
                    Icon(
                        if (device.favourite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        "Favourite",
                        tint = if (device.favourite) scheme.secondary else scheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedIconButton(onClick = onRename, border = outline()) { Icon(Icons.Rounded.Edit, "Rename") }
            }
            if (device.connected) BatteryRow(device.battery)
            FilledTonalButton(
                onClick = onToggle,
                enabled = !device.busy,
                border = outline(),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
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
