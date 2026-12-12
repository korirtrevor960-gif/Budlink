package com.budlink.app.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.budlink.app.popup.Popup
import com.budlink.app.popup.PopupService
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.budlink.app.shizuku.ShizukuBridge.Status

const val APP_VERSION = "0.8.0"

@Composable
fun SettingsScreen(
    autoEnable: Boolean,
    onAutoEnable: (Boolean) -> Unit,
    shizuku: Status,
    onShizukuPermission: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onGetShizuku: () -> Unit,
    onAskNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(top = 24.dp))

        Card(
            Modifier.fillMaxWidth(),
            shape = CardShape,
            colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerHigh),
        ) {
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

        Card(
            Modifier.fillMaxWidth(),
            shape = CardShapeAlt,
            colors = CardDefaults.cardColors(containerColor = scheme.secondaryContainer),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("One-tap control (Shizuku)", style = MaterialTheme.typography.titleLarge)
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
                    Status.NEEDS_PERMISSION -> Button(onClick = onShizukuPermission, border = filledOutline()) { Text("Give permission") }
                    Status.NOT_RUNNING -> Button(onClick = onOpenShizukuApp, border = filledOutline()) { Text("Open Shizuku") }
                    Status.NOT_INSTALLED -> Button(onClick = onGetShizuku, border = filledOutline()) { Text("Get Shizuku") }
                    Status.READY -> {}
                }
            }
        }

        PopupCard(onAskNotifications)

        AboutCard()
        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun PopupCard(onAskNotifications: () -> Unit) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    var on by remember { mutableStateOf(Popup.enabled(context)) }
    var instant by remember { mutableStateOf(Popup.instant(context)) }
    var allowed by remember { mutableStateOf(Popup.canPopUp(context)) }
    // Check again on return from Android's permission screen.
    LifecycleResumeEffect(Unit) {
        allowed = Popup.canPopUp(context)
        onPauseOrDispose {}
    }
    Card(
        Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Popup when earbuds are opened",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = on,
                    onCheckedChange = {
                        on = it
                        Popup.setEnabled(context, it)
                        PopupService.sync(context)
                        if (it) onAskNotifications()
                    },
                )
            }
            if (on) {
                Text(
                    if (allowed) "Ready. A card slides up when paired earbuds reach your phone."
                    else "Allow \"Display over other apps\" to get the card. Until then you only get a notification.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!allowed) {
                    Button(
                        onClick = {
                            onAskNotifications()
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}"),
                                )
                            )
                        },
                        border = filledOutline(),
                    ) { Text("Allow popup") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Instant popup (keeps a small notification)",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = instant,
                        onCheckedChange = {
                            instant = it
                            Popup.setInstant(context, it)
                            PopupService.sync(context)
                        },
                    )
                }
                OutlinedButton(
                    onClick = { context.startActivity(Popup.intent(context, null)) },
                    border = outline(),
                ) { Text("Preview popup") }
            }
        }
    }
}

@Composable
private fun AboutCard() {
    val scheme = MaterialTheme.colorScheme
    Card(
        Modifier.fillMaxWidth(),
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer),
    ) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeadphoneArt(playing = true, modifier = Modifier.fillMaxWidth().height(120.dp))
            Text("About BudLink", style = MaterialTheme.typography.headlineSmall, color = scheme.onPrimaryContainer)
            Text(
                "BudLink is a calm, simple home for your Bluetooth earbuds. Pair a new pair, see which are connected and how much battery they have, shape the sound with the equalizer, and keep it all one tap away from your home screen.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = scheme.onPrimaryContainer,
            )
            Spacer(Modifier.height(8.dp))
            Text("Created by", style = MaterialTheme.typography.labelLarge, color = scheme.onPrimaryContainer)
            Text("Trevor Kipruto", style = MaterialTheme.typography.headlineSmall, color = scheme.onPrimaryContainer)
            Spacer(Modifier.height(8.dp))
            Text("Version $APP_VERSION", style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimaryContainer)
            Text(
                "Free software under the GPL-3.0 licence.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onPrimaryContainer,
            )
            Text(
                "The equalizer engine comes from Equalizer314 by bearinmind. The Shizuku approach is adapted from Bluetooth Bouncer by harvzor.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = scheme.onPrimaryContainer,
            )
        }
    }
}
