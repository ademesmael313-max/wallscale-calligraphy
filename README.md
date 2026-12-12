# WallScale Calligraphy

A native Android app for turning calligraphy artwork into accurately scaled, labeled paper tiles for wall tracing. Built with Kotlin, Jetpack Compose, Material 3, Android `PdfDocument`, and a small MVVM state layer.

## Open in Android Studio

1. Open this repository as a project in Android Studio (Koala or newer recommended).
2. Let Gradle sync. The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compile SDK 35, and JDK 17.
3. Run the `app` configuration on an Android 8.0+ device/emulator.

## Workflow

- Pick an image from the system photo picker or take a camera photo, or open **Explore designs** to browse 634 bundled designs with search by category, title, transliteration, or Arabic text. Gallery filters separate 72 contemporary geometric Kufi compositions, a dedicated Colorful view of 24 layered designs, 11 Qur'anic ayat, 224 original pen-and-ink Wall Sketches, 225 Comics & Pop designs, 40 user-provided Icons & Symbols references, and 62 ornate traditional ligatures. Wall Sketches are textured monochrome nature, animal, landscape, and architecture line art, kept separate from devotional calligraphy. Qur'anic text is reproduced verbatim from Tanzil Quran Text (Uthmani 1.1), with references, source credit and license notices; the PDF exporter adds Tanzil's complete required notice page when a Qur'anic design is selected. Modern artwork is rendered from Reem Kufi glyph outlines; traditional artwork credits BaAlwi Heritage (ID) under CC BY 4.0. See `app/src/main/assets/licenses/ARTWORK_ATTRIBUTION.md` and bundled license notices. The selected image is copied into app-private storage so PDF rendering can region-decode it later.
- Or choose **Write Arabic calligraphy** to type a phrase and render it with one of the bundled Amiri (Naskh), Aref Ruqaa, or Reem Kufi faces. The renderer produces a high-resolution black-on-white source image that uses the same crop, tiling and PDF workflow. The fonts are SIL Open Font License; see `app/src/main/assets/licenses/ARABIC-FONTS-OFL.txt`.
- Crop/trim, optionally lock the crop to the wall aspect ratio, mirror horizontally, and tune brightness/contrast. Use **Undo** and **Redo** in the Artwork panel to step through recent image, measurement, paper, and guide changes (up to 50 steps).
- Enter wall dimensions. **Fit whole design** preserves the source aspect ratio inside that wall; **Exact dimensions** maps the design to the exact width and height.
- Choose A4/A3/A2 in portrait or landscape, or enter a custom sheet size in cm/mm.
- Set overlap and an optional real-world grid cell. The live preview shows row/column labels and updates as settings change.
- Preview the selected design over a camera photo of the target wall; drag or pinch the overlay, adjust opacity, and inspect the guide grid before printing.
- Save named projects locally with source image, crop, wall dimensions, paper, grid, and image settings; reload or delete them from **Projects**. Mark gallery designs as favorites and browse the Favorites filter.
- Export a PDF. Page 1 is the assembly map; Qur'anic designs add a dedicated Tanzil source-notice page, followed by a print-scale check page and one physical sheet per page. Measure the check square and print all pages at **Actual size / 100%**, not “fit to page”. The PDF is saved in `Downloads/WallScaleCalligraphy` and can be shared from the completion prompt.
- Use Screen trace for a single tile view with optional grid, brightness/contrast, dim control, and keep-screen-on behavior.

## Scaling and memory notes

`TilingMath` is pure Kotlin and uses centimetres for physical layout. Neighboring sheet origins advance by `sheet size - overlap`; the sheet grid covers the wall (any width or height, including values that are not a whole number of sheets) and the artwork is centred on the wall. Because the grid is quantized, the outer sheets usually finish partway across the wall; the exporter marks that boundary with a labelled orange "Wall Edge" line, and grid labels are real wall coordinates in cm measured from the wall's top-left corner. Every tile has an alphanumeric label and a clipped design intersection. The exporter converts centimetres to PDF points at 72 points/inch, yielding true 1:1 print dimensions.

`BitmapLoader` reads EXIF orientation, keeps a sampled preview for Compose, and uses `BitmapRegionDecoder` to decode only the source pixels needed for each PDF sheet. This avoids holding a full-resolution working bitmap for every page. The original image is retained in app-private storage while the app runs. Low effective source DPI is surfaced before export.

## Project layout

- `model/Models.kt` — project, image, paper, crop and tiling models
- `util/TilingMath.kt` — wall/paper calculations and tile coordinates
- `util/BitmapLoader.kt`, `TileRenderer.kt` — oriented, bounded image decoding
- `util/PdfExporter.kt` — assembly map and exact-size page rendering
- `ui/WallScaleViewModel.kt` — configuration state, image import, and export lifecycle
- `MainActivity.kt`, `ui/GridPreview.kt` — Compose app and interactive workflow

## Wall Sketches collection

The separate **Wall Sketches** filter contains 224 original monochrome pen-and-ink sketches for drawing on walls. This includes 200 new designs across 40 subject families, each explored in five compositions: botanical studies, animals, landscapes, playful scenes, and architecture. These are not religious or calligraphic designs. The hand-drawn finish uses slightly doubled, gently irregular ink contours and small pen-hatching accents on warm paper, while keeping the image high-contrast and easy to trace. Each design has an editable SVG master, full-resolution PNG for tiling/PDF export, and gallery thumbnail. To regenerate the artwork, run `npm ci --prefix tools` and `python tools/generate_wall_drawing_samples.py`. The 224-design collection was created in this repository without third-party source artwork.

## Comics & Pop collection

The separate **Comics & Pop** gallery filter contains 211 original vector fan-art designs plus 14 distinct reference images supplied by the user. It includes 100 Marvel and 100 DC character designs across 20 characters (10 visual treatments per character), plus 11 franchise logos. The Marvel and DC fan art is unofficial; their names and marks belong to their respective owners. The user-provided reference files are included as supplied examples, but their original creators and redistribution permissions were not independently verified. Review `app/src/main/assets/licenses/ARTWORK_ATTRIBUTION.md` before redistributing the app. Regenerate the comic gallery with `npm ci --prefix tools` followed by `python tools/generate_comic_samples.py`; it reads the archived user-supplied reference images from `tools/comic_references/`.

## Qur'anic sample collection and artwork

The selected Arabic strings in `tools/quranic-verses.json` are the source-of-truth text for the 11 designs. They retain their Tanzil Uthmani 1.1 spelling and diacritics; the renderer only wraps between existing words and shapes glyphs. The source notice appears in the JSON, generated catalog, each SVG and PNG metadata, and a separate PDF page. Do not edit, normalize, remove diacritics from, or otherwise alter those strings. Attribution and terms are documented in `app/src/main/assets/licenses/ARTWORK_ATTRIBUTION.md` and `TANZIL-QURAN-TEXT-NOTICE.txt`.

To regenerate the Qur'anic assets, install Python packages from `tools/requirements-quranic.txt` and JavaScript packages with `npm ci --prefix tools`, then run `python tools/generate_quranic_samples.py`. The Amiri Quran font and its OFL notice are included in `tools/fonts/` and `app/src/main/assets/licenses/`. The app ships the resulting designs locally and does not need the font or network access at runtime.

## Modern sample artwork source

The 72 modern samples include editable SVG masters, full-resolution PNGs, and small picker thumbnails under `app/src/main/assets/modern_calligraphy` and `app/src/main/res/drawable-nodpi`. They use Reem Kufi Bold glyph outlines with custom geometric poster layouts. The colorful subcollection layers contrasting inks over subtle gradients and adds denser arabesque, mosaic, rosette, and floral ornament. The font license, original font file, and renderer are included in `app/src/main/assets/licenses` and `tools/`.

To regenerate those assets, install Python packages from `tools/requirements-modern.txt` and JavaScript packages with `npm ci --prefix tools`, then run `python tools/generate_modern_samples.py`. The app does not need Python, Node, network access, or the font at runtime; it ships all artwork locally.

## Tests

`app/src/test` includes pure JVM tests for paper dimensions, aspect-ratio behavior, overlap, labels, and custom units. Run from Android Studio or with `./gradlew test` when a JDK/Android SDK is configured.
