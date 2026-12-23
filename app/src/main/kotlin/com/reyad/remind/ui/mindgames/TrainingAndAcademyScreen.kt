package com.reyad.remind.ui.mindgames

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.adaptive.PlannerInputGame
import com.reyad.remind.engine.mindgames.adaptive.WorkoutBlockKind
import com.reyad.remind.engine.mindgames.adaptive.WorkoutDuration
import com.reyad.remind.engine.mindgames.adaptive.WorkoutPlanner
import com.reyad.remind.engine.sudoku.AcademyLesson
import com.reyad.remind.ui.GameGlyph
import com.reyad.remind.ui.LevelGlyph
import com.reyad.remind.ui.LocalDigitStyle
import com.reyad.remind.ui.labelRes
import java.time.LocalDate

@Composable
fun TrainingHubScreen(onOpenGame: (MiniGameId) -> Unit) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                stringResource(R.string.training_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                stringResource(R.string.training_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                label = { Text(stringResource(R.string.training_tab_plan)) },
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                label = { Text(stringResource(R.string.training_tab_academy)) },
            )
        }

        if (selectedTab == 0) {
            WorkoutPlannerSection(onOpenGame)
        } else {
            SudokuAcademySection()
        }
    }
}

@Composable
private fun WorkoutPlannerSection(onOpenGame: (MiniGameId) -> Unit) {
    var selectedDuration by remember { mutableStateOf(WorkoutDuration.STANDARD_30) }
    val samplePool = remember {
        listOf(
            PlannerInputGame(GameId("mental_math"), GameCategory.CALCULATION, practiceCount = 2, isDueReview = false, isHighEffort = false, nextFingerprint = "fp-mm"),
            PlannerInputGame(GameId("code_breaker"), GameCategory.DEDUCTION, practiceCount = 1, isDueReview = true, isHighEffort = false, nextFingerprint = "fp-cb"),
            PlannerInputGame(GameId("logic_grid"), GameCategory.LOGIC, practiceCount = 0, isDueReview = false, isHighEffort = true, nextFingerprint = "fp-lg"),
            PlannerInputGame(GameId("memory_matrix"), GameCategory.MEMORY, practiceCount = 1, isDueReview = true, isHighEffort = false, nextFingerprint = "fp-mem"),
            PlannerInputGame(GameId("route_planning"), GameCategory.PLANNING, practiceCount = 0, isDueReview = false, isHighEffort = true, nextFingerprint = "fp-rp"),
        )
    }
    val today = remember { LocalDate.now().toString() }
    val plan = remember(selectedDuration, today) {
        WorkoutPlanner.plan(
            localDate = today,
            revision = 1,
            duration = selectedDuration,
            availableGames = samplePool,
        )
    }

    val digitStyle = LocalDigitStyle.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            WorkoutDuration.entries.forEach { d ->
                FilterChip(
                    selected = selectedDuration == d,
                    onClick = { selectedDuration = d },
                    label = { Text(digitStyle.format(stringResource(R.string.training_duration_format, d.totalMinutes))) },
                )
            }
        }

        Text(
            digitStyle.format(stringResource(R.string.training_planned_total_format, plan.plannedMinutes)),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.training_honest_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ListPanel(plan.blocks) { block ->
            val game = block.gameId?.let { id -> MiniGameId.entries.firstOrNull { it.name.equals(id.value, ignoreCase = true) } }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (game != null) Modifier.clickable(role = Role.Button) { onOpenGame(game) } else Modifier)
                    .heightIn(min = 72.dp)
                    .padding(Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (game != null) GameGlyph(game, Modifier.size(40.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(game?.titleRes ?: block.kind.labelRes()),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (game != null) {
                        Text(
                            stringResource(block.kind.labelRes()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    digitStyle.format(stringResource(R.string.training_duration_format, block.durationMinutes)),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (game != null) {
                    Icon(
                        painterResource(R.drawable.ic_chevron),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@StringRes
private fun WorkoutBlockKind.labelRes(): Int = when (this) {
    WorkoutBlockKind.WARMUP -> R.string.training_kind_warmup
    WorkoutBlockKind.LOGIC -> R.string.training_kind_logic
    WorkoutBlockKind.MEMORY -> R.string.training_kind_memory
    WorkoutBlockKind.PLANNING -> R.string.training_kind_planning
    WorkoutBlockKind.MIXED -> R.string.training_kind_mixed
}

@Composable
private fun <T> ListPanel(items: List<T>, row: @Composable (T) -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            items.forEachIndexed { index, item ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                row(item)
            }
        }
    }
}

@Composable
private fun SudokuAcademySection() {
    val lessons = remember { AcademyLesson.allLessons() }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            LocalDigitStyle.current.format(stringResource(R.string.academy_lessons_format, lessons.size)),
            style = MaterialTheme.typography.titleMedium,
        )
        ListPanel(lessons) { lesson ->
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(Spacing.md),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LevelGlyph(
                    level = lesson.difficulty.ordinal + 1,
                    filled = MaterialTheme.colorScheme.primary,
                    empty = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    stringResource(lesson.technique.labelRes()),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(lesson.difficulty.labelRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
