package com.samuel.taskplanner.ads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Ads are switched off. To turn them on later, set ENABLED to true and put the ad view inside AdSlot.
object AdsConfig {
    const val ENABLED = false
}

@Composable
fun AdSlot(modifier: Modifier = Modifier) {
    if (!AdsConfig.ENABLED) return
    Box(modifier = modifier.fillMaxWidth().height(50.dp)) {
        // the ad banner view goes here
    }
}
