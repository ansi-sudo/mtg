package com.example.mtg

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.example.mtg.data.scryfall.ScryfallClient
import com.example.mtg.data.AppData
import com.example.mtg.data.settings.PageSettings
import com.example.mtg.data.settings.ScanSettings
import com.example.mtg.data.settings.PriceSettings
import com.example.mtg.data.settings.ThemeSettings
import com.example.mtg.data.life.LifeGameStore
import com.example.mtg.data.tags.DeckTags
import okhttp3.OkHttpClient

class MtgApplication : Application(), SingletonImageLoader.Factory {

    override fun onCreate() {
        super.onCreate()
        DeckTags.init(this)
        AppData.init(this)
        ThemeSettings.init(this)
        PageSettings.init(this)
        ScanSettings.init(this)
        PriceSettings.init(this)
        LifeGameStore.init(this)
    }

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
