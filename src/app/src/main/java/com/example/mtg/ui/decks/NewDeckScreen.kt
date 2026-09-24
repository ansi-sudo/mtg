package com.example.mtg.ui.decks

import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import androidx.compose.animation.Crossfade
import androidx.compose.ui.graphics.Path
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.toShape
import androidx.compose.material3.toPath
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.model.DeckFormat
import com.example.mtg.data.model.DeckStatus
import com.example.mtg.ui.theme.MTGTheme

data class NewDeckRequest(val name: String, val format: DeckFormat, val status: DeckStatus, val tags: List<String>)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewDeckScreen(
    onClose: () -> Unit,
    onCreate: (NewDeckRequest) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var format by rememberSaveable { mutableStateOf(DeckFormat.Commander) }
    var status by rememberSaveable { mutableStateOf(DeckStatus.Dream) }
    var tags by rememberSaveable { mutableStateOf(listOf<String>()) }
    val canCreate = name.isNotBlank()

    val c = MaterialTheme.colorScheme
    val sc = statusColors(status)
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val accent by animateColorAsState(sc.accent, effects, label = "accent")
    val onAccent by animateColorAsState(sc.onAccent, effects, label = "onAccent")
    val iconBox by animateColorAsState(sc.container, effects, label = "iconBox")
    val onIconBox by animateColorAsState(sc.onContainer, effects, label = "onIconBox")

    val panelIn = rememberEntrance(delayMillis = 60)
    val typeIn = rememberEntrance(delayMillis = 140)
    val detailsIn = rememberEntrance(delayMillis = 220)
    val buttonIn = rememberEntrance(delayMillis = 300)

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
                    onClick = { onCreate(NewDeckRequest(name.trim(), format, status, tags)) },
                    enabled = canCreate,
                    shapes = ButtonDefaults.shapesFor(height),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    contentPadding = ButtonDefaults.contentPaddingFor(height),
                    modifier = Modifier.fillMaxWidth().height(height),
                ) {
                    Icon(painterResource(R.drawable.ic_add), null, Modifier.size(ButtonDefaults.iconSizeFor(height)))
                    Spacer(Modifier.width(ButtonDefaults.iconSpacingFor(height)))
                    Text("Create deck", style = ButtonDefaults.textStyleFor(height))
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
            DeckHeader(
                name,
                onNameChange = { name = it.take(40) },
                status = status,
                format = format,
                onClose = onClose,
                bottomPadding = panelOverlap,
            )

            Surface(
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                color = c.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = -panelOverlap)
                    .graphicsLayer { translationY = (1f - panelIn.value) * 120.dp.toPx() },
            ) {
                Column(Modifier.padding(top = 8.dp, bottom = 8.dp)) {
                    Column(Modifier.entrance(typeIn.value, 60f)) {
                        SectionLabel("Type", accent)
                        StatusButtonGroup(status, onChange = { status = it })
                    }

                    Column(Modifier.entrance(detailsIn.value, 60f)) {
                        SectionLabel("Details", accent)
                        Column(
                            Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            var formatMenu by remember { mutableStateOf(false) }
                            FormRow(
                                index = 0,
                                count = 2,
                                icon = R.drawable.ic_book_2,
                                iconColors = iconBox to onIconBox,
                                title = "Format",
                                supporting = format.label,
                                onClick = { formatMenu = true },
                                trailing = {
                                    Box {
                                        val turn by animateFloatAsState(
                                            if (formatMenu) 180f else 0f,
                                            MaterialTheme.motionScheme.defaultSpatialSpec(),
                                            label = "chevron",
                                        )
                                        Icon(
                                            painterResource(R.drawable.ic_expand_more),
                                            contentDescription = null,
                                            modifier = Modifier.graphicsLayer { rotationZ = turn },
                                        )
                                        FormatMenu(
                                            expanded = formatMenu,
                                            selected = format,
                                            status = status,
                                            onSelect = { format = it; formatMenu = false },
                                            onDismiss = { formatMenu = false },
                                        )
                                    }
                                },
                            )

                            FormRow(
                                index = 1,
                                count = 2,
                                icon = R.drawable.ic_label,
                                iconColors = iconBox to onIconBox,
                                title = "Tags",
                                supporting = if (tags.isEmpty()) "Only for this deck" else null,
                            ) {
                                TagPicker(
                                    tags = tags,
                                    onAdd = { tag -> if (tags.none { it.equals(tag, ignoreCase = true) }) tags = tags + tag },
                                    onRemove = { tags = tags - it },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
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

private val DeckFormat.hint: String
    get() = when (this) {
        DeckFormat.Commander -> "100 cards, one of each"
        DeckFormat.Modern -> "60+ cards, 2003 onward"
        DeckFormat.Standard -> "60+ cards, latest sets"
        DeckFormat.Pioneer -> "60+ cards, 2012 onward"
        DeckFormat.Pauper -> "60+ cards, commons only"
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FormatMenu(expanded: Boolean, selected: DeckFormat, status: DeckStatus, onSelect: (DeckFormat) -> Unit, onDismiss: () -> Unit) {
    val formats = DeckFormat.entries
    val sc = statusColors(status)
    val colors = MenuDefaults.selectableItemColors(
        selectedContainerColor = sc.container,
        selectedTextColor = sc.onContainer,
        selectedLeadingIconColor = sc.onContainer,
    )
    DropdownMenuPopup(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(0, 1)) {
            formats.forEachIndexed { i, f ->
                SelectableDropdownMenuItem(
                    selected = f == selected,
                    onClick = { onSelect(f) },
                    text = { Text(f.label) },
                    supportingText = { Text(f.hint) },
                    shapes = MenuDefaults.itemShape(i, formats.size),
                    selectedLeadingIcon = { Icon(painterResource(R.drawable.ic_check), contentDescription = null) },
                    colors = colors,
                )
            }
        }
    }
}


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DeckHeader(
    name: String,
    onNameChange: (String) -> Unit,
    status: DeckStatus,
    format: DeckFormat,
    onClose: () -> Unit,
    bottomPadding: Dp,
) {
    val c = MaterialTheme.colorScheme
    val dream = status == DeckStatus.Dream
    val progress by animateFloatAsState(
        if (dream) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.slowSpatialSpec(),
        label = "morph",
    )
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val sc = statusColors(status)
    val block by animateColorAsState(sc.container, effects, label = "block")
    val onBlock by animateColorAsState(sc.onContainer, effects, label = "onBlock")
    val accent by animateColorAsState(sc.accent, effects, label = "accent")
    val onAccent by animateColorAsState(sc.onAccent, effects, label = "onAccent")
    val seal by animateFloatAsState(if (status == DeckStatus.Built) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "seal")

    val ambient = rememberInfiniteTransition(label = "ambient")
    val spin by ambient.animateFloat(0f, 360f, infiniteRepeatable(tween(30_000, easing = LinearEasing)), label = "spin")
    val breath by ambient.animateFloat(1f, 1.05f, infiniteRepeatable(tween(2_200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breath")
    val drift by ambient.animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "drift")
    val bob by ambient.animateFloat(-4f, 4f, infiniteRepeatable(tween(2_800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob")
    val twinkle by ambient.animateFloat(0f, 1f, infiniteRepeatable(tween(2_400, easing = LinearEasing)), label = "twinkle")

    val pop = remember { Animatable(0.3f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) }
    var lastLength by remember { mutableStateOf(name.length) }
    LaunchedEffect(name) {
        if (name.length != lastLength) {
            lastLength = name.length
            pop.animateTo(1.12f, spring(stiffness = Spring.StiffnessHigh))
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .background(block)
            .clipToBounds(),
    ) {
        val faint = onBlock.copy(alpha = 0.07f)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-30).dp)
                .size(220.dp)
                .graphicsLayer { rotationZ = drift }
                .clip(MaterialShapes.Clover8Leaf.toShape())
                .background(faint)
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-50).dp, y = 10.dp)
                .size(170.dp)
                .graphicsLayer { rotationZ = -drift * 1.5f }
                .clip(MaterialShapes.Sunny.toShape())
                .background(faint)
        )
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-24).dp, y = 60.dp)
                .size(56.dp)
                .graphicsLayer { rotationZ = drift * 3f }
                .clip(MaterialShapes.SoftBurst.toShape())
                .background(faint)
        )

        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = bottomPadding)) {
            IconButton(onClick = onClose, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                Icon(painterResource(R.drawable.ic_close), "Cancel", tint = onBlock)
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 0.dp, bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.size(width = 260.dp, height = 150.dp), contentAlignment = Alignment.Center) {
                    val sparkle = onBlock
                    Sparkle(progress, twinkle, 0f, sparkle, Modifier.align(Alignment.TopStart).offset(x = 12.dp, y = 6.dp).size(22.dp))
                    Sparkle(progress, twinkle, 0.35f, sparkle, Modifier.align(Alignment.BottomStart).offset(x = 2.dp, y = (-22).dp).size(14.dp))
                    Sparkle(progress, twinkle, 0.6f, sparkle, Modifier.align(Alignment.TopEnd).offset(x = (-6).dp, y = 26.dp).size(16.dp))
                    Sparkle(progress, twinkle, 0.85f, sparkle, Modifier.align(Alignment.BottomEnd).offset(x = (-18).dp, y = (-2).dp).size(24.dp))

                    for (side in listOf(-1f, 1f)) {
                        StackCard(
                            solid = accent.copy(alpha = if (side < 0) 0.45f else 0.7f),
                            wish = onBlock,
                            dream = progress,
                            modifier = Modifier
                                .size(width = 88.dp, height = 122.dp)
                                .graphicsLayer {
                                    fun mix(built: Float, dream: Float) = built + (dream - built) * progress
                                    translationX = side * mix(14f, 52f) * density
                                    translationY = mix(6f + side * 2f, 10f - side * bob) * density
                                    rotationZ = side * mix(7f, 15f)
                                    val s = mix(0.96f, 0.92f) * pop.value
                                    scaleX = s
                                    scaleY = s
                                },
                        )
                    }

                    Box(
                        Modifier
                            .size(width = 88.dp, height = 122.dp)
                            .graphicsLayer {
                                val s = pop.value * breath
                                scaleX = s
                                scaleY = s
                                translationY = bob * progress * density
                            }
                            .shadow(6.dp, CardFrontShape)
                            .clip(CardFrontShape)
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Crossfade(status, animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(), label = "icon") { s ->
                            Icon(
                                painterResource(s.icon(filled = true)),
                                contentDescription = null,
                                tint = onAccent,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }

                    Box(
                        Modifier
                            .offset(x = 44.dp, y = (-58).dp)
                            .size(44.dp)
                            .graphicsLayer {
                                val s = seal.coerceIn(0f, 1.2f) * pop.value
                                scaleX = s
                                scaleY = s
                                alpha = seal.coerceIn(0f, 1f)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .matchParentSize()
                                .graphicsLayer { rotationZ = spin }
                                .shadow(3.dp, MaterialShapes.Cookie9Sided.toShape())
                                .clip(MaterialShapes.Cookie9Sided.toShape())
                                .background(c.surfaceContainerLowest),
                        )
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                    }
                }

                BasicTextField(
                    value = name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineLargeEmphasized.copy(color = onBlock, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(onBlock),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp).semantics { contentDescription = "Deck name" },
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.Center) {
                            if (name.isEmpty()) {
                                Text(
                                    "Name your deck",
                                    style = MaterialTheme.typography.headlineLargeEmphasized,
                                    color = onBlock.copy(alpha = 0.45f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                            field()
                        }
                    },
                )
                AnimatedContent(
                    targetState = "${status.label} · ${format.label}",
                    transitionSpec = {
                        (slideInVertically { it } + fadeIn()) togetherWith (slideOutVertically { -it } + fadeOut())
                    },
                    label = "subtitle",
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                ) { text ->
                    Text(
                        text,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = onBlock.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatusButtonGroup(status: DeckStatus, onChange: (DeckStatus) -> Unit) {
    val options = listOf(
        DeckStatus.Built to R.drawable.ic_style,
        DeckStatus.Concept to R.drawable.ic_lightbulb,
        DeckStatus.Dream to R.drawable.ic_favorite,
    )
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            options.forEachIndexed { i, (s, icon) ->
                val checked = status == s
                ToggleButton(
                    checked = checked,
                    onCheckedChange = { onChange(s) },
                    colors = ToggleButtonDefaults.colors(
                        checkedContainerColor = statusColors(s).accent,
                        checkedContentColor = statusColors(s).onAccent,
                    ),
                    shapes = when (i) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    modifier = Modifier.weight(1f).height(ButtonDefaults.MediumContainerHeight).semantics { role = Role.RadioButton },
                ) {
                    Icon(painterResource(if (checked) R.drawable.ic_check else icon), null, Modifier.size(ButtonDefaults.MediumIconSize))
                    Spacer(Modifier.width(8.dp))
                    Text(s.label.removeSuffix(" deck"), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            }
        }
        Text(
            when (status) {
                DeckStatus.Built -> "A deck you have put together"
                DeckStatus.Concept -> "An idea made from cards you already own"
                DeckStatus.Dream -> "A deck you're planning or saving up for"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp, top = 10.dp),
        )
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FormRow(
    index: Int,
    count: Int,
    @DrawableRes icon: Int,
    iconColors: Pair<Color, Color>,
    title: String,
    supporting: String?,
    onClick: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit = {},
) {
    Surface(
        shape = segmentShape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            Box(
                Modifier
                    .size(44.dp)
                    .clip(MaterialShapes.Cookie4Sided.toShape())
                    .background(iconColors.first),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    tint = iconColors.second,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(Modifier.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMediumEmphasized)
                        if (supporting != null) {
                            Text(
                                supporting,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    trailing()
                }
                content()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagPicker(tags: List<String>, onAdd: (String) -> Unit, onRemove: (String) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }

    fun commit() {
        input.trim().takeIf { it.isNotEmpty() }?.let(onAdd)
        input = ""
        adding = false
    }

    FlowRow(
        Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag ->
            InputChip(
                selected = true,
                onClick = { onRemove(tag) },
                label = { Text(tag) },
                trailingIcon = { Icon(painterResource(R.drawable.ic_close), "Remove $tag", Modifier.size(18.dp)) },
            )
        }
        if (!adding) {
            InputChip(
                selected = false,
                onClick = { adding = true },
                label = { Text("Add tag") },
                leadingIcon = { Icon(painterResource(R.drawable.ic_add), null, Modifier.size(18.dp)) },
            )
        }
    }
    if (adding) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.take(30) },
            placeholder = { Text("Tag name") },
            singleLine = true,
            shape = CircleShape,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { commit() }),
            trailingIcon = {
                IconButton(onClick = { commit() }) {
                    Icon(
                        painterResource(if (input.isBlank()) R.drawable.ic_close else R.drawable.ic_check),
                        if (input.isBlank()) "Cancel" else "Add tag",
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).focusRequester(focus),
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun NewDeckPreview() {
    MTGTheme(dynamicColor = false) {
        NewDeckScreen(onClose = {}, onCreate = {})
    }
}

private object SparkleShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            quadraticTo(cx, cy, w, cy)
            quadraticTo(cx, cy, cx, h)
            quadraticTo(cx, cy, 0f, cy)
            quadraticTo(cx, cy, cx, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

@Composable
private fun Sparkle(visible: Float, twinkle: Float, phase: Float, color: Color, modifier: Modifier) {
    Box(
        modifier
            .graphicsLayer {
                val t = (twinkle + phase) % 1f
                val pulse = (1f - kotlin.math.cos(t * 2f * Math.PI.toFloat())) / 2f
                val s = visible * (0.55f + 0.45f * pulse)
                scaleX = s
                scaleY = s
                alpha = visible * (0.35f + 0.55f * pulse)
                rotationZ = t * 90f
            }
            .clip(SparkleShape)
            .background(color),
    )
}



private val CardFrontShape = RoundedCornerShape(14.dp)

@Composable
private fun StackCard(solid: Color, wish: Color, dream: Float, modifier: Modifier) {
    Canvas(modifier) {
        val radius = CornerRadius(14.dp.toPx())
        drawRoundRect(lerp(solid, wish.copy(alpha = 0.10f), dream), cornerRadius = radius)
        if (dream > 0f) {
            val stroke = 2.dp.toPx()
            drawRoundRect(
                wish.copy(alpha = 0.45f * dream),
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = radius,
                style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx()))),
            )
        }
    }
}
