package com.AncientPar.AztecBalls

import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.AncientPar.AztecBalls.launch.PolicySheetActivity

class MainActivity : ComponentActivity() {
    internal lateinit var store: SlotStore
    internal lateinit var state: SlotState
        private set
    internal var page = Page.MENU
        private set
    internal var rolling = false
        private set
    internal var autoPlay = false
        private set
    internal var turbo = false
        private set
    internal var notice: String? = null
        private set
    internal val visibleBalance: Long
        get() = if (rolling) state.balance - state.result.coins(state.lastBet) else state.balance
    internal var drawBoard: () -> List<Int> = { Slots.roll() }
    private lateinit var stage: SlotStage
    private val clock = Handler(Looper.getMainLooper())
    private var started = 0L
    private var skipClick = false
    private var active = false
    private var music: MediaPlayer? = null
    private lateinit var effects: SoundPool
    private var startEffect = 0
    private var winEffect = 0
    private val finishRoll = Runnable { settle() }
    private val repeatRoll = Runnable { if (active && autoPlay && page == Page.MACHINE) playTurn() }
    private val accelerate = Runnable {
        if (rolling && !turbo) {
            val progress = animationTime().toDouble() / reelStop(4)
            turbo = true
            started = SystemClock.uptimeMillis() - (progress * reelStop(4)).toLong()
            scheduleFinish()
            refresh()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = SlotStore(this)
        state = store.read()
        page = savedInstanceState?.getString("page")?.let { Page.valueOf(it) } ?: Page.MENU
        WindowCompat.setDecorFitsSystemWindows(window,false)
        val bars = WindowInsetsControllerCompat(window,window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        bars.hide(WindowInsetsCompat.Type.systemBars())
        volumeControlStream = AudioManager.STREAM_MUSIC
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        effects = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build()
        startEffect = effects.load(this,R.raw.reel_start,1)
        winEffect = effects.load(this,R.raw.reel_win,1)
        stage = SlotStage(this)
        setContentView(stage)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (page == Page.MENU) finish() else open(if(page == Page.COMBINATIONS) paytableOrigin else Page.MENU)
            }
        })
        paytableOrigin = savedInstanceState?.getString("tableOrigin")?.let { Page.valueOf(it) } ?: Page.MENU
    }

    private var paytableOrigin = Page.MENU

    internal fun command(id: String) {
        when(id) {
            "play" -> open(Page.MACHINE)
            "bonus" -> open(Page.BONUS)
            "combinations" -> { paytableOrigin = page; open(Page.COMBINATIONS) }
            "settings" -> open(Page.SETTINGS)
            "back" -> onBackPressedDispatcher.onBackPressed()
            "roll" -> if (skipClick) skipClick = false else playTurn()
            "auto" -> {
                autoPlay = !autoPlay
                clock.removeCallbacks(repeatRoll)
                if (autoPlay && !rolling) playTurn()
            }
            "plus", "minus" -> if (!rolling && !autoPlay) {
                notice = null
                save(state.changeBet(if(id=="plus") 1 else -1))
            }
            "claim" -> state.claim(Slots.localDay())?.let { if(save(it)) rewardFeedback() }
            "sound","music","vibration" -> {
                store.setEnabled(id,!store.enabled(id))
                when(id) {
                    "music" -> syncMusic()
                    "sound" -> effect(startEffect)
                    "vibration" -> tactile()
                }
            }
            "privacy" -> startActivity(Intent(this,PolicySheetActivity::class.java))
        }
        refresh()
    }

    private fun open(destination: Page) {
        stopMotion()
        notice = null
        page = destination
        refresh()
    }

    private fun save(newState: SlotState): Boolean {
        if (newState == state) return true
        if (!store.write(newState)) {
            autoPlay = false
            Toast.makeText(this,"Could not save progress. Please try again.",Toast.LENGTH_LONG).show()
            return false
        }
        state = newState
        return true
    }

    private fun refresh() {
        stage.painter.contentDescription = when(page) {
            Page.MENU -> "Aztec Slots. ${number(state.balance)} coins"
            Page.MACHINE -> "Temple Reels. Four lines. Bet ${state.bet}. ${state.bonusTurns} bonus turns. Balance ${state.balance}."
            Page.BONUS -> "Daily Bonus. Day ${state.rewardDay(Slots.localDay())}"
            Page.COMBINATIONS -> "Combinations and payouts for bet ${state.bet}"
            Page.SETTINGS -> "Settings"
        }
        stage.painter.invalidate()
    }

    internal fun beginHeldRoll() {
        skipClick = false
        if (!rolling) playTurn()
        if (rolling) clock.postDelayed(accelerate,320)
    }
    internal fun releaseHeldRoll() {
        clock.removeCallbacks(accelerate)
        skipClick = true
    }
    internal fun cancelHeldRoll() {
        clock.removeCallbacks(accelerate)
        skipClick = false
    }

    private fun playTurn() {
        if (page != Page.MACHINE || rolling || !active) return
        val next = state.play(drawBoard())
        if (next == null) {
            autoPlay = false
            notice = "Choose a lower bet or claim a bonus"
            refresh()
            return
        }
        if(!save(next)) return
        notice = null
        rolling = true
        turbo = false
        started = SystemClock.uptimeMillis()
        effect(startEffect)
        scheduleFinish()
        refresh()
    }

    internal fun animationTime(): Long = SystemClock.uptimeMillis() - started
    internal fun reelStop(column: Int): Long = if(turbo) 190L+column*65L else 620L+column*210L
    private fun scheduleFinish() {
        clock.removeCallbacks(finishRoll)
        clock.postDelayed(finishRoll,(reelStop(Slots.COLS-1)-animationTime()).coerceAtLeast(0L))
    }
    private fun settle() {
        rolling = false
        turbo = false
        if (state.result.lines.isNotEmpty() || state.result.bonusTurns>0) rewardFeedback()
        if (state.bonusTurns==0 && state.balance<state.bet) autoPlay = false
        if (autoPlay) clock.postDelayed(repeatRoll,600L)
        refresh()
    }
    private fun stopMotion() {
        clock.removeCallbacksAndMessages(null)
        rolling = false
        autoPlay = false
        turbo = false
        skipClick = false
    }
    private fun effect(id: Int) {
        if(active && store.enabled("sound")) effects.play(id,.55f,.55f,1,0,1f)
    }
    private fun tactile() {
        if(store.enabled("vibration")) stage.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    private fun rewardFeedback() {
        effect(winEffect)
        tactile()
    }
    private fun syncMusic() {
        if(active && store.enabled("music")) {
            if(music == null) music = MediaPlayer.create(this,R.raw.temple_music)?.apply {
                isLooping = true
                setVolume(.35f,.35f)
            }
            music?.start()
        } else if(music?.isPlaying == true) music?.pause()
    }

    override fun onResume() {
        super.onResume()
        active = true
        syncMusic()
        refresh()
    }
    override fun onPause() {
        active = false
        stopMotion()
        syncMusic()
        super.onPause()
    }
    override fun onSaveInstanceState(out: Bundle) {
        out.putString("page",page.name)
        out.putString("tableOrigin",paytableOrigin.name)
        super.onSaveInstanceState(out)
    }
    override fun onDestroy() {
        stopMotion()
        effects.release()
        music?.release()
        super.onDestroy()
    }
}

