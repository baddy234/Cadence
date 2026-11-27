package com.example.screensaver

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.CadenceApplication
import com.example.data.model.PlayerSettings
import com.example.ui.theme.CadenceTheme

class LockScreenSaverActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        val keepAwakeAmbient = intent.getBooleanExtra(EXTRA_KEEP_SCREEN_ON, false)
        if (keepAwakeAmbient) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val lp = window.attributes
            lp.screenBrightness = 0.22f
            window.attributes = lp
        }

        enableEdgeToEdge()
        runCatching {
            WindowCompat.getInsetsController(window, window.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        val container = (application as CadenceApplication).container

        setContent {
            CadenceTheme {
                val snapshot by container.playbackBus.snapshot.collectAsStateWithLifecycle()
                val settings by container.preferencesRepository.settingsFlow.collectAsStateWithLifecycle(
                    initialValue = PlayerSettings()
                )

                LockScreenSaverScreen(
                    snapshot = snapshot,
                    settings = settings,
                    onTogglePlayPause = {
                        container.playbackBus.dispatch(this@LockScreenSaverActivity) { it.togglePlayPause() }
                    },
                    onNext = {
                        container.playbackBus.dispatch(this@LockScreenSaverActivity) { it.skipNext(useCrossfade = true) }
                    },
                    onPrevious = {
                        container.playbackBus.dispatch(this@LockScreenSaverActivity) { it.skipPrevious() }
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as CadenceApplication).container.playbackBus.bindClient(this)
    }

    override fun onStop() {
        (application as CadenceApplication).container.playbackBus.unbindClient()
        super.onStop()
    }

    companion object {
        const val EXTRA_KEEP_SCREEN_ON = "extra_keep_screen_on"
    }
}
