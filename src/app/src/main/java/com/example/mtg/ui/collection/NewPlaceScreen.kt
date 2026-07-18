package com.example.mtg.ui.collection

import com.example.mtg.R
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.mtg.ui.theme.MTGTheme
import com.example.mtg.data.model.CardContainer
import com.example.mtg.data.model.ContainerType

/*
 * Full page for a new place instead of the old dialog. The header takes the colour of the
 * chosen kind (binder = primary, box = secondary, trade binder = tertiary) and fades between them.
 */

internal data class KindColors(val accent: Color, val onAccent: Color, val container: Color, val onContainer: Color)

@Composable
internal fun typeColors(type: ContainerType): KindColors {
    val c = MaterialTheme.colorScheme
    return when (type) {
        ContainerType.Binder -> KindColors(c.primary, c.onPrimary, c.primaryContainer, c.onPrimaryContainer)
        ContainerType.Box -> KindColors(c.secondary, c.onSecondary, c.secondaryContainer, c.onSecondaryContainer)
        ContainerType.TradeBinder -> KindColors(c.tertiary, c.onTertiary, c.tertiaryContainer, c.onTertiaryContainer)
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
    val block by animateColorAsState(tc.container, label = "block")
    val onBlock by animateColorAsState(tc.onContainer, label = "onBlock")
    val accent by animateColorAsState(tc.accent, label = "accent")
    val onAccent by animateColorAsState(tc.onAccent, label = "onAccent")

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(block, RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 16.dp, bottom = 28.dp),
            ) {
                IconButton(onClick = onClose) { Icon(painterResource(R.drawable.ic_close), "Close", tint = onBlock) }
                Box(
                    Modifier
                        .padding(start = 16.dp, top = 8.dp)
                        .size(72.dp)
                        .clip(MaterialShapes.Cookie9Sided.toShape())
                        .background(accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(type.icon()), null, tint = onAccent, modifier = Modifier.size(36.dp))
                }
                TextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    placeholder = { Text("Name it", style = MaterialTheme.typography.headlineMedium) },
                    textStyle = MaterialTheme.typography.headlineMedium,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { create() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = onBlock,
                        unfocusedTextColor = onBlock,
                        focusedIndicatorColor = onBlock,
                        cursorColor = onBlock,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }

            Text(
                "Kind",
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                modifier = Modifier.padding(start = 24.dp, top = 24.dp, bottom = 8.dp),
            )
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ContainerType.entries.forEachIndexed { i, kind ->
                    KindRow(kind, selected = kind == type, first = i == 0, last = i == ContainerType.entries.lastIndex) { type = kind }
                }
            }
        }
        Button(
            onClick = ::create,
            enabled = canCreate,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(56.dp),
        ) {
            Icon(painterResource(R.drawable.ic_add), null)
            Spacer(Modifier.width(8.dp))
            Text("Create ${type.label.lowercase()}", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun KindRow(kind: ContainerType, selected: Boolean, first: Boolean, last: Boolean, onClick: () -> Unit) {
    val tc = typeColors(kind)
    val row by animateColorAsState(
        if (selected) tc.container else MaterialTheme.colorScheme.surfaceContainer,
        label = "kindRow",
    )
    val big = 24.dp
    val small = 6.dp
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(
            topStart = if (first) big else small, topEnd = if (first) big else small,
            bottomStart = if (last) big else small, bottomEnd = if (last) big else small,
        ),
        color = row,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(MaterialShapes.Cookie4Sided.toShape()).background(if (selected) tc.accent else tc.container),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(kind.icon()), null, tint = if (selected) tc.onAccent else tc.onContainer)
            }
            Column(Modifier.padding(start = 16.dp).weight(1f)) {
                Text(kind.label, style = MaterialTheme.typography.titleMedium)
                Text(kind.hint(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) Icon(painterResource(R.drawable.ic_check), null, tint = tc.accent)
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun NewPlacePreview() {
    MTGTheme(dynamicColor = false) { Surface { NewPlaceScreen(onClose = {}, onCreate = { _, _ -> }) } }
}
