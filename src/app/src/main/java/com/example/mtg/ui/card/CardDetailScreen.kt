package com.example.mtg.ui.card
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.getValue
import com.example.mtg.ui.components.CARD_FLIGHT_MILLIS
import com.example.mtg.ui.components.CardFlightEasing
import com.example.mtg.ui.components.LocalNavAnimatedVisibilityScope
import com.example.mtg.ui.components.UprightCards
import com.example.mtg.ui.components.LandscapeCards
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.ui.components.OpenCard
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.graphicsLayer
import com.example.mtg.ui.components.collapsedSideways
import com.example.mtg.ui.components.sidewaysFraction
import com.example.mtg.ui.components.FaceDownCards
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.mtg.ui.components.MarketLogo
import com.example.mtg.data.settings.PriceSettings
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.model.Deck
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material3.toShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateContentSize
import android.content.Context
import android.content.Intent
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import com.example.mtg.data.scryfall.ArtLookup
import com.example.mtg.data.scryfall.ArtRelease
import kotlinx.coroutines.CancellationException
import com.example.mtg.ui.components.ActionChevron
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.ActionSheetHeader
import com.example.mtg.ui.components.ActionSheetRow
import com.example.mtg.ui.components.ActionSwitch
import com.example.mtg.data.model.Card
import com.example.mtg.data.model.Finish
import com.example.mtg.data.model.OwnedCopy
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.IconButton
import com.example.mtg.ui.preview.PreviewData
import com.example.mtg.ui.components.CardArt
import com.example.mtg.ui.components.CardImage
import com.example.mtg.ui.components.FlippableCardImage
import com.example.mtg.ui.components.ManaCost
import com.example.mtg.ui.components.formatPriceOrDash
import com.example.mtg.ui.components.sharedCardElement
import com.example.mtg.ui.theme.MTGTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CardDetailScreen(
    card: Card,
    sharedKey: String,
    copies: List<OwnedCopy>,
    initialFinish: Finish? = null,
    containerName: (String) -> String,
    onBack: () -> Unit,
    decks: List<Pair<Deck, Int>> = emptyList(),
    onOpenDeck: (String) -> Unit = {},
    onRemoveCopy: (Long) -> Unit = {},
    onMoveFinish: (toFoil: Boolean) -> Unit = {},
) {
    val defaultFinish = initialFinish ?: copies.firstOrNull()?.finish ?: Finish.NonFoil
    var finish by rememberSaveable { mutableStateOf(defaultFinish) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var printingOpen by rememberSaveable { mutableStateOf(false) }
    var addOpen by rememberSaveable { mutableStateOf(false) }
    var toDeckOpen by rememberSaveable { mutableStateOf(false) }
    var artShown by remember { mutableStateOf<ArtRelease?>(null) }
    val context = LocalContext.current
    val surface = MaterialTheme.colorScheme.surface
    val scroll = rememberScrollState()
    val rotation = remember(card.id) { Animatable(0f) }

    Box(Modifier.fillMaxSize().background(surface)) {
        Box(Modifier.fillMaxWidth().height(520.dp).graphicsLayer { translationY = -scroll.value.toFloat() }) {
            Box(Modifier.fillMaxSize().blur(48.dp)) {
                CardArt(card, Modifier.fillMaxSize())
                if (card.hasBack) {
                    AsyncImage(
                        model = card.imageBack,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            alpha = (1f - kotlin.math.cos(Math.toRadians(rotation.value.toDouble())).toFloat()) / 2f
                        },
                    )
                }
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to surface.copy(alpha = 0.15f), 1f to surface)
                )
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Spacer(Modifier.height(64.dp))
            val pageLandscape = PageSettings.cardPageLandscape.value
            val showsSideways = pageLandscape && card.sideways && (card.sidewaysBack || FaceDownCards.byKey[sharedKey] == null)
            val collapseAnimated by animateFloatAsState(if (showsSideways) 1f else 0f, label = "sideways")
            val flipCollapse = remember(card.id) { Animatable(if (pageLandscape) sidewaysFraction(card, 0f) else 0f) }
            val flipLanding = if (rotation.isRunning) kotlin.math.abs(rotation.value - rotation.targetValue) < 25f
            else kotlin.math.abs(rotation.value - 180f * Math.round(rotation.value / 180f)) < 0.5f
            val flipTarget = if (pageLandscape && flipLanding) sidewaysFraction(card, rotation.targetValue) else 0f
            LaunchedEffect(flipTarget) {
                flipCollapse.animateTo(flipTarget, spring(stiffness = Spring.StiffnessMediumLow))
            }
            val animatedScope = LocalNavAnimatedVisibilityScope.current
            val fromUpright = remember(sharedKey) { sharedKey in UprightCards.keys }
            val fromLandscape = remember(sharedKey) { sharedKey in LandscapeCards.keys }
            val restScale = if (pageLandscape) 1f else 0f
            val startScale = when {
                fromUpright -> 0f
                fromLandscape -> 1f
                else -> restScale
            }
            DisposableEffect(sharedKey) {
                OpenCard.key = sharedKey
                onDispose { if (OpenCard.key == sharedKey) OpenCard.key = null }
            }
            if (fromUpright && pageLandscape) {
                DisposableEffect(sharedKey) {
                    UprightCards.opened = sharedKey
                    onDispose { if (UprightCards.opened == sharedKey) UprightCards.opened = null }
                }
            }
            if (fromLandscape && !pageLandscape) {
                DisposableEffect(sharedKey) {
                    LandscapeCards.opened = sharedKey
                    onDispose { if (LandscapeCards.opened == sharedKey) LandscapeCards.opened = null }
                }
            }
            val settle = animatedScope?.transition?.animateFloat(
                transitionSpec = { tween(CARD_FLIGHT_MILLIS, easing = CardFlightEasing) },
                label = "sideways settle",
            ) { state -> if (state == EnterExitState.Visible) restScale else startScale }
            FlippableCardImage(
                card = card,
                sidewaysScale = { settle?.value ?: restScale },
                foil = finish != Finish.NonFoil,
                elevation = 24.dp,
                flightKey = sharedKey,
                rotation = rotation,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .fillMaxWidth(if (pageLandscape && card.sidewaysBack) 0.92f else 0.74f)
                    .collapsedSideways { if (card.hasBack) flipCollapse.value else collapseAnimated }
                    .sharedCardElement(sharedKey, arrivalTurn = false),
            )

            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(24.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(card.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    ManaCost(card.manaCost, size = 22.dp)
                }
                Text(card.typeLine, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Spacer(Modifier.height(12.dp))
                PriceRow(
                    card = card,
                    finish = finish,
                    onOpenMarket = card.marketUrl()?.let { url -> { openUrl(context, withoutTrackingParams(url)) } },
                )

                Spacer(Modifier.height(20.dp))
                CardActions(
                    onAdd = { addOpen = true },
                    onToDeck = { toDeckOpen = true },
                    onPrinting = { printingOpen = true },
                )

                Spacer(Modifier.height(28.dp))
                Text("In your collection", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                FinishCounts(copies, shown = finish, onShow = { finish = it })
                Spacer(Modifier.height(12.dp))
                WhereItIs(copies, containerName, onRemoveCopy)
                if (decks.isNotEmpty()) {
                    Spacer(Modifier.height(28.dp))
                    Text("In your decks", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    InDecks(decks, onOpenDeck)
                }
            }
        }

        FilledTonalIconButton(
            onClick = onBack,
            modifier = Modifier.statusBarsPadding().padding(12.dp),
        ) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") }
        FilledTonalIconButton(
            onClick = { menuOpen = true },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
        ) { Icon(painterResource(R.drawable.ic_more_vert), "More options") }
    }

    if (printingOpen) PrintingSheet(
        card,
        foil = finish != Finish.NonFoil,
        onDismiss = { printingOpen = false },
        onViewArt = { printingOpen = false; artShown = it },
    )
    artShown?.let { art ->
        ArtViewer(
            imageUrl = art.imageUrl,
            title = card.name,
            subtitle = listOfNotNull(art.setName, art.artist?.let { "Illustrated by $it" }).joinToString(" · "),
            onDismiss = { artShown = null },
        )
    }
    if (addOpen) AddToCollectionSheet(
        card = card,
        defaultFinish = finish,
        onDismiss = { addOpen = false },
        onAdded = { message ->
            addOpen = false
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        },
    )
    if (toDeckOpen) ToDeckSheet(card, onDismiss = { toDeckOpen = false })
    if (menuOpen) CardActionsSheet(
        card = card,
        foil = finish != Finish.NonFoil,
        nonFoilCount = copies.filter { it.finish == Finish.NonFoil }.sumOf { it.quantity },
        foilCount = copies.filter { it.finish != Finish.NonFoil }.sumOf { it.quantity },
        onDismiss = { menuOpen = false },
        onMoveFinish = onMoveFinish,
        onAddToDeck = { menuOpen = false; toDeckOpen = true },
        onWishlist = { menuOpen = false },
        onShare = { menuOpen = false; shareCard(context, card) },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardActionsSheet(
    card: Card,
    foil: Boolean,
    nonFoilCount: Int,
    foilCount: Int,
    onDismiss: () -> Unit,
    onMoveFinish: (toFoil: Boolean) -> Unit,
    onAddToDeck: () -> Unit,
    onWishlist: () -> Unit,
    onShare: () -> Unit,
) {
    val canMove = remember { card.hasFoil && nonFoilCount + foilCount > 0 }
    val count = if (canMove) 4 else 3
    val first = if (canMove) 1 else 0
    ActionSheet(onDismiss) {
        ActionSheetHeader(card.name, "${card.setName} · #${card.collectorNumber} · ${card.rarity.label}") { m ->
            CardImage(card, m, foil = foil, elevation = 6.dp)
        }
        if (canMove) {
            ActionSheetRow(
                0, count, "Move to foil",
                "$nonFoilCount non-foil · $foilCount foil",
                R.drawable.ic_auto_awesome, MaterialShapes.Sunny,
                onClick = { if (nonFoilCount > 0) onMoveFinish(true) },
                trailing = { FoilMover(foilCount, nonFoilCount, onMoveFinish) },
            )
        }
        ActionSheetRow(first, count, "Add to deck", null, R.drawable.ic_playing_cards, MaterialShapes.Cookie9Sided, onAddToDeck, trailing = { ActionChevron() })
        ActionSheetRow(first + 1, count, "Wishlist", null, R.drawable.ic_bookmark_heart, MaterialShapes.Clover4Leaf, onWishlist)
        ActionSheetRow(first + 2, count, "Share", null, R.drawable.ic_share, MaterialShapes.Pill, onShare)
    }
}

@Composable
private fun FoilMover(foilCount: Int, nonFoilCount: Int, onMove: (toFoil: Boolean) -> Unit) {
    val c = MaterialTheme.colorScheme
    val colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = c.tertiaryContainer, contentColor = c.onTertiaryContainer)
    Row(verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = { onMove(false) }, enabled = foilCount > 0, colors = colors, modifier = Modifier.size(36.dp)) {
            Icon(painterResource(R.drawable.ic_remove), "Move one back to non-foil", Modifier.size(20.dp))
        }
        Text(
            "$foilCount",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(32.dp),
        )
        FilledTonalIconButton(onClick = { onMove(true) }, enabled = nonFoilCount > 0, colors = colors, modifier = Modifier.size(36.dp)) {
            Icon(painterResource(R.drawable.ic_add), "Move one to foil", Modifier.size(20.dp))
        }
    }
}

private fun shareCard(context: Context, card: Card) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, card.name)
        putExtra(Intent.EXTRA_TEXT, "${card.name} (${card.setName} #${card.collectorNumber})")
    }
    context.startActivity(Intent.createChooser(send, "Share ${card.name}"))
}

private fun openUrl(context: Context, url: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

private fun withoutTrackingParams(url: String): String {
    val uri = Uri.parse(url)
    val names = uri.queryParameterNames
    if (names.none { it.startsWith("utm_") }) return url
    val builder = uri.buildUpon().clearQuery()
    for (name in names) {
        if (name.startsWith("utm_")) continue
        for (value in uri.getQueryParameters(name)) builder.appendQueryParameter(name, value)
    }
    return builder.build().toString()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PriceRow(card: Card, finish: Finish, onOpenMarket: (() -> Unit)?) {
    val market = PriceSettings.market
    val c = MaterialTheme.colorScheme
    val foil = finish != Finish.NonFoil
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatPriceOrDash(card.price(finish)), style = MaterialTheme.typography.titleMedium, color = c.primary)
                Spacer(Modifier.width(10.dp))
                val tint = if (foil) c.tertiary else c.onSurfaceVariant
                Icon(
                    painterResource(if (foil) R.drawable.ic_auto_awesome else R.drawable.ic_style_filled),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(if (foil) "Foil" else "Non-foil", style = MaterialTheme.typography.labelLarge, color = tint)
            }
            Text("${market.label} price, via Scryfall", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        if (onOpenMarket != null) {
            Button(
                onClick = onOpenMarket,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(containerColor = c.secondaryContainer, contentColor = c.onSecondaryContainer),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.height(44.dp),
            ) {
                MarketLogo(market, height = 12.dp, modifier = Modifier.semantics { contentDescription = "Open on ${market.label}" })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CardActions(onAdd: () -> Unit, onToDeck: () -> Unit, onPrinting: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onAdd,
            shapes = ButtonDefaults.shapes(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text("Add to collection", style = MaterialTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tonal = ButtonDefaults.buttonColors(containerColor = c.secondaryContainer, contentColor = c.onSecondaryContainer)
            val round = 28.dp
            val inner = 8.dp
            val pressed = ButtonShapesPressed
            Button(
                onClick = onToDeck,
                shapes = ButtonShapes(
                    RoundedCornerShape(topStart = round, bottomStart = round, topEnd = inner, bottomEnd = inner),
                    pressed,
                ),
                colors = tonal,
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Icon(painterResource(R.drawable.ic_playing_cards), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("To deck", style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            Button(
                onClick = onPrinting,
                shapes = ButtonShapes(
                    RoundedCornerShape(topStart = inner, bottomStart = inner, topEnd = round, bottomEnd = round),
                    pressed,
                ),
                colors = tonal,
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Icon(painterResource(R.drawable.ic_info), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Printing", style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

private val ButtonShapesPressed = RoundedCornerShape(28.dp)

private sealed interface ArtState {
    data object Looking : ArtState
    data class Found(val art: ArtRelease) : ArtState
    data object NoneReleased : ArtState
    data object Failed : ArtState
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PrintingSheet(card: Card, foil: Boolean, onDismiss: () -> Unit, onViewArt: (ArtRelease) -> Unit) {
    val inPreview = LocalInspectionMode.current
    val artState by produceState<ArtState>(ArtState.Looking, card.id) {
        if (inPreview) { value = ArtState.NoneReleased; return@produceState }
        value = try {
            ArtLookup.find(card)?.let { ArtState.Found(it) } ?: ArtState.NoneReleased
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("ArtLookup", "Art lookup failed for ${card.name}", e)
            ArtState.Failed
        }
    }
    ActionSheet(onDismiss) {
        ActionSheetHeader("Printing", card.name) { m -> CardImage(card, m, foil = foil, elevation = 6.dp) }
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                DetailLine("Set", "${card.setName} (${card.setCode.uppercase()})")
                DetailLine("Number", "#${card.collectorNumber}")
                DetailLine("Rarity", card.rarity.label)
                DetailLine("Illustrator", card.artist)
            }
        }
        val found = (artState as? ArtState.Found)?.art
        AnimatedVisibility(
            visible = found != null,
            enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            val p = found ?: return@AnimatedVisibility
            ArtPreviewTile(p, onClick = { onViewArt(p) }, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.padding(vertical = 6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FinishCounts(copies: List<OwnedCopy>, shown: Finish, onShow: (Finish) -> Unit) {
    val c = MaterialTheme.colorScheme
    val nonFoil = copies.filter { it.finish == Finish.NonFoil }.sumOf { it.quantity }
    val foil = copies.filter { it.finish != Finish.NonFoil }.sumOf { it.quantity }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CountTile(
            nonFoil, "Non-foil", R.drawable.ic_style_filled, c.secondaryContainer, c.onSecondaryContainer,
            selected = shown == Finish.NonFoil, onClick = { onShow(Finish.NonFoil) }, modifier = Modifier.weight(1f),
        )
        CountTile(
            foil, "Foil", R.drawable.ic_auto_awesome, c.tertiaryContainer, c.onTertiaryContainer,
            selected = shown != Finish.NonFoil, onClick = { onShow(Finish.Foil) }, modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CountTile(
    count: Int,
    label: String,
    icon: Int,
    container: Color,
    content: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val border by animateColorAsState(if (selected) content.copy(alpha = 0.6f) else Color.Transparent, label = "tileBorder")
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = container,
        contentColor = content,
        border = BorderStroke(2.dp, border),
        modifier = modifier,
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$count", style = MaterialTheme.typography.headlineMediumEmphasized)
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = content.copy(alpha = 0.8f),
                modifier = Modifier.padding(start = 10.dp).weight(1f),
            )
            Icon(painterResource(icon), null, tint = content.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
        }
    }
}


@Composable
private fun WhereItIs(copies: List<OwnedCopy>, containerName: (String) -> String, onRemoveCopy: (Long) -> Unit) {
    val c = MaterialTheme.colorScheme
    if (copies.isEmpty()) {
        Surface(shape = RoundedCornerShape(24.dp), color = c.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
            Text(
                "You don't own this card yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = c.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        copies.forEachIndexed { i, copy ->
            PlaceRow(
                index = i, count = copies.size, quantity = copy.quantity,
                title = containerName(copy.containerId),
                supporting = "${copy.condition.label} · ${copy.finish.label} · ${copy.language}",
                icon = R.drawable.ic_inventory_2,
                onRemoveOne = { onRemoveCopy(copy.id) },
            )
        }
    }
}

@Composable
private fun InDecks(decks: List<Pair<Deck, Int>>, onOpenDeck: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        decks.forEachIndexed { i, (deck, qty) ->
            PlaceRow(
                index = i, count = decks.size, quantity = qty,
                title = deck.name,
                supporting = deck.format.label,
                icon = R.drawable.ic_playing_cards,
                onClick = { onOpenDeck(deck.id) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlaceRow(
    index: Int,
    count: Int,
    quantity: Int,
    title: String,
    supporting: String,
    icon: Int,
    onClick: (() -> Unit)? = null,
    onRemoveOne: (() -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    val outer = 24.dp
    val inner = 4.dp
    val shape = RoundedCornerShape(
        topStart = if (index == 0) outer else inner, topEnd = if (index == 0) outer else inner,
        bottomStart = if (index == count - 1) outer else inner, bottomEnd = if (index == count - 1) outer else inner,
    )
    val content: @Composable () -> Unit = {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(c.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), null, tint = c.onSecondaryContainer, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("$quantity×", style = MaterialTheme.typography.titleLargeEmphasized, modifier = Modifier.padding(start = 8.dp))
            if (onRemoveOne != null) {
                IconButton(onClick = onRemoveOne) { Icon(painterResource(R.drawable.ic_remove), "Remove one") }
            }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = c.surfaceContainer, modifier = Modifier.fillMaxWidth()) { content() }
    } else {
        Surface(shape = shape, color = c.surfaceContainer, modifier = Modifier.fillMaxWidth()) { content() }
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun CardDetailPreview() {
    MTGTheme(dynamicColor = false) {
        CardDetailScreen(
            card = PreviewData.creature,
            sharedKey = "",
            copies = PreviewData.copies.take(1),
            containerName = { PreviewData.container.name },
            onBack = {},
        )
    }
}
