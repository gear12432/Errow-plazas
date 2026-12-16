package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.firebase.AdMobConfigDoc
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Centralized real-time AdMob Manager synced with Admin Panel Firestore config (`/app_config/admob`).
 * Supports all 7 AdMob formats:
 * 1. App Open
 * 2. Anchored Adaptive Banner (in AdMobBannerDock.kt)
 * 3. Fixed Size Banner (in AdMobBannerDock.kt)
 * 4. Rewarded Ads (runs on Claim Reward button tap!)
 * 5. Interstitial Ads
 * 6. Rewarded Interstitial Ads
 * 7. Native Ads
 *
 * When Admin turns OFF `adsEnabled`, all cached ads are cleared immediately and zero ads run.
 */
class AdMobManager(private val appContext: Context) {

    @Volatile
    private var config: AdMobConfigDoc = AdMobConfigDoc()

    private var appOpenAd: AppOpenAd? = null
    private var rewardedAd: RewardedAd? = null
    private var interstitialAd: InterstitialAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    private var isLoadingAppOpen = false
    private var isLoadingRewarded = false
    private var isLoadingInterstitial = false
    private var isLoadingRewardedInterstitial = false
    private var hasShownAppOpenThisSession = false

    private val _nativeAd = MutableStateFlow<NativeAd?>(null)
    val nativeAd: StateFlow<NativeAd?> = _nativeAd.asStateFlow()

    fun updateConfig(newConfig: AdMobConfigDoc) {
        val old = config
        config = newConfig
        if (!newConfig.adsEnabled) {
            clearAllAds()
            return
        }
        if (!old.adsEnabled || old.rewardedUnitId != newConfig.rewardedUnitId) {
            rewardedAd = null
            preloadRewarded()
        } else if (rewardedAd == null) {
            preloadRewarded()
        }

        if (!old.adsEnabled || old.interstitialUnitId != newConfig.interstitialUnitId) {
            interstitialAd = null
            preloadInterstitial()
        } else if (interstitialAd == null) {
            preloadInterstitial()
        }

        if (!old.adsEnabled || old.rewardedInterstitialUnitId != newConfig.rewardedInterstitialUnitId) {
            rewardedInterstitialAd = null
            preloadRewardedInterstitial()
        } else if (rewardedInterstitialAd == null) {
            preloadRewardedInterstitial()
        }

        if (!old.adsEnabled || old.appOpenUnitId != newConfig.appOpenUnitId) {
            appOpenAd = null
            preloadAppOpen()
        } else if (appOpenAd == null) {
            preloadAppOpen()
        }

        if (!old.adsEnabled || old.nativeUnitId != newConfig.nativeUnitId) {
            preloadNative()
        } else if (_nativeAd.value == null) {
            preloadNative()
        }
    }

    fun preloadAppOpen() {
        val cfg = config
        if (!cfg.adsEnabled || cfg.appOpenUnitId.isBlank() || isLoadingAppOpen || appOpenAd != null) return
        isLoadingAppOpen = true
        runCatching {
            AppOpenAd.load(
                appContext,
                cfg.appOpenUnitId,
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        isLoadingAppOpen = false
                        if (config.adsEnabled) appOpenAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingAppOpen = false
                        Log.d(TAG, "AppOpen load failed: ${error.message}")
                    }
                }
            )
        }.onFailure { isLoadingAppOpen = false }
    }

    fun showAppOpenIfReady(activity: Activity?) {
        val cfg = config
        if (!cfg.adsEnabled || hasShownAppOpenThisSession || activity == null) return
        val ad = appOpenAd ?: run {
            preloadAppOpen()
            return
        }
        hasShownAppOpenThisSession = true
        appOpenAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadAppOpen()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadAppOpen()
            }
        }
        runCatching { ad.show(activity) }
    }

    fun preloadRewarded() {
        val cfg = config
        if (!cfg.adsEnabled || cfg.rewardedUnitId.isBlank() || isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        runCatching {
            RewardedAd.load(
                appContext,
                cfg.rewardedUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoadingRewarded = false
                        if (config.adsEnabled) rewardedAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingRewarded = false
                        Log.d(TAG, "Rewarded load failed: ${error.message}")
                    }
                }
            )
        }.onFailure { isLoadingRewarded = false }
    }

    /**
     * Runs a real Rewarded Ad when the player clicks CLAIM REWARD!
     * - If Admin turned off ads (`adsEnabled == false`), immediately invokes `onGrantReward()`.
     * - If Rewarded Ad is ready, shows it and grants reward upon completion.
     * - If not ready yet (e.g. offline or slow network), loads on-demand or gracefully grants
     *   so the player never loses a completed level reward.
     */
    fun showRewardedAdForClaim(
        activity: Activity?,
        onGrantReward: () -> Unit,
        onAdDismissedWithoutReward: () -> Unit = {}
    ) {
        val cfg = config
        if (!cfg.adsEnabled || cfg.rewardedUnitId.isBlank() || activity == null) {
            onGrantReward()
            return
        }

        val readyAd = rewardedAd
        if (readyAd != null) {
            rewardedAd = null
            var earned = false
            readyAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded()
                    if (earned) {
                        onGrantReward()
                    } else {
                        onAdDismissedWithoutReward()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    preloadRewarded()
                    onGrantReward()
                }
            }
            runCatching {
                readyAd.show(activity) {
                    earned = true
                }
            }.onFailure {
                onGrantReward()
            }
            return
        }

        // Not preloaded yet: attempt fast real-time load, fallback gracefully on error/offline
        runCatching {
            RewardedAd.load(
                appContext,
                cfg.rewardedUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        if (!config.adsEnabled) {
                            onGrantReward()
                            return
                        }
                        var earned = false
                        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdDismissedFullScreenContent() {
                                preloadRewarded()
                                if (earned) onGrantReward() else onAdDismissedWithoutReward()
                            }

                            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                                preloadRewarded()
                                onGrantReward()
                            }
                        }
                        runCatching { ad.show(activity) { earned = true } }
                            .onFailure { onGrantReward() }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.d(TAG, "On-demand Rewarded load failed (offline/no fill): ${error.message}")
                        onGrantReward()
                    }
                }
            )
        }.onFailure {
            onGrantReward()
        }
    }

    fun preloadInterstitial() {
        val cfg = config
        if (!cfg.adsEnabled || cfg.interstitialUnitId.isBlank() || isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        runCatching {
            InterstitialAd.load(
                appContext,
                cfg.interstitialUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoadingInterstitial = false
                        if (config.adsEnabled) interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingInterstitial = false
                        Log.d(TAG, "Interstitial load failed: ${error.message}")
                    }
                }
            )
        }.onFailure { isLoadingInterstitial = false }
    }

    fun showInterstitialIfReady(activity: Activity?, onDone: () -> Unit) {
        val cfg = config
        val ad = interstitialAd
        if (!cfg.adsEnabled || activity == null || ad == null) {
            preloadInterstitial()
            onDone()
            return
        }
        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadInterstitial()
                onDone()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadInterstitial()
                onDone()
            }
        }
        runCatching { ad.show(activity) }.onFailure { onDone() }
    }

    fun preloadRewardedInterstitial() {
        val cfg = config
        if (!cfg.adsEnabled || cfg.rewardedInterstitialUnitId.isBlank() || isLoadingRewardedInterstitial || rewardedInterstitialAd != null) return
        isLoadingRewardedInterstitial = true
        runCatching {
            RewardedInterstitialAd.load(
                appContext,
                cfg.rewardedInterstitialUnitId,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        isLoadingRewardedInterstitial = false
                        if (config.adsEnabled) rewardedInterstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingRewardedInterstitial = false
                        Log.d(TAG, "RewardedInterstitial load failed: ${error.message}")
                    }
                }
            )
        }.onFailure { isLoadingRewardedInterstitial = false }
    }

    fun showRewardedInterstitialIfReady(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFinished: () -> Unit = {}
    ) {
        val cfg = config
        val ad = rewardedInterstitialAd
        if (!cfg.adsEnabled || activity == null || ad == null) {
            preloadRewardedInterstitial()
            onFinished()
            return
        }
        rewardedInterstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewardedInterstitial()
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadRewardedInterstitial()
                onFinished()
            }
        }
        runCatching { ad.show(activity) { onRewardEarned() } }.onFailure { onFinished() }
    }

    fun preloadNative() {
        val cfg = config
        if (!cfg.adsEnabled || cfg.nativeUnitId.isBlank()) {
            _nativeAd.value?.destroy()
            _nativeAd.value = null
            return
        }
        runCatching {
            val loader = AdLoader.Builder(appContext, cfg.nativeUnitId)
                .forNativeAd { ad ->
                    if (!config.adsEnabled) {
                        ad.destroy()
                        return@forNativeAd
                    }
                    _nativeAd.value?.destroy()
                    _nativeAd.value = ad
                }
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }
    }

    fun clearAllAds() {
        appOpenAd = null
        rewardedAd = null
        interstitialAd = null
        rewardedInterstitialAd = null
        _nativeAd.value?.destroy()
        _nativeAd.value = null
    }

    companion object {
        private const val TAG = "AdMobManager"
    }
}
