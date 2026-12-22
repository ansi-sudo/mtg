package com.example.mtg.scanner

import com.example.mtg.ui.components.turnedSideways
import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.mtg.R
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.model.Finish
import com.example.mtg.data.scryfall.ScryfallCard
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.data.settings.ScanMode
import com.example.mtg.ui.card.LastPlace
import com.example.mtg.ui.card.PlacePicker
import com.example.mtg.ui.components.ActionSheet
import com.example.mtg.ui.components.formatPrice
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScannerScreen(
    bulk: Boolean = false,
    deckId: String? = null,
    onCardFound: (cardId: String) -> Unit = {},
    onDone: () -> Unit = {},
) {
    var bulkMode by rememberSaveable { mutableStateOf(bulk || deckId != null) }
    val viewModel: ScannerViewModel = viewModel(
        key = when {
            deckId != null -> "scanner-deck-$deckId"
            bulkMode -> "scanner-bulk"
            else -> "scanner-lookup"
        },
    )
    viewModel.lookUpOnly = !bulkMode
    viewModel.confirmScans = bulkMode && deckId == null
    val active = remember { AtomicReference(viewModel) }.apply { set(viewModel) }
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }

    if (hasPermission) {
        val state = viewModel.state.collectAsStateWithLifecycle().value
        val switchable = deckId == null
        val selectMode = { mode: ScanMode -> bulkMode = mode == ScanMode.Bulk }
        Box(
            Modifier
                .fillMaxSize()
                .swipeBetweenScanModes(switchable && state.choices.isEmpty() && !state.reviewing && state.pending == null, selectMode),
        ) {
            CameraPreview(
                torchOn = state.torchOn,
                paused = state.choices.isNotEmpty() || state.reviewing ||
                    !bulkMode && (state.completing || state.status is ScanStatus.Found),
                onFrame = { active.get().onFrame(it) },
                modifier = Modifier.fillMaxSize(),
            )
            when {
                deckId != null -> Scanner(viewModel, deckId, onDone)
                bulkMode -> BulkScanner(viewModel)
                else -> LookUpScanner(viewModel, onCardFound)
            }
            if (switchable) ScanModeSwitch(
                mode = if (bulkMode) ScanMode.Bulk else ScanMode.Quick,
                onSelect = selectMode,
                modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp),
            )
            ScannerBackButton(onDone)
            if (switchable && bulkMode) PendingScanOverlay(viewModel)
        }
    } else {
        Box(Modifier.fillMaxSize()) {
            PermissionRationale(onRequest = { launcher.launch(Manifest.permission.CAMERA) })
            ScannerBackButton(onDone)
        }
    }
}

@Composable
private fun ScannerBackButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.statusBarsPadding().padding(start = 12.dp, top = 14.dp).size(48.dp),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.45f),
        contentColor = Color.White,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Back")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Scanner(viewModel: ScannerViewModel, deckId: String?, onDone: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var committing by remember { mutableStateOf(false) }
    val isDebuggable = remember { context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 }
    val deck = deckId?.let { DeckStore.deckOrNull(it) }
    if (committing && deck != null) CommitToDeckSheet(
        state = state,
        deck = deck,
        onDismiss = { committing = false },
        onCommit = { placeId ->
            committing = false
            val added = commitToDeck(state, deck, placeId)
            Toast.makeText(context, "Added $added card${if (added == 1) "" else "s"} to ${deck.name}", Toast.LENGTH_SHORT).show()
            viewModel.clearSession()
            onDone()
        },
    ) else if (committing) CommitSessionSheet(
        state = state,
        onDismiss = { committing = false },
        onCommit = { placeId ->
            committing = false
            val place = CollectionStore.container(placeId) ?: CollectionStore.main
            LastPlace.id = place.id
            state.session.forEach { entry ->
                CollectionStore.add(
                    card = entry.card.card,
                    containerId = place.id,
                    quantity = entry.quantity,
                    finish = if (entry.foil) Finish.Foil else Finish.NonFoil,
                    language = entry.card.lang.uppercase(),
                )
            }
            Toast.makeText(context, "Added ${state.cardCount} cards to ${place.name}", Toast.LENGTH_SHORT).show()
            viewModel.clearSession()
        },
    )

    val flash = rememberScanFeedback(viewModel.events)

    val peekHeight = 212.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val scaffoldState = rememberBottomSheetScaffoldState()
    val scope = rememberCoroutineScope()
    fun clearWithUndo() {
        val count = state.cardCount
        viewModel.discardSession()
        scope.launch {
            val snackbars = scaffoldState.snackbarHostState
            snackbars.currentSnackbarData?.dismiss()
            val result = snackbars.showSnackbar(
                message = "Cleared $count card${if (count == 1) "" else "s"}",
                actionLabel = "Undo",
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.undoDiscard()
        }
    }

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = peekHeight,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        containerColor = Color.Transparent,
        sheetContent = {
            SessionSheet(
                state = state,
                destination = deck?.name,
                onChangeQuantity = viewModel::changeQuantity,
                onSwitchFinish = viewModel::switchFinish,
                onClear = ::clearWithUndo,
                onAddToCollection = { committing = true },
                onAddTestCards = viewModel::addTestCards.takeIf { isDebuggable },
            )
        },
    ) {
        Box(Modifier.fillMaxSize()) {
            GuideOverlay(
                highlight = state.status is ScanStatus.Added,
                foil = state.foilMode,
                flash = flash,
                modifier = Modifier.fillMaxSize(),
            )
            PrintingChoice(state.choices.firstOrNull(), viewModel::choose)

            BoxWithConstraints(Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val frameBottom = with(density) {
                    GuideFrame.rectIn(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()).bottom.toDp()
                }
                val gapCenter = (frameBottom + (maxHeight - peekHeight)) / 2
                val controlsHeight = 52.dp
                val top = maxOf(frameBottom + 12.dp, gapCenter - controlsHeight / 2)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = top),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                ) {
                    CameraToggle(
                        label = "Foil",
                        icon = R.drawable.ic_auto_awesome,
                        on = state.foilMode,
                        onClick = viewModel::toggleFoilMode,
                        onBrush = Brush.horizontalGradient(FoilColors),
                        onContent = Color(0xFF3A3150),
                    )
                    CameraToggle(
                        label = "Torch",
                        icon = R.drawable.ic_flashlight_on,
                        on = state.torchOn,
                        onClick = viewModel::toggleTorch,
                    )
                }
            }
        }
    }
}

@Composable
private fun LookUpScanner(viewModel: ScannerViewModel, onCardFound: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val openCard by rememberUpdatedState(onCardFound)

    LaunchedEffect(viewModel) { viewModel.resetStatus() }
    DisposableEffect(viewModel) { onDispose { viewModel.cancelShots() } }
    val flash = rememberScanFeedback(viewModel.events)
    val foundCard = rememberFoundCardState()
    LaunchedEffect(viewModel) {
        viewModel.found.collect {
            foundCard.anchor(it.card)
            openCard(it.card.id)
        }
    }

    ScanSheetHost(state = state, onChoose = viewModel::choose) {
        val found = state.status is ScanStatus.Found
        val progress = rememberScanProgress(state.scanning, done = found || state.completing)
        GuideOverlay(highlight = found, foil = false, flash = flash, modifier = Modifier.fillMaxSize(), progress = progress)
        FoundCardAnchor(foundCard)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val frameBottom = with(LocalDensity.current) {
                GuideFrame.rectIn(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()).bottom.toDp()
            }
            val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val controlsHeight = 52.dp
            val top = maxOf(frameBottom + 12.dp, (frameBottom + maxHeight - bottomInset) / 2 - controlsHeight / 2)
            Row(
                modifier = Modifier.fillMaxWidth().offset(y = top),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            ) {
                CameraToggle(
                    label = "Torch",
                    icon = R.drawable.ic_flashlight_on,
                    on = state.torchOn,
                    onClick = viewModel::toggleTorch,
                )
            }
        }
    }
}

@Composable
private fun CameraToggle(
    label: String?,
    @DrawableRes icon: Int,
    on: Boolean,
    onClick: () -> Unit,
    contentDescription: String? = label,
    onBrush: Brush? = null,
    onContent: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val shape = CircleShape
    val onColor = MaterialTheme.colorScheme.primary
    Surface(onClick = onClick, shape = shape, color = Color.Transparent) {
        Row(
            modifier = Modifier
                .background(
                    brush = if (on) onBrush ?: SolidColor(onColor) else SolidColor(Color.Black.copy(alpha = 0.45f)),
                    shape = shape,
                )
                .border(1.dp, if (on) Color.Transparent else Color.White.copy(alpha = 0.35f), shape)
                .height(52.dp)
                .padding(horizontal = if (label == null) 14.dp else 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val tint = if (on) onContent else Color.White
            Icon(painterResource(icon), contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
            if (label != null) {
                Spacer(Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = tint)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CommitSessionSheet(state: ScannerUiState, onDismiss: () -> Unit, onCommit: (placeId: String) -> Unit) {
    var placeId by remember { mutableStateOf(LastPlace.validId()) }
    ActionSheet(onDismiss) {
        Text("Add ${state.cardCount} cards", style = MaterialTheme.typography.headlineSmallEmphasized)
        Text(
            "${formatPrice(state.totalValue)} on ${PriceSettings.market.label}. Added as near mint, foil or non-foil as marked; change single copies from the card's page.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
        )
        PlacePicker(selected = placeId, onSelect = { placeId = it })
        Spacer(Modifier.height(20.dp))
        val place = CollectionStore.container(placeId) ?: CollectionStore.main
        Button(
            onClick = { onCommit(place.id) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
        ) { Text("Add to ${place.name}") }
    }
}

@Composable
private fun CameraPreview(
    torchOn: Boolean,
    paused: Boolean,
    onFrame: (Snapshot?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            fun selector(width: Int, height: Int) = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(android.util.Size(width, height), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
                )
                .build()
            previewResolutionSelector = selector(1920, 1080)
            imageAnalysisResolutionSelector = selector(2560, 1440)
        }
    }

    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember { CameraWatcher(onFrame) }

    DisposableEffect(controller, lifecycleOwner) {
        Thread {
            Badges.get(context.applicationContext)
            LandPack.get(context.applicationContext)?.warmUp()
        }.start()
        controller.bindToLifecycle(lifecycleOwner)
        onDispose {
            controller.unbind()
            analyzer.close()
            executor.shutdown()
        }
    }

    DisposableEffect(controller, paused) {
        if (!paused) controller.setImageAnalysisAnalyzer(executor, analyzer)
        onDispose { controller.clearImageAnalysisAnalyzer() }
    }

    LaunchedEffect(torchOn) { controller.enableTorch(torchOn) }

    AndroidView(
        modifier = modifier.clipToBounds(),
        factory = { ctx ->
            PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                this.controller = controller
            }
        },
    )
}

@Composable
private fun GuideOverlay(
    highlight: Boolean,
    foil: Boolean,
    flash: ScanFlash,
    modifier: Modifier = Modifier,
    progress: () -> Float = { 0f },
) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val outline: Brush = when {
        highlight -> SolidColor(primary)
        foil -> Brush.sweepGradient(FoilColors + FoilColors.first())
        else -> SolidColor(Color.White)
    }
    Canvas(modifier) {
        val glow = flash.glow.value
        val rect = GuideFrame.rectIn(size.width, size.height)
        val corner = CornerRadius(rect.width() * 0.045f)
        val topLeft = Offset(rect.left, rect.top)
        val guideSize = Size(rect.width(), rect.height())

        val hole = Path().apply {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    rect.left, rect.top, rect.right, rect.bottom, corner
                )
            )
        }
        clipPath(hole, clipOp = ClipOp.Difference) {
            drawRect(Color.Black.copy(alpha = 0.45f))
        }
        if (glow > 0f) {
            drawRoundRect(primary.copy(alpha = 0.35f * glow), topLeft, guideSize, corner)
            val spread = 10.dp.toPx() * glow
            drawRoundRect(
                color = primary.copy(alpha = 0.5f * glow),
                topLeft = Offset(rect.left - spread / 2, rect.top - spread / 2),
                size = Size(rect.width() + spread, rect.height() + spread),
                cornerRadius = CornerRadius(corner.x + spread / 2),
                style = Stroke(width = spread),
            )
        }
        drawRoundRect(
            brush = outline,
            topLeft = topLeft,
            size = guideSize,
            cornerRadius = corner,
            style = Stroke(width = (if (highlight || foil) 4.dp.toPx() else 2.dp.toPx()) + 2.dp.toPx() * glow),
        )
        drawScanProgress(rect, corner.x, progress(), primary)

        val tickAlpha = (glow / 0.35f).coerceIn(0f, 1f)
        if (tickAlpha > 0f) {
            val c = Offset(rect.centerX(), rect.centerY())
            val r = 36.dp.toPx() * flash.pop.value
            drawCircle(primary.copy(alpha = tickAlpha), radius = r, center = c)
            val tick = Path().apply {
                moveTo(c.x - 0.42f * r, c.y + 0.02f * r)
                lineTo(c.x - 0.12f * r, c.y + 0.32f * r)
                lineTo(c.x + 0.45f * r, c.y - 0.28f * r)
            }
            drawPath(
                tick,
                onPrimary.copy(alpha = tickAlpha),
                style = Stroke(width = 0.16f * r, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun PrintingChoice(choice: Choice?, onChoose: (Choice, ScryfallCard?) -> Unit) {
    if (choice == null) return
    LazyRow(
        modifier = Modifier.statusBarsPadding().padding(top = 72.dp).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(choice.cards, key = { it.id }) { card ->
            Surface(
                onClick = { onChoose(choice, card) },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(Modifier.width(132.dp).padding(8.dp)) {
                    AsyncImage(
                        model = card.imageNormal,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(GuideFrame.CARD_ASPECT).turnedSideways(card.card.sideways).clip(RoundedCornerShape(6.dp)),
                    )
                    Text(
                        card.setName,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Text(
                        "${card.setCode.uppercase()} #${card.collectorNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            FilledTonalButton(onClick = { onChoose(choice, null) }) { Text("Skip") }
        }
    }
}


@Composable
private fun PermissionRationale(onRequest: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Camera access needed", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        Text(
            "The scanner reads cards with your camera. Images are processed on your phone and never uploaded.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRequest) { Text("Allow camera") }
    }
}
