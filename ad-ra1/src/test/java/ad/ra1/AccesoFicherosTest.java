package ad.ra1;

import ad.ra1.ficheros.AccesoFicheros;
import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


class AccesoFicherosTest {

    private final AccesoFicheros acceso = new AccesoFicheros();

    private List<Excursion> muestra() {
        return List.of(
                new Excursion(1, "Los Cahorros", "Monachil", Dificultad.BAJA, new BigDecimal("8.00"), 14),
                new Excursion(2, "Barranco de Poqueira", "Alpujarra", Dificultad.MEDIA, new BigDecimal("12.40"), 9),
                new Excursion(3, "Mulhacén", "Sierra Nevada", Dificultad.ALTA, new BigDecimal("22.50"), 6));
    }

    @Test
    void escribirLineasSustituyeOAnade(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("registro.txt");
        acceso.escribirLineas(f, List.of("uno"), false);
        acceso.escribirLineas(f, List.of("dos"), true);
        assertEquals(List.of("uno", "dos"), acceso.leerLineasEnMemoria(f));

        acceso.escribirLineas(f, List.of("solo esta"), false);
        assertEquals(List.of("solo esta"), acceso.leerLineasBuffered(f));
        assertEquals(1L, acceso.contarLineas(f));
    }

    @Test
    void leerCsvConvierteLasLineasEnExcursiones() throws IOException {
        List<Excursion> excursiones = acceso.leerCsv(Path.of("datos", "excursiones.csv"));
        assertEquals(6, excursiones.size());
        assertEquals("Subida al Mulhacén desde Capileira", excursiones.get(0).nombre());
        assertEquals(Dificultad.MEDIA, excursiones.get(2).dificultad());
        assertEquals(new BigDecimal("15.20"), excursiones.get(2).distanciaKm());
    }

    @Test
    void leerCsvIndicaLaLineaDelError(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("roto.csv");
        Files.write(f, List.of("id;nombre;zona;dificultad;distanciaKm;plazas", "1;Solo;tres;columnas"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> acceso.leerCsv(f));
        assertTrue(e.getMessage().contains("Línea 2"));
    }

    @Test
    void leerCsvDistingueNumeroMalEscritoYDificultadInvalida(@TempDir Path tmp) throws IOException {
        Path numero = tmp.resolve("numero.csv");
        Files.write(numero, List.of("id;nombre;zona;dificultad;distanciaKm;plazas", "1;Ruta;Zona;Baja;mucha;3"));
        IllegalArgumentException e1 = assertThrows(IllegalArgumentException.class, () -> acceso.leerCsv(numero));
        assertTrue(e1.getMessage().contains("número con formato incorrecto"));

        Path dificultad = tmp.resolve("dificultad.csv");
        Files.write(dificultad, List.of("id;nombre;zona;dificultad;distanciaKm;plazas", "1;Ruta;Zona;Extrema;5.0;3"));
        IllegalArgumentException e2 = assertThrows(IllegalArgumentException.class, () -> acceso.leerCsv(dificultad));
        assertTrue(e2.getMessage().contains("Línea 2"));
        assertTrue(e2.getMessage().contains("Dificultad no válida"));
    }

    @Test
    void binarioSecuencialGuardaYRecuperaTodo(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("e.dat");
        acceso.escribirBinario(f, muestra());

        assertEquals(3L * AccesoFicheros.TAM_REGISTRO, Files.size(f)); 
        assertEquals(muestra(), acceso.leerBinario(f));
    }

    @Test
    void binarioRecortaLosTextosLargos(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("e.dat");
        String largo = "Una excursión con un nombre larguísimo que no cabe en cuarenta caracteres";
        acceso.escribirBinario(f, List.of(new Excursion(9, largo, "x", Dificultad.BAJA, BigDecimal.TEN, 1)));
        assertEquals(largo.substring(0, AccesoFicheros.CARACTERES_NOMBRE), acceso.leerBinario(f).get(0).nombre());
    }

    @Test
    void accesoAleatorioLeeUnRegistroConcreto(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("e.dat");
        acceso.escribirBinario(f, muestra());
        assertEquals("Mulhacén", acceso.leerRegistro(f, 2).nombre());
        assertEquals(1, acceso.leerRegistro(f, 0).id());
        assertEquals(3L, acceso.contarRegistros(f));
    }

    @Test
    void accesoAleatorioModificaSoloLasPlazas(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("e.dat");
        acceso.escribirBinario(f, muestra());
        long tamanoAntes = Files.size(f);

        acceso.actualizarPlazas(f, 1, 777);

        assertEquals(777, acceso.leerRegistro(f, 1).plazas());
        assertEquals("Barranco de Poqueira", acceso.leerRegistro(f, 1).nombre()); 
        assertEquals(14, acceso.leerRegistro(f, 0).plazas());                      
        assertEquals(6, acceso.leerRegistro(f, 2).plazas());
        assertEquals(tamanoAntes, Files.size(f));
    }

    @Test
    void indiceFueraDeRangoSeRechaza(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("e.dat");
        acceso.escribirBinario(f, muestra());
        assertThrows(IllegalArgumentException.class, () -> acceso.leerRegistro(f, 3));
        assertThrows(IllegalArgumentException.class, () -> acceso.leerRegistro(f, -1));
        assertThrows(IllegalArgumentException.class, () -> acceso.actualizarPlazas(f, 10, 1));
    }

    @Test
    void plazasNegativasSeRechazanEnElAccesoAleatorio(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("e.dat");
        acceso.escribirBinario(f, muestra());
        assertThrows(IllegalArgumentException.class, () -> acceso.actualizarPlazas(f, 0, -1));
        assertEquals(14, acceso.leerRegistro(f, 0).plazas()); 
    }

    @Test
    void ficheroBinarioDanadoSeDetecta(@TempDir Path tmp) throws IOException {
        Path f = tmp.resolve("danado.dat");
        Files.write(f, new byte[AccesoFicheros.TAM_REGISTRO + 5]); 
        assertThrows(IOException.class, () -> acceso.leerBinario(f));
    }
}
