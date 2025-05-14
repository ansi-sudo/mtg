package com.example.mtg.ui.decks

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Deck
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckLegality
import com.example.mtg.data.model.legality
import kotlinx.coroutines.launch

/**
 * Tap [content] (the legality line) to get a tooltip saying which cards are the problem.
 * Persistent tooltip so it stays until you tap somewhere else.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LegalityInfo(deck: Deck, content: @Composable () -> Unit) {
    val legality = remember(deck) { deck.legality() }
    val format = deck.format.label
    val limit = if (deck.format == DeckFormat.Commander) 1 else 4
    val tooltip = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberRichTooltipPositionProvider(),
        state = tooltip,
        tooltip = {
            RichTooltip(
                title = {
                    Text(
                        when (legality) {
                            DeckLegality.Legal -> "$format legal"
                            is DeckLegality.NotLegal -> "Not $format legal"
                            DeckLegality.Unknown -> "$format legality unknown"
                        }
                    )
                },
            ) {
                Column {
                    when (legality) {
                        DeckLegality.Legal -> Text("Every card is allowed in $format, with at most $limit ${if (limit == 1) "copy" else "copies"} of each.")
                        DeckLegality.Unknown -> Text(
                            if (deck.cards.isEmpty()) "Add cards to check the deck."
                            else "Some cards have no legality data yet, so it can't be checked."
                        )
                        is DeckLegality.NotLegal -> {
                            Problem("Banned", legality.banned)
                            Problem("Not allowed in $format", legality.notInFormat)
                            Problem("More than $limit ${if (limit == 1) "copy" else "copies"}", legality.tooManyCopies)
                        }
                    }
                    Text(
                        "Deck size isn't checked here.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        enableUserInput = false,
    ) {
        Box(
            Modifier.clickable(interactionSource = null, indication = null, onClickLabel = "Show why") {
                scope.launch { if (tooltip.isVisible) tooltip.dismiss() else tooltip.show() }
            }
        ) { content() }
    }
}

@Composable
private fun Problem(label: String, cards: List<Card>) {
    if (cards.isEmpty()) return
    val names = cards.map { it.name }.distinct()
    val shown = names.take(MAX_NAMES).joinToString(", ") +
        if (names.size > MAX_NAMES) " and ${names.size - MAX_NAMES} more" else ""
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append("$label: ") }
            append(shown)
        },
        modifier = Modifier.padding(top = 2.dp),
    )
}

private const val MAX_NAMES = 6

// dotted line under text you can tap for an explanation
internal fun Modifier.dottedUnderline(color: Color): Modifier = drawBehind {
    val y = size.height - 1.dp.toPx()
    drawLine(
        color,
        Offset(0f, y),
        Offset(size.width, y),
        strokeWidth = 1.5.dp.toPx(),
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, 4.dp.toPx())),
    )
}
