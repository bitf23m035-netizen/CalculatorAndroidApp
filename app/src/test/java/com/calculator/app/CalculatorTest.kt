package com.calculator.app

import com.calculator.app.engine.CalculatorEngine
import com.calculator.app.parser.ExpressionParser
import com.calculator.app.utils.CalculatorConstants
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

class CalculatorTest {

    private lateinit var engine: CalculatorEngine
    private lateinit var parser: ExpressionParser

    @Before
    fun setup() {
        engine = CalculatorEngine()
        parser = ExpressionParser()
    }

    // ── Parser direct tests ──────────────────────────────────────

    @Test fun `5 plus 3 equals 8`() = assertOk("5+3", "8")
    @Test fun `5 minus 10 equals neg5`() = assertOk("5-10", "-5")
    @Test fun `5 times 0 equals 0`() = assertOk("5*0", "0")
    @Test fun `10 div 4 equals 2_5`() = assertOk("10/4", "2.5")
    @Test fun `5 div 0 error`() = assertErr("5/0", CalculatorConstants.ERROR_DIV_ZERO)
    @Test fun `0_1 plus 0_2 equals 0_3`() = assertOk("0.1+0.2", "0.3")
    @Test fun `brackets (5+3)x2 equals 16`() = assertOk("(5+3)*2", "16")
    @Test fun `nested brackets`() = assertOk("((2+3)*(4-1))", "15")
    @Test fun `negative unary`() = assertOk("-5*3", "-15")
    @Test fun `long chain`() = assertOk("1+2+3+4+5+6+7+8+9+10", "55")
    @Test fun `empty error`() { assertTrue(parser.evaluate("") is ExpressionParser.Result.Error) }
    @Test fun `operator at end error`() { assertTrue(parser.evaluate("5+") is ExpressionParser.Result.Error) }
    @Test fun `double decimal error`() { assertTrue(parser.evaluate("5..2") is ExpressionParser.Result.Error) }
    @Test fun `mismatched parens error`() { assertTrue(parser.evaluate("(5+3") is ExpressionParser.Result.Error) }
    @Test fun `5 plus plus 6 error`() { assertTrue(parser.evaluate("5++6") is ExpressionParser.Result.Error) }
    @Test fun `percent mod`() = assertOk("10%3", "1")

    // ── Engine button tests ──────────────────────────────────────

    @Test fun `engine basic add`() {
        type("5"); engine.onOperator("+"); type("3"); engine.onEquals()
        assertEquals("8", engine.result); assertFalse(engine.isError)
    }

    @Test fun `engine division by zero`() {
        type("7"); engine.onOperator("÷"); type("0"); engine.onEquals()
        assertTrue(engine.isError)
        assertEquals(CalculatorConstants.ERROR_DIV_ZERO, engine.result)
    }

    @Test fun `engine 0_1 plus 0_2`() {
        engine.onDigit("0"); engine.onDecimal(); engine.onDigit("1")
        engine.onOperator("+")
        engine.onDigit("0"); engine.onDecimal(); engine.onDigit("2")
        engine.onEquals()
        assertEquals("0.3", engine.result)
    }

    @Test fun `engine bracket expression`() {
        // (5+3)*2
        // We build: 5+3 first then multiply — engine handles via expression string
        engine.onDigit("5"); engine.onOperator("+"); engine.onDigit("3")
        engine.onOperator("×"); engine.onDigit("2"); engine.onEquals()
        // Without brackets: 5+3×2 = 11 (operator precedence)
        assertEquals("11", engine.result)
    }

    @Test fun `engine consecutive operators replaced`() {
        type("5"); engine.onOperator("+"); engine.onOperator("×")
        type("3"); engine.onEquals()
        // + replaced by ×, so 5×3=15
        assertEquals("15", engine.result)
    }

    @Test fun `engine double decimal ignored`() {
        engine.onDigit("5"); engine.onDecimal(); engine.onDecimal(); engine.onDigit("2")
        assertEquals("5.2", engine.expression)
    }

    @Test fun `engine no leading zeros`() {
        engine.onDigit("0"); engine.onDigit("0"); engine.onDigit("7")
        assertFalse(engine.expression.startsWith("00"))
    }

    @Test fun `engine backspace works`() {
        type("123"); engine.onBackspace()
        assertEquals("12", engine.expression)
    }

    @Test fun `engine AC resets`() {
        type("99"); engine.onOperator("+"); type("1"); engine.onEquals()
        engine.onAC()
        assertEquals("", engine.expression); assertEquals("0", engine.result)
    }

    @Test fun `engine chain after equals`() {
        type("5"); engine.onOperator("+"); type("3"); engine.onEquals()
        engine.onOperator("+"); type("2"); engine.onEquals()
        assertEquals("10", engine.result)
    }

    @Test fun `engine empty equals noop`() {
        engine.onEquals()
        assertEquals("0", engine.result); assertFalse(engine.isError)
    }

    @Test fun `engine large expression no crash`() {
        repeat(10) { type("9"); engine.onOperator("+") }
        type("9"); engine.onEquals()
        assertFalse("Should not crash on long expression", engine.isError)
    }

    // ── Helpers ──────────────────────────────────────────────────

    private fun type(s: String) = s.forEach { engine.onDigit(it.toString()) }

    private fun assertOk(expr: String, expected: String) {
        val r = parser.evaluate(expr)
        assertTrue("Expected Success for '$expr' but got $r", r is ExpressionParser.Result.Success)
        val actual   = (r as ExpressionParser.Result.Success).value.stripTrailingZeros()
        val exp      = BigDecimal(expected).stripTrailingZeros()
        assertEquals("$expr → expected $expected", 0, exp.compareTo(actual))
    }

    private fun assertErr(expr: String, msg: String) {
        val r = parser.evaluate(expr)
        assertTrue("Expected Error for '$expr' but got $r", r is ExpressionParser.Result.Error)
        assertEquals(msg, (r as ExpressionParser.Result.Error).message)
    }
}
