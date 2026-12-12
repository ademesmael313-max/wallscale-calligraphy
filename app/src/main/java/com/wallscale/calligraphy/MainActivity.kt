package com.wallscale.calligraphy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wallscale.calligraphy.model.CropRect
import com.wallscale.calligraphy.model.LengthUnit
import com.wallscale.calligraphy.model.PageOrientation
import com.wallscale.calligraphy.model.PaperPreset
import com.wallscale.calligraphy.model.RectD
import com.wallscale.calligraphy.model.ScaleMode
import com.wallscale.calligraphy.model.TilingResult
import com.wallscale.calligraphy.ui.CalligraphyComposerDialog
import com.wallscale.calligraphy.ui.GridPreview
import com.wallscale.calligraphy.ui.SampleGalleryDialog
import com.wallscale.calligraphy.ui.SavedProject
import com.wallscale.calligraphy.ui.UiState
import com.wallscale.calligraphy.ui.WallMockupDialog
import com.wallscale.calligraphy.ui.WallScaleViewModel
import com.wallscale.calligraphy.ui.theme.WallScaleTheme
import com.wallscale.calligraphy.util.ImageAdjust
import com.wallscale.calligraphy.util.TilingMath
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.min

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WallScaleTheme {
                WallScaleApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WallScaleApp(viewModel: WallScaleViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    var showSamples by remember { mutableStateOf(false) }
    var showCalligraphy by remember { mutableStateOf(false) }
    var showProjects by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val snackbars = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.onImagePicked(uri)
    }
    val cameraCapture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        viewModel.onCameraCaptureResult(success)
    }
    val wallPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.onWallPhotoPicked(uri)
    }
    val wallPhotoCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        viewModel.onWallPhotoCaptureResult(success)
    }
    val legacyStoragePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.exportPdf()
        else scope.launch { snackbars.showSnackbar("Storage permission is required to save to Downloads on Android 9 and older") }
    }
    val exportAction = {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) legacyStoragePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        else viewModel.exportPdf()
    }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbars.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }
    LaunchedEffect(state.isTraceOpen) {
        val window = (context as? ComponentActivity)?.window ?: return@LaunchedEffect
        if (state.isTraceOpen) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
    DisposableEffect(Unit) {
        onDispose {
            (context as? ComponentActivity)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("WallScale", fontWeight = FontWeight.Bold, fontSize = 19.sp)
                        Text("CALLIGRAPHY WORKSHOP", fontSize = 9.sp, letterSpacing = 1.5.sp,
                            color = MaterialTheme.colorScheme.primary)
                    }
                },
                navigationIcon = {
                    Box(
                        Modifier.padding(start = 16.dp, end = 10.dp).size(38.dp)
                            .clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.GridOn, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.openTrace() }, enabled = state.source != null) {
                        Icon(Icons.Default.ArrowOutward, contentDescription = "Screen trace mode")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(2.dp))
            PreviewSection(state, onPick = { galleryPicker.launch("image/*") }, onCrop = { viewModel.openCrop() })
            ImageTools(
                state = state,
                onGallery = { galleryPicker.launch("image/*") },
                onSamples = { showSamples = true },
                onCalligraphy = { showCalligraphy = true },
                onCamera = {
                    try {
                        cameraCapture.launch(viewModel.createCaptureTarget())
                    } catch (_: Exception) {
                        scope.launch { snackbars.showSnackbar("No camera app available") }
                    }
                },
                onCrop = { viewModel.openCrop() },
                onFlip = { viewModel.setFlipHorizontal(it) },
                onBrightness = { viewModel.setBrightness(it) },
                onContrast = { viewModel.setContrast(it) },
                onWallPreview = { viewModel.openWallPreview() },
                onSaveProject = { showProjects = true },
                onProjects = { showProjects = true },
                onUndo = viewModel::undo,
                onRedo = viewModel::redo
            )
            WallSizeSection(state, viewModel)
            PaperSection(state, viewModel)
            GuidesSection(state, viewModel)
            ExportSection(
                state = state,
                onExport = { exportAction() },
                onCancel = { viewModel.cancelExport() },
                onTrace = { viewModel.openTrace() }
            )
            Text(
                "Designed for true-scale tracing · Print PDFs at 100% / Actual size",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 14.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    if (showSamples) {
        SampleGalleryDialog(
            samples = SampleCatalog.gallery,
            favoriteIds = state.favoriteIds,
            onToggleFavorite = viewModel::toggleFavorite,
            onDismiss = { showSamples = false },
            onSelect = { sample ->
                showSamples = false
                viewModel.onSampleSelected(sample)
            }
        )
    }
    if (showCalligraphy) {
        CalligraphyComposerDialog(
            onDismiss = { showCalligraphy = false },
            onApply = { text, style ->
                showCalligraphy = false
                viewModel.onCalligraphyCreated(text, style)
            }
        )
    }
    if (showProjects) {
        SavedProjectsDialog(
            projects = state.savedProjects,
            canSaveCurrent = state.source != null,
            onSave = viewModel::saveProject,
            onLoad = { project -> viewModel.loadSavedProject(project); showProjects = false },
            onDelete = viewModel::deleteSavedProject,
            onDismiss = { showProjects = false }
        )
    }
    if (state.isWallPreviewOpen) {
        WallMockupDialog(
            state = state,
            onDismiss = viewModel::closeWallPreview,
            onChoosePhoto = { wallPhotoPicker.launch("image/*") },
            onTakePhoto = {
                try { wallPhotoCamera.launch(viewModel.createWallPhotoCaptureTarget()) }
                catch (_: Exception) { scope.launch { snackbars.showSnackbar("No camera app available") } }
            }
        )
    }
    if (state.isCropOpen) {
        CropDialog(
            bitmap = state.cropBitmap,
            wallAspect = state.wallWidthCm / state.wallHeightCm,
            lockAspect = state.cropLockToWall,
            initialCrop = state.cropRect,
            onDismiss = { viewModel.closeCrop() },
            onApply = { viewModel.applyCrop(it) }
        )
    }
    if (state.isTraceOpen) {
        TraceDialog(state = state, viewModel = viewModel, onDismiss = { viewModel.closeTrace() })
    }
    if (state.isExporting) {
        AlertDialog(
            onDismissRequest = { viewModel.cancelExport() },
            icon = { CircularProgressIndicator() },
            title = { Text("Building your tiled PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Page ${state.exportProgress} of ${state.exportTotal}")
                    LinearProgressIndicator(
                        progress = { if (state.exportTotal == 0) 0f else state.exportProgress.toFloat() / state.exportTotal },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Large artwork is rendered sheet-by-sheet to keep memory use low.",
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.cancelExport() }) { Text("Cancel") } }
        )
    }
    state.exportResult?.let { result ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissExportResult() },
            icon = { Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("PDF ready") },
            text = { Text("${result.displayName}\nSaved to Downloads / WallScaleCalligraphy") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissExportResult()
                    try { viewModelShare(context, result.uri, result.displayName) }
                    catch (_: Exception) { scope.launch { snackbars.showSnackbar("Could not open share sheet") } }
                }) { Icon(Icons.Default.Share, null); Spacer(Modifier.width(6.dp)); Text("Share") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.dismissExportResult()
                    try {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(android.net.Uri.parse(result.uri), "application/pdf")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) { scope.launch { snackbars.showSnackbar("PDF saved to Downloads") } }
                }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SavedProjectsDialog(
    projects: List<SavedProject>,
    canSaveCurrent: Boolean,
    onSave: (String) -> Unit,
    onLoad: (SavedProject) -> Unit,
    onDelete: (SavedProject) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved projects") },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 470.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Save this design with its wall measurements, paper, grid, crop, and image settings.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = name, onValueChange = { name = it.take(60) },
                    label = { Text("Project name") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = { onSave(name); name = "" }, enabled = canSaveCurrent, modifier = Modifier.fillMaxWidth()) {
                    Text("Save current setup")
                }
                if (projects.isEmpty()) {
                    Text("No saved projects yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("Your projects", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    projects.forEach { project ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .45f), shape = RoundedCornerShape(12.dp)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(project.name, fontWeight = FontWeight.SemiBold)
                                Text(project.wallSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(onClick = { onLoad(project) }) { Text("Load") }
                                    TextButton(onClick = { onDelete(project) }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

private fun viewModelShare(context: android.content.Context, uri: String, name: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, android.net.Uri.parse(uri))
        putExtra(Intent.EXTRA_SUBJECT, name)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share tiled PDF"))
}

@Composable
private fun PreviewSection(state: UiState, onPick: () -> Unit, onCrop: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()) {
            Column {
                Text("Your wall preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("${state.tiling.cols} columns × ${state.tiling.rows} rows · ${state.tiling.sheetCount} sheets",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text("1 : 1", modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold)
            }
        }
        Card(
            modifier = Modifier.fillMaxWidth().height(240.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF15201E)),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(Modifier.fillMaxSize()) {
                GridPreview(
                    bitmap = state.previewBitmap,
                    tiling = state.tiling,
                    gridEnabled = state.gridEnabled,
                    gridCellCm = state.gridCellCm,
                    brightness = state.brightness,
                    contrast = state.contrast
                )
                if (state.isLoading) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
                }
                if (state.source == null) {
                    Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Image, null, tint = Color(0xFF80CBC4), modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(6.dp))
                        Text("Add your calligraphy", color = Color.White, style = MaterialTheme.typography.titleSmall)
                        Text("Preview your tiled layout here", color = Color(0xFFB7C5C1), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (state.source != null) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                        shape = CircleShape, color = Color.White.copy(alpha = 0.92f)
                    ) {
                        Row(Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(6.dp))
                            Text("${state.tiling.effectiveDpi ?: 0} DPI", style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        if (state.source == null) {
            Button(onClick = onPick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Default.AddPhotoAlternate, null); Spacer(Modifier.width(8.dp)); Text("Choose artwork")
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${state.source.width} × ${state.source.height} px",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onCrop) { Icon(Icons.Default.Crop, null, Modifier.size(17.dp)); Spacer(Modifier.width(4.dp)); Text("Crop") }
            }
            val dpi = state.tiling.effectiveDpi ?: 0
            if (dpi in 1..149) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3DD)), shape = RoundedCornerShape(12.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WarningAmber, null, tint = Color(0xFF9A5B00))
                        Spacer(Modifier.width(8.dp))
                        Text("Low source resolution (${dpi} DPI at wall size). The PDF stays sharp at source quality, but printed edges may look soft.",
                            style = MaterialTheme.typography.bodySmall, color = Color(0xFF684000))
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageTools(
    state: UiState,
    onGallery: () -> Unit,
    onSamples: () -> Unit,
    onCalligraphy: () -> Unit,
    onCamera: () -> Unit,
    onCrop: () -> Unit,
    onFlip: (Boolean) -> Unit,
    onBrightness: (Float) -> Unit,
    onContrast: (Float) -> Unit,
    onWallPreview: () -> Unit,
    onSaveProject: () -> Unit,
    onProjects: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit
) {
    SectionCard(title = "Artwork", subtitle = "Import and refine your source") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onGallery, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.AddPhotoAlternate, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Gallery")
            }
            OutlinedButton(onClick = onCamera, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Default.Image, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Camera")
            }
        }
        OutlinedButton(onClick = onSamples, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Default.GridOn, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text("Explore ${SampleCatalog.gallery.size} designs")
        }
        OutlinedButton(onClick = onCalligraphy, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
            Icon(Icons.Default.TextFields, null, Modifier.size(18.dp)); Spacer(Modifier.width(7.dp)); Text("Write Arabic calligraphy")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onWallPreview, enabled = state.source != null, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Wall preview", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(onClick = onSaveProject, enabled = state.source != null, modifier = Modifier.weight(.8f), shape = RoundedCornerShape(12.dp)) {
                Text("Save", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(onClick = onProjects, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Projects", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onUndo, enabled = state.canUndo, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Undo", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(onClick = onRedo, enabled = state.canRedo, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) {
                Text("Redo", style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ToolButton("Crop / trim", Icons.Default.Crop, onCrop, enabled = state.source != null, modifier = Modifier.weight(1f))
            ToolButton(if (state.flipHorizontal) "Mirrored" else "Mirror", Icons.Default.Flip,
                { onFlip(!state.flipHorizontal) }, enabled = state.source != null, selected = state.flipHorizontal, modifier = Modifier.weight(1f))
        }
        if (state.source != null) {
            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            SliderSetting("Brightness", state.brightness, -60f..60f, onBrightness)
            SliderSetting("Contrast", state.contrast, -60f..60f, onContrast)
        }
    }
}

@Composable
private fun WallSizeSection(state: UiState, vm: WallScaleViewModel) {
    SectionCard("Wall size", "Set the artwork's real-world dimensions") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberField("Width", state.wallWidthText, "cm", vm::setWallWidth, Modifier.weight(1f))
            NumberField("Height", state.wallHeightText, "cm", vm::setWallHeight, Modifier.weight(1f))
        }
        Text("Scaling method", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.scaleMode == ScaleMode.FIT_WALL,
                onClick = { vm.setScaleMode(ScaleMode.FIT_WALL) },
                label = { Text("Fit whole design") }, leadingIcon = { if (state.scaleMode == ScaleMode.FIT_WALL) Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
            )
            FilterChip(
                selected = state.scaleMode == ScaleMode.EXACT_WALL,
                onClick = { vm.setScaleMode(ScaleMode.EXACT_WALL) },
                label = { Text("Exact dimensions") }, leadingIcon = { if (state.scaleMode == ScaleMode.EXACT_WALL) Icon(Icons.Default.Check, null, Modifier.size(16.dp)) }
            )
        }
        val tile = state.tiling
        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f), shape = RoundedCornerShape(14.dp)) {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("${tile.cols} × ${tile.rows} sheets", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("${tile.sheetCount} total · ${state.paperLabel}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${fmt(tile.totalTiledWidthCm)} × ${fmt(tile.totalTiledHeightCm)} cm", fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("paper coverage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f))
                }
            }
        }
        if (state.scaleMode == ScaleMode.FIT_WALL && state.source != null) {
            Text("Artwork fits inside the wall at ${fmt(tile.designWidthCm)} × ${fmt(tile.designHeightCm)} cm, preserving its aspect ratio.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (tile.wallRectCm.left > 0.02 || tile.wallRectCm.top > 0.02) {
            Text("The wall is not a whole number of sheets, so the outer sheets finish partway across it. " +
                "The PDF marks that edge with a WALL EDGE line and labels the grid in wall coordinates (cm).",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PaperSection(state: UiState, vm: WallScaleViewModel) {
    SectionCard("Paper sheets", "Choose the page size and orientation") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PaperPreset.values().forEach { preset ->
                FilterChip(
                    selected = state.paperPreset == preset,
                    onClick = { vm.setPaperPreset(preset) },
                    label = { Text(preset.displayName) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (state.paperPreset != PaperPreset.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(state.orientation == PageOrientation.PORTRAIT,
                    { vm.setOrientation(PageOrientation.PORTRAIT) }, label = { Text("Portrait") }, modifier = Modifier.weight(1f))
                FilterChip(state.orientation == PageOrientation.LANDSCAPE,
                    { vm.setOrientation(PageOrientation.LANDSCAPE) }, label = { Text("Landscape") }, modifier = Modifier.weight(1f))
            }
            Text("${fmt(state.sheetSizeCm.first)} × ${fmt(state.sheetSizeCm.second)} cm",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                NumberField("Width", state.customSheetWidthText, state.customUnit.label, vm::setCustomSheetWidth, Modifier.weight(1f))
                NumberField("Height", state.customSheetHeightText, state.customUnit.label, vm::setCustomSheetHeight, Modifier.weight(1f))
                Column {
                    FilterChip(state.customUnit == LengthUnit.CM, { vm.setCustomUnit(LengthUnit.CM) }, label = { Text("cm") })
                    FilterChip(state.customUnit == LengthUnit.MM, { vm.setCustomUnit(LengthUnit.MM) }, label = { Text("mm") })
                }
            }
        }
    }
}

@Composable
private fun GuidesSection(state: UiState, vm: WallScaleViewModel) {
    SectionCard("Grid & alignment", "Guides for accurate assembly and tracing") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GridOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Grid overlay", fontWeight = FontWeight.Medium)
                    Text("Visible in preview and PDF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Switch(checked = state.gridEnabled, onCheckedChange = vm::setGridEnabled)
        }
        if (state.gridEnabled) {
            NumberField("Grid cell size", state.gridCellCmText, "cm", vm::setGridCellCm, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("5", "10").forEach { preset ->
                    FilterChip(state.gridCellCmText == preset, { vm.setGridCellCm(preset) }, label = { Text("${preset} cm") })
                }
            }
        }
        NumberField("Overlap / tape allowance", state.overlapMmText, "mm", vm::setOverlapMm, Modifier.fillMaxWidth())
        Text("Each sheet includes its full overlap strip; align matching grid lines and registration marks when assembling.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ExportSection(state: UiState, onExport: () -> Unit, onCancel: () -> Unit, onTrace: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onTrace, enabled = state.source != null,
                modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.ArrowOutward, null); Spacer(Modifier.width(7.dp)); Text("Screen trace")
            }
            Button(onClick = onExport, enabled = state.source != null && !state.isExporting,
                modifier = Modifier.weight(1.3f).height(52.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(Icons.Default.PictureAsPdf, null); Spacer(Modifier.width(7.dp)); Text("Export PDF")
            }
        }
        Text("Includes a print-scale check, assembly map, labeled ${state.tiling.sheetCount} sheet pages, wall-edge lines, grid and registration marks.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            content()
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, suffix: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        suffix = { Text(suffix) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
        shape = RoundedCornerShape(13.dp)
    )
}

@Composable
private fun SliderSetting(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(value.toInt().toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ToolButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    enabled: Boolean,
    selected: Boolean = false,
    modifier: Modifier = Modifier
) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier, shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent)) {
        Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(label, maxLines = 1)
    }
}

@Composable
private fun CropDialog(
    bitmap: Bitmap?,
    wallAspect: Double,
    lockAspect: Boolean,
    initialCrop: CropRect?,
    onDismiss: () -> Unit,
    onApply: (CropRect?) -> Unit
) {
    var crop by remember(bitmap) { mutableStateOf(initialCrop ?: CropRect.FULL) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    var lock by remember { mutableStateOf(lockAspect) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crop artwork") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Drag across the artwork to select a crop. ${if (lock) "Wall ratio locked." else "Free aspect ratio."}",
                    style = MaterialTheme.typography.bodySmall)
                Box(Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF17211F))) {
                    val image = remember(bitmap) { bitmap?.asImageBitmap() }
                    Canvas(Modifier.fillMaxSize().pointerInput(bitmap, lock) {
                        val aspect = bitmap?.let { it.width.toFloat() / it.height } ?: 1f
                        val fitRect: (Offset) -> Offset = { pos ->
                            val dw: Float
                            val dh: Float
                            if (size.width.toFloat() / size.height > aspect) { dh = size.height.toFloat(); dw = dh * aspect }
                            else { dw = size.width.toFloat(); dh = dw / aspect }
                            val left = (size.width.toFloat() - dw) / 2f
                            val top = (size.height.toFloat() - dh) / 2f
                            Offset(((pos.x - left) / dw).coerceIn(0f, 1f), ((pos.y - top) / dh).coerceIn(0f, 1f))
                        }
                        detectDragGestures(
                            onDragStart = { pos -> dragStart = fitRect(pos); dragCurrent = fitRect(pos) },
                            onDrag = { change, _ -> dragCurrent = fitRect(change.position) },
                            onDragEnd = {
                                val start = dragStart
                                val end = dragCurrent
                                if (start != null && end != null && abs(end.x - start.x) > 0.01f && abs(end.y - start.y) > 0.01f) {
                                    val l = min(start.x, end.x)
                                    val t = min(start.y, end.y)
                                    var r = maxOf(start.x, end.x)
                                    var b = maxOf(start.y, end.y)
                                    if (lock && bitmap != null) {
                                        val target = wallAspect.coerceIn(0.2, 5.0).toFloat()
                                        val currentAspect = ((r - l) * bitmap.width) / ((b - t) * bitmap.height)
                                        if (currentAspect > target) r = (l + (b - t) * target * bitmap.height / bitmap.width).coerceAtMost(1f)
                                        else b = (t + (r - l) * bitmap.width / (target * bitmap.height)).coerceAtMost(1f)
                                    }
                                    crop = CropRect(l, t, r, b)
                                }
                                dragStart = null; dragCurrent = null
                            }
                        )
                    }) {
                        if (image != null) {
                            val ar = image.width.toFloat() / image.height
                            val displayW: Float
                            val displayH: Float
                            if (size.width / size.height > ar) { displayH = size.height; displayW = displayH * ar }
                            else { displayW = size.width; displayH = displayW / ar }
                            val left = (size.width - displayW) / 2f
                            val top = (size.height - displayH) / 2f
                            drawImage(image, dstOffset = IntOffset(left.toInt(), top.toInt()),
                                dstSize = IntSize(displayW.toInt(), displayH.toInt()), filterQuality = FilterQuality.High)
                            val displayRect = Rect(left, top, left + displayW, top + displayH)
                            val shown = dragStart?.let { start -> dragCurrent?.let { end ->
                                CropRect(min(start.x, end.x), min(start.y, end.y),
                                    maxOf(start.x, end.x), maxOf(start.y, end.y))
                            } } ?: crop
                            val cropRect = Rect(
                                displayRect.left + shown.left * displayRect.width,
                                displayRect.top + shown.top * displayRect.height,
                                displayRect.left + shown.right * displayRect.width,
                                displayRect.top + shown.bottom * displayRect.height
                            )
                            drawRect(Color.Black.copy(alpha = 0.48f), topLeft = Offset(displayRect.left, displayRect.top),
                                size = Size(displayRect.width, displayRect.height))
                            drawRect(Color.Transparent, topLeft = cropRect.topLeft, size = cropRect.size, blendMode = androidx.compose.ui.graphics.BlendMode.Clear)
                            drawRect(Color.White, topLeft = cropRect.topLeft, size = cropRect.size, style = Stroke(2.dp.toPx()))
                            val thirdW = cropRect.width / 3f; val thirdH = cropRect.height / 3f
                            for (i in 1..2) {
                                drawLine(Color.White.copy(alpha = 0.45f), Offset(cropRect.left + i * thirdW, cropRect.top), Offset(cropRect.left + i * thirdW, cropRect.bottom), 1.dp.toPx())
                                drawLine(Color.White.copy(alpha = 0.45f), Offset(cropRect.left, cropRect.top + i * thirdH), Offset(cropRect.right, cropRect.top + i * thirdH), 1.dp.toPx())
                            }
                        } else drawContext.canvas.nativeCanvas.drawText("Loading image…", size.width / 2, size.height / 2, android.graphics.Paint().apply { color = -1; textSize = 16f })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = lock, onCheckedChange = { lock = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Lock crop to wall ratio (${fmt(wallAspect)}:1)", style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { crop = CropRect.FULL }) { Icon(Icons.Default.Refresh, null); Spacer(Modifier.width(5.dp)); Text("Reset crop") }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(if (crop == CropRect.FULL) null else crop) }) { Text("Use crop") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun TraceDialog(state: UiState, viewModel: WallScaleViewModel, onDismiss: () -> Unit) {
    var selectedTile by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    var dim by remember { mutableFloatStateOf(0f) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    val tile = state.tiling.tiles.getOrNull(selectedTile)
    LaunchedEffect(selectedTile, state.tiling, state.source, state.cropRect, state.flipHorizontal) {
        bitmap = null
        bitmap = viewModel.loadTileBitmap(selectedTile, 2200)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth().heightIn(max = 720.dp),
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Screen trace", fontWeight = FontWeight.Bold)
                    Text("${tile?.label ?: "—"} · ${selectedTile + 1} of ${state.tiling.sheetCount}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { locked = !locked }) {
                    Icon(if (locked) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (locked) "Unlock screen" else "Lock screen", tint = if (locked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.fillMaxWidth().height(365.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF0B1110))) {
                    TraceTileView(
                        bitmap = bitmap,
                        sheetW = tile?.rectCm?.width ?: 1.0,
                        sheetH = tile?.rectCm?.height ?: 1.0,
                        tileLeftCm = tile?.rectCm?.left ?: 0.0,
                        tileTopCm = tile?.rectCm?.top ?: 0.0,
                        wallRectCm = state.tiling.wallRectCm,
                        gridEnabled = state.gridEnabled,
                        cellCm = state.gridCellCm,
                        brightness = state.brightness,
                        contrast = state.contrast,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (dim > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim * 0.6f)))
                    if (bitmap == null && tile?.designIntersectionCm != null) CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
                    Surface(Modifier.align(Alignment.TopStart).padding(8.dp), color = Color.Black.copy(alpha = 0.55f), shape = RoundedCornerShape(8.dp)) {
                        Text("${fmt(tile?.rectCm?.width ?: 0.0)} × ${fmt(tile?.rectCm?.height ?: 0.0)} cm · 1:1",
                            color = Color.White, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall)
                    }
                    if (locked) Surface(Modifier.align(Alignment.BottomCenter).padding(8.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f), shape = CircleShape) {
                        Text("Touch lock on · tap lock to exit", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(enabled = selectedTile > 0 && !locked, onClick = { selectedTile-- }) { Text("‹ Previous") }
                    Spacer(Modifier.weight(1f))
                    TextButton(enabled = selectedTile < state.tiling.sheetCount - 1 && !locked, onClick = { selectedTile++ }) { Text("Next ›") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Screen dim", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(74.dp))
                    Slider(value = dim, onValueChange = { dim = it }, valueRange = 0f..0.8f)
                }
                Text("Screen stays awake. The lock fixes the current tile; use your device's touch-lock or app-pinning feature to prevent other touches.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun TraceTileView(
    bitmap: Bitmap?, sheetW: Double, sheetH: Double,
    tileLeftCm: Double, tileTopCm: Double,
    wallRectCm: RectD,
    gridEnabled: Boolean, cellCm: Double, brightness: Float, contrast: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier) {
        val sheetAspect = (sheetW / sheetH).toFloat().coerceAtLeast(0.05f)
        val viewAspect = size.width / size.height
        val drawW: Float
        val drawH: Float
        if (viewAspect > sheetAspect) { drawH = size.height; drawW = drawH * sheetAspect }
        else { drawW = size.width; drawH = drawW / sheetAspect }
        val left = (size.width - drawW) / 2f
        val top = (size.height - drawH) / 2f
        if (bitmap != null && !bitmap.isRecycled) {
            drawContext.canvas.nativeCanvas.drawBitmap(
                bitmap,
                null,
                android.graphics.RectF(left, top, left + drawW, top + drawH),
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG or android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ImageAdjust.colorFilter(brightness, contrast)
                }
            )
        }
        // Only the part of this fixed-size sheet that is really wall is gridded.
        val wallLeftCm = maxOf(wallRectCm.left, tileLeftCm)
        val wallRightCm = minOf(wallRectCm.right, tileLeftCm + sheetW)
        val wallTopCm = maxOf(wallRectCm.top, tileTopCm)
        val wallBottomCm = minOf(wallRectCm.bottom, tileTopCm + sheetH)
        fun gx(cm: Double) = left + drawW * ((cm - tileLeftCm) / sheetW).toFloat()
        fun gy(cm: Double) = top + drawH * ((cm - tileTopCm) / sheetH).toFloat()

        if (gridEnabled && cellCm > 0.0 && wallRightCm > wallLeftCm && wallBottomCm > wallTopCm) {
            val labelPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(220, 0, 105, 92)
                textSize = 9.dp.toPx()
            }
            // Labels are wall coordinates in cm, measured from the wall corner.
            val firstCol = TilingMath.firstGridIndex(wallLeftCm, wallRectCm.left, cellCm)
            val lastCol = TilingMath.lastGridIndex(wallRightCm, wallRectCm.left, cellCm)
            for (n in firstCol..lastCol) {
                val wallX = wallRectCm.left + n * cellCm
                if (wallX < wallLeftCm - 1e-6 || wallX > wallRightCm + 1e-6) continue
                val px = gx(wallX)
                drawLine(
                    color = Color(0xA000BFA5),
                    start = Offset(px, gy(wallTopCm)),
                    end = Offset(px, gy(wallBottomCm)),
                    strokeWidth = 1.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    fmt(n * cellCm), px + 2f, gy(wallTopCm) + 11.dp.toPx(), labelPaint
                )
            }
            val firstRow = TilingMath.firstGridIndex(wallTopCm, wallRectCm.top, cellCm)
            val lastRow = TilingMath.lastGridIndex(wallBottomCm, wallRectCm.top, cellCm)
            for (n in firstRow..lastRow) {
                val wallY = wallRectCm.top + n * cellCm
                if (wallY < wallTopCm - 1e-6 || wallY > wallBottomCm + 1e-6) continue
                val py = gy(wallY)
                drawLine(
                    color = Color(0xA000BFA5),
                    start = Offset(gx(wallLeftCm), py),
                    end = Offset(gx(wallRightCm), py),
                    strokeWidth = 1.dp.toPx()
                )
                drawContext.canvas.nativeCanvas.drawText(
                    fmt(n * cellCm), gx(wallLeftCm) + 2f, py - 3.dp.toPx(), labelPaint
                )
            }
        }

        // Wall edge: the sheet is a fixed paper size, so the wall can end partway
        // across it.
        val edgeDash = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()))
        val edgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(230, 81, 0)
            textSize = 9.dp.toPx()
            isFakeBoldText = true
        }
        fun edge(vertical: Boolean, cm: Double, caption: String) {
            if (vertical) {
                if (cm < tileLeftCm - 1e-6 || cm > tileLeftCm + sheetW + 1e-6) return
                val px = gx(cm)
                drawLine(
                    color = Color(0xFFE65100),
                    start = Offset(px, top),
                    end = Offset(px, top + drawH),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = edgeDash
                )
                val textX = (px + 3.dp.toPx())
                    .coerceAtMost(left + drawW - 4.dp.toPx() - edgePaint.measureText(caption))
                    .coerceAtLeast(left + 2.dp.toPx())
                drawContext.canvas.nativeCanvas.drawText(caption, textX, top + drawH / 2f, edgePaint)
            } else {
                if (cm < tileTopCm - 1e-6 || cm > tileTopCm + sheetH + 1e-6) return
                val py = gy(cm)
                drawLine(
                    color = Color(0xFFE65100),
                    start = Offset(left, py),
                    end = Offset(left + drawW, py),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = edgeDash
                )
                drawContext.canvas.nativeCanvas.drawText(
                    caption, left + 3.dp.toPx(), (py - 4.dp.toPx()).coerceAtLeast(top + 12.dp.toPx()), edgePaint
                )
            }
        }
        edge(true, wallRectCm.left, "WALL EDGE \u00b7 X 0 cm")
        edge(true, wallRectCm.right, "WALL EDGE \u00b7 X ${fmt(wallRectCm.width)} cm")
        edge(false, wallRectCm.top, "WALL EDGE \u00b7 Y 0 cm")
        edge(false, wallRectCm.bottom, "WALL EDGE \u00b7 Y ${fmt(wallRectCm.height)} cm")

        drawRect(Color.White.copy(alpha = 0.5f), Offset(left, top), Size(drawW, drawH), style = Stroke(1.dp.toPx()))
    }
}

private fun fmt(value: Double): String {
    val v = (value * 10).toInt() / 10.0
    return if (v == v.toLong().toDouble()) v.toLong().toString() else String.format(java.util.Locale.US, "%.1f", v)
}
