package com.budlink.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VolumeUi(val current: Int = 0, val max: Int = 15)

/** Media volume, the one your earbuds play. Follows the phone's volume buttons too. */
class VolumeViewModel(app: Application) : AndroidViewModel(app) {
    private val audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _state = MutableStateFlow(read())
    val state = _state.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = refresh()
    }

    init {
        ContextCompat.registerReceiver(
            app, receiver, IntentFilter("android.media.VOLUME_CHANGED_ACTION"), ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun read() = VolumeUi(
        current = audio.getStreamVolume(AudioManager.STREAM_MUSIC),
        max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC),
    )

    fun refresh() {
        _state.value = read()
    }

    fun set(value: Int) {
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, _state.value.max), 0)
        refresh()
    }

    override fun onCleared() {
        getApplication<Application>().unregisterReceiver(receiver)
    }
}
