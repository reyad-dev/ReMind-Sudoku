package com.reyad.remind.engine.sudoku

import java.security.MessageDigest

/**
 * Canonical SHA-256 fingerprint of a puzzle's board shape and givens.
 * Independent of platform hash codes or object identity.
 */
public object ClueFingerprint {
    public fun of(spec: BoardSpec, givens: Grid): String {
        require(givens.spec == spec) { "Grid spec does not match BoardSpec" }
        val digest = MessageDigest.getInstance("SHA-256")
        val canonical = buildString {
            append(spec.size).append('x').append(spec.boxRows).append('x').append(spec.boxCols).append(':')
            spec.regions.forEach { append(it).append(',') }
            append(':')
            givens.values.forEach { append(it).append(',') }
        }
        return digest.digest(canonical.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }

    public fun of(puzzle: SudokuPuzzle): String = of(puzzle.givens.spec, puzzle.givens)
}
