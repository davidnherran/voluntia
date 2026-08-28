package org.rise.app

import android.app.Application
import kotlinx.coroutines.launch
import org.rise.app.data.seed.SeedData
import org.rise.app.sync.SyncWorker

/**
 * Application entry point. Owns the manual DI container ([AppContainer]), seeds demo data on first
 * run, and schedules periodic background sync.
 */
class RiseApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.appScope.launch {
            runCatching { SeedData(container).seedIfEmpty() }
        }
        SyncWorker.schedule(this)
    }
}
