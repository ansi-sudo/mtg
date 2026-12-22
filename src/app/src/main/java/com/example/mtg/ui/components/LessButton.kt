package com.example.mtg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.Finish
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.ui.card.LastPlace
import com.example.mtg.ui.card.PlacePicker
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.formatPrice
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.decks.segmentShape
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LessButton(removes: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val container by animateColorAsState(
        if (removes) c.errorContainer else c.secondaryContainer,
        motion.defaultEffectsSpec(),
        label = "container",
    )
    val content by animateColorAsState(
        if (removes) c.onErrorContainer else c.onSecondaryContainer,
        motion.defaultEffectsSpec(),
        label = "content",
    )
    val corner by animateDpAsState(if (removes) 12.dp else 20.dp, motion.defaultSpatialSpec(), label = "corner")
    val wiggle = remember { Animatable(0f) }
    var removedBefore by remember { mutableStateOf(removes) }
    LaunchedEffect(removes) {
        val appeared = removes && !removedBefore
        removedBefore = removes
        if (appeared) {
            for (angle in listOf(-18f, 14f, -9f, 5f, 0f)) wiggle.animateTo(angle, tween(70))
        } else {
            wiggle.snapTo(0f)
        }
    }
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(corner.coerceAtLeast(0.dp)),
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = container, contentColor = content),
    ) {
        AnimatedContent(
            targetState = removes,
            transitionSpec = {
                (scaleIn(motion.defaultSpatialSpec()) + fadeIn()) togetherWith (scaleOut() + fadeOut())
            },
            label = "less",
        ) { bin ->
            Icon(
                painterResource(if (bin) R.drawable.ic_delete else R.drawable.ic_remove),
                contentDescription = if (bin) "Remove card" else "Fewer",
                modifier = Modifier.graphicsLayer { rotationZ = if (bin) wiggle.value else 0f },
            )
        }
    }
}
