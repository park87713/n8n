package com.deliverynotes.app.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Thin wrapper around Android TextToSpeech. Queues text spoken before the
 * engine finishes initialising and flushes it once ready.
 */
class Speaker(context: Context) : TextToSpeech.OnInitListener {

    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false
    private var pending: String? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.KOREAN
            ready = true
            pending?.let { speak(it) }
            pending = null
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        if (ready) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "briefing")
        } else {
            pending = text
        }
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
