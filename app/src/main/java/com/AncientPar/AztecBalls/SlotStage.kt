package com.AncientPar.AztecBalls

import android.content.Context
import android.graphics.*
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import kotlin.math.*

internal enum class Page { MENU, MACHINE, BONUS, COMBINATIONS, SETTINGS }

internal data class Hit(val id: String, val name: String, val box: RectF, val enabled: Boolean)

internal class SlotStage(val activity: MainActivity) : FrameLayout(activity) {
    val painter = TempleCanvas(activity, this)
    private val buttons = mutableMapOf<String, Button>()
    private var previous = emptyList<Hit>()
    private var layoutVersion = 0
    private var syncedVersion = -1
    val unit get() = min(width / 400f, height / 820f)
    val leftOrigin get() = (width-400*unit)/2
    val topOrigin get() = (height-820*unit)/2

    init { addView(painter, LayoutParams(-1,-1)) }

    override fun onSizeChanged(w: Int,h: Int,oldw: Int,oldh: Int) {
        super.onSizeChanged(w,h,oldw,oldh)
        layoutVersion++
    }

    fun updateControls(hits: List<Hit>) {
        if (hits == previous && layoutVersion == syncedVersion) return
        previous = hits
        syncedVersion = layoutVersion
        post {
            if (hits !== previous) return@post
            val ids = hits.map { it.id }.toSet()
            for (old in buttons.keys.toList() - ids) removeView(buttons.remove(old))
            for (hit in hits) {
                val button = buttons.getOrPut(hit.id) {
                    Button(activity).apply {
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        stateListAnimator = null
                        minWidth = 0
                        minHeight = 0
                        isAllCaps = false
                        setPadding(0,0,0,0)
                        setOnClickListener { activity.command(hit.id) }
                        if (hit.id == "roll") {
                            setOnTouchListener { view, event ->
                                when(event.actionMasked) {
                                    MotionEvent.ACTION_DOWN -> {
                                        activity.beginHeldRoll()
                                        view.isPressed = true
                                    }
                                    MotionEvent.ACTION_UP -> {
                                        view.isPressed = false
                                        activity.releaseHeldRoll()
                                        view.performClick()
                                    }
                                    MotionEvent.ACTION_CANCEL -> {
                                        view.isPressed = false
                                        activity.cancelHeldRoll()
                                    }
                                }
                                true
                            }
                        }
                        addView(this)
                    }
                }
                button.contentDescription = hit.name
                button.isEnabled = hit.enabled
                val area = hit.box
                button.layoutParams = LayoutParams((area.width()*unit).roundToInt(),
                    (area.height()*unit).roundToInt(), Gravity.TOP or Gravity.LEFT).apply {
                    leftMargin = (leftOrigin+area.left*unit).roundToInt()
                    topMargin = (topOrigin+area.top*unit).roundToInt()
                }
            }
        }
    }
}

internal class TempleCanvas(context: Context, private val stage: SlotStage) : View(context) {
    private val a = SlotArt(context)
    private val ui get() = stage.activity
    private val state get() = ui.state
    private val mid = Paint.Align.CENTER
    private val end = Paint.Align.RIGHT
    private val hits = mutableListOf<Hit>()
    private fun hit(id: String,name: String,x: Int,y: Int,w: Int,h: Int,on: Boolean = true) {
        hits += Hit(id,name,RectF(x.toFloat(),y.toFloat(),(x+w).toFloat(),(y+h).toFloat()),on)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (stage.unit <= 0f) return
        a.c = canvas
        val bgScale = max(width/a.backdrop.width.toFloat(),height/a.backdrop.height.toFloat())
        val bw = a.backdrop.width*bgScale
        val bh = a.backdrop.height*bgScale
        a.picture(a.backdrop,(width-bw)/2,(height-bh)/2,bw,bh)
        a.gradient(0f,0f,width.toFloat(),height.toFloat(),0x1810204b,0x44091736)
        hits.clear()
        canvas.save()
        canvas.translate(stage.leftOrigin,stage.topOrigin)
        canvas.scale(stage.unit,stage.unit)
        chrome()
        when(ui.page) {
            Page.MENU -> lobby()
            Page.MACHINE -> machine()
            Page.BONUS -> bonus()
            Page.COMBINATIONS -> paytable()
            Page.SETTINGS -> settings()
        }
        canvas.restore()
        stage.updateControls(hits.toList())
        if (ui.rolling) postInvalidateOnAnimation()
    }

    private fun chrome() = with(a) {
        panel(17f,12f,366f,47f)
        if (ui.page == Page.MENU) {
            steps(30f,22f,23f,gold)
            cap("AZTEC SLOTS",63f,39f,ivory,10f)
        } else {
            arrow(37f,36f,gold,true)
            cap("BACK",53f,39f,ivory,10f)
            hit("back","Back",17,12,107,47)
        }
        val value = number(ui.visibleBalance)
        coin(265f,36f,12f)
        label(value,366f,43f,21f,ivory,strongFace,end)
    }

    private fun header(title: String,kicker: String? = null) = with(a) {
        rect(17f,80f,366f,84f,0xeb101f44.toInt(),14f)
        if (kicker != null) {
            rect(30f,100f,17f,2f,gold)
            cap(kicker,54f,104f,gold)
        }
        label(title,29f,if(kicker == null) 136f else 146f,38f,ivory,displayFace)
    }

    private fun lobby() = with(a) {
        panel(17f,81f,366f,222f,true)
        c.save()
        c.clipPath(Path().apply { addRoundRect(19f,83f,381f,301f,13f,13f,Path.Direction.CW) })
        gradient(20f,84f,360f,216f,0xff213c78.toInt(),navy,12f)
        poly(0xff233f81.toInt(),205f,83f,380f,83f,380f,297f,333f,297f)
        poly(0xff304c88.toInt(),230f,83f,242f,83f,370f,300f,358f,300f)
        sun(312f,197f,83f)
        symbol(3,254f,137f,116f)
        c.restore()
        cap("5 REELS   /   4 LINES",33f,117f,gold,9f)
        label("Aztec",30f,189f,60f,ivory,displayFace)
        label("Slots",30f,249f,64f,gold,displayFace)
        line(34f,272f,143f,272f,brass)
        poly(gold,147f,272f,151f,268f,155f,272f,151f,276f)

        val titles = listOf("Play","Daily Bonus","Combinations","Settings")
        val subs = listOf("Enter the temple reels","Collect your daily coins","Symbols, lines & payouts","Sound, music & vibration")
        val ids = listOf("play","bonus","combinations","settings")
        for (i in titles.indices) {
            val y = 325f+i*103f
            if (i == 0) {
                gradient(17f,y,366f,91f,0xffffd476.toInt(),0xffefa441.toInt(),14f)
                outline(17.5f,y+.5f,365f,90f,ivory,14f)
            } else panel(17f,y,366f,91f)
            picture(menu[i],25f,y+7f,79f)
            line(109f,y+18,109f,y+73,if(i==0) 0x706f4c28 else fine)
            label(titles[i],123f,y+41,if(i==0) 30f else 24f,if(i==0) navy else ivory,displayFace)
            label(subs[i],124f,y+64,13f,if(i==0) navy else mist)
            arrow(361f,y+45,if(i==0) navy else gold)
            hit(ids[i],titles[i],17,y.toInt(),366,91)
        }
        ornament(781f)
    }

    private fun ornament(y: Float) = with(a) {
        line(125f,y,178f,y,0xffc4a06a.toInt())
        line(222f,y,275f,y,0xffc4a06a.toInt())
        steps(189f,y-12,22f,gold)
    }

    private fun machine() = with(a) {
        header("Temple Reels","5 REELS   /   4 PAYLINES")
        panel(17f,175f,366f,85f)
        Slots.jackpots.forEachIndexed { i,j ->
            val x = 17f + i*91.5f
            if (i>0) line(x,186f,x,251f,fine)
            cap(j.name.uppercase(),x+45.75f,192f,gold,8.5f,mid)
            symbol(j.symbol,x+30f,196f,31f)
            label(number(j.multiplier*state.bet),x+45.75f,246f,16f,ivory,strongFace,mid)
        }
        drawReels()
        val result = if (state.played) state.result else null
        val status = when {
            ui.notice != null -> ui.notice!!
            ui.rolling -> if(ui.turbo) "Turbo roll" else "Reels in motion"
            state.bonusTurns > 0 -> "${state.bonusTurns} bonus turns remaining"
            result != null && result.lines.isNotEmpty() -> {
                val n = result.lines.size
                if(n==1) "1 winning line" else "$n winning lines"
            }
            state.balance < state.bet -> "Balance below bet"
            else -> "Ready to roll"
        }
        rect(17f,583f,366f,32f,navy,10f)
        dot(33f,599f,3.5f,if(state.bonusTurns>0) gold else teal)
        label(status,44f,604f,13.5f,ivory,strongFace)
        cap("PAYTABLE  ›",369f,603f,gold,8f,end)
        hit("combinations","View paytable",289,578,94,45)

        panel(17f,628f,191f,68f)
        cap("BET",112f,649f,mist,9f,mid)
        label(number(state.bet),112f,679f,24f,ivory,strongFace,mid)
        for (plus in listOf(false,true)) {
            val x = if(plus) 179f else 46f
            val can = !ui.rolling && !ui.autoPlay && state.bonusTurns==0 &&
                if(plus) state.bet < Slots.bets.last() else state.bet > Slots.bets.first()
            ring(x,665f,14f,if(can) brass else fine)
            line(x-5,665f,x+5,665f,if(can) gold else mist,1.7f)
            if(plus) line(x,660f,x,670f,if(can) gold else mist,1.7f)
            hit(if(plus) "plus" else "minus",if(plus) "Increase bet" else "Decrease bet",(x-22).toInt(),638,44,52,can)
        }
        panel(216f,628f,167f,68f)
        cap("LAST WIN",300f,650f,mist,9f,mid)
        label(number(if(ui.rolling) 0L else result?.coins(state.lastBet) ?: 0L),300f,681f,26f,gold,strongFace,mid)
        val canRoll = state.bonusTurns>0 || state.balance>=state.bet
        gradient(17f,710f,224f,75f,if(canRoll || ui.rolling) 0xffffdd85.toInt() else mist,
            if(canRoll || ui.rolling) 0xffefa13e.toInt() else fine,13f)
        outline(17.5f,710.5f,223f,74f,ivory,13f)
        label(if(state.bonusTurns>0 && !ui.rolling) "BONUS TURN" else "ROLL",129f,748f,30f,navy,strongFace,mid)
        cap("HOLD FOR TURBO",129f,769f,navy,8f,mid)
        hit("roll","Roll",17,710,224,75,canRoll || ui.rolling)
        panel(250f,710f,133f,75f,ui.autoPlay)
        label(if(ui.autoPlay) "Stop auto" else "Auto Play",316f,754f,20f,ivory,strongFace,mid)
        hit("auto",if(ui.autoPlay) "Stop automatic play" else "Auto Play",250,710,133,75,canRoll || ui.autoPlay)
    }

    private fun drawReels() = with(a) {
        panel(17f,272f,366f,302f,true)
        rect(22f,277f,356f,292f,0xff09142e.toInt(),11f)
        val x0 = 24f
        val y0 = 280f
        val cw = 70.4f
        val ch = 71.5f
        val result = if(state.played && !ui.rolling) state.result else null
        val elapsed = ui.animationTime()
        for(col in 0 until Slots.COLS) {
            val x = x0+col*cw
            val stop = ui.reelStop(col)
            val moving = ui.rolling && elapsed < stop
            c.save()
            c.clipRect(x,y0,x+cw,y0+ch*4)
            val rows = Slots.ROWS
            for(row in 0 until rows) {
                val y = y0+row*ch
                val symbol = state.board[row*5+col]
                val win = result?.lines?.any { it.row==row && col<it.count } == true
                val scatter = result != null && result.bonusTurns>0 && symbol==Slots.SCATTER
                gradient(x+1,y+1,cw-2,ch-2,if(win || scatter) 0xff375a6f.toInt() else 0xff203761.toInt(),
                    if(win || scatter) 0xff23424a.toInt() else 0xff101e3c.toInt(),6f)
                if(win || scatter) outline(x+1.5f,y+1.5f,cw-3,ch-3,if(scatter) teal else gold,6f,1.6f)
                if(!moving) symbol(symbol,x+7,y+7,cw-14)
            }
            if(moving) {
                val remaining = (stop-elapsed)/1000f
                val travel = (remaining + 7.5f*remaining*remaining)*ch
                val offset = travel%ch
                val turns = floor(travel/ch).toInt()
                for(row in -1 until rows) {
                    val sourceRow = Math.floorMod(row-turns,rows)
                    symbol(state.board[sourceRow*5+col],x+7,y0+row*ch+offset+7,cw-14)
                }
            }
            c.restore()
        }
    }

    private fun bonus() = with(a) {
        header("Daily Bonus")
        val today = Slots.localDay()
        val claimed = today<=state.lastClaim
        val day = state.rewardDay(today)
        panel(17f,178f,366f,208f,true)
        sun(101f,276f,65f)
        picture(menu[1],38f,212f,126f)
        cap("DAY ${day} OF 7",182f,236f,gold)
        label("+${Slots.daily[day-1]}",179f,287f,46f,ivory,displayFace)
        label("coins",183f,309f,16f,mist)
        gradient(177f,325f,183f,42f,if(claimed) lapis else gold,if(claimed) navy else 0xffeda748.toInt(),9f)
        label(if(claimed) "Claimed today" else "Claim now",269f,352f,16f,if(claimed) mist else navy,strongFace,mid)
        hit("claim",if(claimed) "Claimed today" else "Claim now",177,324,183,45,!claimed)
        panel(17f,402f,366f,355f)
        for(i in 1..7) {
            val y = 412f+(i-1)*48f
            if(i==day) {
                rect(23f,y,354f,43f,0xff294576.toInt(),8f)
                outline(23.5f,y+.5f,353f,42f,brass,8f)
            }
            dot(47f,y+22,12f,if(i==day) gold else cobalt)
            label(i.toString(),47f,y+26,12f,if(i==day) navy else ivory,strongFace,mid)
            label("Day $i",71f,y+27,16f,ivory,strongFace)
            if(i==day) cap(if(claimed) "CLAIMED" else "TODAY",145f,y+26,teal,8f)
            label("${Slots.daily[i-1]} coins",357f,y+27,16f,gold,strongFace,end)
            if(i!=7 && i!=day) line(71f,y+46,358f,y+46,0xff324668.toInt())
        }
        ornament(785f)
    }

    private fun paytable() = with(a) {
        header("Combinations","PAYTABLE   /   BET ${number(state.bet)}")
        panel(17f,176f,366f,219f)
        cap("STRAIGHT LINES",31f,200f,gold)
        label("Match from the left on any horizontal row.",31f,222f,14f,mist)
        Slots.pay.forEach { (count,multiplier) ->
            val y = 234f+(count-3)*50f
            for(i in 0 until 5) {
                rect(31f+i*37,y,32f,33f,0xff233c65.toInt(),5f)
                if(i<count) symbol(1,33f+i*37,y+2,28f)
            }
            label("${number(multiplier*state.bet)} coins",365f,y+23,16f,ivory,strongFace,end)
        }
        panel(17f,406f,366f,211f)
        cap("FIVE OF A KIND",31f,431f,gold)
        label("Five natural symbols pay the jackpot.",31f,453f,14f,mist)
        Slots.jackpots.forEachIndexed { i,j ->
            val x=30f+(i%2)*177f
            val y=466f+(i/2)*69f
            symbol(j.symbol,x,y+3,42f)
            cap(j.name.uppercase(),x+51,y+19,mist,8.5f)
            label(number(j.multiplier*state.bet),x+51,y+42,18f,gold,strongFace)
        }
        panel(17f,628f,366f,158f)
        symbol(Slots.WILD,29f,639f,53f)
        label("Wild",94f,656f,20f,gold,displayFace)
        label("Replaces any ordinary symbol.",94f,680f,14f,ivory)
        line(29f,702f,371f,702f,fine)
        symbol(Slots.SCATTER,29f,714f,53f)
        label("Scatter",94f,730f,20f,gold,displayFace)
        label("3 anywhere award 5 bonus turns.",94f,754f,14f,ivory)
    }

    private fun settings() = with(a) {
        header("Settings")
        val names = listOf("Sound","Music","Vibration")
        val descriptions = listOf("Reel and reward effects","Temple soundtrack","Feedback on wins")
        for(i in names.indices) {
            val y = 194f + i*113f
            val key = names[i].lowercase()
            val on = ui.store.enabled(key)
            panel(17f,y,366f,94f)
            dot(61f,y+47,24f,0xff213d70.toInt())
            ring(61f,y+47,24f,brass)
            when(i) {
                0 -> {
                    poly(gold,48f,y+43,53f,y+43,60f,y+37,60f,y+57,53f,y+51,48f,y+51)
                    line(66f,y+40,70f,y+47,gold,2f)
                    line(70f,y+47,66f,y+54,gold,2f)
                }
                1 -> {
                    line(55f,y+52,55f,y+39,gold,2f)
                    line(55f,y+39,69f,y+36,gold,2f)
                    line(69f,y+36,69f,y+50,gold,2f)
                    dot(52f,y+53,3.5f,gold); dot(66f,y+51,3.5f,gold)
                }
                else -> {
                    outline(55f,y+36,12f,22f,gold,2f,1.6f)
                    line(50f,y+40,48f,y+47,gold); line(48f,y+47,50f,y+54,gold)
                    line(72f,y+40,74f,y+47,gold); line(74f,y+47,72f,y+54,gold)
                }
            }
            label(names[i],101f,y+42,24f,ivory,displayFace)
            label(descriptions[i],102f,y+65,13f,mist)
            rect(320f,y+34,46f,26f,if(on) gold else fine,13f)
            dot(if(on) 353f else 333f,y+47,9f,if(on) navy else mist)
            hit(key,names[i]+if(on) " on" else " off",17,y.toInt(),366,94)
        }
        panel(17f,559f,366f,63f)
        label("Privacy Policy",36f,597f,18f,ivory,strongFace)
        arrow(360f,591f,gold)
        hit("privacy","Privacy Policy",17,559,366,63)
        ornament(741f)
    }
}

