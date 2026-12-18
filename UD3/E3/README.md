# E3 · Reproductor de vídeo (P3_Video)

Ejercicio E3 de la UD3: un reproductor de vídeo con Media3 ExoPlayer en Java
(sin Kotlin), con un vídeo local y otro en red, subtítulos y recuperación de
errores.

<img src="captura.png" alt="Captura del ejercicio" width="300">

## Configuración

- Permiso `android.permission.INTERNET` en `AndroidManifest.xml` (necesario
  para el vídeo en red).
- `androidResources { noCompress.add("vtt") }` en `app/build.gradle.kts`
  para que el archivo de subtítulos WebVTT se copie sin comprimir en el APK
  y ExoPlayer pueda leerlo correctamente.

## Niveles completados

- ✅ **Nivel 1 — Vídeo local al abrir**
  - `PlayerView` de Media3 que reproduce `video_prueba.mp4` de `res/raw`
    nada más abrir la app (el reproductor se crea y se prepara en
    `onStart()` con reproducción automática).

- ✅ **Nivel 2 — Lista local + red**
  - Lista de dos vídeos cargada con `setMediaItems(...)`: el local
    (`res/raw`) y el de red de la demo (`BigBuckBunny_320x180.mp4` por HTTPS).
  - Botones **Anterior** y **Siguiente** con `seekToPreviousMediaItem()` y
    `seekToNextMediaItem()`.
  - `TextView` con el título del vídeo actual (`txtTitulo`, desde
    `MediaMetadata.title` en `onMediaItemTransition`) y el estado en español
    en `txtEstado`: **"Cargando…"** (`STATE_BUFFERING`), **"Listo"**
    (`STATE_READY`) y **"Terminado"** (`STATE_ENDED`), a partir de
    `Player.Listener`. Todos los cambios se registran en Logcat con
    `Log.d("E3", ...)` (filtro `tag:E3`).

- ✅ **Reto**
  - Subtítulos `subtitulos.vtt` añadidos al vídeo local con
    `MediaItem.SubtitleConfiguration`: `MimeTypes.TEXT_VTT`, idioma `"es"` y
    `C.SELECTION_FLAG_DEFAULT` para que se muestren por defecto.
  - Si hay un error (`onPlayerError`), se muestra un mensaje comprensible
    según `error.errorCode` (sin conexión, archivo no encontrado, formato no
    compatible, error de códec… junto al `getErrorCodeName()`) y aparece el
    botón **"Reintentar"**, que llama a `prepare()` y `play()`. El botón se
    oculta al volver a estar "Listo".
  - El reproductor se crea en `onStart()` y se libera con `release()` en
    `onStop()`, guardando antes el índice, la posición y si estaba
    reproduciendo. Lo mismo se guarda con `onSaveInstanceState()`
    (`indice_actual`, `posicion_actual`, `reproducir_al_volver`) para
    continuar en el mismo punto al girar la pantalla.

## Secuencia de estados de Logcat (pegar aquí)

Pega aquí la secuencia de estados de tu Logcat (filtro `tag:E3`) al abrir la
app y reproducir, por ejemplo:

```
Estado › Cargando…
Estado › Listo
¿Reproduciendo? true
Estado › Terminado
```

Sustituye el bloque anterior por la salida real que obtengas al ejecutarla
(abrir app, cambiar de vídeo con Anterior/Siguiente, error en modo avión y
pulsar Reintentar, girar la pantalla…).

## Cómo probarlo

1. Abrir la carpeta en Android Studio (File › Open) y ejecutar **app**: el
   vídeo local empieza a sonar con subtítulos en español.
2. Pulsar **Siguiente**: cambia al vídeo en red; **Anterior** vuelve al local.
3. Girar la pantalla: la reproducción continúa en el mismo punto.
4. Activar el modo avión, ir al vídeo en red y pulsar Reintentar sin red:
   aparece el mensaje de error según `errorCode` y el botón **Reintentar**;
   al desactivar el modo avión y pulsarlo, el vídeo se recupera.
5. Logcat con el filtro `tag:E3` muestra cada cambio de estado.

## Fuentes oficiales

- [Android Developers · Media3 ExoPlayer: primeros pasos](https://developer.android.com/media/media3/exoplayer/hello-world)
- [Android Developers · Media3 ExoPlayer: eventos del reproductor](https://developer.android.com/media/media3/exoplayer/listening-to-player-events)
- [Android Developers · Media3 ExoPlayer: listas de reproducción](https://developer.android.com/media/media3/exoplayer/playlists)
- [Android Developers · Media3 ExoPlayer: formatos admitidos](https://developer.android.com/media/media3/exoplayer/supported-formats)
- [Android Developers · Versiones de Media3](https://developer.android.com/jetpack/androidx/releases/media3)
