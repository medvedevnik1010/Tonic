package com.tonic.app

import android.app.Application
import com.tonic.app.core.di.dispatcherModule
import com.tonic.app.feature.tonic.di.tonicModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@App)
            modules(
                dispatcherModule,
                tonicModule,
            )
        }
    }
}
