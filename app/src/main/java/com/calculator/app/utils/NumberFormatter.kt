package com.calculator.app.utils

import java.math.BigDecimal
import java.math.RoundingMode

object NumberFormatter {

    fun format(value: BigDecimal): String {
        val d = value.toDouble()
        if (d == 0.0) return "0"

        // Scale down to 10 decimal places then strip trailing zeros
        val rounded = value.setScale(10, RoundingMode.HALF_UP).stripTrailingZeros()
        val plain   = rounded.toPlainString()

        // If result has no dot and is too big for display, use scientific notation
        if (plain.replace("-","").replace(".","").length > 15) {
            return String.format("%.6e", d)
        }
        return plain
    }
}
