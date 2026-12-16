package com.chestard.game

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

@Composable
private fun Header(text: String) {
    Label(text, 26, Gold, Modifier.padding(vertical = 9.dp))
}

@Composable
private fun Metric(key: String, value: Any) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(10.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(key, Modifier.weight(1f), color = Color.White)
        Label(value.toString(), 17, Mint)
    }
}

@Composable
fun Screens(vm: GameViewModel) =
    with(vm) {
        val p = data
        val run = p.active
        val opt = options
        key(page) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                when (page) {
                    Page.Menu -> {
                        Canvas(Modifier.size(84.dp)) {
                            disc(
                                center - androidx.compose.ui.geometry.Offset(size.width * .18f, 0f),
                                size.width * .4f,
                                opt.checker,
                            )
                            inset(size.width * .34f, size.height * .23f, 0f, 0f) {
                                die(5, opt.dice, 14f)
                            }
                        }
                        Text(
                            "CHESTARD",
                            color = Gold,
                            fontSize = 42.sp,
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.sp,
                            style =
                                LocalTextStyle.current.copy(
                                    shadow =
                                        Shadow(
                                            Color(0xffab4f16),
                                            androidx.compose.ui.geometry.Offset(0f, 7f),
                                            1f,
                                        )
                                ),
                        )
                        Label(
                            "Roll. Drop. Clear. Survive.",
                            15,
                            Mint,
                            Modifier.padding(bottom = 10.dp),
                        )
                        Key(if (run == null) "PLAY" else "RESUME • ${run.mode}", true) {
                            if (run == null) start(Mode.Classic) else page = Page.Play
                        }
                        Key("Game Modes") { page = Page.Modes }
                        Key("High Scores") { page = Page.Scores }
                        Key("Statistics") { page = Page.Stats }
                        Key("Customization") { page = Page.Customize }
                        Key("Settings") {
                            fromPause = false
                            page = Page.Settings
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Key("How to Play", modifier = Modifier.weight(1f)) { page = Page.Help }
                            Key("About", modifier = Modifier.weight(1f)) { page = Page.About }
                        }
                    }
                    Page.Modes -> {
                        Header("GAME MODES")
                        var choice by remember { mutableStateOf<Mode?>(null) }
                        if (choice != null) {
                            Label(
                                "Starting $choice ends your saved game. Keep its score and continue?"
                            )
                            Key("Start $choice", true) { start(choice!!) }
                            Key("Cancel") { choice = null }
                        } else
                            Mode.entries.forEach { mode ->
                                val detail =
                                    when (mode) {
                                        Mode.Classic ->
                                            "One die, one checker. Roll at your own pace."
                                        Mode.Turbo -> "Automatic rolls speed up every level."
                                        Mode.Lucky ->
                                            "Earn a stack of three every 12 rolls. Choose a column to use it."
                                    }
                                Label(detail, 15)
                                Key(mode.name, mode == Mode.Classic) {
                                    if (run == null) start(mode) else choice = mode
                                }
                            }
                    }
                    Page.Scores -> {
                        Header("HIGH SCORES")
                        Mode.entries.forEach { mode ->
                            Label(mode.name, 19, Mint)
                            val table = p.scores[mode.ordinal]
                            if (table.isEmpty()) Label("No scores yet", 14)
                            table.forEachIndexed { i, n -> Metric("#${i+1}", n) }
                        }
                    }
                    Page.Stats -> {
                        Header("STATISTICS")
                        Metric("Games started", p.games)
                        Metric("Games finished", p.finished)
                        Metric("Total rolls", p.faces.sum())
                        Metric("Checkers placed", p.placed)
                        Metric("Rows cleared", p.rows)
                        Metric("Highest level", p.level)
                        Metric("Longest run in rolls", p.streak)
                        Metric("Largest combo", p.combo)
                        Header("DICE ROLLS")
                        p.faces.forEachIndexed { i, n ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Label("${i+1}  ")
                                Box(Modifier.weight(1f).height(16.dp).background(Panel)) {
                                    Box(
                                        Modifier.fillMaxHeight()
                                            .fillMaxWidth(n.toFloat() / maxOf(1, p.faces.max()))
                                            .background(Mint)
                                    )
                                }
                                Label("  $n")
                            }
                        }
                        Header("ACHIEVEMENTS")
                        feats.forEach { (title, description) ->
                            Metric("$title\n$description", if (title in p.awards) "✓" else "—")
                        }
                    }
                    Page.Customize -> {
                        Header("CUSTOMIZATION")
                        Label("${p.rows} lifetime rows • keep clearing to unlock styles", 15, Mint)
                        styles.forEachIndexed { group, list ->
                            Header(listOf("CHECKERS", "DICE", "BOARDS")[group])
                            val selected = listOf(opt.checker, opt.dice, opt.theme)[group]
                            list.forEachIndexed { i, name ->
                                val goal = required(group, i)
                                val suffix = if (p.rows < goal) " • $goal rows" else ""
                                Key(name + suffix, selected == i, p.rows >= goal) {
                                    settings(
                                        when (group) {
                                            0 -> opt.copy(checker = i)
                                            1 -> opt.copy(dice = i)
                                            else -> opt.copy(theme = i)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Page.Settings -> {
                        Header("SETTINGS")
                        Key("Mute all • ${if(opt.muted) "On" else "Off"}") {
                            settings(opt.copy(muted = !opt.muted))
                        }
                        Label("Music  ${(opt.music*100).toInt()}%")
                        Slider(
                            opt.music,
                            { settings(opt.copy(music = it)) },
                            Modifier.semantics { contentDescription = "Music volume" },
                        )
                        Label("Effects  ${(opt.effects*100).toInt()}%")
                        Slider(
                            opt.effects,
                            { settings(opt.copy(effects = it)) },
                            Modifier.semantics { contentDescription = "Effects volume" },
                            onValueChangeFinished = { audio.play(R.raw.tap) },
                        )
                        Key("Haptics • ${if(opt.haptics) "On" else "Off"}") {
                            settings(opt.copy(haptics = !opt.haptics))
                        }
                        Key("Reduced motion • ${if(opt.reduced) "On" else "Off"}") {
                            settings(opt.copy(reduced = !opt.reduced))
                        }
                        Key("High contrast • ${if(opt.contrast) "On" else "Off"}") {
                            settings(opt.copy(contrast = !opt.contrast))
                        }
                        Label(
                            "High contrast uses gold checkers and a dark blue board. Warnings also use ! marks.",
                            14,
                        )
                    }
                    Page.Help -> {
                        Header("HOW TO PLAY")
                        listOf(
                                "Tap anywhere to roll in Classic and Lucky. A checker falls into the matching column. In Classic every face is equally likely and you cannot steer the drop.",
                                "Fill all six spaces on the bottom row to clear it. Everything above moves down one space.",
                                "Look for ! at ten checkers. At eleven the rim pulses. Twelve after clears ends your run.",
                                "Each checker earns 10. Clear one row for 100, two together for 300 or three for 600. Every ten rows adds a level.",
                                "Turbo starts three seconds after the last turn. Pause to take a break.",
                                "In Lucky, roll 12 times to earn a stack. Tap Stack three and choose a column with room. Save it for an empty column when all five others have at least three checkers for a triple clear.",
                            )
                            .forEach {
                                Text(
                                    it,
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    modifier = Modifier.padding(vertical = 6.dp),
                                )
                            }
                    }
                    Page.About -> {
                        Header("CHESTARD")
                        Label("Version 1.1  •  Offline arcade", 16, Mint)
                        Text(
                            "Original Canvas art and synthesized music and effects. No ads, accounts or purchases. Scores and games stay on this device.",
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Page.Pause -> {
                        Header("PAUSED")
                        Key("Resume", true) { page = Page.Play }
                        Key("Restart") { page = Page.Restart }
                        Key("Settings") {
                            fromPause = true
                            page = Page.Settings
                        }
                        Key("Main Menu") { page = Page.Leave }
                    }
                    Page.Leave,
                    Page.Restart -> {
                        Header("END THIS RUN?")
                        Label("Your score will be saved. You won’t be able to resume this game.")
                        Key(if (page == Page.Restart) "Restart" else "End & exit") {
                            if (page == Page.Restart) start(requireNotNull(run).mode) else leave()
                        }
                        Key("Cancel", true) { page = Page.Pause }
                    }
                    Page.Over -> {
                        val end = requireNotNull(last)
                        Label(
                            "GAME OVER",
                            32,
                            Gold,
                            Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                        )
                        if (record) Label("★ NEW HIGH SCORE ★", 19, Mint)
                        if (notice.isNotEmpty()) Label(notice, 14)
                        Metric("${end.mode} score", end.score)
                        Metric("Personal best", p.best(end.mode))
                        Metric("Rolls", end.rolls)
                        Metric("Checkers placed", end.placed)
                        Metric("Rows cleared", end.rows)
                        Metric("Longest combo", end.combo)
                        Metric("Highest level", end.level)
                        Key("Play Again", true) { start(end.mode) }
                        Key("Main Menu") { page = Page.Menu }
                    }
                    Page.Error ->
                        Label(
                            "Could not access the local save. Check device storage and reopen Chestard."
                        )
                    else -> Unit
                }
                if (
                    page in
                        listOf(
                            Page.Settings,
                            Page.Scores,
                            Page.Stats,
                            Page.Customize,
                            Page.Help,
                            Page.About,
                            Page.Modes,
                        )
                )
                    Key("Back") { back() }
            }
        }
    }
