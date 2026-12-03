package com.wenubey.tally.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.wenubey.tally.MainViewModel
import com.wenubey.tally.data.DataStoreSettingsRepository
import com.wenubey.tally.data.RoomGameRepository
import com.wenubey.tally.data.SettingsRepository
import com.wenubey.tally.data.local.TallyDatabase
import com.wenubey.tally.domain.GameRepository
import com.wenubey.tally.feature.games.GamesViewModel
import com.wenubey.tally.feature.newgame.NewGameViewModel
import com.wenubey.tally.feature.play.PlayViewModel
import com.wenubey.tally.feature.settings.SettingsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import java.time.Clock

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

val dataModule = module {
    single {
        Room.databaseBuilder(androidContext(), TallyDatabase::class.java, "tally.db").build()
    }
    single<Clock> { Clock.systemDefaultZone() }
    single<GameRepository> { RoomGameRepository(get(), get()) }
    single<SettingsRepository> { DataStoreSettingsRepository(androidContext().settingsDataStore) }
}

val featureModule = module {
    viewModelOf(::MainViewModel)
    viewModelOf(::GamesViewModel)
    viewModelOf(::NewGameViewModel)
    viewModel { params -> PlayViewModel(gameId = params.get(), repository = get(), settingsRepository = get()) }
    viewModelOf(::SettingsViewModel)
}
