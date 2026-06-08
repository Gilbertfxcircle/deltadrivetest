package com.deltaplax.nettools.core.ads

import com.deltaplax.nettools.BuildConfig

/**
 * Central place for AdMob unit IDs.
 *
 * In debug builds ([BuildConfig.USE_TEST_ADS] == true) Google's official sample
 * ad units are used so that no real impressions are ever generated during
 * development. Release builds use the production units provided by
 * Delta Plax Technologies.
 */
object AdMobConfig {

    // Production units
    private const val PROD_BANNER = "ca-app-pub-5160809355863864/9068473282"

    // Google sample/test units (safe to click)
    private const val TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"

    val bannerUnitId: String
        get() = if (BuildConfig.USE_TEST_ADS) TEST_BANNER else PROD_BANNER

    /**
     * A production rewarded unit has not been issued yet, so the test unit is
     * always used until one is configured. Replace with the real unit when ready.
     */
    val rewardedUnitId: String
        get() = TEST_REWARDED
}
