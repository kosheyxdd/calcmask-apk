package com.android.calc.helper

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var display: TextView
    private var expr = ""
    private var tapCount = 0
    private var lastTap = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        display = findViewById(R.id.tvDisplay)

        val buttons = mapOf(
            R.id.btn0 to "0", R.id.btn1 to "1", R.id.btn2 to "2",
            R.id.btn3 to "3", R.id.btn4 to "4", R.id.btn5 to "5",
            R.id.btn6 to "6", R.id.btn7 to "7", R.id.btn8 to "8",
            R.id.btn9 to "9", R.id.btnPlus to "+", R.id.btnMinus to "-",
            R.id.btnMul to "*", R.id.btnDiv to "/", R.id.btnDot to "."
        )
        buttons.forEach { (id, v) ->
            findViewById<Button>(id).setOnClickListener { expr += v; update() }
        }
        findViewById<Button>(R.id.btnC).setOnClickListener { expr = ""; update() }
        findViewById<Button>(R.id.btnEq).setOnClickListener {
            val now = SystemClock.elapsedRealtime()
            if (now - lastTap < 3000) tapCount++ else tapCount = 1
            lastTap = now
            if (tapCount >= 7) {
                tapCount = 0
                startActivity(Intent(this, SecretActivity::class.java))
                return@setOnClickListener
            }
            try {
                val result = CalculatorParser(expr).parse()
                expr = if (result == result.toLong().toDouble()) result.toLong().toString() else result.toString()
                update()
            } catch (e: Exception) { display.text = "Err" }
        }
    }

    private fun update() { display.text = expr.ifEmpty { "0" } }
}

class CalculatorParser(private val s: String) {
    private var pos = 0
    fun parse(): Double = parseExpr()
    private fun parseExpr(): Double {
        var v = parseTerm()
        while (pos < s.length) when (s[pos]) {
            '+' -> { pos++; v += parseTerm() }
            '-' -> { pos++; v -= parseTerm() }
            else -> return v
        }
        return v
    }
    private fun parseTerm(): Double {
        var v = parseFactor()
        while (pos < s.length) when (s[pos]) {
            '*' -> { pos++; v *= parseFactor() }
            '/' -> { pos++; v /= parseFactor() }
            else -> return v
        }
        return v
    }
    private fun parseFactor(): Double {
        if (s[pos] == '(') { pos++; val v = parseExpr(); pos++; return v }
        var neg = false
        if (s[pos] == '-') { neg = true; pos++ }
        val start = pos
        while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
        val v = s.substring(start, pos).toDouble()
        return if (neg) -v else v
    }
}
