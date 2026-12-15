package com.vidcam.desktop

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.vidcam.app.model.MusicTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Image
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.image.BufferedImage
import java.io.File
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

object DesktopMedia {
    private val imageCache = ConcurrentHashMap<String, BufferedImage>()
    private val bitmapCache = ConcurrentHashMap<String, ImageBitmap>()

    fun appDataDir(): File {
        val xdg = System.getenv("XDG_DATA_HOME")
        val base = if (!xdg.isNullOrBlank()) File(xdg) else File(System.getProperty("user.home"), ".local/share")
        return File(base, "vidcam").apply { mkdirs() }
    }

    fun mediaDir(): File = File(appDataDir(), "media").apply { mkdirs() }
    fun projectsDir(): File = File(appDataDir(), "projects").apply { mkdirs() }
    fun schemesDir(): File = File(appDataDir(), "templates").apply { mkdirs() }
    fun voiceDir(): File = File(appDataDir(), "voice").apply { mkdirs() }

    fun videosOutputDir(): File = File(System.getProperty("user.home"), "Videos/VidCam").apply { mkdirs() }
    fun picturesOutputDir(): File = File(System.getProperty("user.home"), "Pictures/VidCam").apply { mkdirs() }

    fun resolveLocalFile(uri: String): File? {
        if (uri.startsWith("asset://")) return null
        return try {
            if (uri.startsWith("file://")) File(URI(uri)) else File(uri)
        } catch (_: Exception) {
            File(uri)
        }
    }

    fun loadBufferedImage(uri: String): BufferedImage? {
        imageCache[uri]?.let { return it }
        val loaded = try {
            if (uri.startsWith("asset://")) {
                val resPath = uri.removePrefix("asset://").trimStart('/')
                val stream = DesktopMedia::class.java.classLoader.getResourceAsStream(resPath)
                stream?.use { ImageIO.read(it) }
            } else {
                val file = resolveLocalFile(uri)
                if (file != null && file.exists()) ImageIO.read(file) else null
            }
        } catch (_: Exception) {
            null
        }
        if (loaded != null) {
            imageCache[uri] = loaded
        }
        return loaded
    }

    fun loadComposeBitmap(uri: String): ImageBitmap? {
        bitmapCache[uri]?.let { return it }
        val img = loadBufferedImage(uri) ?: return null
        val bmp = img.toComposeImageBitmap()
        bitmapCache[uri] = bmp
        return bmp
    }

    fun copyFileToMedia(source: File, prefix: String): File? = try {
        val ext = source.extension.ifBlank { "bin" }
        val target = File(mediaDir(), "$prefix-${System.currentTimeMillis()}.$ext")
        source.copyTo(target, overwrite = true)
        target
    } catch (_: Exception) {
        null
    }

    /**
     * Pega una imagen del portapapeles de Linux (capturas, stickers copiados, etc.)
     * y la guarda como PNG en el almacenamiento de medios.
     */
    fun pasteImageFromClipboard(): File? {
        return try {
            val clipboard = Toolkit.getDefaultToolkit().systemClipboard
            if (!clipboard.isDataFlavorAvailable(DataFlavor.imageFlavor)) return null
            val awtImage = clipboard.getData(DataFlavor.imageFlavor) as? Image ?: return null
            val buffered = if (awtImage is BufferedImage) {
                awtImage
            } else {
                val w = awtImage.getWidth(null).coerceAtLeast(1)
                val h = awtImage.getHeight(null).coerceAtLeast(1)
                BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB).also { bi ->
                    val g = bi.createGraphics()
                    g.drawImage(awtImage, 0, 0, null)
                    g.dispose()
                }
            }
            val out = File(mediaDir(), "clip-${System.currentTimeMillis()}.png")
            ImageIO.write(buffered, "png", out)
            out
        } catch (_: Exception) {
            null
        }
    }

    fun hasCommand(command: String): Boolean = try {
        val p = ProcessBuilder("which", command).redirectErrorStream(true).start()
        p.waitFor() == 0
    } catch (_: Exception) {
        false
    }

    /** Consulta la duración en milisegundos usando `ffprobe`. */
    suspend fun probeDurationMs(file: File): Long = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder(
                "ffprobe",
                "-v", "error",
                "-show_entries", "format=duration",
                "-of", "default=noprint_wrappers=1:nokey=1",
                file.absolutePath,
            ).redirectErrorStream(true).start()
            val out = process.inputStream.bufferedReader().readText().trim()
            process.waitFor()
            val sec = out.toDoubleOrNull() ?: 0.0
            (sec * 1000.0).toLong().coerceAtLeast(0L)
        } catch (_: Exception) {
            0L
        }
    }

    /** Extrae un fotograma PNG de vista previa de un vídeo usando `ffmpeg`. */
    suspend fun extractVideoFrame(videoFile: File, timeMs: Long = 0L): File? = withContext(Dispatchers.IO) {
        try {
            val out = File(mediaDir(), "thumb-${videoFile.nameWithoutExtension}-${timeMs}.png")
            val sec = (timeMs.coerceAtLeast(0L) / 1000.0).toString()
            val process = ProcessBuilder(
                "ffmpeg", "-y",
                "-ss", sec,
                "-i", videoFile.absolutePath,
                "-frames:v", "1",
                out.absolutePath,
            ).redirectErrorStream(true).start()
            process.inputStream.bufferedReader().readText()
            if (process.waitFor() == 0 && out.exists()) out else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Descarga audio desde una URL (ej. YouTube / SoundCloud / audio libre) usando `yt-dlp`.
     */
    suspend fun importAudioFromUrl(url: String): Result<MusicTrack> = withContext(Dispatchers.IO) {
        if (!hasCommand("yt-dlp")) {
            return@withContext Result.failure(
                IllegalStateException("No se encontró yt-dlp en el sistema. Instálalo con: pipx install yt-dlp"),
            )
        }
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Ingresa una URL válida"))
        }
        try {
            val stamp = System.currentTimeMillis()
            val template = File(mediaDir(), "yt-$stamp.%(ext)s").absolutePath
            val process = ProcessBuilder(
                "yt-dlp",
                "-x",
                "--audio-format", "mp3",
                "--audio-quality", "0",
                "--no-playlist",
                "-o", template,
                cleanUrl,
            ).redirectErrorStream(true).start()
            val log = process.inputStream.bufferedReader().readText()
            val exit = process.waitFor()
            if (exit != 0) {
                return@withContext Result.failure(
                    IllegalStateException("yt-dlp falló (código $exit): ${log.lines().lastOrNull().orEmpty()}"),
                )
            }
            val downloaded = mediaDir().listFiles()
                ?.firstOrNull { it.name.startsWith("yt-$stamp.") }
                ?: return@withContext Result.failure(IllegalStateException("No se encontró el audio descargado"))

            val durationMs = probeDurationMs(downloaded).coerceAtLeast(1_000L)
            Result.success(
                MusicTrack(
                    id = stamp,
                    uri = downloaded.toURI().toString(),
                    title = downloaded.nameWithoutExtension,
                    artist = "URL (yt-dlp)",
                    durationMs = durationMs,
                ),
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
