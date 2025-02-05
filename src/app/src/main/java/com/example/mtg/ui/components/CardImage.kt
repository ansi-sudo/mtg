package com.example.mtg.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.mtg.data.model.Card
import com.example.mtg.ui.theme.ManaColors

// Physical cards are 63 x 88 mm
const val CARD_ASPECT_RATIO = 63f / 88f

// ~3mm corner radius on a 63mm card
val CardShape = RoundedCornerShape(percent = 5)

/**
 * A card picture from Scryfall. The placeholder (colored frame + name) shows while the
 * image loads and stays for cards without an image (and in previews).
 */
@Composable
fun CardImage(card: Card, modifier: Modifier = Modifier, foil: Boolean = false) {
    Box(
        modifier
            .aspectRatio(CARD_ASPECT_RATIO)
            .clip(CardShape)
    ) {
        CardPlaceholder(card, Modifier.fillMaxSize())
        if (!LocalInspectionMode.current) {
            AsyncImage(
                model = card.imageNormal,
                contentDescription = card.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (foil) FoilSheen(Modifier.fillMaxSize())
    }
}

@Composable
private fun CardPlaceholder(card: Card, modifier: Modifier) {
    Box(
        modifier
            .background(Color(0xFF171513))
            .padding(4.dp)
            .clip(RoundedCornerShape(percent = 4))
            .background(Brush.linearGradient(gradientFor(card)))
    ) {
        Column(Modifier.padding(8.dp)) {
            Text(
                text = card.name,
                color = ManaColors.onColor(gradientFor(card).first()),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// 3+ colors = gold, like multicolor cards
private fun gradientFor(card: Card): List<Color> = when {
    card.colorIdentity.size > 2 -> listOf(ManaColors.Gold, ManaColors.Gold.copy(alpha = 0.7f))
    else -> ManaColors.identityGradient(card.colorIdentity)
}

/**
 * Card that turns over in 3D on tap when it has a back face. Past 90° the back is drawn
 * (mirrored, so it isn't backwards).
 */
@Composable
fun FlippableCardImage(card: Card, modifier: Modifier = Modifier) {
    if (card.imageBack == null) {
        CardImage(card, modifier)
        return
    }
    var flipped by remember { mutableStateOf(false) }
    val angle by animateFloatAsState(if (flipped) 180f else 0f, tween(450), label = "flip")
    Box(
        modifier
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 16f * density
            }
            .clickable { flipped = !flipped }
    ) {
        if (angle <= 90f) {
            CardImage(card)
        } else {
            Box(Modifier.graphicsLayer { rotationY = 180f }) {
                CardImage(card.copy(imageNormal = card.imageBack))
            }
        }
    }
}

/**
 * Rainbow band sweeping diagonally over a card, for foils. Drawn with Screen blending so it
 * only lightens. Reads the animation in the draw phase so it doesn't recompose every frame.
 *
 * TODO: real foils shimmer with the phone's tilt, could use the rotation sensor some day
 */
@Composable
fun FoilSheen(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "foil")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "foilShift",
    )
    Box(
        modifier.drawWithContent {
            drawContent()
            val shift = 0.25f + 1.5f * progress.value
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.linearGradient(
                    0.0f to Color.Transparent,
                    0.35f to Color(0x33FF80C0),
                    0.45f to Color(0x4080E0FF),
                    0.55f to Color(0x40FFF080),
                    0.65f to Color(0x3380FFB0),
                    1.0f to Color.Transparent,
                    start = Offset(w * shift - w, h * shift - h),
                    end = Offset(w * shift, h * shift),
                ),
                blendMode = BlendMode.Screen,
            )
        }
    )
}
