package com.reyad.remind.engine.mindgames.extended

import com.reyad.remind.core.gameapi.SeededRandom
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.arithmeticcages.Rational

// ── G11 Mental Math ──────────────────────────────────────────────────────────

public enum class MathOp(public val symbol: String) {
    ADD("+"),
    SUB("-"),
    MUL("*"),
    DIV("/"),
}

public data class MentalMathProblem(
    val left: Int,
    val right: Int,
    val op: MathOp,
    val expected: Rational,
) {
    init {
        if (op == MathOp.DIV) require(right != 0) { "Division by zero prohibited" }
    }

    public fun checkAnswer(answer: Rational): Boolean = expected.equalsExact(answer)
}

public object MentalMathGenerator {
    public val GAME_ID: GameId = GameId("mental_math")
    public const val CODEC_VERSION: Int = 1

    public fun generate(op: MathOp, seed: Long, maxOperand: Int = 20): MentalMathProblem {
        val rng = SeededRandom(seed)
        val a = 1 + rng.nextInt(maxOperand)
        val b = 1 + rng.nextInt(maxOperand)
        return when (op) {
            MathOp.ADD -> MentalMathProblem(a, b, op, Rational.of(a + b))
            MathOp.SUB -> MentalMathProblem(a, b, op, Rational.of(a - b))
            MathOp.MUL -> MentalMathProblem(a, b, op, Rational.of(a * b))
            MathOp.DIV -> {
                val safeB = b.coerceAtLeast(1)
                MentalMathProblem(a * safeB, safeB, op, Rational.of(a))
            }
        }
    }
}

// ── G12 Target Number (Safe expression parser, NO eval) ──────────────────────

public object SafeExpressionEvaluator {
    public val GAME_ID: GameId = GameId("target_number")
    public const val CODEC_VERSION: Int = 1

    /**
     * Pure recursive-descent arithmetic expression parser supporting + - * / and parentheses.
     * Returns null on malformed syntax or division by zero.
     */
    public fun evaluate(expression: String): Rational? {
        val tokens = tokenize(expression) ?: return null
        val parser = Parser(tokens)
        val value = parser.parseExpr() ?: return null
        return if (parser.isAtEnd()) value.normalized() else null
    }

    /** Proves at least one solution combining [operands] to reach [target] using + - * /. */
    public fun hasSolution(operands: List<Int>, target: Int): Boolean {
        val targetRat = Rational.of(target)
        fun dfs(nums: List<Rational>): Boolean {
            if (nums.size == 1) return nums[0].equalsExact(targetRat)
            for (i in nums.indices) {
                for (j in i + 1 until nums.size) {
                    val rest = nums.filterIndexed { idx, _ -> idx != i && idx != j }
                    val a = nums[i]
                    val b = nums[j]
                    val candidates = buildList {
                        add(Rational(a.num * b.den + b.num * a.den, a.den * b.den).normalized())
                        add(Rational(a.num * b.den - b.num * a.den, a.den * b.den).normalized())
                        add(Rational(b.num * a.den - a.num * b.den, a.den * b.den).normalized())
                        add(Rational(a.num * b.num, a.den * b.den).normalized())
                        if (b.num != 0L) add(Rational(a.num * b.den, a.den * b.num).normalized())
                        if (a.num != 0L) add(Rational(b.num * a.den, b.den * a.num).normalized())
                    }
                    for (c in candidates) {
                        if (dfs(rest + c)) return true
                    }
                }
            }
            return false
        }
        return operands.size in 1..6 && dfs(operands.map { Rational.of(it) })
    }

    private fun tokenize(input: String): List<String>? {
        val out = mutableListOf<String>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isWhitespace() -> i++
                ch.isDigit() -> {
                    val start = i
                    while (i < input.length && input[i].isDigit()) i++
                    out.add(input.substring(start, i))
                }
                ch in "+-*/()" -> {
                    out.add(ch.toString())
                    i++
                }
                else -> return null
            }
        }
        return out
    }

    private class Parser(private val tokens: List<String>) {
        private var pos = 0
        fun isAtEnd(): Boolean = pos == tokens.size
        private fun peek(): String? = tokens.getOrNull(pos)

        fun parseExpr(): Rational? {
            var left = parseTerm() ?: return null
            while (peek() == "+" || peek() == "-") {
                val op = tokens[pos++]
                val right = parseTerm() ?: return null
                left = if (op == "+") {
                    Rational(left.num * right.den + right.num * left.den, left.den * right.den).normalized()
                } else {
                    Rational(left.num * right.den - right.num * left.den, left.den * right.den).normalized()
                }
            }
            return left
        }

        private fun parseTerm(): Rational? {
            var left = parseFactor() ?: return null
            while (peek() == "*" || peek() == "/") {
                val op = tokens[pos++]
                val right = parseFactor() ?: return null
                left = if (op == "*") {
                    Rational(left.num * right.num, left.den * right.den).normalized()
                } else {
                    if (right.num == 0L) return null
                    Rational(left.num * right.den, left.den * right.num).normalized()
                }
            }
            return left
        }

        private fun parseFactor(): Rational? {
            val tok = peek() ?: return null
            return if (tok == "(") {
                pos++
                val inner = parseExpr() ?: return null
                if (peek() != ")") return null
                pos++
                inner
            } else {
                val n = tok.toLongOrNull() ?: return null
                pos++
                Rational(n, 1L)
            }
        }
    }
}

// ── G13 Number Recall ────────────────────────────────────────────────────────

public data class OrderedRecallTrial<T>(
    val expected: List<T>,
    val exposureMs: Long,
    val accessibleTextMode: Boolean = false,
) {
    public fun evaluate(submitted: List<T>): Boolean = expected == submitted
    public fun correctPositions(submitted: List<T>): Int =
        expected.indices.count { i -> i < submitted.size && expected[i] == submitted[i] }
}

public object NumberRecallGenerator {
    public val GAME_ID: GameId = GameId("number_recall")
    public const val CODEC_VERSION: Int = 1

    public fun generate(length: Int, seed: Long, exposureMs: Long = 2000L): OrderedRecallTrial<Int> {
        require(length in 2..15) { "length must be in 2..15" }
        val rng = SeededRandom(seed)
        return OrderedRecallTrial(
            expected = List(length) { rng.nextInt(10) },
            exposureMs = exposureMs,
        )
    }
}

// ── G14 Pattern Recall ───────────────────────────────────────────────────────

public enum class RecallShape { CIRCLE, SQUARE, TRIANGLE, DIAMOND, STAR, HEXAGON }

public object PatternRecallGenerator {
    public val GAME_ID: GameId = GameId("pattern_recall")
    public const val CODEC_VERSION: Int = 1

    public fun generate(length: Int, variety: Int, seed: Long, exposureMs: Long = 2500L): OrderedRecallTrial<RecallShape> {
        require(length in 2..15) { "length must be in 2..15" }
        require(variety in 2..RecallShape.entries.size) { "invalid variety" }
        val rng = SeededRandom(seed)
        val shapes = RecallShape.entries.take(variety)
        return OrderedRecallTrial(
            expected = List(length) { shapes[rng.nextInt(shapes.size)] },
            exposureMs = exposureMs,
        )
    }
}

// ── G15 N-Back-style ─────────────────────────────────────────────────────────

public data class NBackTrialResult(
    val hits: Int,
    val misses: Int,
    val falseAlarms: Int,
    val correctRejections: Int,
    val scoredTrials: Int,
)

public object NBackEngine {
    public val GAME_ID: GameId = GameId("n_back")
    public const val CODEC_VERSION: Int = 1

    /** Generates a deterministic sequence of length [totalTrials] with target match ratio. */
    public fun generateSequence(n: Int, totalTrials: Int, symbolCount: Int, seed: Long): List<Int> {
        require(n in 1..3) { "n must be in 1..3" }
        require(totalTrials > n) { "totalTrials must exceed n" }
        require(symbolCount >= 2) { "symbolCount must be >= 2" }
        val rng = SeededRandom(seed)
        val seq = MutableList(totalTrials) { rng.nextInt(symbolCount) }
        // Ensure balanced matches after position n.
        for (i in n until totalTrials) {
            val shouldMatch = (i - n) % 2 == 0
            seq[i] = if (shouldMatch) {
                seq[i - n]
            } else {
                var alt = rng.nextInt(symbolCount)
                if (alt == seq[i - n]) alt = (alt + 1) % symbolCount
                alt
            }
        }
        return seq
    }

    /** Never scores indices < n. */
    public fun score(n: Int, sequence: List<Int>, userSaidMatch: List<Boolean>): NBackTrialResult {
        require(sequence.size == userSaidMatch.size) { "Length mismatch" }
        var hits = 0
        var misses = 0
        var fa = 0
        var cr = 0
        for (i in n until sequence.size) {
            val isMatch = sequence[i] == sequence[i - n]
            val claimed = userSaidMatch[i]
            when {
                isMatch && claimed -> hits++
                isMatch && !claimed -> misses++
                !isMatch && claimed -> fa++
                else -> cr++
            }
        }
        return NBackTrialResult(hits, misses, fa, cr, sequence.size - n)
    }
}

// ── G16 Sequence Memory ──────────────────────────────────────────────────────

public data class SequenceMemoryState(
    val sequence: List<Int>,
    val userPrefix: List<Int> = emptyList(),
    val isPaused: Boolean = false,
    val exposureIndex: Int = 0,
    val failed: Boolean = false,
    val completed: Boolean = false,
) {
    init {
        require(sequence.size in 2..15) { "sequence length must be in 2..15" }
    }

    /** Pause never exposes the next clue. */
    public val exposedClue: Int?
        get() = if (isPaused || exposureIndex !in sequence.indices) null else sequence[exposureIndex]

    public fun tap(symbol: Int): SequenceMemoryState {
        if (isPaused || failed || completed) return this
        val nextIdx = userPrefix.size
        if (nextIdx >= sequence.size) return this
        if (sequence[nextIdx] != symbol) {
            return copy(failed = true)
        }
        val nextPrefix = userPrefix + symbol
        return copy(
            userPrefix = nextPrefix,
            completed = nextPrefix.size == sequence.size,
        )
    }
}
