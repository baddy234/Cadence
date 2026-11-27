package com.example

import android.app.Application
import com.example.data.MediaRepository
import com.example.data.SafLibraryImporter
import com.example.data.SampleMediaSeeder
import com.example.data.db.CadenceDatabase
import com.example.data.prefs.PreferencesRepository
import com.example.playback.PlaybackStateBus

class AppContainer(application: Application) {
    val database: CadenceDatabase = CadenceDatabase.getInstance(application)
    val preferencesRepository: PreferencesRepository = PreferencesRepository(application)
    private val safImporter: SafLibraryImporter = SafLibraryImporter(application)
    private val sampleSeeder: SampleMediaSeeder = SampleMediaSeeder(application, database)
    val mediaRepository: MediaRepository = MediaRepository(database, safImporter, sampleSeeder)
    val playbackBus: PlaybackStateBus = PlaybackStateBus()
}

class CadenceApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
