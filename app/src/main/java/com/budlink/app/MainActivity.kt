package com.budlink.app

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.budlink.app.eq.EqViewModel
import com.budlink.app.shizuku.ShizukuBridge
import com.budlink.app.ui.AddDeviceButton
import com.budlink.app.ui.BudLinkTheme
import com.budlink.app.ui.DevicesScreen
import com.budlink.app.ui.EqScreen
import com.budlink.app.ui.PairSheet
import com.budlink.app.ui.SettingsScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ShizukuBridge.init(this)
        setContent { BudLinkTheme { App() } }
    }
}

@Composable
private fun App(vm: BluetoothViewModel = viewModel(), eqVm: EqViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by vm.state.collectAsStateWithLifecycle()
    val eq by eqVm.state.collectAsStateWithLifecycle()
    val shizuku by ShizukuBridge.status.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var granted by remember { mutableStateOf(Perms.granted(context)) }
    var showPair by rememberSaveable { mutableStateOf(false) }
    var triedAutoEnable by rememberSaveable { mutableStateOf(false) }

    val askBluetooth = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = Perms.granted(context)
        if (granted) vm.start()
    }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val enableDialog = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.refresh() }

    fun openBluetoothSettings() = context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))

    fun turnOn() {
        scope.launch {
            if (!vm.enableWithShizuku()) enableDialog.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
        }
    }

    LifecycleResumeEffect(Unit) {
        granted = Perms.granted(context)
        if (granted) vm.start()
        vm.setActive(true)
        ShizukuBridge.update()
        onPauseOrDispose { vm.setActive(false) }
    }

    // Switch Bluetooth on automatically, once per launch.
    LaunchedEffect(granted, state.loaded, state.bluetoothOn, state.autoEnable) {
        if (granted && state.loaded && !state.bluetoothOn && state.autoEnable && !triedAutoEnable) {
            triedAutoEnable = true
            turnOn()
        }
    }

    // Each pair of earbuds keeps its own equalizer settings.
    val active = state.devices.firstOrNull { it.connected }
    LaunchedEffect(active?.address, active?.name) { eqVm.setActiveDevice(active?.address, active?.name) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (tab == 0 && granted && state.bluetoothOn) AddDeviceButton { showPair = true }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(tab == 0, { tab = 0 }, { Icon(Icons.Rounded.Headphones, null) }, label = { Text("Devices") })
                NavigationBarItem(tab == 1, { tab = 1 }, { Icon(Icons.Rounded.Equalizer, null) }, label = { Text("Equalizer") })
                NavigationBarItem(tab == 2, { tab = 2 }, { Icon(Icons.Rounded.Settings, null) }, label = { Text("Settings") })
            }
        },
    ) { padding ->
        val body = Modifier.padding(padding)
        when (tab) {
            0 -> DevicesScreen(
                state = state,
                granted = granted,
                shizukuReady = shizuku == ShizukuBridge.Status.READY,
                onAllow = { askBluetooth.launch(Perms.required()) },
                onTurnOn = ::turnOn,
                onConnect = { vm.connect(it, ::openBluetoothSettings) },
                onDisconnect = { vm.disconnect(it, ::openBluetoothSettings) },
                onFavourite = vm::toggleFavourite,
                onRename = { d, n -> vm.rename(d.address, n) },
                onAdd = { showPair = true },
                modifier = body,
            )
            1 -> EqScreen(
                state = eq,
                onToggle = { on ->
                    if (on && Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    eqVm.toggle(on)
                },
                onGain = eqVm::setGain,
                onPreset = eqVm::applyPreset,
                modifier = body,
            )
            else -> SettingsScreen(
                autoEnable = state.autoEnable,
                onAutoEnable = vm::setAutoEnable,
                shizuku = shizuku,
                onShizukuPermission = ShizukuBridge::requestPermission,
                onOpenShizukuApp = {
                    context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                        ?.let { context.startActivity(it) }
                },
                onGetShizuku = {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                },
                modifier = body,
            )
        }
    }

    if (showPair && granted) {
        PairSheet(
            state = state,
            onScan = vm::startScan,
            onStop = vm::stopScan,
            onPair = vm::pair,
            onDismiss = { vm.stopScan(); showPair = false },
        )
    }
}
