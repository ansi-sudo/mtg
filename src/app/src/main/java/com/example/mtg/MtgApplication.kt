package com.example.mtg

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.example.mtg.data.AppData
import com.example.mtg.data.LocalStore
import com.example.mtg.data.life.LifeGameStore
import com.example.mtg.data.tags.DeckTags
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.data.scryfall.ScryfallClient
import com.example.mtg.data.settings.ThemeSettings
import okhttp3.OkHttpClient

class MtgApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        LocalStore.init(this)
        ThemeSettings.init(this)
        LifeGameStore.init(this)
        DeckTags.init(this)
        PageSettings.init(this)
        ScanSettings.init(this)
        AppData.init(this)
    }

    // Coil 3 doesn't do networking by itself anymore. Scryfall's image CDN also wants a
    // proper User-Agent, so images go through okhttp with ours.
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val okHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", ScryfallClient.USER_AGENT)
                        .build()
                )
            }
            .build()
        return ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { okHttp })) }
            .crossfade(true)
            .build()
    }
}
