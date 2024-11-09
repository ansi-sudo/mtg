package com.example.mtg.ui.components

import androidx.compose.foundation.background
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
fun CardImage(card: Card, modifier: Modifier = Modifier) {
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
