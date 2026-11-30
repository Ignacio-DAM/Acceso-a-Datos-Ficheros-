package ad.ra1.modelo;

import java.math.BigDecimal;

public record Excursion(int id, String nombre, String zona, Dificultad dificultad, BigDecimal distanciaKm, int plazas) {

    
    public Excursion {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("La excursión " + id + " no tiene nombre");
        }
        if (zona == null) {
            zona = "";
        }
        if (dificultad == null) {
            throw new IllegalArgumentException("La excursión " + id + " no tiene dificultad");
        }
        if (distanciaKm == null || distanciaKm.signum() <= 0) {
            throw new IllegalArgumentException("La excursión " + id + " tiene una distancia no válida");
        }
        if (plazas < 0) {
            throw new IllegalArgumentException("La excursión " + id + " tiene un número de plazas negativo");
        }
    }
}
