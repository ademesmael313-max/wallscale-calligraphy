package com.wallscale.calligraphy.model

/** A rectangle in a top-left origin coordinate system. Used for cm-space math. */
data class RectD(
    val left: Double,
    val top: Double,
    val right: Double,
    val bottom: Double
) {
    val width: Double get() = right - left
    val height: Double get() = bottom - top
    val isEmpty: Boolean get() = width <= 0.0 || height <= 0.0

    /** Returns the overlapping region, or null when the rectangles do not overlap. */
    fun intersect(other: RectD): RectD? {
        val l = maxOf(left, other.left)
        val t = maxOf(top, other.top)
        val r = minOf(right, other.right)
        val b = minOf(bottom, other.bottom)
        return if (r > l && b > t) RectD(l, t, r, b) else null
    }
}

enum class ScaleMode {
    /** Preserve the artwork aspect ratio and fit it inside the wall rectangle. */
    FIT_WALL,

    /** Map the artwork onto the exact wall width and height (1:1 wall scale). */
    EXACT_WALL
}

enum class PaperPreset(val displayName: String, val widthMm: Float, val heightMm: Float) {
    A4("A4", 210f, 297f),
    A3("A3", 297f, 420f),
    A2("A2", 420f, 594f),
    CUSTOM("Custom", 0f, 0f)
}

enum class PageOrientation { PORTRAIT, LANDSCAPE }

enum class LengthUnit(val label: String) {
    CM("cm"),
    MM("mm");

    fun toCm(value: Double): Double = when (this) {
        CM -> value
        MM -> value / 10.0
    }
}

/** An app-owned copy of the user's picture. [width]/[height] are EXIF-oriented pixels. */
data class SourceImage(
    val path: String,
    val width: Int,
    val height: Int,
    val exifOrientation: Int,
    /** Source credit propagated to UI/PDF when the image is bundled artwork. */
    val attribution: String? = null
)

/** Normalized crop in oriented-image coordinates (0..1). Null means the full image. */
data class CropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    fun isValid(): Boolean = left >= 0f && top >= 0f && right <= 1f && bottom <= 1f &&
        width > 0.001f && height > 0.001f

    companion object {
        val FULL = CropRect(0f, 0f, 1f, 1f)
    }
}

/** One physical sheet in the tiling grid. [rectCm] includes its overlap allowance. */
data class Tile(
    val row: Int,
    val col: Int,
    val label: String,
    val rectCm: RectD,
    /** The part of this sheet that actually carries artwork (null = blank sheet). */
    val designIntersectionCm: RectD?
)

data class TilingResult(
    val wallWidthCm: Double,
    val wallHeightCm: Double,
    /** Size of the artwork after scaling, in real-world centimetres. */
    val designWidthCm: Double,
    val designHeightCm: Double,
    /**
     * The wall rectangle inside the tiled paper area, in cm from the paper's
     * top-left corner. The sheet grid is quantized, so the wall usually ends
     * partway across the outer sheets; this rectangle is where it really ends.
     */
    val wallRectCm: RectD,
    val sheetWidthCm: Double,
    val sheetHeightCm: Double,
    val overlapCm: Double,
    val rows: Int,
    val cols: Int,
    /** Total paper coverage including the overlap areas. */
    val totalTiledWidthCm: Double,
    val totalTiledHeightCm: Double,
    /** Top-left of the design inside the tiled paper area (design is centred). */
    val offsetX: Double,
    val offsetY: Double,
    val tiles: List<Tile>,
    /** Effective source resolution at the chosen physical size. */
    val effectiveDpi: Int?
) {
    val sheetCount: Int get() = tiles.size
    /** The artwork inside the paper area (the artwork is centred on the wall). */
    val designRectCm: RectD
        get() = RectD(offsetX, offsetY, offsetX + designWidthCm, offsetY + designHeightCm)

    /** Space between the wall edge and the artwork on the left/top sides. */
    val wallMarginXCm: Double get() = designRectCm.left - wallRectCm.left
    val wallMarginYCm: Double get() = designRectCm.top - wallRectCm.top
}