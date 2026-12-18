# E2 · Lista de reproducción (P2_Reproductor)

Ejercicio E2 de la UD3: un reproductor con `MediaPlayer` en Java (sin Kotlin)
que reproduce una lista circular de pistas, con barra de progreso, gestión
de errores y un disco que gira mientras suena.

<img src="captura.png" alt="Captura del ejercicio" width="300">

## Niveles completados

- ✅ **Nivel 1 — SeekBar de progreso**
  - Un `Handler` ejecuta una tarea cada **200 ms** que lee
    `player.getCurrentPosition()` y actualiza la `SeekBar` y el tiempo.
  - Al mover la barra con el dedo solo se salta a esa posición cuando
    `fromUser` es `true` (`onProgressChanged` → `player.seekTo(progress)`),
    para no interferir con la actualización automática del Handler.
  - Debajo se muestra el tiempo en formato `mm:ss / mm:ss`
    (p. ej. `01:05 / 03:20`), con `String.format("%02d:%02d", ...)`.

- ✅ **Nivel 2 — Lista circular**
  - Clase `Pista` con `titulo` y `resId`, y una lista con `pista1`, `pista2`,
    `pista3` y `pista_rota`.
  - Botones **Anterior** y **Siguiente** con navegación circular
    (`(indice + 1) % total` y `(indice - 1 + total) % total`).
  - Texto con la pista actual: `X/Total · Título` (p. ej. `2/4 · Pista 2`).
  - Paso automático a la siguiente pista en `setOnCompletionListener`.

- ✅ **Reto**
  - Al llegar a `pista_rota.mp3` (archivo dañado a propósito) el fallo se
    captura con `setOnErrorListener` **devolviendo `true`**, y además hay
    `try-catch` (con `IOException`) y comprobaciones de nulos/`estado`
    alrededor de `start()`, `pause()`, `seekTo()` y `getCurrentPosition()`.
    Se muestra un `Toast` de aviso y se salta a la siguiente pista
    (la lista es circular: tras la rota vuelve a `pista1`), sin que la
    app se cierre.
  - La imagen del disco se anima con `ObjectAnimator` sobre
    `View.ROTATION`, con `LinearInterpolator` y repetición infinita
    (`ValueAnimator.INFINITE`), girando **solo mientras suena**:
    `resume()`/`start()` al reproducir y `pause()` al pausar, completar
    o producirse un error.
  - La pista actual se conserva al girar la pantalla guardando el índice
    (y la posición) con `onSaveInstanceState()` (`pista_actual`,
    `posicion_actual`) y restaurándolo en `onCreate()`.
  - Logs con `Log.d("E2", ...)` en cambios de estado, navegación, errores
    y restauración tras el giro.

## ¿Qué pasa si `onError` devuelve `false`?

Si el `OnErrorListener` devuelve `false`, el error **no se considera
gestionado**: tras llamar a `onError`, Android llama también a
`onCompletionListener`. En este reproductor eso haría que, además del
`Toast`, se disparara el paso automático a la siguiente pista por
`onCompletion`. Devolviendo `true` el error queda gestionado, no se llama a
`onCompletion` y es nuestro propio código quien decide qué hacer (mostrar
el aviso y saltar a la siguiente pista de forma controlada).

## Cómo probarlo

1. Abrir la carpeta en Android Studio (File › Open) y ejecutar **app**.
2. Pulsar **Play**: la barra y el tiempo avanzan cada 200 ms y el disco gira.
   Arrastrar la barra: solo salta cuando `fromUser` es `true`.
3. Pulsar **Siguiente**/**Anterior**: la lista es circular y el texto cambia
   (`1/4 · Pista 1` → `2/4 · Pista 2`…).
4. Dejar que una pista termine (o llegar a la última buena): pasa sola a la
   siguiente. Al llegar a **Pista rota** aparece el `Toast` de error y salta
   automáticamente a `Pista 1`, sin cerrar la app.
5. Girar la pantalla mientras suena: la pista actual (y la posición) se
   restauran gracias a `onSaveInstanceState()`.
6. Logcat con el filtro `tag:E2` muestra cada paso.

## Nota sobre los archivos de sonido

El proyecto traía `pista1.mp3` y `pista_rota.mp3` (dañada a propósito). Se
han añadido `pista2.mp3` y `pista3.mp3` en `res/raw` a partir de `pista1.mp3`
para completar la lista de 4 pistas pedida en el Nivel 2.

## Fuentes oficiales

- [Android Developers · MediaPlayer (referencia y diagrama de estados)](https://developer.android.com/reference/android/media/MediaPlayer)
- [Android Developers · MediaPlayer overview](https://developer.android.com/media/platform/mediaplayer)
- [Android Developers · Animación de propiedades](https://developer.android.com/develop/ui/views/animations/prop-animation)
