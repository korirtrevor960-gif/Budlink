package com.budlink.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.budlink.app.shizuku.ShizukuBridge.Status

@Composable
fun SettingsScreen(
    autoEnable: Boolean,
    onAutoEnable: (Boolean) -> Unit,
    shizuku: Status,
    onShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onGetShizuku: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 16.dp))

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Turn on Bluetooth when I open BudLink", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (shizuku == Status.READY) "Happens silently."
                        else "Android will ask you to confirm. Set up one-tap control below to skip that.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Switch(checked = autoEnable, onCheckedChange = onAutoEnable)
            }
        }

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("One-tap control (Shizuku)", style = MaterialTheme.typography.titleMedium)
                Text(
                    when (shizuku) {
                        Status.READY -> "Ready. Connect, disconnect and Bluetooth on/off happen inside BudLink."
                        Status.NEEDS_PERMISSION -> "Shizuku is running. Give BudLink permission to use it."
                        Status.NOT_RUNNING -> "Shizuku is installed but not running. Open it and start it with Wireless debugging. You may need to do this again after a restart."
                        Status.NOT_INSTALLED -> "Install the free Shizuku app, then start it with Wireless debugging. Without it, BudLink opens Android's settings to connect."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                when (shizuku) {
                    Status.NEEDS_PERMISSION -> Button(onClick = onShizukuPermission) { Text("Give permission") }
                    Status.NOT_RUNNING -> Button(onClick = onOpenShizukuApp) { Text("Open Shizuku") }
                    Status.NOT_INSTALLED -> Button(onClick = onGetShizuku) { Text("Get Shizuku") }
                    Status.READY -> {}
                }
            }
        }

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("About", style = MaterialTheme.typography.titleMedium)
                Text("BudLink 0.2.0, free software under GPL-3.0.", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "The equalizer engine comes from Equalizer314 (bearinmind). The Shizuku approach is adapted from Bluetooth Bouncer (harvzor).",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
