package com.vidcam.desktop

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vidcam.app.audio.VoiceoverProcessor
import com.vidcam.app.data.ProjectStore
import com.vidcam.app.data.SavedProject
import com.vidcam.app.data.SavedScheme
import com.vidcam.app.data.SchemeStore
import com.vidcam.app.editor.UndoHistory
import com.vidcam.app.model.BackgroundLayer
import com.vidcam.app.model.Caption
import com.vidcam.app.model.KenBurnsMode
import com.vidcam.app.model.LayerKind
import com.vidcam.app.model.LayerTransitionPreset
import com.vidcam.app.model.MusicTrack
import com.vidcam.app.model.OverlayLayer
import com.vidcam.app.model.PngAnimationPreset
import com.vidcam.app.model.Project
import com.vidcam.app.model.VideoClip
import com.vidcam.app.model.VoiceDoublerConfig
import com.vidcam.app.model.VoiceDoublerPreset
import com.vidcam.app.model.VoiceoverTrack
import com.vidcam.app.model.scheme.SchemeTiming
import com.vidcam.app.model.scheme.UsageScheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.image.BufferedImage
import java.io.File
import java.util.UUID

class DesktopEditorState(private val scope: CoroutineScope) {
    private val projectStore = ProjectStore(DesktopMedia.projectsDir())
    private val schemeStore = SchemeStore(DesktopMedia.schemesDir())
    private val history = UndoHistory()
    private val voiceRecorder = DesktopVoiceRecorder()

    var project by mutableStateOf(Project(targetDurationMs = 15_000L))
        private set
    var currentProjectId by mutableStateOf<String?>(null)
        private set
    var currentProjectName by mutableStateOf("Sin título")
        private set

    var selectedLayerId by mutableStateOf<String?>(null)
    var currentTimeMs by mutableStateOf(0L)
    var playing by mutableStateOf(false)

    var savedProjects by mutableStateOf<List<SavedProject>>(emptyList())
        private set
    var savedSchemes by mutableStateOf<List<SavedScheme>>(emptyList())
        private set

    var clipPreviewImage by mutableStateOf<BufferedImage?>(null)
        private set

    var voiceRecording by mutableStateOf(false)
        private set
    var voiceLevel by mutableStateOf(0f)
        private set

    var importingUrl by mutableStateOf(false)
        private set

    var exporting by mutableStateOf(false)
        private set
    var exportProgress by mutableStateOf(0)
        private set
    var exportLog by mutableStateOf<List<String>>(emptyList())
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set

    val canUndo: Boolean get() = history.canUndo
    val canRedo: Boolean get() = history.canRedo

    init {
        refreshStores()
    }

    fun refreshStores() {
        savedProjects = projectStore.list()
        savedSchemes = schemeStore.list()
    }

    fun clearStatus() {
        statusMessage = null
    }

    private fun update(key: String? = null, transform: (Project) -> Project) {
        val before = project
        val after = transform(before)
        if (after != before) {
            history.record(before, key, System.currentTimeMillis())
            project = after
        }
    }

    fun undo() {
        history.undo(project)?.let { prev ->
            project = prev
            statusMessage = "Deshecho"
        }
    }

    fun redo() {
        history.redo(project)?.let { next ->
            project = next
            statusMessage = "Rehecho"
        }
    }

    fun newProject() {
        playing = false
        history.clear()
        project = Project(targetDurationMs = 15_000L)
        currentProjectId = null
        currentProjectName = "Sin título"
        selectedLayerId = null
        currentTimeMs = 0L
        clipPreviewImage = null
        statusMessage = "Nuevo proyecto creado"
    }

    fun saveProject(name: String = currentProjectName) {
        val cleanName = name.trim().ifBlank { "Proyecto VidCam" }
        val now = System.currentTimeMillis()
        val id = currentProjectId ?: "proj-${UUID.randomUUID().toString().take(8)}"
        val existing = currentProjectId?.let { projectStore.load(it) }
        val saved = SavedProject(
            id = id,
            name = cleanName,
            createdAtMs = existing?.createdAtMs ?: now,
            updatedAtMs = now,
            project = project,
        )
        if (projectStore.save(saved)) {
            currentProjectId = id
            currentProjectName = cleanName
            refreshStores()
            statusMessage = "Proyecto guardado: $cleanName"
        } else {
            statusMessage = "Error al guardar el proyecto"
        }
    }

    fun loadProject(saved: SavedProject) {
        playing = false
        history.clear()
        project = saved.project
        currentProjectId = saved.id
        currentProjectName = saved.name
        selectedLayerId = saved.project.layers.lastOrNull()?.id
        currentTimeMs = 0L
        refreshClipPreview()
        statusMessage = "Proyecto cargado: ${saved.name}"
    }

    fun deleteProject(id: String) {
        if (projectStore.delete(id)) {
            if (currentProjectId == id) currentProjectId = null
            refreshStores()
            statusMessage = "Proyecto eliminado"
        }
    }

    fun setTargetDuration(ms: Long) {
        update { p -> p.copy(targetDurationMs = ms) }
        if (currentTimeMs > project.outputDurationMs) {
            currentTimeMs = 0L
        }
    }

    fun addStickerAsset(assetUri: String, label: String) {
        val dur = project.outputDurationMs
        val layer = OverlayLayer(
            id = "layer-${System.currentTimeMillis()}",
            kind = LayerKind.PNG,
            uri = assetUri,
            label = label,
            startMs = 0L,
            endMs = dur,
            zIndex = (project.layers.maxOfOrNull { it.zIndex } ?: -1) + 1,
        )
        update { p -> p.copy(layers = p.layers + layer) }
        selectedLayerId = layer.id
    }

    fun addImageFileAsLayer(file: File) {
        val copied = DesktopMedia.copyFileToMedia(file, "layer") ?: return
        val dur = project.outputDurationMs
        val layer = OverlayLayer(
            id = "layer-${System.currentTimeMillis()}",
            kind = LayerKind.PNG,
            uri = copied.toURI().toString(),
            label = file.nameWithoutExtension.take(20),
            startMs = 0L,
            endMs = dur,
            zIndex = (project.layers.maxOfOrNull { it.zIndex } ?: -1) + 1,
        )
        update { p -> p.copy(layers = p.layers + layer) }
        selectedLayerId = layer.id
        statusMessage = "Imagen agregada: ${file.name}"
    }

    fun pasteClipboardSticker(): Boolean {
        val file = DesktopMedia.pasteImageFromClipboard()
        if (file == null) {
            statusMessage = "No hay ninguna imagen en el portapapeles"
            return false
        }
        val dur = project.outputDurationMs
        val layer = OverlayLayer(
            id = "layer-${System.currentTimeMillis()}",
            kind = LayerKind.PNG,
            uri = file.toURI().toString(),
            label = "Portapapeles",
            startMs = 0L,
            endMs = dur,
            zIndex = (project.layers.maxOfOrNull { it.zIndex } ?: -1) + 1,
        )
        update { p -> p.copy(layers = p.layers + layer) }
        selectedLayerId = layer.id
        statusMessage = "Sticker pegado desde el portapapeles"
        return true
    }

    fun addTextLayer(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val dur = project.outputDurationMs
        val layer = OverlayLayer(
            id = "layer-${System.currentTimeMillis()}",
            kind = LayerKind.TEXT,
            text = clean,
            label = clean.take(18),
            startMs = 0L,
            endMs = dur,
            zIndex = (project.layers.maxOfOrNull { it.zIndex } ?: -1) + 1,
        )
        update { p -> p.copy(layers = p.layers + layer) }
        selectedLayerId = layer.id
    }

    fun updateLayer(id: String, key: String? = null, transform: (OverlayLayer) -> OverlayLayer) {
        update(key) { p ->
            p.copy(layers = p.layers.map { if (it.id == id) transform(it) else it })
        }
    }

    fun removeLayer(id: String) {
        update { p -> p.copy(layers = p.layers.filterNot { it.id == id }) }
        if (selectedLayerId == id) selectedLayerId = project.layers.lastOrNull()?.id
    }

    fun addBackgroundFile(file: File) {
        val copied = DesktopMedia.copyFileToMedia(file, "bg") ?: return
        val dur = project.outputDurationMs
        val bg = BackgroundLayer(
            id = "bg-${System.currentTimeMillis()}",
            uri = copied.toURI().toString(),
            startMs = 0L,
            endMs = dur,
            label = file.nameWithoutExtension.take(20),
            zIndex = (project.backgrounds.maxOfOrNull { it.zIndex } ?: -1) + 1,
            kenBurns = KenBurnsMode.AUTOMATICO,
        )
        update { p -> p.copy(backgrounds = p.backgrounds + bg) }
        statusMessage = "Fondo agregado: ${file.name}"
    }

    fun updateBackgroundKenBurns(id: String, mode: KenBurnsMode) {
        update { p ->
            p.copy(backgrounds = p.backgrounds.map { if (it.id == id) it.copy(kenBurns = mode) else it })
        }
    }

    fun removeBackground(id: String) {
        update { p -> p.copy(backgrounds = p.backgrounds.filterNot { it.id == id }) }
    }

    fun addVideoClipFile(file: File) {
        scope.launch {
            val copied = withContext(Dispatchers.IO) { DesktopMedia.copyFileToMedia(file, "clip") }
            if (copied == null) {
                statusMessage = "No se pudo copiar el vídeo"
                return@launch
            }
            val durationMs = DesktopMedia.probeDurationMs(copied).coerceAtLeast(1_000L)
            val clip = VideoClip(
                id = "clip-${System.currentTimeMillis()}",
                uri = copied.toURI().toString(),
                sourceDurationMs = durationMs,
            )
            update { p -> p.copy(clips = p.clips + clip) }
            refreshClipPreview()
            statusMessage = "Clip importado: ${file.name}"
        }
    }

    fun removeClip(id: String) {
        update { p -> p.copy(clips = p.clips.filterNot { it.id == id }) }
        refreshClipPreview()
    }

    private fun refreshClipPreview() {
        val firstClip = project.clips.firstOrNull()
        if (firstClip == null) {
            clipPreviewImage = null
            return
        }
        scope.launch {
            val file = DesktopMedia.resolveLocalFile(firstClip.uri) ?: return@launch
            val thumb = DesktopMedia.extractVideoFrame(file, firstClip.trimStartMs)
            clipPreviewImage = thumb?.let { DesktopMedia.loadBufferedImage(it.toURI().toString()) }
        }
    }

    fun addMusicFile(file: File) {
        scope.launch {
            val copied = withContext(Dispatchers.IO) { DesktopMedia.copyFileToMedia(file, "music") }
            if (copied == null) {
                statusMessage = "No se pudo importar el audio"
                return@launch
            }
            val dur = DesktopMedia.probeDurationMs(copied).coerceAtLeast(1_000L)
            val track = MusicTrack(
                id = System.currentTimeMillis(),
                uri = copied.toURI().toString(),
                title = file.nameWithoutExtension,
                artist = "Archivo local",
                durationMs = dur,
            )
            update { p -> p.copy(music = track, musicEnabled = true) }
            statusMessage = "Música cargada: ${track.title}"
        }
    }

    fun importMusicFromUrl(url: String) {
        if (importingUrl) return
        importingUrl = true
        statusMessage = "Descargando audio con yt-dlp…"
        scope.launch {
            val result = DesktopMedia.importAudioFromUrl(url)
            importingUrl = false
            result.fold(
                onSuccess = { track ->
                    update { p -> p.copy(music = track, musicEnabled = true) }
                    statusMessage = "Audio importado: ${track.title}"
                },
                onFailure = { err ->
                    statusMessage = err.message ?: "Error al importar audio"
                },
            )
        }
    }

    fun setMusicVolume(volume: Float) {
        update("music-vol") { p -> p.copy(musicVolume = volume.coerceIn(0f, 1.5f)) }
    }

    fun clearMusic() {
        update { p -> p.copy(music = null, musicEnabled = false) }
    }

    fun toggleVoiceRecording() {
        if (voiceRecording) {
            val rawFile = File(DesktopMedia.voiceDir(), "voice-raw-${System.currentTimeMillis()}.wav")
            val durationMs = voiceRecorder.stopAndSave(rawFile)
            voiceRecording = false
            voiceLevel = 0f
            if (durationMs <= 0L) {
                statusMessage = "No se grabó audio"
                return
            }
            scope.launch {
                val cleanFile = File(DesktopMedia.voiceDir(), "voice-clean-${System.currentTimeMillis()}.wav")
                val cleaned = withContext(Dispatchers.IO) {
                    VoiceoverProcessor.denoise(rawFile, cleanFile)
                }
                val track = VoiceoverTrack(
                    uri = rawFile.toURI().toString(),
                    processedUri = if (cleaned) cleanFile.toURI().toString() else null,
                    denoise = cleaned,
                    startMs = 0L,
                    durationMs = durationMs,
                    volume = 1f,
                )
                update { p -> p.copy(voiceover = track) }
                statusMessage = "Voz en off grabada (${durationMs / 1000}s)"
            }
        } else {
            val res = voiceRecorder.start { lvl -> voiceLevel = lvl }
            res.fold(
                onSuccess = {
                    voiceRecording = true
                    statusMessage = "Grabando voz en off…"
                },
                onFailure = { err ->
                    statusMessage = err.message ?: "Error al abrir el micrófono"
                },
            )
        }
    }

    fun applyVoiceDoublerPreset(preset: VoiceDoublerPreset) {
        val vo = project.voiceover ?: return
        val config = VoiceDoublerConfig.forPreset(preset)
        if (!config.enabled) {
            update { p -> p.copy(voiceover = vo.copy(doubler = config, doubledUri = null)) }
            statusMessage = "Doblaje desactivado"
            return
        }
        scope.launch {
            val baseFile = DesktopMedia.resolveLocalFile(vo.baseUri) ?: return@launch
            val outFile = File(DesktopMedia.voiceDir(), "voice-dbl-${System.currentTimeMillis()}.wav")
            val ok = withContext(Dispatchers.IO) {
                VoiceoverProcessor.applyDoubler(baseFile, outFile, config)
            }
            if (ok) {
                update { p ->
                    p.copy(voiceover = vo.copy(doubler = config, doubledUri = outFile.toURI().toString()))
                }
                statusMessage = "Doblaje aplicado: ${preset.label}"
            } else {
                statusMessage = "No se pudo aplicar el doblaje"
            }
        }
    }

    fun clearVoiceover() {
        update { p -> p.copy(voiceover = null) }
    }

    fun addCaption(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val start = currentTimeMs
        val end = (start + 3_000L).coerceAtMost(project.outputDurationMs)
        val cap = Caption(
            id = "cap-${System.currentTimeMillis()}",
            text = clean,
            startMs = start,
            endMs = end.coerceAtLeast(start + 500L),
        )
        update { p -> p.copy(captions = p.captions + cap) }
    }

    fun removeCaption(id: String) {
        update { p -> p.copy(captions = p.captions.filterNot { it.id == id }) }
    }

    fun applyScheme(scheme: UsageScheme) {
        val binding = SchemeTiming.prepareInitialBinding(scheme, project)
        val applied = SchemeTiming.applyBindingToProject(binding, project)
        update { applied }
        selectedLayerId = applied.layers.lastOrNull()?.id
        currentTimeMs = 0L
        statusMessage = "Esquema aplicado: ${scheme.name}"
    }

    fun exportFramePng() {
        if (exporting) return
        exporting = true
        exportProgress = 50
        exportLog = listOf("Exportando fotograma PNG (1080×1920)…")
        scope.launch {
            val out = File(DesktopMedia.picturesOutputDir(), "vidcam-frame-${System.currentTimeMillis()}.png")
            val res = DesktopExporter.exportFramePng(project, currentTimeMs, out, clipPreviewImage)
            exporting = false
            res.fold(
                onSuccess = { f ->
                    exportProgress = 100
                    exportLog = exportLog + "Guardado en: ${f.absolutePath}"
                    statusMessage = "PNG guardado en ${f.absolutePath}"
                },
                onFailure = { err ->
                    exportLog = exportLog + "Error: ${err.message}"
                    statusMessage = "Error al exportar PNG: ${err.message}"
                },
            )
        }
    }

    fun exportVideoMp4() {
        if (exporting) return
        exporting = true
        exportProgress = 0
        exportLog = listOf("Iniciando exportación MP4…")
        scope.launch {
            val out = File(DesktopMedia.videosOutputDir(), "vidcam-${System.currentTimeMillis()}.mp4")
            val res = DesktopExporter.exportVideoMp4(
                project = project,
                outFile = out,
                clipPreviewImage = clipPreviewImage,
                onProgress = { pct -> exportProgress = pct },
                onLog = { line -> exportLog = exportLog + line },
            )
            exporting = false
            res.fold(
                onSuccess = { f ->
                    statusMessage = "MP4 exportado: ${f.absolutePath}"
                },
                onFailure = { err ->
                    statusMessage = err.message ?: "Error al exportar MP4"
                },
            )
        }
    }

    fun dispose() {
        voiceRecorder.cancel()
    }
}
