package com.example.data.search

import com.example.data.model.InstantAnswer
import com.example.data.model.InstantAnswerKind
import java.text.DecimalFormat
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure Kotlin instant answer evaluator for math expressions and exact physical unit conversions.
 */
object InstantAnswerEngine {

  private val df = DecimalFormat("#,##0.######")

  private val PERCENT_OF_REGEX =
    Regex("^\\s*([0-9]+(?:\\.[0-9]+)?)\\s*%\\s+of\\s+([0-9]+(?:\\.[0-9]+)?)\\s*$", RegexOption.IGNORE_CASE)
  private val UNIT_REGEX =
    Regex(
      "^\\s*(-?[0-9]+(?:\\.[0-9]+)?)\\s*([a-zA-Z°]+)\\s+(?:to|in)\\s+([a-zA-Z°]+)\\s*$",
      RegexOption.IGNORE_CASE,
    )
  private val MATH_CHARS_REGEX = Regex("^[0-9+\\-*/^().,%\\s]|sqrt", RegexOption.IGNORE_CASE)

  fun evaluate(rawQuery: String): InstantAnswer? {
    val q = rawQuery.trim()
    if (q.isEmpty()) return null

    // 1. Percentage of query (e.g. "15% of 240")
    PERCENT_OF_REGEX.matchEntire(q)?.let { m ->
      val pct = m.groupValues[1].toDoubleOrNull() ?: return null
      val base = m.groupValues[2].toDoubleOrNull() ?: return null
      val ans = (pct / 100.0) * base
      return InstantAnswer(
        kind = InstantAnswerKind.CALCULATOR,
        title = df.format(ans),
        subtitle = "$q =",
        body = "${df.format(pct)}% × ${df.format(base)} = ${df.format(ans)}",
        expression = q,
        sourceLabel = "Zentro Calculator",
      )
    }

    // 2. Unit conversions (length, mass, temperature, data, speed)
    UNIT_REGEX.matchEntire(q)?.let { m ->
      val value = m.groupValues[1].toDoubleOrNull() ?: return null
      val from = m.groupValues[2].lowercase().removePrefix("°")
      val to = m.groupValues[3].lowercase().removePrefix("°")
      val converted = convertUnit(value, from, to)
      if (converted != null) {
        val (result, fromLabel, toLabel) = converted
        return InstantAnswer(
          kind = InstantAnswerKind.UNIT_CONVERTER,
          title = "${df.format(result)} $toLabel",
          subtitle = "${df.format(value)} $fromLabel =",
          body = "Exact conversion between $fromLabel and $toLabel",
          expression = q,
          sourceLabel = "Unit Converter",
        )
      }
    }

    // 3. Arithmetic expression (must contain an operator or sqrt and only safe tokens)
    val hasOperator =
      q.contains('+') ||
        q.contains('-') ||
        q.contains('*') ||
        q.contains('/') ||
        q.contains('^') ||
        q.contains("sqrt(", ignoreCase = true)
    if (hasOperator && MATH_CHARS_REGEX.containsMatchIn(q)) {
      val cleaned = q.replace(",", "").replace("×", "*").replace("÷", "/")
      if (cleaned.all { it.isDigit() || it in "+-*/^(). sqrtSQRT" }) {
        val value = safeEval(cleaned)
        if (value != null && !value.isNaN() && !value.isInfinite()) {
          return InstantAnswer(
            kind = InstantAnswerKind.CALCULATOR,
            title = df.format(value),
            subtitle = "$q =",
            body = "Instant calculation",
            expression = q,
            sourceLabel = "Zentro Calculator",
          )
        }
      }
    }

    return null
  }

  private fun convertUnit(value: Double, from: String, to: String): Triple<Double, String, String>? {
    // Temperature
    val tempResult: Double? =
      when (from to to) {
        "c" to "f", "celsius" to "fahrenheit" -> value * 9.0 / 5.0 + 32.0
        "f" to "c", "fahrenheit" to "celsius" -> (value - 32.0) * 5.0 / 9.0
        "c" to "k", "celsius" to "kelvin" -> value + 273.15
        "k" to "c", "kelvin" to "celsius" -> value - 273.15
        "f" to "k", "fahrenheit" to "kelvin" -> (value - 32.0) * 5.0 / 9.0 + 273.15
        "k" to "f", "kelvin" to "fahrenheit" -> (value - 273.15) * 9.0 / 5.0 + 32.0
        else -> null
      }
    if (tempResult != null) return Triple(tempResult, from.uppercase(), to.uppercase())

    // Length (to meters)
    val lengthToMeters =
      mapOf(
        "mm" to 0.001,
        "cm" to 0.01,
        "m" to 1.0,
        "meter" to 1.0,
        "meters" to 1.0,
        "km" to 1000.0,
        "kilometer" to 1000.0,
        "kilometers" to 1000.0,
        "in" to 0.0254,
        "inch" to 0.0254,
        "inches" to 0.0254,
        "ft" to 0.3048,
        "foot" to 0.3048,
        "feet" to 0.3048,
        "yd" to 0.9144,
        "yard" to 0.9144,
        "yards" to 0.9144,
        "mi" to 1609.344,
        "mile" to 1609.344,
        "miles" to 1609.344,
      )
    val lFrom = lengthToMeters[from]
    val lTo = lengthToMeters[to]
    if (lFrom != null && lTo != null) {
      return Triple(value * lFrom / lTo, from, to)
    }

    // Mass (to grams)
    val massToGrams =
      mapOf(
        "mg" to 0.001,
        "g" to 1.0,
        "gram" to 1.0,
        "grams" to 1.0,
        "kg" to 1000.0,
        "kilogram" to 1000.0,
        "kilograms" to 1000.0,
        "oz" to 28.349523125,
        "ounce" to 28.349523125,
        "ounces" to 28.349523125,
        "lb" to 453.59237,
        "lbs" to 453.59237,
        "pound" to 453.59237,
        "pounds" to 453.59237,
      )
    val mFrom = massToGrams[from]
    val mTo = massToGrams[to]
    if (mFrom != null && mTo != null) {
      return Triple(value * mFrom / mTo, from, to)
    }

    // Data storage (to bytes, binary)
    val dataToBytes =
      mapOf(
        "b" to 1.0,
        "kb" to 1024.0,
        "mb" to 1024.0 * 1024.0,
        "gb" to 1024.0 * 1024.0 * 1024.0,
        "tb" to 1024.0 * 1024.0 * 1024.0 * 1024.0,
      )
    val dFrom = dataToBytes[from]
    val dTo = dataToBytes[to]
    if (dFrom != null && dTo != null) {
      return Triple(value * dFrom / dTo, from.uppercase(), to.uppercase())
    }

    // Speed (to m/s)
    val speedToMs =
      mapOf(
        "kmh" to (1000.0 / 3600.0),
        "kph" to (1000.0 / 3600.0),
        "mph" to (1609.344 / 3600.0),
        "ms" to 1.0,
        "knot" to 0.514444,
        "knots" to 0.514444,
      )
    val sFrom = speedToMs[from]
    val sTo = speedToMs[to]
    if (sFrom != null && sTo != null) {
      return Triple(value * sFrom / sTo, from, to)
    }

    return null
  }

  private fun safeEval(expression: String): Double? {
    return try {
      object : Any() {
        var pos = -1
        var ch = 0

        fun nextChar() {
          ch = if (++pos < expression.length) expression[pos].code else -1
        }

        fun eat(charToEat: Int): Boolean {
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
          if (pos < expression.length) throw IllegalArgumentException("Unexpected char")
          return x
        }

        fun parseExpression(): Double {
          var x = parseTerm()
          while (true) {
            x =
              when {
                eat('+'.code) -> x + parseTerm()
                eat('-'.code) -> x - parseTerm()
                else -> return x
              }
          }
        }

        fun parseTerm(): Double {
          var x = parseFactor()
          while (true) {
            x =
              when {
                eat('*'.code) -> x * parseFactor()
                eat('/'.code) -> x / parseFactor()
                else -> return x
              }
          }
        }

        fun parseFactor(): Double {
          if (eat('+'.code)) return parseFactor()
          if (eat('-'.code)) return -parseFactor()
          var x: Double
          val startPos = pos
          if (eat('('.code)) {
            x = parseExpression()
            if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
          } else if ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) {
            while ((ch >= '0'.code && ch <= '9'.code) || ch == '.'.code) nextChar()
            x = expression.substring(startPos, pos).toDouble()
          } else if (ch >= 'a'.code && ch <= 'z'.code || ch >= 'A'.code && ch <= 'Z'.code) {
            while (ch >= 'a'.code && ch <= 'z'.code || ch >= 'A'.code && ch <= 'Z'.code) nextChar()
            val func = expression.substring(startPos, pos).lowercase()
            x = parseFactor()
            x =
              when (func) {
                "sqrt" -> sqrt(x)
                else -> throw IllegalArgumentException("Unknown function: $func")
              }
          } else {
            throw IllegalArgumentException("Unexpected: ${ch.toChar()}")
          }
          if (eat('^'.code)) x = x.pow(parseFactor())
          return x
        }
      }.parse()
    } catch (_: Exception) {
      null
    }
  }
}
