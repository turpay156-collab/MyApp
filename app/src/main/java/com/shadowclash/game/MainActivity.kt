package com.shadowclash.game

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.*
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE)
        requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContentView(ShadowGame(this))
    }
}

private enum class Screen { MENU, SELECT, FIGHT, PAUSE, RESULT }
private data class Hero(val name:String, val title:String, val color:Int, val accent:Int, val power:Int, val speed:Int)
private data class Particle(var x:Float,var y:Float,var vx:Float,var vy:Float,var life:Float,var color:Int,var size:Float)
private data class Fighter(var x:Float,var hp:Float,var hero:Hero,var facing:Float,var jump:Float=0f,var vy:Float=0f,var attack:Float=0f,var cooldown:Float=0f,var blocking:Boolean=false,var hitFlash:Float=0f,var walk:Float=0f,var energy:Float=0f,var combo:Int=0,var comboTime:Float=0f)

private class ShadowGame(ctx:android.content.Context):View(ctx) {
    private val heroes = listOf(
        Hero("KAIRO","ТЕНЬ ВОСТОКА",Color.rgb(232,65,91),Color.rgb(255,190,103),8,8),
        Hero("NYX","ЛЕДЯНАЯ ВДОВА",Color.rgb(69,205,220),Color.rgb(172,250,255),7,10),
        Hero("RAZOR","СТАЛЬНОЙ ПРИЗРАК",Color.rgb(160,105,242),Color.rgb(224,182,255),10,6),
        Hero("EMBER","ПЛАМЯ БЕЗДНЫ",Color.rgb(242,119,46),Color.rgb(255,220,116),9,7)
    )
    private var screen=Screen.MENU
    private var chosen=0
    private var enemyIndex=1
    private var player=Fighter(.27f,100f,heroes[0],1f)
    private var enemy=Fighter(.73f,100f,heroes[1],-1f)
    private var particles= mutableListOf<Particle>()
    private var time=99f
    private var round=1
    private var wins=0
    private var last=System.nanoTime()
    private var elapsed=0f
    private var shake=0f
    private var soundOn=true
    private var held= mutableSetOf<Int>()
    private var touchX=0f
    private var touchY=0f
    private var w=1f
    private var h=1f
    private val p=Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect=RectF()
    private val rnd=Random(System.currentTimeMillis())

    init { isFocusable=true; setLayerType(View.LAYER_TYPE_SOFTWARE,null) }

    override fun onDraw(c:Canvas) {
        super.onDraw(c)
        w=width.toFloat(); h=height.toFloat()
        val now=System.nanoTime()
        val dt=((now-last)/1e9f).coerceIn(0f,.04f)
        last=now; elapsed+=dt
        if(screen==Screen.FIGHT) update(dt)
        c.save()
        if(shake>0f) c.translate((rnd.nextFloat()-.5f)*shake,(rnd.nextFloat()-.5f)*shake)
        when(screen) {
            Screen.MENU -> { drawBackdrop(c); drawMenu(c) }
            Screen.SELECT -> { drawBackdrop(c); drawSelect(c) }
            Screen.FIGHT -> { drawArena(c); drawFighter(c,player); drawFighter(c,enemy); drawParticles(c); drawFightHud(c); drawControls(c) }
            Screen.PAUSE -> { drawArena(c); drawFighter(c,player); drawFighter(c,enemy); drawFightHud(c); drawDim(c); drawPanel(c,"ПАУЗА","БОЙ ПРИОСТАНОВЛЕН"); drawButton(c,w*.5f,h*.63f,w*.25f,h*.105f,"ПРОДОЛЖИТЬ",player.hero.accent) }
            Screen.RESULT -> { drawArena(c); drawFighter(c,player); drawFighter(c,enemy); drawDim(c); drawResult(c) }
        }
        c.restore()
        postInvalidateDelayed(16)
    }

    private fun update(dt:Float) {
        time=max(0f,time-dt)
        updateHero(player,enemy,true,dt); updateHero(enemy,player,false,dt)
        particles.forEach { it.x+=it.vx*dt; it.y+=it.vy*dt; it.vy+=h*.8f*dt; it.life-=dt }
        particles.removeAll { it.life<=0f }
        shake=max(0f,shake-dt*28f)
        if(player.hp<=0 || enemy.hp<=0 || time<=0) screen=Screen.RESULT
    }

    private fun updateHero(a:Fighter,b:Fighter,human:Boolean,dt:Float) {
        a.cooldown=max(0f,a.cooldown-dt); a.attack=max(0f,a.attack-dt); a.hitFlash=max(0f,a.hitFlash-dt*4)
        a.comboTime=max(0f,a.comboTime-dt); if(a.comboTime==0f) a.combo=0
        var move=0f
        if(human) {
            if(held.contains(1)) move-=1f
            if(held.contains(2)) move+=1f
            a.blocking=held.contains(6)
            if(held.remove(3) && a.jump==0f) a.vy=-h*1.35f
            if(held.contains(4) && a.cooldown<=0f && a.attack<=0f) attack(a,false)
            if(held.contains(5) && a.cooldown<=0f && a.energy>=35f && a.attack<=0f) attack(a,true)
        } else {
            a.blocking=abs(b.x-a.x)<.15f && rnd.nextFloat()<.025f
            if(abs(b.x-a.x)>.15f) move=if(b.x>a.x) 1f else -1f
            if(abs(b.x-a.x)<.17f && a.cooldown<=0 && a.attack<=0 && rnd.nextFloat()<.055f) attack(a,rnd.nextFloat()<.25f && a.energy>=35)
        }
        val speed=if(human) a.hero.speed else 6
        a.x=(a.x+move*dt*(.34f+speed*.014f)).coerceIn(.08f,.92f)
        a.walk+=abs(move)*dt*10
        if(a.vy!=0f || a.jump>0f) {
            a.jump+=a.vy*dt
            a.vy+=h*3.1f*dt
            if(a.jump>0f) { a.jump=0f; a.vy=0f }
        }
        if(a.attack>0f && a.attack<.23f && a.cooldown<=0f && abs(a.x-b.x)<.17f && abs(a.jump-b.jump)<h*.12f) {
            val heavy=a.energy>=0f && a.attack>.30f
            val dmg=if(a.attack>.30f) 15f else 8f
            b.hp=max(0f,b.hp-dmg*(if(b.blocking).18f else 1f))
            b.hitFlash=.28f; a.cooldown=.34f; a.energy=min(100f,a.energy+if(dmg>10) 7f else 4f)
            a.combo++; a.comboTime=1.1f
            burst(b.x*w,h*.61f+b.jump,if(b.blocking) b.hero.accent else a.hero.accent,18)
            shake=if(dmg>10) 10f else 5f
        }
    }

    private fun attack(a:Fighter,heavy:Boolean) { a.attack=if(heavy).43f else .29f; if(heavy)a.energy-=35f; a.cooldown=.18f }

    private fun burst(x:Float,y:Float,color:Int,n:Int) { repeat(n) { val ang=rnd.nextFloat()*6.28f; val sp=h*(.12f+rnd.nextFloat()*.65f); particles.add(Particle(x,y,cos(ang)*sp,sin(ang)*sp,.25f+rnd.nextFloat()*.35f,color,h*(.003f+rnd.nextFloat()*.009f))) } }

    private fun gradient(c:Canvas,r:RectF,a:Int,b:Int,rad:Float=0f) {
        p.shader=LinearGradient(r.left,r.top,r.right,r.bottom,a,b,Shader.TileMode.CLAMP)
        if(rad>0) c.drawRoundRect(r,rad,rad,p) else c.drawRect(r,p)
        p.shader=null
    }
    private fun label(c:Canvas,s:String,x:Float,y:Float,size:Float,color:Int,align:Paint.Align=Paint.Align.LEFT,bold:Boolean=true) {
        p.color=color;p.textSize=size;p.textAlign=align;p.typeface=Typeface.create(if(bold)"sans-serif-black" else "sans-serif-medium",if(bold)Typeface.BOLD else Typeface.NORMAL);p.style=Paint.Style.FILL;p.alpha=255;p.setShadowLayer(size*.12f,0f,1f,Color.argb(110,0,0,0));c.drawText(s,x,y,p);p.clearShadowLayer()
    }
    private fun rounded(c:Canvas,r:RectF,color:Int,rad:Float=14f,stroke:Int?=null) {
        p.color=color;p.style=Paint.Style.FILL;c.drawRoundRect(r,rad,rad,p)
        if(stroke!=null){p.color=stroke;p.style=Paint.Style.STROKE;p.strokeWidth=2f;c.drawRoundRect(r,rad,rad,p);p.style=Paint.Style.FILL}
    }
    private fun drawBackdrop(c:Canvas) {
        gradient(c,RectF(0f,0f,w,h),Color.rgb(7,9,23),Color.rgb(36,20,48))
        for(i in 0..22) {
            val x=(i*w/22f + sin(elapsed*.25f+i)*w*.018f)
            p.color=Color.argb(18,120,190,220);p.strokeWidth=1f
            c.drawLine(x,0f,x,h,p)
        }
        p.color=Color.argb(24,240,94,123)
        for(i in 0..5) c.drawCircle(w*(.12f+i*.17f),h*.40f,h*(.16f+i*.012f),p)
        // skyline
        for(i in 0..17) {
            val x=i*w/17f; val bh=h*(.12f+((i*37)%11)*.018f)
            p.color=Color.rgb(13,15,31);c.drawRect(x,h*.75f-bh,x+w*.055f,h*.75f,p)
            for(j in 0..2) { p.color=Color.argb(70,80,190,205);c.drawRect(x+w*.012f+j*w*.012f,h*.75f-bh+h*.025f,x+w*.018f+j*w*.012f,h*.75f-bh+h*.04f,p) }
        }
        p.color=Color.rgb(9,10,21);c.drawRect(0f,h*.75f,w,h,p)
        label(c,"SHADOW  /  CLASH",w*.045f,h*.09f,h*.025f,Color.argb(170,210,220,240))
    }
    private fun drawMenu(c:Canvas) {
        val pulse=.5f+.5f*sin(elapsed*2.2f)
        label(c,"SHADOW",w*.5f,h*.32f,h*.13f,Color.WHITE,Paint.Align.CENTER)
        label(c,"CLASH",w*.5f,h*.46f,h*.13f,Color.rgb(255,91,117),Paint.Align.CENTER)
        label(c,"LEGENDS ARE FORGED IN THE DARK",w*.5f,h*.53f,h*.023f,Color.rgb(177,185,211),Paint.Align.CENTER,false)
        val glow=Color.argb((90+70*pulse).toInt(),255,74,108)
        drawButton(c,w*.5f,h*.68f,w*.27f,h*.105f,"НАЧАТЬ ИГРУ",glow)
        label(c,"АРКАДА  •  ОФЛАЙН  •  1 НА 1",w*.5f,h*.86f,h*.021f,Color.rgb(135,148,174),Paint.Align.CENTER,false)
        label(c,"⚙",w*.94f,h*.10f,h*.045f,Color.LTGRAY,Paint.Align.CENTER)
    }
    private fun drawSelect(c:Canvas) {
        label(c,"ВЫБЕРИ СВОЕГО БОЙЦА",w*.5f,h*.16f,h*.055f,Color.WHITE,Paint.Align.CENTER)
        label(c,"У КАЖДОГО СВОЙ СТИЛЬ И ХАРАКТЕР",w*.5f,h*.22f,h*.022f,Color.rgb(157,171,197),Paint.Align.CENTER,false)
        heroes.forEachIndexed { i,hero ->
            val x=w*(.14f+i*.24f); val selected=i==chosen
            val r=RectF(x-w*.095f,h*.31f,x+w*.095f,h*.73f)
            rounded(c,r,if(selected)Color.rgb(43,31,54) else Color.rgb(19,22,39),16f,if(selected)hero.accent else Color.rgb(53,61,83))
            drawPortrait(c,x,h*.49f,h*.18f,hero)
            label(c,hero.name,x,h*.63f,h*.034f,Color.WHITE,Paint.Align.CENTER)
            label(c,hero.title,x,h*.675f,h*.017f,hero.accent,Paint.Align.CENTER)
            label(c,"СИЛА  "+hero.power+"   СКОРОСТЬ  "+hero.speed,x,h*.715f,h*.014f,Color.rgb(160,174,197),Paint.Align.CENTER,false)
        }
        drawButton(c,w*.5f,h*.86f,w*.24f,h*.09f,"В БОЙ",heroes[chosen].accent)
        label(c,"‹",w*.035f,h*.54f,h*.08f,Color.WHITE,Paint.Align.CENTER)
        label(c,"›",w*.965f,h*.54f,h*.08f,Color.WHITE,Paint.Align.CENTER)
    }
    private fun drawPortrait(c:Canvas,x:Float,y:Float,size:Float,hero:Hero) {
        p.color=hero.color;p.setShadowLayer(size*.15f,0f,0f,hero.color);c.drawCircle(x,y,size*.48f,p);p.clearShadowLayer()
        p.color=Color.rgb(19,19,32);c.drawCircle(x,y-size*.03f,size*.31f,p)
        p.color=Color.rgb(218,176,154);c.drawCircle(x,y-size*.03f,size*.22f,p)
        p.color=Color.rgb(17,17,29);c.drawArc(RectF(x-size*.24f,y-size*.30f,x+size*.24f,y+size*.11f),180f,180f,true,p)
        p.color=hero.accent;c.drawRect(x-size*.23f,y-size*.06f,x+size*.23f,y+size*.005f,p)
        p.color=Color.WHITE;c.drawCircle(x+size*.08f,y-size*.04f,size*.018f,p)
    }
    private fun drawArena(c:Canvas) {
        gradient(c,RectF(0f,0f,w,h),Color.rgb(11,13,28),Color.rgb(57,28,48))
        p.color=Color.argb(75,255,124,111);c.drawCircle(w*.78f,h*.23f,h*.13f,p)
        p.color=Color.argb(100,250,200,158);c.drawCircle(w*.78f,h*.23f,h*.08f,p)
        for(i in 0..13) { val x=i*w/13f;p.color=Color.rgb(21,22,39);c.drawRect(x,h*.39f,x+w*.045f,h*.78f,p) }
        p.color=Color.rgb(17,15,28);c.drawRect(0f,h*.77f,w,h,p)
        p.color=Color.rgb(148,62,82);c.drawRect(0f,h*.77f,w,h*.78f,p)
        p.color=Color.argb(22,255,200,170)
        for(i in 0..18)c.drawLine(i*w/18f,h*.78f,i*w/18f,h,p)
    }
    private fun drawFighter(c:Canvas,f:Fighter) {
        val x=f.x*w;val ground=h*.77f+f.jump
        c.save();c.translate(x,ground);c.scale(f.facing,1f)
        val scale=h/540f
        p.color=Color.argb(90,0,0,0);c.drawOval(-h*.065f,-h*.005f,h*.065f,h*.014f,p)
        val main=if(f.hitFlash>0)Color.WHITE else f.hero.color
        p.color=Color.rgb(25,23,37)
        c.drawRoundRect(RectF(-h*.05f,-h*.13f,-h*.008f,0f),5f,5f,p)
        c.drawRoundRect(RectF(h*.01f,-h*.13f,h*.052f,0f),5f,5f,p)
        p.color=main;c.drawRect(-h*.055f,-h*.018f,-h*.004f,0f,p);c.drawRect(h*.006f,-h*.018f,h*.06f,0f,p)
        p.color=main;c.drawRoundRect(RectF(-h*.057f,-h*.255f,h*.057f,-h*.12f),h*.018f,h*.018f,p)
        p.color=Color.rgb(31,27,42);c.drawRect(-h*.06f,-h*.23f,h*.06f,-h*.21f,p)
        p.color=Color.rgb(211,166,145);c.drawCircle(0f,-h*.29f,h*.044f,p)
        p.color=Color.rgb(22,20,34);c.drawArc(RectF(-h*.05f,-h*.34f,h*.05f,-h*.25f),180f,180f,true,p)
        p.color=f.hero.accent;c.drawRect(-h*.048f,-h*.30f,h*.048f,-h*.285f,p)
        p.color=Color.WHITE;c.drawCircle(h*.02f,-h*.29f,h*.005f,p)
        p.color=main;p.strokeWidth=h*.03f;p.strokeCap=Paint.Cap.ROUND
        val reach=if(f.attack>0)h*.13f else -h*.065f
        c.drawLine(-h*.045f,-h*.22f,-h*.085f,-h*.16f,p);c.drawLine(-h*.085f,-h*.16f,reach,-h*.19f,p)
        p.color=Color.rgb(223,180,158);c.drawCircle(reach,-h*.19f,h*.018f,p)
        if(f.blocking){p.color=f.hero.accent;p.style=Paint.Style.STROKE;p.strokeWidth=h*.008f;c.drawArc(RectF(-h*.07f,-h*.31f,h*.15f,-h*.10f),-90f,180f,false,p);p.style=Paint.Style.FILL}
        c.restore()
        if(f.attack>0){p.color=f.hero.accent;p.alpha=110;c.drawCircle(x+f.facing*h*.11f,ground-h*.19f,h*(.035f+f.attack*.06f),p);p.alpha=255}
    }
    private fun drawParticles(c:Canvas) { particles.forEach { p.color=it.color;p.alpha=(255*(it.life/.6f)).toInt().coerceIn(0,255);c.drawCircle(it.x,it.y,it.size,p) };p.alpha=255 }
    private fun drawFightHud(c:Canvas) {
        label(c,player.hero.name,w*.045f,h*.075f,h*.032f,Color.WHITE)
        label(c,enemy.hero.name,w*.955f,h*.075f,h*.032f,Color.WHITE,Paint.Align.RIGHT)
        val bw=w*.37f;val y=h*.095f
        rounded(c,RectF(w*.045f,y,w*.045f+bw,y+h*.035f),Color.rgb(45,42,59),6f)
        rounded(c,RectF(w*.955f-bw,y,w*.955f,y+h*.035f),Color.rgb(45,42,59),6f)
        rounded(c,RectF(w*.045f,y,w*.045f+bw*player.hp/100f,y+h*.035f),player.hero.color,6f)
        rounded(c,RectF(w*.955f-bw*(enemy.hp/100f),y,w*.955f,y+h*.035f),enemy.hero.color,6f)
        label(c,time.toInt().toString().padStart(2,'0'),w*.5f,h*.135f,h*.05f,Color.rgb(255,205,130),Paint.Align.CENTER)
        if(player.combo>=2 && player.comboTime>0)label(c,"×"+player.combo+" КОМБО",w*.09f,h*.28f,h*.04f,player.hero.accent)
        energyBar(c,w*.045f,h*.15f,player.energy,player.hero.accent,false)
        energyBar(c,w*.955f,h*.15f,enemy.energy,enemy.hero.accent,true)
        label(c,"Ⅱ",w*.96f,h*.24f,h*.04f,Color.WHITE,Paint.Align.CENTER)
    }
    private fun energyBar(c:Canvas,x:Float,y:Float,value:Float,color:Int,right:Boolean) {
        val width=w*.22f
        val r=if(right)RectF(x-width,y,x,y+h*.012f) else RectF(x,y,x+width,y+h*.012f)
        rounded(c,r,Color.rgb(42,43,59),5f)
        val fill=if(right)RectF(x-width*(value/100f),y,x,y+h*.012f) else RectF(x,y,x+width*(value/100f),y+h*.012f)
        rounded(c,fill,color,5f)
    }
    private fun drawControls(c:Canvas) {
        val y=h*.89f
        control(c,.07f,y,"◀",player.hero.color);control(c,.16f,y,"▶",player.hero.color);control(c,.27f,y,"↑",player.hero.color)
        control(c,.72f,y,"БЛОК",Color.rgb(75,205,214));control(c,.84f,y,"УДАР",player.hero.color);control(c,.94f,y,"СУПЕР",Color.rgb(255,194,99))
    }
    private fun control(c:Canvas,x:Float,y:Float,s:String,color:Int) {
        val r=h*.062f;p.color=Color.argb(220,19,21,39);c.drawCircle(w*x,y,r,p)
        p.color=color;p.style=Paint.Style.STROKE;p.strokeWidth=2.5f;c.drawCircle(w*x,y,r,p);p.style=Paint.Style.FILL
        label(c,s,w*x,y+h*.012f,h*(if(s.length>3).020f else .033f),Color.WHITE,Paint.Align.CENTER)
    }
    private fun drawDim(c:Canvas) { p.color=Color.argb(205,4,5,14);c.drawRect(0f,0f,w,h,p) }
    private fun drawPanel(c:Canvas,title:String,sub:String) {
        val r=RectF(w*.27f,h*.22f,w*.73f,h*.78f);rounded(c,r,Color.rgb(22,24,43),20f,Color.rgb(87,73,109))
        label(c,title,w*.5f,h*.39f,h*.075f,Color.WHITE,Paint.Align.CENTER)
        label(c,sub,w*.5f,h*.48f,h*.024f,Color.rgb(164,176,201),Paint.Align.CENTER,false)
    }
    private fun drawButton(c:Canvas,x:Float,y:Float,bw:Float,bh:Float,s:String,color:Int) {
        val r=RectF(x-bw/2,y-bh/2,x+bw/2,y+bh/2)
        p.setShadowLayer(18f,0f,0f,color);gradient(c,r,color,Color.rgb(105,37,77),14f);p.clearShadowLayer()
        label(c,s,x,y+bh*.14f,bh*.34f,Color.WHITE,Paint.Align.CENTER)
    }
    private fun drawResult(c:Canvas) {
        val won=player.hp>enemy.hp
        label(c,if(won)"ПОБЕДА" else "ПОРАЖЕНИЕ",w*.5f,h*.36f,h*.11f,if(won)player.hero.accent else Color.rgb(255,95,115),Paint.Align.CENTER)
        label(c,if(won)"ТЫ ДОКАЗАЛ СВОЁ ПРЕВОСХОДСТВО" else "АРЕНА ЖДЁТ ТВОЕГО ВОЗВРАЩЕНИЯ",w*.5f,h*.45f,h*.024f,Color.WHITE,Paint.Align.CENTER,false)
        label(c,"ПОБЕД: "+wins,w*.5f,h*.54f,h*.026f,Color.rgb(180,190,212),Paint.Align.CENTER)
        drawButton(c,w*.5f,h*.68f,w*.25f,h*.10f,"ЕЩЁ РАУНД",player.hero.accent)
        label(c,"В МЕНЮ",w*.5f,h*.84f,h*.024f,Color.LTGRAY,Paint.Align.CENTER)
    }

    private fun startFight() {
        enemyIndex=(chosen+1+rnd.nextInt(heroes.size-1))%heroes.size
        player=Fighter(.25f,100f,heroes[chosen],1f);enemy=Fighter(.75f,100f,heroes[enemyIndex],-1f)
        time=99f;particles.clear();held.clear();screen=Screen.FIGHT;last=System.nanoTime()
    }
    override fun onTouchEvent(e:MotionEvent):Boolean {
        val x=e.x;val y=e.y
        fun inside(cx:Float,cy:Float,rx:Float,ry:Float)=abs(x-cx)<rx && abs(y-cy)<ry
        when(e.actionMasked) {
            MotionEvent.ACTION_DOWN,MotionEvent.ACTION_POINTER_DOWN -> {
                when(screen) {
                    Screen.MENU -> { if(y>h*.55f && y<h*.82f) screen=Screen.SELECT }
                    Screen.SELECT -> {
                        if(y>h*.28f && y<h*.76f) {
                            if(x<w*.075f)chosen=(chosen+heroes.size-1)%heroes.size
                            else if(x>w*.925f)chosen=(chosen+1)%heroes.size
                            else { val idx=(((x/w)-.14f)/.24f).roundToInt().coerceIn(0,3);chosen=idx }
                        } else if(y>h*.78f)startFight()
                    }
                    Screen.FIGHT -> {
                        if(y<h*.29f && x>w*.90f){screen=Screen.PAUSE;held.clear()}
                        else {
                            val cy=h*.89f
                            if(abs(y-cy)<h*.12f) {
                                val centers=floatArrayOf(.07f,.16f,.27f,.72f,.84f,.94f)
                                val keys=intArrayOf(1,2,3,6,4,5)
                                val i=centers.indices.minByOrNull{abs(x-w*centers[it])}?:0
                                if(abs(x-w*centers[i])<h*.09f)held.add(keys[i])
                            }
                        }
                    }
                    Screen.PAUSE -> { if(y>h*.53f)screen=Screen.FIGHT }
                    Screen.RESULT -> {
                        if(y in h*.57f..h*.78f){if(player.hp>enemy.hp)wins++;startFight()}
                        else if(y>h*.78f)screen=Screen.MENU
                    }
                }
            }
            MotionEvent.ACTION_MOVE -> if(screen==Screen.FIGHT) {
                held.clear()
                for(i in 0 until e.pointerCount) {
                    val px=e.getX(i);val py=e.getY(i);if(abs(py-h*.89f)<h*.12f) {
                        val cs=floatArrayOf(.07f,.16f,.27f,.72f,.84f,.94f);val ks=intArrayOf(1,2,3,6,4,5)
                        val ix=cs.indices.minByOrNull{abs(px-w*cs[it])}?:0
                        if(abs(px-w*cs[ix])<h*.09f)held.add(ks[ix])
                    }
                }
            }
            MotionEvent.ACTION_UP,MotionEvent.ACTION_POINTER_UP,MotionEvent.ACTION_CANCEL -> held.clear()
        }
        return true
    }
}
