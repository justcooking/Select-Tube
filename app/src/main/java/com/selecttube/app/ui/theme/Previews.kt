package com.selecttube.app.ui.theme

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * Multi-preview matrix for verifying every core UI component across
 * compact phones, accessibility font scaling, tablets, and light mode.
 */
@Preview(
    name            = "Phone · Cinema Dark",
    widthDp         = 360,
    uiMode          = Configuration.UI_MODE_NIGHT_YES,
    showBackground  = true,
    backgroundColor = 0xFF09090B,
)
@Preview(
    name            = "Phone · Large Font (1.5x)",
    widthDp         = 360,
    fontScale       = 1.5f,
    uiMode          = Configuration.UI_MODE_NIGHT_YES,
    showBackground  = true,
    backgroundColor = 0xFF09090B,
)
@Preview(
    name            = "Tablet · Cinema Dark",
    widthDp         = 840,
    heightDp        = 600,
    uiMode          = Configuration.UI_MODE_NIGHT_YES,
    showBackground  = true,
    backgroundColor = 0xFF09090B,
)
@Preview(
    name            = "Phone · Warm Parchment",
    widthDp         = 360,
    uiMode          = Configuration.UI_MODE_NIGHT_NO,
    showBackground  = true,
    backgroundColor = 0xFFF6F5F1,
)
annotation class SelectTubePreviews
