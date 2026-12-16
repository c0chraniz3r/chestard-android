package com.chestard.game

import android.os.Bundle
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private val vm by viewModels<GameViewModel>()
    private var foregrounded by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Mint, background = Night)) {
                Arcade(vm, foregrounded)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        foregrounded = true
    }

    override fun onPause() {
        foregrounded = false
        vm.suspendPlay()
        vm.audio.update(vm.options, 1, false)
        super.onPause()
    }
}

@Composable
fun Arcade(vm: GameViewModel, foregrounded: Boolean) {
    val view = LocalView.current
    val page = vm.page
    val level = vm.data.active?.level ?: 1
    val opt = vm.options
    val playing = page == Page.Play
    BackHandler(page !in listOf(Page.Menu, Page.Loading, Page.Error)) { vm.back() }
    LaunchedEffect(foregrounded, opt, level, page) {
        vm.audio.update(opt, level, foregrounded && page !in listOf(Page.Loading, Page.Error))
    }
    LaunchedEffect(playing, foregrounded) {
        if (playing && foregrounded) {
            var previous = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                vm.tick(((now - previous) / 1e6f).coerceIn(0f, 64f)) {
                    view.performHapticFeedback(
                        if (it) HapticFeedbackConstants.LONG_PRESS
                        else HapticFeedbackConstants.KEYBOARD_TAP
                    )
                }
                previous = now
            }
        }
    }
    // Children consume their own taps first. Keep the dedicated button for accessibility.
    val tapSurface = if (playing && vm.data.active?.mode in listOf(Mode.Classic, Mode.Lucky) &&
        vm.turn == null && !vm.choosing) {
        Modifier.pointerInput(vm) { detectTapGestures { vm.roll() } }
    } else Modifier
    Box(
        Modifier.fillMaxSize().background(if (opt.contrast) Color.Black else Night).then(tapSurface),
        contentAlignment = Alignment.Center,
    ) {
        if (!opt.contrast) Backdrop(level, page == Page.Menu, opt.reduced)
        Box(
            Modifier.safeDrawingPadding()
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            when (page) {
                Page.Play -> Play(vm)
                Page.Loading ->
                    Image(
                        painter = androidx.compose.ui.res.painterResource(R.drawable.mark),
                        contentDescription = "Chestard",
                        modifier = Modifier.align(Alignment.Center),
                    )
                else -> Screens(vm)
            }
        }
    }
}

@Composable
private fun Backdrop(level: Int, menu: Boolean, still: Boolean) {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(still) {
        if (!still) {
            val start = withFrameNanos { it }
            while (true) time = withFrameNanos { (it - start) / 1e9f }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Panel.copy(.65f), Night, Color(0xff10183d))))
        repeat(24 + level.coerceAtMost(10) * 5) { i ->
            val p =
                Offset(
                    size.width * ((i * 37) % 101) / 101f,
                    (size.height * ((i * 53) % 109) / 109f + time * (7 + i % 10)) % size.height,
                )
            if (menu && i % 5 == 0)
                drawCircle(
                    Gold.copy(.09f),
                    size.width * .09f,
                    p,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(5f),
                )
            else
                drawCircle(
                    if (level > 1 && i % 3 == 0) Gold.copy(.45f) else Mint.copy(.25f),
                    2f + i % 3,
                    p,
                )
        }
    }
}

@Composable
fun Label(
    value: String,
    size: Int = 16,
    color: Color = Color.White,
    modifier: Modifier = Modifier,
) {
    Text(
        value,
        modifier,
        color,
        size.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        lineHeight = (size * 1.18f).sp,
    )
}

@Composable
fun GameViewModel.Key(
    title: String,
    hot: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    action: () -> Unit,
) {
    val fill = if (hot) Gold else Panel
    Button(
        onClick = {
            audio.play(R.raw.tap)
            action()
        },
        enabled = enabled,
        shape = RoundedCornerShape(15.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        contentPadding = PaddingValues(horizontal = 5.dp, vertical = 7.dp),
        border =
            BorderStroke(
                1.dp,
                if (options.contrast) Color.White else if (hot) Gold else Color(0xff38568d),
            ),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = fill,
                disabledContainerColor = Panel.copy(.7f),
            ),
    ) {
        Label(title, if (hot) 19 else 15, if (hot && enabled) Night else Color.White)
    }
}

@Composable
private fun Play(vm: GameViewModel) =
    with(vm) {
        val run = data.active ?: last ?: return@with
        val opt = options
        val paint = remember { lettering() }
        val busy = turn != null
        val ending = phase == Phase.GAME_OVER
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Label("CHESTARD", 21, Gold, Modifier.weight(1f))
                Key("Ⅱ Pause", enabled = !ending, modifier = Modifier.width(92.dp)) {
                    page = Page.Pause
                }
                Key(if (opt.muted) "Unmute" else "Sound", modifier = Modifier.width(82.dp)) {
                    settings(opt.copy(muted = !opt.muted))
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf(
                        "SCORE" to run.score,
                        "BEST" to maxOf(data.best(run.mode), run.score),
                        "LEVEL" to run.level,
                        "LINES" to run.rows,
                    )
                    .forEach { (key, value) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Label(key, 12, Mint)
                            Label("$value", 20)
                        }
                    }
            }
            Canvas(
                Modifier.weight(1f).fillMaxWidth().semantics {
                    contentDescription =
                        "Checker counts by column, " +
                            run.heights
                                .mapIndexed { i, h ->
                                    "${i+1} has $h" + if (h >= 10) " danger" else ""
                                }
                                .joinToString()
                }
            ) {
                field(vm, run, paint)
            }
            Box(
                Modifier.fillMaxWidth().heightIn(min = 26.dp),
                contentAlignment = Alignment.Center,
            ) {
                Label(
                    notice.ifEmpty {
                        when {
                            choosing -> "Choose a column"
                            run.mode != Mode.Turbo && !busy -> "Tap anywhere to roll"
                            else -> "${run.mode}   •   ${run.rolls} rolls"
                        }
                    },
                    13,
                    Mint,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        .graphicsLayer {
                            if (!opt.reduced && notice.isNotEmpty())
                                translationY = 10f * (1 - age / 220f).coerceAtLeast(0f)
                        },
                )
            }
            Row(
                Modifier.fillMaxWidth().height(84.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val result = if (phase == Phase.ROLLING_DICE) run.face else turn?.face ?: run.face
                Canvas(
                    Modifier.size(80.dp).semantics {
                        contentDescription =
                            if (phase == Phase.ROLLING_DICE) "Rolling" else "Die $result"
                        liveRegion = LiveRegionMode.Polite
                    }
                ) {
                    val t = progress
                    val spin = phase == Phase.ROLLING_DICE && t < .8f && !opt.reduced
                    die(
                        if (spin) 1 + (t * 18).toInt() % 6
                        else if (phase == Phase.ROLLING_DICE) turn?.face ?: result else result,
                        opt.dice,
                        if (spin) 25 * sin(t * 30) else 0f,
                        phase == Phase.ROLLING_DICE && !spin,
                        neon = !opt.contrast,
                    )
                }
                if (run.mode == Mode.Turbo) {
                    Column(Modifier.weight(1f)) {
                        Label(if (busy) "TURBO" else "AUTO ROLL", 18, Gold)
                        LinearProgressIndicator(
                            progress = { if (busy) 1f else progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                } else
                    Key(
                        if (choosing) "CANCEL" else if (busy) "• • •" else "ROLL DIE",
                        true,
                        !busy,
                        Modifier.weight(1f).height(64.dp),
                    ) {
                        if (choosing) choosing = false else roll()
                    }
            }
            if (run.mode == Mode.Lucky) {
                if (choosing)
                    Row(Modifier.fillMaxWidth()) {
                        repeat(6) { c ->
                            Key(
                                "${c+1}",
                                enabled = run.heights[c] <= 9,
                                modifier =
                                    Modifier.weight(1f).semantics {
                                        contentDescription = "Stack three in column ${c+1}"
                                    },
                            ) {
                                roll(c)
                            }
                        }
                    }
                else
                    Key("Stack three  × ${run.charges}", enabled = !busy && run.charges > 0) {
                        choosing = true
                    }
            }
        }
    }
