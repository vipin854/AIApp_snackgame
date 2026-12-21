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
    private val rng