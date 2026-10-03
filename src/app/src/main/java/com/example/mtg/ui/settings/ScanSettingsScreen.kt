package com.example.mtg.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.example.mtg.R
import com.example.mtg.data.settings.ScanMode
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.ui.components.SegmentedEntry
import com.example.mtg.ui.components.SegmentedGroup
import com.example.mtg.ui.components.SubPage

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
        val tapMenu = ScanSettings.tapOpensMenu
        PageGroup("Scan button", R.drawable.ic_tune) {
            listOf(
                SwitchRow(
                    "Tap shows both scanners",
                    "Tapping Scan opens a menu with both, instead of ${ScanSettings.defaultMode.label}",
                    tapMenu,
                    ScanSettings::chooseTapOpensMenu,
                ),
                SwitchRow(
                    "Hold to pick a scanner",
                    if (tapMenu) "Not needed while a tap shows both" else "Press and hold Scan for a menu with both",
                    ScanSettings.holdOpensMenu,
                    ScanSettings::chooseHoldOpensMenu,
                    enabled = !tapMenu,
                ),
            )
        }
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

internal fun ScanMode.icon(): Int = when (this) {
    ScanMode.Quick -> R.drawable.ic_document_scanner
    ScanMode.Bulk -> R.drawable.ic_style
}
