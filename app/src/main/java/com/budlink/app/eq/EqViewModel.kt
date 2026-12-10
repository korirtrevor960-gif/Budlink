package com.budlink.app.eq

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Saved equalizer settings. */
object EqStore {
    private fun prefs(c: Context) = c.getSharedPreferences("eq", Context.MODE_PRIVATE)

    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, v: Boolean) = prefs(c).edit().putBoolean("enabled", v).apply()

    /** The settings the engine is using right now. */
    fun appliedGains(c: Context): FloatArray = parse(prefs(c).getString("applied", null))
    fun setApplied(c: Context, g: FloatArray) = prefs(c).edit().putString("applied", encode(g)).apply()

    fun gainsFor(c: Context, key: String): FloatArray =
        parse(prefs(c).getString("gains_$key", null) ?: prefs(c).getString("gains_default", null))

    fun saveFor(c: Context, key: String, g: FloatArray) =
        prefs(c).edit().putString("gains_$key", encode(g)).apply()

    private fun encode(g: FloatArray) = g.joinToString(",")

    private fun parse(s: String?): FloatArray {
        val out = FloatArray(EqEngine.FREQS.size)
        s?.split(",")?.forEachIndexed { i, v -> if (i < out.size) out[i] = v.toFloatOrNull() ?: 0f }
        return out
    }
}

data class EqUi(
    val enabled: Boolean = false,
    val gains: List<Float> = List(EqEngine.FREQS.size) { 0f },
    val preset: String? = "Flat",
    val deviceName: String? = null,
    val supported: Boolean = Build.VERSION.SDK_INT >= 28,
)

class EqViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private var key = "default"
    private val _state = MutableStateFlow(
        EqUi(enabled = EqStore.enabled(app), gains = EqStore.gainsFor(app, "default").toList()).withPreset()
    )
    val state = _state.asStateFlow()

    /** Called when the connected earbuds change, so each pair keeps its own settings. */
    fun setActiveDevice(address: String?, name: String?) {
        val newKey = address ?: "default"
        if (newKey == key && _state.value.deviceName == name) return
        key = newKey
        val gains = EqStore.gainsFor(ctx, key)
        _state.update { it.copy(gains = gains.toList(), deviceName = name).withPreset() }
        pushIfRunning(gains)
    }

    fun toggle(on: Boolean) {
        EqStore.setEnabled(ctx, on)
        _state.update { it.copy(enabled = on) }
        if (on) {
            EqStore.setApplied(ctx, _state.value.gains.toFloatArray())
            EqService.start(ctx)
        } else {
            EqService.stop(ctx)
        }
        com.budlink.app.widget.WidgetUpdater.refresh(ctx)
    }

    fun setGain(index: Int, db: Float) {
        val gains = _state.value.gains.toMutableList()
        if (index !in gains.indices || gains[index] == db) return
        gains[index] = db
        commit(gains.toFloatArray())
    }

    fun applyPreset(name: String) {
        EqPresets.all[name]?.let { commit(it.copyOf()) }
    }

    private fun commit(gains: FloatArray) {
        EqStore.saveFor(ctx, key, gains)
        if (key == "default") EqStore.saveFor(ctx, "default", gains)
        pushIfRunning(gains)
        _state.update { it.copy(gains = gains.toList()).withPreset() }
    }

    private fun pushIfRunning(gains: FloatArray) {
        EqStore.setApplied(ctx, gains)
        if (_state.value.enabled) EqEngine.update(gains)
    }

    private fun EqUi.withPreset(): EqUi {
        val match = EqPresets.all.entries.firstOrNull { (_, g) -> g.toList() == gains }?.key
        return copy(preset = match)
    }
}
