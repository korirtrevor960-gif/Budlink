package com.budlink.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.budlink.app.Found
import com.budlink.app.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PairSheet(
    state: UiState,
    onScan: () -> Unit,
    onStop: () -> Unit,
    onPair: (Found) -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(Unit) { onScan() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(horizontal = 24.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Add a device", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Put your earbuds in pairing mode: open the case and hold the button until the light flashes. Then tap them below.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (state.scanning) LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 8.dp))
            else Spacer(Modifier.height(12.dp))

            if (state.found.isEmpty()) {
                Text(
                    if (state.scanning) "Looking for devices…" else "Nothing found yet.",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    items(state.found, key = { it.address }) { item ->
                        ListItem(
                            leadingContent = {
                                Icon(if (item.isAudio) Icons.Rounded.Headphones else Icons.Rounded.Bluetooth, null)
                            },
                            headlineContent = { Text(item.name) },
                            supportingContent = { Text(item.address) },
                            trailingContent = {
                                if (item.pairing) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Pairing")
                                    }
                                } else {
                                    Button(onClick = { onPair(item) }, border = filledOutline()) { Text("Pair") }
                                }
                            },
                        )
                    }
                }
            }
            OutlinedButton(
                onClick = if (state.scanning) onStop else onScan,
                border = outline(),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            ) { Text(if (state.scanning) "Stop scanning" else "Scan again") }
        }
    }
}
