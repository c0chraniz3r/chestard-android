package com.chestard.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*

val Night = Color(0xff080e23)
val Gold = Color(0xffffd443)
val Mint = Color(0xff56f5dc)
val Panel = Color(0xff182951)
private val rims = listOf(Mint, Color(0xffff77cd), Gold, Color(0xff96ee71))
private val boards =
    listOf(
            0xff226afa,
            0xff6527db,
            0xff69884b,
            0xff526a96,
            0xff925939,
            0xffbd2369,
            0xff646674,
            0xff027c94,
        )
        .map { Color(it) }
private val discs =
    listOf(
        Gold,
        Color(0xffff5165),
        Color(0xff31dc91),
        Color(0xff74ccff),
        Mint,
        Gold,
        Color.LightGray,
        Gold,
        Color(0xffdc9351),
        Gold,
    )
private val pips =
    listOf(
        listOf(4),
        listOf(0, 8),
        listOf(0, 4, 8),
        listOf(0, 2, 6, 8),
        listOf(0, 2, 4, 6, 8),
        listOf(0, 2, 3, 5, 6, 8),
    )

fun DrawScope.disc(at: Offset, r: Float, style: Int) {
    val color = discs[style]
    val light = lerp(color, Color.White, .54f)
    val dark = lerp(color, Night, .44f)
    if (style == 5) {
        drawRect(dark, at - Offset(.8f * r, .75f * r), Size(1.6f * r, 1.6f * r))
        drawRect(color, at - Offset(r, .51f * r), Size(2 * r, r))
        drawRect(color, at - Offset(.55f * r, .95f * r), Size(1.1f * r, 1.66f * r))
        drawRect(light, at - Offset(.55f * r, .55f * r), Size(.45f * r, .3f * r))
        return
    }
    val fill =
        when (style) {
            7 -> listOf(Color.Red, Gold, Mint, Color.Cyan, Color.Magenta)
            6 -> listOf(Color.White, Color.Gray, Color.White, Color.DarkGray)
            8 -> listOf(color, dark, color, dark, color)
            else -> listOf(light, color, color, dark)
        }
    drawCircle(dark, r, at)
    drawCircle(
        Brush.verticalGradient(fill, at.y - r, at.y + r),
        r * .94f,
        at - Offset(0f, r * .07f),
    )
    drawCircle(if (style == 4) Night else dark.copy(.35f), r * .67f, at)
    drawCircle(light, r * .7f, at, style = Stroke(r * .07f))
    if (style == 9 || style == 4)
        rotate(45f, at) {
            drawRect(light, at - Offset(r * .32f, r * .32f), Size(.64f * r, .64f * r))
        }
}

// Layered strokes keep the neon edges compatible with API 26 without a blur filter.
private fun DrawScope.halo(brush: Brush, at: Offset, dimensions: Size, corners: CornerRadius, width: Float) {
    for (i in 8 downTo 1) {
        drawRoundRect(brush, at, dimensions, corners,
            alpha = .035f + .18f / i, style = Stroke(width * i / 8))
    }
}

fun DrawScope.die(face: Int, style: Int, angle: Float = 0f, glow: Boolean = false, neon: Boolean = true) {
    val d = size.minDimension * .74f
    val origin = center - Offset(d / 2, d / 2)
    val square = Size(d, d)
    val curve = CornerRadius(if (style == 4) 0f else d * .2f)
    val ink =
        when (style) {
            1 -> Gold
            2 -> Mint
            else -> Night
        }
    val colors =
        when (style) {
            1 -> listOf(Panel, Color.Black)
            2 -> listOf(Mint.copy(.4f), Panel.copy(.55f))
            3 -> listOf(Gold, Color(0xffce803c), Gold, Color(0xffad621c))
            5 -> listOf(Color.White, Color.LightGray, Color.White, Color.Gray, Color.White)
            6 -> listOf(Color(0xffff98bd), Gold, Mint, Color.Cyan)
            else -> listOf(Color.White, Color(0xffdae6ff))
        }
    if (glow) drawCircle(Brush.radialGradient(listOf(Mint, Color.Transparent)), d * .71f)
    rotate(angle) {
        if (neon) halo(SolidColor(Mint), origin, square, curve, d * if (glow) .55f else .34f)
        drawRoundRect(Color(0xff778ac4), origin + Offset(0f, d * .08f), square, curve)
        drawRoundRect(Brush.linearGradient(colors), origin, square, curve)
        if (style in 1..2) drawRoundRect(ink, origin, square, curve, style = Stroke(d * .04f))
        pips[face - 1].forEach {
            val p = center + Offset(it % 3 - 1f, it / 3 - 1f) * (.26f * d)
            if (style == 4)
                drawRect(ink, p - Offset(.085f * d, .085f * d), Size(.17f * d, .17f * d))
            else drawCircle(ink, .086f * d, p)
        }
    }
}

fun DrawScope.field(vm: GameViewModel, run: GameState, paint: Paint) {
    val opt = vm.options
    val turn = vm.turn
    val phase = vm.phase
    val t = vm.progress
    val cell = min(size.width / 6.45f, size.height / 13.35f)
    val x = center.x - 3 * cell
    val y = center.y - 5.55f * cell
    val rim = if (opt.contrast) Color.White else rims[(run.level - 1) % 4]
    val blue = if (opt.contrast) Color(0xff244b99) else boards[opt.theme]
    val top = Offset(x - cell * .15f, y - cell * .15f)
    val box = Size(6.3f * cell, 12.3f * cell)
    val curve = CornerRadius(cell * .35f)
    drawRoundRect(Brush.verticalGradient(listOf(blue, lerp(blue, Night, .48f))), top, box, curve)
    val edge = if (opt.contrast) SolidColor(rim) else Brush.linearGradient(
        listOf(rim, Color(0xff65cfff), Color(0xff996aff), Color(0xffff67de)), top,
        top + Offset(box.width, box.height)
    )
    if (!opt.contrast) halo(edge, top, box, curve, cell * .74f)
    drawRoundRect(edge, top, box, curve, style = Stroke(cell * .085f))
    drawRoundRect(Color.White.copy(.85f), top, box, curve, style = Stroke(cell * .026f))
    fun label(s: String, px: Float, py: Float, color: Color, scale: Float) {
        paint.color = color.toArgb()
        paint.textSize = cell * scale
        drawContext.canvas.nativeCanvas.drawText(s, px, py, paint)
    }
    val clearing = phase == Phase.CLEARING_ROWS
    for (c in 0..5) {
        val h = turn?.board?.height(c) ?: run.heights[c]
        val cx = x + (c + .5f) * cell
        val selected = turn?.face == c + 1 && (phase != Phase.ROLLING_DICE || t > .8f)
        val pulse = if (opt.reduced) 1f else .78f + .22f * sin(vm.age / 180f)
        val warn =
            when {
                h >= 11 -> Color(0xffff5368).copy(if (h == 12) 1f else pulse)
                h == 10 -> Gold
                selected -> rim
                else -> Color.White
            }
        label("${c+1}" + if (h >= 10) "!" else "", cx, y - cell * .36f, warn, .56f)
        if (selected || h == 12)
            drawRoundRect(
                warn.copy(if (h == 12) .68f else .23f),
                Offset(cx - cell * .5f, y),
                Size(cell, cell * 12),
                CornerRadius(cell * .22f),
            )
        if (h >= 10)
            drawLine(warn, Offset(cx - .43f * cell, y), Offset(cx + .43f * cell, y), .12f * cell)
        for (row in 0..11) {
            val p = Offset(cx, y + (11.5f - row) * cell)
            drawCircle(blue.copy(.85f), cell * .435f, p + Offset(0f, .045f * cell))
            drawCircle(if (opt.contrast) Color.Black else Night, .425f * cell, p)
            if (!opt.contrast) {
                val tint = if (selected) warn else lerp(rim, Color(0xffd56aff), 1f - row / 11f)
                drawCircle(tint.copy(if (selected) .95f else .48f), .425f * cell, p,
                    style = Stroke(cell * .032f))
                if (row < h) drawCircle(Gold.copy(.32f), cell * .46f, p)
            }
            if (row < h) {
                val sink = if (clearing && !opt.reduced) ((t - .5f) * 2).coerceIn(0f, 1f) else 0f
                if (clearing && row == 0) {
                    drawCircle(Color.White.copy(1 - t), cell * .49f, p)
                    if (!opt.reduced)
                        repeat(7) {
                            val a = it * 6.28f / 7
                            drawCircle(
                                Gold.copy(1 - t),
                                .09f * cell,
                                p + Offset(cos(a), sin(a) - .65f) * cell * t * 1.4f,
                            )
                        }
                } else
                    disc(
                        p + Offset(0f, sink * sink * cell),
                        .395f * cell,
                        if (opt.contrast) 0 else opt.checker,
                    )
            }
        }
        if (selected && phase == Phase.DROPPING_CHECKER) {
            val f = if (opt.reduced) 1f else min(1f, t / .78f).pow(2)
            val bounce =
                if (t > .78f && !opt.reduced) .22f * sin((t - .78f) * PI.toFloat() / .22f) else 0f
            clipRect(x, y, x + 6 * cell, y + 12 * cell) {
                repeat(turn.count) {
                    disc(
                        Offset(cx, y + cell * ((11.5f - h) * f - it - bounce)),
                        cell * .395f,
                        if (opt.contrast) 0 else opt.checker,
                    )
                }
            }
        }
    }
    if (vm.gain > 0 && vm.age < 800) {
        val a = vm.age / 800
        val py = y + cell * (6f - if (opt.reduced) 0f else a * 2)
        label("+${vm.gain}", center.x, py + .05f * cell, Night.copy(1 - a), 1f)
        label("+${vm.gain}", center.x, py, Gold.copy(1 - a), 1f)
    }
    if (phase == Phase.GAME_OVER && !opt.reduced)
        drawRoundRect(Color(0xffff3355).copy(t * .25f), top, box, curve)
}

fun lettering() =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
    }
