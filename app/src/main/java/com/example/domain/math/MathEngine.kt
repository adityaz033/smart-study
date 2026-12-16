package com.example.domain.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

sealed interface MathResult {
    data class Success(val formatted: String, val numericValue: Double? = null) : MathResult
    data class Error(val message: String) : MathResult
}

enum class UnitCategory(val label: String, val units: List<UnitDef>) {
    LENGTH(
        "Length",
        listOf(
            UnitDef("m", "Meter", 1.0),
            UnitDef("km", "Kilometer", 1000.0),
            UnitDef("cm", "Centimeter", 0.01),
            UnitDef("mm", "Millimeter", 0.001),
            UnitDef("mi", "Mile", 1609.344),
            UnitDef("ft", "Foot", 0.3048),
            UnitDef("in", "Inch", 0.0254)
        )
    ),
    MASS(
        "Mass",
        listOf(
            UnitDef("kg", "Kilogram", 1.0),
            UnitDef("g", "Gram", 0.001),
            UnitDef("mg", "Milligram", 1e-6),
            UnitDef("lb", "Pound", 0.45359237),
            UnitDef("oz", "Ounce", 0.028349523125)
        )
    ),
    TEMPERATURE(
        "Temperature",
        listOf(
            UnitDef("C", "Celsius", 1.0),
            UnitDef("F", "Fahrenheit", 1.0),
            UnitDef("K", "Kelvin", 1.0)
        )
    ),
    TIME(
        "Time",
        listOf(
            UnitDef("s", "Second", 1.0),
            UnitDef("min", "Minute", 60.0),
            UnitDef("hr", "Hour", 3600.0),
            UnitDef("day", "Day", 86400.0)
        )
    ),
    DATA(
        "Data",
        listOf(
            UnitDef("B", "Byte", 1.0),
            UnitDef("KB", "Kilobyte (1024)", 1024.0),
            UnitDef("MB", "Megabyte", 1024.0 * 1024.0),
            UnitDef("GB", "Gigabyte", 1024.0 * 1024.0 * 1024.0)
        )
    ),
    SPEED(
        "Speed",
        listOf(
            UnitDef("m/s", "Meters/sec", 1.0),
            UnitDef("km/h", "Kilometers/hr", 1.0 / 3.6),
            UnitDef("mph", "Miles/hr", 0.44704)
        )
    )
}

data class UnitDef(val symbol: String, val name: String, val toBaseFactor: Double)

object MathEngine {

    fun formatNumber(v: Double): String {
        if (v.isNaN() || v.isInfinite()) return "Undefined"
        val rounded = round(v * 1e10) / 1e10
        return if (abs(rounded - rounded.toLong()) < 1e-10 && abs(rounded) < 1e15) {
            rounded.toLong().toString()
        } else {
            val s = "%.10f".format(rounded).trimEnd('0').trimEnd('.')
            if (s == "-0") "0" else s
        }
    }

    fun evaluateScientific(expression: String, degreeMode: Boolean = true): MathResult {
        val clean = expression.trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
            .replace("π", "pi")
        if (clean.isBlank()) return MathResult.Error("Enter an expression")
        return try {
            val value = Parser(clean, emptyMap(), degreeMode).parse()
            if (value.isNaN() || value.isInfinite()) {
                MathResult.Error("Undefined result (division by zero or out of domain)")
            } else {
                MathResult.Success(formatNumber(value), value)
            }
        } catch (e: IllegalArgumentException) {
            MathResult.Error(e.message ?: "Invalid expression")
        } catch (_: Exception) {
            MathResult.Error("Malformed expression")
        }
    }

    fun calculatePercentage(mode: Int, a: Double, b: Double): MathResult {
        return when (mode) {
            // Mode 0: What is A% of B?
            0 -> {
                val res = (a / 100.0) * b
                MathResult.Success("${formatNumber(a)}% of ${formatNumber(b)} = ${formatNumber(res)}", res)
            }
            // Mode 1: A is what % of B?
            1 -> {
                if (abs(b) < 1e-12) MathResult.Error("Cannot divide by zero")
                else {
                    val res = (a / b) * 100.0
                    MathResult.Success("${formatNumber(a)} is ${formatNumber(res)}% of ${formatNumber(b)}", res)
                }
            }
            // Mode 2: Percentage change from A to B
            else -> {
                if (abs(a) < 1e-12) MathResult.Error("Initial value cannot be zero")
                else {
                    val res = ((b - a) / abs(a)) * 100.0
                    val prefix = if (res >= 0) "+" else ""
                    MathResult.Success("Change: $prefix${formatNumber(res)}%", res)
                }
            }
        }
    }

    fun evaluateAlgebra(expression: String, xValue: Double, yValue: Double = 0.0): MathResult {
        val clean = expression.trim()
            .replace("×", "*")
            .replace("÷", "/")
            .replace("−", "-")
        if (clean.isBlank()) return MathResult.Error("Enter an algebraic expression (e.g. 3*x^2 + 2*x - 5)")
        return try {
            val inserted = insertImplicitMultiplication(clean)
            val vars = mapOf("x" to xValue, "y" to yValue)
            val value = Parser(inserted, vars, degreeMode = false).parse()
            if (value.isNaN() || value.isInfinite()) {
                MathResult.Error("Undefined at x=${formatNumber(xValue)}")
            } else {
                MathResult.Success("Value = ${formatNumber(value)}", value)
            }
        } catch (e: IllegalArgumentException) {
            MathResult.Error(e.message ?: "Invalid algebraic expression")
        } catch (_: Exception) {
            MathResult.Error("Malformed algebraic expression")
        }
    }

    fun solveLinearEquation(a: Double, b: Double, c: Double): MathResult {
        // Solves a*x + b = c
        if (abs(a) < 1e-12) {
            return if (abs(b - c) < 1e-12) {
                MathResult.Success("Infinite solutions (identity)")
            } else {
                MathResult.Error("No solution (contradiction)")
            }
        }
        val x = (c - b) / a
        return MathResult.Success("x = ${formatNumber(x)}", x)
    }

    fun solveQuadraticEquation(a: Double, b: Double, c: Double): MathResult {
        // Solves a*x^2 + b*x + c = 0
        if (abs(a) < 1e-12) {
            return solveLinearEquation(b, c, 0.0)
        }
        val d = b * b - 4.0 * a * c
        return when {
            d > 1e-12 -> {
                val r1 = (-b + sqrt(d)) / (2.0 * a)
                val r2 = (-b - sqrt(d)) / (2.0 * a)
                MathResult.Success("x₁ = ${formatNumber(r1)},  x₂ = ${formatNumber(r2)}")
            }
            abs(d) <= 1e-12 -> {
                val r = -b / (2.0 * a)
                MathResult.Success("x = ${formatNumber(r)} (double root)", r)
            }
            else -> {
                val real = -b / (2.0 * a)
                val imag = sqrt(-d) / abs(2.0 * a)
                MathResult.Success(
                    "x₁ = ${formatNumber(real)} + ${formatNumber(imag)}i\n" +
                        "x₂ = ${formatNumber(real)} - ${formatNumber(imag)}i"
                )
            }
        }
    }

    fun convertUnit(category: UnitCategory, value: Double, fromSymbol: String, toSymbol: String): MathResult {
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (fromSymbol) {
                "C" -> value
                "F" -> (value - 32.0) * 5.0 / 9.0
                "K" -> value - 273.15
                else -> return MathResult.Error("Unsupported temperature unit")
            }
            if (celsius < -273.15 - 1e-9) {
                return MathResult.Error("Below absolute zero (-273.15 °C)")
            }
            val out = when (toSymbol) {
                "C" -> celsius
                "F" -> celsius * 9.0 / 5.0 + 32.0
                "K" -> celsius + 273.15
                else -> return MathResult.Error("Unsupported temperature unit")
            }
            return MathResult.Success("${formatNumber(out)} $toSymbol", out)
        }
        val fromDef = category.units.firstOrNull { it.symbol == fromSymbol }
            ?: return MathResult.Error("Unknown unit: $fromSymbol")
        val toDef = category.units.firstOrNull { it.symbol == toSymbol }
            ?: return MathResult.Error("Unknown unit: $toSymbol")
        val base = value * fromDef.toBaseFactor
        val out = base / toDef.toBaseFactor
        return MathResult.Success("${formatNumber(out)} ${toDef.symbol}", out)
    }

    private fun insertImplicitMultiplication(expr: String): String {
        val sb = StringBuilder()
        for (i in expr.indices) {
            val c = expr[i]
            if (i > 0) {
                val prev = expr[i - 1]
                val prevIsNumOrClose = prev.isDigit() || prev == ')' || prev == 'x' || prev == 'y'
                val curIsVarOrOpen = c == '(' || c == 'x' || c == 'y'
                if (prevIsNumOrClose && curIsVarOrOpen && !prev.isLetter()) {
                    sb.append('*')
                } else if ((prev == 'x' || prev == 'y') && (c.isDigit() || c == '(' || c == 'x' || c == 'y')) {
                    sb.append('*')
                }
            }
            sb.append(c)
        }
        return sb.toString()
    }

    private class Parser(
        private val input: String,
        private val variables: Map<String, Double>,
        private val degreeMode: Boolean
    ) {
        private var pos = -1
        private var ch = -1

        private fun nextChar() {
            ch = if (++pos < input.length) input[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            while (ch == ' '.code) nextChar()
            if (pos < input.length) {
                throw IllegalArgumentException("Unexpected character: '${input[pos]}'")
            }
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                when {
                    eat('+'.code) -> x += parseTerm()
                    eat('-'.code) -> x -= parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                when {
                    eat('*'.code) -> x *= parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (abs(d) < 1e-15) throw IllegalArgumentException("Division by zero")
                        x /= d
                    }
                    eat('%'.code) -> {
                        val d = parseFactor()
                        if (abs(d) < 1e-15) throw IllegalArgumentException("Modulo by zero")
                        x %= d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()

            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing closing parenthesis")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = input.substring(startPos, pos).toDoubleOrNull()
                    ?: throw IllegalArgumentException("Invalid number")
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val name = input.substring(startPos, pos).lowercase()
                if (eat('('.code)) {
                    val arg = parseExpression()
                    if (!eat(')'.code)) throw IllegalArgumentException("Missing ')' after $name")
                    x = applyFunction(name, arg)
                } else {
                    x = when (name) {
                        "pi" -> PI
                        "e" -> Math.E
                        else -> variables[name]
                            ?: throw IllegalArgumentException("Unknown symbol: $name")
                    }
                }
            } else {
                throw IllegalArgumentException("Unexpected token")
            }

            while (eat('!'.code)) {
                if (x < 0 || x > 170 || abs(x - round(x)) > 1e-9) {
                    throw IllegalArgumentException("Factorial requires integer 0..170")
                }
                var fact = 1.0
                for (i in 2..round(x).toInt()) fact *= i
                x = fact
            }

            if (eat('^'.code)) {
                x = x.pow(parseFactor())
            }
            return x
        }

        private fun applyFunction(func: String, arg: Double): Double {
            val rad = if (degreeMode) Math.toRadians(arg) else arg
            return when (func) {
                "sin" -> sin(rad)
                "cos" -> cos(rad)
                "tan" -> {
                    val c = cos(rad)
                    if (abs(c) < 1e-12) throw IllegalArgumentException("tan undefined at this angle")
                    tan(rad)
                }
                "asin" -> {
                    if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("asin domain is [-1, 1]")
                    val r = asin(arg)
                    if (degreeMode) Math.toDegrees(r) else r
                }
                "acos" -> {
                    if (arg < -1.0 || arg > 1.0) throw IllegalArgumentException("acos domain is [-1, 1]")
                    val r = acos(arg)
                    if (degreeMode) Math.toDegrees(r) else r
                }
                "atan" -> {
                    val r = atan(arg)
                    if (degreeMode) Math.toDegrees(r) else r
                }
                "sqrt" -> {
                    if (arg < 0) throw IllegalArgumentException("sqrt of negative number")
                    sqrt(arg)
                }
                "log" -> {
                    if (arg <= 0) throw IllegalArgumentException("log domain is > 0")
                    log10(arg)
                }
                "ln" -> {
                    if (arg <= 0) throw IllegalArgumentException("ln domain is > 0")
                    ln(arg)
                }
                "exp" -> exp(arg)
                "abs" -> abs(arg)
                else -> throw IllegalArgumentException("Unsupported function: $func")
            }
        }
    }
}
