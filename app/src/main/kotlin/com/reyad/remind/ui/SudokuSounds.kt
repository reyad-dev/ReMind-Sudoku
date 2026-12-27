package com.reyad.remind.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.reyad.remind.R

enum class SudokuSound { COMPLETION, VICTORY }

/** Owns the two short one-shot effects for a single visit to the game. */
internal class SudokuSoundPlayer(context: Context) {
    private val loaded = mutableSetOf<Int>()
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
        .apply {
            setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) loaded.add(sampleId)
                else Log.w("SudokuSounds", "Sound effect could not be decoded ($status)")
            }
        }
    private val completionId = pool.load(context, R.raw.sudoku_completion, 1)
    private val victoryId = pool.load(context, R.raw.sudoku_victory, 1)
    private var streamId = 0

    fun play(sound: SudokuSound): Boolean {
        val sampleId = when (sound) {
            SudokuSound.COMPLETION -> completionId
            SudokuSound.VICTORY -> victoryId
        }
        if (sampleId !in loaded) return false
        stop()
        streamId = pool.play(sampleId, 0.7f, 0.7f, 1, 0, 1f)
        return streamId != 0
    }

    fun stop() {
        if (streamId != 0) pool.stop(streamId)
        streamId = 0
    }

    fun release() {
        pool.release()
    }
}

@Composable
internal fun rememberSudokuSoundPlayer(enabled: Boolean): SudokuSoundPlayer? {
    val context = LocalContext.current
    var player by remember { mutableStateOf<SudokuSoundPlayer?>(null) }
    DisposableEffect(context, enabled) {
        val sounds = if (enabled) SudokuSoundPlayer(context) else null
        player = sounds
        onDispose {
            player = null
            sounds?.release()
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { player?.stop() }
    return player
}
