package com.ttws.wordhunterquest.ads

/**
 * Centralized live Google AdMob configuration for Word Hunter Quest.
 * App ID matches com.google.android.gms.ads.APPLICATION_ID in AndroidManifest.xml.
 */
object AdConfig {

    // Live AdMob App ID
    const val ADMOB_APP_ID = "ca-app-pub-2042705130906630~3488803267"

    // Live Anchored Adaptive Banner Ad Unit ID
    const val BANNER_AD_UNIT_ID = "ca-app-pub-2042705130906630/8976644688"

    // Live Interstitial Ad Unit ID (between completed levels)
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2042705130906630/1569931609"

    // Live Rewarded Interstitial Ad Unit ID (for earning hints)
    const val REWARDED_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-2042705130906630/2256544858"

    // Number of completed levels between interstitial displays (e.g., levels 3, 6, 9, 12, 15, 18)
    const val INTERSTITIAL_LEVEL_INTERVAL = 3
}
