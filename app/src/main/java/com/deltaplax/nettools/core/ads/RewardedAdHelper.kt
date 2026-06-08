package com.deltaplax.nettools.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * Lightweight wrapper around a single [RewardedAd] instance.
 *
 * Used for *optional* premium actions (e.g. exporting an advanced PDF report).
 * The user is never forced to watch an ad; the calling screen offers it as a
 * choice and falls back gracefully when no ad is available.
 */
class RewardedAdHelper(private val context: Context) {

    private var rewardedAd: RewardedAd? = null
    private var loading = false

    fun preload() {
        if (rewardedAd != null || loading) return
        loading = true
        RewardedAd.load(
            context,
            AdMobConfig.rewardedUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    loading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    loading = false
                }
            }
        )
    }

    val isReady: Boolean get() = rewardedAd != null

    /**
     * Shows the ad if available and invokes [onReward] when the user earns it.
     * If no ad is loaded, [onReward] is invoked immediately so the feature still
     * works (non-intrusive policy), and a fresh ad is preloaded for next time.
     */
    fun showOrProceed(activity: Activity, onReward: () -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            onReward()
            preload()
            return
        }
        ad.show(activity) { onReward() }
        rewardedAd = null
        preload()
    }
}
