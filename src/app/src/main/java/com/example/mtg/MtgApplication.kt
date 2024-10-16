package com.example.mtg

import android.app.Application
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.LocalStore
import com.example.mtg.data.decks.DeckStore
import com.example.mtg.data.settings.ThemeSettings

class MtgApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        LocalStore.init(this)
        ThemeSettings.init(this)
        CollectionStore.load()
        DeckStore.load()
    }
}
