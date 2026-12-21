package com.bipin.snackgame

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Random

class MainActivity : Activity() {

    private lateinit var gameView: GameView
    private lateinit var scoreTextView: TextView
    private lateinit var highScoreTextView: TextView
    private lateinit var startButton: Button
    private lateinit var pauseButton: Button
    private lateinit var dpadUp: Button
    private lateinit var dpadDown: Button
    private lateinit var dpadLeft: Button
    private lateinit var dpadRight: Button
    private lateinit var sharedPrefs: SharedPreferences

    private val handler = Handler(Looper.getMainLooper())
    private var isPlaying = false
    private var isPaused = false
    private var score = 0
    private var highScore = 0
    private var currentDirection = Direction.RIGHT
    private var nextDirection = Direction.RIGHT

    private val snake = ArrayList<Point>()
    private var food = Point(0, 0)
    private val rng = Random()

    private enum class Direction { UP, DOWN, LEFT, RIGHT }
    private data class Point(var x: Int, var y: Int)

    private val gameRunnable = object : Runnable {
        override fun run() {
            if (isPlaying && !isPaused) {
                updateGame()
                gameView.invalidate()
                handler.postDelayed(this, 120L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sharedPrefs = getSharedPreferences("snackgame_prefs", Context.MODE_PRIVATE)
        highScore = sharedPrefs.getInt("high_score", 0)

        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(24, 24, 24, 24)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            gravity = Gravity.CENTER_VERTICAL
        }

        scoreTextView = TextView(this).apply {
            text = "SCORE: 0"
            setTextColor(Color.parseColor("#00FF66"))
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        highScoreTextView = TextView(this).apply {
            text = "BEST: $highScore"
            setTextColor(Color.parseColor("#00FFFF"))
            textSize = 18f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        topBar.addView(scoreTextView)
        topBar.addView(highScoreTextView)
        rootLayout.addView(topBar)

        gameView = GameView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                topMargin = 16
                bottomMargin = 16
            }
        }
        rootLayout.addView(gameView)

        val controlBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 16
            }
            gravity = Gravity.CENTER
        }

        startButton = Button(this).apply {
            text = "START GAME"
            setBackgroundColor(Color.parseColor("#00FF66"))
            setTextColor(Color.BLACK)
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, 120, 1f).apply { rightMargin = 8 }
            setOnClickListener { toggleGame() }
        }

        pauseButton = Button(this).apply {
            text = "PAUSE"
            setBackgroundColor(Color.parseColor("#333333"))
            setTextColor(Color.parseColor("#00FFFF"))
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, 120, 1f).apply { leftMargin = 8 }
            setOnClickListener { togglePause() }
            isEnabled = false
        }

        controlBar.addView(startButton)
        controlBar.addView(pauseButton)
        rootLayout.addView(controlBar)

        val dpadLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            gravity = Gravity.CENTER
        }

        dpadUp = createDpadButton("▲") {
            if (currentDirection != Direction.DOWN) nextDirection = Direction.UP
        }
        dpadLayout.addView(dpadUp)

        val middleDpadRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            gravity = Gravity.CENTER
        }

        dpadLeft = createDpadButton("◄") {
            if (currentDirection != Direction.RIGHT) nextDirection = Direction.LEFT
        }
        dpadRight = createDpadButton("►") {
            if (currentDirection != Direction.LEFT) nextDirection = Direction.RIGHT
        }

        val spacer = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(160, 110)
        }

        middleDpadRow.addView(dpadLeft)
        middleDpadRow.addView(spacer)
        middleDpadRow.addView(dpadRight)
        dpadLayout.addView(middleDpadRow)

        dpadDown = createDpadButton("▼") {
            if (currentDirection != Direction.UP) nextDirection = Direction.DOWN
        }
        dpadLayout.addView(dpadDown)

        rootLayout.addView(dpadLayout)

        val footer = TextView(this).apply {
            text = "Crafted by Bipin Kumar"
            setTextColor(Color.parseColor("#555555"))
            textSize = 12f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 16
            }
        }
        rootLayout.addView(footer)

        setContentView(rootLayout)
    }

    private fun createDpadButton(label: String, action: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 22f
            setBackgroundColor(Color.parseColor("#1a1a1a"))
            setTextColor(Color.parseColor("#00FF66"))
            layoutParams = LinearLayout.LayoutParams(160, 110).apply {
                setMargins(6, 6, 6, 6)
            }
            setOnClickListener { if (isPlaying && !isPaused) action() }
        }
    }

    private fun toggleGame() {
        if (!isPlaying) {
            startGame()
        } else {
            stopGame()
        }
    }

    private fun startGame() {
        isPlaying = true
        isPaused = false
        score = 0
        scoreTextView.text = "SCORE: $score"
        currentDirection = Direction.RIGHT
        nextDirection = Direction.RIGHT
        startButton.text = "END GAME"
        startButton.setBackgroundColor(Color.parseColor("#FF3333"))
        pauseButton.isEnabled = true
        pauseButton.text = "PAUSE"

        snake.clear()
        snake.add(Point(10, 10))
        snake.add(Point(9, 10))
        snake.add(Point(8, 10))

        spawnFood()
        handler.post(gameRunnable)
    }

    private fun stopGame() {
        isPlaying = false
        isPaused = false
        handler.removeCallbacks(gameRunnable)
        startButton.text = "START GAME"
        startButton.setBackgroundColor(Color.parseColor("#00FF66"))
        pauseButton.isEnabled = false
        pauseButton.text = "PAUSE"
        gameView.invalidate()
    }

    private fun togglePause() {
        if (!isPlaying) return
        isPaused = !isPaused
        if (isPaused) {
            pauseButton.text = "RESUME"
            handler.removeCallbacks(gameRunnable)
        } else {
            pauseButton.text = "PAUSE"
            handler.post(gameRunnable)
        }
        gameView.invalidate()
    }

    private fun spawnFood() {
        val cols = gameView.columns
        val rows = gameView.rows
        if (cols <= 0 || rows <= 0) return

        var valid = false
        while (!valid) {
            food.x = rng.nextInt(cols)
            food.y = rng.nextInt(rows)
            valid = true
            for (p in snake) {
                if (p.x == food.x && p.y == food.y) {
                    valid = false
                    break
                }
            }
        }
    }

    private fun updateGame() {
        currentDirection = nextDirection
        val head = snake[0]
        val newHead = Point(head.x, head.y)

        when (currentDirection) {
            Direction.UP -> newHead.y -= 1
            Direction.DOWN -> newHead.y += 1
            Direction.LEFT -> newHead.x -= 1
            Direction.RIGHT -> newHead.x += 1
        }

        val cols = gameView.columns
        val rows = gameView.rows

        if (newHead.x < 0 || newHead.x >= cols || newHead.y < 0 || newHead.y >= rows) {
            gameOver()
            return
        }

        for (p in snake) {
            if (p.x == newHead.x && p.y == newHead.y) {
                gameOver()
                return
            }
        }

        snake.add(0, newHead)

        if (newHead.x == food.x && newHead.y == food.y) {
            score += 10
            scoreTextView.text = "SCORE: $score"
            if (score > highScore) {
                highScore = score
                highScoreTextView.text = "BEST: $highScore"
                sharedPrefs.edit().putInt("high_score", highScore).apply()
            }
            spawnFood()
        } else {
            snake.removeAt(snake.size - 1)
        }
    }

    private fun gameOver() {
        stopGame()
    }

    inner class GameView(context: Context) : View(context) {
        private val paint = Paint()
        private val cardRect = RectF()
        var columns = 20
        var rows = 20
        private var cellSize = 0f

        init {
            setBackgroundColor(Color.BLACK)
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            cellSize = w.toFloat() / columns
            rows = (h.toFloat() / cellSize).toInt()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            cardRect.set(0f, 0f, width.toFloat(), height.toFloat())
            paint.color = Color.parseColor("#111111")
            paint.style = Paint.Style.FILL
            canvas.drawRoundRect(cardRect, 16f, 16f, paint)

            paint.color = Color.parseColor("#222222")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            canvas.drawRoundRect(cardRect, 16f, 16f, paint)

            if (isPlaying) {
                paint.style = Paint.Style.FILL
                paint.color = Color.parseColor("#FF0055")
                canvas.drawCircle(
                    food.x * cellSize + cellSize / 2f,
                    food.y * cellSize + cellSize / 2f,
                    cellSize / 2.5f,
                    paint
                )

                for (i in snake.indices) {
                    paint.color = if (i == 0) Color.parseColor("#00FF66") else Color.parseColor("#00AA44")
                    val p = snake[i]
                    cardRect.set(
                        p.x * cellSize + 2f,
                        p.y * cellSize + 2f,
                        (p.x + 1) * cellSize - 2f,
                        (p.y + 1) * cellSize - 2f
                    )
                    canvas.drawRoundRect(cardRect, 8f, 8f, paint)
                }

                if (isPaused) {
                    paint.color = Color.parseColor("#AA000000")
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

                    paint.color = Color.parseColor("#00FFFF")
                    paint.textSize = 64f
                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText("PAUSED", width / 2f, height / 2f, paint)
                }
            } else {
                paint.color = Color.parseColor("#00FF66")
                paint.textSize = 56f
                paint.textAlign = Paint.Align.CENTER
                paint.typeface = android.graphics.Typeface.DEFAULT_BOLD
                canvas.drawText("SNACK GAME", width / 2f, height / 2f - 40f, paint)

                paint.color = Color.parseColor("#888888")
                paint.textSize = 32f
                canvas.drawText("Press Start to Play", width / 2f, height / 2f + 30f, paint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isPlaying || isPaused) return super.onTouchEvent(event)

        if (event.action == MotionEvent.ACTION_DOWN) {
            val x = event.x
            val y = event.y
            val head = snake[0]
            val headX = head.x * gameView.cellSize + gameView.cellSize / 2f
            val headY = head.y * gameView.cellSize + gameView.cellSize / 2f

            val dx = x - headX
            val dy = y - headY

            if (Math.abs(dx) > Math.abs(dy)) {
                if (dx > 0 && currentDirection != Direction.LEFT) {
                    nextDirection = Direction.RIGHT
                } else if (dx < 0 && currentDirection != Direction.RIGHT) {
                    nextDirection = Direction.LEFT
                }
            } else {
                if (dy > 0 && currentDirection != Direction.UP) {
                    nextDirection = Direction.DOWN
                } else if (dy < 0 && currentDirection != Direction.DOWN) {
                    nextDirection = Direction.UP
                }
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    override fun onPause() {
        super.onPause()
        if (isPlaying && !isPaused) {
            togglePause()
        }
    }
}