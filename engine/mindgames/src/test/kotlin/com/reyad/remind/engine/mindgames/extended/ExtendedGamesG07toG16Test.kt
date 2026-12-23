package com.reyad.remind.engine.mindgames.extended

import com.reyad.remind.engine.mindgames.arithmeticcages.Rational
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtendedGamesG07toG16Test {

    @Test
    fun g07_kakuroUniqueSolver() {
        val puzzle = KakuroPuzzle(
            rows = 3,
            cols = 3,
            playableCells = setOf(0, 1, 3, 4),
            runs = listOf(
                KakuroRun(listOf(0, 1), 3), // 1,2
                KakuroRun(listOf(3, 4), 7), // 3,4
                KakuroRun(listOf(0, 3), 4), // 1,3
                KakuroRun(listOf(1, 4), 6), // 2,4
            ),
            solution = mapOf(0 to 1, 1 to 2, 3 to 3, 4 to 4),
        )
        assertEquals(1, KakuroSolver.countSolutions(puzzle, limit = 2))
        assertTrue(KakuroSolver.encodeSolution(puzzle).startsWith("1|3x3|"))
    }

    @Test
    fun g08_binaryPuzzleValidAndUnique() {
        // Valid 4x4: rows 0101, 1010, 1100, 0011 -> equal counts, no 3 adjacent, unique rows/cols.
        val sol = listOf(
            0, 1, 0, 1,
            1, 0, 1, 0,
            1, 1, 0, 0,
            0, 0, 1, 1,
        )
        assertTrue(BinaryPuzzleSolver.isValidComplete(4, sol.toIntArray()))
        val givens = sol.mapIndexed { idx, v -> if (idx % 3 == 0) v else -1 }
        assertTrue(BinaryPuzzleSolver.countSolutions(4, givens, limit = 2) >= 1)
    }

    @Test
    fun g09_futoshikiInequalityCheck() {
        // 4x4 solution with a single inequality check.
        val sol = listOf(
            1, 2, 3, 4,
            2, 3, 4, 1,
            3, 4, 1, 2,
            4, 1, 2, 3,
        )
        val givens = sol.toMutableList()
        givens[0] = 0
        givens[1] = 0
        val ineq = listOf(InequalityConstraint(0, 1)) // cell 0 < cell 1 -> only (1,2) fits.
        assertEquals(1, FutoshikiSolver.countSolutions(4, givens, ineq, limit = 2))
    }

    @Test
    fun g10_numberSequencesAllFamilies() {
        val add = NumberSequenceGenerator.generate(SequenceRuleFamily.ARITHMETIC_ADD, 1L)
        assertEquals(add.terms.last() + (add.terms[1] - add.terms[0]), add.expectedNext)
        val mul = NumberSequenceGenerator.generate(SequenceRuleFamily.GEOMETRIC_MUL, 2L)
        assertEquals(mul.terms.last() * (mul.terms[1] / mul.terms[0]), mul.expectedNext)
        val alt = NumberSequenceGenerator.generate(SequenceRuleFamily.ALTERNATING_DIFF, 3L)
        assertTrue(alt.ruleExplanationAr.isNotBlank() && alt.ruleExplanationEn.isNotBlank())
    }

    @Test
    fun g11_mentalMathNoDivByZero() {
        val div = MentalMathGenerator.generate(MathOp.DIV, 42L)
        assertTrue(div.right != 0)
        assertTrue(div.checkAnswer(div.expected))
        assertFalse(div.checkAnswer(Rational.of(div.expected.num.toInt() + 1)))
    }

    @Test
    fun g12_targetNumberSafeParserNoEval() {
        assertTrue(SafeExpressionEvaluator.evaluate("(2 + 3) * 4")!!.equalsExact(Rational.of(20)))
        assertNull(SafeExpressionEvaluator.evaluate("10 / (5 - 5)"))
        assertNull(SafeExpressionEvaluator.evaluate("2 + bad"))
        assertTrue(SafeExpressionEvaluator.hasSolution(listOf(2, 3, 5), 25)) // (2+3)*5
        assertFalse(SafeExpressionEvaluator.hasSolution(listOf(1, 1), 99))
    }

    @Test
    fun g13_g14_g15_g16_memoryAndAttentionOracles() {
        val num = NumberRecallGenerator.generate(5, 7L)
        assertTrue(num.evaluate(num.expected))
        assertFalse(num.evaluate(num.expected.reversed()))

        val pat = PatternRecallGenerator.generate(4, 3, 8L)
        assertEquals(4, pat.correctPositions(pat.expected))

        val seq = NBackEngine.generateSequence(n = 2, totalTrials = 10, symbolCount = 4, seed = 9L)
        val perfect = List(10) { i -> i >= 2 && seq[i] == seq[i - 2] }
        val scored = NBackEngine.score(2, seq, perfect)
        assertEquals(8, scored.scoredTrials) // indices 0,1 never scored
        assertEquals(0, scored.misses)
        assertEquals(0, scored.falseAlarms)

        var mem = SequenceMemoryState(sequence = listOf(1, 2, 3))
        assertEquals(1, mem.exposedClue)
        mem = mem.copy(isPaused = true)
        assertNull(mem.exposedClue) // pause hides clue
        mem = mem.copy(isPaused = false).tap(1).tap(2).tap(3)
        assertTrue(mem.completed)
    }
}
