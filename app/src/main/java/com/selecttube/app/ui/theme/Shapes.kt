package com.selecttube.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Unified corner geometry across Select Tube.
 * Keep radii tight and architectural — avoid overly bubbly pill-everything defaults.
 */
val SelectTubeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // duration badges, micro-pills
    small      = RoundedCornerShape(8.dp),   // inputs, chips, compact thumbnails
    medium     = RoundedCornerShape(12.dp),  // video thumbnails, standard cards
    large      = RoundedCornerShape(16.dp),  // hero cards, dialogs, panels
    extraLarge = RoundedCornerShape(24.dp),  // modal bottom sheets, floating dock
)

object SelectTubeRadius {
    val Badge     = 4.dp
    val Input     = 8.dp
    val Thumbnail = 12.dp
    val Card      = 16.dp
    val Sheet     = 24.dp
    val Dock      = 28.dp
    val Pill      = 100.dp
}

object SelectTubeSpacing {
    val Xs            = 4.dp
    val Sm            = 8.dp
    val Md            = 12.dp
    val Lg            = 16.dp
    val Xl            = 24.dp
    val Xxl           = 32.dp
    val FeedCardGap   = 24.dp
    val HairlineWidth = 0.5.dp
    val MinTouchSize  = 48.dp
}
