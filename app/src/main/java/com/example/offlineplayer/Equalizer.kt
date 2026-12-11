package com.example.offlineplayer

import android.media.audiofx.Equalizer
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
