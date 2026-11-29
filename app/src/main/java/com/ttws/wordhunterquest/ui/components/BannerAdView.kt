package com.ttws.wordhunterquest.ui.components

import android.content.Context
import android.util.Log
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.ttws.wordhunterquest.ads.AdConfig
import com.ttws.wordhunterquest.ads.AdMobManager

/**
 * Resolves AdSize.getLargeAnchoredAdaptiveBannerAdSize(...) when supported by the runtime SDK,
 * falling back cleanly to AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(...).
 */
private fun resolveAdaptiveBannerSize(context: Context, adWidthDp: Int): AdSize {
    return try {
        val method = AdSize::class.java.getMethod(
            "getLargeAnchoredAdaptiveBannerAdSize",
            Context::class.java,
            Int::class.javaPrimitiveType
        )
        (method.invoke(null, context, adWidthDp) as? AdSize)
            ?: AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
    } catch (_: Throwable) {
        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidthDp)
    }
}

/**
 * Dedicated bottom anchored adaptive banner container that sits outside gameplay controls
 * and properly manages AdView pause/resume/destroy lifecycle cleanup.
 */
@Composable
fun BannerAdView(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val metrics = LocalResponsiveMetrics.current
    var isAdLoaded by remember { mutableStateOf(false) }
    var loadedHeightDp by remember { mutableIntStateOf(60) }
    var activeAdView by remember { mutableStateOf<AdView?>(null) }
    val skipAds = remember(context) { AdMobManager.shouldSkipAds(context) }

    // Never crowd short landscape viewports or trap D-pad focus on TV
    if (skipAds || metrics.isTv) {
        return
    }

    // Pause, resume, and destroy AdView cleanly with Activity/Compose lifecycle
    DisposableEffect(lifecycleOwner, activeAdView) {
        val adView = activeAdView
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> try { adView?.resume() } catch (_: Throwable) {}
                Lifecycle.Event.ON_PAUSE -> try { adView?.pause() } catch (_: Throwable) {}
                Lifecycle.Event.ON_DESTROY -> try { adView?.destroy() } catch (_: Throwable) {}
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                adView?.destroy()
            } catch (_: Throwable) {}
            if (activeAdView === adView) {
                activeAdView = null
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("banner_ad_container"),
        contentAlignment = Alignment.Center
    ) {
        val adaptiveWidthDp = maxWidth.value.toInt().coerceIn(320, 728)

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isAdLoaded) Modifier.height(loadedHeightDp.dp) else Modifier.height(0.dp)),
            factory = { ctx ->
                val container = FrameLayout(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                try {
                    val adSize = resolveAdaptiveBannerSize(ctx, adaptiveWidthDp)
                    loadedHeightDp = adSize.height.coerceIn(50, 100)
                    val adView = AdView(ctx).apply {
                        setAdSize(adSize)
                        adUnitId = AdConfig.BANNER_AD_UNIT_ID
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                isAdLoaded = true
                                Log.d("BannerAdView", "Adaptive banner loaded (${adSize.width}x${adSize.height})")
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                isAdLoaded = false
                                Log.w("BannerAdView", "Banner failed to load: ${error.message}")
                            }
                        }
                        loadAd(AdRequest.Builder().build())
                    }
                    activeAdView = adView
                    container.addView(
                        adView,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                    )
                } catch (t: Throwable) {
                    Log.w("BannerAdView", "Banner ad view unavailable on this device: ${t.message}")
                }
                container
            },
            onRelease = { container ->
                try {
                    for (i in 0 until container.childCount) {
                        (container.getChildAt(i) as? AdView)?.destroy()
                    }
                    container.removeAllViews()
                } catch (_: Throwable) {}
                activeAdView = null
            }
        )
    }
}
