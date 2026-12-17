package es.prometeo.pmdm.ud3.p5;

import android.content.ContentValues;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import es.prometeo.pmdm.ud3.p5.databinding.ActivityMainBinding;

/**
 * E5 · Editor de fotos.
 *  - Nivel 1: botón Elegir con PickVisualMedia (ImageOnly, sin permisos),
 *    carga en dos pasadas con inSampleSize (potencia de 2, lado mayor
 *    < 1080 px, log "E5" del inSampleSize) y Switch "Escala de grises".
 *  - Nivel 2: SeekBar de brillo (-100..100) y contraste (0.5..2.0) con
 *    ColorMatrix (grises con postConcat) dibujado con Canvas/Paint sobre
 *    un Bitmap real; botón Rotar 90° con Matrix.postRotate(90f).
 *  - Reto: SeekBar de calidad (5..100) y Comparar (KB y ms en JPEG, PNG y
 *    WebP, WEBP_LOSSY en API >= R); Guardar en la galería con MediaStore
 *    en Android 10+ (API 29+), carpeta Pictures/UD3.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E5";

    private ActivityMainBinding binding;
    private Bitmap original;
    private Bitmap actual;

    // Nivel 1: selector de fotos del sistema, sin ningún permiso
    private final ActivityResultLauncher<PickVisualMediaRequest> elegirFoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) cargarDesdeUri(uri);
                else Log.d("E5", "No se eligió ninguna foto");
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Nivel 1: Elegir abre el selector de fotos (solo imágenes)
        binding.btnElegir.setOnClickListener(v -> elegirFoto.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));

        // Nivel 1: interruptor de escala de grises
        binding.switchGrises.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Log.d("E5", "Escala de grises: " + isChecked);
            aplicarFiltros();
        });

        binding.seekBrillo.setOnSeekBarChangeListener(listenerDeFiltros());
        binding.seekContraste.setOnSeekBarChangeListener(listenerDeFiltros());
        binding.seekCalidad.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int calidad = Math.max(5, progress);
                binding.txtCalidad.setText("Calidad JPEG/WebP: " + calidad);
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });

        // Nivel 2: rotar 90° el Bitmap
        binding.btnRotar.setOnClickListener(v -> rotar90());
        // Reto: comparar formatos y guardar en la galería
        binding.btnComparar.setOnClickListener(v -> compararFormatos());
        binding.btnGuardar.setOnClickListener(v -> guardarEnGaleria());

        // Imagen de ejemplo incluida en res/drawable-nodpi (no se escala por densidad)
        mostrarNueva(BitmapFactory.decodeResource(getResources(), R.drawable.paisaje));
    }

    private SeekBar.OnSeekBarChangeListener listenerDeFiltros() {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                aplicarFiltros();
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        };
    }

    private int calidadActual() {
        return Math.max(5, binding.seekCalidad.getProgress());
    }

    // ---- Nivel 1: cargar sin agotar la memoria: primero se mide, luego se decodifica reducida ----
    private void cargarDesdeUri(Uri uri) {
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, opciones);
        } catch (IOException e) {
            Log.e(TAG, "No se pudo leer la foto", e);
            return;
        }
        Log.d("E5", "Original: " + opciones.outWidth + "x" + opciones.outHeight + " " + opciones.outMimeType);

        opciones.inSampleSize = muestreo(opciones.outWidth, opciones.outHeight, 1080);
        Log.d("E5", "inSampleSize=" + opciones.inSampleSize
                + " (lado mayor por debajo de 1080 px)");
        opciones.inJustDecodeBounds = false;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            Bitmap bmp = BitmapFactory.decodeStream(in, null, opciones);
            if (bmp != null) mostrarNueva(bmp);
        } catch (IOException e) {
            Log.e(TAG, "No se pudo decodificar la foto", e);
        }
    }

    /** Potencia de 2 que deja el lado mayor por debajo de max píxeles. */
    private static int muestreo(int ancho, int alto, int max) {
        int n = 1;
        while (Math.max(ancho, alto) / n >= max) n *= 2;
        return n;
    }

    // ---- Nivel 2: filtros con ColorMatrix dibujados sobre un Bitmap real ----
    private void aplicarFiltros() {
        if (original == null) return;
        int brillo = binding.seekBrillo.getProgress() - 100;                 // -100..100
        float contraste = 0.5f + binding.seekContraste.getProgress() * 0.01f; // 0.5..2.0
        float desplazamiento = (1f - contraste) * 128f;

        ColorMatrix matrizBrillo = new ColorMatrix(new float[]{
                1, 0, 0, 0, brillo,
                0, 1, 0, 0, brillo,
                0, 0, 1, 0, brillo,
                0, 0, 0, 1, 0});
        ColorMatrix matrizContraste = new ColorMatrix(new float[]{
                contraste, 0, 0, 0, desplazamiento,
                0, contraste, 0, 0, desplazamiento,
                0, 0, contraste, 0, desplazamiento,
                0, 0, 0, 1, 0});

        ColorMatrix combinada = new ColorMatrix();
        combinada.postConcat(matrizBrillo);
        combinada.postConcat(matrizContraste);
        if (binding.switchGrises.isChecked()) {
            ColorMatrix gris = new ColorMatrix();
            gris.setSaturation(0f);
            combinada.postConcat(gris);
        }

        actual = filtro(original, combinada);
        binding.img.setImageBitmap(actual);
        binding.txtBrillo.setText("Brillo: " + (brillo > 0 ? "+" + brillo : "" + brillo));
        binding.txtContraste.setText(String.format(Locale.getDefault(), "Contraste: %.2fx", contraste));
        binding.txtInfo.setText(getString(R.string.info, actual.getWidth(), actual.getHeight(), actual.getByteCount() / 1024));
        Log.d("E5", "Filtro: brillo=" + brillo + " contraste=" + contraste
                + " grises=" + binding.switchGrises.isChecked());
    }

    // Dibuja el resultado sobre un Bitmap real: así, al guardar, se conservan los filtros
    private static Bitmap filtro(Bitmap src, ColorMatrix matriz) {
        Bitmap salida = Bitmap.createBitmap(src.getWidth(), src.getHeight(), Bitmap.Config.ARGB_8888);
        Paint pincel = new Paint();
        pincel.setColorFilter(new ColorMatrixColorFilter(matriz));
        new Canvas(salida).drawBitmap(src, 0f, 0f, pincel);
        return salida;
    }

    // Nivel 2: rotar 90° el Bitmap con Matrix
    private void rotar90() {
        if (original == null) return;
        Matrix matriz = new Matrix();
        matriz.postRotate(90f);
        original = Bitmap.createBitmap(original, 0, 0, original.getWidth(), original.getHeight(), matriz, true);
        aplicarFiltros();
        Log.d("E5", "Bitmap rotado 90°: " + original.getWidth() + "x" + original.getHeight());
    }

    // ---- Reto: comparar JPEG / PNG / WebP en KB y ms ----
    @SuppressWarnings("deprecation")
    private void compararFormatos() {
        if (actual == null) return;
        Bitmap.CompressFormat webp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ? Bitmap.CompressFormat.WEBP_LOSSY : Bitmap.CompressFormat.WEBP;
        Bitmap.CompressFormat[] formatos = {Bitmap.CompressFormat.JPEG, Bitmap.CompressFormat.PNG, webp};
        String[] nombres = {"JPEG", "PNG", "WebP"};
        int[] calidades = {calidadActual(), 100, calidadActual()};   // PNG no tiene pérdida: ignora la calidad

        StringBuilder informe = new StringBuilder("Comparar (" + actual.getWidth() + "x" + actual.getHeight()
                + ", calidad " + calidadActual() + "):\n");
        for (int i = 0; i < formatos.length; i++) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            long t0 = SystemClock.elapsedRealtime();
            actual.compress(formatos[i], calidades[i], baos);
            long ms = SystemClock.elapsedRealtime() - t0;
            informe.append("· ").append(nombres[i]).append(": ")
                    .append(baos.size() / 1024).append(" KB en ").append(ms).append(" ms\n");
        }
        binding.txtInfo.setText(informe.toString().trim());
        Log.d("E5", informe.toString().trim());
    }

    // ---- Reto: guardar en la galería (Android 10+, API 29+) en Pictures/UD3 ----
    private void guardarEnGaleria() {
        if (actual == null) return;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            String mensaje = "Guardar en galería disponible en Android 10+ (API 29+)";
            Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            Log.d("E5", mensaje + " (SDK=" + Build.VERSION.SDK_INT + ")");
            return;
        }
        String nombreArchivo = "UD3_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg";
        ContentValues valores = new ContentValues();
        valores.put(MediaStore.Images.Media.DISPLAY_NAME, nombreArchivo);
        valores.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        valores.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/UD3");
        valores.put(MediaStore.Images.Media.IS_PENDING, 1);

        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, valores);
        if (uri == null) {
            Toast.makeText(this, "No se pudo guardar en la galería", Toast.LENGTH_LONG).show();
            Log.d("E5", "MediaStore.insert devolvió null");
            return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            actual.compress(Bitmap.CompressFormat.JPEG, calidadActual(), out);
        } catch (IOException e) {
            Log.e(TAG, "No se pudo escribir la imagen en la galería", e);
            Toast.makeText(this, "No se pudo guardar en la galería", Toast.LENGTH_LONG).show();
            return;
        }
        valores.clear();
        valores.put(MediaStore.Images.Media.IS_PENDING, 0);
        getContentResolver().update(uri, valores, null, null);
        Toast.makeText(this, "Guardada en Pictures/UD3", Toast.LENGTH_SHORT).show();
        Log.d("E5", "Guardada en la galería (Pictures/UD3): " + uri);
    }

    private void mostrarNueva(Bitmap bmp) {
        original = bmp;
        // Al cargar una foto nueva se restablecen los filtros a neutro
        binding.switchGrises.setChecked(false);
        binding.seekBrillo.setProgress(100);
        binding.seekContraste.setProgress(50);
        aplicarFiltros();
    }
}
