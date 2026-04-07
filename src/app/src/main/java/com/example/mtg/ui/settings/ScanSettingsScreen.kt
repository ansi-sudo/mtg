package com.example.mtg.ui.settings

import androidx.compose.runtime.Composable
import com.example.mtg.R
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.ui.components.SubPage

@Composable
fun ScanSettingsScreen(onBack: () -> Unit) {
    SubPage(title = "Scanning", onBack = onBack) {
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
