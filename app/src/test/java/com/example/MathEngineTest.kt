package com.example

import com.example.domain.math.MathEngine
import com.example.domain.math.MathResult
import com.example.domain.math.UnitCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MathEngineTest {

    @Test
    fun `scientific arithmetic and functions evaluate accurately`() {
        val r1 = MathEngine.evaluateScientific("2 + 3 * 4 - 2^3")
        assertTrue(r1 is MathResult.Success)
        assertEquals("6", (r1 as MathResult.Success).formatted)

        val r2 = MathEngine.evaluateScientific("sin(30) + sqrt(16)", degreeMode = true)
        assertTrue(r2 is MathResult.Success)
        assertEquals("4.5", (r2 as MathResult.Success).formatted)

        val r3 = MathEngine.evaluateScientific("5!")
        assertTrue(r3 is MathResult.Success)
        assertEquals("120", (r3 as MathResult.Success).formatted)
    }

    @Test
    fun `division by zero and invalid domain return clean error`() {
        val divZero = MathEngine.evaluateScientific("10 / (5 - 5)")
        assertTrue(divZero is MathResult.Error)

        val negSqrt = MathEngine.evaluateScientific("sqrt(-9)")
        assertTrue(negSqrt is MathResult.Error)
    }

    @Test
    fun `percentage calculator handles all three modes`() {
        val p0 = MathEngine.calculatePercentage(0, 25.0, 200.0)
        assertEquals(50.0, (p0 as MathResult.Success).numericValue!!, 1e-6)

        val p1 = MathEngine.calculatePercentage(1, 45.0, 90.0)
        assertEquals(50.0, (p1 as MathResult.Success).numericValue!!, 1e-6)

        val p2 = MathEngine.calculatePercentage(2, 80.0, 100.0)
        assertEquals(25.0, (p2 as MathResult.Success).numericValue!!, 1e-6)
    }

    @Test
    fun `algebra evaluation handles implicit multiplication and variables`() {
        val res = MathEngine.evaluateAlgebra("3x^2 + 2x - 5", xValue = 2.0)
        assertTrue(res is MathResult.Success)
        assertEquals(11.0, (res as MathResult.Success).numericValue!!, 1e-6)
    }

    @Test
    fun `linear and quadratic solvers handle real double and complex roots`() {
        val lin = MathEngine.solveLinearEquation(2.0, 4.0, 10.0)
        assertEquals(3.0, (lin as MathResult.Success).numericValue!!, 1e-6)

        val qReal = MathEngine.solveQuadraticEquation(1.0, -5.0, 6.0)
        assertTrue((qReal as MathResult.Success).formatted.contains("3"))
        assertTrue(qReal.formatted.contains("2"))

        val qComplex = MathEngine.solveQuadraticEquation(1.0, 0.0, 4.0)
        assertTrue((qComplex as MathResult.Success).formatted.contains("2i"))
    }

    @Test
    fun `unit converter converts length temperature and data`() {
        val len = MathEngine.convertUnit(UnitCategory.LENGTH, 2.5, "km", "m")
        assertEquals(2500.0, (len as MathResult.Success).numericValue!!, 1e-6)

        val temp = MathEngine.convertUnit(UnitCategory.TEMPERATURE, 100.0, "C", "F")
        assertEquals(212.0, (temp as MathResult.Success).numericValue!!, 1e-6)

        val belowAbsZero = MathEngine.convertUnit(UnitCategory.TEMPERATURE, -300.0, "C", "K")
        assertTrue(belowAbsZero is MathResult.Error)

        val data = MathEngine.convertUnit(UnitCategory.DATA, 1.0, "GB", "MB")
        assertEquals(1024.0, (data as MathResult.Success).numericValue!!, 1e-6)
    }
}
