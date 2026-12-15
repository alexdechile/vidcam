package com.vidcam.desktop

import com.vidcam.app.model.Caption
import com.vidcam.app.model.LayerKind
import com.vidcam.app.model.OverlayLayer
import com.vidcam.app.model.Project
import com.vidcam.app.ui.BUILT_IN_STICKER_ITEMS
import com.vidcam.app.ui.stickerAssetUri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DesktopRendererTest {

    @Test
    fun loadsAllSharedStickerAssets() {
        assertEquals(28, BUILT_IN_STICKER_ITEMS.size)
        for (item in BUILT_IN_STICKER_ITEMS) {
            val img = DesktopMedia.loadBufferedImage(stickerAssetUri(item.path))
            assertNotNull("Falta el sticker ${item.path} en recursos desktop", img)
            assertEquals(512, img!!.width)
            assertEquals(512, img.height)
        }
    }

    @Test
    fun rendersFrameWithStickerTextAndCaption() {
        val project = Project(
            targetDurationMs = 5_000L,
            layers = listOf(
                OverlayLayer(
                    id = "s1",
                    kind = LayerKind.PNG,
                    uri = stickerAssetUri("stickers/fire.png"),
                    startMs = 0L,
                    endMs = 5_000L,
                ),
                OverlayLayer(
                    id = "t1",
                    kind = LayerKind.TEXT,
                    text = "VidCam Linux",
                    startMs = 0L,
                    endMs = 5_000L,
                    y = 0.25f,
                ),
            ),
            captions = listOf(
                Caption(id = "c1", text = "Hola Linux", startMs = 0L, endMs = 5_000L),
            ),
        )

        val frame = DesktopExporter.renderFrame(project, timeMs = 1_000L, width = 270, height = 480)
        assertEquals(270, frame.width)
        assertEquals(480, frame.height)

        // Verifica que efectivamente se pintaron píxeles distintos de negro puro.
        var nonBlack = 0
        for (y in 0 until frame.height step 4) {
            for (x in 0 until frame.width step 4) {
                if ((frame.getRGB(x, y) and 0x00FFFFFF) != 0) nonBlack++
            }
        }
        assertTrue("Se esperaban píxeles visibles en el fotograma", nonBlack > 50)

        val tmp = File.createTempFile("vidcam-desktop-test", ".png")
        try {
            javax.imageio.ImageIO.write(frame, "png", tmp)
            assertTrue(tmp.length() > 1000L)
        } finally {
            tmp.delete()
        }
    }
}
