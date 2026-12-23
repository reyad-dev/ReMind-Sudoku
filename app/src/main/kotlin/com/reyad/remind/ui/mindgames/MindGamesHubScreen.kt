package com.reyad.remind.ui.mindgames

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing

enum class MiniGameCategory(@param:StringRes val titleRes: Int) {
    LOGIC(R.string.games_cat_logic),
    MEMORY(R.string.games_cat_memory),
    ATTENTION(R.string.games_cat_attention),
}

enum class MiniGameId(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val category: MiniGameCategory,
) {
    CODE_BREAKER(R.string.game_code_breaker, R.string.game_code_breaker_desc, MiniGameCategory.LOGIC),
    ARITHMETIC_CAGES(R.string.game_arithmetic_cages, R.string.game_arithmetic_cages_desc, MiniGameCategory.LOGIC),
    NONOGRAM(R.string.game_nonogram, R.string.game_nonogram_desc, MiniGameCategory.LOGIC),
    HANOI(R.string.game_hanoi, R.string.game_hanoi_desc, MiniGameCategory.LOGIC),
    LOGIC_GRID(R.string.game_logic_grid, R.string.game_logic_grid_desc, MiniGameCategory.LOGIC),
    KAKURO(R.string.game_kakuro, R.string.game_kakuro_desc, MiniGameCategory.LOGIC),
    BINARY_PUZZLE(R.string.game_binary_puzzle, R.string.game_binary_puzzle_desc, MiniGameCategory.LOGIC),
    FUTOSHIKI(R.string.game_futoshiki, R.string.game_futoshiki_desc, MiniGameCategory.LOGIC),
    NUMBER_SEQUENCES(R.string.game_number_seq, R.string.game_number_seq_desc, MiniGameCategory.LOGIC),
    MENTAL_MATH(R.string.game_mental_math, R.string.game_mental_math_desc, MiniGameCategory.LOGIC),
    TARGET_NUMBER(R.string.game_target_number, R.string.game_target_number_desc, MiniGameCategory.LOGIC),
    SHAPE_REASONING(R.string.game_shape_reasoning, R.string.game_shape_reasoning_desc, MiniGameCategory.LOGIC),
    MIXED_LOGIC(R.string.game_mixed_logic, R.string.game_mixed_logic_desc, MiniGameCategory.LOGIC),
    MEMORY_MATRIX(R.string.game_memory_matrix, R.string.game_memory_matrix_desc, MiniGameCategory.MEMORY),
    NUMBER_RECALL(R.string.game_number_recall, R.string.game_number_recall_desc, MiniGameCategory.MEMORY),
    PATTERN_RECALL(R.string.game_pattern_recall, R.string.game_pattern_recall_desc, MiniGameCategory.MEMORY),
    N_BACK(R.string.game_n_back, R.string.game_n_back_desc, MiniGameCategory.MEMORY),
    SEQUENCE_MEMORY(R.string.game_sequence_memory, R.string.game_sequence_memory_desc, MiniGameCategory.MEMORY),
    STROOP(R.string.game_stroop, R.string.game_stroop_desc, MiniGameCategory.ATTENTION),
    VISUAL_SEARCH(R.string.game_visual_search, R.string.game_visual_search_desc, MiniGameCategory.ATTENTION),
    NUMBER_HUNT(R.string.game_number_hunt, R.string.game_number_hunt_desc, MiniGameCategory.ATTENTION),
    FIND_DIFFERENCE(R.string.game_find_difference, R.string.game_find_difference_desc, MiniGameCategory.ATTENTION),
    SELECTIVE_ATTENTION(R.string.game_selective_attention, R.string.game_selective_attention_desc, MiniGameCategory.ATTENTION),
    CHESS_TACTICS(R.string.game_chess_tactics, R.string.game_chess_tactics_desc, MiniGameCategory.ATTENTION),
    SLIDING_CARS(R.string.game_sliding_cars, R.string.game_sliding_cars_desc, MiniGameCategory.ATTENTION),
    SOKOBAN(R.string.game_sokoban, R.string.game_sokoban_desc, MiniGameCategory.ATTENTION),
    ROUTE_PLANNING(R.string.game_route_planning, R.string.game_route_planning_desc, MiniGameCategory.ATTENTION),
    MENTAL_ROTATION(R.string.game_mental_rotation, R.string.game_mental_rotation_desc, MiniGameCategory.ATTENTION),
    TANGRAM(R.string.game_tangram, R.string.game_tangram_desc, MiniGameCategory.ATTENTION),
    CONNECT_PATHS(R.string.game_connect_paths, R.string.game_connect_paths_desc, MiniGameCategory.ATTENTION),
}

@Composable
fun MindGamesHubScreen() {
    var activeGameName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeGame = activeGameName?.let { name -> MiniGameId.entries.firstOrNull { it.name == name } }

    if (activeGame == null) {
        MindGamesLibrary(onSelect = { activeGameName = it.name })
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(activeGame.titleRes),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() },
                )
                TextButton(onClick = { activeGameName = null }) {
                    Text(stringResource(R.string.games_back_to_library))
                }
            }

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
                MiniGameId.MIXED_LOGIC -> MixedLogicChallengeMiniScreen()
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

@Composable
private fun MindGamesLibrary(onSelect: (MiniGameId) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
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
            CategorySection(
                title = stringResource(category.titleRes),
                games = MiniGameId.entries.filter { it.category == category },
                onSelect = onSelect,
            )
        }
    }
}

@Composable
private fun CategorySection(
    title: String,
    games: List<MiniGameId>,
    onSelect: (MiniGameId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        games.forEach { game ->
            Card(
                onClick = { onSelect(game) },
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Text(stringResource(game.titleRes), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(game.descRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
