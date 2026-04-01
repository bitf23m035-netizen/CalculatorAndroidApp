package com.calculator.app.engine

import com.calculator.app.parser.ExpressionParser
import com.calculator.app.utils.CalculatorConstants
import com.calculator.app.utils.NumberFormatter

/**
 * CalculatorEngine — state machine for button inputs.
 *
 * Holds: expression (what user typed), result (live/final), isError flag.
 * Delegates all math to ExpressionParser.
 */
class CalculatorEngine {

    private val parser = ExpressionParser()

    var expression    : String  = ""  ; private set
    var result        : String  = "0" ; private set
    var isError       : Boolean = false ; private set
    private var justEvaled = false

    // ── Digit ────────────────────────────────────────────────────
    fun onDigit(d: String) {
        if (isError) reset()
        if (justEvaled) { expression = ""; justEvaled = false }
        if (expression.length >= CalculatorConstants.MAX_INPUT_LEN) return
        // No leading zeros: "0" + digit → replace
        if (expression == "0" && d != ".") { expression = d; liveEval(); return }
        expression += d
        liveEval()
    }

    // ── Decimal ──────────────────────────────────────────────────
    fun onDecimal() {
        if (isError) reset()
        if (justEvaled) { expression = "0"; justEvaled = false }
        // Find current number segment after last operator/paren
        val seg = expression.takeLastWhile { it.isDigit() || it == '.' }
        if (seg.contains('.')) return          // already has dot
        if (expression.isEmpty() || expression.last().isOp() || expression.last() == '(')
            expression += "0"
        expression += "."
        liveEval()
    }

    // ── Operator ─────────────────────────────────────────────────
    fun onOperator(op: String) {
        if (isError) reset()
        if (justEvaled) { expression = result; justEvaled = false }

        if (expression.isEmpty()) {
            if (op == "-") { expression = "-"; return }
            return
        }

        val last = expression.last()
        when {
            // Expression ends in two chars: digit/op then '-' → replace both
            expression.length >= 2 && last == '-' && expression[expression.length - 2].isOp() -> {
                if (op == "-") return        // already have trailing minus
                expression = expression.dropLast(2) + op
            }
            last.isOp() -> {
                if (op == "-") expression += op   // allow "5×-"
                else           expression = expression.dropLast(1) + op
            }
            else -> expression += op
        }
        liveEval()
    }

    // ── +/- toggle ───────────────────────────────────────────────
    fun onToggleSign() {
        if (isError) return
        if (expression.isEmpty() || expression == "0") return
        // If the whole expression is a plain number, negate it
        val normalized = normalize(expression)
        val r = parser.evaluate(normalized)
        if (r is ExpressionParser.Result.Success) {
            val negated = r.value.negate()
            val s = NumberFormatter.format(negated)
            expression = s
            result = s
        }
    }

    // ── Percent ──────────────────────────────────────────────────
    fun onPercent() {
        if (isError || expression.isEmpty()) return
        if (justEvaled) { expression = result; justEvaled = false }
        expression += "%"
        liveEval()
    }

    // ── Backspace ────────────────────────────────────────────────
    fun onBackspace() {
        if (isError) { reset(); return }
        if (justEvaled) { reset(); return }
        if (expression.isNotEmpty()) {
            expression = expression.dropLast(1)
            if (expression.isEmpty()) result = "0" else liveEval()
        }
    }

    // ── AC ───────────────────────────────────────────────────────
    fun onAC() {
        expression = ""; result = "0"; isError = false; justEvaled = false
    }

    // ── Equals ───────────────────────────────────────────────────
    fun onEquals() {
        if (isError || expression.isBlank()) return
        // Auto-close unclosed parens
        val open  = expression.count { it == '(' }
        val close = expression.count { it == ')' }
        val expr  = expression + ")".repeat((open - close).coerceAtLeast(0))
        val norm  = normalize(expr)
        when (val r = parser.evaluate(norm)) {
            is ExpressionParser.Result.Success -> {
                result     = NumberFormatter.format(r.value)
                isError    = false
                justEvaled = true
            }
            is ExpressionParser.Result.Error -> {
                result  = r.message
                isError = true
            }
        }
    }

    // ── Helpers ──────────────────────────────────────────────────

    /** Live preview while typing — silent on incomplete expressions */
    private fun liveEval() {
        if (expression.isBlank()) { result = "0"; return }
        val last = expression.last()
        if (last.isOp() || last == '(' || last == '.') return
        val open  = expression.count { it == '(' }
        val close = expression.count { it == ')' }
        val expr  = expression + ")".repeat((open - close).coerceAtLeast(0))
        val r = parser.evaluate(normalize(expr))
        if (r is ExpressionParser.Result.Success) {
            result  = NumberFormatter.format(r.value)
            isError = false
        }
    }

    private fun reset() { expression = ""; result = "0"; isError = false; justEvaled = false }

    /** Map display chars → parser chars */
    private fun normalize(e: String) = e.replace("×","*").replace("÷","/").replace("−","-")

    private fun Char.isOp() = this in "+-×÷−*/"
}
