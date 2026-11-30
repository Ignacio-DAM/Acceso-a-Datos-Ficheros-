package ad.ra1.modelo;

public enum Dificultad {
    
    BAJA("Baja"),
    
    MEDIA("Media"),
    
    ALTA("Alta");

    private final String etiqueta;

    Dificultad(String etiqueta) {
        this.etiqueta = etiqueta;
    }


    public String etiqueta() {
        return etiqueta;
    }

    public static Dificultad deTexto(String texto) {
        if (texto != null) {
            for (Dificultad d : values()) {
                if (d.etiqueta.equalsIgnoreCase(texto.trim())) {
                    return d;
                }
            }
        }
        throw new IllegalArgumentException("Dificultad no válida: «" + texto + "» (debe ser Baja, Media o Alta)");
    }
}
