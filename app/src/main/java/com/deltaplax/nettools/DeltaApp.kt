package com.deltaplax.nettools

import android.app.Application
import com.deltaplax.nettools.core.ads.AdManager
import com.deltaplax.nettools.di.ServiceLocator
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point.
 *
 * Responsibilities:
 *  - Initialise the lightweight [ServiceLocator] (manual DI graph).
 *  - Initialise the Google Mobile Ads SDK off the main thread at startup.
 */
class DeltaApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        ServiceLocator.init(this)

        // Initialise AdMob on a background thread to keep startup fast.
        appScope.launch {
            MobileAds.initialize(this@DeltaApp) {
                // SDK ready. AdManager applies test-device config when in debug.
            }
            AdManager.configure(this@DeltaApp)
        }
    }
}
