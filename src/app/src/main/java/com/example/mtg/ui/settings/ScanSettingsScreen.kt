package com.example.mtg.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.mtg.R
import com.example.mtg.data.settings.ScanMode
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.data.settings.SwipeAction
import com.example.mtg.ui.components.SegmentedEntry
import com.example.mtg.ui.components.SegmentedGroup
import com.example.mtg.ui.components.SubPage
import kotlin.math.roundToInt

@Composable
fun ScanSettingsScreen(onBack: () -> Unit) {
    SubPage(title = "Scanning", onBack = onBack) {
        Column {
            GroupHeading("Default scanner", R.drawable.ic_document_scanner)
            SegmentedGroup(
                ScanMode.entries.map { mode ->
                    SegmentedEntry(
                        title = mode.label,
                        subtitle = mode.description,
                        icon = mode.icon(),
                        onClick = { ScanSettings.chooseDefaultMode(mode) },
                        trailingIcon = if (mode == ScanSettings.defaultMode) R.drawable.ic_check else null,
                    )
                },
            )
        }
        AutoAddSetting()
        SwipeSettings()
        PageGroup("When a card is scanned", R.drawable.ic_volume_up) {
            listOf(
                SwitchRow(
                    "Sound",
                    "A short tone, only while your ringer is on",
                    ScanSettings.sound,
                    ScanSettings::chooseSound,
                ),
                SwitchRow(
                    "Vibration",
                    "A firm double buzz, so you can scan without looking",
                    ScanSettings.vibrate,
                    ScanSettings::chooseVibrate,
                ),
            )
        }
    }
}

@Composable
private fun AutoAddSetting() {
    val c = MaterialTheme.colorScheme
    val seconds = ScanSettings.autoAddSeconds
    val range = ScanSettings.autoAddRange
    val label = secondsLabel(seconds)
    Column {
        GroupHeading("Auto add in bulk scan", R.drawable.ic_add)
        Surface(shape = RoundedCornerShape(24.dp), color = c.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Wait before adding", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "How long a scanned card shows before it is added",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.onSurfaceVariant,
                        )
                    }
                    Text(label, style = MaterialTheme.typography.titleMedium, color = c.primary)
                }
                Slider(
                    value = seconds,
                    onValueChange = ScanSettings::chooseAutoAddSeconds,
                    valueRange = range,
                    steps = ((range.endInclusive - range.start) / ScanSettings.AUTO_ADD_STEP).roundToInt() - 1,
                    modifier = Modifier.semantics { stateDescription = label },
                )
            }
        }
    }
}

private fun secondsLabel(seconds: Float): String =
    if (seconds % 1f == 0f) "${seconds.toInt()} s" else "$seconds s"

@Composable
private fun SwipeSettings() {
    var choosingRight by rememberSaveable { mutableStateOf<Boolean?>(null) }
    Column {
        GroupHeading("Swipes in the bulk scan list", R.drawable.ic_swap_horiz)
        SegmentedGroup(
            listOf(
                SegmentedEntry(
                    title = "Swipe right",
                    subtitle = ScanSettings.swipeRight.label,
                    icon = ScanSettings.swipeRight.icon(),
                    onClick = { choosingRight = true },
                ),
                SegmentedEntry(
                    title = "Swipe left",
                    subtitle = ScanSettings.swipeLeft.label,
                    icon = ScanSettings.swipeLeft.icon(),
                    onClick = { choosingRight = false },
                ),
            ),
        )
    }
    when (choosingRight) {
        true -> SwipeActionDialog("Swipe right", ScanSettings.swipeRight, ScanSettings::chooseSwipeRight) { choosingRight = null }
        false -> SwipeActionDialog("Swipe left", ScanSettings.swipeLeft, ScanSettings::chooseSwipeLeft) { choosingRight = null }
        null -> {}
    }
}

@Composable
private fun SwipeActionDialog(title: String, selected: SwipeAction, onChoose: (SwipeAction) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup()) {
                SwipeAction.entries.forEach { action ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .selectable(selected = action == selected, role = Role.RadioButton) {
                                onChoose(action)
                                onDismiss()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        RadioButton(selected = action == selected, onClick = null)
                        Text(action.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun SwipeAction.icon(): Int = when (this) {
    SwipeAction.SwitchFinish -> R.drawable.ic_auto_awesome
    SwipeAction.AddOne -> R.drawable.ic_add
    SwipeAction.RemoveOne -> R.drawable.ic_remove
    SwipeAction.RemoveAll -> R.drawable.ic_delete
    SwipeAction.Nothing -> R.drawable.ic_close
}

internal fun ScanMode.icon(): Int = when (this) {
    ScanMode.Quick -> R.drawable.ic_document_scanner
    ScanMode.Bulk -> R.drawable.ic_style
}
