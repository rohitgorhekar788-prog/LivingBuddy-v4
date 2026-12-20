package com.livingbuddy.launcher

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/** Android TextToSpeech wrapper. Each buddy has its own pitch/rate; mood tweaks them. */
class Speaker(ctx: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private val main = Handler(Looper.getMainLooper())
    var onTalking: ((String, Boolean) -> Unit)? = null
    var onViseme: ((String, Int) -> Unit)? = null
    private var current = ""

    init {
        tts = TextToSpeech(ctx.applicationContext) { status -> ready = status == TextToSpeech.SUCCESS }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { id?.let { main.post { onTalking?.invoke(it, true) } } }
            override fun onDone(id: String?) { id?.let { main.post { onTalking?.invoke(it, false) } } }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { id?.let { main.post { onTalking?.invoke(it, false) } } }
            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                val id = utteranceId ?: return
                val v = visemeOf(current.getOrNull(start))
                main.post { onViseme?.invoke(id, v) }
            }
        })
    }

    fun speak(text: String, lang: Lang, pitch: Float, rate: Float, volume: Float, buddyId: String) {
        val t = tts ?: return
        if (!ready) return
        current = text
        val loc = when (lang) {
            Lang.MR -> Locale("mr", "IN")
            Lang.HI -> Locale("hi", "IN")
            Lang.EN -> Locale("en", "IN")
        }
        var r = t.setLanguage(loc)
        if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Marathi voice data not installed -> Hindi voice reads Devanagari reasonably
            r = t.setLanguage(Locale("hi", "IN"))
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) t.setLanguage(Locale.US)
        }
        t.setPitch(pitch.coerceIn(0.5f, 2f))
        t.setSpeechRate(rate.coerceIn(0.5f, 2f))
        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f)) }
        t.speak(text, TextToSpeech.QUEUE_FLUSH, params, buddyId)
    }

    /** 0 closed (m b p), 1 slight, 2 wide open (a), 3 round (o u), 4 wide smile (e i) */
    private fun visemeOf(c: Char?): Int {
        if (c == null || c.isWhitespace() || c in ".,!?;:-\"'()") return 0
        return when (c.lowercaseChar()) {
            'm', 'b', 'p', 'म', 'ब', 'प' -> 0
            'a', 'अ', 'आ', 'ा' -> 2
            'o', 'u', 'ओ', 'उ', 'ऊ', 'ो', 'ु', 'ू', 'ौ' -> 3
            'e', 'i', 'ई', 'इ', 'ए', 'े', 'ि', 'ी', 'ै' -> 4
            else -> 1
        }
    }

    fun stop() { tts?.stop() }
    fun shutdown() { tts?.stop(); tts?.shutdown() }
}
