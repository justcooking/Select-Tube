package com.selecttube.app.takeout

import com.selecttube.app.ui.takeout.TakeoutImportUiState
import org.junit.Assert.assertEquals
import org.junit.Test

class TakeoutImportProgressTest {

    @Test
    fun `importProgress is 0 when total is 0`() {
        val state = TakeoutImportUiState(importProcessedCount = 0, importTotalCount = 0)
        assertEquals(0f, state.importProgress, 0.0001f)
    }

    @Test
    fun `importProgress computes fractional progress accurately`() {
        val state = TakeoutImportUiState(importProcessedCount = 35, importTotalCount = 70)
        assertEquals(0.5f, state.importProgress, 0.0001f)
    }

    @Test
    fun `importProgress clamps to 1 when processed exceeds total`() {
        val state = TakeoutImportUiState(importProcessedCount = 80, importTotalCount = 70)
        assertEquals(1f, state.importProgress, 0.0001f)
    }
}
