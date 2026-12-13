package com.shadowclash.game

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.MotionEvent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.RectF
import android.view.Gravity
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(FightView(this))
    }
}

private data class Fighter(
    var x: Float, var hp: Float, val color: Int, val name: String, val facing: Float,
    var vy: Float = 0f, var jump: Boolean = false, var attack: Float = 0f,
    var cooldown: Float = 0f, var block: Boolean = false, var flash: Float = 0f,
    var walk: Float = 0f, var special: Boolean = false
)

private class FightView : View {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var last = System.nanoTime()
    private var started = false
    private var finished = false
    private var time = 60f
    private var player = Fighter(.24f, 100f, Color.rgb(235,65,88), "ВОРОН", 1f)
    private var enemy = Fighter(.76f, 100f, Color.rgb(62,211,205), "ФАНТОМ", -1f)
    private val held = mutableSetOf<Int>()
    private val sparks = mutableListOf<FloatArray>()
    private val white = Color.WHITE
    private val gold = Color.rgb(255,198,100)
    private val red = Color.rgb(255,62,83)
    private val cyan = Color.rgb(77,231,222)
    private var w = 1f
    private var h = 1f
    private var floor = 0f
    private var shake = 0f

    constructor(context: android.content.Context) : super(context) {
        isFocusable = true
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    private fun reset() {
        player = Fighter(.24f, 100f, red, "ВОРОН", 1f)
        enemy = Fighter(.76f, 100f, cyan, "ФАНТОМ", -1f)
        time = 60f
        started = true
        finished = false
        sparks.clear()
        held.clear()
        last = System.nanoTime()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        w = width.toFloat()
        h = height.toFloat()
        floor = h * .76f
        val now = System.nanoTime()
        val dt = min(.035f, (now - last) / 1_000_000_000f)
        last = now
        if (started && !finished) update(dt)
        drawArena(canvas)
        drawFighter(canvas, player, floor)
        drawFighter(canvas, enemy, floor)
        drawSparks(canvas)
        drawHud(canvas)
        if (!started) drawOverlay(canvas, "SHADOW CLASH", "ДВА БОЙЦА. ОДНА АРЕНА.\nПОБЕДИ СОПЕРНИКА.", "НАЧАТЬ БОЙ")
        else if (finished) {
            val title = when {
                player.hp > enemy.hp -> "ПОБЕДА!"
                player.hp < enemy.hp -> "ПОРАЖЕНИЕ"
                else -> "НИЧЬЯ"
            }
            drawOverlay(canvas, title, if (player.hp > enemy.hp) "АРЕНА ПРИНАДЛЕЖИТ ТЕБЕ." else "СРАЖАЙСЯ ЕЩЁ РАЗ.", "РЕВАНШ")
        } else drawControls(canvas)
        postInvalidateDelayed(16)
    }

    private fun update(dt: Float) {
        time = max(0f, time - dt)
        updateFighter(player, enemy, true, dt)
        updateFighter(enemy, player, false, dt)
        sparks.forEach { it[0] += it[2] * dt; it[1] += it[3] * dt; it[4] -= dt }
        sparks.removeAll { it[4] <= 0f }
        shake = max(0f, shake - dt * 25f)
        if (player.hp <= 0f || enemy.hp <= 0f || time <= 0f) finished = true
    }

    private fun updateFighter(a: Fighter, b: Fighter, human: Boolean, dt: Float) {
        a.cooldown = max(0f, a.cooldown - dt)
        a.attack = max(0f, a.attack - dt)
        a.flash = max(0f, a.flash - dt * 5f)
        val dx = b.x - a.x
        var move = 0f
        if (human) {
            if (held.contains(1)) move -= 1f
            if (held.contains(2)) move += 1f
            a.block = held.contains(6)
            if (held.contains(3) && !a.jump) { a.vy = -h * 1.05f; a.jump = true; held.remove(3) }
            if (held.contains(4) && a.cooldown <= 0f && a.attack <= 0f) strike(a, false)
            if (held.contains(5) && a.cooldown <= 0f && a.attack <= 0f) strike(a, true)
        } else {
            a.block = abs(dx) < .13f && Random.nextFloat() < .035f
            if (abs(dx) > .14f) move = if (dx > 0) 1f else -1f
            if (abs(dx) < .15f && a.cooldown <= 0f && a.attack <= 0f && Random.nextFloat() < .055f) strike(a, Random.nextFloat() < .28f)
        }
        a.x = (a.x + move * dt * if (human) .48f else .31f).coerceIn(.07f, .93f)
        a.walk += abs(move) * dt * 9f
        a.vy += h * 2.8f * dt
        if (a.jump) {
            val y = currentY(a)
            if (y >= floor) { a.jump = false; a.vy = 0f }
        }
        if (a.attack > 0f && a.attack < .24f && a.cooldown <= 0f) {
            val reach = if (a.special) .19f else .13f
            if (abs(a.x - b.x) < reach && abs(currentY(a) - currentY(b)) < h * .15f) {
                val damage = if (a.special) 15f else 8f
                b.hp = max(0f, b.hp - if (b.block) damage * .18f else damage)
                b.flash = .3f
                a.cooldown = .38f
                burst(b.x * w, currentY(b) - h * .19f, if (b.block) cyan else a.color)
                shake = 7f
            }
        }
    }

    private fun currentY(a: Fighter): Float = if (a.jump) floor + a.vy * .20f else floor

    private fun strike(a: Fighter, heavy: Boolean) {
        a.attack = if (heavy) .38f else .27f
        a.special = heavy
        a.cooldown = .22f
    }

    private fun burst(x: Float, y: Float, color: Int) {
        repeat(13) {
            sparks.add(floatArrayOf(x, y, (Random.nextFloat() - .5f) * w * .55f, (Random.nextFloat() - .7f) * h * .8f, .42f, color.toFloat()))
        }
    }

    private fun drawArena(c: Canvas) {
        val bg = LinearGradient(0f, 0f, 0f, h, Color.rgb(12,14,30), Color.rgb(61,34,52), Shader.TileMode.CLAMP)
        p.shader = bg
        c.drawRect(0f, 0f, w, h, p)
        p.shader = null
        p.color = Color.argb(45, 255, 197, 140)
        c.drawCircle(w * .77f, h * .22f, h * .105f, p)
        p.color = Color.argb(180, 238, 195, 164)
        c.drawCircle(w * .77f, h * .22f, h * .063f, p)
        for (i in 0..8) {
            val bx = i * w / 8f
            p.color = Color.rgb(24, 23, 42)
            c.drawRect(bx, h * .35f, bx + w * .055f, floor, p)
            p.color = Color.rgb(48, 39, 57)
            c.drawRect(bx + w * .014f, h * .40f, bx + w * .023f, h * .58f, p)
        }
        p.color = Color.rgb(10, 10, 20)
        c.drawRect(0f, floor, w, h, p)
        p.color = Color.rgb(127, 65, 81)
        c.drawRect(0f, floor, w, floor + h * .008f, p)
        p.color = Color.argb(35, 245, 168, 115)
        for (i in 0..16) c.drawRect(i * w / 16f, floor + h * .07f, i * w / 16f + 2f, h, p)
    }

    private fun drawFighter(c: Canvas, a: Fighter, base: Float) {
        val cx = a.x * w
        val cy = currentY(a)
        val unit = h / 540f
        c.save()
        c.translate(cx, cy)
        c.scale(a.facing, 1f)
        if (a.flash > 0f) p.alpha = 120 else p.alpha = 255
        p.color = Color.argb(100, 0, 0, 0)
        c.drawOval(-w*.045f, 0f, w*.045f, h*.018f, p)
        val leg = h*.105f
        p.color = Color.rgb(25, 23, 37)
        c.drawRoundRect(RectF(-h*.045f, -leg, -h*.008f, 0f), 5f, 5f, p)
        c.drawRoundRect(RectF(h*.012f, -leg, h*.05f, 0f), 5f, 5f, p)
        p.color = a.color
        c.drawRect(-h*.05f, -h*.012f, -h*.006f, 0f, p)
        c.drawRect(h*.01f, -h*.012f, h*.055f, 0f, p)
        p.color = a.color
        val body = RectF(-h*.055f, -h*.235f, h*.055f, -h*.105f)
        c.drawRoundRect(body, 9f, 9f, p)
        p.color = Color.rgb(25, 23, 37)
        c.drawRect(-h*.06f, -h*.218f, h*.06f, -h*.196f, p)
        p.color = Color.rgb(205, 157, 137)
        c.drawCircle(0f, -h*.27f, h*.043f, p)
        p.color = Color.rgb(24, 22, 35)
        c.drawArc(RectF(-h*.046f, -h*.315f, h*.046f, -h*.235f), 180f, 180f, true, p)
        p.color = white
        c.drawCircle(h*.018f, -h*.273f, h*.005f, p)
        p.color = a.color
        val armEnd = if (a.attack > 0f) h*.115f else -h*.06f
        p.strokeWidth = h*.027f
        p.strokeCap = Paint.Cap.ROUND
        c.drawLine(-h*.045f, -h*.215f, -h*.075f, -h*.15f, p)
        c.drawLine(-h*.075f, -h*.15f, armEnd, -h*.19f, p)
        p.color = Color.rgb(232, 184, 159)
        c.drawCircle(armEnd, -h*.19f, h*.018f, p)
        if (a.block) {
            p.color = cyan
            p.style = Paint.Style.STROKE
            p.strokeWidth = h*.009f
            c.drawArc(RectF(-h*.06f, -h*.29f, h*.12f, -h*.10f), -90f, 180f, false, p)
            p.style = Paint.Style.FILL
        }
        p.alpha = 255
        c.restore()
    }

    private fun drawSparks(c: Canvas) {
        sparks.forEach {
            p.color = it[5].toInt()
            p.alpha = (255 * (it[4] / .42f)).toInt().coerceIn(0,255)
            c.drawCircle(it[0], it[1], h*.009f, p)
        }
        p.alpha = 255
    }

    private fun text(c: Canvas, value: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.LEFT) {
        p.color = color
        p.textSize = size
        p.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        p.textAlign = align
        p.alpha = 255
        c.drawText(value, x, y, p)
    }

    private fun drawHud(c: Canvas) {
        val top = h*.075f
        text(c, "ВОРОН", w*.045f, top, h*.035f, white)
        text(c, "ФАНТОМ", w*.955f, top, h*.035f, white, Paint.Align.RIGHT)
        val bw = w*.39f
        p.color = Color.rgb(47, 42, 59)
        c.drawRoundRect(RectF(w*.045f, top+h*.02f, w*.045f+bw, top+h*.052f), 5f,5f,p)
        c.drawRoundRect(RectF(w*.955f-bw, top+h*.02f, w*.955f, top+h*.052f),5f,5f,p)
        p.color = red
        c.drawRoundRect(RectF(w*.045f, top+h*.02f, w*.045f+bw*player.hp/100f, top+h*.052f),5f,5f,p)
        p.color = cyan
        val ew = bw*enemy.hp/100f
        c.drawRoundRect(RectF(w*.955f-ew, top+h*.02f, w*.955f, top+h*.052f),5f,5f,p)
        text(c, time.toInt().toString().padStart(2,'0'), w*.5f, top+h*.06f, h*.055f, gold, Paint.Align.CENTER)
    }

    private fun button(c: Canvas, id: Int, label: String, x: Float, y: Float, color: Int) {
        val r = h*.065f
        p.color = Color.argb(205, 29, 28, 47)
        c.drawCircle(x,y,r,p)
        p.color = color
        p.style = Paint.Style.STROKE
        p.strokeWidth = h*.006f
        c.drawCircle(x,y,r,p)
        p.style = Paint.Style.FILL
        text(c,label,x,y+h*.012f,h*.025f,white,Paint.Align.CENTER)
    }

    private fun drawControls(c: Canvas) {
        val y = h*.89f
        button(c,1,"◀",w*.065f,y,red)
        button(c,2,"▶",w*.155f,y,red)
        button(c,3,"↑",w*.265f,y,red)
        button(c,6,"ЩИТ",w*.72f,y,cyan)
        button(c,4,"УДАР",w*.835f,y,red)
        button(c,5,"СИЛА",w*.935f,y,gold)
    }

    private fun drawOverlay(c: Canvas, title: String, message: String, action: String) {
        p.color = Color.argb(220, 7, 8, 18)
        c.drawRect(0f,0f,w,h,p)
        text(c,title,w*.5f,h*.39f,h*.105f,gold,Paint.Align.CENTER)
        val lines = message.split("\n")
        lines.forEachIndexed { i,s -> text(c,s,w*.5f,h*.49f+i*h*.055f,h*.032f,white,Paint.Align.CENTER) }
        val r = RectF(w*.37f,h*.65f,w*.63f,h*.79f)
        p.color = red
        c.drawRoundRect(r,12f,12f,p)
        text(c,action,w*.5f,h*.735f,h*.04f,white,Paint.Align.CENTER)
        text(c,"SHADOW CLASH  •  ARCADE",w*.5f,h*.93f,h*.022f,Color.LTGRAY,Paint.Align.CENTER)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        val actionIndex = event.actionIndex
        val id = event.getPointerId(actionIndex)
        fun keyAt(px: Float, py: Float): Int {
            val yy = h*.89f
            if (py < h*.75f || abs(py-yy) > h*.12f) return 0
            val centers = floatArrayOf(.065f,.155f,.265f,.72f,.835f,.935f)
            val actions = intArrayOf(1,2,3,6,4,5)
            val index = centers.indices.minByOrNull { abs(px-w*centers[it]) } ?: 0
            return if (abs(px-w*centers[index]) < h*.09f) actions[index] else 0
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (!started || finished) {
                    if (x in w*.30f..w*.70f && y in h*.58f..h*.86f) reset()
                } else {
                    val key = keyAt(x,y)
                    if (key != 0) held.add(key)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (started && !finished) {
                    held.clear()
                    for (i in 0 until event.pointerCount) {
                        val key = keyAt(event.getX(i),event.getY(i))
                        if (key != 0) held.add(key)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                held.clear()
            }
        }
        return true
    }
}
