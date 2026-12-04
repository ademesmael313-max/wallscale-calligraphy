package com.wallscale.calligraphy.model

import androidx.annotation.DrawableRes

/** Built-in, openly licensed sample calligraphy shown in the artwork picker. */
data class SampleArtwork(
    val id: String,
    val title: String,
    val subtitle: String,
    val arabic: String,
    /** Full-resolution rasterized asset kept in app assets for tiling/PDF export. */
    val assetPath: String,
    @DrawableRes val drawableRes: Int,
    /** Source credit included in attribution UI and exported PDF metadata. */
    val attribution: String = ""
)