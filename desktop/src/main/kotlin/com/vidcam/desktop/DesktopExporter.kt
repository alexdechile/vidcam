package com.vidcam.desktop

import com.vidcam.app.export.ExportLog
import com.vidcam.app.model.Caption
import com.vidcam.app.model.CaptionStyle
import com.vidcam.app.model.KenBurnsMath
import com.vidcam.app.model.LayerKind
import com.vidcam.app.model.Project
import com.vidcam.app.model.resolvedAlphaAt
import com.vidcam.app.model.resolvedAt
import com.vidcam.app.model.resolvedTransformAt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.AlphaComposite
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Renderizador 1080×1920 y exportador MP4 (vía FFmpeg) + PNG para VidCam Linux.
 */
object DesktopExporter {
    const val OUT_WIDTH = 1080
    const val OUT_HEIGHT = 1920
    const val OUT_FPS = 30

    /**
     * Compone un fotograma completo (1080×1920 ARGB) para el instante [timeMs].
     */
    fun renderFrame(
        project: Project,
        timeMs: Long,
        clipPreviewImage: BufferedImage? = null,
        width: Int = OUT_WIDTH,
        height: Int = OUT_HEIGHT,
    ): BufferedImage {
        val canvas = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
        val g = canvas.createGraphics()
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)

            // 1. Base negra
            g.color = Color.BLACK
            g.fillRect(0, 0, width, height)

            // 2. Fondos activos ordenados por zIndex
            val activeBackgrounds = project.backgrounds
                .filter { timeMs in it.startMs until it.endMs }
                .sortedBy { it.zIndex }
            for (bg in activeBackgrounds) {
                val img = DesktopMedia.loadBufferedImage(bg.uri) ?: continue
                val idx = KenBurnsMath.indexOf(project.backgrounds, bg.id)
                val tr = bg.resolvedTransformAt(timeMs = timeMs, index = idx)
                drawCoverImage(
                    g = g,
                    img = img,
                    width = width,
                    height = height,
                    scale = tr.scale,
                    offsetX = tr.dx,
                    offsetY = tr.dy,
                    rotationDeg = tr.rotationDeg,
                )
            }

            // 3. Fotograma del clip (si existe vista previa para proyectos con vídeo)
            if (clipPreviewImage != null) {
                drawCoverImage(
                    g = g,
                    img = clipPreviewImage,
                    width = width,
                    height = height,
                    scale = project.videoWindow.scale,
                    offsetX = project.videoWindow.x - 0.5f,
                    offsetY = project.videoWindow.y - 0.5f,
                    rotationDeg = project.videoWindow.rotationDeg,
                )
            }

            // 4. Capas visibles (PNG / GIF / Texto) ordenadas por zIndex
            val visibleLayers = project.layers
                .filter { timeMs in it.startMs until it.endMs }
                .sortedBy { it.zIndex }
            for (layer in visibleLayers) {
                val resolved = layer.resolvedAt(timeMs)
                val alpha = layer.resolvedAlphaAt(timeMs).coerceIn(0f, 1f)
                if (alpha <= 0.005f) continue

                val savedTransform = g.transform
                val savedComposite = g.composite
                try {
                    g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha)
                    val cx = resolved.x * width
                    val cy = resolved.y * height
                    g.translate(cx.toDouble(), cy.toDouble())
                    g.rotate(Math.toRadians(resolved.rotationDeg.toDouble()))
                    g.scale(resolved.scale.toDouble(), resolved.scale.toDouble())

                    when (resolved.kind) {
                        LayerKind.PNG, LayerKind.GIF -> {
                            val uri = resolved.uri
                            val img = if (!uri.isNullOrBlank()) DesktopMedia.loadBufferedImage(uri) else null
                            if (img != null) {
                                val targetW = width * 0.42f
                                val aspect = img.height.toFloat() / img.width.coerceAtLeast(1).toFloat()
                                val targetH = targetW * aspect
                                g.drawImage(
                                    img,
                                    (-targetW / 2f).roundToInt(),
                                    (-targetH / 2f).roundToInt(),
                                    targetW.roundToInt().coerceAtLeast(1),
                                    targetH.roundToInt().coerceAtLeast(1),
                                    null,
                                )
                            }
                        }

                        LayerKind.TEXT -> {
                            drawTextLayer(g, resolved.text, resolved.fontSizeSp, resolved.colorArgb, width)
                        }
                    }
                } finally {
                    g.transform = savedTransform
                    g.composite = savedComposite
                }
            }

            // 5. Subtítulo activo
            val caption = project.captionAt(timeMs)
            if (caption != null) {
                drawCaption(g, caption, project.captionStyle, width, height)
            }
        } finally {
            g.dispose()
        }
        return canvas
    }

    private fun drawCoverImage(
        g: Graphics2D,
        img: BufferedImage,
        width: Int,
        height: Int,
        scale: Float,
        offsetX: Float,
        offsetY: Float,
        rotationDeg: Float,
    ) {
        val saved = g.transform
        try {
            val coverScale = max(
                width.toDouble() / img.width.coerceAtLeast(1).toDouble(),
                height.toDouble() / img.height.coerceAtLeast(1).toDouble(),
            )
            val drawW = img.width * coverScale
            val drawH = img.height * coverScale

            g.translate(width / 2.0 + offsetX * width, height / 2.0 + offsetY * height)
            g.rotate(Math.toRadians(rotationDeg.toDouble()))
            g.scale(scale.toDouble(), scale.toDouble())
            g.drawImage(
                img,
                (-drawW / 2.0).roundToInt(),
                (-drawH / 2.0).roundToInt(),
                drawW.roundToInt().coerceAtLeast(1),
                drawH.roundToInt().coerceAtLeast(1),
                null,
            )
        } finally {
            g.transform = saved
        }
    }

    private fun drawTextLayer(
        g: Graphics2D,
        text: String,
        fontSizeSp: Float,
        colorArgb: Int,
        canvasWidth: Int,
    ) {
        if (text.isBlank()) return
        val pxSize = (fontSizeSp * (canvasWidth / 360f)).roundToInt().coerceIn(20, 260)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, pxSize)
        val fm = g.fontMetrics
        val lines = text.lines()
        val lineHeight = fm.height
        val totalH = lineHeight * lines.size
        val startY = -totalH / 2 + fm.ascent

        val fillColor = Color(colorArgb, true)
        val shadowColor = Color(0, 0, 0, 170)

        lines.forEachIndexed { idx, line ->
            val w = fm.stringWidth(line)
            val x = -w / 2
            val y = startY + idx * lineHeight
            g.color = shadowColor
            g.drawString(line, x + 4, y + 4)
            g.color = fillColor
            g.drawString(line, x, y)
        }
    }

    private fun drawCaption(
        g: Graphics2D,
        caption: Caption,
        style: CaptionStyle,
        width: Int,
        height: Int,
    ) {
        val raw = if (style.uppercase) caption.text.uppercase(Locale.getDefault()) else caption.text
        if (raw.isBlank()) return
        val pxSize = (style.sizeFraction * height).roundToInt().coerceIn(24, 160)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, pxSize)
        val fm = g.fontMetrics
        val maxLineWidth = (width * 0.86f).toInt()
        val lines = wrapText(raw, fm, maxLineWidth)
        val lineH = fm.height
        val blockH = lines.size * lineH
        val maxW = lines.maxOfOrNull { fm.stringWidth(it) } ?: 0

        val centerY = (style.yFraction.coerceIn(0.1f, 0.95f) * height).toInt()
        val padX = 28
        val padY = 16
        val boxX = (width - maxW) / 2 - padX
        val boxY = centerY - blockH / 2 - padY
        val boxW = maxW + padX * 2
        val boxH = blockH + padY * 2

        if (style.backgroundArgb != 0) {
            g.color = Color(style.backgroundArgb, true)
            g.fill(RoundRectangle2D.Float(boxX.toFloat(), boxY.toFloat(), boxW.toFloat(), boxH.toFloat(), 24f, 24f))
        }

        val startY = centerY - blockH / 2 + fm.ascent
        g.color = Color(style.colorArgb, true)
        lines.forEachIndexed { i, line ->
            val lx = (width - fm.stringWidth(line)) / 2
            g.drawString(line, lx, startY + i * lineH)
        }
    }

    private fun wrapText(text: String, fm: java.awt.FontMetrics, maxWidth: Int): List<String> {
        val result = mutableListOf<String>()
        for (paragraph in text.lines()) {
            val words = paragraph.split(" ")
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (fm.stringWidth(candidate) <= maxWidth || current.isEmpty()) {
                    current = StringBuilder(candidate)
                } else {
                    result.add(current.toString())
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return result.ifEmpty { listOf(text) }
    }

    suspend fun exportFramePng(
        project: Project,
        timeMs: Long,
        outFile: File,
        clipPreviewImage: BufferedImage? = null,
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            outFile.parentFile?.mkdirs()
            val frame = renderFrame(project, timeMs, clipPreviewImage)
            ImageIO.write(frame, "png", outFile)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Exporta el proyecto completo a MP4 (H.264 + AAC) usando FFmpeg en Linux.
     */
    suspend fun exportVideoMp4(
        project: Project,
        outFile: File,
        clipPreviewImage: BufferedImage? = null,
        onProgress: (Int) -> Unit,
        onLog: (String) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!DesktopMedia.hasCommand("ffmpeg")) {
            return@withContext Result.failure(
                IllegalStateException("FFmpeg no está instalado. Instálalo con: sudo apt install ffmpeg"),
            )
        }
        val durationMs = project.outputDurationMs.coerceAtLeast(1_000L)
        val totalFrames = ((durationMs / 1000.0) * OUT_FPS).roundToInt().coerceAtLeast(1)
        outFile.parentFile?.mkdirs()

        ExportLog.summarizeProject(project, OUT_WIDTH, OUT_HEIGHT).forEach(onLog)
        onLog("Linux FFmpeg: ${OUT_WIDTH}x$OUT_HEIGHT @ ${OUT_FPS}fps ($totalFrames fotogramas)")

        val musicFile = if (project.musicEnabled && project.music != null) {
            DesktopMedia.resolveLocalFile(project.music!!.uri)?.takeIf { it.exists() }
        } else {
            null
        }
        val voiceFile = project.voiceover
            ?.takeIf { it.isUsable }
            ?.let { DesktopMedia.resolveLocalFile(it.activeUri) }
            ?.takeIf { it.exists() }

        val cmd = mutableListOf(
            "ffmpeg", "-y",
            "-f", "rawvideo",
            "-pix_fmt", "argb",
            "-s", "${OUT_WIDTH}x$OUT_HEIGHT",
            "-r", OUT_FPS.toString(),
            "-i", "pipe:0",
        )

        var audioInputIndex = 1
        var musicIndex = -1
        var voiceIndex = -1

        if (musicFile != null) {
            cmd.addAll(listOf("-stream_loop", "-1", "-i", musicFile.absolutePath))
            musicIndex = audioInputIndex++
            onLog("Música: ${musicFile.name} (vol=${"%.2f".format(project.musicVolume)})")
        }
        if (voiceFile != null) {
            cmd.addAll(listOf("-i", voiceFile.absolutePath))
            voiceIndex = audioInputIndex++
            onLog("Voz en off: ${voiceFile.name} (vol=${"%.2f".format(project.voiceover?.volume ?: 1f)})")
        }

        val durationSec = String.format(Locale.US, "%.3f", durationMs / 1000.0)

        when {
            musicIndex >= 0 && voiceIndex >= 0 -> {
                val mVol = String.format(Locale.US, "%.2f", project.musicVolume.coerceIn(0f, 1.5f))
                val vVol = String.format(Locale.US, "%.2f", (project.voiceover?.volume ?: 1f).coerceIn(0f, 1.5f))
                val vDelay = (project.voiceover?.startMs ?: 0L).coerceAtLeast(0L)
                val filter = "[$musicIndex:a]volume=$mVol[m];[$voiceIndex:a]adelay=${vDelay}|${vDelay},volume=$vVol[v];[m][v]amix=inputs=2:duration=first:dropout_transition=2[aout]"
                cmd.addAll(listOf("-filter_complex", filter, "-map", "0:v:0", "-map", "[aout]"))
            }

            musicIndex >= 0 -> {
                val mVol = String.format(Locale.US, "%.2f", project.musicVolume.coerceIn(0f, 1.5f))
                cmd.addAll(listOf("-filter_complex", "[$musicIndex:a]volume=$mVol[aout]", "-map", "0:v:0", "-map", "[aout]"))
            }

            voiceIndex >= 0 -> {
                val vVol = String.format(Locale.US, "%.2f", (project.voiceover?.volume ?: 1f).coerceIn(0f, 1.5f))
                val vDelay = (project.voiceover?.startMs ?: 0L).coerceAtLeast(0L)
                cmd.addAll(
                    listOf(
                        "-filter_complex",
                        "[$voiceIndex:a]adelay=${vDelay}|${vDelay},volume=$vVol[aout]",
                        "-map", "0:v:0",
                        "-map", "[aout]",
                    ),
                )
            }

            else -> {
                cmd.addAll(listOf("-map", "0:v:0", "-an"))
            }
        }

        cmd.addAll(
            listOf(
                "-t", durationSec,
                "-c:v", "libx264",
                "-preset", "veryfast",
                "-crf", "20",
                "-pix_fmt", "yuv420p",
            ),
        )
        if (musicIndex >= 0 || voiceIndex >= 0) {
            cmd.addAll(listOf("-c:a", "aac", "-b:a", "192k"))
        }
        cmd.addAll(listOf("-movflags", "+faststart", outFile.absolutePath))

        try {
            val process = ProcessBuilder(cmd).redirectErrorStream(true).start()
            val stderrBuilder = StringBuilder()
            val logThread = Thread {
                process.inputStream.bufferedReader().forEachLine { line ->
                    stderrBuilder.appendLine(line)
                }
            }.apply {
                isDaemon = true
                start()
            }

            val rowBytes = ByteArray(OUT_WIDTH * OUT_HEIGHT * 4)
            process.outputStream.use { os ->
                for (frameIdx in 0 until totalFrames) {
                    val tMs = (frameIdx * 1000L) / OUT_FPS
                    val frame = renderFrame(project, tMs, clipPreviewImage)
                    val pixels = (frame.raster.dataBuffer as DataBufferInt).data
                    var b = 0
                    for (px in pixels) {
                        rowBytes[b++] = ((px ushr 24) and 0xFF).toByte()
                        rowBytes[b++] = ((px ushr 16) and 0xFF).toByte()
                        rowBytes[b++] = ((px ushr 8) and 0xFF).toByte()
                        rowBytes[b++] = (px and 0xFF).toByte()
                    }
                    os.write(rowBytes)
                    val pct = (((frameIdx + 1) * 100) / totalFrames).coerceIn(1, 99)
                    if (frameIdx % 5 == 0 || frameIdx == totalFrames - 1) {
                        onProgress(pct)
                    }
                }
                os.flush()
            }

            val exit = process.waitFor()
            logThread.join(1_500L)
            if (exit != 0) {
                val tail = stderrBuilder.toString().lines().takeLast(6).joinToString("\n")
                onLog("Error FFmpeg ($exit): $tail")
                return@withContext Result.failure(IllegalStateException("FFmpeg terminó con error $exit"))
            }
            onProgress(100)
            onLog("Exportación completada: ${outFile.absolutePath}")
            Result.success(outFile)
        } catch (e: Exception) {
            onLog("Error: ${e.message}")
            Result.failure(e)
        }
    }
}
