package com.example.mtg

import android.app.Application
import com.example.mtg.data.CollectionStore
import com.example.mtg.data.LocalStore

class MtgApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        LocalStore.init(this)
        CollectionStore.load()
    }
}
