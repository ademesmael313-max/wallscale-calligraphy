package com.wallscale.calligraphy.model

import androidx.annotation.FontRes
import com.wallscale.calligraphy.R

/** Bundled Arabic calligraphy faces available to the text composer. */
enum class CalligraphyStyle(
    val label: String,
    val arabicLabel: String,
    val description: String,
    @FontRes val fontRes: Int
) {
    NASKH(
        label = "Naskh",
        arabicLabel = "نسخ",
        description = "Amiri · balanced book hand",
        fontRes = R.font.amiri_regular
    ),
    RUQAA(
        label = "Ruqaa",
        arabicLabel = "رقعة",
        description = "Aref Ruqaa · bold everyday script",
        fontRes = R.font.aref_ruqaa_regular
    ),
    KUFI(
        label = "Kufi",
        arabicLabel = "كوفي",
        description = "Reem Kufi · geometric and modern",
        fontRes = R.font.reem_kufi_regular
    )
}
