package com.AncientPar.AztecBalls

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TempleGameTest {
    private val device = InstrumentationRegistry.getInstrumentation()
    private val context = device.targetContext
    private val ready = Slots.openingBoard
    private val win = listOf(1,6,7,2,8, 3,3,8,3,3, 2,4,5,1,7, 5,7,1,4,2)
    private val bonus = listOf(1,9,7,2,8, 4,3,8,5,1, 2,4,5,9,7, 9,7,1,4,2)

    private fun start(state: SlotState = SlotState()): ActivityScenario<MainActivity> {
        check(SlotStore(context).write(state))
        return ActivityScenario.launch(Intent(context,MainActivity::class.java))
    }
    private fun descendants(view: View): Sequence<View> = sequence {
        yield(view)
        if(view is ViewGroup) for(i in 0 until view.childCount) yieldAll(descendants(view.getChildAt(i)))
    }
    private fun tap(s: ActivityScenario<MainActivity>, name: String) {
        var done = false
        val end = SystemClock.uptimeMillis()+2500
        while(!done && SystemClock.uptimeMillis()<end) {
            s.onActivity {
                val button = descendants(it.window.decorView).firstOrNull { view ->
                    view.isClickable && view.isEnabled && view.contentDescription == name
                }
                done = button?.performClick() == true
            }
            if(!done) SystemClock.sleep(40)
        }
        assertTrue("Available control: $name",done)
    }
    private fun rest(s: ActivityScenario<MainActivity>) {
        val until = SystemClock.uptimeMillis()+4000
        while(SystemClock.uptimeMillis()<until) {
            var idle = false
            s.onActivity { idle = !it.rolling }
            if(idle) return
            SystemClock.sleep(40)
        }
        error("Reels did not stop")
    }
    private fun capture(name: String, wait: Long = 180) {
        SystemClock.sleep(wait)
        val bitmap = requireNotNull(device.uiAutomation.takeScreenshot())
        val folder = File(context.getExternalFilesDir(null),"screenshots").apply { mkdirs() }
        File(folder,"$name.png").outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG,100,it)) }
        bitmap.recycle()
    }

    @Test fun eightScreensFromTheGame() {
        for(key in listOf("music","sound","vibration")) SlotStore(context).setEnabled(key,true)
        start().use { s ->
            capture("01-menu",450)
            tap(s,"Play")
            capture("02-slot-machine")
            s.onActivity { it.drawBoard = { win } }
            tap(s,"Roll")
            capture("03-reels-in-motion",350)
            rest(s)
            s.onActivity { assertEquals(1000L,it.state.result.coins(50)); assertEquals(10_950L,it.state.balance) }
            capture("04-winning-line")
            s.onActivity { it.drawBoard = { bonus } }
            tap(s,"Roll")
            rest(s)
            s.onActivity { assertEquals(5,it.state.bonusTurns) }
            capture("05-bonus-turns")
            tap(s,"Back")
            tap(s,"Daily Bonus")
            capture("06-daily-bonus")
            tap(s,"Back")
            tap(s,"Combinations")
            capture("07-combinations")
            tap(s,"Back")
            tap(s,"Settings")
            capture("08-settings")
        }
    }

    @Test fun creditsControlsAndLifecycle() {
        start(SlotState(balance=100)).use { s ->
            tap(s,"Play")
            tap(s,"Increase bet")
            s.onActivity { assertEquals(100,it.state.bet) }
            tap(s,"Decrease bet")
            s.onActivity { it.drawBoard = { ready }; assertEquals(50,it.state.bet) }
            tap(s,"Auto Play")
            tap(s,"Stop automatic play")
            rest(s)
            SystemClock.sleep(850)
            s.onActivity { assertFalse(it.autoPlay); assertEquals(50L,it.state.balance) }
            tap(s,"Auto Play")
            rest(s)
            s.onActivity {
                assertFalse(it.autoPlay)
                assertEquals(0L,it.state.balance)
                it.command("roll")
                assertFalse(it.rolling)
            }
            tap(s,"Back")
            tap(s,"Daily Bonus")
            tap(s,"Claim now")
            s.onActivity {
                assertEquals(100L,it.state.balance)
                it.command("claim")
                assertEquals(100L,it.state.balance)
            }
            tap(s,"Back")
            tap(s,"Play")
            s.onActivity { it.drawBoard={win} }
            tap(s,"Roll")
            s.recreate()
            s.onActivity {
                assertFalse(it.rolling)
                assertEquals(Page.MACHINE,it.page)
                assertEquals(1050L,it.state.balance)
                assertEquals(win,it.state.board)
            }
            tap(s,"View paytable")
            tap(s,"Back")
            s.onActivity { assertEquals(Page.MACHINE,it.page) }
            tap(s,"Back")
            tap(s,"Settings")
            for(key in listOf("sound","music","vibration")) {
                var wasOn = false
                s.onActivity { wasOn=it.store.enabled(key) }
                val title = key.replaceFirstChar { it.uppercase() }
                tap(s,title+if(wasOn) " on" else " off")
                s.recreate()
                s.onActivity { assertEquals(!wasOn,it.store.enabled(key)) }
            }
        }
    }

    @Test fun heldControlAndLeavingAutomaticPlay() {
        start().use { s ->
            tap(s,"Play")
            var cx = 0f
            var cy = 0f
            val deadline = SystemClock.uptimeMillis() + 2500
            while(cx == 0f && SystemClock.uptimeMillis() < deadline) {
                s.onActivity { activity ->
                    activity.drawBoard = { ready }
                    val key = descendants(activity.window.decorView).find { it.contentDescription == "Roll" && it.width > 0 }
                    if(key != null) {
                        val position = IntArray(2)
                        key.getLocationOnScreen(position)
                        cx = position[0] + key.width * .5f
                        cy = position[1] + key.height * .5f
                    }
                }
                if(cx == 0f) SystemClock.sleep(20)
            }
            assertTrue("Roll has a hit area",cx > 0f)
            val accelerated = java.util.concurrent.CountDownLatch(1)
            s.onActivity { activity ->
                val stop = SystemClock.uptimeMillis() + 2500
                activity.window.decorView.post(object : Runnable {
                    override fun run() {
                        if(activity.turbo) accelerated.countDown()
                        else if(SystemClock.uptimeMillis() < stop) activity.window.decorView.postDelayed(this,16)
                    }
                })
            }
            val down = SystemClock.uptimeMillis()
            fun touch(action: Int) {
                s.onActivity { activity ->
                    val origin = IntArray(2)
                    activity.window.decorView.getLocationOnScreen(origin)
                    val event = MotionEvent.obtain(down,SystemClock.uptimeMillis(),action,cx-origin[0],cy-origin[1],0)
                    event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
                    try { assertTrue(activity.dispatchTouchEvent(event)) } finally { event.recycle() }
                }
            }
            touch(MotionEvent.ACTION_DOWN)
            val held = accelerated.await(2,java.util.concurrent.TimeUnit.SECONDS)
            touch(MotionEvent.ACTION_UP)
            assertTrue("Holding the control accelerates the reels",held)
            rest(s)
            s.onActivity { assertEquals(9950L,it.state.balance) }
            tap(s,"Auto Play")
            tap(s,"Back")
            SystemClock.sleep(1700)
            s.onActivity {
                assertEquals(Page.MENU,it.page)
                assertFalse(it.autoPlay)
                assertEquals(9900L,it.state.balance)
            }
        }
    }
}

