package com.wenubey.tally.core.designsystem

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Circle with the player's initial. Decorative: the player's name is always shown next to it. */
@Composable
fun PlayerAvatar(
    name: String,
    colorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    ringColor: androidx.compose.ui.graphics.Color? = null,
) {
    val color = PlayerColors.of(colorIndex)
    val initials = initialOf(name)
    Box(
        modifier = modifier
            .size(size)
            .then(if (ringColor != null) Modifier.border(2.dp, ringColor, CircleShape) else Modifier)
            .padding(if (ringColor != null) 3.dp else 0.dp)
            .background(color.fill, CircleShape)
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            color = color.onFill,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = (size.value * if (initials.length > 1) 0.36f else 0.42f).sp,
            ),
        )
    }
}

/** "Alex" → "A", "Mert Simsek" → "MS", "Player 2" → "P2", blank → "?". */
fun initialOf(name: String): String {
    val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when (words.size) {
        0 -> "?"
        1 -> words[0].first().uppercase()
        else -> (words.first().first().toString() + words.last().first()).uppercase()
    }
}

/** A number that rolls up or down when it changes, like a mechanical counter. */
@Composable
fun RollingNumber(
    value: Int,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
) {
    if (LocalReducedMotion.current) {
        Text(value.toString(), style = style.tabularNumbers(), color = color, modifier = modifier)
        return
    }
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val up = targetState > initialState
            val enter = slideInVertically(spring(stiffness = 700f)) { h -> if (up) h else -h } + fadeIn()
            val exit = slideOutVertically(spring(stiffness = 700f)) { h -> if (up) -h else h } + fadeOut()
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        modifier = modifier,
        label = "rollingNumber",
    ) { shown ->
        Text(shown.toString(), style = style.tabularNumbers(), color = color)
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp),
            )
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            Row(Modifier.padding(top = 8.dp)) { action() }
        }
    }
}

/** Signed points label: "+12", "−3", "0". Uses a real minus sign for legibility. */
fun formatSigned(points: Int): String = when {
    points > 0 -> "+$points"
    points < 0 -> "−${-points}"
    else -> "0"
}
