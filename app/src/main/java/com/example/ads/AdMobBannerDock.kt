package com.example.ads

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.firebase.AdMobConfigDoc
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    var isOnline by remember { mutableStateOf(checkCurrentlyOnline(context)) }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            onDispose {}
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline = true
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    isOnline = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }

                override fun onLost(network: Network) {
                    isOnline = checkCurrentlyOnline(context)
                }
            }

            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()

            runCatching { cm.registerNetworkCallback(request, callback) }
            onDispose {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }

    return isOnline
}

private fun checkCurrentlyOnline(context: Context): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}

/**
 * Full-width Anchored Adaptive Banner safe dock controlled by live Admin AdMob config.
 * - Immediately hides & unmounts when Admin disables `adsEnabled` OR when offline.
 * - Automatically reloads when internet returns or Admin updates the Ad Unit ID.
 */
@Composable
fun SafeAdMobBannerDock(
    adMobConfig: AdMobConfigDoc = AdMobConfigDoc(),
    modifier: Modifier = Modifier
) {
    if (!adMobConfig.adsEnabled || adMobConfig.anchoredAdaptiveBannerUnitId.isBlank()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(8.dp)
                .testTag("admob_banner_dock_disabled")
        )
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isOnline = rememberIsOnline()
    val bannerUnitId = adMobConfig.anchoredAdaptiveBannerUnitId

    var isAdLoaded by remember(bannerUnitId) { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .heightIn(min = 56.dp)
            .testTag("admob_banner_dock"),
        contentAlignment = Alignment.Center
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)

        val adView = remember(context, bannerUnitId, adWidthDp) {
            runCatching {
                AdView(context).apply {
                    adUnitId = bannerUnitId
                    setAdSize(
                        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
                    )
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            isAdLoaded = true
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isAdLoaded = false
                        }
                    }
                }
            }.getOrNull()
        }

        LaunchedEffect(isOnline, adView) {
            if (adView == null) return@LaunchedEffect
            if (isOnline) {
                runCatching { adView.loadAd(AdRequest.Builder().build()) }
            } else {
                isAdLoaded = false
            }
        }

        DisposableEffect(lifecycleOwner, adView) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> runCatching { adView?.resume() }
                    Lifecycle.Event.ON_PAUSE -> runCatching { adView?.pause() }
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { adView?.destroy() }
            }
        }

        if (adView != null && isOnline) {
            AndroidView(
                factory = { adView },
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (isAdLoaded) 1f else 0f }
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            )
        }
    }
}

/**
 * Fixed Size Banner (320x50 `AdSize.BANNER`) controlled by Admin AdMob config.
 */
@Composable
fun FixedSizeAdMobBanner(
    adMobConfig: AdMobConfigDoc,
    modifier: Modifier = Modifier
) {
    if (!adMobConfig.adsEnabled || adMobConfig.fixedSizeBannerUnitId.isBlank()) return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isOnline = rememberIsOnline()
    val unitId = adMobConfig.fixedSizeBannerUnitId
    var isAdLoaded by remember(unitId) { mutableStateOf(false) }

    val adView = remember(context, unitId) {
        runCatching {
            AdView(context).apply {
                adUnitId = unitId
                setAdSize(AdSize.BANNER)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        isAdLoaded = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isAdLoaded = false
                    }
                }
            }
        }.getOrNull()
    }

    LaunchedEffect(isOnline, adView) {
        if (adView != null && isOnline) {
            runCatching { adView.loadAd(AdRequest.Builder().build()) }
        } else {
            isAdLoaded = false
        }
    }

    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { adView?.resume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { adView?.pause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { adView?.destroy() }
        }
    }

    if (adView != null && isOnline) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("admob_fixed_banner"),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { adView },
                modifier = Modifier.graphicsLayer { alpha = if (isAdLoaded) 1f else 0f }
            )
        }
    }
}

/**
 * Real Google AdMob Native Ad Card using official `NativeAdView`.
 * Only displays when Admin `adsEnabled == true` and a live NativeAd is loaded.
 */
@Composable
fun NativeAdBannerCard(
    nativeAd: NativeAd?,
    adsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!adsEnabled || nativeAd == null) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(18.dp))
            .padding(12.dp)
            .testTag("admob_native_ad_card")
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                NativeAdView(ctx).apply {
                    val container = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                    }
                    val badge = TextView(ctx).apply {
                        text = "Ad • Sponsored"
                        textSize = 10f
                        setTextColor(android.graphics.Color.parseColor("#B45309"))
                    }
                    val headline = TextView(ctx).apply {
                        textSize = 15f
                        setTypeface(null, android.graphics.Typeface.BOLD)
                        setTextColor(android.graphics.Color.parseColor("#0F172A"))
                    }
                    val body = TextView(ctx).apply {
                        textSize = 12.5f
                        setTextColor(android.graphics.Color.parseColor("#475569"))
                    }
                    val cta = Button(ctx).apply {
                        isAllCaps = false
                        setBackgroundColor(android.graphics.Color.parseColor("#1D9BF0"))
                        setTextColor(android.graphics.Color.WHITE)
                    }
                    container.addView(badge)
                    container.addView(headline)
                    container.addView(body)
                    container.addView(cta)
                    addView(container)

                    this.headlineView = headline
                    this.bodyView = body
                    this.callToActionView = cta
                }
            },
            update = { adView ->
                (adView.headlineView as? TextView)?.text = nativeAd.headline ?: ""
                (adView.bodyView as? TextView)?.text = nativeAd.body ?: ""
                val ctaBtn = adView.callToActionView as? Button
                if (nativeAd.callToAction != null) {
                    ctaBtn?.visibility = android.view.View.VISIBLE
                    ctaBtn?.text = nativeAd.callToAction
                } else {
                    ctaBtn?.visibility = android.view.View.GONE
                }
                adView.setNativeAd(nativeAd)
            }
        )
    }
}
