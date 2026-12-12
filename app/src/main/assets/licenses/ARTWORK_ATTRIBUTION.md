# Built-in calligraphy sample artwork attribution

The app includes **72 contemporary, geometric Kufi compositions** (including **24 colorful layered designs**), **11 Qur'anic ayah designs**, **224 original pen-and-ink Wall Sketches**, **225 Comics & Pop designs**, **77 Icons & Symbols references**, and **62 ornate Arabic honorific designs**, including alternate rounded and square forms. Each design appears in the searchable gallery with its title, collection category, and Arabic text where applicable.

## Wall Sketches collection

The 224 monochrome Wall Sketches are original pen-and-ink drawings created specifically for this app and are **separate from all Islamic and devotional collections**. This release adds 200 designs across 40 subject families, each rendered in five layouts. They depict botanical subjects, animals, landscapes, playful scenes, and architecture, with gently irregular doubled contours and hand-hatching details for a sketchbook / pen-painting feel while staying clear to trace. The editable SVG masters and generation source are in `app/src/main/assets/wall_drawings/` and `tools/generate_wall_drawing_samples.py`; the full-resolution PNG masters and gallery thumbnails are bundled alongside them. No third-party illustration assets or fonts are used in this collection.

## Comics & Pop collection

The gallery's Comics & Pop filter contains 211 original, hand-authored vector fan-art designs and 14 distinct images supplied by the user: 100 Marvel designs and 100 DC designs across 20 characters (10 style treatments per character), plus 11 original franchise-logo studies. Styles include geometric, retro comic, monochrome ink, neon, blueprint, noir, stained glass, minimalist, and action-panel treatments. These do not imitate any named artist. The character illustrations are unofficial fan art; Marvel marks belong to Marvel Entertainment and DC marks belong to DC Comics. No affiliation or endorsement is implied. The reference images are preserved in `tools/comic_references/` and included in the gallery at the user's request. Their source filenames include Pinterest references; original creators and redistribution permissions were not independently verified. Do not treat this note as a rights clearance; confirm permissions before redistributing the app or these reference files.

## Icons & Symbols references

The gallery's Icons & Symbols filter contains 77 user-provided reference images. The supplied JPEGs were cleaned into transparent, high-resolution black stencils, with light backgrounds and compression noise removed; the pixel-art lettering was kept crisp. These edits improve tracing usability but do not make the images original or clear any reuse rights. Several references depict recognizable company, product, or social-media marks. Their creators, trademark status, and redistribution permissions have not been independently verified; no affiliation or endorsement is implied. The processed PNGs are bundled under `symbol_references/` and as `symbol_*.png` drawable resources. Three supplied previews bearing Adobe Stock, Dreamstime, and coloringpagesonly.com watermarks were not included; provide licensed, unwatermarked originals if you want those designs added. Confirm rights before redistributing the app or these reference files.

## Qur'anic calligraphy collection

The 11 selected ayat are reproduced verbatim from **Tanzil Quran Text (Uthmani, Version 1.1)**: https://tanzil.net/ . References are shown on each design. The selected strings were checked against the exact source-file rows and independently structured Quran Core Dataset v1.1.0 references; all 6,236 ayah strings in that cross-check matched their corresponding Tanzil source rows exactly and in order. The structured dataset's license applies only to that cross-check metadata; the text is attributed and distributed under Tanzil's own **Creative Commons Attribution 3.0** terms.

Tanzil permits verbatim copying and distribution, prohibits changing the text, requires clear identification and a link to Tanzil, and requires its complete copyright/terms notice in copies and files containing substantial text. The full notice is included in `TANZIL-QURAN-TEXT-NOTICE.txt`, each generated SVG and PNG's metadata, the generated catalog source, and a dedicated source-notice page in PDFs made from this collection. Arabic source strings are laid out only at word boundaries; the original Uthmani characters and diacritics are retained. Do not edit or normalize these strings.

The lettering is shaped and rendered from **Amiri Quran Regular** by The Amiri Project Authors (2010–2022), obtained via `@fontsource/amiri-quran` version 5.3.0 (https://www.npmjs.com/package/@fontsource/amiri-quran), and licensed under the SIL Open Font License 1.1. Its full notice is `AMIRI-QURAN-OFL.txt`; the font and reproducible renderer are in `tools/`. The font outlines shape the artwork only—the Qur'anic wording remains the verbatim Tanzil source.

Selected references: 2:255, 13:28, 94:5, 39:53, 3:139, 24:35, 55:13, 59:21, 20:114, 21:87, and 2:286.

## Modern Kufi compositions

The 72 modern designs were composed for WallScale Calligraphy with a contemporary palette and varied geometric layouts, including arches, orbit rings, halos, ripples, rosettes, corner frames, diamonds, waves, and botanical accents. Twenty-four of the newer designs form a vivid color study series, with subtle gradients, layered multicolor lettering, arabesque flourishes, and denser mosaic and floral detailing. Their Arabic glyph outlines were shaped with the **Reem Kufi Bold** font by The Reem Kufi Project Authors (© 2015–2022) and rendered into original SVG and high-resolution PNG artwork in `modern_calligraphy/`. The Reem Kufi font is licensed under the SIL Open Font License 1.1; its notice is included as `REEM-KUFI-OFL.txt`, and the font file and source generator are in `tools/`.

The modern layouts are original compositions made for the app. Reem Kufi-derived glyph outlines are used in these artwork documents; the font's SIL OFL 1.1 notice is preserved in `REEM-KUFI-OFL.txt`. The sample imagery is attributed to The Reem Kufi Project Authors and links to the source font project: https://github.com/aliftype/reem-kufi.

**Artwork author and copyright:** BaAlwi Heritage (ID); Waqf 2026 by Ba Alawi Masters Heritage Trust.

**Original artwork:** [Arabic honorific ligatures](https://github.com/baalwi-id/arabic-honorific-ligatures), by BaAlwi Heritage (ID). The individual ornate SVG source files are from the `arabic-honorific-ligatures` npm package, version 1.4.1 (`svg/ornate/`). Package listing: https://www.npmjs.com/package/arabic-honorific-ligatures .

**License:** Creative Commons Attribution 4.0 International (CC BY 4.0): https://creativecommons.org/licenses/by/4.0/ . The source project's notice is included as `BAALWI-ARTWORK-LICENSE.txt`, and a copy of the full license text is included as `CC-BY-4.0.txt`. Only the ornate CC BY 4.0 style is included; the package's elongated OFL style is not bundled.

**Changes:** The original ornate SVG paths were rasterized to high-resolution grayscale PNG masters (maximum long edge 5000 px) for the app's image import and PDF tiling pipeline. Smaller PNG thumbnails are used in the gallery. The vector artwork was not redrawn.

Required attribution: “Arabic honorific calligraphy artwork © 2026 BaAlwi Heritage (ID), from [arabic-honorific-ligatures](https://github.com/baalwi-id/arabic-honorific-ligatures), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Rasterized for WallScale Calligraphy.”

## Built-in calligraphy fonts

The **Write Arabic calligraphy** composer bundles three SIL Open Font License 1.1 typefaces: Amiri Regular (Naskh), Aref Ruqaa Regular (Ruqaa), and Reem Kufi (Kufi). Copyright notices and the full license text are in `ARABIC-FONTS-OFL.txt`. The fonts are used only to render text the user types; no font is sold separately.