package com.wenubey.tally

import android.app.Application
import com.wenubey.tally.di.dataModule
import com.wenubey.tally.di.featureModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class TallyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@TallyApplication)
            modules(dataModule, featureModule)
        }
    }
}
