# E1 · Botonera de sonidos (P1_Sonidos)

Ejercicio E1 de la UD3: una botonera de efectos con SoundPool y una pista de
música con MediaPlayer, en Java (sin Kotlin).

<img src="captura.png" alt="Captura del ejercicio" width="300">

## Niveles completados

- ✅ **Nivel 1 — Efectos con SoundPool**
  - Tres botones grandes (`layout_height="90dp"`, al menos 80dp) para
    `efecto_beep`, `efecto_boing` y `efecto_tambor`.
  - Un único `SoundPool` creado con `setMaxStreams(8)`, suficiente para que
    los efectos se solapen al pulsar rápido.
  - Carga asíncrona controlada con `setOnLoadCompleteListener`: se cuentan
    los efectos listos (`Efectos listos: x/3`) y no se reproduce nada hasta
    que los 3 están cargados.

- ✅ **Nivel 2 — Música con MediaPlayer**
  - Un botón Play/Pausa para `pista2.mp3` con `MediaPlayer` en bucle
    (`setLooping(true)`): al terminar, la pista vuelve a empezar sola.
  - Una `SeekBar` de 0 a 100 para el volumen de la música: en
    `onProgressChanged` se calcula `v` y se aplica con `setVolume(v, v)`,
    mostrando el porcentaje en un `TextView` (`Volumen música: N%`).

- ✅ **Reto**
  - Una segunda `SeekBar` para la velocidad de los efectos, de 0.5x a 2.0x
    (progress 0–150 → `0.5 + progress * 0.01`). El valor se pasa como último
    parámetro (rate) de `SoundPool.play(...)` y también se muestra en un
    `TextView`.
  - Un interruptor **"Silencio"** (`Switch`) que silencia tanto los efectos
    (volumen 0 al reproducirlos) como la música (`setVolume(0f, 0f)`),
    y restaura el volumen anterior al desactivarlo.
  - El `SoundPool` y el `MediaPlayer` se crean/cargan en `onStart()` y se
    liberan con `release()` en `onStop()` (también se liberan en `onDestroy()`
    por seguridad, con comprobación de nulos).
  - Logs con `Log.d("E1", ...)` en creación, carga, reproducción, volumen,
    velocidad, silencio y liberación de recursos.

## Qué hace `setMaxStreams()`

`setMaxStreams(n)` indica el **número máximo de sonidos simultáneos** que el
`SoundPool` puede reproducir a la vez. Con `setMaxStreams(8)` pueden sonar
hasta 8 streams a la vez, por lo que al pulsar los botones muy rápido los
efectos se **solapan** en lugar de cortarse. Si se supera el máximo, el
sonido nuevo solo suena si tiene suficiente prioridad para sustituir a uno
en curso (los de menor prioridad se detienen). Sin streams libres, los
efectos parecerían no responder al pulsar rápido.

## Cómo probarlo

1. Abrir la carpeta en Android Studio (File › Open) y ejecutar **app**.
2. Pulsar los tres efectos varias veces seguidas: se solapan (máx. 8 a la vez).
3. Mover la SeekBar de velocidad: los efectos suenan más lentos/rápidos.
4. Pulsar **Play/Pausa**: la pista `pista2.mp3` suena en bucle y el botón
   cambia su texto; mover la SeekBar de volumen cambia el volumen y el %.
5. Activar **Silencio**: deja de oírse todo (efectos y música).
6. Pasar la app a segundo plano y volver: en el Logcat (filtro `tag:E1`) se
   ve la liberación en `onStop()` y la nueva creación en `onStart()`.

## Nota sobre los archivos de sonido

El proyecto traía `res/raw/pista1.mp3` y no existía `pista2.mp3`, así que se
ha añadido `pista2.mp3` en `res/raw` a partir de la pista existente para
cumplir el Nivel 2. Los efectos usados son `efecto_beep.wav`,
`efecto_boing.wav` y `efecto_tambor.wav`.

## Fuentes oficiales

- [Android Developers · MediaPlayer overview](https://developer.android.com/media/platform/mediaplayer)
- [Android Developers · SoundPool (referencia)](https://developer.android.com/reference/android/media/SoundPool)
- [Android Developers · AudioAttributes (referencia)](https://developer.android.com/reference/android/media/AudioAttributes)
- [Android Developers · Formatos multimedia admitidos](https://developer.android.com/media/platform/supported-formats)
