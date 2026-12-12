package com.wallscale.calligraphy.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import android.util.LruCache
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wallscale.calligraphy.model.CalligraphyStyle
import com.wallscale.calligraphy.model.CropRect
import com.wallscale.calligraphy.model.LengthUnit
import com.wallscale.calligraphy.model.PageOrientation
import com.wallscale.calligraphy.model.PaperPreset
import com.wallscale.calligraphy.model.ScaleMode
import com.wallscale.calligraphy.model.SourceImage
import com.wallscale.calligraphy.model.SampleArtwork
import com.wallscale.calligraphy.model.TilingResult
import com.wallscale.calligraphy.util.BitmapLoader
import com.wallscale.calligraphy.util.CalligraphyRenderer
import com.wallscale.calligraphy.util.ExportRequest
import com.wallscale.calligraphy.util.FileSaver
import com.wallscale.calligraphy.util.PdfExporter
import com.wallscale.calligraphy.util.TileRenderer
import com.wallscale.calligraphy.util.TilingMath
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportResult(val uri: String, val displayName: String)

data class SavedProject(
    val id: String,
    val name: String,
    val wallSummary: String,
    val savedAt: Long,
    val snapshot: String
)

private data class EditorSnapshot(
    val source: SourceImage?,
    val cropRect: CropRect?,
    val flipHorizontal: Boolean,
    val brightness: Float,
    val contrast: Float,
    val wallWidthText: String,
    val wallHeightText: String,
    val scaleMode: ScaleMode,
    val paperPreset: PaperPreset,
    val orientation: PageOrientation,
    val customSheetWidthText: String,
    val customSheetHeightText: String,
    val customUnit: LengthUnit,
    val overlapMmText: String,
    val gridEnabled: Boolean,
    val gridCellCmText: String
) {
    companion object {
        fun from(state: UiState) = EditorSnapshot(
            source = state.source,
            cropRect = state.cropRect,
            flipHorizontal = state.flipHorizontal,
            brightness = state.brightness,
            contrast = state.contrast,
            wallWidthText = state.wallWidthText,
            wallHeightText = state.wallHeightText,
            scaleMode = state.scaleMode,
            paperPreset = state.paperPreset,
            orientation = state.orientation,
            customSheetWidthText = state.customSheetWidthText,
            customSheetHeightText = state.customSheetHeightText,
            customUnit = state.customUnit,
            overlapMmText = state.overlapMmText,
            gridEnabled = state.gridEnabled,
            gridCellCmText = state.gridCellCmText
        )
    }

    fun applyTo(state: UiState): UiState = state.copy(
        source = source,
        cropRect = cropRect,
        flipHorizontal = flipHorizontal,
        brightness = brightness,
        contrast = contrast,
        wallWidthText = wallWidthText,
        wallHeightText = wallHeightText,
        scaleMode = scaleMode,
        paperPreset = paperPreset,
        orientation = orientation,
        customSheetWidthText = customSheetWidthText,
        customSheetHeightText = customSheetHeightText,
        customUnit = customUnit,
        overlapMmText = overlapMmText,
        gridEnabled = gridEnabled,
        gridCellCmText = gridCellCmText,
        isCropOpen = false,
        cropBitmap = null,
        cropLockToWall = false
    )
}

/**
 * All UI state. Numeric fields are kept as text so the user can type freely
 * (including a trailing decimal separator); the computed properties below
 * provide safe, clamped values to the math/rendering layer.
 */
data class UiState(
    val source: SourceImage? = null,
    val cropRect: CropRect? = null,
    val flipHorizontal: Boolean = false,
    val brightness: Float = 0f,
    val contrast: Float = 0f,

    val wallWidthText: String = "100",
    val wallHeightText: String = "60",
    val scaleMode: ScaleMode = ScaleMode.FIT_WALL,

    val paperPreset: PaperPreset = PaperPreset.A4,
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val customSheetWidthText: String = "24.5",
    val customSheetHeightText: String = "17",
    val customUnit: LengthUnit = LengthUnit.CM,

    val overlapMmText: String = "5",
    val gridEnabled: Boolean = true,
    val gridCellCmText: String = "5",

    val previewBitmap: Bitmap? = null,
    val cropBitmap: Bitmap? = null,
    val isCropOpen: Boolean = false,
    val cropLockToWall: Boolean = false,
    val isTraceOpen: Boolean = false,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val exportProgress: Int = 0,
    val exportTotal: Int = 0,
    val message: String? = null,
    val exportResult: ExportResult? = null,
    val wallPreviewPhotoPath: String? = null,
    val isWallPreviewOpen: Boolean = false,
    val favoriteIds: Set<String> = emptySet(),
    val savedProjects: List<SavedProject> = emptyList(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false
) {
    val wallWidthCm: Double
        get() = wallWidthText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 100.0
    val wallHeightCm: Double
        get() = wallHeightText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 60.0

    val customSheetWidth: Double
        get() = customSheetWidthText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 24.5
    val customSheetHeight: Double
        get() = customSheetHeightText.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 } ?: 17.0

    val overlapMm: Double
        get() = overlapMmText.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 200.0) ?: 0.0
    val gridCellCm: Double
        get() = gridCellCmText.replace(',', '.').toDoubleOrNull()?.coerceIn(0.5, 100.0) ?: 5.0

    val sheetSizeCm: Pair<Double, Double>
        get() = TilingMath.paperSizeCm(
            paperPreset,
            orientation,
            customSheetWidth,
            customSheetHeight,
            customUnit
        )

    val paperLabel: String
        get() = if (paperPreset == PaperPreset.CUSTOM) {
            "Custom ${trim(sheetSizeCm.first)} x ${trim(sheetSizeCm.second)} cm"
        } else {
            "${paperPreset.displayName} ${if (orientation == PageOrientation.PORTRAIT) "Portrait" else "Landscape"}"
        }

    val croppedAspect: Double?
        get() {
            val s = source ?: return null
            val c = cropRect
            val w = (c?.width ?: 1f) * s.width
            val h = (c?.height ?: 1f) * s.height
            return if (w > 0f && h > 0f) (w / h).toDouble() else null
        }

    val croppedPixelWidth: Int?
        get() {
            val s = source ?: return null
            return ((cropRect?.width ?: 1f) * s.width).toInt().coerceAtLeast(1)
        }

    /** Recomputed on demand: cheap, and guarantees the preview never goes stale. */
    val tiling: TilingResult
        get() = TilingMath.compute(
            wallWidthCm = wallWidthCm,
            wallHeightCm = wallHeightCm,
            imageAspect = croppedAspect,
            mode = scaleMode,
            sheetWidthCm = sheetSizeCm.first,
            sheetHeightCm = sheetSizeCm.second,
            overlapCm = overlapMm / 10.0,
            croppedSourcePixelWidth = croppedPixelWidth
        )

    private fun trim(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString()
        else String.format(Locale.US, "%.1f", value)
}

class WallScaleViewModel(application: Application) : AndroidViewModel(application) {

    private val loader = BitmapLoader()
    private val tileRenderer = TileRenderer(loader)
    private val pdfExporter = PdfExporter(loader)
    // Bound decoded tile memory to roughly 1/8 of the app heap; PDFs decode their
    // own sheet regions and release them after each page is drawn.
    private val tileCache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(8 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {
            if (evicted && oldValue !== newValue && !oldValue.isRecycled) oldValue.recycle()
        }
    }

    private val preferences = application.getSharedPreferences("wallscale_workspace", Application.MODE_PRIVATE)
    private val _uiState = MutableStateFlow(
        UiState(
            favoriteIds = preferences.getStringSet("favorite_ids", emptySet()).orEmpty().toSet(),
            savedProjects = readSavedProjects()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var previewJob: Job? = null
    private var exportJob: Job? = null
    private var pendingCapture: File? = null
    private var pendingWallPhotoCapture: File? = null
    private val undoHistory = mutableListOf<EditorSnapshot>()
    private val redoHistory = mutableListOf<EditorSnapshot>()
    private var lastEditKey: String? = null
    private var lastEditAtMs = 0L
    private val maxHistorySize = 50

    private fun editState(key: String, transform: (UiState) -> UiState) {
        val current = _uiState.value
        val updated = transform(current)
        val before = EditorSnapshot.from(current)
        val after = EditorSnapshot.from(updated)
        if (before == after) {
            _uiState.value = updated.copy(canUndo = undoHistory.isNotEmpty(), canRedo = redoHistory.isNotEmpty())
            return
        }

        val now = System.currentTimeMillis()
        val coalesce = lastEditKey == key && now - lastEditAtMs <= 650L
        if (!coalesce) {
            undoHistory.add(before)
            if (undoHistory.size > maxHistorySize) undoHistory.removeAt(0)
        }
        redoHistory.clear()
        lastEditKey = key
        lastEditAtMs = now
        _uiState.value = updated.copy(canUndo = undoHistory.isNotEmpty(), canRedo = false)
    }

    fun undo() {
        if (undoHistory.isEmpty()) return
        val current = _uiState.value
        redoHistory.add(EditorSnapshot.from(current))
        val previous = undoHistory.removeAt(undoHistory.lastIndex)
        lastEditKey = null
        _uiState.value = previous.applyTo(current).copy(
            canUndo = undoHistory.isNotEmpty(),
            canRedo = redoHistory.isNotEmpty(),
            message = "Undid last change"
        )
        tileCache.evictAll()
        refreshPreview()
    }

    fun redo() {
        if (redoHistory.isEmpty()) return
        val current = _uiState.value
        undoHistory.add(EditorSnapshot.from(current))
        if (undoHistory.size > maxHistorySize) undoHistory.removeAt(0)
        val next = redoHistory.removeAt(redoHistory.lastIndex)
        lastEditKey = null
        _uiState.value = next.applyTo(current).copy(
            canUndo = undoHistory.isNotEmpty(),
            canRedo = redoHistory.isNotEmpty(),
            message = "Redid last change"
        )
        tileCache.evictAll()
        refreshPreview()
    }

    // ---------------------------------------------------------------- image input

    /** Copies a bundled, attributed sample into private storage and loads it normally. */
    fun onSampleSelected(sample: SampleArtwork) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, message = null) }
            try {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(getApplication<Application>().filesDir, "sources").apply { mkdirs() }
                    val target = File(dir, "sample_${sample.id}.png")
                    getApplication<Application>().assets.open(sample.assetPath).use { input ->
                        target.outputStream().use { input.copyTo(it) }
                    }
                    target
                }
                importFile(file, sample.attribution.ifBlank { null })
                _uiState.update { it.copy(message = "${sample.title} sample loaded") }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(isLoading = false, message = "Could not load sample: ${t.message}")
                }
            }
        }
    }

    /**
     * Renders [text] with a bundled Arabic calligraphy face, stores it as a
     * private source image, and loads it like any imported artwork.
     */
    fun onCalligraphyCreated(text: String, style: CalligraphyStyle) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, message = null) }
            try {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(getApplication<Application>().filesDir, "sources").apply { mkdirs() }
                    val target = File(dir, "calligraphy_${System.currentTimeMillis()}.png")
                    CalligraphyRenderer.renderToFile(
                        context = getApplication(),
                        text = text,
                        style = style,
                        target = target
                    )
                }
                importFile(file)
                _uiState.update {
                    it.copy(message = "Calligraphy artwork created · ${style.label}")
                }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(isLoading = false, message = "Could not render calligraphy: ${t.message}")
                }
            }
        }
    }

    fun onImagePicked(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val file = withContext(Dispatchers.IO) { copyUriToSources(uri) }
                importFile(file)
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(isLoading = false, message = "Could not open image: ${t.message}")
                }
            }
        }
    }

    /** Creates the destination for a full-resolution camera capture. */
    fun createCaptureTarget(): Uri {
        val dir = File(getApplication<Application>().filesDir, "sources").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        pendingCapture = file
        return FileProvider.getUriForFile(
            getApplication(),
            "${getApplication<Application>().packageName}.fileprovider",
            file
        )
    }

    fun onCameraCaptureResult(success: Boolean) {
        val file = pendingCapture
        pendingCapture = null
        if (!success || file == null || !file.exists()) {
            file?.delete()
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                importFile(file)
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(isLoading = false, message = "Could not read photo: ${t.message}")
                }
            }
        }
    }

    fun createWallPhotoCaptureTarget(): Uri {
        val dir = File(getApplication<Application>().filesDir, "wall-previews").apply { mkdirs() }
        val file = File(dir, "wall_${System.currentTimeMillis()}.jpg")
        pendingWallPhotoCapture = file
        return FileProvider.getUriForFile(
            getApplication(),
            "${getApplication<Application>().packageName}.fileprovider",
            file
        )
    }

    fun onWallPhotoCaptureResult(success: Boolean) {
        val file = pendingWallPhotoCapture
        pendingWallPhotoCapture = null
        if (!success || file == null || !file.exists()) {
            file?.delete()
            return
        }
        _uiState.update { it.copy(wallPreviewPhotoPath = file.absolutePath, isWallPreviewOpen = true) }
    }

    fun onWallPhotoPicked(uri: Uri) {
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(getApplication<Application>().filesDir, "wall-previews").apply { mkdirs() }
                    val target = File(dir, "wall_${System.currentTimeMillis()}.img")
                    getApplication<Application>().contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "Cannot open selected wall photo" }
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    target
                }
                _uiState.update { it.copy(wallPreviewPhotoPath = file.absolutePath, isWallPreviewOpen = true) }
            } catch (t: Throwable) {
                _uiState.update { it.copy(message = "Could not open wall photo: ${t.message}") }
            }
        }
    }

    fun openWallPreview() {
        if (_uiState.value.source == null) {
            _uiState.update { it.copy(message = "Choose a design before previewing it on a wall") }
            return
        }
        _uiState.update { it.copy(isWallPreviewOpen = true) }
    }

    fun closeWallPreview() = _uiState.update { it.copy(isWallPreviewOpen = false) }

    private suspend fun importFile(file: File, attribution: String? = null) {
        val source = withContext(Dispatchers.IO) { loader.readSource(file) }
            .copy(attribution = attribution)
        tileCache.evictAll()
        editState("artwork") {
            it.copy(
                source = source,
                cropRect = null,
                flipHorizontal = false,
                brightness = 0f,
                contrast = 0f,
                isLoading = false,
                message = "Image loaded: ${source.width} x ${source.height} px"
            )
        }
        refreshPreview()
    }

    private fun copyUriToSources(uri: Uri): File {
        val app = getApplication<Application>()
        val dir = File(app.filesDir, "sources").apply { mkdirs() }
        val target = File(dir, "source_${System.currentTimeMillis()}.img")
        app.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "Cannot open selected image" }
            target.outputStream().use { input.copyTo(it) }
        }
        return target
    }

    fun openCrop(lockToWall: Boolean = false) {
        val source = _uiState.value.source ?: return
        _uiState.update {
            it.cropBitmap?.takeIf { bitmap -> !bitmap.isRecycled }?.recycle()
            it.copy(isCropOpen = true, cropLockToWall = lockToWall, cropBitmap = null)
        }
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { loader.decodeFullForCrop(source) }
            _uiState.update { it.copy(cropBitmap = bitmap) }
        }
    }

    fun closeCrop() {
        _uiState.update {
            it.cropBitmap?.takeIf { bitmap -> !bitmap.isRecycled }?.recycle()
            it.copy(isCropOpen = false, cropBitmap = null, cropLockToWall = false)
        }
    }

    fun applyCrop(crop: CropRect?) {
        val normalized = crop?.takeIf { it.isValid() }?.let {
            if (it.left <= 0.001f && it.top <= 0.001f &&
                it.right >= 0.999f && it.bottom >= 0.999f
            ) null else it
        }
        _uiState.value.cropBitmap?.takeIf { !it.isRecycled }?.recycle()
        editState("crop") {
            it.copy(
                cropRect = normalized,
                isCropOpen = false,
                cropBitmap = null,
                cropLockToWall = false
            )
        }
        refreshPreview()
    }

    fun setFlipHorizontal(flip: Boolean) {
        editState("flip") { it.copy(flipHorizontal = flip) }
        refreshPreview()
    }

    fun setBrightness(value: Float) = editState("brightness") { it.copy(brightness = value) }
    fun setContrast(value: Float) = editState("contrast") { it.copy(contrast = value) }

    // ------------------------------------------------------------- wall / paper

    fun setWallWidth(value: String) = editState("wall-width") { it.copy(wallWidthText = value.filterDecimal()) }
    fun setWallHeight(value: String) = editState("wall-height") { it.copy(wallHeightText = value.filterDecimal()) }
    fun setScaleMode(mode: ScaleMode) = editState("scale-mode") { it.copy(scaleMode = mode) }
    fun setPaperPreset(preset: PaperPreset) = editState("paper-preset") { it.copy(paperPreset = preset) }
    fun setOrientation(orientation: PageOrientation) = editState("orientation") { it.copy(orientation = orientation) }
    fun setCustomSheetWidth(value: String) =
        editState("custom-width") { it.copy(customSheetWidthText = value.filterDecimal()) }
    fun setCustomSheetHeight(value: String) =
        editState("custom-height") { it.copy(customSheetHeightText = value.filterDecimal()) }
    fun setCustomUnit(unit: LengthUnit) = editState("custom-unit") { it.copy(customUnit = unit) }
    fun setOverlapMm(value: String) = editState("overlap") { it.copy(overlapMmText = value.filterDecimal()) }
    fun setGridEnabled(enabled: Boolean) = editState("grid-enabled") { it.copy(gridEnabled = enabled) }
    fun setGridCellCm(value: String) = editState("grid-cell") { it.copy(gridCellCmText = value.filterDecimal()) }

    fun toggleFavorite(id: String) {
        val next = _uiState.value.favoriteIds.toMutableSet().apply {
            if (!add(id)) remove(id)
        }.toSet()
        preferences.edit().putStringSet("favorite_ids", next).apply()
        _uiState.update { it.copy(favoriteIds = next) }
    }

    fun saveProject(name: String) {
        val state = _uiState.value
        val source = state.source
        if (source == null) {
            _uiState.update { it.copy(message = "Choose a design before saving a project") }
            return
        }
        val snapshot = JSONObject().apply {
            put("sourcePath", source.path)
            put("attribution", source.attribution ?: "")
            put("cropLeft", state.cropRect?.left ?: -1f)
            put("cropTop", state.cropRect?.top ?: -1f)
            put("cropRight", state.cropRect?.right ?: -1f)
            put("cropBottom", state.cropRect?.bottom ?: -1f)
            put("flipHorizontal", state.flipHorizontal)
            put("brightness", state.brightness)
            put("contrast", state.contrast)
            put("wallWidth", state.wallWidthText)
            put("wallHeight", state.wallHeightText)
            put("scaleMode", state.scaleMode.name)
            put("paperPreset", state.paperPreset.name)
            put("orientation", state.orientation.name)
            put("customWidth", state.customSheetWidthText)
            put("customHeight", state.customSheetHeightText)
            put("customUnit", state.customUnit.name)
            put("overlap", state.overlapMmText)
            put("gridEnabled", state.gridEnabled)
            put("gridCell", state.gridCellCmText)
        }.toString()
        val project = SavedProject(
            id = System.currentTimeMillis().toString(),
            name = name.trim().ifBlank { "Untitled project" }.take(60),
            wallSummary = "${state.wallWidthText} × ${state.wallHeightText} cm · ${state.paperLabel}",
            savedAt = System.currentTimeMillis(),
            snapshot = snapshot
        )
        val updated = listOf(project) + state.savedProjects
        writeSavedProjects(updated)
        _uiState.update { it.copy(savedProjects = updated, message = "Saved project: ${project.name}") }
    }

    fun loadSavedProject(project: SavedProject) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val data = JSONObject(project.snapshot)
                val file = File(data.getString("sourcePath"))
                require(file.isFile) { "The saved artwork file is missing" }
                val source = withContext(Dispatchers.IO) {
                    loader.readSource(file).copy(attribution = data.optString("attribution").takeIf { it.isNotBlank() })
                }
                val left = data.optDouble("cropLeft", -1.0).toFloat()
                val crop = if (left < 0f) null else CropRect(
                    left, data.optDouble("cropTop").toFloat(),
                    data.optDouble("cropRight").toFloat(), data.optDouble("cropBottom").toFloat()
                ).takeIf { it.isValid() }
                val preview = withContext(Dispatchers.IO) {
                    loader.decodePreview(source, crop, data.optBoolean("flipHorizontal"))
                }
                val oldPreview = _uiState.value.previewBitmap
                tileCache.evictAll()
                editState("load-project") { current ->
                    current.copy(
                        source = source,
                        cropRect = crop,
                        flipHorizontal = data.optBoolean("flipHorizontal"),
                        brightness = data.optDouble("brightness").toFloat(),
                        contrast = data.optDouble("contrast").toFloat(),
                        wallWidthText = data.optString("wallWidth", "100"),
                        wallHeightText = data.optString("wallHeight", "60"),
                        scaleMode = runCatching { ScaleMode.valueOf(data.optString("scaleMode")) }.getOrDefault(ScaleMode.FIT_WALL),
                        paperPreset = runCatching { PaperPreset.valueOf(data.optString("paperPreset")) }.getOrDefault(PaperPreset.A4),
                        orientation = runCatching { PageOrientation.valueOf(data.optString("orientation")) }.getOrDefault(PageOrientation.PORTRAIT),
                        customSheetWidthText = data.optString("customWidth", "24.5"),
                        customSheetHeightText = data.optString("customHeight", "17"),
                        customUnit = runCatching { LengthUnit.valueOf(data.optString("customUnit")) }.getOrDefault(LengthUnit.CM),
                        overlapMmText = data.optString("overlap", "5"),
                        gridEnabled = data.optBoolean("gridEnabled", true),
                        gridCellCmText = data.optString("gridCell", "5"),
                        previewBitmap = preview,
                        isLoading = false,
                        message = "Loaded project: ${project.name}"
                    )
                }
                oldPreview?.takeIf { !it.isRecycled && it !== preview }?.recycle()
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoading = false, message = "Could not load project: ${t.message}") }
            }
        }
    }

    fun deleteSavedProject(project: SavedProject) {
        val updated = _uiState.value.savedProjects.filterNot { it.id == project.id }
        writeSavedProjects(updated)
        _uiState.update { it.copy(savedProjects = updated, message = "Deleted project: ${project.name}") }
    }

    private fun readSavedProjects(): List<SavedProject> = runCatching {
        val array = JSONArray(preferences.getString("saved_projects", "[]"))
        (0 until array.length()).mapNotNull { index ->
            val item = array.optJSONObject(index) ?: return@mapNotNull null
            SavedProject(
                id = item.optString("id"), name = item.optString("name"),
                wallSummary = item.optString("wallSummary"), savedAt = item.optLong("savedAt"),
                snapshot = item.optString("snapshot")
            )
        }.filter { it.id.isNotBlank() && it.snapshot.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun writeSavedProjects(projects: List<SavedProject>) {
        val array = JSONArray()
        projects.forEach { project ->
            array.put(JSONObject().put("id", project.id).put("name", project.name)
                .put("wallSummary", project.wallSummary).put("savedAt", project.savedAt)
                .put("snapshot", project.snapshot))
        }
        preferences.edit().putString("saved_projects", array.toString()).apply()
    }

    private fun String.filterDecimal(): String =
        filter { it.isDigit() || it == '.' || it == ',' }.take(7)

    // -------------------------------------------------------------------- trace

    fun openTrace() {
        if (_uiState.value.source == null) {
            _uiState.update { it.copy(message = "Choose an image first") }
            return
        }
        _uiState.update { it.copy(isTraceOpen = true) }
    }

    fun closeTrace() = _uiState.update { it.copy(isTraceOpen = false) }

    suspend fun loadTileBitmap(tileIndex: Int, targetMaxDimension: Int): Bitmap? {
        val state = _uiState.value
        val source = state.source ?: return null
        val tiling = state.tiling
        val tile = tiling.tiles.getOrNull(tileIndex) ?: return null
        val key = buildString {
            append(source.path).append('|')
            append(state.cropRect).append('|')
            append(state.flipHorizontal).append('|')
            append(tiling.designWidthCm).append('x').append(tiling.designHeightCm).append('|')
            append(tiling.offsetX).append(',').append(tiling.offsetY).append('|')
            append(tileIndex).append('|').append(targetMaxDimension)
        }
        tileCache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            tileRenderer.renderTile(
                source = source,
                crop = state.cropRect,
                flipHorizontal = state.flipHorizontal,
                tiling = tiling,
                tile = tile,
                targetMaxDimension = targetMaxDimension
            )
        }?.also { tileCache.put(key, it) }
    }

    // ------------------------------------------------------------------- export

    fun exportPdf() {
        val state = _uiState.value
        val source = state.source
        if (source == null) {
            _uiState.update { it.copy(message = "Choose an image before exporting") }
            return
        }
        if (exportJob?.isActive == true) return

        val tiling = state.tiling
        val noticePages = if (source.attribution?.contains("Tanzil Quran Text") == true) 1 else 0
        val fileName = "WallScale_" +
            SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".pdf"
        val outputFile = File(getApplication<Application>().cacheDir, "exports/$fileName")

        exportJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExporting = true,
                    exportProgress = 0,
                    exportTotal = tiling.sheetCount + 2 + noticePages,
                    exportResult = null
                )
            }
            try {
                val overview = state.previewBitmap ?: withContext(Dispatchers.IO) {
                    loader.decodePreview(source, state.cropRect, state.flipHorizontal)
                }
                val request = ExportRequest(
                    source = source,
                    crop = state.cropRect,
                    flipHorizontal = state.flipHorizontal,
                    brightness = state.brightness,
                    contrast = state.contrast,
                    tiling = tiling,
                    gridEnabled = state.gridEnabled,
                    gridCellCm = state.gridCellCm,
                    paperLabel = state.paperLabel,
                    overviewBitmap = overview
                )
                val file = pdfExporter.export(request, outputFile) { page, total ->
                    _uiState.update {
                        it.copy(exportProgress = page, exportTotal = total)
                    }
                }
                val uri = withContext(Dispatchers.IO) {
                    FileSaver.savePdfToDownloads(getApplication(), fileName, file)
                }
                file.delete()
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        exportResult = ExportResult(uri.toString(), fileName),
                        message = "Saved to Downloads/WallScaleCalligraphy"
                    )
                }
            } catch (_: CancellationException) {
                outputFile.delete()
                _uiState.update { it.copy(isExporting = false) }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        message = "Export failed: ${t.message ?: "unknown error"}"
                    )
                }
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        exportJob = null
    }

    fun dismissExportResult() = _uiState.update { it.copy(exportResult = null) }
    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun refreshPreview() {
        val state = _uiState.value
        val source = state.source
        if (source == null) {
            val oldPreview = _uiState.value.previewBitmap
            _uiState.update { it.copy(previewBitmap = null, isLoading = false) }
            oldPreview?.takeIf { !it.isRecycled }?.recycle()
            return
        }
        previewJob?.cancel()
        val oldPreview = _uiState.value.previewBitmap
        _uiState.update { it.copy(previewBitmap = null, isLoading = true) }
        oldPreview?.takeIf { !it.isRecycled }?.recycle()
        previewJob = viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    loader.decodePreview(source, state.cropRect, state.flipHorizontal)
                }
                _uiState.update { it.copy(previewBitmap = bitmap, isLoading = false) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(isLoading = false, message = "Preview failed: ${t.message}")
                }
            }
        }
    }
}