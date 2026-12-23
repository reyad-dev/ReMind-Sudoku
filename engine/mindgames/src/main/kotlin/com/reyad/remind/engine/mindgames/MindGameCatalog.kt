package com.reyad.remind.engine.mindgames

import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.gameapi.GameDefinition
import com.reyad.remind.core.gameapi.GameRegistry
import com.reyad.remind.engine.mindgames.arithmeticcages.ArithmeticCagesEngine
import com.reyad.remind.engine.mindgames.codebreaker.CodeBreakerEngine
import com.reyad.remind.engine.mindgames.hanoi.HanoiEngine
import com.reyad.remind.engine.mindgames.logicgrid.LogicGridEngine
import com.reyad.remind.engine.mindgames.memorymatrix.MemoryMatrixEngine
import com.reyad.remind.engine.mindgames.nonogram.NonogramEngine

/** Central registry and category directory for the first six mind games (G01–G06, M4-08). */
public object MindGameCatalog {
    public val registry: GameRegistry = GameRegistry.of(
        CodeBreakerEngine.registered(),
        ArithmeticCagesEngine.registered(),
        NonogramEngine.registered(),
        MemoryMatrixEngine.registered(),
        HanoiEngine.registered(),
        LogicGridEngine.registered(),
    )

    public fun groupedByCategory(): Map<GameCategory, List<GameDefinition>> =
        registry.definitions.groupBy { it.category }

    public fun catalogIds(): List<String> =
        registry.definitions.map { it.catalogId }
}
