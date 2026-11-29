package com.salat.nabi

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Spoken reminder: either the phone's Arabic text-to-speech reads a short salat,
 * or a short audio file chosen by the user is played. Follows the notification volume.
 */
object VoicePlayer {

    private val attrs = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    /** Plays the voice reminder; [finished] is called when playback ends or fails. */
    fun play(context: Context, text: String, finished: () -> Unit) {
        val app = context.applicationContext
        val uri = Prefs.voiceUri(app)
        if (Prefs.voiceMode(app) == Prefs.VOICE_FILE && uri != null) {
            if (playFile(app, Uri.parse(uri), finished)) return
        }
        speak(app, text, Prefs.voiceRepeat(app), finished)
    }

    /** Speaks [text] with the phone's TTS. [onUnavailable] fires if no Arabic voice is installed. */
    fun speak(context: Context, text: String, repeat: Int, finished: () -> Unit, onUnavailable: (() -> Unit)? = null) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(context.applicationContext) { status ->
            val engine = tts
            if (status != TextToSpeech.SUCCESS || engine == null) {
                onUnavailable?.invoke()
                finished()
                return@TextToSpeech
            }
            val result = engine.setLanguage(Locale("ar"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.shutdown()
                onUnavailable?.invoke()
                finished()
                return@TextToSpeech
            }
            engine.setAudioAttributes(attrs)
            val last = "salat_${repeat - 1}"
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == last) {
                        engine.shutdown()
                        finished()
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    engine.shutdown()
                    finished()
                }
            })
            for (i in 0 until repeat) {
                engine.speak(
                    text,
                    if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                    null,
                    "salat_$i"
                )
            }
        }
    }

    private fun playFile(context: Context, uri: Uri, finished: () -> Unit): Boolean {
        return try {
            val player = MediaPlayer()
            player.setAudioAttributes(attrs)
            player.setDataSource(context, uri)
            player.setOnPreparedListener { it.start() }
            player.setOnCompletionListener {
                it.release()
                finished()
            }
            player.setOnErrorListener { mp, _, _ ->
                mp.release()
                finished()
                true
            }
            player.prepareAsync()
            true
        } catch (_: Exception) {
            false
        }
    }
}
