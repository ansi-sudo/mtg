package com.example.mtg.scanner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.Finish
import java.util.concurrent.Executors

/*
 * Scanner. Camera preview + ML Kit text recognition, the view model looks the card up.
 * Collector line OCR works well in good light, glossy sleeves are a problem (glare).
 */

@Composable
fun ScannerScreen(viewModel: ScannerViewModel = viewModel()) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    if (!granted) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            Text("The scanner needs the camera.", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }, modifier = Modifier.padding(top = 16.dp)) {
                Text("Allow camera")
            }
        }
        return
    }

    val state by viewModel.state.collectAsState()
    var committing by remember { mutableStateOf(false) }
    if (committing) CommitDialog(
        count = state.cardCount,
        onDismiss = { committing = false },
        onConfirm = { place ->
            // scanned cards are near mint, in the printed language
            state.session.forEach { entry ->
                CollectionStore.add(
                    entry.card.card, place.id, entry.quantity,
                    finish = if (entry.foil) Finish.Foil else Finish.NonFoil,
                    language = entry.card.lang.uppercase(),
                )
            }
            viewModel.clearSession()
            committing = false
        },
    )
    Box(Modifier.fillMaxSize()) {
        CameraPreview(onLines = viewModel::onFrame, torchOn = state.torchOn)
        val flash = rememberScanFeedback(viewModel.events)
        GuideOverlay(flash, Modifier.fillMaxSize())
        FilterChip(
            selected = state.foilMode,
            onClick = viewModel::toggleFoilMode,
            label = { Text("Foil") },
            modifier = Modifier.align(Alignment.TopStart).padding(top = 40.dp, start = 16.dp),
        )
        FilledIconToggleButton(
            checked = state.torchOn,
            onCheckedChange = { viewModel.toggleTorch() },
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 40.dp, end = 16.dp),
        ) { Icon(painterResource(R.drawable.ic_flashlight_on), contentDescription = "Torch") }
        Text(
            when (val s = state.status) {
                ScanStatus.Searching -> "Hold a card in front of the camera"
                ScanStatus.LookingUp -> "Looking it up…"
                is ScanStatus.Added -> "Added ${s.card.name}"
                ScanStatus.NotFound -> "Couldn't find that card"
                is ScanStatus.Error -> s.message
            },
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
        SessionSheet(
            state = state,
            onQuantity = viewModel::changeQuantity,
            onClear = viewModel::clearSession,
            onCommit = { committing = true },
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun CameraPreview(onLines: (List<OcrLine>) -> Unit, torchOn: Boolean) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember { CardTextAnalyzer(onLines) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    LaunchedEffect(camera, torchOn) { camera?.cameraControl?.enableTorch(torchOn) }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { it.setAnalyzer(executor, analyzer) }
            provider.unbindAll()
            camera = provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            providerFuture.get().unbindAll()
            analyzer.close()
            executor.shutdown()
        }
    }
    AndroidView({ previewView }, Modifier.fillMaxSize())
}

// Dark outside, card shaped hole in the middle. Same rect the analyzer uses (GuideFrame).
@Composable
private fun GuideOverlay(flash: ScanFlash, modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Canvas(modifier) {
        val glow = flash.glow.value
        val r = GuideFrame.rectIn(size.width, size.height)
        val corner = CornerRadius(r.width() * 0.05f)
        val topLeft = Offset(r.left, r.top)
        val guideSize = Size(r.width(), r.height())
        val hole = Path().apply {
            addRoundRect(RoundRect(r.left, r.top, r.right, r.bottom, corner))
        }
        clipPath(hole, ClipOp.Difference) { drawRect(Color.Black.copy(alpha = 0.45f)) }
        if (glow > 0f) {
            drawRoundRect(primary.copy(alpha = 0.35f * glow), topLeft, guideSize, corner)
            val spread = 10.dp.toPx() * glow
            drawRoundRect(
                color = primary.copy(alpha = 0.5f * glow),
                topLeft = Offset(r.left - spread / 2, r.top - spread / 2),
                size = Size(r.width() + spread, r.height() + spread),
                cornerRadius = CornerRadius(corner.x + spread / 2),
                style = Stroke(width = spread),
            )
        }
        drawRoundRect(
            color = Color.White,
            topLeft = topLeft,
            size = guideSize,
            cornerRadius = corner,
            style = Stroke(width = 3.dp.toPx() + 2.dp.toPx() * glow),
        )
        // tick in the middle, pops in with a spring
        val tickAlpha = (glow / 0.35f).coerceIn(0f, 1f)
        if (tickAlpha > 0f) {
            val c = Offset(r.centerX(), r.centerY())
            val radius = 36.dp.toPx() * flash.pop.value
            drawCircle(primary.copy(alpha = tickAlpha), radius = radius, center = c)
            val tick = Path().apply {
                moveTo(c.x - 0.42f * radius, c.y + 0.02f * radius)
                lineTo(c.x - 0.12f * radius, c.y + 0.32f * radius)
                lineTo(c.x + 0.45f * radius, c.y - 0.28f * radius)
            }
            drawPath(
                tick,
                onPrimary.copy(alpha = tickAlpha),
                style = Stroke(width = 0.16f * radius, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommitDialog(count: Int, onDismiss: () -> Unit, onConfirm: (CardContainer) -> Unit) {
    var place by remember { mutableStateOf(CollectionStore.containers.firstOrNull()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add $count cards to") },
        text = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CollectionStore.containers.forEach { c ->
                    FilterChip(selected = c == place, onClick = { place = c }, label = { Text(c.name) })
                }
            }
        },
        confirmButton = { TextButton(enabled = place != null, onClick = { place?.let(onConfirm) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
