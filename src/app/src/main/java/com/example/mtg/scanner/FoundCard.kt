package com.example.mtg.scanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.example.mtg.data.CardCache
import com.example.mtg.data.model.Card
import com.example.mtg.ui.components.SCAN_KEY_PREFIX
import com.example.mtg.ui.components.sharedCardElement
import kotlin.math.roundToInt

internal class FoundCardState {
    var id by mutableStateOf<String?>(null)
        private set

    suspend fun anchor(card: Card) {
        CardCache.remember(card)
        id = card.id
        repeat(2) { withFrameNanos {} }
    }
}

@Composable
internal fun rememberFoundCardState() = remember { FoundCardState() }

internal fun foundCardKey(cardId: String) = "$SCAN_KEY_PREFIX$cardId"

@Composable
internal fun FoundCardAnchor(state: FoundCardState) {
    val cardId = state.id ?: return
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val frame = GuideFrame.rectIn(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val width = with(LocalDensity.current) { frame.width().toDp() }
        Box(
            Modifier
                .offset { IntOffset(frame.left.roundToInt(), frame.top.roundToInt()) }
                .width(width)
                .aspectRatio(GuideFrame.CARD_ASPECT)
                .sharedCardElement(foundCardKey(cardId), arrivalTurn = false),
        )
    }
}
