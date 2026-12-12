package com.wallscale.calligraphy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleCatalogTest {
    @Test fun modernCollectionIsAvailableBeforeTraditionalCollection() {
        val modern = ModernSampleCatalog.all
        assertEquals(72, modern.size)
        assertTrue(modern.all { it.id.startsWith("modern_") })
        assertTrue(modern.first().id == "modern_bismillah")
    }

    @Test fun allCollectionsHaveUniqueSampleIds() {
        val samples = SampleCatalog.gallery
        assertEquals(594, samples.size)
        assertEquals(samples.size, samples.map { it.id }.distinct().size)
        assertEquals(72, samples.count { it.id.startsWith("modern_") })
        assertEquals(24, samples.count { it.id.startsWith("modern_color_") })
        assertEquals(11, samples.count { it.id.startsWith("quranic_") })
        assertEquals(224, samples.count { it.id.startsWith("wall_") })
        assertEquals(225, samples.count { it.id.startsWith("comic_") })
        assertEquals(62, samples.count {
            !it.id.startsWith("modern_") && !it.id.startsWith("quranic_") &&
                !it.id.startsWith("wall_") && !it.id.startsWith("comic_")
        })
    }

    @Test fun wallSketchesAreASeparateNonDevotionalCollection() {
        val drawings = WallDrawingCatalog.all
        assertEquals(224, drawings.size)
        assertEquals(drawings.size, drawings.map { it.id }.distinct().size)
        assertTrue(drawings.all { it.id.startsWith("wall_") })
        assertTrue(drawings.all { it.arabic.isBlank() })
        assertTrue(drawings.all { it.subtitle.startsWith("Pen sketch · ") })
        assertTrue(drawings.all { it.attribution.contains("Original pen-and-ink sketch") })
        assertEquals(drawings, SampleCatalog.gallery.filter { it.id.startsWith("wall_") })
    }

    @Test fun comicAndPopCollectionIsSeparateAndHasClearSourceNotes() {
        val comics = ComicCatalog.all
        assertEquals(225, comics.size)
        assertEquals(comics.size, comics.map { it.id }.distinct().size)
        assertTrue(comics.all { it.id.startsWith("comic_") })
        assertTrue(comics.all { it.subtitle.startsWith("Comic art · ") })
        assertEquals(comics, SampleCatalog.gallery.filter { it.id.startsWith("comic_") })
        assertTrue(comics.any { it.title == "Marvel Wordmark" })
        assertTrue(comics.any { it.title == "DC Comics Wordmark" })
        listOf(
            "Spider-Man", "Iron Man", "Captain America", "Thor", "Hulk", "Black Panther", "Wolverine",
            "Doctor Strange", "Captain Marvel", "Black Widow", "Batman", "Superman", "Wonder Woman",
            "The Flash", "Aquaman", "Green Lantern", "Cyborg", "Harley Quinn", "Green Arrow", "The Joker"
        ).forEach { character ->
            assertEquals(10, comics.count { it.title.startsWith(character) && !it.title.contains("Emblem") })
        }
        assertTrue(comics.filter { it.id.startsWith("comic_reference_") }
            .all { it.attribution.contains("permissions not independently verified") })
    }

    @Test fun colorfulCollectionIsDistinctAndLabeled() {
        val colorful = ModernSampleCatalog.all.filter { it.id.startsWith("modern_color_") }
        assertEquals(24, colorful.size)
        assertEquals(colorful.size, colorful.map { it.id }.distinct().size)
        assertTrue(colorful.all { it.subtitle.startsWith("Colorful · ") })
        assertTrue(colorful.all { it.arabic.isNotBlank() })
    }

    @Test fun quranicCollectionHasVerbatimReferencesAndTanzilAttribution() {
        val verses = QuranicSampleCatalog.all
        assertEquals(11, verses.size)
        assertEquals(verses.size, verses.map { it.id }.distinct().size)
        assertEquals(verses.size, verses.map { it.subtitle }.distinct().size)
        assertTrue(verses.all { it.id.startsWith("quranic_") })
        assertTrue(verses.all { it.arabic.isNotBlank() })
        assertTrue(verses.all { it.attribution.contains("Tanzil Quran Text") })
        assertTrue(QuranicSampleCatalog.copyrightNotice.contains("CHANGING IT IS NOT ALLOWED"))
        assertTrue(QuranicSampleCatalog.copyrightNotice.contains("tanzil.net"))
        assertEquals(verses, SampleCatalog.gallery.filter { it.id.startsWith("quranic_") })
    }

    @Test fun everySampleHasAnAssetAndThumbnailPath() {
        SampleCatalog.gallery.forEach { sample ->
            assertTrue(sample.id.isNotBlank())
            assertTrue(sample.assetPath.endsWith(".png"))
            assertTrue(sample.drawableRes != 0)
        }
    }
}
