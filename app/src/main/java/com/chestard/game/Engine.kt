package com.chestard.game

import kotlin.random.Random

enum class Mode {
    Classic,
    Turbo,
    Lucky,
}

enum class Phase {
    WAITING_FOR_ROLL,
    ROLLING_DICE,
    DROPPING_CHECKER,
    CHECKING_ROWS,
    CLEARING_ROWS,
    CHECKING_GAME_OVER,
    GAME_OVER,
}

// Row zero is the floor. Snapshots store only heights because gravity forbids holes.
class GameBoard(heights: List<Int> = List(6) { 0 }) {
    init {
        require(heights.size == 6 && heights.all { it in 0..12 })
    }

    private val cells = Array(12) { r -> BooleanArray(6) { heights[it] > r } }

    operator fun get(row: Int, column: Int) = cells[row][column]

    fun height(column: Int) = cells.count { it[column] }

    fun snapshot() = List(6, ::height)

    fun drop(column: Int) {
        require(column in 0..5)
        val row = height(column)
        require(row < 12)
        cells[row][column] = true
    }

    fun full() = cells.first().all { it }

    fun clear() {
        check(full())
        for (r in 0..10) cells[r + 1].copyInto(cells[r])
        cells.last().fill(false)
    }
}

data class GameState(
    val mode: Mode = Mode.Classic,
    val heights: List<Int> = List(6) { 0 },
    val face: Int = 1,
    val rolls: Int = 0,
    val placed: Int = 0,
    val rows: Int = 0,
    val score: Int = 0,
    val combo: Int = 0,
    val charges: Int = 0,
) {
    val level
        get() = 1 + rows / 10

    val over
        get() = 12 in heights

    val interval
        get() = maxOf(650L, 3000L - 200L * (level - 1))
}

fun bonus(rows: Int) = 50 * rows * (rows + 1)

class GameEngine(val before: GameState, private val die: () -> Int = { Random.nextInt(1, 7) }) {
    val board = GameBoard(before.heights)
    var phase = if (before.over) Phase.GAME_OVER else Phase.WAITING_FOR_ROLL
        private set

    var face = before.face
        private set

    var count = 1
        private set

    var cleared = 0
        private set

    private var started = false

    // One engine per transaction. A Lucky stack spends a charge instead of rolling.
    fun start(stack: Int? = null): Boolean {
        if (started || before.over) return false
        if (stack != null) {
            if (
                before.mode != Mode.Lucky ||
                    before.charges <= 0 ||
                    stack !in 0..5 ||
                    before.heights[stack] > 9
            )
                return false
            face = stack + 1
            count = 3
            phase = Phase.DROPPING_CHECKER
        } else {
            face = die().also { require(it in 1..6) }
            phase = Phase.ROLLING_DICE
        }
        started = true
        return true
    }

    fun advance() {
        phase =
            when (phase) {
                Phase.ROLLING_DICE -> Phase.DROPPING_CHECKER
                Phase.DROPPING_CHECKER -> {
                    repeat(count) { board.drop(face - 1) }
                    Phase.CHECKING_ROWS
                }
                Phase.CHECKING_ROWS ->
                    if (board.full()) Phase.CLEARING_ROWS else Phase.CHECKING_GAME_OVER
                Phase.CLEARING_ROWS -> {
                    board.clear()
                    cleared++
                    Phase.CHECKING_ROWS
                }
                Phase.CHECKING_GAME_OVER ->
                    if (12 in board.snapshot()) Phase.GAME_OVER else Phase.WAITING_FOR_ROLL
                else -> return
            }
    }

    val done
        get() = started && phase in listOf(Phase.GAME_OVER, Phase.WAITING_FOR_ROLL)

    fun result(): GameState {
        check(done)
        val rolls = before.rolls + if (count == 1) 1 else 0
        val charges =
            when {
                count == 3 -> before.charges - 1
                before.mode == Mode.Lucky && rolls % 12 == 0 -> before.charges + 1
                else -> before.charges
            }
        return before.copy(
            heights = board.snapshot(),
            face = face,
            rolls = rolls,
            placed = before.placed + count,
            rows = before.rows + cleared,
            score = before.score + count * 10 + bonus(cleared),
            combo = maxOf(before.combo, cleared),
            charges = charges,
        )
    }
}
