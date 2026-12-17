package com.example.offlineplayer

import android.media.audiofx.Equalizer
import androidx.media3.common.Player
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The phone's equalizer, attached to the player's audio session. Created in the playback service. */
object AudioTuner {
    data class Band(val index: Int, val centerHz: Int, val level: Int)

    private var equalizer: Equalizer? = null
    var bands by mutableStateOf<List<Band>>(emptyList()); private set
    var levelRange by mutableStateOf(0 to 0); private set
    var presets by mutableStateOf<List<String>>(emptyList()); private set

    fun attach(sessionId: Int) {
        release()
        try {
            val eq = Equalizer(0, sessionId)
            eq.enabled = true
            equalizer = eq
            levelRange = eq.bandLevelRange[0].toInt() to eq.bandLevelRange[1].toInt()
            presets = List(eq.numberOfPresets.toInt()) { eq.getPresetName(it.toShort()) }
            refresh()
        } catch (e: Exception) {
            equalizer = null
            bands = emptyList()
        }
    }

    fun setLevel(index: Int, level: Int) {
        equalizer?.setBandLevel(index.toShort(), level.toShort())
        refresh()
    }

    fun usePreset(index: Int) {
        equalizer?.usePreset(index.toShort())
        refresh()
    }

    fun release() {
        equalizer?.release()
        equalizer = null
    }

    private fun refresh() {
        val eq = equalizer ?: return
        bands = List(eq.numberOfBands.toInt()) { i ->
            Band(i, eq.getCenterFreq(i.toShort()) / 1000, eq.getBandLevel(i.toShort()).toInt())
        }
    }
}

/** The player's own volume (0 to 100%). 100% is the phone's volume; lower values make only this player quieter. */
object PlayerVolume {
    var volume by mutableStateOf(1f); private set
    var player: Player? = null

    /** Sets the value shown in the menu, without touching the player yet. */
    fun load(value: Float) {
        volume = value.coerceIn(0f, 1f)
    }

    /** Called by the playback service when its player is created. */
    fun attach(p: Player, value: Float) {
        player = p
        load(value)
        p.volume = volume
    }

    fun set(value: Float) {
        load(value)
        player?.volume = volume
    }

    fun detach() {
        player = null
    }
}
