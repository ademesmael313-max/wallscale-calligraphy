package com.wallscale.calligraphy.model

import androidx.annotation.DrawableRes

/** Built-in, openly licensed sample calligraphy shown in the artwork picker. */
data class SampleArtwork(
    val id: String,
    val title: String,
    val subtitle: String,
    val arabic: String,
    val fileName: String,
    @DrawableRes val drawableRes: Int
)