package com.reyad.remind.ui.mindgames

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.core.gameapi.GameCategory
import com.reyad.remind.core.model.GameId
import com.reyad.remind.engine.mindgames.adaptive.PlannerInputGame
import com.reyad.remind.engine.mindgames.adaptive.WorkoutDuration
import com.reyad.remind.engine.mindgames.adaptive.WorkoutPlanner
import com.reyad.remind.engine.sudoku.AcademyLesson

@Composable
fun TrainingHubScreen() {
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
            WorkoutPlannerSection()
        } else {
            SudokuAcademySection()
        }
    }
}

@Composable
private fun WorkoutPlannerSection() {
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
    val plan = remember(selectedDuration) {
        WorkoutPlanner.plan(
            localDate = "2026-12-23",
            revision = 1,
            duration = selectedDuration,
            availableGames = samplePool,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            WorkoutDuration.entries.forEach { d ->
                FilterChip(
                    selected = selectedDuration == d,
                    onClick = { selectedDuration = d },
                    label = { Text(stringResource(R.string.training_duration_format, d.totalMinutes)) },
                )
            }
        }

        Text(
            stringResource(R.string.training_planned_total_format, plan.plannedMinutes),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            stringResource(R.string.training_honest_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        plan.blocks.forEach { block ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(
                            block.kind.name.lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            block.gameId?.value?.replace('_', ' ') ?: "—",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        stringResource(R.string.training_duration_format, block.durationMinutes),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SudokuAcademySection() {
    val lessons = remember { AcademyLesson.allLessons() }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(
            stringResource(R.string.academy_lessons_format, lessons.size),
            style = MaterialTheme.typography.titleMedium,
        )
        lessons.forEach { lesson ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            ) {
                Column(
                    modifier = Modifier.padding(Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            lesson.technique.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            lesson.difficulty.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        stringResource(R.string.academy_practice_req_format, lesson.requiredPracticeCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
