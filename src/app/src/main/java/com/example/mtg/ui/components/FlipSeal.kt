package com.example.mtg.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.example.mtg.R
import kotlin.math.PI
import kotlin.math.sin

val FlipSpring = spring<Float>(dampingRatio = 0.6f, stiffness = 240f)

private fun bump(turn: Float): Float = sin(PI.toFloat() * turn.coerceIn(0f, 1f))

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FlipSeal(turn: () -> Float, flipped: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (flipped) scheme.primary else scheme.tertiaryContainer, label = "sealColor")
    val content by animateColorAsState(if (flipped) scheme.onPrimary else scheme.onTertiaryContainer, label = "sealContent")
    val morph = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf) }
    Box(
        modifier
            .size(40.dp)
            .semantics { contentDescription = if (flipped) "Show front" else "Show back" }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .graphicsLayer {
                    rotationZ = 180f * turn().coerceIn(0f, 1f)
                    shape = MorphShape(morph, bump(turn()))
                    clip = true
                }
                .background(container),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_swap_horiz),
                null,
                Modifier.size(15.dp).graphicsLayer { rotationZ = -180f * turn().coerceIn(0f, 1f) },
                tint = content,
            )
        }
    }
}

fun Modifier.flipTurn(turn: () -> Float, shaded: Boolean = true): Modifier = this
    .graphicsLayer {
        val t = turn()
        val lift = 1f + 0.06f * bump(t)
        rotationY = 180f * t
        scaleX = lift
        scaleY = lift
        cameraDistance = 14f * density
        if (shaded) {
            shape = CardShape
            clip = true
        }
    }
    .drawWithContent {
        drawContent()
        val t = turn()
        val edge = bump(t)
        if (shaded && edge > 0.01f) {
            drawRect(Color.Black.copy(alpha = 0.4f * edge * edge))
            val x = size.width * (1.3f - 1.6f * t.coerceIn(0f, 1f))
            val reach = size.width * 0.35f
            drawRect(
                Brush.horizontalGradient(
                    0f to Color.Transparent,
                    0.5f to Color.White.copy(alpha = 0.3f * edge),
                    1f to Color.Transparent,
                    startX = x - reach,
                    endX = x + reach,
                ),
                blendMode = BlendMode.Screen,
            )
        }
    }
