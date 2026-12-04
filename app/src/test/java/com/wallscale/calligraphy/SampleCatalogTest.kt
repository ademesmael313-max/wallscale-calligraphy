package com.wallscale.calligraphy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleCatalogTest {
    @Test fun modernCollectionIsAvailableBeforeTraditionalCollection() {
        val modern = ModernSampleCatalog.all
        assertEquals(12, modern.size)
        assertTrue(modern.all { it.id.startsWith("modern_") })
        assertTrue(modern.first().id == "modern_bismillah")
    }

    @Test fun modernAndTraditionalGalleriesHaveUniqueSampleIds() {
        val samples = SampleCatalog.gallery
        assertEquals(74, samples.size)
        assertEquals(samples.size, samples.map { it.id }.distinct().size)
        assertEquals(12, samples.count { it.id.startsWith("modern_") })
        assertEquals(62, samples.count { !it.id.startsWith("modern_") })
    }

    @Test fun everySampleHasAnAssetAndThumbnailPath() {
        SampleCatalog.gallery.forEach { sample ->
            assertTrue(sample.id.isNotBlank())
            assertTrue(sample.assetPath.endsWith(".png"))
            assertTrue(sample.drawableRes != 0)
        }
    }
}
