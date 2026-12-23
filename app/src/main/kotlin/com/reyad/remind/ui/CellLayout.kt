package com.reyad.remind.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.reyad.remind.R
import com.reyad.remind.core.designsystem.LocalBoardColors
import com.reyad.remind.core.designsystem.Spacing
import com.reyad.remind.ui.mindgames.MiniGameId

/** Games laid out as the cells of one ruled box, like a puzzle page. Drops to two columns for large text. */
@Composable
fun GameCells(games: List<MiniGameId>, onSelect: (MiniGameId) -> Unit, modifier: Modifier = Modifier) {
    val columns = if (LocalDensity.current.fontScale > 1.3f) 2 else 3
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.outlineVariant,
        border = BorderStroke(1.5.dp, LocalBoardColors.current.majorLine),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            games.chunked(columns).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    row.forEach { game -> GameCell(game) { onSelect(game) } }
                    repeat(columns - row.size) {
                        Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceVariant))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.GameCell(game: MiniGameId, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .heightIn(min = 116.dp)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = Spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterVertically),
    ) {
        GameGlyph(game, Modifier.size(44.dp))
        Text(
            stringResource(game.titleRes),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

enum class MoveDirection(val degrees: Float, @param:StringRes val label: Int) {
    UP(0f, R.string.move_up),
    RIGHT(90f, R.string.move_right),
    DOWN(180f, R.string.move_down),
    LEFT(270f, R.string.move_left),
}

@Composable
fun MoveIcon(direction: MoveDirection) {
    Icon(
        painterResource(R.drawable.ic_arrow_up),
        contentDescription = stringResource(direction.label),
        modifier = Modifier.size(22.dp).rotate(direction.degrees),
    )
}

/** Left and right controls keep their physical side in Arabic, matching the left-to-right boards. */
@Composable
fun MoveRow(content: @Composable RowScope.() -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            content = content,
        )
    }
}
