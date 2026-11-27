package com.example.screensaver

import android.graphics.Color
import android.graphics.Typeface
import android.service.dreams.DreamService
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.example.CadenceApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Native Android System Screen Saver (DreamService) rendering a pure-OLED Cadence clock,
 * now-playing metadata, and live synced lyric line when docked or charging.
 */
class CadenceDreamService : DreamService() {
    private var dreamScope: CoroutineScope? = null

    private lateinit var clockView: TextView
    private lateinit var titleView: TextView
    private lateinit var artistView: TextView
    private lateinit var lyricView: TextView

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(48, 48, 48, 48)
        }

        clockView = TextView(this).apply {
            textSize = 56f
            setTextColor(Color.parseColor("#FAFAFA"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        titleView = TextView(this).apply {
            textSize = 22f
            setTextColor(Color.parseColor("#E4E4E7"))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 8)
        }

        artistView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#A1A1AA"))
            gravity = Gravity.CENTER
        }

        lyricView = TextView(this).apply {
            textSize = 17f
            setTextColor(Color.parseColor("#818CF8"))
            gravity = Gravity.CENTER
            setPadding(16, 28, 16, 0)
        }

        root.addView(clockView)
        root.addView(titleView)
        root.addView(artistView)
        root.addView(lyricView)
        setContentView(root)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        val container = (application as? CadenceApplication)?.container ?: return
        dreamScope?.cancel()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        dreamScope = scope

        val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        scope.launch {
            while (isActive) {
                clockView.text = timeFormatter.format(Date())
                delay(5000L)
            }
        }

        scope.launch {
            container.playbackBus.snapshot.collectLatest { snap ->
                titleView.text = snap.currentTrack?.title ?: "Cadence Studio"
                artistView.text = snap.currentTrack?.artist ?: "Ready to Play"
                lyricView.text = snap.activeLyricLine.orEmpty()
            }
        }
    }

    override fun onDreamingStopped() {
        dreamScope?.cancel()
        dreamScope = null
        super.onDreamingStopped()
    }
}
