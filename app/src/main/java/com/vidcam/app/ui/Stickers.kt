package com.vidcam.app.ui

data class BuiltInSticker(
    val path: String,
    val label: String,
)

/** Stickers PNG con alfa incluidos en `assets/stickers`. */
val BUILT_IN_STICKER_ITEMS: List<BuiltInSticker> = listOf(
    BuiltInSticker("stickers/heart.png", "Corazón"),
    BuiltInSticker("stickers/star.png", "Estrella"),
    BuiltInSticker("stickers/sparkle.png", "Destello"),
    BuiltInSticker("stickers/fire.png", "Fuego"),
    BuiltInSticker("stickers/bolt.png", "Rayo"),
    BuiltInSticker("stickers/crown.png", "Corona"),
    BuiltInSticker("stickers/trophy.png", "Trofeo"),
    BuiltInSticker("stickers/rocket.png", "Cohete"),
    BuiltInSticker("stickers/party.png", "Fiesta"),
    BuiltInSticker("stickers/thumbs_up.png", "Me gusta"),
    BuiltInSticker("stickers/badge_new.png", "Nuevo"),
    BuiltInSticker("stickers/badge_live.png", "Live"),
    BuiltInSticker("stickers/badge_sale.png", "Oferta"),
    BuiltInSticker("stickers/badge_top.png", "Top"),
    BuiltInSticker("stickers/exclamation.png", "Atención"),
    BuiltInSticker("stickers/question.png", "Pregunta"),
    BuiltInSticker("stickers/arrow.png", "Flecha"),
    BuiltInSticker("stickers/check.png", "Listo"),
    BuiltInSticker("stickers/target.png", "Diana"),
    BuiltInSticker("stickers/play.png", "Play"),
    BuiltInSticker("stickers/music.png", "Música"),
    BuiltInSticker("stickers/mic.png", "Micrófono"),
    BuiltInSticker("stickers/camera.png", "Cámara"),
    BuiltInSticker("stickers/pin.png", "Ubicación"),
    BuiltInSticker("stickers/clock.png", "Reloj"),
    BuiltInSticker("stickers/sun.png", "Sol"),
    BuiltInSticker("stickers/bubble.png", "Globo"),
    BuiltInSticker("stickers/ring.png", "Aro"),
)

val BUILT_IN_STICKERS: List<String> = BUILT_IN_STICKER_ITEMS.map { it.path }

fun stickerAssetUri(path: String): String = "asset://$path"
