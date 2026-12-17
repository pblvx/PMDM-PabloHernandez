package es.prometeo.pmdm.ud3.p2;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.SeekBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import es.prometeo.pmdm.ud3.p2.databinding.ActivityMainBinding;

/**
 * E2 · Lista de reproducción.
 *  - Nivel 1: SeekBar sincronizada con un Handler (cada 200 ms) y tiempo mm:ss.
 *  - Nivel 2: lista circular de Pista (titulo + resId) con Anterior/Siguiente
 *    y paso automático en onCompletion.
 *  - Reto: pista_rota.mp3 se captura con onError (return true) + try-catch:
 *    Toast de aviso y salto a la siguiente pista sin cerrar la app. El disco
 *    gira con ObjectAnimator sobre View.ROTATION solo mientras suena y la
 *    pista actual se conserva al girar la pantalla (onSaveInstanceState).
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E2";

    private enum Estado { INACTIVO, PREPARANDO, PREPARADO, REPRODUCIENDO, PAUSADO, COMPLETADO, ERROR }

    private ActivityMainBinding binding;
    private MediaPlayer player;
    private ObjectAnimator giro;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Estado estado = Estado.INACTIVO;

    // Nivel 2: lista circular de pistas (pista_rota es la ultima a proposito)
    private final List<Pista> lista = new ArrayList<>(Arrays.asList(
            new Pista("Pista 1", R.raw.pista1),
            new Pista("Pista 2", R.raw.pista2),
            new Pista("Pista 3", R.raw.pista3),
            new Pista("Pista rota", R.raw.pista_rota)
    ));
    private int indiceActual = 0;
    private boolean reproducirAlPreparar = false;
    private int posicionRestaurada = 0;

    // Cada cambio de estado se ve en pantalla y en Logcat (filtro: E2)
    private void setEstado(Estado nuevo) {
        estado = nuevo;
        binding.txtEstado.setText(getString(R.string.estado, nuevo.name()));
        Log.d("E2", "Estado › " + nuevo);
    }

    // Nivel 1: cada 200 ms se lee la posicion con getCurrentPosition() y se mueve la barra
    private final Runnable actualizador = new Runnable() {
        @Override
        public void run() {
            if (player != null && estado == Estado.REPRODUCIENDO) {
                try {
                    int posicion = player.getCurrentPosition();
                    int duracion = player.getDuration();
                    binding.seek.setProgress(posicion);
                    binding.txtTiempo.setText(tiempo(posicion, duracion));
                } catch (IllegalStateException e) {
                    Log.d("E2", "Sin posición disponible: " + e.getMessage());
                }
            }
            handler.postDelayed(this, 200);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Reto: al girar la pantalla, recuperar la pista que estaba sonando
        if (savedInstanceState != null) {
            indiceActual = savedInstanceState.getInt("pista_actual", 0);
            posicionRestaurada = savedInstanceState.getInt("posicion_actual", 0);
            if (indiceActual < 0 || indiceActual >= lista.size()) indiceActual = 0;
            Log.d("E2", "Pista restaurada tras giro: indice=" + indiceActual
                    + " posicion=" + posicionRestaurada + " ms");
        }

        // Reto: animacion de propiedad, rotacion infinita a velocidad constante
        giro = ObjectAnimator.ofFloat(binding.imgDisco, View.ROTATION, 0f, 360f);
        giro.setDuration(4000);
        giro.setRepeatCount(ValueAnimator.INFINITE);
        giro.setInterpolator(new LinearInterpolator());

        binding.btnPlayPausa.setOnClickListener(v -> {
            switch (estado) {
                case PREPARADO:
                case PAUSADO:
                case COMPLETADO:
                    reproducir();
                    break;
                case REPRODUCIENDO:
                    pausar();
                    break;
                default:
                    Toast.makeText(this, getString(R.string.no_disponible, estado.name()), Toast.LENGTH_SHORT).show();
            }
        });

        // Nivel 2: botones Anterior y Siguiente (lista circular)
        binding.btnAnterior.setOnClickListener(v -> anteriorPista());
        binding.btnSiguiente.setOnClickListener(v -> siguientePista());

        // Nivel 1: solo el dedo del usuario mueve la posicion de la pista
        binding.seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser && player != null
                        && estado != Estado.PREPARANDO
                        && estado != Estado.ERROR
                        && estado != Estado.INACTIVO) {
                    try {
                        player.seekTo(progress);
                        binding.txtTiempo.setText(tiempo(progress, player.getDuration()));
                        Log.d("E2", "Seek del usuario a " + progress + " ms");
                    } catch (IllegalStateException e) {
                        Log.d("E2", "seekTo no válido en estado " + estado);
                    }
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) { }
            @Override public void onStopTrackingTouch(SeekBar sb) { }
        });

        // Preparar la pista actual (la restaurada si hubo giro), en pausa
        cargarPistaActual(false);
    }

    // ---- Nivel 2: navegacion circular por la lista ----

    private void actualizarTextoPista() {
        Pista actual = lista.get(indiceActual);
        binding.txtPista.setText((indiceActual + 1) + "/" + lista.size() + " · " + actual.getTitulo());
        Log.d("E2", "Pista actual: " + (indiceActual + 1) + "/" + lista.size() + " · " + actual.getTitulo());
    }

    private void cargarPistaActual(boolean reproducir) {
        actualizarTextoPista();
        preparar(lista.get(indiceActual).getResId(), reproducir);
    }

    private void siguientePista() {
        siguientePista(estado == Estado.REPRODUCIENDO);
    }

    private void siguientePista(boolean reproducir) {
        indiceActual = (indiceActual + 1) % lista.size();
        Log.d("E2", "Siguiente pista (indice " + indiceActual + ")");
        cargarPistaActual(reproducir);
    }

    private void anteriorPista() {
        indiceActual = (indiceActual - 1 + lista.size()) % lista.size();
        Log.d("E2", "Anterior pista (indice " + indiceActual + ")");
        cargarPistaActual(estado == Estado.REPRODUCIENDO);
    }

    private void preparar(int resId, boolean reproducir) {
        liberar();
        this.reproducirAlPreparar = reproducir;
        Uri uri = Uri.parse("android.resource://" + getPackageName() + "/" + resId);
        player = new MediaPlayer();
        player.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build());
        player.setOnPreparedListener(mp -> {
            setEstado(Estado.PREPARADO);
            binding.seek.setMax(mp.getDuration());
            binding.seek.setProgress(0);
            binding.txtTiempo.setText(tiempo(0, mp.getDuration()));
            actualizarTextoPista();
            if (posicionRestaurada > 0) {
                mp.seekTo(posicionRestaurada);
                binding.seek.setProgress(posicionRestaurada);
                binding.txtTiempo.setText(tiempo(posicionRestaurada, mp.getDuration()));
                Log.d("E2", "Posición restaurada a " + posicionRestaurada + " ms");
                posicionRestaurada = 0;
            }
            if (reproducirAlPreparar) {
                reproducirAlPreparar = false;
                reproducir();
            }
        });
        // Nivel 2: al terminar una pista se pasa automaticamente a la siguiente
        player.setOnCompletionListener(mp -> {
            setEstado(Estado.COMPLETADO);
            giro.pause();
            binding.btnPlayPausa.setText(R.string.play);
            Log.d("E2", "Pista completada, pasando a la siguiente");
            handler.post(() -> siguientePista(true));
        });
        // Reto: pista_rota.mp3 (archivo danado) -> aviso y salto, sin cerrar la app
        player.setOnErrorListener((mp, what, extra) -> {
            setEstado(Estado.ERROR);
            if (giro != null) giro.pause();
            Log.d("E2", "Error del reproductor: what=" + what + " extra=" + extra
                    + " pista=" + lista.get(indiceActual).getTitulo());
            Toast.makeText(this, "Pista con error: no se puede reproducir, saltando a la siguiente", Toast.LENGTH_LONG).show();
            handler.post(() -> siguientePista(true));
            return true;   // true = error gestionado (no se llama a onCompletion)
        });
        try {
            player.setDataSource(this, uri);
            setEstado(Estado.PREPARANDO);
            player.prepareAsync();            // no bloquea la interfaz: avisa en onPrepared
        } catch (IOException e) {
            setEstado(Estado.ERROR);
            Log.d("E2", "No se pudo abrir la pista: " + e.getMessage());
            Toast.makeText(this, "Pista con error: no se puede reproducir, saltando a la siguiente", Toast.LENGTH_LONG).show();
            handler.post(() -> siguientePista(true));
        }
    }

    private void reproducir() {
        if (player == null) {
            Log.d("E2", "reproducir() ignorado: player es null");
            return;
        }
        try {
            if (estado == Estado.COMPLETADO) player.seekTo(0);
            player.start();
        } catch (IllegalStateException e) {
            Log.d("E2", "start() no válido en estado " + estado + ": " + e.getMessage());
            return;
        }
        setEstado(Estado.REPRODUCIENDO);
        binding.btnPlayPausa.setText(R.string.pausa);
        if (giro.isStarted()) giro.resume(); else giro.start();
        actualizarTextoPista();
    }

    private void pausar() {
        if (player == null) return;
        try {
            player.pause();
        } catch (IllegalStateException e) {
            Log.d("E2", "pause() no válido en estado " + estado);
            return;
        }
        setEstado(Estado.PAUSADO);
        binding.btnPlayPausa.setText(R.string.play);
        giro.pause();
    }

    private void liberar() {
        if (player != null) {
            player.release();
            player = null;
        }
        if (giro != null) {
            giro.cancel();
            binding.imgDisco.setRotation(0f);
        }
        binding.btnPlayPausa.setText(R.string.play);
        setEstado(Estado.INACTIVO);
    }

    // Reto: conservar la pista actual (y la posicion) al girar la pantalla
    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        int posicion = 0;
        if (player != null && estado != Estado.PREPARANDO && estado != Estado.ERROR) {
            try {
                posicion = player.getCurrentPosition();
            } catch (IllegalStateException e) {
                posicion = 0;
            }
        }
        outState.putInt("pista_actual", indiceActual);
        outState.putInt("posicion_actual", posicion);
        Log.d("E2", "onSaveInstanceState: pista=" + indiceActual + " posicion=" + posicion);
    }

    private static String mmss(int ms) {
        return String.format(Locale.getDefault(), "%02d:%02d", ms / 60000, ms / 1000 % 60);
    }

    private static String tiempo(int actualMs, int totalMs) {
        return mmss(actualMs) + " / " + mmss(totalMs);
    }

    @Override
    protected void onStart() {
        super.onStart();
        handler.removeCallbacks(actualizador);
        handler.post(actualizador);
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacks(actualizador);
        if (estado == Estado.REPRODUCIENDO) pausar();
    }

    @Override
    protected void onDestroy() {
        liberar();
        super.onDestroy();
    }
}
