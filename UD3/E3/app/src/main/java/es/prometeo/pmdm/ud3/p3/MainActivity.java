package es.prometeo.pmdm.ud3.p3;

import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;

import java.util.Arrays;
import java.util.Collections;

import es.prometeo.pmdm.ud3.p3.databinding.ActivityMainBinding;

/**
 * E3 · Reproductor de vídeo con Media3 ExoPlayer.
 *  - Nivel 1: PlayerView con el video_prueba.mp4 local (res/raw) al abrir.
 *  - Nivel 2: lista local + red con setMediaItems, Anterior/Siguiente y
 *    titulo/estado en espanol ("Cargando…", "Listo", "Terminado") via
 *    Player.Listener, con Logcat Log.d("E3", ...).
 *  - Reto: subtitulos.vtt en el video local, mensaje comprensible segun
 *    error.errorCode con boton Reintentar (prepare() + play()), y ciclo de
 *    vida: crear en onStart(), liberar en onStop() guardando indice y
 *    posicion (tambien con onSaveInstanceState) para girar sin perder el punto.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "E3";
    // Video de prueba que usa la app de demostracion oficial de Media3
    private static final String URL_RED = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4";
    private static final String TITULO_LOCAL = "Vídeo local · res/raw (MP4 H.264 + AAC)";
    private static final String TITULO_RED = "Vídeo en red · progresivo por HTTPS";

    private ActivityMainBinding binding;
    private ExoPlayer player;

    // Lo que hay que recordar para continuar donde se quedo (giro / onStop)
    private int indice = 0;
    private long posicion = 0L;
    private boolean reproducirAlVolver = true;

    private final Player.Listener escucha = new Player.Listener() {
        @Override
        public void onPlaybackStateChanged(int playbackState) {
            String nombre;
            switch (playbackState) {
                case Player.STATE_BUFFERING: nombre = "Cargando…"; break;
                case Player.STATE_READY: nombre = "Listo"; break;
                case Player.STATE_ENDED: nombre = "Terminado"; break;
                case Player.STATE_IDLE: nombre = "Cargando…"; break;
                default: nombre = "Cargando…"; break;
            }
            binding.txtEstado.setText(getString(R.string.estado, nombre));
            if (playbackState == Player.STATE_READY) {
                binding.btnReintentar.setVisibility(View.GONE);
            }
            Log.d("E3", "Estado › " + nombre + " (playbackState=" + playbackState + ")");
        }

        @Override
        public void onIsPlayingChanged(boolean isPlaying) {
            Log.d("E3", "¿Reproduciendo? " + isPlaying);
        }

        @Override
        public void onMediaItemTransition(@Nullable MediaItem mediaItem, int reason) {
            if (mediaItem != null && mediaItem.mediaMetadata.title != null) {
                binding.txtTitulo.setText(mediaItem.mediaMetadata.title);
            }
            Log.d("E3", "Transición de vídeo (reason=" + reason + "): "
                    + (mediaItem != null ? mediaItem.mediaMetadata.title : "ninguno"));
        }

        @Override
        public void onPlayerError(@NonNull PlaybackException error) {
            String mensaje = mensajeError(error);
            binding.txtEstado.setText(mensaje + " (" + error.getErrorCodeName() + ")");
            binding.btnReintentar.setVisibility(View.VISIBLE);
            Log.d("E3", "Error de reproducción: errorCode=" + error.errorCode
                    + " (" + error.getErrorCodeName() + ") -> " + mensaje);
        }
    };

    // Reto: mensaje comprensible segun error.errorCode
    private String mensajeError(PlaybackException error) {
        switch (error.errorCode) {
            case PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED:
                return "Sin conexión a Internet. Revisa la red y pulsa Reintentar";
            case PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND:
                return "No se encontró el vídeo. Comprueba la URL o el archivo";
            case PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE:
                return "El servidor no devolvió un vídeo válido. Pulsa Reintentar";
            case PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED:
                return "Formato de vídeo no compatible con el reproductor";
            case PlaybackException.ERROR_CODE_DECODER_INIT_FAILED:
                return "No se pudo decodificar el vídeo (códec no admitido)";
            default:
                return "Error de reproducción (código " + error.errorCode + "). Pulsa Reintentar";
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Reto: recuperar indice y posicion guardados al girar la pantalla
        if (savedInstanceState != null) {
            indice = savedInstanceState.getInt("indice_actual", 0);
            posicion = savedInstanceState.getLong("posicion_actual", 0L);
            reproducirAlVolver = savedInstanceState.getBoolean("reproducir_al_volver", true);
            Log.d("E3", "Estado restaurado tras giro: indice=" + indice + " posicion=" + posicion);
        }

        binding.txtTitulo.setText(indice == 1 ? TITULO_RED : TITULO_LOCAL);
        binding.txtEstado.setText(getString(R.string.estado, "Cargando…"));

        // Nivel 2: Anterior / Siguiente sobre la lista del reproductor
        binding.btnAnterior.setOnClickListener(v -> {
            if (player != null) {
                player.seekToPreviousMediaItem();
                Log.d("E3", "Anterior: seekToPreviousMediaItem()");
            }
        });
        binding.btnSiguiente.setOnClickListener(v -> {
            if (player != null) {
                player.seekToNextMediaItem();
                Log.d("E3", "Siguiente: seekToNextMediaItem()");
            }
        });

        // Reto: tras un error, Reintentar vuelve a preparar y a reproducir
        binding.btnReintentar.setOnClickListener(v -> {
            if (player != null) {
                binding.btnReintentar.setVisibility(View.GONE);
                Log.d("E3", "Reintentar: prepare() + play()");
                player.prepare();
                player.play();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (player != null) {
            indice = player.getCurrentMediaItemIndex();
            posicion = player.getCurrentPosition();
            reproducirAlVolver = player.getPlayWhenReady();
        }
        outState.putInt("indice_actual", indice);
        outState.putLong("posicion_actual", posicion);
        outState.putBoolean("reproducir_al_volver", reproducirAlVolver);
        Log.d("E3", "onSaveInstanceState: indice=" + indice + " posicion=" + posicion);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d("E3", "onStart: creando el reproductor");
        iniciarReproductor();
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d("E3", "onStop: guardando indice/posicion y liberando el reproductor");
        liberarReproductor();
    }

    private void iniciarReproductor() {
        // Reto: subtitulos WebVTT en espanol para el video local, por defecto
        MediaItem.SubtitleConfiguration subtitulos = new MediaItem.SubtitleConfiguration.Builder(
                Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.subtitulos))
                .setMimeType(MimeTypes.TEXT_VTT)
                .setLanguage("es")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build();

        MediaItem local = new MediaItem.Builder()
                .setUri("android.resource://" + getPackageName() + "/" + R.raw.video_prueba)
                .setSubtitleConfigurations(Collections.singletonList(subtitulos))
                .setMediaMetadata(new MediaMetadata.Builder().setTitle(TITULO_LOCAL).build())
                .build();
        MediaItem red = new MediaItem.Builder()
                .setUri(URL_RED)
                .setMediaMetadata(new MediaMetadata.Builder().setTitle(TITULO_RED).build())
                .build();

        player = new ExoPlayer.Builder(this).build();
        binding.playerView.setPlayer(player);           // la vista muestra el video y los controles (y subtitulos)
        player.addListener(escucha);
        player.setMediaItems(Arrays.asList(local, red), indice, posicion);
        player.setPlayWhenReady(reproducirAlVolver);
        binding.txtTitulo.setText(indice == 1 ? TITULO_RED : TITULO_LOCAL);
        binding.txtEstado.setText(getString(R.string.estado, "Cargando…"));
        player.prepare();                               // IDLE › BUFFERING (Cargando…) › READY (Listo)
        Log.d("E3", "Reproductor creado, prepare() llamado (indice=" + indice
                + ", posicion=" + posicion + ")");
    }

    private void liberarReproductor() {
        if (player != null) {
            indice = player.getCurrentMediaItemIndex();
            posicion = player.getCurrentPosition();
            reproducirAlVolver = player.getPlayWhenReady();
            player.removeListener(escucha);
            player.release();                           // libera decodificadores: imprescindible
            player = null;
            Log.d("E3", "Reproductor liberado con release() (indice=" + indice
                    + ", posicion=" + posicion + ")");
        }
        if (binding != null) {
            binding.playerView.setPlayer(null);
        }
    }
}
