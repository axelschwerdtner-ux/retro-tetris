package de.openai.nestetris

import android.app.Activity
import android.os.Bundle
import android.graphics.*
import android.view.*
import android.widget.*
import android.content.Context
import kotlin.math.min
import kotlin.random.Random

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(8, 8, 18))
            setPadding(12, 12, 12, 12)
        }
        val header = TextView(this).apply {
            text = "RETRO TETRIS"
            textSize = 25f
            typeface = Typeface.create("monospace", Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(255, 220, 70))
            setPadding(4, 8, 4, 10)
        }
        root.addView(header)
        val game = TetrisView(this)
        root.addView(game, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        fun buttonRow(labels: List<Pair<String, () -> Unit>>) {
            val row = LinearLayout(this).apply { gravity = Gravity.CENTER }
            labels.forEach { (label, action) ->
                val b = Button(this@MainActivity).apply {
                    text = label
                    textSize = 17f
                    isAllCaps = false
                    setOnClickListener { action() }
                }
                row.addView(b, LinearLayout.LayoutParams(0, 58, 1f).apply {
                    setMargins(4, 3, 4, 3)
                })
            }
            controls.addView(row)
        }
        buttonRow(listOf("◀" to { game.move(-1) }, "↻" to { game.rotate() }, "▶" to { game.move(1) }))
        buttonRow(listOf("▼ Soft Drop" to { game.softDrop() }, "⤓ Hard Drop" to { game.hardDrop() }))
        buttonRow(listOf("Pause" to { game.togglePause() }, "Neustart" to { game.restart() }))
        root.addView(controls)
        setContentView(root)
    }
}

private class TetrisView(context: Context) : View(context) {
    private val cols = 10
    private val rows = 20
    private val board = Array(rows) { IntArray(cols) }
    private val shapes = listOf(
        arrayOf(intArrayOf(1,1,1,1)),
        arrayOf(intArrayOf(1,1), intArrayOf(1,1)),
        arrayOf(intArrayOf(0,1,0), intArrayOf(1,1,1)),
        arrayOf(intArrayOf(1,0,0), intArrayOf(1,1,1)),
        arrayOf(intArrayOf(0,0,1), intArrayOf(1,1,1)),
        arrayOf(intArrayOf(0,1,1), intArrayOf(1,1,0)),
        arrayOf(intArrayOf(1,1,0), intArrayOf(0,1,1))
    )
    private val colors = intArrayOf(
        Color.TRANSPARENT, Color.CYAN, Color.YELLOW, Color.MAGENTA,
        Color.rgb(70,100,255), Color.rgb(255,150,30),
        Color.rgb(60,210,90), Color.rgb(230,60,70)
    )
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var shape = shapes[Random.nextInt(shapes.size)]
    private var type = Random.nextInt(1, 8)
    private var px = 3
    private var py = 0
    private var score = 0
    private var lines = 0
    private var level = 1
    private var paused = false
    private var over = false
    private var lastTick = System.currentTimeMillis()
    private var downAt = 0L

    private val tick = object : Runnable {
        override fun run() {
            if (!paused && !over && System.currentTimeMillis() - lastTick >=
                (650L - (level - 1) * 45L).coerceAtLeast(90L)) {
                if (!fits(px, py + 1, shape)) lockPiece() else py++
                lastTick = System.currentTimeMillis()
                invalidate()
            }
            postDelayed(this, 35)
        }
    }

    init { isFocusable = true; post(tick) }

    fun move(dx: Int) { if (!paused && !over && fits(px + dx, py, shape)) { px += dx; invalidate() } }
    fun rotate() {
        if (paused || over) return
        val rotated = Array(shape[0].size) { r -> IntArray(shape.size) { c -> shape[shape.size - 1 - c][r] } }
        if (fits(px, py, rotated)) shape = rotated
        else if (fits(px - 1, py, rotated)) { px--; shape = rotated }
        invalidate()
    }
    fun softDrop() {
        if (!paused && !over) {
            if (fits(px, py + 1, shape)) { py++; score++ } else lockPiece()
            lastTick = System.currentTimeMillis()
            invalidate()
        }
    }
    fun hardDrop() {
        if (paused || over) return
        var distance = 0
        while (fits(px, py + 1, shape)) { py++; distance++ }
        score += distance * 2
        lockPiece()
        invalidate()
    }
    fun togglePause() { if (!over) { paused = !paused; invalidate() } }
    fun restart() {
        for (r in 0 until rows) board[r].fill(0)
        score = 0; lines = 0; level = 1; paused = false; over = false
        spawn(); invalidate()
    }
    private fun fits(x: Int, y: Int, s: Array<IntArray>): Boolean {
        for (r in s.indices) for (c in s[r].indices) if (s[r][c] != 0) {
            val bx = x + c; val by = y + r
            if (bx !in 0 until cols || by >= rows) return false
            if (by >= 0 && board[by][bx] != 0) return false
        }
        return true
    }
    private fun spawn() {
        val i = Random.nextInt(shapes.size)
        shape = Array(shapes[i].size) { shapes[i][it].clone() }
        type = i + 1; px = 3; py = 0
        if (!fits(px, py, shape)) over = true
    }
    private fun lockPiece() {
        for (r in shape.indices) for (c in shape[r].indices) if (shape[r][c] != 0) {
            val y = py + r; val x = px + c
            if (y in 0 until rows && x in 0 until cols) board[y][x] = type
        }
        var cleared = 0
        var r = rows - 1
        while (r >= 0) {
            if (board[r].all { it != 0 }) {
                for (y in r downTo 1) board[y] = board[y - 1].clone()
                board[0] = IntArray(cols)
                cleared++
            } else r--
        }
        if (cleared > 0) {
            lines += cleared
            score += when (cleared) { 1 -> 40 * level; 2 -> 100 * level; 3 -> 300 * level; else -> 1200 * level }
            level = lines / 10 + 1
        }
        spawn()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.rgb(8, 8, 18))
        val cell = min(width / (cols + 2f), height / 24f)
        val boardW = cell * cols
        val left = (width - boardW) / 2f
        val top = cell * 3.1f
        paint.color = Color.rgb(25, 28, 48)
        canvas.drawRoundRect(left - 5, top - 5, left + boardW + 5, top + cell * rows + 5, 8f, 8f, paint)
        paint.color = Color.rgb(3, 4, 12)
        canvas.drawRect(left, top, left + boardW, top + cell * rows, paint)
        for (y in 0 until rows) for (x in 0 until cols) {
            if (board[y][x] != 0) drawBlock(canvas, left + x*cell, top + y*cell, cell, colors[board[y][x]])
            else {
                paint.color = Color.rgb(22, 24, 39)
                paint.style = Paint.Style.STROKE; paint.strokeWidth = 1f
                canvas.drawRect(left+x*cell, top+y*cell, left+(x+1)*cell, top+(y+1)*cell, paint)
                paint.style = Paint.Style.FILL
            }
        }
        if (!over) for (r in shape.indices) for (c in shape[r].indices)
            if (shape[r][c] != 0) drawBlock(canvas, left+(px+c)*cell, top+(py+r)*cell, cell, colors[type])
        paint.color = Color.WHITE; paint.textSize = cell * .62f
        paint.typeface = Typeface.create("monospace", Typeface.BOLD)
        canvas.drawText("SCORE  $score", left, cell*1.1f, paint)
        canvas.drawText("LEVEL  $level", left, cell*2.0f, paint)
        canvas.drawText("LINES  $lines", left + boardW*.53f, cell*2.0f, paint)
        if (paused || over) {
            paint.color = Color.argb(210, 0, 0, 0)
            canvas.drawRect(left, top + cell*7, left+boardW, top+cell*12, paint)
            paint.color = Color.rgb(255, 220, 70); paint.textAlign = Paint.Align.CENTER
            paint.textSize = cell * .9f
            canvas.drawText(if (over) "GAME OVER" else "PAUSE", width/2f, top+cell*9.5f, paint)
            paint.textAlign = Paint.Align.LEFT
        }
    }
    private fun drawBlock(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) {
        paint.color = color
        canvas.drawRect(x+1.5f, y+1.5f, x+size-1.5f, y+size-1.5f, paint)
        paint.color = Color.argb(110, 255, 255, 255)
        canvas.drawRect(x+2, y+2, x+size-2, y+size*.17f, paint)
        paint.color = Color.argb(90, 0, 0, 0)
        canvas.drawRect(x+2, y+size*.83f, x+size-2, y+size-2, paint)
    }
}
