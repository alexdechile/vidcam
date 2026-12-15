package com.vidcam.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.vidcam.app.model.KenBurnsMode
import com.vidcam.app.model.LayerKind
import com.vidcam.app.model.LayerTransitionPreset
import com.vidcam.app.model.PngAnimationPreset
import com.vidcam.app.model.TARGET_DURATIONS_MS
import com.vidcam.app.model.VoiceDoublerPreset
import com.vidcam.app.ui.BUILT_IN_STICKER_ITEMS
import com.vidcam.app.ui.stickerAssetUri
import com.vidcam.app.util.formatDateTime
import com.vidcam.app.util.formatDuration
import com.vidcam.app.util.formatShortTime
import kotlinx.coroutines.delay
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

private val VidCamDarkScheme = darkColorScheme(
    primary = Color(0xFFFF4D6D),
    secondary = Color(0xFF38BDF8),
    background = Color(0xFF0F1117),
    surface = Color(0xFF171A23),
    surfaceVariant = Color(0xFF222736),
)

fun main() = application {
    val scope = rememberCoroutineScope()
    val state = remember { DesktopEditorState(scope) }

    DisposableEffect(Unit) {
        onDispose { state.dispose() }
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = "VidCam Studio (Linux) — ${state.currentProjectName}",
        state = rememberWindowState(size = DpSize(1280.dp, 820.dp)),
        onPreviewKeyEvent = { event ->
            if (event.type == KeyEventType.KeyDown && event.isCtrlPressed) {
                when (event.key) {
                    Key.Z -> {
                        if (event.isShiftPressed) state.redo() else state.undo()
                        true
                    }
                    Key.V -> {
                        state.pasteClipboardSticker()
                    }
                    Key.S -> {
                        state.saveProject()
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        },
    ) {
        MaterialTheme(colorScheme = VidCamDarkScheme) {
            VidCamDesktopScreen(state)
        }
    }
}

@Composable
private fun VidCamDesktopScreen(state: DesktopEditorState) {
    var showStickerDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showCaptionDialog by remember { mutableStateOf(false) }
    var showProjectsDialog by remember { mutableStateOf(false) }
    var showSchemesDialog by remember { mutableStateOf(false) }
    var showUrlMusicDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }

    // Reloj de reproducción en vivo (30 fps)
    LaunchedEffect(state.playing, state.project.outputDurationMs) {
        if (!state.playing) return@LaunchedEffect
        val total = state.project.outputDurationMs.coerceAtLeast(1_000L)
        while (state.playing) {
            delay(33L)
            val next = state.currentTimeMs + 33L
            state.currentTimeMs = if (next >= total) 0L else next
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopStudioBar(
                state = state,
                onNew = state::newProject,
                onSave = { showSaveDialog = true },
                onProjects = {
                    state.refreshStores()
                    showProjectsDialog = true
                },
                onSchemes = {
                    state.refreshStores()
                    showSchemesDialog = true
                },
                onExportPng = {
                    showExportDialog = true
                    state.exportFramePng()
                },
                onExportMp4 = {
                    showExportDialog = true
                    state.exportVideoMp4()
                },
            )

            HorizontalDivider()

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Panel izquierdo: herramientas y recursos
                LeftToolboxPanel(
                    state = state,
                    onPickBackground = {
                        pickLocalFile("Elegir imagen de fondo")?.let(state::addBackgroundFile)
                    },
                    onOpenStickers = { showStickerDialog = true },
                    onPickImageLayer = {
                        pickLocalFile("Elegir imagen PNG/JPG/GIF")?.let(state::addImageFileAsLayer)
                    },
                    onOpenText = { showTextDialog = true },
                    onPickVideoClip = {
                        pickLocalFile("Importar clip de vídeo")?.let(state::addVideoClipFile)
                    },
                    onPickMusicFile = {
                        pickLocalFile("Importar música (MP3/WAV/M4A)")?.let(state::addMusicFile)
                    },
                    onOpenUrlMusic = { showUrlMusicDialog = true },
                    onOpenCaption = { showCaptionDialog = true },
                )

                // Panel central: lienzo 9:16 interactivo + línea de tiempo
                CenterCanvasPanel(
                    state = state,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )

                // Panel derecho: inspector de capas, fondos, audio y subtítulos
                RightInspectorPanel(
                    state = state,
                    modifier = Modifier.width(340.dp).fillMaxHeight(),
                )
            }

            // Barra de estado inferior
            state.statusMessage?.let { msg ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = state::clearStatus) {
                            Text("OK")
                        }
                    }
                }
            }
        }
    }

    if (showStickerDialog) {
        DesktopStickerDialog(
            onDismiss = { showStickerDialog = false },
            onPickAsset = { path, label ->
                state.addStickerAsset(stickerAssetUri(path), label)
                showStickerDialog = false
            },
            onPasteClipboard = {
                if (state.pasteClipboardSticker()) {
                    showStickerDialog = false
                }
            },
        )
    }

    if (showTextDialog) {
        SimpleTextInputDialog(
            title = "Nueva capa de texto",
            label = "Texto o emoji",
            placeholder = "Ej: ¡OFERTA HOY! 🔥",
            onDismiss = { showTextDialog = false },
            onConfirm = {
                state.addTextLayer(it)
                showTextDialog = false
            },
        )
    }

    if (showCaptionDialog) {
        SimpleTextInputDialog(
            title = "Nuevo subtítulo",
            label = "Texto del subtítulo (3 s desde el cursor)",
            placeholder = "Escribe el subtítulo aquí…",
            onDismiss = { showCaptionDialog = false },
            onConfirm = {
                state.addCaption(it)
                showCaptionDialog = false
            },
        )
    }

    if (showUrlMusicDialog) {
        SimpleTextInputDialog(
            title = "Importar audio desde URL (yt-dlp)",
            label = "Enlace (YouTube, SoundCloud, etc.)",
            placeholder = "https://www.youtube.com/watch?v=...",
            onDismiss = { showUrlMusicDialog = false },
            onConfirm = {
                state.importMusicFromUrl(it)
                showUrlMusicDialog = false
            },
        )
    }

    if (showSaveDialog) {
        SimpleTextInputDialog(
            title = "Guardar proyecto",
            label = "Nombre del proyecto",
            initial = state.currentProjectName,
            placeholder = "Mi vídeo",
            onDismiss = { showSaveDialog = false },
            onConfirm = {
                state.saveProject(it)
                showSaveDialog = false
            },
        )
    }

    if (showProjectsDialog) {
        ProjectsDialog(
            state = state,
            onDismiss = { showProjectsDialog = false },
        )
    }

    if (showSchemesDialog) {
        SchemesDialog(
            state = state,
            onDismiss = { showSchemesDialog = false },
        )
    }

    if (showExportDialog) {
        ExportProgressDialog(
            state = state,
            onDismiss = { if (!state.exporting) showExportDialog = false },
        )
    }
}

@Composable
private fun TopStudioBar(
    state: DesktopEditorState,
    onNew: () -> Unit,
    onSave: () -> Unit,
    onProjects: () -> Unit,
    onSchemes: () -> Unit,
    onExportPng: () -> Unit,
    onExportMp4: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "VidCam Linux",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "· ${state.currentProjectName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = onNew) { Text("Nuevo") }
            OutlinedButton(onClick = onSave) { Text("Guardar") }
            OutlinedButton(onClick = onProjects) { Text("Proyectos (${state.savedProjects.size})") }
            OutlinedButton(onClick = onSchemes) { Text("Esquemas") }
            OutlinedButton(onClick = state::undo, enabled = state.canUndo) { Text("↶") }
            OutlinedButton(onClick = state::redo, enabled = state.canRedo) { Text("↷") }
            OutlinedButton(
                onClick = onExportPng,
                enabled = state.project.canExport && !state.exporting,
            ) { Text("PNG") }
            Button(
                onClick = onExportMp4,
                enabled = state.project.canExport && !state.exporting,
            ) { Text("Exportar MP4") }
        }
    }
}

@Composable
private fun LeftToolboxPanel(
    state: DesktopEditorState,
    onPickBackground: () -> Unit,
    onOpenStickers: () -> Unit,
    onPickImageLayer: () -> Unit,
    onOpenText: () -> Unit,
    onPickVideoClip: () -> Unit,
    onPickMusicFile: () -> Unit,
    onOpenUrlMusic: () -> Unit,
    onOpenCaption: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(250.dp).fillMaxHeight(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Agregar al lienzo", style = MaterialTheme.typography.labelLarge)
            Button(onClick = onPickBackground, modifier = Modifier.fillMaxWidth()) {
                Text("+ Fondo PNG/JPG")
            }
            Button(onClick = onOpenStickers, modifier = Modifier.fillMaxWidth()) {
                Text("+ Stickers (28 + Ctrl+V)")
            }
            OutlinedButton(onClick = onPickImageLayer, modifier = Modifier.fillMaxWidth()) {
                Text("+ Imagen / GIF")
            }
            OutlinedButton(onClick = onOpenText, modifier = Modifier.fillMaxWidth()) {
                Text("+ Texto / Emoji")
            }
            OutlinedButton(onClick = onPickVideoClip, modifier = Modifier.fillMaxWidth()) {
                Text("+ Clip de vídeo")
            }
            OutlinedButton(onClick = onOpenCaption, modifier = Modifier.fillMaxWidth()) {
                Text("+ Subtítulo")
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text("Audio y Voz", style = MaterialTheme.typography.labelLarge)
            OutlinedButton(onClick = onPickMusicFile, modifier = Modifier.fillMaxWidth()) {
                Text("+ Música (archivo)")
            }
            OutlinedButton(
                onClick = onOpenUrlMusic,
                enabled = !state.importingUrl,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.importingUrl) "Descargando…" else "+ Audio por URL (yt-dlp)")
            }
            Button(
                onClick = state::toggleVoiceRecording,
                colors = if (state.voiceRecording) {
                    ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.voiceRecording) "■ Detener voz" else "● Grabar voz en off")
            }
            if (state.voiceRecording) {
                LinearProgressIndicator(
                    progress = { state.voiceLevel },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text("Duración (sin clips)", style = MaterialTheme.typography.labelLarge)
            val durations = TARGET_DURATIONS_MS
            for (row in durations.chunked(3)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    row.forEach { ms ->
                        val label = if (ms >= 60_000L) "${ms / 60_000L}m" else "${ms / 1_000L}s"
                        FilterChip(
                            selected = state.project.targetDurationMs == ms,
                            onClick = { state.setTargetDuration(ms) },
                            label = { Text(label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterCanvasPanel(
    state: DesktopEditorState,
    modifier: Modifier = Modifier,
) {
    val previewBitmap = remember(state.project, state.currentTimeMs, state.clipPreviewImage) {
        DesktopExporter.renderFrame(
            project = state.project,
            timeMs = state.currentTimeMs,
            clipPreviewImage = state.clipPreviewImage,
            width = 540,
            height = 960,
        ).toComposeImageBitmap()
    }

    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(9f / 16f)
                    .background(Color.Black)
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
                    .clipToBounds()
                    .pointerInput(state.selectedLayerId) {
                        detectDragGestures { change, dragAmount ->
                            val id = state.selectedLayerId ?: return@detectDragGestures
                            change.consume()
                            val dx = dragAmount.x / size.width.coerceAtLeast(1)
                            val dy = dragAmount.y / size.height.coerceAtLeast(1)
                            state.updateLayer(id, key = "drag-$id") { layer ->
                                layer.copy(
                                    x = (layer.x + dx).coerceIn(0f, 1f),
                                    y = (layer.y + dy).coerceIn(0f, 1f),
                                )
                            }
                        }
                    },
            ) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = "Vista previa 9:16",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Controles de reproducción y línea de tiempo
        val totalMs = state.project.outputDurationMs.coerceAtLeast(1_000L)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = { state.playing = !state.playing }) {
                Text(if (state.playing) "❚❚ Pausa" else "▶ Play")
            }
            Text(
                text = formatShortTime(state.currentTimeMs),
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = state.currentTimeMs.toFloat().coerceIn(0f, totalMs.toFloat()),
                onValueChange = {
                    state.playing = false
                    state.currentTimeMs = it.toLong()
                },
                valueRange = 0f..totalMs.toFloat(),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatDuration(totalMs),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun RightInspectorPanel(
    state: DesktopEditorState,
    modifier: Modifier = Modifier,
) {
    val selectedLayer = state.project.layers.firstOrNull { it.id == state.selectedLayerId }

    Surface(color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Inspector", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

            if (selectedLayer != null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Capa: ${selectedLayer.label.ifBlank { selectedLayer.kind.name }}",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { state.removeLayer(selectedLayer.id) }) {
                                Text("Eliminar", color = MaterialTheme.colorScheme.error)
                            }
                        }

                        if (selectedLayer.kind == LayerKind.TEXT) {
                            OutlinedTextField(
                                value = selectedLayer.text,
                                onValueChange = { txt ->
                                    state.updateLayer(selectedLayer.id, key = "text-${selectedLayer.id}") {
                                        it.copy(text = txt, label = txt.take(18))
                                    }
                                },
                                label = { Text("Texto") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        Text("Escala: ${"%.2f".format(selectedLayer.scale)}x", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = selectedLayer.scale,
                            onValueChange = { v ->
                                state.updateLayer(selectedLayer.id, key = "scale-${selectedLayer.id}") {
                                    it.copy(scale = v)
                                }
                            },
                            valueRange = 0.2f..3.0f,
                        )

                        Text("Rotación: ${selectedLayer.rotationDeg.toInt()}°", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = selectedLayer.rotationDeg,
                            onValueChange = { v ->
                                state.updateLayer(selectedLayer.id, key = "rot-${selectedLayer.id}") {
                                    it.copy(rotationDeg = v)
                                }
                            },
                            valueRange = -180f..180f,
                        )

                        Text("Animación", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                PngAnimationPreset.NINGUNO to "Fija",
                                PngAnimationPreset.PULSO to "Pulso",
                                PngAnimationPreset.FLOTAR to "Flotar",
                                PngAnimationPreset.VAIVEN to "Vaivén",
                            ).forEach { (preset, lbl) ->
                                FilterChip(
                                    selected = selectedLayer.animation == preset,
                                    onClick = {
                                        state.updateLayer(selectedLayer.id) { it.copy(animation = preset) }
                                    },
                                    label = { Text(lbl, fontSize = 11.sp) },
                                )
                            }
                        }

                        Text("Transición", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(
                                LayerTransitionPreset.NINGUNA to "Sin",
                                LayerTransitionPreset.POP to "Pop",
                                LayerTransitionPreset.DESLIZAR to "Deslizar",
                                LayerTransitionPreset.FUNDIDO to "Fundido",
                            ).forEach { (tr, lbl) ->
                                FilterChip(
                                    selected = selectedLayer.transition == tr,
                                    onClick = {
                                        state.updateLayer(selectedLayer.id) { it.copy(transition = tr) }
                                    },
                                    label = { Text(lbl, fontSize = 11.sp) },
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    "Selecciona una capa abajo (y arrástrala en el lienzo para moverla).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            HorizontalDivider()

            Text("Capas (${state.project.layers.size})", style = MaterialTheme.typography.labelLarge)
            state.project.layers.reversed().forEach { layer ->
                val isSel = layer.id == state.selectedLayerId
                Surface(
                    color = if (isSel) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { state.selectedLayerId = layer.id },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${layer.kind.name}: ${layer.label.ifBlank { layer.id }}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { state.removeLayer(layer.id) }) { Text("✕") }
                    }
                }
            }

            if (state.project.backgrounds.isNotEmpty()) {
                HorizontalDivider()
                Text("Fondos (${state.project.backgrounds.size})", style = MaterialTheme.typography.labelLarge)
                state.project.backgrounds.forEach { bg ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(bg.label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { state.removeBackground(bg.id) }) { Text("✕") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    KenBurnsMode.NINGUNO to "Fijo",
                                    KenBurnsMode.AUTOMATICO to "Auto",
                                    KenBurnsMode.ACERCAR to "Zoom+",
                                    KenBurnsMode.PANEO to "Paneo",
                                ).forEach { (kb, lbl) ->
                                    FilterChip(
                                        selected = bg.kenBurns == kb,
                                        onClick = { state.updateBackgroundKenBurns(bg.id, kb) },
                                        label = { Text(lbl, fontSize = 11.sp) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.project.music?.let { music ->
                HorizontalDivider()
                Text("Música", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${music.title} (${formatDuration(music.durationMs)})",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = state::clearMusic) { Text("Quitar") }
                }
                Text("Volumen: ${(state.project.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = state.project.musicVolume,
                    onValueChange = state::setMusicVolume,
                    valueRange = 0f..1.5f,
                )
            }

            state.project.voiceover?.let { vo ->
                HorizontalDivider()
                Text("Voz en off (${formatDuration(vo.durationMs)})", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        VoiceDoublerPreset.OFF to "Normal",
                        VoiceDoublerPreset.GRAVE to "Grave",
                        VoiceDoublerPreset.ESTUDIO to "Estudio",
                        VoiceDoublerPreset.MURMULLO to "Murmullo",
                    ).forEach { (preset, lbl) ->
                        FilterChip(
                            selected = (vo.doubler?.preset ?: VoiceDoublerPreset.OFF) == preset,
                            onClick = { state.applyVoiceDoublerPreset(preset) },
                            label = { Text(lbl, fontSize = 11.sp) },
                        )
                    }
                }
                TextButton(onClick = state::clearVoiceover) { Text("Quitar voz") }
            }

            if (state.project.captions.isNotEmpty()) {
                HorizontalDivider()
                Text("Subtítulos (${state.project.captions.size})", style = MaterialTheme.typography.labelLarge)
                state.project.captions.forEach { cap ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${formatShortTime(cap.startMs)}: ${cap.text}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { state.removeCaption(cap.id) }) { Text("✕") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopStickerDialog(
    onDismiss: () -> Unit,
    onPickAsset: (String, String) -> Unit,
    onPasteClipboard: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stickers (${BUILT_IN_STICKER_ITEMS.size})") },
        text = {
            Column(
                modifier = Modifier.width(460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onPasteClipboard,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("📋 Pegar imagen / sticker del portapapeles (Ctrl+V)")
                }
                HorizontalDivider()
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(BUILT_IN_STICKER_ITEMS, key = { it.path }) { item ->
                        val bmp = remember(item.path) {
                            DesktopMedia.loadComposeBitmap(stickerAssetUri(item.path))
                        }
                        Column(
                            modifier = Modifier
                                .clickable { onPickAsset(item.path, item.label) }
                                .padding(4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = item.label,
                                    modifier = Modifier.size(56.dp),
                                )
                            }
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
private fun SimpleTextInputDialog(
    title: String,
    label: String,
    placeholder: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                placeholder = { Text(placeholder) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(value) },
                enabled = value.isNotBlank(),
            ) { Text("Aceptar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

@Composable
private fun ProjectsDialog(
    state: DesktopEditorState,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Proyectos guardados") },
        text = {
            if (state.savedProjects.isEmpty()) {
                Text("Todavía no hay proyectos guardados en ~/.local/share/vidcam/projects.")
            } else {
                LazyColumn(
                    modifier = Modifier.width(420.dp).height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(state.savedProjects, key = { it.id }) { saved ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    state.loadProject(saved)
                                    onDismiss()
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(saved.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        formatDateTime(saved.updatedAtMs),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                TextButton(onClick = { state.deleteProject(saved.id) }) {
                                    Text("Borrar", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

@Composable
private fun SchemesDialog(
    state: DesktopEditorState,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Esquemas de uso") },
        text = {
            LazyColumn(
                modifier = Modifier.width(440.dp).height(300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.savedSchemes, key = { it.id }) { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                state.applyScheme(item.scheme)
                                onDismiss()
                            },
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${item.scheme.totalDurationSec}s · ${item.scheme.stagesCount} etapas · ${item.scheme.slots.size} ranuras",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun ExportProgressDialog(
    state: DesktopEditorState,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (state.exporting) "Exportando (${state.exportProgress}%)" else "Exportación finalizada") },
        text = {
            Column(
                modifier = Modifier.width(480.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LinearProgressIndicator(
                    progress = { (state.exportProgress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(modifier = Modifier.fillMaxWidth().height(200.dp)) {
                    items(state.exportLog) { line ->
                        Text(line, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !state.exporting) {
                Text("Cerrar")
            }
        },
    )
}

private fun pickLocalFile(title: String): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.isVisible = true
    val dir = dialog.directory ?: return null
    val file = dialog.file ?: return null
    return File(dir, file)
}
