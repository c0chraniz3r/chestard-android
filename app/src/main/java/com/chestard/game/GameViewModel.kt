package com.chestard.game

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

enum class Page {
    Loading,
    Menu,
    Modes,
    Scores,
    Stats,
    Customize,
    Settings,
    Help,
    About,
    Play,
    Pause,
    Restart,
    Leave,
    Over,
    Error,
}

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = GameRepository(app)
    private val saves = Channel<Profile>(Channel.CONFLATED)
    val audio = ArcadeAudio(app)
    var data by mutableStateOf(Profile())
        private set

    var page by mutableStateOf(Page.Loading)
    var turn by mutableStateOf<GameEngine?>(null)
        private set

    var phase by mutableStateOf(Phase.WAITING_FOR_ROLL)
        private set

    var progress by mutableFloatStateOf(0f)
        private set

    var last by mutableStateOf<GameState?>(null)
    var record by mutableStateOf(false)
    var notice by mutableStateOf("")
    var gain by mutableIntStateOf(0)
    var age by mutableFloatStateOf(0f)
    var choosing by mutableStateOf(false)
    private var elapsed = 0f
    private var noticeTime = 0f
    val options
        get() = data.options

    init {
        viewModelScope.launch {
            try {
                data = repository.read()
                page = Page.Menu
                for (profile in saves) repository.write(profile)
            } catch (_: IOException) {
                page = Page.Error
            }
        }
    }

    private fun save(next: Profile) {
        data = next
        saves.trySend(next)
    }

    fun settings(next: Options) = save(data.copy(options = next))

    fun start(mode: Mode) {
        save(data.begin(mode))
        reset()
        page = Page.Play
    }

    private fun reset() {
        turn = null
        elapsed = 0f
        phase = Phase.WAITING_FOR_ROLL
        gain = 0
        notice = ""
        choosing = false
    }

    fun leave() {
        save(data.archive())
        reset()
        page = Page.Menu
    }

    fun suspendPlay() {
        if (page == Page.Play && phase != Phase.GAME_OVER) page = Page.Pause
    }

    fun back() {
        page =
            when (page) {
                Page.Play ->
                    if (phase == Phase.GAME_OVER) Page.Play
                    else if (choosing) {
                        choosing = false
                        Page.Play
                    } else Page.Pause
                Page.Pause -> Page.Play
                Page.Restart,
                Page.Leave -> Page.Pause
                Page.Settings -> if (fromPause) Page.Pause else Page.Menu
                else -> Page.Menu
            }
    }

    var fromPause = false

    fun roll(stack: Int? = null) {
        val run = data.active ?: return
        if (turn != null || page != Page.Play) return
        val engine = GameEngine(run)
        if (!engine.start(stack)) return
        choosing = false
        turn = engine
        enterPhase(engine.phase)
        audio.play(if (stack == null) R.raw.roll else R.raw.fall)
    }

    private fun enterPhase(next: Phase) {
        phase = next
        progress = 0f
        elapsed = 0f
    }

    // Advance only on visible, unpaused frames. Never catch up after backgrounding.
    fun tick(ms: Float, impact: (Boolean) -> Unit) {
        if (page != Page.Play) return
        age += ms
        noticeTime -= ms
        if (noticeTime <= 0) notice = ""
        val run = data.active ?: last ?: return
        elapsed += ms
        val engine = turn
        if (engine == null) {
            if (run.mode == Mode.Turbo) {
                progress = (elapsed / run.interval).coerceAtMost(1f)
                if (elapsed >= run.interval) roll()
            }
            return
        }
        val duration =
            when (phase) {
                Phase.ROLLING_DICE -> 520
                Phase.DROPPING_CHECKER -> 460 - run.heights[engine.face - 1] * 19
                Phase.CLEARING_ROWS -> 370
                Phase.GAME_OVER -> 950
                else -> 0
            }
        progress =
            (elapsed / (if (options.reduced) 100 else duration.coerceAtLeast(1))).coerceAtMost(1f)
        if (duration > 0 && progress < 1f) return
        if (phase == Phase.GAME_OVER) {
            if (record) audio.play(R.raw.record)
            page = Page.Over
            turn = null
            return
        }
        if (phase == Phase.DROPPING_CHECKER) {
            audio.play(R.raw.land)
            if (options.haptics) impact(false)
        }
        engine.advance()
        enterPhase(engine.phase)
        when (phase) {
            Phase.DROPPING_CHECKER -> audio.play(R.raw.fall)
            Phase.CLEARING_ROWS -> {
                audio.play(if (engine.cleared == 0) R.raw.line else R.raw.combo)
                if (options.haptics) impact(true)
            }
            else -> Unit
        }
        if (!engine.done) return
        val end = engine.result()
        val next = data.commit(engine)
        val awards = next.awards - data.awards
        val unlocked =
            styles.flatMapIndexed { group, list ->
                list.filterIndexed { i, _ -> required(group, i) in (data.rows + 1)..next.rows }
            }
        notice =
            buildList {
                    if (end.level > run.level) add("LEVEL ${end.level}")
                    if (engine.cleared > 0) add("${engine.cleared} ROWS CLEARED")
                    if (end.charges > run.charges) add("STACK +1")
                    addAll(awards)
                    addAll(unlocked.map { "Unlocked $it" })
                }
                .joinToString("  •  ")
        noticeTime = 2400f
        gain = end.score - run.score
        age = 0f
        record = end.score > data.best(end.mode)
        last = end
        save(next)
        if (!end.over) turn = null
        if (awards.isNotEmpty()) audio.play(R.raw.award)
        if (end.level > run.level) audio.play(R.raw.level)
        if (end.over) audio.play(R.raw.lost)
    }

    override fun onCleared() = audio.close()
}
