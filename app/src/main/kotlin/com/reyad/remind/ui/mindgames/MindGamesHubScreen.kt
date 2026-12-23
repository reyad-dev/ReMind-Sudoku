package com.reyad.remind.ui.mindgames

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.adaptive.PracticeRecord
import com.reyad.remind.ui.GameCells
import com.reyad.remind.ui.GameGlyph

enum class MiniGameCategory(@param:StringRes val titleRes: Int) {
    LOGIC(R.string.games_cat_logic),
    MEMORY(R.string.games_cat_memory),
    ATTENTION(R.string.games_cat_attention),
}

enum class MiniGameId(
    storageId: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val category: MiniGameCategory,
) {
    CODE_BREAKER("code_breaker", R.string.game_code_breaker, R.string.game_code_breaker_desc, MiniGameCategory.LOGIC),
    ARITHMETIC_CAGES("arithmetic_cages", R.string.game_arithmetic_cages, R.string.game_arithmetic_cages_desc, MiniGameCategory.LOGIC),
    NONOGRAM("nonogram", R.string.game_nonogram, R.string.game_nonogram_desc, MiniGameCategory.LOGIC),
    HANOI("tower_of_hanoi", R.string.game_hanoi, R.string.game_hanoi_desc, MiniGameCategory.LOGIC),
    LOGIC_GRID("logic_grid", R.string.game_logic_grid, R.string.game_logic_grid_desc, MiniGameCategory.LOGIC),
    KAKURO("kakuro", R.string.game_kakuro, R.string.game_kakuro_desc, MiniGameCategory.LOGIC),
    BINARY_PUZZLE("binary_puzzle", R.string.game_binary_puzzle, R.string.game_binary_puzzle_desc, MiniGameCategory.LOGIC),
    FUTOSHIKI("futoshiki", R.string.game_futoshiki, R.string.game_futoshiki_desc, MiniGameCategory.LOGIC),
    NUMBER_SEQUENCES("number_sequences", R.string.game_number_seq, R.string.game_number_seq_desc, MiniGameCategory.LOGIC),
    MENTAL_MATH("mental_math", R.string.game_mental_math, R.string.game_mental_math_desc, MiniGameCategory.LOGIC),
    TARGET_NUMBER("target_number", R.string.game_target_number, R.string.game_target_number_desc, MiniGameCategory.LOGIC),
    SHAPE_REASONING("shape_reasoning", R.string.game_shape_reasoning, R.string.game_shape_reasoning_desc, MiniGameCategory.LOGIC),
    MIXED_LOGIC("mixed_logic_challenge", R.string.game_mixed_logic, R.string.game_mixed_logic_desc, MiniGameCategory.LOGIC),
    MEMORY_MATRIX("memory_matrix", R.string.game_memory_matrix, R.string.game_memory_matrix_desc, MiniGameCategory.MEMORY),
    NUMBER_RECALL("number_recall", R.string.game_number_recall, R.string.game_number_recall_desc, MiniGameCategory.MEMORY),
    PATTERN_RECALL("pattern_recall", R.string.game_pattern_recall, R.string.game_pattern_recall_desc, MiniGameCategory.MEMORY),
    N_BACK("n_back", R.string.game_n_back, R.string.game_n_back_desc, MiniGameCategory.MEMORY),
    SEQUENCE_MEMORY("sequence_memory", R.string.game_sequence_memory, R.string.game_sequence_memory_desc, MiniGameCategory.MEMORY),
    STROOP("color_word_interference", R.string.game_stroop, R.string.game_stroop_desc, MiniGameCategory.ATTENTION),
    VISUAL_SEARCH("visual_search", R.string.game_visual_search, R.string.game_visual_search_desc, MiniGameCategory.ATTENTION),
    NUMBER_HUNT("number_hunt", R.string.game_number_hunt, R.string.game_number_hunt_desc, MiniGameCategory.ATTENTION),
    FIND_DIFFERENCE("find_difference", R.string.game_find_difference, R.string.game_find_difference_desc, MiniGameCategory.ATTENTION),
    SELECTIVE_ATTENTION("selective_attention", R.string.game_selective_attention, R.string.game_selective_attention_desc, MiniGameCategory.ATTENTION),
    CHESS_TACTICS("chess_tactics", R.string.game_chess_tactics, R.string.game_chess_tactics_desc, MiniGameCategory.ATTENTION),
    SLIDING_CARS("sliding_cars", R.string.game_sliding_cars, R.string.game_sliding_cars_desc, MiniGameCategory.ATTENTION),
    SOKOBAN("sokoban", R.string.game_sokoban, R.string.game_sokoban_desc, MiniGameCategory.ATTENTION),
    ROUTE_PLANNING("route_planning", R.string.game_route_planning, R.string.game_route_planning_desc, MiniGameCategory.ATTENTION),
    MENTAL_ROTATION("mental_rotation", R.string.game_mental_rotation, R.string.game_mental_rotation_desc, MiniGameCategory.ATTENTION),
    TANGRAM("tangram", R.string.game_tangram, R.string.game_tangram_desc, MiniGameCategory.ATTENTION),
    CONNECT_PATHS("connect_paths", R.string.game_connect_paths, R.string.game_connect_paths_desc, MiniGameCategory.ATTENTION),
    ;

    /** Id of the matching engine. Results are stored under it, so it must stay stable. */
    val gameId = GameId(storageId)
}

@Composable
fun MindGamesHubScreen(
    viewModel: MindGamesViewModel,
    activeGame: MiniGameId?,
    onSelectGame: (MiniGameId?) -> Unit,
) {
    // Set while a part of the mixed challenge is open, so Back returns to the challenge.
    var challengePart by rememberSaveable { mutableStateOf<MiniGameId?>(null) }
    if (activeGame == null) {
        MindGamesLibrary(onSelect = onSelectGame)
    } else {
        val onBack = {
            onSelectGame(if (activeGame == challengePart) MiniGameId.MIXED_LOGIC else null)
            challengePart = null
        }
        val onOpenPart = { part: MiniGameId ->
            challengePart = part
            onSelectGame(part)
        }
        BackHandler(onBack = onBack)
        val history by viewModel.history.collectAsStateWithLifecycle()
        val playedToday = history.orEmpty().gamesFinishedOn(viewModel.today().toEpochDay())
        val host = remember(viewModel, activeGame) { viewModel.hostFor(activeGame.gameId) }
        // A new game starts at the top, not at the library's scroll position.
        val scroll = key(activeGame) { rememberScrollState() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(R.drawable.ic_back),
                        contentDescription = stringResource(R.string.games_back_to_library),
                    )
                }
                Text(
                    stringResource(activeGame.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                GameGlyph(activeGame, Modifier.size(40.dp))
            }
            Text(
                stringResource(activeGame.descRes),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            CompositionLocalProvider(LocalRoundHost provides host) {
                when (activeGame) {
                    MiniGameId.CODE_BREAKER -> CodeBreakerMiniScreen()
                    MiniGameId.ARITHMETIC_CAGES -> ArithmeticCagesMiniScreen()
                    MiniGameId.NONOGRAM -> NonogramMiniScreen()
                    MiniGameId.HANOI -> HanoiMiniScreen()
                    MiniGameId.LOGIC_GRID -> LogicGridMiniScreen()
                    MiniGameId.KAKURO -> KakuroMiniScreen()
                    MiniGameId.BINARY_PUZZLE -> BinaryPuzzleMiniScreen()
                    MiniGameId.FUTOSHIKI -> FutoshikiMiniScreen()
                    MiniGameId.MENTAL_MATH -> MentalMathMiniScreen()
                    MiniGameId.NUMBER_SEQUENCES -> NumberSequencesMiniScreen()
                    MiniGameId.TARGET_NUMBER -> TargetNumberMiniScreen()
                    MiniGameId.SHAPE_REASONING -> ShapeReasoningMiniScreen()
                    MiniGameId.MIXED_LOGIC -> MixedLogicChallengeMiniScreen(playedToday, onOpenPart)
                    MiniGameId.MEMORY_MATRIX -> MemoryMatrixMiniScreen()
                    MiniGameId.NUMBER_RECALL -> NumberRecallMiniScreen()
                    MiniGameId.PATTERN_RECALL -> PatternRecallMiniScreen()
                    MiniGameId.N_BACK -> NBackMiniScreen()
                    MiniGameId.SEQUENCE_MEMORY -> SequenceMemoryMiniScreen()
                    MiniGameId.STROOP -> StroopMiniScreen()
                    MiniGameId.VISUAL_SEARCH -> VisualSearchMiniScreen()
                    MiniGameId.NUMBER_HUNT -> NumberHuntMiniScreen()
                    MiniGameId.FIND_DIFFERENCE -> FindDifferenceMiniScreen()
                    MiniGameId.SELECTIVE_ATTENTION -> SelectiveAttentionMiniScreen()
                    MiniGameId.CHESS_TACTICS -> ChessTacticsMiniScreen()
                    MiniGameId.SLIDING_CARS -> SlidingCarsMiniScreen()
                    MiniGameId.SOKOBAN -> SokobanMiniScreen()
                    MiniGameId.ROUTE_PLANNING -> RoutePlanningMiniScreen()
                    MiniGameId.MENTAL_ROTATION -> MentalRotationMiniScreen()
                    MiniGameId.TANGRAM -> TangramMiniScreen()
                    MiniGameId.CONNECT_PATHS -> ConnectPathsMiniScreen()
                }
            }
        }
    }
}

@Composable
private fun MindGamesLibrary(onSelect: (MiniGameId) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                stringResource(R.string.games_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                stringResource(R.string.games_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        MiniGameCategory.entries.forEach { category ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(
                    stringResource(category.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.semantics { heading() },
                )
                GameCells(MiniGameId.entries.filter { it.category == category }, onSelect = onSelect)
            }
        }
    }
}

internal fun List<PracticeRecord>.gamesFinishedOn(epochDay: Long): Set<MiniGameId> {
    val ids = filter { it.epochDay == epochDay && it.completed }.mapTo(HashSet()) { it.gameId }
    return MiniGameId.entries.filterTo(HashSet()) { it.gameId in ids }
}
