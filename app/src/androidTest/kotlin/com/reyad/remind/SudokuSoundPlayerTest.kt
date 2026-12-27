package com.reyad.remind

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.reyad.remind.ui.SudokuSound
import com.reyad.remind.ui.SudokuSoundPlayer
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SudokuSoundPlayerTest {
    @Test
    fun bothBundledEffectsLoadAndStartPlayback() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        lateinit var player: SudokuSoundPlayer
        instrumentation.runOnMainSync { player = SudokuSoundPlayer(instrumentation.targetContext) }
        try {
            for (sound in SudokuSound.entries) {
                val deadline = SystemClock.uptimeMillis() + 3000
                var started = false
                while (!started && SystemClock.uptimeMillis() < deadline) {
                    instrumentation.runOnMainSync { started = player.play(sound) }
                    if (!started) SystemClock.sleep(20)
                }
                assertTrue("SoundPool could not play $sound", started)
                SystemClock.sleep(280)
            }
        } finally {
            instrumentation.runOnMainSync { player.release() }
        }
    }
}
