package com.example.mtg.ui.collection

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.ContainerType
import com.example.mtg.ui.decks.StatusColors
import com.example.mtg.ui.decks.segmentShape
import com.example.mtg.ui.theme.MTGTheme
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewPlaceScreen(
    onClose: () -> Unit,
    onCreate: (name: String, type: ContainerType) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(ContainerType.Binder) }
    val canCreate = name.isNotBlank()
    fun create() { if (canCreate) onCreate(name.trim(), type) }

    val tc = typeColors(type)
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val accent by animateColorAsState(tc.accent, effects, label = "accent")
    val onAccent by animateColorAsState(tc.onAccent, effects, label = "onAccent")

    val panelIn = rememberEntrance(60)
    val typeIn = rememberEntrance(140)
    val buttonIn = rememberEntrance(300)

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            Box(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .entrance(buttonIn.value, 80f),
            ) {
                val height = ButtonDefaults.MediumContainerHeight
                Button(
                    onClick = ::create,
                    enabled = canCreate,
                    shapes = ButtonDefaults.shapesFor(height),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    contentPadding = ButtonDefaults.contentPaddingFor(height),
                    modifier = Modifier.fillMaxWidth().height(height),
                ) {
                    Icon(painterResource(R.drawable.ic_add), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                    Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
                    Text("Create ${type.label.lowercase()}", style = ButtonDefaults.textStyleFor(height))
                }
            }
        },
    ) { padding ->
        val panelOverlap = 32.dp
        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
        ) {
            PlaceHeader(
                name = name,
                onNameChange = { name = it.take(40) },
                onDone = ::create,
                type = type,
                onClose = onClose,
                bottomPadding = panelOverlap,
            )

            Surface(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = -panelOverlap)
                    .graphicsLayer { translationY = (1f - panelIn.value) * 120.dp.toPx() },
            ) {
                Column(Modifier.padding(top = 8.dp, bottom = 8.dp)) {
                    Column(Modifier.entrance(typeIn.value, 60f)) {
                        SectionLabel("Kind", accent)
                        KindList(type, onChange = { type = it })
                    }
                }
            }
        }
    }
}

@Composable
internal fun typeColors(type: ContainerType): StatusColors {
    val c = MaterialTheme.colorScheme
    return when (type) {
        ContainerType.Binder -> StatusColors(c.primary, c.onPrimary, c.primaryContainer, c.onPrimaryContainer)
        ContainerType.Box -> StatusColors(c.secondary, c.onSecondary, c.secondaryContainer, c.onSecondaryContainer)
        ContainerType.TradeBinder -> StatusColors(c.tertiary, c.onTertiary, c.tertiaryContainer, c.onTertiaryContainer)
    }
}

@DrawableRes
internal fun ContainerType.icon(): Int = when (this) {
    ContainerType.Binder -> R.drawable.ic_book_2
    ContainerType.Box -> R.drawable.ic_inventory_2
    ContainerType.TradeBinder -> R.drawable.ic_swap_horiz
}

@DrawableRes
internal fun CardContainer.icon(): Int = if (isMain) R.drawable.ic_style_filled else type.icon()

private fun ContainerType.hint(): String = when (this) {
    ContainerType.Binder -> "Sleeved pages for cards on show"
    ContainerType.Box -> "Cards stored in rows"
    ContainerType.TradeBinder -> "The cards you're happy to trade away"
}

@Composable
private fun rememberEntrance(delayMillis: Long): Animatable<Float, *> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMillis)
        progress.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
    }
    return progress
}

private fun Modifier.entrance(progress: Float, distancePx: Float) = graphicsLayer {
    alpha = progress.coerceIn(0f, 1f)
    translationY = (1f - progress) * distancePx * density
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlaceHeader(
    name: String,
    onNameChange: (String) -> Unit,
    onDone: () -> Unit,
    type: ContainerType,
    onClose: () -> Unit,
    bottomPadding: Dp,
) {
    val tc = typeColors(type)
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val block by animateColorAsState(tc.container, effects, label = "block")
    val onBlock by animateColorAsState(tc.onContainer, effects, label = "onBlock")
    val accent by animateColorAsState(tc.accent, effects, label = "accent")
    val onAccent by animateColorAsState(tc.onAccent, effects, label = "onAccent")

    val ambient = rememberInfiniteTransition(label = "ambient")
    val drift by ambient.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "drift")
    val breath by ambient.animateFloat(1f, 1.04f, infiniteRepeatable(tween(2_400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath")

    val pop = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    var lastLength by remember { mutableStateOf(name.length) }
    LaunchedEffect(name) {
        if (name.length != lastLength) {
            lastLength = name.length
            pop.animateTo(1.1f, spring(stiffness = Spring.StiffnessHigh))
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }

    Box(Modifier.fillMaxWidth().background(block).clipToBounds()) {
        val faint = onBlock.copy(alpha = 0.07f)
        Box(
            Modifier.align(Alignment.TopEnd).offset(x = 70.dp, y = (-30).dp).size(220.dp)
                .graphicsLayer { rotationZ = drift }.clip(MaterialShapes.Clover8Leaf.toShape()).background(faint)
        )
        Box(
            Modifier.align(Alignment.BottomStart).offset(x = (-50).dp, y = 10.dp).size(170.dp)
                .graphicsLayer { rotationZ = -drift * 1.5f }.clip(MaterialShapes.Sunny.toShape()).background(faint)
        )

        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = bottomPadding)) {
            IconButton(onClick = onClose, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                Icon(painterResource(R.drawable.ic_close), "Cancel", tint = onBlock)
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .size(width = 260.dp, height = 150.dp)
                        .graphicsLayer { val s = pop.value * breath; scaleX = s; scaleY = s },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = type,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.6f, animationSpec = spring(dampingRatio = 0.6f)) + fadeIn()) togetherWith
                                (scaleOut(targetScale = 0.6f) + fadeOut())
                        },
                        label = "picture",
                    ) { t ->
                        Box(Modifier.size(width = 260.dp, height = 150.dp), contentAlignment = Alignment.Center) {
                            when (t) {
                                ContainerType.Binder -> BinderPicture(accent, onAccent, onBlock, pages = 1)
                                ContainerType.Box -> BoxPicture(accent, onAccent, onBlock)
                                ContainerType.TradeBinder -> BinderPicture(accent, onAccent, onBlock, pages = 2)
                            }
                        }
                    }
                    val sealSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
                    val sealX by animateDpAsState(
                        when (type) { ContainerType.Binder -> 70.dp; ContainerType.Box -> 100.dp; ContainerType.TradeBinder -> 106.dp },
                        sealSpec, label = "sealX",
                    )
                    val sealY by animateDpAsState(
                        when (type) { ContainerType.Binder -> (-52).dp; ContainerType.Box -> (-30).dp; ContainerType.TradeBinder -> (-60).dp },
                        sealSpec, label = "sealY",
                    )
                    Seal(type, accent, Modifier.offset(x = sealX, y = sealY))
                }

                BasicTextField(
                    value = name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineLargeEmphasized.copy(color = onBlock, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(onBlock),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onDone() }),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp).semantics { contentDescription = "Place name" },
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.Center) {
                            if (name.isEmpty()) {
                                Text(
                                    "Name your ${type.label.lowercase()}",
                                    style = MaterialTheme.typography.headlineLargeEmphasized,
                                    color = onBlock.copy(alpha = 0.45f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                            field()
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Seal(type: ContainerType, tint: Color, modifier: Modifier) {
    val spin by rememberInfiniteTransition(label = "seal").animateFloat(
        0f, 360f, infiniteRepeatable(tween(30_000, easing = LinearEasing)), label = "spin",
    )
    Box(modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { rotationZ = spin }
                .clip(MaterialShapes.Cookie9Sided.toShape())
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        )
        Crossfade(type, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "sealIcon") { t ->
            Icon(painterResource(t.icon()), contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun BinderPicture(accent: Color, onAccent: Color, onBlock: Color, pages: Int) {
    val width = if (pages == 1) 112.dp else 200.dp
    Canvas(Modifier.size(width = width, height = 140.dp)) {
        val radius = CornerRadius(14.dp.toPx())
        drawRoundRect(accent, cornerRadius = radius)
        val pageWidth = size.width / pages
        for (p in 0 until pages) {
            val left = p * pageWidth
            val inset = 12.dp.toPx()
            val spine = if (pages == 1) 14.dp.toPx() else 0f
            sleeves(Offset(left + inset + spine, inset), Size(pageWidth - inset * 2 - spine, size.height - inset * 2), onAccent)
        }
        if (pages == 1) {
            for (i in 0 until 3) {
                val y = size.height * (0.25f + 0.25f * i)
                drawCircle(onBlock.copy(alpha = 0.85f), radius = 5.dp.toPx(), center = Offset(10.dp.toPx(), y))
            }
        } else {
            drawLine(onBlock.copy(alpha = 0.5f), Offset(size.width / 2, 8.dp.toPx()), Offset(size.width / 2, size.height - 8.dp.toPx()), 3.dp.toPx())
        }
    }
}

private fun DrawScope.sleeves(topLeft: Offset, size: Size, color: Color) {
    val gap = 4.dp.toPx()
    val w = (size.width - gap * 2) / 3
    val h = (size.height - gap * 2) / 3
    for (row in 0 until 3) for (col in 0 until 3) {
        drawRoundRect(
            color.copy(alpha = 0.28f),
            topLeft = Offset(topLeft.x + col * (w + gap), topLeft.y + row * (h + gap)),
            size = Size(w, h),
            cornerRadius = CornerRadius(3.dp.toPx()),
        )
    }
}

@Composable
private fun BoxPicture(accent: Color, onAccent: Color, onBlock: Color) {
    Canvas(Modifier.size(width = 190.dp, height = 140.dp)) {
        val cardW = 52.dp.toPx()
        val cardH = 72.dp.toPx()
        val boxTop = size.height * 0.42f
        listOf(-14f to -46.dp.toPx(), 0f to 0f, 12f to 46.dp.toPx()).forEachIndexed { i, (angle, dx) ->
            val centre = Offset(size.width / 2 + dx, boxTop + cardH * 0.1f)
            rotate(angle, centre) {
                drawRoundRect(
                    onBlock.copy(alpha = 0.55f + 0.15f * i),
                    topLeft = Offset(centre.x - cardW / 2, centre.y - cardH / 2),
                    size = Size(cardW, cardH),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
            }
        }
        val radius = CornerRadius(14.dp.toPx())
        drawRoundRect(accent, topLeft = Offset(0f, boxTop), size = Size(size.width, size.height - boxTop), cornerRadius = radius)
        val plateW = size.width * 0.42f
        val plateH = 22.dp.toPx()
        drawRoundRect(
            onAccent.copy(alpha = 0.3f),
            topLeft = Offset((size.width - plateW) / 2, boxTop + (size.height - boxTop - plateH) / 2),
            size = Size(plateW, plateH),
            cornerRadius = CornerRadius(plateH / 2),
        )
        drawRoundRect(
            onAccent.copy(alpha = 0.25f),
            topLeft = Offset(0f, boxTop),
            size = Size(size.width, size.height - boxTop),
            cornerRadius = radius,
            style = Stroke(2.dp.toPx()),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KindList(type: ContainerType, onChange: (ContainerType) -> Unit) {
    val options = ContainerType.entries
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEachIndexed { i, t ->
            val checked = type == t
            val tc = typeColors(t)
            val c = MaterialTheme.colorScheme
            val row by animateColorAsState(if (checked) tc.container else c.surfaceContainer, effects, label = "row")
            val onRow by animateColorAsState(if (checked) tc.onContainer else c.onSurface, effects, label = "onRow")
            val iconBox by animateColorAsState(if (checked) tc.accent else c.surfaceContainerHighest, effects, label = "iconBox")
            val onIconBox by animateColorAsState(if (checked) tc.onAccent else c.onSurfaceVariant, effects, label = "onIconBox")
            val tick by animateFloatAsState(if (checked) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "tick")
            Surface(
                onClick = { onChange(t) },
                shape = segmentShape(i, options.size),
                color = row,
                contentColor = onRow,
                modifier = Modifier.fillMaxWidth().semantics { role = Role.RadioButton },
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(MaterialShapes.Cookie4Sided.toShape()).background(iconBox),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(t.icon()), contentDescription = null, tint = onIconBox, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.label, style = MaterialTheme.typography.titleMediumEmphasized)
                        Text(t.hint(), style = MaterialTheme.typography.bodyMedium, color = onRow.copy(alpha = 0.75f))
                    }
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = if (checked) "Selected" else null,
                        tint = tc.accent,
                        modifier = Modifier.padding(start = 8.dp).size(24.dp).graphicsLayer { scaleX = tick; scaleY = tick; alpha = tick },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = color,
        modifier = Modifier.padding(start = 28.dp, top = 32.dp, bottom = 12.dp),
    )
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun NewPlacePreview() {
    MTGTheme(dynamicColor = false) {
        NewPlaceScreen(onClose = {}, onCreate = { _, _ -> })
    }
}
