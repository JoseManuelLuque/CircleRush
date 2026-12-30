package com.pibardoslabs.circlerush.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.pibardoslabs.circlerush.BuildConfig

/**
 * The only ad in CircleRush: a single anchored adaptive AdMob banner at the
 * bottom of the Play screen. Defaults to Google's test IDs until real AdMob
 * IDs are configured in local.properties (ADMOB_APP_ID / ADMOB_BANNER_UNIT_ID).
 */
@Composable
fun AdBanner(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp),
        factory = { context ->
            AdView(context).apply {
                adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
                val metrics = context.resources.displayMetrics
                val widthDp = (metrics.widthPixels / metrics.density).toInt()
                setAdSize(
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                        context,
                        widthDp.coerceAtLeast(1)
                    )
                )
                loadAd(AdRequest.Builder().build())
            }
        }
    )
}
