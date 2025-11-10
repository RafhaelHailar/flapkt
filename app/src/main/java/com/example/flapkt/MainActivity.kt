package com.example.flapkt

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.*
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private val pipes = mutableListOf<MutableMap<String, Any>>()
    private lateinit var mainContainer: ConstraintLayout

    private var score = 0
    private var isGameOver = false

    private val gravity = 8.0
    private var playerVelocityY = 0.0
    private var playerTop = 0.0

    private var spawnPipeTime = 15.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        mainContainer = findViewById(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainContainer) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        mainContainer.post {
            val layoutWidth = mainContainer.width
            val layoutHeight = mainContainer.height

            startGame(layoutWidth,layoutHeight)
            mainContainer.setOnClickListener {
                playerVelocityY = -gravity * 10
            }
        }
    }

    private fun updatePlayer() {
        playerVelocityY += gravity
        playerVelocityY *= 0.9
        playerTop += playerVelocityY

        val set = ConstraintSet()
        set.clone(mainContainer)
        set.connect(R.id.player, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, playerTop.toInt())
        set.applyTo(mainContainer)
    }

    private fun createPipeView(height: Int): View {
        return View(this@MainActivity).apply {
            id = View.generateViewId()
            layoutParams = ConstraintLayout.LayoutParams(
                (80 * resources.displayMetrics.density).toInt(),
                height,
            )
            setBackgroundColor(Color.GREEN)
        }
    }

    private fun generatePipes(layoutWidth: Int, layoutHeight: Int) {
        val pipeSpace = 600

        val topHeight = (Random.nextInt(100,500) * resources.displayMetrics.density).toInt()
        val topView = createPipeView(topHeight)
        topView.x = layoutWidth.toFloat()
        mainContainer.addView(topView)

        val bottomHeight = layoutHeight - topHeight
        val bottomView = createPipeView(bottomHeight)
        bottomView.x = layoutWidth.toFloat()
        mainContainer.addView(bottomView)

        pipes.add(mutableMapOf(
            "top" to topView,
            "bottom" to bottomView,
            "playerPassed" to false
        ))

        val newSet = ConstraintSet()
        newSet.clone(mainContainer)
        newSet.connect(topView.id, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, 0)
        newSet.connect(bottomView.id, ConstraintSet.TOP, ConstraintSet.PARENT_ID, ConstraintSet.TOP, topHeight + pipeSpace)
        newSet.applyTo(mainContainer)
    }

    private fun updatePipes() {
        val pipeSpeed = 8
        for (pipe in pipes) {
            val topPipe = pipe["top"] as View
            val bottomPipe = pipe["bottom"] as View
            topPipe.x -= pipeSpeed
            bottomPipe.x -= pipeSpeed
        }
    }

    private fun boxCollision(a: View,b: View): Boolean {
        val aLeft = a.x
        val aRight = a.x + a.width
        val aTop = a.y
        val aBottom = a.y + a.height

        val bLeft = b.x
        val bRight = b.x + b.width
        val bTop = b.y
        val bBottom = b.y + b.height

        return aLeft < bRight && aRight > bLeft && aTop < bBottom && aBottom > bTop
    }

    private fun boxCollision(a: View, b: List<Float>): Boolean {
        val aLeft = a.x
        val aRight = a.x + a.width
        val aTop = a.y
        val aBottom = a.y + a.height

        val bLeft = b[0]
        val bRight = b[1]
        val bTop = b[2]
        val bBottom = b[3]

        return aLeft < bRight && aRight > bLeft && aTop < bBottom && aBottom > bTop
    }

    private fun checkForCollisions(layoutHeight: Int) {
        val player = findViewById<View>(R.id.player)
        var playerColor = Color.RED

        for (pipe in pipes) {
            val topPipe = pipe["top"] as View
            val bottomPipe = pipe["bottom"] as View

            val pipesSpaceBetween = listOf(
                topPipe.x,
                topPipe.x + topPipe.width,
                topPipe.height.toFloat(),
                topPipe.height + (bottomPipe.y - (topPipe.y + topPipe.height)))

            if (!(pipe["playerPassed"] as Boolean) && boxCollision(player, pipesSpaceBetween)) {
                pipe["playerPassed"] = true
                score++
            }

            if (playerTop > layoutHeight + player.height || boxCollision(player,topPipe) || boxCollision(player, bottomPipe)) {
                playerColor = Color.BLUE
                isGameOver = true
            }
        }
        player.setBackgroundColor(playerColor)
    }

    private fun startGame(layoutWidth: Int, layoutHeight: Int) {
         CoroutineScope(Dispatchers.Main).launch {
            while (isActive) {
                if (spawnPipeTime <= 0.0) {
                    generatePipes(layoutWidth,layoutHeight)
                    spawnPipeTime = 30.0
                } else
                    spawnPipeTime -= 0.1
                updatePlayer()
                updatePipes()
                checkForCollisions(layoutHeight)

                findViewById<TextView>(R.id.scoreView).text = getString(R.string.score_text,score)

                if (isGameOver) {val intent = Intent(this@MainActivity, GameOverActivity::class.java)
                    intent.putExtra("score", score)
                    startActivity(intent)
                    this@MainActivity.finish()
                    this.cancel()

                    return@launch
                }

                delay(16)
            }
        }
    }
}