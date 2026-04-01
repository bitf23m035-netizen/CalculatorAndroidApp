package com.calculator.app

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.calculator.app.engine.CalculatorEngine

class MainActivity : AppCompatActivity() {

    private val engine = CalculatorEngine()
    private lateinit var tvExpr   : TextView
    private lateinit var tvResult : TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvExpr   = findViewById(R.id.tvExpression)
        tvResult = findViewById(R.id.tvResult)

        wireAll()
        refresh()
    }

    private fun wireAll() {
        // Digits
        val digitIds = mapOf(
            R.id.btn0 to "0", R.id.btn1 to "1", R.id.btn2 to "2",
            R.id.btn3 to "3", R.id.btn4 to "4", R.id.btn5 to "5",
            R.id.btn6 to "6", R.id.btn7 to "7", R.id.btn8 to "8",
            R.id.btn9 to "9"
        )
        digitIds.forEach { (id, d) ->
            findViewById<Button>(id).setOnClickListener { haptic(it); engine.onDigit(d); refresh() }
        }

        // Dot
        findViewById<Button>(R.id.btnDot).setOnClickListener {
            haptic(it); engine.onDecimal(); refresh()
        }

        // Operators
        val opIds = mapOf(
            R.id.btnAdd      to "+",
            R.id.btnSubtract to "−",
            R.id.btnMultiply to "×",
            R.id.btnDivide   to "÷"
        )
        opIds.forEach { (id, op) ->
            findViewById<Button>(id).setOnClickListener { haptic(it); engine.onOperator(op); refresh() }
        }

        // Percent
        findViewById<Button>(R.id.btnPercent).setOnClickListener {
            haptic(it); engine.onPercent(); refresh()
        }

        // +/-
        findViewById<Button>(R.id.btnPlusMinus).setOnClickListener {
            haptic(it); engine.onToggleSign(); refresh()
        }

        // Backspace
        findViewById<Button>(R.id.btnBackspace).setOnClickListener {
            haptic(it); engine.onBackspace(); refresh()
        }

        // AC
        findViewById<Button>(R.id.btnAC).setOnClickListener {
            haptic(it); engine.onAC(); refresh()
        }

        // Equals
        findViewById<Button>(R.id.btnEquals).setOnClickListener {
            haptic(it); engine.onEquals(); refresh()
            bounceResult()
        }
    }

    private fun refresh() {
        tvExpr.text   = engine.expression
        tvResult.text = engine.result
        tvResult.setTextColor(
            if (engine.isError)
                ContextCompat.getColor(this, R.color.errorRed)
            else
                ContextCompat.getColor(this, R.color.resultText)
        )
        // Auto-shrink font for long results
        tvResult.textSize = when {
            engine.result.length > 14 -> 30f
            engine.result.length > 10 -> 42f
            else                      -> 52f
        }
    }

    private fun bounceResult() {
        ObjectAnimator.ofFloat(tvResult, "scaleX", 1f, 1.07f, 1f).apply { duration = 180 }.start()
        ObjectAnimator.ofFloat(tvResult, "scaleY", 1f, 1.07f, 1f).apply { duration = 180 }.start()
    }

    private fun haptic(v: View) =
        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
}
