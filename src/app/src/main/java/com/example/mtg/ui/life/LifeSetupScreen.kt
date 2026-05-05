package com.example.mtg.ui.life

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.mtg.R
import com.example.mtg.data.life.LifeFormat
import com.example.mtg.data.life.LifeGame
import com.example.mtg.data.life.GroupMember
import com.example.mtg.data.life.LifeGameStore
import com.example.mtg.data.life.PlayerGroup

private val LifePresets = listOf(20, 30, 40)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LifeSetupScreen(onBack: () -> Unit, onStart: (pickFirst: Boolean) -> Unit) {
    val saved = LifeGameStore.game
    var count by rememberSaveable { mutableStateOf(saved.players.size) }
    var life by rememberSaveable { mutableStateOf(saved.startingLife) }
    var format by rememberSaveable { mutableStateOf(saved.format) }
    var pickFirst by rememberSaveable { mutableStateOf(true) }
    val names = remember {
        mutableStateListOf<String>().apply {
            repeat(LifeGame.MAX_PLAYERS) { i -> add(saved.player(i)?.name?.takeUnless { it == defaultName(i) } ?: "") }
        }
    }
    val colors = remember {
        mutableStateListOf<Int>().apply { repeat(LifeGame.MAX_PLAYERS) { i -> add(saved.player(i)?.color ?: (i % LifeGame.COLOR_COUNT)) } }
    }
    var customLife by remember { mutableStateOf(false) }
    val resumable = saved.inProgress
    var confirmReplace by remember { mutableStateOf(false) }

    fun start() {
        var game = LifeGame.newGame(count, life, format = format)
        repeat(count) { i ->
            game = game.rename(i, names[i]).recolor(i, colors[i])
        }
        LifeGameStore.update { game }
        LifeGameStore.rememberNames((0 until count).map { names[it] })
        onStart(pickFirst)
    }

    fun swapSeats(a: Int, b: Int) {
        val n = names[a]; names[a] = names[b]; names[b] = n
        val c = colors[a]; colors[a] = colors[b]; colors[b] = c
    }

    fun loadGroup(group: PlayerGroup) {
        count = group.players.size.coerceIn(LifeGame.MIN_PLAYERS, LifeGame.MAX_PLAYERS)
        group.players.take(count).forEachIndexed { i, m ->
            names[i] = m.name.takeUnless { it == defaultName(i) }.orEmpty()
            colors[i] = m.color
        }
    }

    fun pickColor(i: Int, c: Int) {
        val other = (0 until count).firstOrNull { it != i && colors[it] == c }
        if (other != null) colors[other] = colors[i]
        colors[i] = c
    }

    var savingGroup by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<PlayerGroup?>(null) }
    if (savingGroup) SaveGroupDialog(
        onDismiss = { savingGroup = false },
        onSave = { groupName ->
            savingGroup = false
            LifeGameStore.saveGroup(PlayerGroup(groupName, (0 until count).map { GroupMember(names[it].ifBlank { defaultName(it) }, colors[it]) }))
        },
    )
    deleting?.let { g ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"${g.name}\"?") },
            text = { Text("The saved group is removed. Games aren't affected.") },
            confirmButton = { TextButton(onClick = { deleting = null; LifeGameStore.deleteGroup(g) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
    if (customLife) CustomLifeDialog(
        current = life,
        onDismiss = { customLife = false },
        onSet = { customLife = false; life = it },
    )
    if (confirmReplace) AlertDialog(
        onDismissRequest = { confirmReplace = false },
        title = { Text("Start a new game?") },
        text = { Text("The game in progress will be replaced.") },
        confirmButton = { TextButton(onClick = { confirmReplace = false; start() }) { Text("New game") } },
        dismissButton = { TextButton(onClick = { confirmReplace = false }) { Text("Cancel") } },
    )

    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Life counter") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), "Back") }
                },
                scrollBehavior = scroll,
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                Button(
                    onClick = { if (resumable) confirmReplace = true else start() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                        .height(56.dp),
                ) {
                    Text(if (resumable) "Start new game" else "Start game", style = MaterialTheme.typography.titleMedium)
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(bottom = 16.dp),
        ) {
            if (resumable) ResumeCard(saved, onResume = { onStart(false) })

            SetupLabel("Format")
            FormatPicker(
                selected = format,
                onSelect = { format = it; life = it.startingLife; count = it.players },
                modifier = Modifier.padding(horizontal = 24.dp),
            )

            SetupLabel("Players")
            ChoiceRow(
                options = (LifeGame.MIN_PLAYERS..LifeGame.MAX_PLAYERS).map { it.toString() to it },
                selected = count,
                onSelect = { count = it },
            )

            SetupLabel("Starting life")
            ChoiceRow(
                options = LifePresets.map { it.toString() to it } + ((if (life in LifePresets) "Other" else "$life") to -1),
                selected = if (life in LifePresets) life else -1,
                onSelect = { if (it == -1) customLife = true else life = it },
            )

            if (LifeGameStore.groups.isNotEmpty()) {
                SetupLabel("Groups")
                GroupChips(LifeGameStore.groups, onLoad = { loadGroup(it) }, onDelete = { deleting = it })
            }

            Row(Modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { SetupLabel("Seats") }
                TextButton(onClick = { savingGroup = true }, modifier = Modifier.padding(top = 12.dp)) { Text("Save as group") }
            }
            SetupHint("Lay the phone flat in the middle of the table. Turn order goes clockwise. Drag seats in the picture to swap players.")
            val used = (0 until count).map { names[it].trim() }.toSet()
            val suggestions = LifeGameStore.recentNames.filter { it !in used }
            if (suggestions.isNotEmpty() && (0 until count).any { names[it].isBlank() }) {
                RecentNames(suggestions, onPick = { picked ->
                    (0 until count).firstOrNull { names[it].isBlank() }?.let { names[it] = picked }
                })
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SeatPreview(count, colors, onSwap = { a, b -> swapSeats(a, b) }, modifier = Modifier.width(104.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(count) { i ->
                        PlayerField(
                            index = i,
                            name = names[i],
                            color = colors[i],
                            last = i == count - 1,
                            onName = { names[i] = it.take(LifeGame.MAX_NAME_LENGTH) },
                            onColor = { pickColor(i, it) },
                        )
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Switch) { pickFirst = !pickFirst }
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Pick who goes first", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Picks a random player when the game starts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = pickFirst, onCheckedChange = null)
            }
        }
    }
}

private fun defaultName(i: Int) = "Player ${i + 1}"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResumeCard(game: LifeGame, onResume: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Game in progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                game.players.forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).background(playerColor(p.color), CircleShape))
                        Text(" ${p.name} ", style = MaterialTheme.typography.bodyMedium)
                        Text("${p.life}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
            FilledTonalButton(onClick = onResume, modifier = Modifier.fillMaxWidth()) { Text("Resume game") }
        }
    }
}

@Composable
private fun SeatPreview(count: Int, colors: List<Int>, onSwap: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    val view = LocalView.current
    val bounds = remember { mutableStateMapOf<Int, Rect>() }
    var dragging by remember { mutableStateOf<Int?>(null) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var target by remember { mutableStateOf<Int?>(null) }
    val latestSwap by rememberUpdatedState(onSwap)
    Column(
        modifier
            .aspectRatio(9f / 18f)
            .border(2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .padding(4.dp),
    ) {
        seating(count).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth().zIndex(if (row.any { it.player == dragging }) 1f else 0f)) {
                row.forEach { seat ->
                    val p = seat.player
                    val lifted = dragging == p
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(2.dp)
                            .onGloballyPositioned { bounds[p] = it.boundsInRoot() }
                            .zIndex(if (lifted) 1f else 0f)
                            .graphicsLayer {
                                if (lifted) {
                                    translationX = offset.x
                                    translationY = offset.y
                                    scaleX = 1.1f
                                    scaleY = 1.1f
                                    shadowElevation = 12.dp.toPx()
                                    shape = RoundedCornerShape(10.dp)
                                }
                            }
                            .background(playerColor(colors[p]), RoundedCornerShape(10.dp))
                            .then(if (target == p) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(10.dp)) else Modifier)
                            .pointerInput(p) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragging = p
                                        offset = Offset.Zero
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        offset += amount
                                        val centre = (bounds[p] ?: return@detectDragGestures).center + offset
                                        val over = bounds.entries.firstOrNull { it.key != p && it.key < count && it.value.contains(centre) }?.key
                                        if (over != target) {
                                            target = over
                                            if (over != null) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        }
                                    },
                                    onDragEnd = {
                                        target?.let { latestSwap(p, it) }
                                        dragging = null; target = null; offset = Offset.Zero
                                    },
                                    onDragCancel = { dragging = null; target = null; offset = Offset.Zero },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${p + 1}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.rotate(seat.rotation.toFloat()),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecentNames(names: List<String>, onPick: (String) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        names.forEach { name ->
            SuggestionChip(
                onClick = { onPick(name) },
                label = { Text(name) },
                icon = { Icon(painterResource(R.drawable.ic_person), null, Modifier.size(16.dp)) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun GroupChips(groups: List<PlayerGroup>, onLoad: (PlayerGroup) -> Unit, onDelete: (PlayerGroup) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { g ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.large)
                    .combinedClickable(onClickLabel = "Use this group", onLongClickLabel = "Delete group", onLongClick = { onDelete(g) }) { onLoad(g) },
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        g.players.forEachIndexed { i, m ->
                            Box(
                                Modifier
                                    .padding(start = (i * 10).dp)
                                    .size(18.dp)
                                    .background(playerColor(m.color), CircleShape)
                                    .border(1.5.dp, MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            g.players.joinToString(", ") { it.name },
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 200.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveGroupDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save as group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Keeps everyone's name, colour and seat, to load in one tap next time.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    singleLine = true,
                    label = { Text("Group name") },
                    placeholder = { Text("Friday night") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name.trim()) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerField(index: Int, name: String, color: Int, last: Boolean, onName: (String) -> Unit, onColor: (Int) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = name,
        onValueChange = onName,
        singleLine = true,
        placeholder = { Text(defaultName(index)) },
        leadingIcon = {
            Box {
                Box(
                    Modifier
                        .size(32.dp)
                        .background(playerColor(color), CircleShape)
                        .clickable(onClickLabel = "Change colour of ${name.ifBlank { defaultName(index) }}") { choosing = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                DropdownMenu(expanded = choosing, onDismissRequest = { choosing = false }) {
                    FlowRow(
                        Modifier.width(200.dp).padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlayerColors.indices.forEach { c ->
                            Box(
                                Modifier
                                    .size(36.dp)
                                    .background(PlayerColors[c], CircleShape)
                                    .then(
                                        if (c == color.mod(PlayerColors.size)) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier,
                                    )
                                    .clickable { onColor(c); choosing = false },
                            )
                        }
                    }
                }
            }
        },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SetupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun SetupHint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
    )
}

@Composable
internal fun FormatPicker(selected: LifeFormat, onSelect: (LifeFormat) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LifeFormat.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { f ->
                    val on = f == selected
                    Surface(
                        selected = on,
                        onClick = { onSelect(f) },
                        shape = MaterialTheme.shapes.large,
                        color = if (on) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (on) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = if (on) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(f.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text(
                                formatSummary(f),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (on) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (pair.size == 1) Box(Modifier.weight(1f))
            }
        }
    }
}

internal fun formatSummary(f: LifeFormat): String = "${f.startingLife} life · ${f.players} players"
