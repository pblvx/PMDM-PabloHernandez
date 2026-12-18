# E4 · Grabadora de notas de voz (P4_Camara)

Ejercicio E4 de la UD3: una grabadora de notas de voz con `MediaRecorder`
en Java (sin Kotlin). Reutiliza como referencia el patrón de permisos de la
demo de cámara de esta misma carpeta (`ActivityResultContracts.RequestPermission`).

<img src="captura.png" alt="Captura del ejercicio" width="300">

## Niveles completados

- ✅ **Nivel 1 — Permiso RECORD_AUDIO**
  - `android.permission.RECORD_AUDIO` declarado en `AndroidManifest.xml`.
  - Al pulsar **Grabar** se comprueba el permiso con
    `ContextCompat.checkSelfPermission(...)`. Si ya se denegó antes
    (`shouldShowRequestPermissionRationale(...)` devuelve `true`), se muestra
    un `AlertDialog` explicando para qué se necesita el micrófono y, al
    aceptarlo, se pide con
    `ActivityResultContracts.RequestPermission()`. Si se deniega, se muestra
    un mensaje (en pantalla y con `Toast`) y **la app no se cierra**.

- ✅ **Nivel 2 — Grabación y escucha**
  - Al grabar se guarda en
    `getExternalFilesDir(Environment.DIRECTORY_MUSIC)` con nombre
    `nota_AAAAMMDD_HHMMSS.m4a` (p. ej. `nota_20261217_183045.m4a`), usando
    `MediaRecorder` con `MIC`, formato `MPEG_4` y códec `AAC`.
  - El mismo botón cambia de **"Grabar"** a **"Parar"**.
  - Al parar se muestra el nombre y el tamaño en KB, y se habilita el botón
    **"Escuchar la última nota"**, que reproduce la nota con `MediaPlayer`.

- ✅ **Reto**
  - Mientras graba, un `Handler` actualiza cada **100 ms** un cronómetro
    (`m:ss`, p. ej. `0:07`) y una `ProgressBar` horizontal alimentada con
    `getMaxAmplitude()` (máximo 32767, el de 16 bits).
  - Si se para antes de 1 segundo, se atrapa la `RuntimeException` de
    `stop()` (y se comprueba la duración), se **borra el archivo** y se
    avisa con **"Grabación demasiado corta"**.
  - Si la app pasa a segundo plano (`onStop()`), la grabación se detiene
    (y el `MediaPlayer` se libera).
  - Logs con `Log.d("E4", ...)` en permiso, inicio/fin de grabación, errores
    y reproducción.

## Ruta del archivo en Device Explorer

Las notas se guardan en la carpeta propia de la app (no necesitan permiso de
almacenamiento y se borran al desinstalar). Para verlas: View › Tool Windows
› Device Explorer, y pega aquí la ruta real de tu grabación:

```
Ruta en Device Explorer:
<pegar aquí, por ejemplo: /sdcard/Android/data/es.prometeo.pmdm.ud3.p4/files/Music/nota_AAAAMMDD_HHMMSS.m4a>
```

## Cómo probarlo

1. Abrir la carpeta en Android Studio (File › Open) y ejecutar **app**.
2. Pulsar **Grabar**: la primera vez pediré el permiso de micrófono; si lo
   deniegas y vuelves a pulsar, aparecerá primero el diálogo explicativo.
3. Hablar unos segundos: el cronómetro avanza (`0:07`…) y la barra de nivel
   se mueve con la voz. Pulsar **Parar**.
4. Comprobar que aparece **nombre + tamaño en KB** y pulsar
   **Escuchar la última nota** para oírla.
5. Pulsar Grabar y Parar enseguida (< 1 s): sale **"Grabación demasiado
   corta"** y el archivo se borra. Empezar a grabar y pasar a segundo plano:
   `onStop()` detiene la grabación.
6. En Device Explorer, abrir la ruta indicada arriba para ver el `.m4a`.
7. Logcat con el filtro `tag:E4` muestra cada paso.

## Fuentes oficiales

- [Android Developers · MediaRecorder (referencia)](https://developer.android.com/reference/android/media/MediaRecorder)
- [Android Developers · Solicitar permisos en tiempo de ejecución](https://developer.android.com/training/permissions/requesting)
- [Android Developers · Almacenamiento específico de la app](https://developer.android.com/training/data-storage/app-specific)
- [Android Developers · MediaPlayer (referencia)](https://developer.android.com/reference/android/media/MediaPlayer)
