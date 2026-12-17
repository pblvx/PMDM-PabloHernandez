package es.prometeo.pmdm.ud3.p1;

import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.Bundle;
import android.util.Log;
import android.widget.SeekBar;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

import es.prometeo.pmdm.ud3.p1.databinding.ActivityMainBinding;

/**
 * E1 · Botonera de sonidos.
 *  - Nivel 1: 3 botones grandes con SoundPool (efectos cortos que se solapan).
 *  - Nivel 2: MediaPlayer con pista2.mp3 en bucle + SeekBar de volumen.
 *  - Reto: SeekBar de velocidad de los efectos (0.5x-2.0x), interruptor
 *    "Silencio" y ciclo de vida: crear en onStart(), liberar en onStop().
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E1";

    private ActivityMainBinding binding;

    // ---- SoundPool (efectos) ----
    private SoundPool soundPool;
    private int idBeep, idBoing, idTambor;
    private int efectosListos = 0;

    // ---- MediaPlayer (música en bucle) ----
    private MediaPlayer mediaPlayer;

    // ---- Reto ----
    private float velocidadEfectos = 1.0f;
    private boolean silencio = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Log.d("E1", "onCreate");

        publicarTextosIniciales();

        // Nivel 1: botones de efectos (el SoundPool se crea en onStart)
        binding.btnBeep.setOnClickListener(v -> reproducirEfecto(idBeep, "beep"));
        binding.btnBoing.setOnClickListener(v -> reproducirEfecto(idBoing, "boing"));
        binding.btnTambor.setOnClickListener(v -> reproducirEfecto(idTambor, "tambor"));

        // Nivel 2: un único botón Play/Pausa (el MediaPlayer se crea en onStart)
        binding.btnPlayPause.setOnClickListener(v -> {
            if (mediaPlayer == null) {
                Log.d("E1", "MediaPlayer aún no creado (onStart)");
                return;
            }
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
                binding.btnPlayPause.setText("Play");
                binding.txtMusica.setText(getString(R.string.musica_estado, "en pausa"));
                Log.d("E1", "Música en pausa");
            } else {
                mediaPlayer.start();
                binding.btnPlayPause.setText("Pausa");
                binding.txtMusica.setText(getString(R.string.musica_estado, "sonando"));
                Log.d("E1", "Música sonando (pista2 en bucle)");
            }
        });

        // Nivel 2: SeekBar de volumen 0-100 -> porcentaje en un TextView
        binding.seekBarVolumen.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float v = progress / 100f;
                binding.txtVolumen.setText("Volumen música: " + progress + "%");
                if (mediaPlayer != null) {
                    if (silencio) {
                        mediaPlayer.setVolume(0f, 0f);
                    } else {
                        mediaPlayer.setVolume(v, v);
                    }
                }
                Log.d("E1", "Volumen música: " + progress + "%");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        // Reto: SeekBar de velocidad de efectos.
        // progress 0..150 -> 0.5x..2.0x (0.5 + progress * 0.01). Por defecto 50 -> 1.0x.
        binding.seekBarVelocidad.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                velocidadEfectos = 0.5f + progress * 0.01f;
                if (velocidadEfectos < 0.5f) velocidadEfectos = 0.5f;
                if (velocidadEfectos > 2.0f) velocidadEfectos = 2.0f;
                binding.txtVelocidad.setText(String.format(Locale.getDefault(),
                        "Velocidad efectos: %.1fx", velocidadEfectos));
                Log.d("E1", "Velocidad efectos: " + velocidadEfectos + "x");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        // Reto: interruptor "Silencio" para efectos y música
        binding.switchSilencio.setOnCheckedChangeListener((buttonView, isChecked) -> {
            silencio = isChecked;
            Log.d("E1", "Silencio: " + (silencio ? "activado" : "desactivado"));
            if (mediaPlayer != null) {
                if (silencio) {
                    mediaPlayer.setVolume(0f, 0f);
                } else {
                    float v = binding.seekBarVolumen.getProgress() / 100f;
                    mediaPlayer.setVolume(v, v);
                }
            }
            // Los efectos aplican el silencio al reproducirse (ver reproducirEfecto)
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d("E1", "onStart: creando SoundPool y MediaPlayer");

        // Reto: crear/cargar el SoundPool en onStart
        if (soundPool == null) {
            AudioAttributes atributos = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build();
            soundPool = new SoundPool.Builder()
                    .setMaxStreams(8)
                    .setAudioAttributes(atributos)
                    .build();
            efectosListos = 0;
            binding.txtEfectos.setText(getString(R.string.efectos_listos, efectosListos));

            // La carga es asíncrona: esperar a que cada efecto esté listo
            soundPool.setOnLoadCompleteListener((pool, sampleId, status) -> {
                Log.d("E1", "Efecto " + sampleId + " cargado (status=" + status + ")");
                if (status == 0) efectosListos++;
                if (binding != null) {
                    binding.txtEfectos.setText(getString(R.string.efectos_listos, efectosListos));
                }
            });

            idBeep = soundPool.load(this, R.raw.efecto_beep, 1);
            idBoing = soundPool.load(this, R.raw.efecto_boing, 1);
            idTambor = soundPool.load(this, R.raw.efecto_tambor, 1);
            Log.d("E1", "SoundPool creado con setMaxStreams(8), ids: beep="
                    + idBeep + ", boing=" + idBoing + ", tambor=" + idTambor);
        }

        // Reto: crear/cargar el MediaPlayer en onStart, en bucle
        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer.create(this, R.raw.pista2);
            mediaPlayer.setLooping(true);
            float v = silencio ? 0f : binding.seekBarVolumen.getProgress() / 100f;
            mediaPlayer.setVolume(v, v);
            mediaPlayer.setOnCompletionListener(mp ->
                    Log.d("E1", "Pista terminada (con bucle no debería llegar aqui)"));
            binding.btnPlayPause.setText("Play");
            binding.txtMusica.setText(getString(R.string.musica_estado, "parada"));
            Log.d("E1", "MediaPlayer creado con pista2.mp3 y setLooping(true)");
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d("E1", "onStop: liberando SoundPool y MediaPlayer");

        // Reto: liberar con release() en onStop
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
            Log.d("E1", "MediaPlayer liberado con release()");
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
            Log.d("E1", "SoundPool liberado con release()");
        }
        efectosListos = 0;
        idBeep = 0;
        idBoing = 0;
        idTambor = 0;
        if (binding != null) {
            binding.btnPlayPause.setText("Play");
            binding.txtEfectos.setText(getString(R.string.efectos_cargando));
            binding.txtMusica.setText(getString(R.string.musica_estado, "parada"));
        }
    }

    @Override
    protected void onDestroy() {
        Log.d("E1", "onDestroy");
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
        super.onDestroy();
    }

    private void publicarTextosIniciales() {
        binding.txtVolumen.setText("Volumen música: "
                + binding.seekBarVolumen.getProgress() + "%");
        binding.txtVelocidad.setText(String.format(Locale.getDefault(),
                "Velocidad efectos: %.1fx", velocidadEfectos));
        binding.btnPlayPause.setText("Play");
        Log.d("E1", "Textos iniciales publicados");
    }

    private void reproducirEfecto(int idEfecto, String nombre) {
        if (soundPool == null || idEfecto == 0) {
            Log.d("E1", "SoundPool no disponible para " + nombre);
            return;
        }
        if (efectosListos < 3) {
            Log.d("E1", "Efectos aún cargando (" + efectosListos + "/3), ignorando " + nombre);
            return;
        }
        float vol = silencio ? 0f : 1f;
        // play(id, volIzq, volDer, prioridad, repeticiones, velocidad)
        int streamId = soundPool.play(idEfecto, vol, vol, 1, 0, velocidadEfectos);
        Log.d("E1", "Reproduciendo " + nombre + " velocidad=" + velocidadEfectos
                + " silencio=" + silencio + " stream=" + streamId);
    }
}
