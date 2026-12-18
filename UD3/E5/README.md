# E5 · Editor de fotos (P5_Imagenes)

Ejercicio E5 de la UD3: un editor de fotos en Java (sin Kotlin en la app)
que elige una imagen del sistema, la reduce, le aplica brillo/contraste y
escala de grises, la rota, compara formatos de compresión y la guarda en la
galería. Se mantiene el diseño base de la demo (imagen arriba, información
debajo y controles), adaptado a los controles del ejercicio.

<img src="captura.png" alt="Captura del ejercicio" width="300">

## Niveles completados

- ✅ **Nivel 1**
  1. Botón **Elegir** que abre el selector de fotos del sistema con
     `ActivityResultContracts.PickVisualMedia` e
     `ImageOnly.INSTANCE` (sin pedir ningún permiso).
  2. Carga en **dos pasadas**: primero `inJustDecodeBounds = true` para
     medir, después decodificación con `inSampleSize` potencia de 2 para
     que el lado mayor quede **por debajo de 1080 px**. El `inSampleSize`
     usado se imprime en Logcat con tag **`E5`**
     (`inSampleSize=N (lado mayor por debajo de 1080 px)`).
  3. Interruptor **`Switch` "Escala de grises"** que activa/desactiva el
     filtro de grises en directo.

- ✅ **Nivel 2**
  1. Dos `SeekBar`: **brillo** (−100 a 100) y **contraste** (0.5x a 2.0x),
     que actualizan la imagen al moverlas usando `ColorMatrix` y aplicando
     también la escala de grises con `postConcat` cuando está activa. El
     resultado se dibuja sobre un **Bitmap real** con `Canvas` y `Paint`,
     de modo que al guardar se conservan los filtros aplicados.
  2. Botón **Rotar 90°** que rota el `Bitmap` con `new Matrix()` y
     `postRotate(90f)`.

- ✅ **Reto**
  1. `SeekBar` de **calidad** (5 a 100) y botón **Comparar**, que muestra en
     pantalla los KB y los milisegundos que tarda comprimir la imagen
     actual en **JPEG, PNG y WebP** (con `WEBP_LOSSY` si SDK ≥ R y `WEBP` en
     versiones menores). Rellena la tabla con tus medidas al probarlo.
  2. Botón **Guardar** que en Android 10+ (API 29+) guarda la imagen
     editada en la **galería** del dispositivo, carpeta **`Pictures/UD3`**,
     usando `MediaStore` (`RELATIVE_PATH` + `IS_PENDING`).

## Comparativa de formatos (rellenar al probar)

Imagen actual: ____ x ____ px · Calidad JPEG/WebP: ____

| Formato | KB | ms |
| --- | --- | --- |
| JPEG |63|12|
| PNG |1389|309|
| WebP |67|78|

_Nota: PNG es sin pérdida e ignora la calidad (100); por eso suele ocupar
mucho más. JPEG y WebP sí dependen de la calidad elegida._

## ¿Qué formato usaría y por qué?

- **Para una galería de fotos: WebP con pérdida.** A igual calidad
  percibida ocupa bastante menos que JPEG (habitualmente un 25–35 % menos),
  lo que ahorra espacio y ancho de banda al compartir/sincronizar, y Android
  lo admite de forma nativa para mostrar y codificar. JPEG seguiría siendo
  la opción si se necesitara compatibilidad máxima fuera de Android
  (impresión, webs y herramientas antiguas), pero dentro de una app Android
  prefiero WebP con pérdida para la galería.

- **Para un icono con transparencia: PNG.** Es sin pérdida y soporta canal
  alfa (transparencia) con bordes perfectos, algo clave en iconos pequeños
  donde cualquier artefacto de compresión se nota. Además todo el ecosistema
  de diseño (editores, pipelines de assets) lo genera y lo acepta sin
  problemas. WebP sin pérdida también tiene alfa y ocuparía algo menos, pero
  PNG es la opción más universal y segura para iconos.

## Cómo probarlo

1. Abrir la carpeta en Android Studio (File › Open) y ejecutar **app**:
   aparece la imagen de ejemplo (`paisaje.jpg`).
2. Pulsar **Elegir** y escoger una foto grande del sistema: en Logcat
   (`tag:E5`) se ve su tamaño original y el `inSampleSize` aplicado.
3. Mover las SeekBar de **brillo/contraste**, activar **Escala de grises** y
   pulsar **Rotar 90°**: la imagen se actualiza en directo.
4. Ajustar la **calidad** y pulsar **Comparar**: completa la tabla de arriba
   con KB/ms de JPEG, PNG y WebP.
5. Pulsar **Guardar** (Android 10+): la imagen editada aparece en la galería
   en `Pictures/UD3` (compruébalo en la app de Fotos).

La imagen `paisaje.jpg` incluida en `res/drawable-nodpi` es de uso libre.

## Fuentes oficiales

- [Android Developers · Cargar mapas de bits grandes de forma eficiente](https://developer.android.com/topic/performance/graphics/load-bitmap)
- [Android Developers · Selector de fotos (Photo Picker)](https://developer.android.com/training/data-storage/shared/photopicker)
- [Android Developers · ColorMatrix (referencia)](https://developer.android.com/reference/android/graphics/ColorMatrix)
- [Android Developers · Bitmap.CompressFormat (referencia)](https://developer.android.com/reference/android/graphics/Bitmap.CompressFormat)
- [Android Developers · Guardar imágenes en la galería con MediaStore](https://developer.android.com/training/data-storage/shared/media)
- [Android Developers · Formatos multimedia admitidos](https://developer.android.com/media/platform/supported-formats)
