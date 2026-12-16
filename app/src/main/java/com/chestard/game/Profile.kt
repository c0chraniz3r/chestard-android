package com.chestard.game

import com.google.gson.Gson

data class Options(
    val muted: Boolean = false,
    val haptics: Boolean = true,
    val music: Float = .3f,
    val effects: Float = .7f,
    val reduced: Boolean = false,
    val contrast: Boolean = false,
    val checker: Int = 0,
    val dice: Int = 0,
    val theme: Int = 0,
)

val styles =
    listOf(
        listOf(
            "Classic Gold",
            "Ruby Red",
            "Emerald Green",
            "Sapphire Blue",
            "Neon",
            "Pixel Art",
            "Metallic Chrome",
            "Rainbow",
            "Retro Wooden",
            "Arcade Token",
        ),
        listOf(
            "Classic White",
            "Black and Gold",
            "Transparent Neon",
            "Wooden Dice",
            "Pixel Dice",
            "Marble Dice",
            "Rainbow Dice",
        ),
        listOf(
            "Classic Arcade",
            "Neon Nights",
            "Retro Handheld",
            "Space Station",
            "Wooden Tabletop",
            "Cyberpunk",
            "Monochrome",
            "Ocean Depths",
        ),
    )

fun required(group: Int, index: Int) = if (index == 0) 0 else (index - 1) * 6 + group * 2 + 1

val feats =
    linkedMapOf(
        "First Roll" to "Roll once",
        "Clean Sweep" to "Clear a row",
        "Double Trouble" to "Clear two rows in one Lucky stack",
        "Triple Threat" to "Clear three rows in one Lucky stack",
        "Chestard Champion" to "Score 10,000 in one run",
        "Living on the Edge" to "Survive with 11 in a column",
        "High Roller" to "Roll 1,000 times",
        "Dedicated Player" to "Finish 100 games",
        "Six Appeal" to "Roll six sixes in a row",
        "Against All Odds" to "Clear 50 rows in one run",
    )

data class Profile(
    val active: GameState? = null,
    val options: Options = Options(),
    val scores: List<List<Int>> = List(3) { emptyList() },
    val faces: List<Int> = List(6) { 0 },
    val games: Int = 0,
    val finished: Int = 0,
    val placed: Int = 0,
    val rows: Int = 0,
    val level: Int = 1,
    val streak: Int = 0,
    val combo: Int = 0,
    val sixes: Int = 0,
    val awards: Set<String> = emptySet(),
) {
    fun best(mode: Mode) = scores[mode.ordinal].firstOrNull() ?: 0

    fun begin(mode: Mode): Profile =
        archive().copy(active = GameState(mode), games = games + 1, sixes = 0)

    fun archive(): Profile {
        val run = active ?: return this
        val tables = scores.toMutableList()
        if (run.score > 0)
            tables[run.mode.ordinal] =
                (tables[run.mode.ordinal] + run.score).sortedDescending().take(10)
        return copy(active = null, scores = tables)
    }

    fun commit(turn: GameEngine): Profile {
        require(active == turn.before)
        val run = turn.result()
        val counts = faces.toMutableList()
        val rolled = turn.count == 1
        if (rolled) counts[run.face - 1]++
        val consecutive =
            when {
                !rolled -> sixes
                run.face == 6 -> sixes + 1
                else -> 0
            }
        val completed = finished + if (run.over) 1 else 0
        val earned =
            listOf(
                counts.sum() > 0,
                run.rows > 0,
                turn.cleared == 2,
                turn.cleared == 3,
                run.score >= 10000,
                !run.over && 11 in run.heights,
                counts.sum() >= 1000,
                completed >= 100,
                consecutive >= 6,
                run.rows >= 50,
            )
        val next =
            copy(
                active = run,
                faces = counts,
                sixes = consecutive,
                finished = completed,
                placed = placed + turn.count,
                rows = rows + turn.cleared,
                combo = maxOf(combo, run.combo),
                level = maxOf(level, run.level),
                streak = maxOf(streak, run.rolls),
                awards = awards + feats.keys.filterIndexed { i, _ -> earned[i] },
            )
        return if (run.over) next.archive() else next
    }
}

object Snapshot {
    private val gson = Gson()

    fun encode(profile: Profile): String = gson.toJson(profile)

    fun decode(raw: String): Profile = gson.fromJson(raw, Profile::class.java)
}
