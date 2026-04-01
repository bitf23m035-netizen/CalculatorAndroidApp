package com.calculator.app.parser

import com.calculator.app.utils.CalculatorConstants
import java.math.BigDecimal
import java.math.MathContext
import java.util.Stack

/**
 * Safe expression parser using Shunting-Yard algorithm.
 * Supports: + - * / % unary-minus ( )
 * Uses BigDecimal for precision (0.1+0.2 = 0.3 exactly).
 */
class ExpressionParser {

    sealed class Result {
        data class Success(val value: BigDecimal) : Result()
        data class Error(val message: String)     : Result()
    }

    fun evaluate(expression: String): Result {
        if (expression.isBlank()) return Result.Error(CalculatorConstants.ERROR_INVALID)
        return try {
            val tokens = tokenize(expression.trim())
            val rpn    = shuntingYard(tokens)
            val value  = evalRPN(rpn)
            Result.Success(value)
        } catch (e: CalcException) {
            Result.Error(e.message ?: CalculatorConstants.ERROR_INVALID)
        } catch (e: Exception) {
            Result.Error(CalculatorConstants.ERROR_INVALID)
        }
    }

    // ── Tokenizer ──────────────────────────────────────────────

    private fun tokenize(expr: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < expr.length) {
            val c = expr[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val sb = StringBuilder()
                    var dots = 0
                    while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) {
                        if (expr[i] == '.') {
                            dots++
                            if (dots > 1) throw CalcException(CalculatorConstants.ERROR_INVALID)
                        }
                        sb.append(expr[i++])
                    }
                    val s = sb.toString()
                    if (s == ".") throw CalcException(CalculatorConstants.ERROR_INVALID)
                    tokens += Token.Num(BigDecimal(s))
                }
                c == '+' -> { tokens += Token.Op(Op.ADD); i++ }
                c == '-' -> {
                    val unary = tokens.isEmpty() || tokens.last() is Token.Op || tokens.last() == Token.LP
                    tokens += if (unary) Token.Unary else Token.Op(Op.SUB)
                    i++
                }
                c == '*' || c == '×' -> { tokens += Token.Op(Op.MUL); i++ }
                c == '/' || c == '÷' -> { tokens += Token.Op(Op.DIV); i++ }
                c == '%'             -> { tokens += Token.Op(Op.MOD); i++ }
                c == '('             -> { tokens += Token.LP; i++ }
                c == ')'             -> { tokens += Token.RP; i++ }
                else -> throw CalcException(CalculatorConstants.ERROR_INVALID)
            }
        }
        return tokens
    }

    // ── Shunting-Yard (infix → RPN) ────────────────────────────

    private fun shuntingYard(tokens: List<Token>): List<Token> {
        val out   = mutableListOf<Token>()
        val stack = Stack<Token>()

        for (t in tokens) {
            when (t) {
                is Token.Num   -> out += t
                is Token.Unary -> stack.push(t)
                is Token.Op    -> {
                    while (stack.isNotEmpty() &&
                           stack.peek() != Token.LP &&
                           stack.peek() is Token.Op &&
                           prec(stack.peek()) >= prec(t)) {
                        out += stack.pop()
                    }
                    stack.push(t)
                }
                Token.LP -> stack.push(t)
                Token.RP -> {
                    var found = false
                    while (stack.isNotEmpty()) {
                        val top = stack.pop()
                        if (top == Token.LP) { found = true; break }
                        out += top
                    }
                    if (!found) throw CalcException(CalculatorConstants.ERROR_INVALID)
                    if (stack.isNotEmpty() && stack.peek() is Token.Unary) out += stack.pop()
                }
            }
        }
        while (stack.isNotEmpty()) {
            val top = stack.pop()
            if (top == Token.LP) throw CalcException(CalculatorConstants.ERROR_INVALID)
            out += top
        }
        return out
    }

    // ── RPN Evaluator ──────────────────────────────────────────

    private fun evalRPN(tokens: List<Token>): BigDecimal {
        val stack = Stack<BigDecimal>()
        for (t in tokens) {
            when (t) {
                is Token.Num -> stack.push(t.value)
                is Token.Unary -> {
                    if (stack.isEmpty()) throw CalcException(CalculatorConstants.ERROR_INVALID)
                    stack.push(stack.pop().negate())
                }
                is Token.Op -> {
                    if (stack.size < 2) throw CalcException(CalculatorConstants.ERROR_INVALID)
                    val b = stack.pop(); val a = stack.pop()
                    stack.push(apply(t.op, a, b))
                }
                else -> throw CalcException(CalculatorConstants.ERROR_INVALID)
            }
        }
        if (stack.size != 1) throw CalcException(CalculatorConstants.ERROR_INVALID)
        val result = stack.pop()
        val d = result.toDouble()
        if (!d.isFinite())         throw CalcException(CalculatorConstants.ERROR_TOO_LARGE)
        if (result.abs() > BigDecimal("1e15")) throw CalcException(CalculatorConstants.ERROR_TOO_LARGE)
        return result
    }

    private fun apply(op: Op, a: BigDecimal, b: BigDecimal): BigDecimal = when (op) {
        Op.ADD -> a.add(b)
        Op.SUB -> a.subtract(b)
        Op.MUL -> a.multiply(b)
        Op.DIV -> {
            if (b.compareTo(BigDecimal.ZERO) == 0) throw CalcException(CalculatorConstants.ERROR_DIV_ZERO)
            a.divide(b, MathContext.DECIMAL128)
        }
        Op.MOD -> {
            if (b.compareTo(BigDecimal.ZERO) == 0) throw CalcException(CalculatorConstants.ERROR_DIV_ZERO)
            a.remainder(b)
        }
    }

    private fun prec(t: Token): Int = when {
        t is Token.Op && (t.op == Op.ADD || t.op == Op.SUB) -> 1
        t is Token.Op -> 2
        t is Token.Unary -> 3
        else -> -1
    }
}

// ── Token model ────────────────────────────────────────────────

sealed class Token {
    data class Num(val value: BigDecimal) : Token()
    data class Op(val op: com.calculator.app.parser.Op) : Token()
    object Unary : Token()
    object LP    : Token()
    object RP    : Token()
}

enum class Op { ADD, SUB, MUL, DIV, MOD }

class CalcException(msg: String) : Exception(msg)
