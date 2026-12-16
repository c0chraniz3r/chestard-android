package com.chestard.game

import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import androidx.lifecycle.ViewModelProvider
import java.time.Duration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-port-mdpi")
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class ActivityTest {
    @Test
    fun pauseMidTurnThenFinishOnlyOnce() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        org.robolectric.shadows.ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val vm = ViewModelProvider(activity)[GameViewModel::class.java]
        val clock = shadowOf(Looper.getMainLooper())
        fun frames(ms: Long) = repeat(((ms+15)/16).toInt()) { clock.idleFor(Duration.ofMillis(16)) }
        for (attempt in 1..200) {
            frames(20)
            if (vm.page != Page.Loading) break
            Thread.sleep(10)
        }
        assertEquals(Page.Menu, vm.page)
        frames(100)
        fun capture(name: String) {
            val view = activity.window.decorView
            val bmp =
                android.graphics.Bitmap.createBitmap(
                    view.width,
                    view.height,
                    android.graphics.Bitmap.Config.ARGB_8888,
                )
            view.draw(android.graphics.Canvas(bmp))
            val folder = java.io.File("build/reports/screens")
            folder.mkdirs()
            folder.resolve("$name.png").outputStream().use {
                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            assertTrue(bmp.width > 0)
        }
        capture("menu")
        vm.start(Mode.Classic)
        frames(100)
        fun tap(x: Float, y: Float) {
            val time = SystemClock.uptimeMillis()
            for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val event = MotionEvent.obtain(time, time, action, x, y, 0)
                activity.dispatchTouchEvent(event)
                event.recycle()
            }
        }
        tap(310f, 25f)
        frames(100)
        assertTrue(vm.options.muted)
        assertNull(vm.turn)
        tap(180f, 350f)
        frames(32)
        assertNotNull(vm.turn)
        tap(8f, 400f)
        frames(150)
        controller.pause().stop()
        assertEquals(Page.Pause, vm.page)
        frames(1600)
        assertEquals(0, vm.data.placed)
        controller.restart().start().resume().visible()
        frames(100)
        vm.back()
        frames(1800)
        capture("classic")
        assertEquals("state ${vm.page} ${vm.phase} ${vm.progress}", 1, vm.data.placed)
        assertEquals(10, vm.data.active?.score)
        frames(1600)
        capture("classic")
        tap(8f, 400f)
        assertNotNull(vm.turn)
        vm.start(Mode.Turbo)
        frames(100)
        tap(180f, 350f)
        assertNull(vm.turn)
        frames(4700)
        assertEquals(1, vm.data.active?.rolls)
        controller.pause().stop().destroy()
    }
}
