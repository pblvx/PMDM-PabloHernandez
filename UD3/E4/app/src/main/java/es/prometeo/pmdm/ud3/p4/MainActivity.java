package es.prometeo.pmdm.ud3.p4;

import android.Manifest;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import es.prometeo.pmdm.ud3.p4.databinding.ActivityMainBinding;

/**
 * E4 · Grabadora de notas de voz.
 *  - Nivel 1: permiso RECORD_AUDIO en tiempo de ejecución siguiendo el
 *    patrón de la demo P4_Camara (RequestPermission), con AlertDialog de
 *    rationale si ya se denegó antes. Si se deniega, mensaje y no cierra.
 *  - Nivel 2: MediaRecorder (MIC, MPEG_4, AAC) a un .m4a en
 *    getExternalFilesDir(DIRECTORY_MUSIC); el mismo botón pasa a "Parar" y
 *    al terminar se muestra nombre + tamaño KB y se habilita "Escuchar...".
 *  - Reto: Handler cada 100 ms con cronómetro y ProgressBar
 *    (getMaxAmplitude, max 32767); stop() antes de 1 s -> RuntimeException,
 *    se borra el archivo y se avisa. En onStop se detiene la grabación.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E4";

    private ActivityMainBinding binding;
    private MediaRecorder recorder;
    private MediaPlayer player;
    private File archivoActual;
    private File ultimaNota;
    private boolean grabando = false;
    private long inicioGrabacion = 0L;

    private final Handler handler = new Handler(Looper.getMainLooper());

    // Reto: cada 100 ms, cronómetro y nivel de amplitud mientras se graba
    private final Runnable actualizador = new Runnable() {
        @Override
        public void run() {
            if (grabando && recorder != null) {
                long transcurrido = System.currentTimeMillis() - inicioGrabacion;
                binding.txtCronometro.setText(formatoCronometro(transcurrido));
                try {
                    int amplitud = recorder.getMaxAmplitude();
                    binding.progressNivel.setProgress(amplitud);
                } catch (IllegalStateException e) {
                    Log.d("E4", "getMaxAmplitude no disponible: " + e.getMessage());
                }
                handler.postDelayed(this, 100);
            }
        }
    };

    // Nivel 1: contrato moderno para pedir RECORD_AUDIO (como en P4_Camara)
    private final ActivityResultLauncher<String> pedirPermiso =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), concedido -> {
                Log.d("E4", "Permiso RECORD_AUDIO concedido: " + concedido);
                if (concedido) {
                    empezarGrabacion();
                } else {
                    // Si se deniega: mensaje visible y Toast. La app NO se cierra.
                    binding.txtEstado.setText(getString(R.string.sin_permiso));
                    Toast.makeText(this, R.string.sin_permiso, Toast.LENGTH_LONG).show();
                    Log.d("E4", "Permiso denegado: no se graba y la app sigue abierta");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.progressNivel.setMax(32767);
        binding.btnGrabar.setText("Grabar");
        binding.btnEscuchar.setEnabled(false);

        binding.btnGrabar.setOnClickListener(v -> {
            if (grabando) {
                pararGrabacion();
            } else {
                alPulsarGrabar();
            }
        });

        binding.btnEscuchar.setOnClickListener(v -> escucharUltimaNota());
    }

    // Nivel 1: al pulsar Grabar, comprobar el permiso antes de grabar
    private void alPulsarGrabar() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            empezarGrabacion();
        } else if (shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            // Ya se denegó antes: explicar con un AlertDialog y luego pedirlo
            mostrarDialogoRationale();
        } else {
            pedirPermiso.launch(Manifest.permission.RECORD_AUDIO);
        }
    }

    private void mostrarDialogoRationale() {
        Log.d("E4", "Mostrando AlertDialog de rationale de RECORD_AUDIO");
        new AlertDialog.Builder(this)
                .setTitle("Permiso de micrófono")
                .setMessage("Para grabar notas de voz necesitamos el permiso de grabación "
                        + "de audio (RECORD_AUDIO). Sin él no se puede usar el micrófono, "
                        + "pero la app seguirá funcionando.")
                .setPositiveButton("Entendido", (dialog, which) -> {
                    Log.d("E4", "Rationale aceptado: pidiendo RECORD_AUDIO");
                    pedirPermiso.launch(Manifest.permission.RECORD_AUDIO);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // Nivel 2: grabar con MediaRecorder a nota_AAAAMMDD_HHMMSS.m4a
    private void empezarGrabacion() {
        liberarPlayer();
        File carpeta = getExternalFilesDir(Environment.DIRECTORY_MUSIC);
        if (carpeta != null && !carpeta.exists()) {
            carpeta.mkdirs();
        }
        String nombre = "nota_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".m4a";
        archivoActual = new File(carpeta, nombre);

        recorder = new MediaRecorder();
        try {
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setOutputFile(archivoActual.getAbsolutePath());
            recorder.prepare();
            recorder.start();
        } catch (IOException | RuntimeException e) {
            Log.d("E4", "No se pudo iniciar la grabación: " + e.getMessage());
            Toast.makeText(this, "No se pudo iniciar la grabación", Toast.LENGTH_SHORT).show();
            try { recorder.release(); } catch (Exception ignored) { }
            recorder = null;
            if (archivoActual.exists()) archivoActual.delete();
            archivoActual = null;
            return;
        }

        grabando = true;
        inicioGrabacion = System.currentTimeMillis();
        binding.btnGrabar.setText("Parar");
        binding.btnEscuchar.setEnabled(false);
        binding.txtEstado.setText("Grabando…");
        binding.txtInfo.setText("Grabando: " + nombre);
        handler.removeCallbacks(actualizador);
        handler.post(actualizador);
        Log.d("E4", "Grabando en " + archivoActual.getAbsolutePath());
    }

    // Nivel 2 + Reto: parar, guardar (o borrar si es demasiado corta)
    private void pararGrabacion() {
        if (!grabando || recorder == null) return;
        grabando = false;
        handler.removeCallbacks(actualizador);
        binding.btnGrabar.setText("Grabar");

        long duracionMs = System.currentTimeMillis() - inicioGrabacion;
        boolean demasiadoCorta = duracionMs < 1000;
        try {
            recorder.stop();
        } catch (RuntimeException e) {
            // Reto: stop() antes de ~1 s lanza RuntimeException (archivo inválido)
            demasiadoCorta = true;
            Log.d("E4", "stop() lanzó RuntimeException: " + e.getMessage());
        } finally {
            try { recorder.release(); } catch (Exception ignored) { }
            recorder = null;
        }

        binding.progressNivel.setProgress(0);
        binding.txtCronometro.setText("0:00");

        if (demasiadoCorta) {
            if (archivoActual != null && archivoActual.exists()) {
                archivoActual.delete();
            }
            binding.txtEstado.setText("Grabación demasiado corta");
            Toast.makeText(this, "Grabación demasiado corta", Toast.LENGTH_SHORT).show();
            Log.d("E4", "Grabación demasiado corta (" + duracionMs + " ms): archivo borrado");
            archivoActual = null;
            binding.btnEscuchar.setEnabled(ultimaNota != null && ultimaNota.exists());
            return;
        }

        long kb = archivoActual.length() / 1024;
        ultimaNota = archivoActual;
        binding.txtInfo.setText("Última nota: " + archivoActual.getName() + " (" + kb + " KB)");
        binding.txtEstado.setText("Grabación guardada");
        binding.btnEscuchar.setEnabled(true);
        Log.d("E4", "Nota guardada: " + archivoActual.getName() + " (" + kb + " KB) en "
                + archivoActual.getAbsolutePath());
    }

    // Nivel 2: escuchar la última nota con MediaPlayer
    private void escucharUltimaNota() {
        if (grabando) return;
        if (ultimaNota == null || !ultimaNota.exists()) {
            Toast.makeText(this, "No hay ninguna nota grabada", Toast.LENGTH_SHORT).show();
            Log.d("E4", "Escuchar pulsado sin nota disponible");
            return;
        }
        try {
            liberarPlayer();
            player = new MediaPlayer();
            player.setDataSource(ultimaNota.getAbsolutePath());
            player.prepare();
            player.setOnCompletionListener(mp -> {
                Log.d("E4", "Escucha terminada");
                liberarPlayer();
                binding.txtEstado.setText("Grabación guardada");
            });
            player.start();
            binding.txtEstado.setText("Escuchando la última nota…");
            Log.d("E4", "Escuchando " + ultimaNota.getAbsolutePath());
        } catch (IOException e) {
            Log.d("E4", "No se pudo escuchar la nota: " + e.getMessage());
            Toast.makeText(this, "No se pudo escuchar la nota", Toast.LENGTH_SHORT).show();
            liberarPlayer();
        }
    }

    private void liberarPlayer() {
        if (player != null) {
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
    }

    private static String formatoCronometro(long ms) {
        long segundosTotales = ms / 1000;
        return String.format(Locale.getDefault(), "%d:%02d",
                segundosTotales / 60, segundosTotales % 60);
    }

    // Reto: si la app pasa a segundo plano, detener la grabación
    @Override
    protected void onStop() {
        super.onStop();
        if (grabando) {
            Log.d("E4", "onStop: deteniendo la grabación en segundo plano");
            pararGrabacion();
        }
        liberarPlayer();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(actualizador);
        if (grabando) pararGrabacion();
        liberarPlayer();
        if (recorder != null) {
            try { recorder.release(); } catch (Exception ignored) { }
            recorder = null;
        }
        super.onDestroy();
    }
}
