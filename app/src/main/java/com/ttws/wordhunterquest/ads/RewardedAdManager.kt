package com.ttws.wordhunterquest.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.OnUserEarnedRewardListener
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback

/**
 * Manages preloading and displaying the live Google AdMob Rewarded Interstitial Ad
 * (ca-app-pub-2042705130906630/2256544858) and grants rewards via OnUserEarnedRewardListener.
 */
class RewardedAdManager(private val context: Context) {

    private val tag = "RewardedAdManager"
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var isLoading = false

    init {
        preloadAd()
    }

    fun preloadAd() {
        if (isLoading || rewardedInterstitialAd != null || AdMobManager.shouldSkipAds(context)) return
        isLoading = true

        try {
            val adRequest = AdRequest.Builder().build()
            RewardedInterstitialAd.load(
                context.applicationContext,
                AdConfig.REWARDED_INTERSTITIAL_AD_UNIT_ID,
                adRequest,
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        isLoading = false
                        Log.d(tag, "Rewarded Interstitial Ad loaded successfully")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                        isLoading = false
                        Log.w(tag, "Rewarded Interstitial Ad failed to load: ${error.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoading = false
            rewardedInterstitialAd = null
            Log.w(tag, "Error loading rewarded interstitial ad: ${t.message}")
        }
    }

    fun isAdAvailable(): Boolean = rewardedInterstitialAd != null || AdMobManager.shouldSkipAds(context)

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (AdMobManager.shouldSkipAds(context)) {
            onRewardEarned()
            return
        }

        val ad = rewardedInterstitialAd
        if (ad == null) {
            preloadAd()
            onUnavailable()
            return
        }

        rewardedInterstitialAd = null // Consume current ad before displaying
        var rewardGranted = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(tag, "Rewarded interstitial dismissed. Reward granted = $rewardGranted")
                preloadAd()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(tag, "Rewarded interstitial failed to show: ${adError.message}")
                preloadAd()
                if (!rewardGranted) {
                    onUnavailable()
                }
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(tag, "Rewarded interstitial showed successfully")
            }
        }

        try {
            ad.show(
                activity,
                OnUserEarnedRewardListener { rewardItem ->
                    Log.d(tag, "User earned reward: ${rewardItem.amount} ${rewardItem.type}")
                    if (!rewardGranted) {
                        rewardGranted = true
                        onRewardEarned()
                    }
                }
            )
        } catch (t: Throwable) {
            Log.e(tag, "Error showing rewarded interstitial ad: ${t.message}")
            preloadAd()
            if (!rewardGranted) {
                onUnavailable()
            }
        }
    }
}
