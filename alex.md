# Alex — resumen personal

## Último Realizado

- **2026-12-14**: Versión Linux Desktop (`:desktop` Compose Multiplatform + módulo compartido `:core`) sin romper Android:
  1. **Módulo compartido `:core`**:
     - Se extrajeron 27 archivos Kotlin puros de JVM (`model/`, `model/scheme/`, DSP de audio `PcmDsp`/`Rnnoise`/`VoiceDoublerEngine`/`VoiceoverProcessor`/`WavFile`, `ProjectStore`, `SchemeStore`, `UndoHistory`, `ExportLog`, `Stickers`, `TimeUtils`) manteniendo exactamente los mismos paquetes para que `:app` (Android) siga intacto.
  2. **Aplicación de escritorio Linux (`:desktop` — VidCam Studio)**:
     - UI en Compose for Desktop + Material 3 oscuro con 3 paneles: herramientas/medios a la izquierda, lienzo 9:16 interactivo con arrastrar/play/scrubber al centro e inspector a la derecha.
     - Comparte los 28 stickers PNG directo desde `app/src/main/assets` sin duplicar archivos, soporta pegar stickers/imágenes del portapapeles (`Ctrl+V`), proyectos JSON compatibles con Android (`~/.local/share/vidcam/projects`), esquemas por etapas, grabación de voz en off vía `TargetDataLine` (48 kHz mono) + doblaje, música local o por URL con `yt-dlp`, subtítulos y exportación real a **PNG 1080×1920** y **MP4 H.264/AAC vía FFmpeg** (`~/Videos/VidCam`).
  3. **CI paralelo en GitHub Actions (`.github/workflows/ci.yml`)**:
     - Nuevo job `desktop-linux` que ejecuta `:core:test`, `:desktop:test` y empaqueta el instalador nativo `.deb` (`vidcam-linux-deb`) junto al build habitual de Android.

- **2026-12-14**: Eliminación del asistente IA on-device, 21 stickers nuevos (28 en total) y soporte para stickers/GIFs/emojis del teclado:
  1. **Limpieza completa de IA on-device**:
     - Se eliminaron `OnDeviceAiEngine`, `LocalAiModelStore`, `OnDeviceAiSheet`, sus tests unitarios, la dependencia `com.google.mediapipe:tasks-genai` en `gradle/libs.versions.toml` / `app/build.gradle.kts`, y el botón "IA" en `EditorScreen` / `EditorViewModel`.
  2. **Catálogo ampliado a 28 stickers integrados (`Stickers.kt` y `assets/stickers/`)**:
     - Se generaron 21 stickers PNG 512×512 con alfa y contorno blanco (fuego, rayo, corona, trofeo, cohete, fiesta, me gusta, NUEVO, LIVE, OFERTA, TOP, atención, pregunta, diana, play, música, micrófono, cámara, ubicación, reloj y sol) y se reorganizó `StickerPickerDialog` en una grilla visual de 4 columnas con nombres en español.
  3. **Stickers, GIFs y emojis directo desde el teclado (`StickerPickerDialog`)**:
     - Se incorporó un campo con `ViewCompat.setOnReceiveContentListener` (`image/*`) y `InputConnectionCompat.createWrapper` para aceptar stickers de Gboard/Samsung/SwiftKey, Emoji Kitchen y GIFs animados directo como capa PNG/GIF, además del botón **"Usar"** para insertar emojis escritos como capa de texto.

- **2026-11-15**: Asistente de IA on-device 100% offline con Google AI Edge (`com.google.mediapipe:tasks-genai`, change OpenSpec `add-on-device-ai-edge`):
  1. **Dependencia ligera sin pesos en la APK (`gradle/libs.versions.toml`, `app/build.gradle.kts`)**:
     - Se integró `com.google.mediapipe:tasks-genai:0.10.35` manteniendo la APK liviana; los modelos `.task` o `.litertlm` se cargan externamente desde el almacenamiento del dispositivo.
  2. **Gestor de modelos locales (`LocalAiModelStore`)**:
     - Valida extensiones `.task` y `.litertlm`, copia el archivo seleccionado vía Storage Access Framework (`OpenDocument`) al almacenamiento interno privado (`filesDir/models/`), persiste la ruta activa y reemplaza modelos anteriores para evitar acumulación de gigabytes.
  3. **Motor de inferencia bajo demanda (`OnDeviceAiEngine`)**:
     - Envuelve `LlmInference` en `Dispatchers.IO` con carga perezosa al generar, protección de ABI (`arm64-v8a`) y captura segura de errores nativos, y `release()` para liberar RAM.
  4. **Integración en editor y gestión de RAM (`EditorViewModel`, `OnDeviceAiSheet`, `EditorScreen`)**:
     - Botón **"IA"** en la barra de herramientas del editor que abre `OnDeviceAiSheet` con estado vacío guiado, presets rápidos (*Titular corto*, *Guion voice-over*, *Gancho / subtítulo*), vista previa e inserción directa como capa de texto o copiado al portapapeles.
     - Liberación automática del motor de IA (`releaseAiEngine()`) al cerrar la hoja del asistente, al destruir el ViewModel y antes de iniciar cualquier exportación MP4 o PNG.
  5. **Cómo cargar un modelo en el teléfono**:
     - Descarga o transfiere un modelo compatible Gemma en formato `.task` o `.litertlm` (por ejemplo desde Google AI Edge / Hugging Face LiteRT) a la carpeta `Descargas` del dispositivo `arm64-v8a`.
     - En el editor de VidCam pulsa **IA** → **Seleccionar .task / .litertlm** y elige el archivo; quedará registrado localmente para usarlo sin conexión.

- **2026-11-09**: Sincronización profesional de Voice Over: reproducción automática desde el inicio y pausa/reanudación bidireccional vídeo-voz:
  1. **Arranque sincronizado desde 0 ms**:
     - Al presionar *"Grabar"* o *"Regrabar"* en `VoiceoverSheet`, se dispara `voiceRestartSignal`, el reproductor de vídeo (`videoPlayer`) y el de música (`musicPlayer`) rebobinan a 0 y arrancan la reproducción de inmediato (`play()`).
     - En proyectos de imágenes fijas sin clips de vídeo (`clips.isEmpty()`), el reloj de animación (`stillPositionMs`) se reinicia a 0 ms para comenzar desde el primer instante.
  2. **Pausa y reanudación en el motor de audio (`VoiceoverRecorder`)**:
     - Nuevos métodos `pause()` y `resume()` y flags `paused`/`isPaused`. Mientras la grabación está en pausa, se siguen leyendo las muestras del hardware para evitar desbordes de buffer pero se descartan antes de escribir al PCM, enviando nivel 0f.
     - Al reanudar, la escritura al archivo de audio continúa en el mismo flujo sin saltos ni desincronización.
  3. **Control y temporizador elástico en `EditorViewModel`**:
     - Estados reactivos `_voicePaused` y `voicePaused` expuestos como `StateFlow<Boolean>`.
     - Funciones `pauseVoiceoverTake()`, `resumeVoiceoverTake()` y `toggleVoiceoverPause()`.
     - El job de parada automática (`voiceStopJob`) ahora acumula tiempo activo real en pasos de 50 ms únicamente cuando no está pausado (`!_voicePaused.value`), permitiendo pausas libres de cualquier duración sin que la toma se cierre prematuramente.
  4. **Sincronización del reproductor en `EditorScreen` (`TimelinePreview`)**:
     - Observa `voiceRecording` y `voicePaused`: si el locutor pausa, el vídeo (`videoPlayer.pause()`) y la música (`musicPlayer.pause()`) se detienen en seco en el fotograma exacto; en proyectos solo con PNG el reloj `stillPositionMs` se congela.
     - Al continuar la grabación, el vídeo, la música y el reloj de still reanudan automáticamente (`videoPlayer.play()`, `musicPlayer.play()`).
  5. **Controles dedicados en `VoiceoverSheet`**:
     - Durante la toma activa se muestran los botones *"Pausar" / "Continuar"* y *"Detener"*.
     - El cronómetro de tiempo transcurrido (`elapsedMs`) se congela durante la pausa y el texto de estado indica `"(Pausa)"`.

- **2026-11-09**: Límite de duración extendido a 5 minutos, clips importados íntegros y exportación de fotograma PNG en alta calidad (change OpenSpec `extend-duration-limit`):
  1. **Límite base a 5 minutos (`MAX_DURATION_MS = 300_000L`)**:
     - Se elevó la constante global de 30 s a 300 s (5 minutos) para grabaciones de cámara, proyectos de imágenes fijas y presupuesto del timeline.
     - Selector de duración (`TARGET_DURATIONS_MS`) ampliado con opciones legibles de `1 min` y `5 min` (`5 s`, `10 s`, `15 s`, `30 s`, `1 min`, `5 min`).
  2. **Vídeos importados y compartidos con duración íntegra**:
     - En `EditorViewModel.addClip`, parámetro `isImported = true` que omite el recorte forzoso para vídeos de la galería o compartidos vía Intent, permitiendo alojar clips largos con su `sourceDurationMs` completo.
     - `updateTrim` y `setClipSpeed` usan presupuesto elástico (`maxOf(MAX_DURATION_MS, others + clipDuration)`) para navegar y editar metrajes largos sin recortarlos artificialmente.
  3. **Exportación de fotograma PNG de máxima calidad (`FrameExporter`)**:
     - Renderizador que compone fondo, ventana de vídeo con filtro de color, capas (PNG/GIF/texto) con transformaciones y subtítulos quemados sobre lienzo `ARGB_8888` a resolución completa (1080x1920).
     - Guardado sin pérdida (`Bitmap.CompressFormat.PNG, 100`) en `Pictures/VidCam` vía `GallerySaver.saveImageToGallery` y soporte para compartir (`ShareUtils.shareImage`).
     - Botón "Fotograma PNG" incorporado en `ExportPreviewDialog` junto a la exportación de "Vídeo MP4".
  4. **Pruebas y avisos**:
     - Actualizados los avisos del editor a "Límite de 5 min alcanzado" y suites de pruebas unitarias en `TargetDurationTest` y `TimelineMathTest`.

- **2026-11-09**: Doblaje automático y generador de murmullo multi-voz (change OpenSpec `add-voice-doubler-and-murmur`):
  1. **Modelo de datos y presets (`VoiceDoublerConfig` y `VoiceDoublerPreset`)**: modos de 1 toque (`Normal/Desactivado`, `Doble Grave` a -12 semitonos para voz cinematográfica, `Doble Agudo` a +12 semitonos, `Estudio ADT` con micro-delay y micro-detune, `Murmullo` con 4 capas desfasadas para efecto multitud/cuchicheo, y `Personalizado`) con persistencia JSON retrocompatible en `VoiceoverTrack`.
  2. **Motor DSP granular en Kotlin (`VoicePitchShifter` y `VoiceDoublerEngine`)**: modulación tonal (-12 a +12 semitonos) y cents sin distorsión de fase ni clics mediante doble retardo cruzado OLA, retardo temporal escalonado (10..80 ms), mezcla ponderada y compresión/normalización suave anti-clipping (-1 dBFS).
  3. **Cadena no destructiva en `VoiceoverProcessor`**: síntesis a partir de la señal limpia existente sin reejecutar RNNoise ni alterar la grabación cruda original.
  4. **Controles en Compose (`VoiceoverSheet`)**: chips horizontales para selección inmediata y acordeón expandible con sliders granulares (voces 1..5, semitonos, retardo y mezcla), reflejado instantáneamente en la vista previa del editor y en la exportación final MP4 con ducking preservado.

- **2026-11-09**: Vinculación interactiva y flexible de esquemas y objetos existentes (v1.11.0, change OpenSpec `add-scheme-slot-binding`):
  1. **Modelo de vinculación de recursos (`SchemeBinding`)**: desacopla la coreografía abstracta del esquema de las rutas locales (`Uri`), gestionando la asignación de fondos, capas de imagen/GIF, titulares de texto y activación opcional de doblaje (`openVoiceoverOnApply`).
  2. **Auto-mapeo inteligente (`prepareInitialBinding`)**: al abrir una plantilla, detecta automáticamente el fondo actual y las capas PNG existentes en el proyecto para pre-asignarlos en orden cronológico a los slots del esquema, preservando el contenido visual del usuario mientras adopta la coreografía, Ken Burns y animaciones.
  3. **Selección múltiple en lote (`withBatchImages` y `PickMultipleVisualMedia`)**: atajo rápido que permite elegir todas las fotos necesarias para el esquema desde la galería de un solo toque y distribuirlas automáticamente entre el fondo y las ranuras de la plantilla.
  4. **Hoja interactiva en Compose (`SchemeBindingSheet`)**: interfaz flexible con vista integral de slots, checkboxes para omitir ranuras no deseadas, edición in-place de textos, soporte atómico de Deshacer (`UndoHistory`) y switch opcional para lanzar el grabador de doblaje (`VoiceoverSheet`) sincronizado tras aplicar.

- **2026-11-09**: Esquemas de uso y plantillas por etapas (v1.10.0, change OpenSpec `add-usage-schemes`):
  1. **Coreografía por etapas modulares (`UsageScheme` y `SchemeTiming`)**: esquemas definidos con duración total (`totalDurationSec`) y cantidad de etapas (`stagesCount`). Cálculo automático y exacto de intervalos en milisegundos (`startMs`, `endMs`) para elementos que entran en `stageStart` y permanecen hasta el final de `stageEnd`.
  2. **Preset de fábrica estrella ("5 Etapas en Cascada 15s")**: coreografía modular de 15 segundos con fondo continuo animado en paneo (etapas 1..5), Imagen 1 gancho (etapas 1..2: 0s-6s) con Pop y Flotar, Imagen 2 desarrollo (etapas 2..4: 3s-12s) con Deslizar y Pulso, Imagen 3 cierre (etapas 3..5: 6s-15s) con Pop y Vaivén, y audio completo.
  3. **Persistencia atómica y portabilidad JSON (`SchemeStore`)**: guardado, listado y eliminación de esquemas en la carpeta `templates/` sin rutas locales privadas, permitiendo exportar e importar plantillas vía texto JSON compartido.
  4. **Hoja modal en Compose (`SchemesSheet`)**: interfaz interactiva con diagrama visual de barras de etapas, selector por categorías ("Todos", "De fábrica", "Mis esquemas"), acción "Guardar como esquema" y soporte de Deshacer (`UndoHistory`).

- **2026-11-08**: Ken Burns acelerado, selector de velocidad y nuevas animaciones PNG en fondos y capas (v1.9.0, change OpenSpec `add-png-animations-and-fast-ken-burns`):
  1. **Ken Burns acelerado + selector de velocidad (`Normal`, `Rápido`, `Turbo`)**: se aumentó la amplitud de zoom (`36 %` en `Normal`, `50 %` en `Rápido`, `68 %` en `Turbo`) y en velocidades `Rápido`/`Turbo` los tramos largos hacen vaivén continuo ágil para que el movimiento sea dinámico desde el primer segundo.
  2. **Nuevos modos en fondos y capas PNG (`KenBurnsMode` y `PngAnimationPreset`)**: además de `Acercar`, `Alejar` y `Automático`, se sumaron `Paneo`, `Diagonal`, `Pulso` (latido rítmico), `Flotar` (levitación suave), `Vaivén` (péndulo rotacional) y `Temblor` (vibración enérgica), manteniendo en `KenBurnsTransformation` el cálculo de cobertura para que nunca asomen bordes negros.
  3. **Transiciones de entrada y salida en capas (`LayerTransitionPreset`)**: `Pop elástico`, `Deslizar` y `Fundido` (aplicados tanto en la vista previa con `graphicsLayer.alpha` como en la exportación MP4 con `OverlaySettings.setAlphaScale`).
  4. **Grabación de movimiento con el dedo en proyectos solo de PNG**: se habilitó el botón *"Grabar movimiento"* aunque no haya clips de vídeo, sincronizado con el reloj de imágenes fijas (`stillPositionMs`).

- **2026-11-06**: Efecto Ken Burns en imágenes fijas (v1.8.0, change OpenSpec
  `add-ken-burns-effect`):
  1. Cada fondo PNG elige su zoom con chips **Sin zoom / Zoom in / Zoom out /
     Ken Burns auto**; un fondo nuevo entra con el automático, que alterna
     acercar y alejar entre imágenes consecutivas.
  2. El cálculo vive en `model/KenBurnsMath.kt` (zoom del 14 % repartido sobre el
     tramo con suavizado), así que el mismo efecto se ve más rápido en un fondo
     de 4 s y más lento en uno de 20 s: la velocidad la fija la duración.
  3. El desplazamiento se acota a `(escala - 1) / 2`, el margen que deja el
     propio zoom, para que la imagen nunca deje ver los bordes.
  4. La exportación no necesita efectos nuevos: el compositor de Media3 recibe
     escala y ancla por fotograma en `getOverlaySettings`, y también se activa
     cuando el proyecto no tiene clips (el fondo es la pista de vídeo).
  5. Retrocompatible: `BackgroundLayer.kenBurns = NINGUNO` por defecto, con
     tests JVM del cálculo y del JSON.
  6. **v1.8.1**: el fallo "asset loader error" al exportar con imagen fija se
     atacó moviendo el Ken Burns al propio elemento (`MatrixTransformation`) en
     vez de a los ajustes del compositor: sin clips, Media3 usa
     `SingleInputVideoGraph` y nunca crea compositor, así que el zoom no salía.
     Ahora la exportación muestra el código de Media3 y la causa del error.

- **2026-11-02**: Subtítulos con transcripción y mezcla con fundidos y ducking (v1.7.0):
  1. **Subtítulos quemados**: `Caption`/`CaptionStyle` con tiempos absolutos y
     estilo global (tamaño, altura, mayúsculas, fondo). Se dibujan con la misma
     geometría en la vista previa (`CaptionView`) y en el MP4 (`CaptionBitmaps`).
  2. **Transcripción**: hoja `Subs` → "Transcribir voz" manda la toma a un endpoint
     Whisper configurable (`/transcribe` del homelab o API de OpenAI) y crea un
     subtítulo por tramo; sin tiempos, el texto se reparte proporcionalmente.
  3. **Fundidos** de entrada/salida en música y voz con curva smoothstep, y
     **ducking** de la música bajo la voz (umbral −42 dBFS, ataque 60 ms,
     liberación 320 ms). Exportación con `EnvelopeAudioProcessor`; vista previa a
     20 Hz con la misma curva.
  4. **Alineación 16 KB** de `librnnoise_jni.so` (`-Wl,-z,max-page-size=16384`):
     era la única librería del APK a 4 KB, bloqueante en Android 15 y Play.
  5. 27 tests unitarios nuevos (`CaptionMathTest`, `AudioMixMathTest`,
     `TranscriptParserTest`) y change OpenSpec `add-captions-and-audio-mix`.

- **2026-10-31**: Voz en off con aislación de entorno y volumen por pista (v1.6.0):
  1. Botón **"Voz"**: doblaje con la vista previa reproduciéndose, medidor de nivel,
     parada automática al terminar el vídeo, regrabado libre y ajuste de entrada
     (−2 s recorta el comienzo, +5 s la retrasa).
  2. **Aislación de entorno**: RNNoise 0.1.1 vendorizado y compilado por JNI/CMake
     (~128 KB por ABI). La toma se graba cruda a 48 kHz mono con `AudioRecord`
     (fuente `UNPROCESSED`) y se procesa después: paso alto 85 Hz, RNNoise y
     nivelación a −1 dBFS; el interruptor compara limpio/crudo sin regrabar.
  3. **Volumen por pista** (`originalVolume`, `musicVolume`, `VoiceoverTrack.volume`)
     aplicado al exportar con `GainAudioProcessor`: Media3 1.5 no expone volumen en
     `EditedMediaItem` y `AudioMixer.setSourceVolume` no es API pública.
  4. Vista previa con un segundo `ExoPlayer` sincronizado al vídeo; durante la toma
     el monitoreo baja al 25 % para que el altavoz no domine el micrófono.
  5. CI instala NDK 27.0.12077973 + CMake 3.22.1; APK release de 3,6 MB firmado,
     22 tests unitarios nuevos y 2 instrumentados verificados en emulador, y el
     change OpenSpec `add-voiceover`.

- **2026-10-30**: GIF animados, duración de grabación fijada y vídeos solo con PNG (v1.5.0):
  1. `LayerKind.GIF` + `media/GifAnimation`: el GIF se detecta por cabecera (no por el nombre), se rasteriza en hasta 24 fotogramas de 384 px y se elige el fotograma según el tiempo del vídeo, en vista previa y en el MP4.
  2. `Project.targetDurationMs`: chips "Duración" (5/10/15/30 s) que cortan la grabación sola con cronómetro y definen cuánto dura un vídeo sin clips; nunca se pasa de los 30 s del proyecto.
  3. Exportación sin clips: la secuencia de imágenes preparadas (fondos o lienzo negro) hace de pista de vídeo durante la duración fijada, con capas, GIF y música; la vista previa usa un reloj propio y el resumen de exportación ya no espera un fotograma inexistente.
  4. Documentado en OpenSpec (`add-gif-and-still-videos`), README y tests (`GifAnimationTest`, `TargetDurationTest`).

- **2026-10-30**: Recepción de archivos compartidos desde otras apps (v1.4.0):
  1. `MainActivity` con `singleTop` y filtros `SEND`, `SEND_MULTIPLE` y `VIEW`; los archivos que llegan se clasifican por MIME y, si falta, por extensión (`SharedKinds`/`SharedMedia`).
  2. Vídeos entran como clips, imágenes como capas PNG y el primer audio como música del proyecto; todo se copia a `filesDir/media` y se puede deshacer.
  3. Los archivos pendientes esperan en la pantalla de permisos y se incorporan al concederlos; un solo aviso resume el resultado.
  4. Documentado en OpenSpec (`add-shared-file-intake`), README y tests unitarios de clasificación.

- **2026-10-29**: Duración en pantalla de las capas con slider (change OpenSpec
  `add-layer-duration`):
  1. Cada capa (PNG o texto) tiene en "Capas" un slider **"En pantalla"** en
     segundos y otro **"Aparece en"** para el segundo de entrada, acotados a la
     duración real del proyecto (no a los 30 s teóricos).
  2. Reglas de tiempo centralizadas en `model/LayerTiming.kt` (mínimo 0,3 s,
     máximo = lo que queda de vídeo) y usadas por la lista, el diálogo y la vista
     previa; con tests unitarios.
  3. Se revivió `LayerEditDialog`, que era código muerto (`editingLayer` nunca se
     asignaba): ahora hay botón "Editar capa" con los mismos sliders de tiempo
     más tamaño, posición y fuente.
  4. La vista previa de exportación elige un instante donde haya capas visibles e
     informa cuántas se verán, en vez de asumir siempre t=0.
  5. La exportación no necesitó cambios: `LayerBitmapOverlay` ya aplica la ventana
     temporal por fotograma.

- **2026-10-22**: Vista previa de exportación con imagen fija (Opción A):
  1. Diálogo modal `ExportPreviewDialog` al presionar "Exportar", que extrae un fotograma del clip con `MediaMetadataRetriever` y lo renderiza con el fondo PNG, ventana configurada (aspecto, escala, traslación, rotación), filtro de color Compose (`composeColorFilter`), lente ancho y capas superpuestas.
  2. Resumen visual previo con duración, filtro, tipo de ventana y fondo antes de iniciar el render final.
  3. Botones "Exportar ahora" y "Volver a editar" para ajustes rápidos sin esperar la exportación completa.
  4. Generación de release en GitHub Actions y envío del APK a teléfono por `telomando`.

## ¿Qué hace esta App?

**VidCam** es una aplicación Android orientada a la creación y edición rápida de vídeos verticales (≤ 5 min o la duración íntegra de clips importados) con exportación MP4 (H.264/AAC) y fotogramas PNG en alta calidad:
- Grabación de cámara con audio, cambio de cámara y estabilizador.
- Importación de clips de vídeo con duración completa y ajuste de velocidad por clip.
- Biblioteca de música del dispositivo y efectos (p. ej. Shake/temblor).
- Capas interactivas: PNG transparente y textos con Google Fonts, manipulables mediante gestos (arrastrar, escalar, rotar) y grabación de movimiento en el lienzo (animación de posición en tiempo real).
- Fondos PNG a pantalla completa por tramos de tiempo, con efecto Ken Burns de
  zoom (zoom in / zoom out / automático alternado) cuya velocidad depende de la
  duración del vídeo.
- Ventana de vídeo configurable (aspecto 1:1 o 9:16), arrastrable, escalable y girable sobre el fondo.
- Persistencia de proyectos en formato JSON y soporte para Deshacer/Rehacer (Undo/Redo).
- Exportación acelerada a MP4 (H.264/AAC), exportación de fotogramas compuestos PNG en alta definición, guardado directo en galería y diálogo nativo para compartir.

## Stack Técnico

- **Lenguaje y plataforma**: Kotlin 2.0+, Android SDK (minSdk 26, targetSdk 35, compileSdk 35).
- **UI / Frontend**: Jetpack Compose + Material 3 (con Google Fonts descargables).
- **Cámara y captura**: AndroidX CameraX (Camera2Interop, VideoCapture, Recorder).
- **Audio de voz**: `AudioRecord` (PCM 48 kHz mono) + RNNoise 0.1.1 compilado con
  NDK/CMake y puente JNI (`app/src/main/cpp`).
- **Procesamiento de vídeo y exportación**: AndroidX Media3 Transformer + VideoCompositor / Effects.
- **Persistencia**: Kotlinx Serialization JSON.
- **CI / CD**: GitHub Actions (`ci.yml` para validación y `release.yml` para tags `v*`). Minificación y ofuscación con R8/ProGuard.


## Identidad y contacto

- Nombre: **Alex Zamorano** (usuario de WhatsApp y chat más reciente de wacli).
- País: Chile (código móvil +56).
- Email de git local: `alex.zamorano@gmail.comm` (así está configurado a nivel
  de repo; no corregir sin pedirlo).
- GitHub: `alexdechile` (repos como VidCam).
- WhatsApp para envío de builds/artefactos: **+56 9 9221 5761**
  (`56992215761@s.whatsapp.net`). Ojo: `569992215761` (con 9 extra) **no** es
  un móvil chileno válido y no existe en los chats de wacli.
- Otros contactos frecuentes en wacli: `i` = +56993206000 (Iván Zamorano),
  `r` = +56994480523 (Ramón Zamorano).

## Forma de trabajo

- Sigue el flujo de OpenSpec (proposal → design → specs → tasks).
- Los commits en `main` disparan `ci.yml` (lint + unit tests + debug + release +
  androidTest). Los tags `v*` o el dispatch manual disparan `release.yml`.
- No hay `JAVA_HOME` configurado localmente: los builds se hacen en **GitHub
  Actions**. A nivel local solo se edita código; la verificación de compilación
  ocurre en CI.
- Con la versión de Compose del proyecto **no** existe
  `Modifier.offset(Density.(IntSize) -> IntOffset)`; usar `graphicsLayer {}`
  con `size` para centrar y `translationX/Y`. Tampoco hay referencia
  `kotlin.math.toDegrees` (usar `java.lang.Math.toDegrees`).
- Import correcto para el primer gesto: `androidx.compose.foundation.gestures.awaitFirstDown` (no el de `ui.input.pointer`).

## Herramientas

- **wacli.exe**: `C:\Users\alexz\AppData\Local\Programs\wacli\wacli.exe` — CLI
  de WhatsApp; con `send file --file <ruta> --to <JID>` envía APKs.
  - Usa **un solo store**: `C:\Users\alexz\.wacli` (cuenta vinculada
    `56226832189`). `config.yaml` está vacío (`{}`), así que `--store` es
    implícito. No hace falta `--store` en los envíos.
  - `~/.wacli/accounts/personal` era un store **vacío y sin autenticar** creado
    por un `default_account` en el config; daba `not authenticated` en cada
    envío. Se borró el 2026-10-29 y `config.yaml` quedó como `{}`.
  - Diagnosticar con `wacli doctor` (debe decir `AUTHENTICATED true`). Si alguna
    vez sale `false`, hay que revincular: `wacli auth` (QR) o
    `wacli auth --phone <número>` (código de 8 dígitos).
- **telomando** (`…\wacli\telomando` y `.sh`): script Bash que envuelve wacli:
  `telomando <archivo> [atajo|número] [mensaje]`. Atajos `i` / `r`.
- Descargas de CI: `C:\Users\alexz\AppData\Local\Temp\opencode\vidcam-download\`.

## Preferencias

- Comunicación en español.
- Respuestas concisas; explicar qué hace cada comando antes de ejecutarlo.
- No publicar secretos; los secrets de firma (keystore) viven solo en GitHub
  Actions.