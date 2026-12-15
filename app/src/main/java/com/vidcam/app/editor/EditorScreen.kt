@file:OptIn(ExperimentalMaterial3Api::class)

package com.vidcam.app.editor

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.widget.EditText
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.vidcam.app.R
import com.vidcam.app.capture.CameraRecorder
import com.vidcam.app.data.SavedProject
import com.vidcam.app.effect.*
import com.vidcam.app.export.FrameGeometry
import com.vidcam.app.export.LayerBitmaps
import com.vidcam.app.media.GifAnimation
import com.vidcam.app.media.MediaProbe
import com.vidcam.app.model.AnimationSpeed
import com.vidcam.app.model.CLIP_SPEEDS
import com.vidcam.app.model.BackgroundLayer
import com.vidcam.app.model.ColorFilterPreset
import com.vidcam.app.model.KenBurnsMath
import com.vidcam.app.model.KenBurnsMode
import com.vidcam.app.model.ShakeIntensity
import com.vidcam.app.model.LayerHitTarget
import com.vidcam.app.model.LayerKind
import com.vidcam.app.model.LayerTiming
import com.vidcam.app.model.LayerTransitionPreset
import com.vidcam.app.model.PngAnimationPreset
import com.vidcam.app.model.TARGET_DURATIONS_MS
import com.vidcam.app.model.MusicTrack
import com.vidcam.app.model.OverlayLayer
import com.vidcam.app.model.Project
import com.vidcam.app.model.TimelineMath
import com.vidcam.app.model.VideoClip
import com.vidcam.app.model.VideoWindow
import com.vidcam.app.model.VideoWindowAspect
import com.vidcam.app.audio.WavFile
import com.vidcam.app.model.AudioMixMath
import com.vidcam.app.model.CaptionStyle
import com.vidcam.app.model.VideoWindowMath
import com.vidcam.app.model.VoiceoverMath
import com.vidcam.app.model.VoiceoverTrack
import com.vidcam.app.model.WideLensMode
import com.vidcam.app.model.hitTestLayers
import com.vidcam.app.model.resolvedAlphaAt
import com.vidcam.app.model.resolvedAt
import com.vidcam.app.model.resolvedKeyframesAt
import com.vidcam.app.ui.BUILT_IN_STICKER_ITEMS
import com.vidcam.app.ui.CameraPreview
import com.vidcam.app.ui.GOOGLE_FONT_NAMES
import com.vidcam.app.ui.rememberGoogleFontFamily
import com.vidcam.app.ui.rememberGoogleFontsAvailable
import com.vidcam.app.ui.stickerAssetUri
import com.vidcam.app.util.formatDateTime
import com.vidcam.app.util.formatDuration
import com.vidcam.app.util.formatSeconds
import com.vidcam.app.util.formatShortTime
import com.vidcam.app.util.formatSpeed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import java.io.File
import kotlin.math.atan2

/**
 * Volumen del vídeo mientras se graba la voz en off: se escucha para doblar,
 * pero lo bastante bajo para que el altavoz no domine la toma.
 */
private const val VOICE_MONITOR_SCALE = 0.25f

@Composable
fun EditorScreen(
    viewModel: EditorViewModel,
    canRecord: Boolean = true,
    onRequestPermissions: () -> Unit = {},
) {
    val project by viewModel.project.collectAsStateWithLifecycle()
    val exporting by viewModel.exporting.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val exportLog by viewModel.exportLog.collectAsStateWithLifecycle()
    val exportError by viewModel.exportError.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val lastExport by viewModel.lastExport.collectAsStateWithLifecycle()
    val lastImageExport by viewModel.lastImageExport.collectAsStateWithLifecycle()
    val motionRecording by viewModel.motionRecording.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val savedSchemes by viewModel.savedSchemes.collectAsStateWithLifecycle()
    val currentProjectName by viewModel.currentProjectName.collectAsStateWithLifecycle()
    val currentProjectId by viewModel.currentProjectId.collectAsStateWithLifecycle()
    val dirty by viewModel.dirty.collectAsStateWithLifecycle()
    val voiceRecording by viewModel.voiceRecording.collectAsStateWithLifecycle()
    val voicePaused by viewModel.voicePaused.collectAsStateWithLifecycle()
    val voiceLevel by viewModel.voiceLevel.collectAsStateWithLifecycle()
    val voiceProcessing by viewModel.voiceProcessing.collectAsStateWithLifecycle()
    val transcribing by viewModel.transcribing.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val recorder = remember { CameraRecorder(context) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var recording by remember { mutableStateOf(false) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showStickerDialog by remember { mutableStateOf(false) }
    var showNewProjectDialog by remember { mutableStateOf(false) }
    var showOpenDialog by remember { mutableStateOf(false) }
    var showSaveAsDialog by remember { mutableStateOf(false) }
    var showProjectMenu by remember { mutableStateOf(false) }
    var showExportPreviewDialog by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showCaptionsSheet by remember { mutableStateOf(false) }
    var showSchemesSheet by remember { mutableStateOf(false) }
    var pendingSchemeBinding by remember { mutableStateOf<com.vidcam.app.model.scheme.SchemeBinding?>(null) }
    var voiceRestartSignal by remember { mutableStateOf(0) }
    var pendingOpen by remember { mutableStateOf<SavedProject?>(null) }
    var editingLayer by remember { mutableStateOf<OverlayLayer?>(null) }
    var pendingBackgroundUri by remember { mutableStateOf<Uri?>(null) }
    var editingBackground by remember { mutableStateOf<BackgroundLayer?>(null) }
    var recordSpeed by remember { mutableStateOf(1f) }
    var recordFilter by remember { mutableStateOf(ColorFilterPreset.NINGUNO) }
    var recordWide by remember { mutableStateOf(WideLensMode.NORMAL) }
    var recordShake by remember { mutableStateOf(ShakeIntensity.NINGUNO) }
    var cameraStabilization by remember { mutableStateOf(recorder.stabilizationEnabled) }

    DisposableEffect(lifecycleOwner, canRecord) {
        if (canRecord) recorder.controller.bindToLifecycle(lifecycleOwner)
        onDispose { recorder.stop() }
    }

    LaunchedEffect(message) {
        val current = message
        if (current != null) {
            snackbarHostState.showSnackbar(current)
            viewModel.consumeMessage()
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(viewModel::importVideo) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(viewModel::addPngLayer) }

    val backgroundPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let { pendingBackgroundUri = it } }

    fun startRecording() {
        if (recorder.isRecording) {
            recorder.stop()
            return
        }
        // La grabación se detiene sola en la duración fijada de antemano, sin
        // pasarse nunca de lo que queda libre del proyecto de 5 min.
        val limitMs = TimelineMath.recordingLimitMs(
            targetMs = project.targetDurationMs,
            usedMs = project.totalDurationMs,
        )
        if (limitMs <= 0L) {
            scope.launch { snackbarHostState.showSnackbar("Límite de 5 min alcanzado") }
            return
        }
        val file = File(MediaProbe.capturesDir(context), "rec-${System.currentTimeMillis()}.mp4")
        recording = true
        recorder.start(file) { recorded, success ->
            recording = false
            if (success) {
                viewModel.addRecordedClip(recorded, recordSpeed, recordFilter, recordWide, recordShake)
            } else {
                recorded.delete()
                scope.launch { snackbarHostState.showSnackbar("No se pudo guardar la grabación") }
            }
        }
        scope.launch {
            delay(limitMs)
            if (recorder.isRecording) recorder.stop()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentProjectName ?: "VidCam",
                        maxLines = 1,
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            if (dirty) {
                                showNewProjectDialog = true
                            } else {
                                viewModel.newProject()
                            }
                        },
                        enabled = !exporting,
                    ) {
                        Text("Nuevo")
                    }
                    Box {
                        IconButton(
                            onClick = { showProjectMenu = true },
                            enabled = !exporting,
                        ) {
                            Icon(
                                Icons.Default.MoreVert,
                                contentDescription = "Proyecto",
                            )
                        }
                        DropdownMenu(
                            expanded = showProjectMenu,
                            onDismissRequest = { showProjectMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Guardar") },
                                enabled = !project.isEmpty,
                                onClick = {
                                    showProjectMenu = false
                                    if (currentProjectId == null) {
                                        showSaveAsDialog = true
                                    } else {
                                        viewModel.saveProject()
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Guardar como…") },
                                enabled = !project.isEmpty,
                                onClick = {
                                    showProjectMenu = false
                                    showSaveAsDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Abrir proyecto…") },
                                onClick = {
                                    showProjectMenu = false
                                    viewModel.refreshSavedProjects()
                                    showOpenDialog = true
                                },
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Plantillas y esquemas…") },
                                onClick = {
                                    showProjectMenu = false
                                    viewModel.refreshSavedSchemes()
                                    showSchemesSheet = true
                                },
                            )
                        }
                    }
                    if (lastExport != null || lastImageExport != null) {
                        IconButton(onClick = {
                            if (lastExport != null) viewModel.shareLastExport()
                            else viewModel.shareLastImageExport()
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Compartir")
                        }
                    }
                    TextButton(
                        onClick = { showExportPreviewDialog = true },
                        enabled = !exporting && project.canExport,
                    ) {
                        Text("Exportar")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxWidth()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                if (project.clips.isEmpty() && !project.hasStillContent) {
                    if (canRecord) {
                        CameraCanvas(
                            recorder = recorder,
                            project = project,
                            onWindowGesture = viewModel::updateVideoWindow,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        ImportOnlyPlaceholder(onRequestPermissions = onRequestPermissions)
                    }
                } else {
                    TimelinePreview(
                        project = project,
                        motionRecording = motionRecording,
                        onLayerGesture = viewModel::applyLayerGesture,
                        onWindowGesture = viewModel::updateVideoWindow,
                        onMotionAutoStop = { viewModel.setMotionRecording(false) },
                        voiceTakeRestart = voiceRestartSignal,
                        voiceRecording = voiceRecording,
                        voicePaused = voicePaused,
                        monitorScale = if (voiceRecording) VOICE_MONITOR_SCALE else 1f,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                ControlsSection(
                    project = project,
                    recording = recording,
                    canRecord = canRecord,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onRequestPermissions = onRequestPermissions,
                    onToggleLens = recorder::toggleLens,
                    onToggleRecord = {
                        if (recording) {
                            recording = false
                            recorder.stop()
                        } else {
                            startRecording()
                        }
                    },
                    onImportVideo = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                        )
                    },
                    onAddPng = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onAddBackground = {
                        backgroundPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onAddText = { showTextDialog = true },
                    onAddSticker = { showStickerDialog = true },
                    onMusic = { showMusicSheet = true },
                    onVoice = { showVoiceSheet = true },
                    voiceEnabled = project.canExport && project.outputDurationMs > 0L,
                    voiceTake = project.voiceover != null,
                    onCaptions = { showCaptionsSheet = true },
                    captionsEnabled = project.outputDurationMs > 0L,
                    captionCount = project.captions.size,
                    motionRecording = motionRecording,
                    onToggleMotion = { viewModel.setMotionRecording(!motionRecording) },
                    recordSpeed = recordSpeed,
                    onSelectSpeed = { recordSpeed = it },
                    recordFilter = recordFilter,
                    onSelectRecordFilter = { recordFilter = it },
                    recordWide = recordWide,
                    onToggleRecordWide = { recordWide = if (recordWide == WideLensMode.GRUPO) WideLensMode.NORMAL else WideLensMode.GRUPO },
                    recordShake = recordShake,
                    onSelectRecordShake = { recordShake = it },
                    cameraStabilization = cameraStabilization,
                    onToggleCameraStabilization = {
                        cameraStabilization = !cameraStabilization
                        recorder.setStabilization(cameraStabilization)
                    },
                    onSelectTargetDuration = viewModel::setTargetDuration,
                    viewModel = viewModel,
                )

                TimelineSection(
                    project = project,
                    viewModel = viewModel,
                    onEditBackground = { editingBackground = it },
                    onEditLayer = { editingLayer = it },
                )
            }
        }
    }

    if (showVoiceSheet) {
        VoiceoverSheet(
            project = project,
            recording = voiceRecording,
            paused = voicePaused,
            processing = voiceProcessing,
            level = voiceLevel,
            totalMs = project.outputDurationMs,
            onStart = {
                // La toma se alinea con el montaje: la vista previa vuelve al
                // principio y se graba desde el segundo cero.
                voiceRestartSignal++
                viewModel.startVoiceoverTake()
            },
            onPauseToggle = viewModel::toggleVoiceoverPause,
            onStop = viewModel::stopVoiceoverTake,
            onDismiss = {
                if (voiceRecording) viewModel.stopVoiceoverTake()
                showVoiceSheet = false
            },
            onToggleDenoise = viewModel::setVoiceoverDenoise,
            onVolume = viewModel::setVoiceoverVolume,
            onStartMs = viewModel::setVoiceoverStart,
            onRemove = viewModel::removeVoiceover,
            onOriginalVolume = viewModel::setOriginalVolume,
            onOriginalMuted = viewModel::setOriginalAudioMuted,
            onMusicVolume = viewModel::setMusicVolume,
            onMusicEnabled = viewModel::setMusicEnabled,
            onVoiceFades = viewModel::setVoiceFades,
            onMusicFades = viewModel::setMusicFades,
            onDucking = viewModel::setDucking,
            onDoublerPreset = viewModel::setVoiceDoublerPreset,
            onDoublerConfig = viewModel::updateVoiceDoublerConfig,
        )
    }

    if (showCaptionsSheet) {
        CaptionsSheet(
            project = project,
            transcribing = transcribing,
            onDismiss = { showCaptionsSheet = false },
            onTranscribe = viewModel::transcribeVoiceover,
            onAdd = viewModel::addCaption,
            onUpdate = viewModel::updateCaption,
            onRemove = viewModel::removeCaption,
            onStyle = viewModel::setCaptionStyle,
            loadSettings = viewModel::transcriptionSettings,
            onSaveSettings = viewModel::saveTranscriptionSettings,
        )
    }

    if (showMusicSheet) {
        MusicSheet(viewModel = viewModel, onDismiss = { showMusicSheet = false })
    }

    if (showSchemesSheet) {
        SchemesSheet(
            schemes = savedSchemes,
            onDismiss = { showSchemesSheet = false },
            onApply = { scheme ->
                showSchemesSheet = false
                pendingSchemeBinding = viewModel.prepareSchemeBinding(scheme)
            },
            onSaveCurrent = { name, stages ->
                viewModel.saveCurrentAsScheme(name, stages)
            },
            onDelete = viewModel::deleteScheme,
            onExportJson = viewModel::exportSchemeJson,
            onImportJson = viewModel::importScheme,
        )
    }

    pendingSchemeBinding?.let { binding ->
        SchemeBindingSheet(
            initialBinding = binding,
            onDismiss = { pendingSchemeBinding = null },
            onApplyBinding = { resolvedBinding ->
                pendingSchemeBinding = null
                viewModel.applySchemeWithBinding(resolvedBinding)
                if (resolvedBinding.openVoiceoverOnApply) {
                    showVoiceSheet = true
                }
            },
        )
    }

    if (showTextDialog) {
        TextLayerDialog(
            onDismiss = { showTextDialog = false },
            onConfirm = { text, font ->
                viewModel.addTextLayer(text, font)
                showTextDialog = false
            },
        )
    }

    if (showStickerDialog) {
        StickerPickerDialog(
            onDismiss = { showStickerDialog = false },
            onPickAsset = { path ->
                viewModel.addPngLayer(Uri.parse(stickerAssetUri(path)))
                showStickerDialog = false
            },
            onPickKeyboardImage = { uri ->
                viewModel.addPngLayer(uri)
                showStickerDialog = false
            },
            onPickKeyboardEmoji = { text ->
                viewModel.addTextLayer(text, null)
                showStickerDialog = false
            },
        )
    }

    pendingBackgroundUri?.let { uri ->
        val totalMs = project.outputDurationMs
        if (project.clips.isEmpty()) {
            // Sin clips: el fondo cubre todo el vídeo de imágenes directamente.
            viewModel.addBackground(uri, 0L, totalMs)
            pendingBackgroundUri = null
        } else {
            BackgroundSegmentDialog(
                title = "Nuevo fondo",
                totalMs = totalMs,
                initialStartMs = 0L,
                initialEndMs = totalMs,
                onDismiss = { pendingBackgroundUri = null },
                onConfirm = { startMs, endMs ->
                    viewModel.addBackground(uri, startMs, endMs)
                    pendingBackgroundUri = null
                },
            )
        }
    }

    editingBackground?.let { background ->
        val totalMs = project.outputDurationMs
        BackgroundSegmentDialog(
            title = "Editar fondo",
            totalMs = totalMs,
            initialStartMs = background.startMs,
            initialEndMs = background.endMs,
            onDismiss = { editingBackground = null },
            onConfirm = { startMs, endMs ->
                viewModel.updateBackground(
                    background.copy(startMs = startMs, endMs = endMs),
                )
                editingBackground = null
            },
        )
    }

    editingLayer?.let { layer ->
        LayerEditDialog(
            layer = layer,
            totalMs = project.outputDurationMs,
            onDismiss = { editingLayer = null },
            onConfirm = { updated ->
                viewModel.updateLayer(updated)
                editingLayer = null
            },
        )
    }

    if (showNewProjectDialog) {
        AlertDialog(
            onDismissRequest = { showNewProjectDialog = false },
            title = { Text("Nuevo proyecto") },
            text = {
                Text("Tienes cambios sin guardar. Se descartarán al empezar de cero.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.newProject()
                        showNewProjectDialog = false
                    },
                ) {
                    Text("Descartar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewProjectDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    pendingOpen?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingOpen = null },
            title = { Text("Abrir proyecto") },
            text = {
                Text(
                    "Tienes cambios sin guardar. Se descartarán al abrir " +
                        "\"${target.name}\".",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.openProject(target)
                        pendingOpen = null
                    },
                ) {
                    Text("Descartar y abrir")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOpen = null }) { Text("Cancelar") }
            },
        )
    }

    if (showSaveAsDialog) {
        SaveProjectDialog(
            initialName = currentProjectName.orEmpty(),
            onDismiss = { showSaveAsDialog = false },
            onConfirm = { name ->
                viewModel.saveProject(
                    name = name,
                    asNew = currentProjectId != null,
                )
                showSaveAsDialog = false
            },
        )
    }

    if (showOpenDialog) {
        OpenProjectDialog(
            projects = savedProjects,
            onDismiss = { showOpenDialog = false },
            onOpen = { saved ->
                showOpenDialog = false
                if (dirty) {
                    pendingOpen = saved
                } else {
                    viewModel.openProject(saved)
                }
            },
            onDelete = viewModel::deleteProject,
        )
    }

    if (showExportPreviewDialog) {
        ExportPreviewDialog(
            project = project,
            onConfirmExport = {
                showExportPreviewDialog = false
                viewModel.export()
            },
            onExportFramePng = { timeMs ->
                showExportPreviewDialog = false
                viewModel.exportFramePng(timeMs)
            },
            onDismiss = { showExportPreviewDialog = false },
        )
    }

    if (exporting || exportError != null) {
        ExportStatusDialog(
            exporting = exporting,
            progress = progress,
            error = exportError,
            logLines = exportLog,
            onCancel = viewModel::cancelExport,
            onDismissError = viewModel::dismissExportError,
        )
    }
}

@Composable
private fun CameraCanvas(
    recorder: CameraRecorder,
    project: Project,
    onWindowGesture: (VideoWindow) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val videoWindow = project.videoWindow
    val activeBackground = project.backgrounds.firstOrNull()
    val backgroundBitmap by produceState<Bitmap?>(null, activeBackground?.uri) {
        value = withContext(Dispatchers.IO) {
            activeBackground?.uri?.let { LayerBitmaps.decodePng(context, it) }
        }
    }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val availableWidth = with(density) { maxWidth.toPx() }
        val availableHeight = with(density) { maxHeight.toPx() }
        val (containerWidth, containerHeight) = FrameGeometry.fit(
            frameWidth = 9f,
            frameHeight = 16f,
            maxWidth = availableWidth,
            maxHeight = availableHeight,
        )

        val windowAspect = VideoWindowMath.aspectRatio(videoWindow.aspect, 9f / 16f)
        val (windowWidth, windowHeight) = VideoWindowMath.windowSize(
            frameWidth = containerWidth,
            frameHeight = containerHeight,
            aspect = windowAspect,
            scale = videoWindow.scale,
        )

        val currentWindow by rememberUpdatedState(videoWindow)
        val currentContainerWidth by rememberUpdatedState(containerWidth)
        val currentContainerHeight by rememberUpdatedState(containerHeight)
        val currentWindowWidth by rememberUpdatedState(windowWidth)
        val currentWindowHeight by rememberUpdatedState(windowHeight)
        val currentOnWindowGesture by rememberUpdatedState(onWindowGesture)
        var windowSelected by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier
                .size(
                    width = with(density) { containerWidth.toDp() },
                    height = with(density) { containerHeight.toDp() },
                )
                .clipToBounds(),
        ) {
            val bg = backgroundBitmap
            if (bg != null) {
                Image(
                    bitmap = bg.asImageBitmap(),
                    contentDescription = "Fondo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Box(
                modifier = Modifier
                    .size(
                        width = with(density) { windowWidth.toDp() },
                        height = with(density) { windowHeight.toDp() },
                    )
                    .graphicsLayer {
                        translationX = containerWidth * videoWindow.x - size.width / 2f
                        translationY = containerHeight * videoWindow.y - size.height / 2f
                        rotationZ = videoWindow.rotationDeg
                    }
                    .clipToBounds()
                    .then(
                        if (windowSelected || !videoWindow.isDefault || project.backgrounds.isNotEmpty()) {
                            Modifier.border(2.dp, Color.Cyan)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                CameraPreview(recorder = recorder, modifier = Modifier.fillMaxSize())
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()

                                val window = currentWindow
                                val windowHit = VideoWindowMath.hitTest(
                                    centerX = currentContainerWidth * window.x,
                                    centerY = currentContainerHeight * window.y,
                                    halfWidth = currentWindowWidth / 2f,
                                    halfHeight = currentWindowHeight / 2f,
                                    rotationDeg = window.rotationDeg,
                                    pointX = down.position.x,
                                    pointY = down.position.y,
                                )

                                if (windowHit) {
                                    windowSelected = true
                                    var working = window
                                    var moved = false
                                    var emitted = false
                                    var lastPointerCount = 0
                                    var lastPosition = down.position
                                    var lastDistance = 0f
                                    var lastAngle = 0f

                                    do {
                                        val event = awaitPointerEvent()
                                        val changes = event.changes.filter { it.pressed }

                                        if (changes.size != lastPointerCount) {
                                            lastPointerCount = changes.size
                                            lastPosition = changes.firstOrNull()?.position ?: down.position
                                            lastDistance = 0f
                                            lastAngle = 0f
                                        }

                                        when {
                                            changes.size >= 2 -> {
                                                val p1 = changes[0].position
                                                val p2 = changes[1].position
                                                val distance = (p1 - p2).getDistance()
                                                val angle = atan2(p2.y - p1.y, p2.x - p1.x)
                                                if (lastDistance > 0f) {
                                                    working = working.copy(
                                                        scale = (working.scale * (distance / lastDistance)).coerceIn(
                                                            VideoWindowMath.MIN_SCALE,
                                                            VideoWindowMath.MAX_SCALE,
                                                        ),
                                                        rotationDeg = working.rotationDeg +
                                                            java.lang.Math.toDegrees((angle - lastAngle).toDouble()).toFloat(),
                                                    )
                                                    emitted = true
                                                    currentOnWindowGesture(working)
                                                }
                                                lastDistance = distance
                                                lastAngle = angle
                                            }

                                            changes.size == 1 -> {
                                                val change = changes.first()
                                                if (!moved && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                                    moved = true
                                                }
                                                if (moved) {
                                                    val delta = change.position - lastPosition
                                                    lastPosition = change.position
                                                    working = working.copy(
                                                        x = (working.x + delta.x / currentContainerWidth).coerceIn(0f, 1f),
                                                        y = (working.y + delta.y / currentContainerHeight).coerceIn(0f, 1f),
                                                    )
                                                    emitted = true
                                                    currentOnWindowGesture(working)
                                                }
                                            }
                                        }

                                        changes.forEach { it.consume() }
                                    } while (event.changes.any { it.pressed })

                                    if (emitted) currentOnWindowGesture(working)
                                } else {
                                    windowSelected = false
                                }
                            }
                        }
                    },
            )
        }
    }
}

@Composable
private fun ImportOnlyPlaceholder(onRequestPermissions: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(24.dp),
    ) {
        Text(
            text = "Sin acceso a la cámara",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Puedes importar un vídeo o conceder el permiso para grabar.",
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRequestPermissions) { Text("Permiso de cámara") }
    }
}

@Composable
private fun ControlsSection(
    project: Project,
    recording: Boolean,
    canRecord: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onRequestPermissions: () -> Unit,
    onToggleLens: () -> Unit,
    onToggleRecord: () -> Unit,
    onImportVideo: () -> Unit,
    onAddPng: () -> Unit,
    onAddBackground: () -> Unit,
    onAddText: () -> Unit,
    onAddSticker: () -> Unit,
    onMusic: () -> Unit,
    onVoice: () -> Unit,
    voiceEnabled: Boolean,
    voiceTake: Boolean,
    onCaptions: () -> Unit,
    captionsEnabled: Boolean,
    captionCount: Int,
    motionRecording: Boolean,
    onToggleMotion: () -> Unit,
    recordSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    recordFilter: ColorFilterPreset,
    onSelectRecordFilter: (ColorFilterPreset) -> Unit,
    recordWide: WideLensMode,
    onToggleRecordWide: () -> Unit,
    recordShake: ShakeIntensity,
    onSelectRecordShake: (ShakeIntensity) -> Unit,
    cameraStabilization: Boolean,
    onToggleCameraStabilization: () -> Unit,
    onSelectTargetDuration: (Long) -> Unit,
    viewModel: EditorViewModel,
) {
    // Cronómetro de la grabación: muestra cuánto falta para la parada automática.
    var elapsedMs by remember { mutableStateOf(0L) }
    LaunchedEffect(recording) {
        if (!recording) {
            elapsedMs = 0L
            return@LaunchedEffect
        }
        val startedAt = SystemClock.elapsedRealtime()
        while (true) {
            elapsedMs = SystemClock.elapsedRealtime() - startedAt
            delay(200L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onUndo, enabled = canUndo) {
                Icon(
                    painter = painterResource(R.drawable.ic_undo),
                    contentDescription = "Deshacer",
                )
            }
            IconButton(onClick = onRedo, enabled = canRedo) {
                Icon(
                    painter = painterResource(R.drawable.ic_redo),
                    contentDescription = "Rehacer",
                )
            }
            Spacer(Modifier.width(8.dp))
            if (project.clips.isEmpty()) {
                if (canRecord) {
                    OutlinedButton(onClick = onToggleLens) { Text("Girar") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = onToggleRecord) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (recording) "Detener" else "Grabar")
                    }
                } else {
                    OutlinedButton(onClick = onRequestPermissions) { Text("Permiso de cámara") }
                }
                Spacer(Modifier.width(8.dp))
            }
            OutlinedButton(onClick = onImportVideo) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Importar")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onAddPng) { Text("PNG") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onAddBackground,
                enabled = true,
            ) {
                Text("Fondo")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onAddText) { Text("Texto") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onAddSticker) { Text("Sticker") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onMusic) { Text("Música") }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onVoice, enabled = voiceEnabled) {
                Text(if (voiceTake) "Voz ✓" else "Voz")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onCaptions, enabled = captionsEnabled) {
                Text(if (captionCount > 0) "Subs $captionCount" else "Subs")
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onToggleMotion,
                enabled = project.layers.isNotEmpty(),
            ) {
                Text(if (motionRecording) "Detener grabación" else "Grabar movimiento")
            }
        }

        VideoWindowControls(
            window = project.videoWindow,
            onSelectAspect = { aspect ->
                viewModel.updateVideoWindow(project.videoWindow.copy(aspect = aspect))
            },
            onReset = viewModel::resetVideoWindow,
            modifier = Modifier.padding(top = 4.dp),
        )

        if (project.clips.isEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .horizontalScroll(rememberScrollState()),
            ) {
                Text("Duración", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.width(8.dp))
                TARGET_DURATIONS_MS.forEach { durationMs ->
                    val labelText = if (durationMs >= 60_000L && durationMs % 60_000L == 0L) {
                        "${durationMs / 60_000L} min"
                    } else {
                        "${durationMs / 1000} s"
                    }
                    FilterChip(
                        selected = project.targetDurationMs == durationMs,
                        onClick = { onSelectTargetDuration(durationMs) },
                        enabled = !recording,
                        label = { Text(labelText) },
                        modifier = Modifier.padding(end = 4.dp),
                    )
                }
            }
            if (recording) {
                Text(
                    text = "Grabando ${formatShortTime(elapsedMs)} de " +
                        formatShortTime(
                            TimelineMath.recordingLimitMs(
                                targetMs = project.targetDurationMs,
                                usedMs = project.totalDurationMs,
                            ),
                        ),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        if (project.clips.isEmpty() && canRecord) {
            SpeedChips(
                selected = recordSpeed,
                onSelect = onSelectSpeed,
                enabled = !recording,
                modifier = Modifier.padding(top = 4.dp),
            )
            FilterChips(
                selected = recordFilter,
                onSelect = onSelectRecordFilter,
                enabled = !recording,
                modifier = Modifier.padding(top = 4.dp),
            )
            ShakeChips(
                selected = recordShake,
                onSelect = onSelectRecordShake,
                enabled = !recording,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Text("Cámara", modifier = Modifier.weight(1f))
                FilterChip(
                    selected = recordWide == WideLensMode.GRUPO,
                    onClick = onToggleRecordWide,
                    enabled = !recording,
                    label = { Text(if (recordWide == WideLensMode.GRUPO) "Lente: Grupo" else "Lente: Normal") },
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = cameraStabilization,
                    onClick = onToggleCameraStabilization,
                    enabled = !recording,
                    label = { Text(if (cameraStabilization) "Estabilizador: Sí" else "Estabilizador: No") },
                )
            }
        }

        if (motionRecording) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color.Red, CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Grabando movimiento: mueve o pellizca una capa",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text("Silenciar audio original", modifier = Modifier.weight(1f))
            Switch(
                checked = project.originalAudioMuted,
                onCheckedChange = viewModel::setOriginalAudioMuted,
            )
        }

        val music = project.music
        if (music != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = project.musicEnabled,
                    onCheckedChange = viewModel::setMusicEnabled,
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = music.title,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                    )
                    Slider(
                        value = project.musicStartMs.toFloat(),
                        onValueChange = { viewModel.setMusicStart(it.toLong()) },
                        valueRange = 0f..music.durationMs.toFloat().coerceAtLeast(1f),
                    )
                }
                TextButton(onClick = viewModel::clearMusic) { Text("Quitar") }
            }
        }
    }
}

@Composable
private fun TimelineSection(
    project: Project,
    viewModel: EditorViewModel,
    onEditBackground: (BackgroundLayer) -> Unit,
    onEditLayer: (OverlayLayer) -> Unit,
) {
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Text(
                text = "Línea de tiempo · ${formatDuration(project.outputDurationMs)} / 0:30",
                style = MaterialTheme.typography.labelLarge,
            )
            if (project.clips.isEmpty()) {
                Text(
                    text = if (project.hasStillContent) {
                        "Vídeo solo con imágenes: dura ${formatDuration(project.outputDurationMs)}. " +
                            "Cambia la duración en \"Duración\"."
                    } else {
                        "Graba o importa un vídeo para empezar"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                project.clips.forEach { clip ->
                    ClipRow(clip = clip, viewModel = viewModel)
                }
            }

            if (project.backgrounds.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(text = "Fondos", style = MaterialTheme.typography.labelLarge)
                // Ordenar por zIndex (menor primero = más abajo en la lista visual)
                val sortedBackgrounds = project.backgrounds.sortedBy { it.zIndex }
                sortedBackgrounds.forEach { background ->
                    BackgroundRow(
                        background = background,
                        onEdit = { onEditBackground(background) },
                        onRemove = { viewModel.removeBackground(background.id) },
                        onMoveUp = { viewModel.moveBackgroundUp(background.id) },
                        onMoveDown = { viewModel.moveBackgroundDown(background.id) },
                        onSelectKenBurns = {
                            viewModel.setBackgroundKenBurns(background.id, it)
                        },
                        onSelectSpeed = {
                            viewModel.setBackgroundKenBurnsSpeed(background.id, it)
                        },
                        canMoveUp = background.zIndex > 0,
                        canMoveDown = background.zIndex < sortedBackgrounds.maxByOrNull { it.zIndex }?.zIndex ?: 0,
                    )
                }
            }

            if (project.layers.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(text = "Capas", style = MaterialTheme.typography.labelLarge)
                // Ordenar por zIndex (menor primero = más abajo en la lista visual)
                val sortedLayers = project.layers.sortedBy { it.zIndex }
                val maxZ = sortedLayers.maxByOrNull { it.zIndex }?.zIndex ?: 0
                sortedLayers.forEach { layer ->
                    LayerRow(
                        layer = layer,
                        totalMs = project.outputDurationMs,
                        viewModel = viewModel,
                        canMoveUp = layer.zIndex > 0,
                        canMoveDown = layer.zIndex < maxZ,
                        onEdit = { onEditLayer(layer) },
                    )
                }
            }
        }
    }
}

/**
 * Fila de capa en la lista "Capas": nombre, acceso a la edición y los dos
 * controles de tiempo —cuántos segundos está en pantalla y en qué segundo
 * aparece— ajustados a la duración real del proyecto.
 */
@Composable
private fun LayerRow(
    layer: OverlayLayer,
    totalMs: Long,
    viewModel: EditorViewModel,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
) {
    val timelineMs = LayerTiming.timelineMs(totalMs)
    val durationMs = LayerTiming.durationMs(layer, timelineMs)
    val startMs = LayerTiming.withStart(layer, layer.startMs, timelineMs).startMs
    val maxDurationMs = (timelineMs - startMs).coerceAtLeast(LayerTiming.MIN_DURATION_MS)
    val maxStartMs = (timelineMs - durationMs).coerceAtLeast(0L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (layer.kind == LayerKind.TEXT) layer.text else layer.label,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (layer.keyframes.isNotEmpty()) {
                Text(
                    text = "${layer.keyframes.size} claves",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Editar capa")
            }
            IconButton(onClick = { viewModel.moveLayerUp(layer.id) }, enabled = canMoveUp) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir capa")
            }
            IconButton(onClick = { viewModel.moveLayerDown(layer.id) }, enabled = canMoveDown) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar capa")
            }
            IconButton(onClick = { viewModel.removeLayer(layer.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar capa")
            }
        }

        // Cuántos segundos se ve la capa. Es el ajuste principal de esta fila.
        TimeSliderRow(
            label = "En pantalla",
            valueMs = durationMs,
            valueRange = LayerTiming.MIN_DURATION_MS.toFloat()..maxDurationMs.toFloat(),
            onChange = { viewModel.setLayerDuration(layer.id, it) },
        )
        // En qué segundo entra, conservando la duración elegida arriba.
        TimeSliderRow(
            label = "Aparece en",
            valueMs = startMs,
            valueRange = 0f..maxStartMs.toFloat().coerceAtLeast(1f),
            enabled = maxStartMs > 0L,
            onChange = { viewModel.setLayerStart(layer.id, it) },
        )

        PngAnimationChips(
            selected = layer.animation,
            onSelect = { viewModel.setLayerAnimation(layer.id, it) },
            modifier = Modifier.padding(top = 2.dp),
        )
        if (layer.animation != PngAnimationPreset.NINGUNO ||
            layer.transition != LayerTransitionPreset.NINGUNA
        ) {
            AnimationSpeedChips(
                selected = layer.animationSpeed,
                onSelect = { viewModel.setLayerAnimationSpeed(layer.id, it) },
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        LayerTransitionChips(
            selected = layer.transition,
            onSelect = { viewModel.setLayerTransition(layer.id, it) },
            modifier = Modifier.padding(top = 2.dp),
        )

        if (layer.keyframes.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                layer.keyframes.forEach { keyframe ->
                    TextButton(
                        onClick = {
                            viewModel.removeLayerKeyframe(layer.id, keyframe.timeMs)
                        },
                    ) {
                        Text(
                            text = formatShortTime(keyframe.timeMs),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                TextButton(onClick = { viewModel.clearLayerAnimation(layer.id) }) {
                    Text(
                        text = "Borrar animación",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}

/** Etiqueta + slider + valor en segundos, compartido por los controles de tiempo. */
@Composable
private fun TimeSliderRow(
    label: String,
    valueMs: Long,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onChange: (Long) -> Unit,
) {
    val min = valueRange.start
    val max = valueRange.endInclusive.coerceAtLeast(min)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(74.dp),
        )
        Slider(
            value = valueMs.toFloat().coerceIn(min, max),
            onValueChange = { onChange(it.toLong()) },
            valueRange = min..max,
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        )
        Text(
            text = formatSeconds(valueMs),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(50.dp),
        )
    }
}

@Composable
private fun BackgroundRow(
    background: BackgroundLayer,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onSelectKenBurns: (KenBurnsMode) -> Unit,
    onSelectSpeed: (AnimationSpeed) -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
) {
    val context = LocalContext.current
    val bitmap = remember(background.uri) {
        LayerBitmaps.decodePng(context, background.uri)
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .padding(end = 8.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = background.label,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                )
                Text(
                    text = "${formatDuration(background.startMs)}–${formatDuration(background.endMs)}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            // Botones de reordenamiento
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = canMoveUp
                ) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir fondo")
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = canMoveDown
                ) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar fondo")
                }
            }
            TextButton(onClick = onEdit) { Text("Editar") }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar fondo")
            }
        }
        KenBurnsChips(
            selected = background.kenBurns,
            onSelect = onSelectKenBurns,
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
        if (background.kenBurns != KenBurnsMode.NINGUNO) {
            AnimationSpeedChips(
                selected = background.kenBurnsSpeed,
                onSelect = onSelectSpeed,
                modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun BackgroundSegmentDialog(
    title: String,
    totalMs: Long,
    initialStartMs: Long,
    initialEndMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long, Long) -> Unit,
) {
    val total = totalMs.coerceAtLeast(2L).toFloat()
    val start = initialStartMs.coerceIn(0L, totalMs.coerceAtLeast(2L) - 1L).toFloat()
    val end = initialEndMs.coerceIn(start.toLong() + 1L, totalMs.coerceAtLeast(2L)).toFloat()
    var range by remember { mutableStateOf(start..end) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(
                    text = "${formatDuration(range.start.toLong())} – " +
                        formatDuration(range.endInclusive.toLong()),
                    style = MaterialTheme.typography.bodyMedium,
                )
                RangeSlider(
                    value = range,
                    onValueChange = { range = it },
                    valueRange = 0f..total,
                )
                Text(
                    text = "El fondo cubre todo el lienzo y queda debajo del vídeo y de las capas.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Entra con Ken Burns automático; el zoom se ajusta en la fila del fondo.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(range.start.toLong(), range.endInclusive.toLong())
                },
                enabled = range.endInclusive > range.start,
            ) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun VideoWindowControls(
    window: VideoWindow,
    onSelectAspect: (VideoWindowAspect) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Vídeo", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(8.dp))
        FilterChip(
            selected = window.aspect == VideoWindowAspect.ORIGINAL,
            onClick = { onSelectAspect(VideoWindowAspect.ORIGINAL) },
            label = { Text("Original") },
        )
        Spacer(Modifier.width(4.dp))
        FilterChip(
            selected = window.aspect == VideoWindowAspect.CUADRADO,
            onClick = { onSelectAspect(VideoWindowAspect.CUADRADO) },
            label = { Text("1:1") },
        )
        Spacer(Modifier.width(4.dp))
        FilterChip(
            selected = window.aspect == VideoWindowAspect.VERTICAL,
            onClick = { onSelectAspect(VideoWindowAspect.VERTICAL) },
            label = { Text("9:16") },
        )
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = onReset) { Text("Centrar") }
    }
}

@Composable
private fun ClipRow(clip: VideoClip, viewModel: EditorViewModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Clip · ${formatDuration(clip.effectiveDurationMs)}",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
            )
            IconButton(onClick = { viewModel.removeClip(clip.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar clip")
            }
        }
        RangeSlider(
            value = clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat(),
            onValueChange = { range ->
                viewModel.updateTrim(clip.id, range.start.toLong(), range.endInclusive.toLong())
            },
            valueRange = 0f..clip.sourceDurationMs.toFloat().coerceAtLeast(1f),
        )
        SpeedChips(
            selected = clip.playbackSpeed,
            onSelect = { viewModel.setClipSpeed(clip.id, it) },
            modifier = Modifier.padding(top = 2.dp),
        )
        FilterChips(
            selected = clip.colorFilter,
            onSelect = { viewModel.setClipColorFilter(clip.id, it) },
            modifier = Modifier.padding(top = 2.dp),
        )
        ShakeChips(
            selected = clip.shake,
            onSelect = { viewModel.setClipShake(clip.id, it) },
            modifier = Modifier.padding(top = 2.dp),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 2.dp),
        ) {
            Text(
                text = "Lente ancho",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = clip.wideLens == WideLensMode.GRUPO,
                onClick = {
                    viewModel.setClipWideLens(
                        clip.id,
                        if (clip.wideLens == WideLensMode.GRUPO) {
                            WideLensMode.NORMAL
                        } else {
                            WideLensMode.GRUPO
                        },
                    )
                },
                label = {
                    Text(
                        if (clip.wideLens == WideLensMode.GRUPO) "Grupo" else "Normal",
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            )
        }
    }
}

@Composable
private fun SpeedChips(
    selected: Float,
    onSelect: (Float) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CLIP_SPEEDS.forEach { speed ->
            FilterChip(
                selected = speed == selected,
                onClick = { onSelect(speed) },
                enabled = enabled,
                label = { Text(formatSpeed(speed), style = MaterialTheme.typography.labelMedium) },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

private fun KenBurnsMode.label(): String = when (this) {
    KenBurnsMode.NINGUNO -> "Sin zoom"
    KenBurnsMode.ACERCAR -> "Zoom in"
    KenBurnsMode.ALEJAR -> "Zoom out"
    KenBurnsMode.AUTOMATICO -> "Ken Burns auto"
    KenBurnsMode.PANEO -> "KB Paneo"
    KenBurnsMode.DIAGONAL -> "KB Diagonal"
    KenBurnsMode.PULSO -> "Pulso"
    KenBurnsMode.FLOTAR -> "Flotar"
    KenBurnsMode.VAIVEN -> "Vaivén"
    KenBurnsMode.TEMBLOR -> "Temblor"
}

@Composable
private fun KenBurnsChips(
    selected: KenBurnsMode,
    onSelect: (KenBurnsMode) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Animar", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.width(8.dp))
        KenBurnsMode.entries.forEach { mode ->
            FilterChip(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                enabled = enabled,
                label = { Text(mode.label(), style = MaterialTheme.typography.labelMedium) },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

/**
 * Dibuja una imagen de fondo con su efecto Ken Burns o animación ya resuelto en [timeMs].
 *
 * La imagen se dibuja como hasta ahora (recorte *cover* para llenar el lienzo) y
 * el zoom, rotación y desplazamiento se aplican sobre esa capa. Como el
 * desplazamiento se calcula con el margen que deja el propio zoom, la imagen
 * siempre cubre el lienzo y se ve lo mismo que en el MP4 exportado.
 */
@Composable
private fun KenBurnsBackground(
    bitmap: Bitmap,
    background: BackgroundLayer?,
    backgrounds: List<BackgroundLayer>,
    timeMs: Long,
) {
    val kenBurns = background?.let {
        KenBurnsMath.transformAt(
            mode = it.kenBurns,
            index = KenBurnsMath.indexOf(backgrounds, it.id),
            startMs = it.startMs,
            endMs = it.endMs,
            timeMs = timeMs,
            speed = it.kenBurnsSpeed,
        )
    } ?: KenBurnsMath.SIN_EFECTO
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Fondo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = kenBurns.scale
                scaleY = kenBurns.scale
                rotationZ = kenBurns.rotationDeg
                translationX = kenBurns.offsetX * size.width.toFloat()
                translationY = kenBurns.offsetY * size.height.toFloat()
            },
    )
}

private fun PngAnimationPreset.label(): String = when (this) {
    PngAnimationPreset.NINGUNO -> "Sin animación"
    PngAnimationPreset.KEN_BURNS_ACERCAR -> "KB Acercar"
    PngAnimationPreset.KEN_BURNS_ALEJAR -> "KB Alejar"
    PngAnimationPreset.KEN_BURNS_PANEO -> "KB Paneo"
    PngAnimationPreset.KEN_BURNS_DIAGONAL -> "KB Diagonal"
    PngAnimationPreset.PULSO -> "Pulso"
    PngAnimationPreset.FLOTAR -> "Flotar"
    PngAnimationPreset.VAIVEN -> "Vaivén"
    PngAnimationPreset.TEMBLOR -> "Temblor"
}

@Composable
private fun PngAnimationChips(
    selected: PngAnimationPreset,
    onSelect: (PngAnimationPreset) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Animar",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(end = 6.dp),
        )
        PngAnimationPreset.entries.forEach { preset ->
            FilterChip(
                selected = preset == selected,
                onClick = { onSelect(preset) },
                enabled = enabled,
                label = { Text(preset.label(), style = MaterialTheme.typography.labelMedium) },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

private fun AnimationSpeed.label(): String = when (this) {
    AnimationSpeed.NORMAL -> "Normal"
    AnimationSpeed.RAPIDO -> "Rápido"
    AnimationSpeed.TURBO -> "Turbo"
}

@Composable
private fun AnimationSpeedChips(
    selected: AnimationSpeed,
    onSelect: (AnimationSpeed) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Velocidad",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(end = 6.dp),
        )
        AnimationSpeed.entries.forEach { speed ->
            FilterChip(
                selected = speed == selected,
                onClick = { onSelect(speed) },
                enabled = enabled,
                label = { Text(speed.label(), style = MaterialTheme.typography.labelMedium) },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

private fun LayerTransitionPreset.label(): String = when (this) {
    LayerTransitionPreset.NINGUNA -> "Sin transición"
    LayerTransitionPreset.POP -> "Pop elástico"
    LayerTransitionPreset.DESLIZAR -> "Deslizar"
    LayerTransitionPreset.FUNDIDO -> "Fundido"
}

@Composable
private fun LayerTransitionChips(
    selected: LayerTransitionPreset,
    onSelect: (LayerTransitionPreset) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Entrada/Salida",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(end = 6.dp),
        )
        LayerTransitionPreset.entries.forEach { preset ->
            FilterChip(
                selected = preset == selected,
                onClick = { onSelect(preset) },
                enabled = enabled,
                label = { Text(preset.label(), style = MaterialTheme.typography.labelMedium) },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

private fun ShakeIntensity.label(): String = when (this) {
    ShakeIntensity.NINGUNO -> "Sin temblor"
    ShakeIntensity.SUAVE -> "Temblor suave"
    ShakeIntensity.MEDIO -> "Temblor medio"
    ShakeIntensity.FUERTE -> "Temblor fuerte"
}

@Composable
private fun ShakeChips(
    selected: ShakeIntensity,
    onSelect: (ShakeIntensity) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShakeIntensity.entries.forEach { intensity ->
            FilterChip(
                selected = intensity == selected,
                onClick = { onSelect(intensity) },
                enabled = enabled,
                label = { Text(intensity.label(), style = MaterialTheme.typography.labelMedium) },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

private fun ColorFilterPreset.label(): String = when (this) {
    ColorFilterPreset.NINGUNO -> "Ninguno"
    ColorFilterPreset.SEPIA -> "Sepia"
    ColorFilterPreset.BLANCO_Y_NEGRO -> "B/N"
    ColorFilterPreset.VINTAGE -> "Vintage"
    ColorFilterPreset.ALTO_CONTRASTE -> "Contraste"
}

@Composable
private fun FilterChips(
    selected: ColorFilterPreset,
    onSelect: (ColorFilterPreset) -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorFilterPreset.entries.forEach { preset ->
            FilterChip(
                selected = preset == selected,
                onClick = { onSelect(preset) },
                enabled = enabled,
                label = { Text(preset.label(), style = MaterialTheme.typography.labelMedium) },
            )
            Spacer(Modifier.width(4.dp))
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun TimelinePreview(
    project: Project,
    motionRecording: Boolean,
    onLayerGesture: (OverlayLayer, Long, Boolean) -> Unit,
    onWindowGesture: (VideoWindow) -> Unit,
    onMotionAutoStop: () -> Unit,
    voiceTakeRestart: Int = 0,
    voiceRecording: Boolean = false,
    voicePaused: Boolean = false,
    monitorScale: Float = 1f,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val videoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            playWhenReady = true
        }
    }
    val musicPlayer = remember {
        ExoPlayer.Builder(context).build().apply { playWhenReady = true }
    }
    // Pista de voz en off: se sincroniza con el vídeo, nunca con su propio reloj.
    val voicePlayer = remember {
        ExoPlayer.Builder(context).build().apply { playWhenReady = false }
    }
    val clipsState = rememberUpdatedState(project.clips)
    val outputDurationState = rememberUpdatedState(project.outputDurationMs)
    val hasClips = project.clips.isNotEmpty()
    var positionMs by remember { mutableStateOf(0L) }
    var selectedLayerId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(project.clips) {
        val items = project.clips.map { clip ->
            MediaItem.Builder()
                .setUri(clip.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs)
                        .build(),
                )
                .build()
        }
        if (items.isEmpty()) {
            // Proyecto solo con PNG: no hay pista de vídeo, la vista previa la
            // anima un contador de tiempo.
            videoPlayer.stop()
            videoPlayer.clearMediaItems()
        } else {
            videoPlayer.setMediaItems(items)
            videoPlayer.prepare()
            videoPlayer.play()
        }
    }

    LaunchedEffect(
        project.music,
        project.musicEnabled,
        project.musicStartMs,
        project.originalAudioMuted,
        project.outputDurationMs,
    ) {
        val totalMs = project.outputDurationMs
        val music = project.music
        if (music == null || !project.musicEnabled || totalMs <= 0L) {
            musicPlayer.stop()
            musicPlayer.clearMediaItems()
        } else {
            val start = project.musicStartMs.coerceIn(
                0L,
                (music.durationMs - 1L).coerceAtLeast(0L),
            )
            val end = (start + totalMs).coerceAtMost(music.durationMs)
            musicPlayer.repeatMode = if (TimelineMath.musicShouldLoop(project)) {
                Player.REPEAT_MODE_ONE
            } else {
                Player.REPEAT_MODE_OFF
            }
            musicPlayer.setMediaItem(
                MediaItem.Builder()
                    .setUri(music.uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(start)
                            .setEndPositionMs(end)
                            .build(),
                    )
                    .build(),
            )
            musicPlayer.prepare()
            musicPlayer.play()
        }
    }

    val recordingNow by rememberUpdatedState(motionRecording)
    val onMotionAutoStopNow by rememberUpdatedState(onMotionAutoStop)
    val voiceTakeRestartNow by rememberUpdatedState(voiceTakeRestart)
    val voiceRecordingNow by rememberUpdatedState(voiceRecording)
    val voicePausedNow by rememberUpdatedState(voicePaused)

    // Volúmenes de la mezcla, con fundidos y ducking. Se recalculan 20 veces por
    // segundo: es lo mismo que hace la exportación con una envolvente, y así la
    // vista previa suena como el MP4. Durante la toma el monitoreo baja al 25 %
    // y la voz grabada se silencia, porque se está reemplazando.
    val duckingState = remember { mutableStateOf<FloatArray?>(null) }
    LaunchedEffect(project.voiceover?.activeUri, project.duckingAmount, project.outputDurationMs) {
        val voice = project.voiceover
        duckingState.value = if (voice == null || project.duckingAmount <= 0f) {
            null
        } else {
            withContext(Dispatchers.IO) { computeDucking(voice, project) }
        }
    }
    LaunchedEffect(
        project.originalAudioMuted,
        project.originalVolume,
        project.musicVolume,
        project.musicFadeInMs,
        project.musicFadeOutMs,
        project.voiceover?.volume,
        project.voiceover?.fadeInMs,
        project.voiceover?.fadeOutMs,
        monitorScale,
        duckingState.value,
    ) {
        val totalMs = project.outputDurationMs
        while (true) {
            val position = positionMs
            videoPlayer.volume = if (project.originalAudioMuted) {
                0f
            } else {
                project.originalVolume * monitorScale
            }
            val musicGain = AudioMixMath.trackGain(
                positionMs = position,
                lengthMs = totalMs,
                fadeInMs = project.musicFadeInMs,
                fadeOutMs = project.musicFadeOutMs,
                ducking = duckingState.value,
            ) * project.musicVolume * monitorScale
            musicPlayer.volume = musicGain.coerceIn(0f, 1f)
            val voice = project.voiceover
            voicePlayer.volume = if (voice == null || monitorScale < 1f) {
                0f
            } else {
                val plan = VoiceoverMath.plan(voice, totalMs)
                val local = (position - plan.padMs).coerceIn(0L, plan.takeMs)
                AudioMixMath.fadeGain(local, plan.takeMs, voice.fadeInMs, voice.fadeOutMs) *
                    voice.volume
            }
            delay(50L)
        }
    }

    LaunchedEffect(project.voiceover?.activeUri) {
        val voice = project.voiceover
        if (voice == null) {
            voicePlayer.stop()
            voicePlayer.clearMediaItems()
        } else {
            voicePlayer.setMediaItem(MediaItem.fromUri(voice.activeUri))
            voicePlayer.prepare()
        }
    }

    // Volver al principio al empezar una toma: la voz queda alineada con el
    // vídeo sin que el usuario tenga que rebobinar a mano y arranca de inmediato.
    LaunchedEffect(voiceTakeRestart) {
        if (voiceTakeRestart > 0) {
            videoPlayer.seekTo(0L)
            musicPlayer.seekTo(0L)
            voicePlayer.pause()
            videoPlayer.play()
            if (project.music != null && project.musicEnabled) {
                musicPlayer.play()
            }
        }
    }

    // Sincronización de pausa y reanudación durante la toma de voz:
    LaunchedEffect(voiceRecording, voicePaused) {
        if (voiceRecording) {
            if (voicePaused) {
                videoPlayer.pause()
                musicPlayer.pause()
            } else {
                videoPlayer.play()
                if (project.music != null && project.musicEnabled) {
                    musicPlayer.play()
                }
            }
        }
    }

    val voiceSyncState = rememberUpdatedState(project.voiceover)
    val monitorState = rememberUpdatedState(monitorScale)
    LaunchedEffect(videoPlayer, voicePlayer) {
        while (true) {
            withFrameNanos { }
            val voice = voiceSyncState.value
            val target = voice?.let { VoiceoverMath.filePositionMs(positionMs, it) }
            when {
                target == null || monitorState.value < 1f || !videoPlayer.isPlaying -> {
                    if (voicePlayer.isPlaying) voicePlayer.pause()
                }

                !voicePlayer.isPlaying -> {
                    voicePlayer.seekTo(target)
                    voicePlayer.play()
                }

                kotlin.math.abs(voicePlayer.currentPosition - target) > 150L -> {
                    voicePlayer.seekTo(target)
                }
            }
        }
    }

    LaunchedEffect(videoPlayer) {
        var previousPositionMs = 0L
        var reachedEnd = false
        var lastSpeed = 1f
        var lastEffects: List<Effect> = emptyList()
        // Reloj de la vista previa cuando no hay clips: un proyecto solo con
        // PNG se reproduce igual, en bucle, sobre la duración fijada.
        var stillPositionMs = 0L
        var lastFrameNanos = 0L
        var wasRecording = false
        var lastVoiceRestart = voiceTakeRestartNow
        while (true) {
            if (clipsState.value.isEmpty()) {
                val nanos = withFrameNanos { it }
                val total = outputDurationState.value
                if (recordingNow && !wasRecording) {
                    stillPositionMs = 0L
                    previousPositionMs = 0L
                    reachedEnd = false
                }
                if (voiceTakeRestartNow != lastVoiceRestart) {
                    lastVoiceRestart = voiceTakeRestartNow
                    stillPositionMs = 0L
                    previousPositionMs = 0L
                    reachedEnd = false
                }
                wasRecording = recordingNow
                val isStillPaused = voiceRecordingNow && voicePausedNow
                if (lastFrameNanos != 0L && total > 0L && !isStillPaused) {
                    val next = (stillPositionMs + (nanos - lastFrameNanos) / 1_000_000L) % total
                    if (recordingNow) {
                        if (next >= total - 100L) reachedEnd = true
                        if (reachedEnd && next < previousPositionMs) {
                            reachedEnd = false
                            onMotionAutoStopNow()
                        }
                    } else {
                        reachedEnd = false
                    }
                    stillPositionMs = next
                }
                lastFrameNanos = nanos
                previousPositionMs = stillPositionMs
                positionMs = stillPositionMs
                continue
            }
            lastVoiceRestart = voiceTakeRestartNow
            wasRecording = recordingNow
            lastFrameNanos = 0L
            stillPositionMs = 0L
            // Sincronizado con el fotograma mientras hay reproducción; en pausa
            // basta un muestreo lento.
            if (videoPlayer.isPlaying) {
                withFrameNanos { }
            } else {
                delay(100L)
            }
            val clips = clipsState.value
            val index = videoPlayer.currentMediaItemIndex
            val clip = clips.getOrNull(index)
            val speed = clip?.playbackSpeed?.coerceAtLeast(0.01f) ?: 1f
            // Cámara lenta/rápida en la vista previa: el clip local avanza a
            // `velocidad` mientras el timeline avanza en tiempo real.
            if (speed != lastSpeed) {
                lastSpeed = speed
                videoPlayer.playbackParameters = PlaybackParameters(speed, speed)
            }
            val currentEffects: List<Effect> = clip?.let {
                listOfNotNull(
                    it.colorFilter.media3Effect(),
                    it.wideLens.media3Transformation(),
                    it.shake.media3Transformation(),
                )
            }.orEmpty()
            if (currentEffects != lastEffects) {
                lastEffects = currentEffects
                videoPlayer.setVideoEffects(currentEffects)
            }
            val base = if (index in clips.indices) {
                clips.take(index).sumOf { it.effectiveDurationMs }
            } else {
                0L
            }
            val total = clips.sumOf { it.effectiveDurationMs }
            val next = base + (videoPlayer.currentPosition / speed).toLong()
            if (recordingNow) {
                // Solo se considera "pasada terminada" después de haber visto el
                // final, para no confundir el seek inicial a 0 con el reinicio
                // del bucle.
                if (total > 0L && next >= total - 100L) reachedEnd = true
                if (reachedEnd && next < previousPositionMs) {
                    reachedEnd = false
                    onMotionAutoStopNow()
                }
            } else {
                reachedEnd = false
            }
            previousPositionMs = next
            positionMs = next
        }
    }

    LaunchedEffect(motionRecording) {
        if (motionRecording) videoPlayer.seekTo(0L)
    }

    DisposableEffect(Unit) {
        onDispose {
            videoPlayer.release()
            musicPlayer.release()
            voicePlayer.release()
        }
    }

    // El lienzo de la vista previa debe tener la misma relación de aspecto que
    // el fotograma que exporta Media3 (el del primer clip). Si no, las capas se
    // ven desplazadas al exportar porque la exportación no recorta el vídeo.
    val firstClipUri = project.clips.firstOrNull()?.uri
    var frameSize by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(firstClipUri) {
        frameSize = withContext(Dispatchers.IO) {
            FrameGeometry.frameSize(context, project)
        }
    }

    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val density = LocalDensity.current
        val availableWidth = with(density) { maxWidth.toPx() }
        val availableHeight = with(density) { maxHeight.toPx() }
        val (containerWidth, containerHeight) = frameSize?.let { (width, height) ->
            FrameGeometry.fit(
                frameWidth = width.toFloat(),
                frameHeight = height.toFloat(),
                maxWidth = availableWidth,
                maxHeight = availableHeight,
            )
        } ?: (availableWidth to availableHeight)

        val visibleRawLayers = project.layers
            .filter { LayerTiming.isVisibleAt(it, positionMs) }
            .sortedBy { it.zIndex }
        val resolvedLayers = visibleRawLayers
            .map { it.resolvedAt(positionMs) }
        val keyframeResolvedLayers = visibleRawLayers
            .map { it.resolvedKeyframesAt(positionMs) }
        val videoWindow = project.videoWindow
        val originalAspect = frameSize?.let {
            it.first.toFloat() / it.second.toFloat().coerceAtLeast(1f)
        } ?: (9f / 16f)
        val windowAspect = VideoWindowMath.aspectRatio(videoWindow.aspect, originalAspect)
        val (windowWidth, windowHeight) = VideoWindowMath.windowSize(
            frameWidth = containerWidth,
            frameHeight = containerHeight,
            aspect = windowAspect,
            scale = videoWindow.scale,
        )
        val activeBackground = VideoWindowMath.backgroundAt(project.backgrounds, positionMs)
        val backgroundBitmap by produceState<Bitmap?>(null, activeBackground?.uri) {
            value = withContext(Dispatchers.IO) {
                activeBackground?.uri?.let { LayerBitmaps.decodePng(context, it) }
            }
        }
        val currentLayers by rememberUpdatedState(resolvedLayers)
        val currentRawLayers by rememberUpdatedState(keyframeResolvedLayers)
        val currentWindow by rememberUpdatedState(videoWindow)
        val currentPositionMs by rememberUpdatedState(positionMs)
        val currentContainerWidth by rememberUpdatedState(containerWidth)
        val currentContainerHeight by rememberUpdatedState(containerHeight)
        val currentWindowWidth by rememberUpdatedState(windowWidth)
        val currentWindowHeight by rememberUpdatedState(windowHeight)
        val currentOnGesture by rememberUpdatedState(onLayerGesture)
        val currentOnWindowGesture by rememberUpdatedState(onWindowGesture)
        val motionNow by rememberUpdatedState(motionRecording)
        val currentHasClips by rememberUpdatedState(hasClips)
        var windowSelected by remember { mutableStateOf(false) }
        // Tamaño medido de cada capa, en píxeles y sin escala, para el hit-test.
        val measuredSizes = remember { mutableMapOf<String, IntSize>() }

        Box(
            modifier = Modifier
                .size(
                    width = with(density) { containerWidth.toDp() },
                    height = with(density) { containerHeight.toDp() },
                )
                .clipToBounds(),
        ) {
            // El fondo va debajo de todo y se recorta para llenar el lienzo,
            // igual que el PNG pre-renderizado de la exportación. El Ken Burns se
            // evalúa en el instante de reproducción, así que se ve igual que en el MP4.
            val currentBackground = backgroundBitmap
            if (currentBackground != null) {
                KenBurnsBackground(
                    bitmap = currentBackground,
                    background = activeBackground,
                    backgrounds = project.backgrounds,
                    timeMs = positionMs,
                )
            }

            // Ventana de vídeo: tamaño según la forma y la escala, posición
            // normalizada y giro. El PlayerView recorta con ZOOM (cover), que es
            // lo mismo que hace `Crop` en la exportación. Sin clips no hay
            // ventana: el lienzo de imágenes ocupa todo el fotograma.
            if (hasClips) Box(
                modifier = Modifier
                    .size(
                        width = with(density) { windowWidth.toDp() },
                        height = with(density) { windowHeight.toDp() },
                    )
                    .graphicsLayer {
                        translationX = containerWidth * videoWindow.x - size.width / 2f
                        translationY = containerHeight * videoWindow.y - size.height / 2f
                        rotationZ = videoWindow.rotationDeg
                    }
                    .clipToBounds()
                    .then(
                        if (windowSelected || !videoWindow.isDefault || project.backgrounds.isNotEmpty()) {
                            Modifier.border(2.dp, Color.Cyan)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = videoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // Una sola superficie de gestos sobre todo el lienzo: así el
                    // pellizco funciona aunque un dedo caiga fuera de la capa.
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()

                                val layers = currentLayers
                                val targets = layers.mapNotNull { resolved ->
                                    measuredSizes[resolved.id]?.let { size ->
                                        LayerHitTarget(
                                            layer = resolved,
                                            widthPx = size.width.toFloat(),
                                            heightPx = size.height.toFloat(),
                                        )
                                    }
                                }
                                val hit = hitTestLayers(
                                    targets = targets,
                                    pointX = down.position.x,
                                    pointY = down.position.y,
                                    containerWidth = currentContainerWidth,
                                    containerHeight = currentContainerHeight,
                                )
                                // La ventana de vídeo recibe el gesto solo si el
                                // toque no cae en una capa visible.
                                val window = currentWindow
                                val windowHit = currentHasClips && !motionNow &&
                                    VideoWindowMath.hitTest(
                                        centerX = currentContainerWidth * window.x,
                                        centerY = currentContainerHeight * window.y,
                                        halfWidth = currentWindowWidth / 2f,
                                        halfHeight = currentWindowHeight / 2f,
                                        rotationDeg = window.rotationDeg,
                                        pointX = down.position.x,
                                        pointY = down.position.y,
                                    )
                                // Si el toque no cae en ninguna capa se mantiene la
                                // selección, para poder pellizcar fuera de ella. La
                                // ventana tiene prioridad sobre esa selección.
                                val targetLayer = hit
                                    ?: if (!windowHit) {
                                        selectedLayerId?.let { id ->
                                            layers.firstOrNull { it.id == id }
                                        }
                                    } else {
                                        null
                                    }

                                if (targetLayer == null && windowHit) {
                                    selectedLayerId = null
                                    windowSelected = true

                                    var working = window
                                    var moved = false
                                    var emitted = false
                                    var lastPointerCount = 0
                                    var lastPosition = down.position
                                    var lastDistance = 0f
                                    var lastAngle = 0f

                                    do {
                                        val event = awaitPointerEvent()
                                        val changes = event.changes.filter { it.pressed }

                                        if (changes.size != lastPointerCount) {
                                            lastPointerCount = changes.size
                                            lastPosition = changes.firstOrNull()?.position
                                                ?: down.position
                                            lastDistance = 0f
                                            lastAngle = 0f
                                        }

                                        when {
                                            changes.size >= 2 -> {
                                                val p1 = changes[0].position
                                                val p2 = changes[1].position
                                                val distance = (p1 - p2).getDistance()
                                                val angle = atan2(p2.y - p1.y, p2.x - p1.x)
                                                if (lastDistance > 0f) {
                                                    working = working.copy(
                                                        scale = (
                                                            working.scale *
                                                                (distance / lastDistance)
                                                            ).coerceIn(
                                                            VideoWindowMath.MIN_SCALE,
                                                            VideoWindowMath.MAX_SCALE,
                                                        ),
                                                        rotationDeg = working.rotationDeg +
                                                            Math.toDegrees(
                                                                (angle - lastAngle).toDouble(),
                                                            ).toFloat(),
                                                    )
                                                    emitted = true
                                                    currentOnWindowGesture(working)
                                                }
                                                lastDistance = distance
                                                lastAngle = angle
                                            }

                                            changes.size == 1 -> {
                                                val change = changes.first()
                                                if (!moved &&
                                                    (change.position - down.position)
                                                        .getDistance() >
                                                    viewConfiguration.touchSlop
                                                ) {
                                                    moved = true
                                                }
                                                if (moved) {
                                                    val delta = change.position - lastPosition
                                                    lastPosition = change.position
                                                    working = working.copy(
                                                        x = (
                                                            working.x +
                                                                delta.x / currentContainerWidth
                                                            ).coerceIn(0f, 1f),
                                                        y = (
                                                            working.y +
                                                                delta.y / currentContainerHeight
                                                            ).coerceIn(0f, 1f),
                                                    )
                                                    emitted = true
                                                    currentOnWindowGesture(working)
                                                }
                                            }
                                        }

                                        changes.forEach { it.consume() }
                                    } while (event.changes.any { it.pressed })

                                    // Última muestra, para no perder el punto final.
                                    if (emitted) currentOnWindowGesture(working)
                                    continue
                                }

                                if (targetLayer == null) {
                                    selectedLayerId = null
                                    windowSelected = false
                                    continue
                                }

                                windowSelected = false
                                selectedLayerId = targetLayer.id

                                var working: OverlayLayer? = null
                                var moved = false
                                var emitted = false
                                var lastPointerCount = 0
                                var lastPosition = down.position
                                var lastDistance = 0f
                                var lastAngle = 0f

                                do {
                                    val event = awaitPointerEvent()
                                    val changes = event.changes.filter { it.pressed }

                                    if (changes.size != lastPointerCount) {
                                        lastPointerCount = changes.size
                                        lastPosition = changes.firstOrNull()?.position ?: down.position
                                        lastDistance = 0f
                                        lastAngle = 0f
                                    }

                                    when {
                                        changes.size >= 2 -> {
                                            val p1 = changes[0].position
                                            val p2 = changes[1].position
                                            val distance = (p1 - p2).getDistance()
                                            val angle = atan2(p2.y - p1.y, p2.x - p1.x)
                                            if (lastDistance > 0f) {
                                                val base = working
                                                    ?: currentRawLayers.firstOrNull {
                                                        it.id == targetLayer.id
                                                    }
                                                    ?: targetLayer
                                                val next = base.copy(
                                                    scale = (base.scale * (distance / lastDistance))
                                                        .coerceIn(0.2f, 4f),
                                                    rotationDeg = base.rotationDeg +
                                                        Math.toDegrees(
                                                            (angle - lastAngle).toDouble(),
                                                        ).toFloat(),
                                                )
                                                working = next
                                                moved = true
                                                currentOnGesture(next, currentPositionMs, !emitted)
                                                emitted = true
                                            }
                                            lastDistance = distance
                                            lastAngle = angle
                                        }

                                        changes.size == 1 -> {
                                            val change = changes.first()
                                            if (!moved &&
                                                (change.position - down.position).getDistance() >
                                                viewConfiguration.touchSlop
                                            ) {
                                                moved = true
                                            }
                                            if (moved) {
                                                val delta = change.position - lastPosition
                                                lastPosition = change.position
                                                val base = working
                                                    ?: currentRawLayers.firstOrNull {
                                                        it.id == targetLayer.id
                                                    }
                                                    ?: targetLayer
                                                val next = base.copy(
                                                    x = (base.x + delta.x / currentContainerWidth)
                                                        .coerceIn(0f, 1f),
                                                    y = (base.y + delta.y / currentContainerHeight)
                                                        .coerceIn(0f, 1f),
                                                )
                                                working = next
                                                currentOnGesture(next, currentPositionMs, !emitted)
                                                emitted = true
                                            }
                                        }
                                    }

                                    changes.forEach { it.consume() }
                                } while (event.changes.any { it.pressed })

                                // Última muestra sin decimación, para no perder el
                                // punto donde el dedo terminó el gesto.
                                working?.let { currentOnGesture(it, currentPositionMs, true) }
                            }
                        }
                    },
            ) {
                resolvedLayers.forEach { layer ->
                    LayerBox(
                        layer = layer,
                        containerWidth = containerWidth,
                        containerHeight = containerHeight,
                        isSelected = layer.id == selectedLayerId,
                        timeMs = positionMs,
                        layerAlpha = layer.resolvedAlphaAt(positionMs),
                        onMeasured = { measuredSizes[layer.id] = it },
                    )
                }
            }

            project.captionAt(positionMs)?.let { caption ->
                CaptionView(
                    caption = caption,
                    style = project.captionStyle.bounded(),
                    containerWidth = containerWidth,
                    containerHeight = containerHeight,
                )
            }

            if (motionRecording) {
                Surface(
                    color = Color.Red.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "REC movimiento",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

/** Envolvente de ducking de la vista previa, calculada con la toma de voz. */
private fun computeDucking(voice: VoiceoverTrack, project: Project): FloatArray? {
    val path = Uri.parse(voice.activeUri).path ?: return null
    val audio = WavFile.read(File(path)) ?: return null
    val plan = VoiceoverMath.plan(voice, project.outputDurationMs)
    val peaks = AudioMixMath.timelinePeaks(
        samples = audio.samples,
        sampleRate = audio.sampleRate,
        padMs = plan.padMs,
        skipMs = plan.skipMs,
        projectMs = project.outputDurationMs,
    )
    return AudioMixMath.duckingEnvelope(peaks, project.duckingAmount)
}

@Composable
private fun LayerBox(
    layer: OverlayLayer,
    containerWidth: Float,
    containerHeight: Float,
    isSelected: Boolean,
    timeMs: Long,
    layerAlpha: Float = 1f,
    onMeasured: (IntSize) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val bitmap = remember(layer.kind, layer.uri) {
        if (layer.kind == LayerKind.PNG) {
            layer.uri?.let { LayerBitmaps.decodePng(context, it) }
        } else {
            null
        }
    }
    // GIF animado: se rasteriza fuera del hilo principal y se dibuja el
    // fotograma que corresponde al instante pedido, igual que en la exportación.
    val gif by produceState<GifAnimation?>(null, layer.kind, layer.uri) {
        value = if (layer.kind == LayerKind.GIF) {
            withContext(Dispatchers.IO) {
                layer.uri?.let { GifAnimation.load(context, it) }
            }
        } else {
            null
        }
    }
    val gifFrame = gif?.bitmapAt(timeMs)

    // El tamaño base se expresa como fracción del ancho del lienzo y la
    // exportación usa la misma fracción sobre el ancho del vídeo. La escala
    // resuelta de la animación se aplica luego con graphicsLayer.
    val basePngWidthPx = containerWidth * LayerBitmaps.BASE_PNG_WIDTH_FRACTION
    val baseTextSizePx = minOf(containerWidth, containerHeight) *
        LayerBitmaps.BASE_TEXT_SIZE_FRACTION *
        (layer.fontSizeSp / LayerBitmaps.BASE_TEXT_SIZE_SP)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .defaultMinSize(48.dp, 48.dp)
            .onGloballyPositioned { onMeasured(it.size) }
            .graphicsLayer {
                translationX = containerWidth * layer.x - size.width / 2f
                translationY = containerHeight * layer.y - size.height / 2f
                scaleX = layer.scale
                scaleY = layer.scale
                rotationZ = layer.rotationDeg
                alpha = layerAlpha
            }
            .then(
                if (isSelected) Modifier.border(2.dp, Color.Cyan, RoundedCornerShape(4.dp))
                else Modifier
            ),
    ) {
        when {
            layer.kind == LayerKind.TEXT -> Text(
                text = layer.text,
                color = Color(layer.colorArgb),
                fontFamily = rememberGoogleFontFamily(layer.fontName),
                fontSize = with(density) { baseTextSizePx.toSp() },
            )

            bitmap != null -> {
                val width = with(density) { basePngWidthPx.toDp() }
                val height = with(density) {
                    (basePngWidthPx * bitmap.height / bitmap.width.coerceAtLeast(1)).toDp()
                }
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = layer.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width, height),
                )
            }

            gifFrame != null -> {
                val width = with(density) { basePngWidthPx.toDp() }
                val height = with(density) {
                    (basePngWidthPx * gifFrame.height / gifFrame.width.coerceAtLeast(1)).toDp()
                }
                Image(
                    bitmap = gifFrame.asImageBitmap(),
                    contentDescription = layer.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width, height),
                )
            }

            else -> {
                val size = with(density) { basePngWidthPx.toDp() }
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, Color.White),
                    modifier = Modifier.size(size),
                ) {
                    Text(text = "PNG", color = Color.White, modifier = Modifier.padding(4.dp))
                }
            }
        }
    }
}

@Composable
private fun StickerPickerDialog(
    onDismiss: () -> Unit,
    onPickAsset: (String) -> Unit,
    onPickKeyboardImage: (Uri) -> Unit,
    onPickKeyboardEmoji: (String) -> Unit,
) {
    val context = LocalContext.current
    val textColorArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val hintColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    var keyboardText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stickers (${BUILT_IN_STICKER_ITEMS.size})") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Del teclado (stickers, Emoji Kitchen, GIFs o emojis)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        tonalElevation = 2.dp,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.weight(1f),
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                object : EditText(ctx) {
                                    override fun onCreateInputConnection(
                                        outAttrs: EditorInfo,
                                    ): InputConnection? {
                                        val ic = super.onCreateInputConnection(outAttrs) ?: return null
                                        EditorInfoCompat.setContentMimeTypes(
                                            outAttrs,
                                            arrayOf("image/*"),
                                        )
                                        return InputConnectionCompat.createWrapper(this, ic, outAttrs)
                                    }
                                }.apply {
                                    hint = "Toca y elige un sticker o emoji"
                                    setTextColor(textColorArgb)
                                    setHintTextColor(hintColorArgb)
                                    background = null
                                    setPadding(24, 18, 24, 18)
                                    isSingleLine = true
                                    addTextChangedListener(object : TextWatcher {
                                        override fun beforeTextChanged(
                                            s: CharSequence?,
                                            start: Int,
                                            count: Int,
                                            after: Int,
                                        ) = Unit

                                        override fun onTextChanged(
                                            s: CharSequence?,
                                            start: Int,
                                            before: Int,
                                            count: Int,
                                        ) {
                                            keyboardText = s?.toString().orEmpty()
                                        }

                                        override fun afterTextChanged(s: Editable?) = Unit
                                    })
                                    ViewCompat.setOnReceiveContentListener(
                                        this,
                                        arrayOf("image/*"),
                                    ) { _, payload ->
                                        val pair = payload.partition { it.uri != null }
                                        val uriContent = pair.first
                                        val remaining = pair.second
                                        if (uriContent != null && uriContent.clip.itemCount > 0) {
                                            val uri = uriContent.clip.getItemAt(0).uri
                                            if (uri != null) {
                                                onPickKeyboardImage(uri)
                                            }
                                        }
                                        remaining
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (keyboardText.isNotBlank()) {
                        Button(
                            onClick = { onPickKeyboardEmoji(keyboardText.trim()) },
                        ) {
                            Text("Usar")
                        }
                    }
                }

                HorizontalDivider()

                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(BUILT_IN_STICKER_ITEMS, key = { it.path }) { item ->
                        val bitmap = remember(item.path) {
                            LayerBitmaps.decodePng(context, stickerAssetUri(item.path))
                        }
                        Column(
                            modifier = Modifier
                                .clickable { onPickAsset(item.path) }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = item.label,
                                    modifier = Modifier.size(48.dp),
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

@Composable
private fun MusicSheet(viewModel: EditorViewModel, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var tracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    fun reload() {
        loading = true
        viewModel.loadMusic {
            tracks = it
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = "Música del dispositivo",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { reload() }) { Text("Actualizar") }
                }
            }

            when {
                loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                tracks.isEmpty() -> item {
                    Text(
                        text = "No se encontró música en el dispositivo. Descarga una " +
                            "pista de las fuentes de abajo y toca Actualizar.",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                else -> items(tracks, key = { it.id }) { track ->
                    ListItem(
                        headlineContent = { Text(track.title, maxLines = 1) },
                        supportingContent = { Text(track.artist, maxLines = 1) },
                        trailingContent = { Text(formatDuration(track.durationMs)) },
                        modifier = Modifier.clickable {
                            viewModel.setMusic(track)
                            onDismiss()
                        },
                    )
                    HorizontalDivider()
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Música gratis para descargar",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Text(
                    text = "Se abre en el navegador. Descarga el archivo y toca " +
                        "Actualizar para que aparezca en la lista de arriba.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            items(FREE_MUSIC_SOURCES) { source ->
                ListItem(
                    headlineContent = { Text(source.name) },
                    supportingContent = { Text(source.note) },
                    modifier = Modifier.clickable { openUrl(context, source.url) },
                )
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** Fuente de música descargable: la app no empaqueta ninguna pista. */
private data class MusicSource(val name: String, val note: String, val url: String)

private val FREE_MUSIC_SOURCES = listOf(
    MusicSource(
        name = "YouTube Audio Library",
        note = "Gratis para vídeos de YouTube; revisa la licencia de cada pista",
        url = "https://studio.youtube.com/channel/UC/music",
    ),
    MusicSource(
        name = "Pixabay Music",
        note = "Uso libre, sin crédito",
        url = "https://pixabay.com/music/",
    ),
    MusicSource(
        name = "Free Music Archive",
        note = "Filtra por licencia Creative Commons",
        url = "https://freemusicarchive.org/",
    ),
    MusicSource(
        name = "ccMixter",
        note = "Creative Commons; algunas pistas piden crédito",
        url = "https://ccmixter.org/",
    ),
    MusicSource(
        name = "Musopen",
        note = "Música clásica y de dominio público",
        url = "https://musopen.org/music/",
    ),
)

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (e: Exception) {
        // Sin navegador disponible: no hay nada que abrir.
    }
}

@Composable
private fun SaveProjectDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar proyecto") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank(),
            ) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun OpenProjectDialog(
    projects: List<SavedProject>,
    onDismiss: () -> Unit,
    onOpen: (SavedProject) -> Unit,
    onDelete: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Abrir proyecto") },
        text = {
            if (projects.isEmpty()) {
                Text("Todavía no hay proyectos guardados.")
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    items(projects, key = { it.id }) { saved ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpen(saved) }
                                .padding(vertical = 4.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(saved.name, maxLines = 1)
                                Text(
                                    text = formatDateTime(saved.updatedAtMs),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            IconButton(onClick = { onDelete(saved.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Eliminar proyecto",
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

@Composable
private fun TextLayerDialog(onDismiss: () -> Unit, onConfirm: (String, String?) -> Unit) {
    var text by remember { mutableStateOf("") }
    var font by remember { mutableStateOf(GOOGLE_FONT_NAMES.first()) }
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir texto") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Texto") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Box {
                    OutlinedButton(onClick = { expanded = true }) {
                        Text(text = font, fontFamily = rememberGoogleFontFamily(font))
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        GOOGLE_FONT_NAMES.forEach { name ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = name,
                                        fontFamily = rememberGoogleFontFamily(name),
                                    )
                                },
                                onClick = {
                                    font = name
                                    expanded = false
                                },
                            )
                        }
                    }
                }
                if (!rememberGoogleFontsAvailable()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Sin conexión o sin Google Play Services: se usará la " +
                            "fuente del sistema.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text, font) },
                enabled = text.isNotBlank(),
            ) {
                Text("Añadir")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun LayerEditDialog(
    layer: OverlayLayer,
    totalMs: Long,
    onDismiss: () -> Unit,
    onConfirm: (OverlayLayer) -> Unit,
) {
    var current by remember { mutableStateOf(layer) }
    val timelineMs = LayerTiming.timelineMs(totalMs)
    val durationMs = LayerTiming.durationMs(current, timelineMs)
    val startMs = LayerTiming.withStart(current, current.startMs, timelineMs).startMs
    val maxDurationMs = (timelineMs - startMs).coerceAtLeast(LayerTiming.MIN_DURATION_MS)
    val maxStartMs = (timelineMs - durationMs).coerceAtLeast(0L)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar capa") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (current.kind == LayerKind.TEXT) {
                    OutlinedTextField(
                        value = current.text,
                        onValueChange = { current = current.copy(text = it) },
                        label = { Text("Texto") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TimeSliderRow(
                    label = "En pantalla",
                    valueMs = durationMs,
                    valueRange = LayerTiming.MIN_DURATION_MS.toFloat()..maxDurationMs.toFloat(),
                    onChange = {
                        current = LayerTiming.withDuration(current, it, timelineMs)
                    },
                )
                TimeSliderRow(
                    label = "Aparece en",
                    valueMs = startMs,
                    valueRange = 0f..maxStartMs.toFloat().coerceAtLeast(1f),
                    enabled = maxStartMs > 0L,
                    onChange = {
                        current = LayerTiming.withStart(current, it, timelineMs)
                    },
                )
                Text(text = "Tamaño", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = current.scale,
                    onValueChange = { current = current.copy(scale = it) },
                    valueRange = 0.2f..3f,
                )
                if (current.kind == LayerKind.TEXT) {
                    Text(text = "Tamaño de letra", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = current.fontSizeSp,
                        onValueChange = { current = current.copy(fontSizeSp = it) },
                        valueRange = 12f..120f,
                    )
                }
                Text(text = "Posición X", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = current.x,
                    onValueChange = { current = current.copy(x = it) },
                    valueRange = 0f..1f,
                )
                Text(text = "Posición Y", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = current.y,
                    onValueChange = { current = current.copy(y = it) },
                    valueRange = 0f..1f,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(current) }) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun ExportPreviewDialog(
    project: Project,
    onConfirmExport: () -> Unit,
    onExportFramePng: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val firstClip = project.clips.firstOrNull()
    val clipUri = firstClip?.uri?.let { Uri.parse(it) }
    val hasClips = project.clips.isNotEmpty()

    val frameBitmap by produceState<Bitmap?>(null, clipUri) {
        value = withContext(Dispatchers.IO) {
            clipUri?.let {
                val startUs = (firstClip?.trimStartMs ?: 0L) * 1000L
                MediaProbe.extractFrame(context, it, startUs)
            }
        }
    }

    // Instante que representa el resumen: el inicio si allí ya hay capas
    // visibles; si no, el centro de la ventana de la capa que aparece primero.
    // Así una capa que entra a los 2 s no deja el resumen aparentemente vacío.
    val previewTimeMs = remember(project.layers) {
        val layers = project.layers
        if (layers.isEmpty() || layers.any { LayerTiming.isVisibleAt(it, 0L) }) {
            0L
        } else {
            val earliest = layers.minByOrNull { it.startMs } ?: return@remember 0L
            val middle = earliest.startMs + (earliest.endMs - earliest.startMs) / 2
            middle.coerceAtLeast(0L)
        }
    }
    val visibleLayers = project.layers.filter { LayerTiming.isVisibleAt(it, previewTimeMs) }

    val activeBackground = VideoWindowMath.backgroundAt(project.backgrounds, previewTimeMs)
        ?: project.backgrounds.firstOrNull()
    val backgroundBitmap by produceState<Bitmap?>(null, activeBackground?.uri) {
        value = withContext(Dispatchers.IO) {
            activeBackground?.uri?.let { LayerBitmaps.decodePng(context, it) }
        }
    }

    val canvasWidthDp = 190.dp
    val canvasHeightDp = 338.dp // 9:16 vertical
    val canvasWidthPx = with(density) { canvasWidthDp.toPx() }
    val canvasHeightPx = with(density) { canvasHeightDp.toPx() }

    val videoWindow = project.videoWindow
    val originalAspect = frameBitmap?.let {
        it.width.toFloat() / it.height.toFloat().coerceAtLeast(1f)
    } ?: (9f / 16f)
    val windowAspect = VideoWindowMath.aspectRatio(videoWindow.aspect, originalAspect)
    val (windowWidthPx, windowHeightPx) = VideoWindowMath.windowSize(
        frameWidth = canvasWidthPx,
        frameHeight = canvasHeightPx,
        aspect = windowAspect,
        scale = videoWindow.scale,
    )
    val windowWidthDp = with(density) { windowWidthPx.toDp() }
    val windowHeightDp = with(density) { windowHeightPx.toDp() }

    val aspectLabel = when (videoWindow.aspect) {
        VideoWindowAspect.ORIGINAL -> "Original"
        VideoWindowAspect.CUADRADO -> "1:1 Cuadrado"
        VideoWindowAspect.VERTICAL -> "9:16 Vertical"
    }
    val filterLabel = firstClip?.colorFilter?.label() ?: "Ninguno"
    val kenBurnsLabel = activeBackground
        ?.takeIf { KenBurnsMath.isActive(it.kenBurns) }
        ?.kenBurns
        ?.label()
    val bgLabel = when {
        project.backgrounds.isEmpty() -> "Negro"
        kenBurnsLabel != null -> "PNG · $kenBurnsLabel"
        else -> "PNG"
    }
    val windowLabel = if (hasClips) aspectLabel else "Solo imágenes"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Vista previa de exportación",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Lienzo 9:16 que simula exactamente la salida final de exportación
                Box(
                    modifier = Modifier
                        .size(canvasWidthDp, canvasHeightDp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val bg = backgroundBitmap
                    if (bg != null) {
                        KenBurnsBackground(
                            bitmap = bg,
                            background = activeBackground,
                            backgrounds = project.backgrounds,
                            timeMs = previewTimeMs,
                        )
                    }

                    // Sin clips no hay fotograma de vídeo: el lienzo lo forman
                    // el fondo y las capas, como en el MP4 de solo imágenes.
                    val frame = frameBitmap
                    if (hasClips && frame != null) {
                        val filter = firstClip?.colorFilter?.composeColorFilter()
                        val wideScale = if (firstClip?.wideLens == WideLensMode.GRUPO) WIDE_LENS_SCALE else 1f

                        Box(
                            modifier = Modifier
                                .size(windowWidthDp, windowHeightDp)
                                .graphicsLayer {
                                    translationX = canvasWidthPx * videoWindow.x - size.width / 2f
                                    translationY = canvasHeightPx * videoWindow.y - size.height / 2f
                                    rotationZ = videoWindow.rotationDeg
                                }
                                .clipToBounds(),
                        ) {
                            Image(
                                bitmap = frame.asImageBitmap(),
                                contentDescription = "Fotograma",
                                contentScale = ContentScale.Crop,
                                colorFilter = filter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = wideScale
                                        scaleY = wideScale
                                    },
                            )
                        }
                    } else if (hasClips) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = Color.White,
                        )
                    }

                    // Capas visibles en el instante del resumen, con el mismo
                    // orden de dibujo y el mismo transform resuelto que la
                    // vista previa de reproducción.
                    visibleLayers
                        .map { it.resolvedAt(previewTimeMs) }
                        .sortedBy { it.zIndex }
                        .forEach { layer ->
                            LayerBox(
                                layer = layer,
                                containerWidth = canvasWidthPx,
                                containerHeight = canvasHeightPx,
                                isSelected = false,
                                timeMs = previewTimeMs,
                                layerAlpha = layer.resolvedAlphaAt(previewTimeMs),
                                onMeasured = {},
                            )
                        }
                }

                Spacer(Modifier.height(12.dp))

                // Resumen de parámetros
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Duración: ${formatDuration(project.outputDurationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "Filtro: $filterLabel",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Ventana: $windowLabel",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            text = "Fondo: $bgLabel",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (project.layers.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Capas en ${formatSeconds(previewTimeMs)}: " +
                                "${visibleLayers.size} de ${project.layers.size}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onExportFramePng(previewTimeMs) }) {
                    Text("Fotograma PNG")
                }
                Button(onClick = onConfirmExport) {
                    Text("Vídeo MP4")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Volver a editar")
            }
        },
    )
}

/**
 * Diálogo de estado de la exportación con un cajón desplegable (estilo ventana
 * de detalle en tiempo real) que muestra paso a paso qué hace el motor de
 * vídeo y permite copiar el registro completo si ocurre un fallo.
 */
@Composable
private fun ExportStatusDialog(
    exporting: Boolean,
    progress: Int,
    error: String?,
    logLines: List<String>,
    onCancel: () -> Unit,
    onDismissError: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var expanded by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val logScrollState = rememberScrollState()

    LaunchedEffect(error) {
        if (error != null) {
            expanded = true
            copied = false
        }
    }

    LaunchedEffect(logLines.size, expanded) {
        if (expanded) {
            logScrollState.scrollTo(logScrollState.maxValue)
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (!exporting && error != null) onDismissError()
        },
        title = {
            Text(if (error != null) "Error al exportar" else "Exportando")
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (error != null) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { progress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("$progress %")
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (expanded) {
                            "Ocultar detalle (${logLines.size})"
                        } else {
                            "Ver detalle (${logLines.size})"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Icon(
                        imageVector = if (expanded) {
                            Icons.Default.KeyboardArrowUp
                        } else {
                            Icons.Default.KeyboardArrowDown
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }

                if (expanded) {
                    Surface(
                        color = Color(0xFF14161A),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 96.dp, max = 220.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(logScrollState)
                                .padding(10.dp),
                        ) {
                            val content = if (logLines.isEmpty()) {
                                "Sin eventos todavía…"
                            } else {
                                logLines.joinToString("\n")
                            }
                            Text(
                                text = content,
                                color = Color(0xFFE2E6ED),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (error != null) {
                Button(
                    onClick = {
                        val payload = buildString {
                            appendLine("Error: $error")
                            appendLine("--- Registro ---")
                            logLines.forEach { appendLine(it) }
                        }
                        clipboard.setText(AnnotatedString(payload))
                        copied = true
                    },
                ) {
                    Text(if (copied) "¡Copiado!" else "Copiar registro")
                }
            }
        },
        dismissButton = {
            if (exporting) {
                TextButton(onClick = onCancel) { Text("Cancelar") }
            } else {
                TextButton(onClick = onDismissError) { Text("Cerrar") }
            }
        },
    )
}
