package com.wallscale.calligraphy

import com.wallscale.calligraphy.model.SampleArtwork

/** Cleaned, high-resolution stencils prepared from user-provided symbol references. */
internal object SymbolCatalog {
    private const val referenceCredit =
        "User-provided reference image; creator and redistribution permissions not independently verified."

    val all: List<SampleArtwork> = listOf(
        SampleArtwork(
            id = "symbol_ninja_mask",
            title = "Masked Ninja Silhouette",
            subtitle = "Icons & Symbols · character mark",
            arabic = "",
            assetPath = "symbol_references/ninja_mask.png",
            drawableRes = R.drawable.symbol_ninja_mask,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_wolf_wordmark",
            title = "Wolf Wordmark and Claw",
            subtitle = "Icons & Symbols · animal wordmark",
            arabic = "",
            assetPath = "symbol_references/wolf_wordmark.png",
            drawableRes = R.drawable.symbol_wolf_wordmark,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_claw_marks",
            title = "Four Claw Marks",
            subtitle = "Icons & Symbols · graphic mark",
            arabic = "",
            assetPath = "symbol_references/claw_marks.png",
            drawableRes = R.drawable.symbol_claw_marks,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_blue_bird_mark",
            title = "Blue Bird Social Mark",
            subtitle = "Icons & Symbols · bird silhouette",
            arabic = "",
            assetPath = "symbol_references/blue_bird_mark.png",
            drawableRes = R.drawable.symbol_blue_bird_mark,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_slashed_circle",
            title = "Slashed Circle Emblem",
            subtitle = "Icons & Symbols · geometric emblem",
            arabic = "",
            assetPath = "symbol_references/slashed_circle.png",
            drawableRes = R.drawable.symbol_slashed_circle,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_ai_knot",
            title = "Interlocking AI Knot",
            subtitle = "Icons & Symbols · interwoven mark",
            arabic = "",
            assetPath = "symbol_references/ai_knot.png",
            drawableRes = R.drawable.symbol_ai_knot,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_money_bag",
            title = "Money Bag Dollar",
            subtitle = "Icons & Symbols · finance icon",
            arabic = "",
            assetPath = "symbol_references/money_bag.png",
            drawableRes = R.drawable.symbol_money_bag,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_dollar_flow",
            title = "Dollar Flow Arrows",
            subtitle = "Icons & Symbols · finance icon",
            arabic = "",
            assetPath = "symbol_references/dollar_flow.png",
            drawableRes = R.drawable.symbol_dollar_flow,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_trader_wordmark",
            title = "Trader Wordmark",
            subtitle = "Icons & Symbols · lettering",
            arabic = "",
            assetPath = "symbol_references/trader_wordmark.png",
            drawableRes = R.drawable.symbol_trader_wordmark,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_fingerprint",
            title = "Fingerprint",
            subtitle = "Icons & Symbols · identity mark",
            arabic = "",
            assetPath = "symbol_references/fingerprint.png",
            drawableRes = R.drawable.symbol_fingerprint,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_t7_mark",
            title = "T7 Block Mark",
            subtitle = "Icons & Symbols · typographic mark",
            arabic = "",
            assetPath = "symbol_references/t7_mark.png",
            drawableRes = R.drawable.symbol_t7_mark,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_rising_peaks",
            title = "Rising Peak Arrow",
            subtitle = "Icons & Symbols · growth symbol",
            arabic = "",
            assetPath = "symbol_references/rising_peaks.png",
            drawableRes = R.drawable.symbol_rising_peaks,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_slider_controls",
            title = "Slider Controls",
            subtitle = "Icons & Symbols · settings icon",
            arabic = "",
            assetPath = "symbol_references/slider_controls.png",
            drawableRes = R.drawable.symbol_slider_controls,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_growth_chart",
            title = "Growth Chart Arrow",
            subtitle = "Icons & Symbols · chart symbol",
            arabic = "",
            assetPath = "symbol_references/growth_chart.png",
            drawableRes = R.drawable.symbol_growth_chart,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_upward_trend",
            title = "Upward Trend Mark",
            subtitle = "Icons & Symbols · growth symbol",
            arabic = "",
            assetPath = "symbol_references/upward_trend.png",
            drawableRes = R.drawable.symbol_upward_trend,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_game_over_pixel",
            title = "Game Over Pixel Lettering",
            subtitle = "Icons & Symbols · pixel lettering",
            arabic = "",
            assetPath = "symbol_references/game_over_pixel.png",
            drawableRes = R.drawable.symbol_game_over_pixel,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_mustache",
            title = "Handlebar Mustache",
            subtitle = "Icons & Symbols · silhouette",
            arabic = "",
            assetPath = "symbol_references/mustache.png",
            drawableRes = R.drawable.symbol_mustache,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_capsules",
            title = "Capsule Pills",
            subtitle = "Icons & Symbols · medical symbol",
            arabic = "",
            assetPath = "symbol_references/capsules.png",
            drawableRes = R.drawable.symbol_capsules,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_card_suits",
            title = "Playing Card Suits",
            subtitle = "Icons & Symbols · card emblems",
            arabic = "",
            assetPath = "symbol_references/card_suits.png",
            drawableRes = R.drawable.symbol_card_suits,
            attribution = referenceCredit
        ),
        SampleArtwork(
            id = "symbol_geometric_shark",
            title = "Geometric Shark",
            subtitle = "Icons & Symbols · animal silhouette",
            arabic = "",
            assetPath = "symbol_references/geometric_shark.png",
            drawableRes = R.drawable.symbol_geometric_shark,
            attribution = referenceCredit
        )
    )
}
