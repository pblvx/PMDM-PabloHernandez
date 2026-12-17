package es.prometeo.pmdm.ud3.p2;

/**
 * E2 · Una pista de la lista circular: título visible y recurso (resId)
 * del archivo de audio en res/raw que debe reproducir el MediaPlayer.
 */
public class Pista {

    private final String titulo;
    private final int resId;

    public Pista(String titulo, int resId) {
        this.titulo = titulo;
        this.resId = resId;
    }

    public String getTitulo() {
        return titulo;
    }

    public int getResId() {
        return resId;
    }
}
