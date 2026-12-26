package com.swe401.readymy.ui.common
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.annotation.RawRes
import com.swe401.readymy.R
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.domain.effectsAllowed
import com.swe401.readymy.domain.musicAllowed

/**
 * Short sound effects and the quiz music (Pixabay, free licence; trimmed so each sound starts on its first
 * sample). Effects are loaded once into a SoundPool, so they start with the frame that triggers them.
 */
object Sounds {
    enum class Effect(@RawRes val res: Int) {
        LEVEL_UP(R.raw.sfx_level_up), GAUGE(R.raw.sfx_gauge), PACK(R.raw.sfx_pack), TIME_UP(R.raw.sfx_time_up),
        CORRECT(R.raw.sfx_correct), WRONG(R.raw.sfx_wrong)
    }

    internal val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private var pool: SoundPool? = null
    private val ids = mutableMapOf<Effect, Int>()

    /** Loads the effects (once per process); BaseActivity calls it, so they are ready before any screen needs one. */
    fun load(ctx: Context) {
        if (pool != null) return
        val app = ctx.applicationContext
        pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build().also { p ->
            Effect.entries.forEach { ids[it] = p.load(app, it.res, 1) }
        }
    }

    fun play(ctx: Context, effect: Effect) {
        if (!effectsAllowed(Store(ctx).soundOn, ctx.phoneSilent())) return
        ids[effect]?.let { pool?.play(it, 1f, 1f, 1, 0, 1f) }
    }
}

private fun Context.phoneSilent(): Boolean =
    (getSystemService(Context.AUDIO_SERVICE) as AudioManager).ringerMode != AudioManager.RINGER_MODE_NORMAL

/**
 * The quiz's looping music, quiet under the effects. Call [update] whenever the quiz shows or hides its question:
 * the rules (switch, silent or vibrate, TalkBack, other music) are checked again every time, and the music
 * pauses whenever another app takes the audio focus.
 */
class QuizMusic(private val ctx: Context) {
    private val audio = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var player: MediaPlayer? = null
    private var wanted = false
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(Sounds.attributes)
        .setOnAudioFocusChangeListener { change -> if (change == AudioManager.AUDIOFOCUS_GAIN) update(wanted) else player?.pause() }
        .build()

    fun update(wanted: Boolean) {
        this.wanted = wanted
        val playing = player?.isPlaying == true
        val otherMusic = !playing && audio.isMusicActive // our own paused player does not count
        val ok = wanted && musicAllowed(Store(ctx).soundOn, ctx.phoneSilent(), ctx.talkBackOn(), otherMusic)
        if (!ok) {
            player?.pause()
            audio.abandonAudioFocusRequest(focus)
            return
        }
        if (playing || audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        val p = player ?: MediaPlayer.create(ctx, R.raw.bgm_quiz, Sounds.attributes, audio.generateAudioSessionId())
            ?.apply { isLooping = true; setVolume(VOLUME, VOLUME) }?.also { player = it } ?: return
        p.start()
    }

    fun release() {
        player?.release()
        player = null
        audio.abandonAudioFocusRequest(focus)
    }

    private companion object {
        const val VOLUME = 0.35f
    }
}
