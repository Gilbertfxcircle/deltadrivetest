package com.deltaplax.nettools.core.ads

import android.content.Context
import com.deltaplax.nettools.BuildConfig
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration

/**
 * Applies global Mobile Ads SDK configuration. Kept separate from [com.deltaplax.nettools.DeltaApp]
 * so request settings (test devices, content rating, child-directed flags) live in one place.
 */
object AdManager {

    fun configure(context: Context) {
        val builder = RequestConfiguration.Builder()
            // Keep ads family-friendly / non-intrusive.
            .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)

        if (BuildConfig.USE_TEST_ADS) {
            // Emulators are test devices by default; add a placeholder for clarity.
            builder.setTestDeviceIds(listOf("EMULATOR"))
        }

        MobileAds.setRequestConfiguration(builder.build())
    }
}
