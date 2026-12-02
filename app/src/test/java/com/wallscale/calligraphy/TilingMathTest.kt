package com.wallscale.calligraphy

import com.wallscale.calligraphy.model.LengthUnit
import com.wallscale.calligraphy.model.PageOrientation
import com.wallscale.calligraphy.model.PaperPreset
import com.wallscale.calligraphy.model.ScaleMode
import com.wallscale.calligraphy.util.TilingMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TilingMathTest {
    @Test fun portraitAndLandscapePaperSizesAreExact() {
        assertEquals(21.0 to 29.7, TilingMath.paperSizeCm(PaperPreset.A4, PageOrientation.PORTRAIT, 0.0, 0.0, LengthUnit.CM))
        assertEquals(29.7 to 21.0, TilingMath.paperSizeCm(PaperPreset.A4, PageOrientation.LANDSCAPE, 0.0, 0.0, LengthUnit.CM))
        assertEquals(42.0 to 59.4, TilingMath.paperSizeCm(PaperPreset.A2, PageOrientation.PORTRAIT, 0.0, 0.0, LengthUnit.CM))
    }

    @Test fun fitModePreservesAspectRatioAndCentresDesign() {
        val result = TilingMath.compute(
            wallWidthCm = 100.0, wallHeightCm = 60.0,
            imageAspect = 2.0, mode = ScaleMode.FIT_WALL,
            sheetWidthCm = 21.0, sheetHeightCm = 29.7,
            overlapCm = 0.0
        )
        assertEquals(100.0, result.designWidthCm, 0.0001)
        assertEquals(50.0, result.designHeightCm, 0.0001)
        assertEquals(2.0, result.designWidthCm / result.designHeightCm, 0.0001)
        assertTrue(result.offsetY > 0)
    }

    @Test fun exactModeMapsArtworkToExactWallDimensions() {
        val result = TilingMath.compute(
            wallWidthCm = 100.0, wallHeightCm = 60.0,
            imageAspect = 2.0, mode = ScaleMode.EXACT_WALL,
            sheetWidthCm = 21.0, sheetHeightCm = 29.7,
            overlapCm = 0.5
        )
        assertEquals(100.0, result.designWidthCm, 0.0001)
        assertEquals(60.0, result.designHeightCm, 0.0001)
        assertEquals(5, result.cols)
        assertEquals(3, result.rows)
        assertEquals(0.5, result.overlapCm, 0.0001)
        assertEquals(103.0, result.totalTiledWidthCm, 0.0001)
        assertEquals(89.1, result.totalTiledHeightCm, 0.0001)
        assertEquals("A1", result.tiles.first().label)
    }

    @Test fun overlapReducesNextSheetStepAndLabelsRunRowMajor() {
        val result = TilingMath.compute(
            wallWidthCm = 42.0, wallHeightCm = 29.7,
            imageAspect = 42.0 / 29.7, mode = ScaleMode.EXACT_WALL,
            sheetWidthCm = 21.0, sheetHeightCm = 29.7,
            overlapCm = 1.0
        )
        assertEquals(3, result.cols)
        assertEquals(1, result.rows)
        assertEquals(listOf("A1", "A2", "A3"), result.tiles.map { it.label })
        assertEquals(61.0, result.totalTiledWidthCm, 0.0001)
        assertEquals(29.7, result.totalTiledHeightCm, 0.0001)
    }

    @Test fun rowLabelsContinuePastZ() {
        assertEquals("Z", TilingMath.rowLabel(25))
        assertEquals("AA", TilingMath.rowLabel(26))
        assertEquals("AB", TilingMath.rowLabel(27))
        assertEquals("BA", TilingMath.rowLabel(52))
    }

    @Test fun customSheetSupportsMillimetres() {
        assertEquals(24.5 to 17.0, TilingMath.paperSizeCm(PaperPreset.CUSTOM, PageOrientation.PORTRAIT, 245.0, 170.0, LengthUnit.MM))
    }
}