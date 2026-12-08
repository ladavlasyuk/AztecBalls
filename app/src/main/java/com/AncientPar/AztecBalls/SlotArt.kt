package com.AncientPar.AztecBalls

import android.content.Context
import android.graphics.*
import java.util.Locale
import kotlin.math.*

internal val navy = 0xff0a1937.toInt()
internal val lapis = 0xff172e60.toInt()
internal val cobalt = 0xff2244a0.toInt()
internal val gold = 0xffffca62.toInt()
internal val ivory = 0xfffff2d4.toInt()
internal val mist = 0xffbdd0e6.toInt()
internal val teal = 0xff6ee3cc.toInt()
internal val brass = 0xff937244.toInt()
internal val fine = 0xff485e85.toInt()
internal val displayFace = Typeface.create("serif", Typeface.BOLD)
internal val strongFace = Typeface.create("sans-serif-medium", Typeface.BOLD)
internal val bodyFace = Typeface.create("sans-serif", Typeface.NORMAL)
internal fun number(value: Number) = String.format(Locale.US, "%,d", value.toLong())

internal class SlotArt(private val context: Context) {
    private fun load(id: Int) = BitmapFactory.decodeResource(context.resources, id)
    val backdrop = load(R.drawable.temple_scenery)
    val symbols = listOf(R.drawable.reel_1, R.drawable.reel_2, R.drawable.reel_3, R.drawable.reel_4,
        R.drawable.reel_5, R.drawable.reel_6, R.drawable.reel_7, R.drawable.reel_8, R.drawable.reel_9).map(::load)
    val menu = listOf(R.drawable.menu_play, R.drawable.menu_bonus, R.drawable.menu_combinations, R.drawable.menu_settings).map(::load)
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val box = RectF()
    lateinit var c: Canvas

    private fun ink(color: Int) {
        brush.shader = null
        brush.color = color
        brush.style = Paint.Style.FILL
    }

    fun rect(x: Float, y: Float, w: Float, h: Float, color: Int, r: Float = 0f) {
        ink(color)
        c.drawRoundRect(x,y,x+w,y+h,r,r,brush)
    }
    fun outline(x: Float, y: Float, w: Float, h: Float, color: Int, r: Float, width: Float = 1f) {
        ink(color)
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = width
        c.drawRoundRect(x,y,x+w,y+h,r,r,brush)
    }
    fun gradient(x: Float, y: Float, w: Float, h: Float, a: Int, b: Int, r: Float = 0f) {
        ink(-1)
        brush.shader = LinearGradient(x,y,x+w*.7f,y+h,a,b,Shader.TileMode.CLAMP)
        c.drawRoundRect(x,y,x+w,y+h,r,r,brush)
        brush.shader = null
    }
    fun line(x: Float,y: Float,dx: Float,dy: Float,color: Int,weight: Float = 1f) {
        ink(color)
        brush.strokeWidth = weight
        brush.strokeCap = Paint.Cap.ROUND
        c.drawLine(x,y,dx,dy,brush)
    }
    fun dot(x: Float,y: Float,r: Float,color: Int) {
        ink(color)
        c.drawCircle(x,y,r,brush)
    }
    fun ring(x: Float,y: Float,r: Float,color: Int,weight: Float = 1f) {
        ink(color)
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = weight
        c.drawCircle(x,y,r,brush)
    }
    fun poly(color: Int, vararg xy: Float) {
        val path = Path().apply {
            moveTo(xy[0],xy[1])
            for(i in 2 until xy.size step 2) lineTo(xy[i],xy[i+1])
            close()
        }
        ink(color)
        c.drawPath(path,brush)
    }
    fun label(value: String,x: Float,y: Float,size: Float,color: Int = ivory,
              face: Typeface = bodyFace,align: Paint.Align = Paint.Align.LEFT, spacing: Float = 0f) {
        ink(color)
        brush.textSize = size
        brush.typeface = face
        brush.textAlign = align
        if (spacing == 0f) c.drawText(value,x,y,brush)
        else {
            brush.textAlign = Paint.Align.LEFT
            val total = brush.measureText(value) + (value.length - 1) * spacing
            var left = when(align) { Paint.Align.CENTER -> x-total/2; Paint.Align.RIGHT -> x-total; else -> x }
            for (ch in value) {
                val glyph = ch.toString()
                c.drawText(glyph,left,y,brush)
                left += brush.measureText(glyph) + spacing
            }
        }
    }
    fun cap(value: String,x: Float,y: Float,color: Int = gold,size: Float = 9.5f,align: Paint.Align = Paint.Align.LEFT) =
        label(value,x,y,size,color,strongFace,align,1.25f)

    fun picture(bitmap: Bitmap,x: Float,y: Float,w: Float,h: Float = w) {
        ink(-1)
        box.set(x,y,x+w,y+h)
        c.drawBitmap(bitmap,null,box,brush)
    }
    fun symbol(id: Int,x: Float,y: Float,size: Float) = picture(symbols[id-1],x,y,size)
    fun panel(x: Float,y: Float,w: Float,h: Float,active: Boolean = false) {
        rect(x,y+3,w,h,0x66041022,14f)
        gradient(x,y,w,h,if(active) 0xff3455a5.toInt() else lapis,navy,14f)
        outline(x+.5f,y+.5f,w-1,h-1,if(active) gold else fine,14f)
    }
    fun coin(cx: Float,cy: Float,r: Float) {
        dot(cx,cy,r,0xff9c5e1b.toInt())
        dot(cx,cy-1,r-.8f,gold)
        ring(cx,cy-1,r*.76f,0xffbd792d.toInt(),1.2f)
        poly(0xffbc7421.toInt(),cx,cy-r*.6f,cx+r*.42f,cy,cx,cy+r*.52f,cx-r*.42f,cy)
    }
    fun steps(x: Float,y: Float,s: Float,color: Int) {
        poly(color,x,y+s,x,y+s*.76f,x+s*.18f,y+s*.76f,x+s*.18f,y+s*.53f,
            x+s*.35f,y+s*.53f,x+s*.35f,y+s*.26f,x+s*.65f,y+s*.26f,
            x+s*.65f,y+s*.53f,x+s*.82f,y+s*.53f,x+s*.82f,y+s*.76f,x+s,y+s*.76f,x+s,y+s)
    }
    fun sun(cx: Float,cy: Float,r: Float) {
        dot(cx,cy,r,0xff132858.toInt())
        ring(cx,cy,r,gold,1.4f)
        ring(cx,cy,r*.90f,brass,1.3f)
        ring(cx,cy,r*.70f,brass,.8f)
        c.save()
        c.rotate(5f,cx,cy)
        repeat(32) { i ->
            poly(if(i%4==0) gold else brass,cx-2.4f,cy-r*.78f,cx,cy-r*.87f,cx+2.4f,cy-r*.78f)
            c.rotate(11.25f,cx,cy)
        }
        c.restore()
    }
    fun arrow(x: Float,y: Float,color: Int,back: Boolean = false) {
        val sign = if(back) -1f else 1f
        line(x-sign*4,y-6,x+sign*2,y,color,1.8f)
        line(x+sign*2,y,x-sign*4,y+6,color,1.8f)
    }
}

