package ad.ra1;

import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;
import ad.ra1.xml.EscritorXml;
import ad.ra1.xml.LectorXml;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


class EscritorXmlTest {

    private final EscritorXml escritor = new EscritorXml();
    private final LectorXml lector = new LectorXml();
    private static final LocalDate FECHA = LocalDate.of(2026, 12, 1);

    private final List<Excursion> muestra = List.of(
            new Excursion(1, "Los Cahorros", "Monachil", Dificultad.BAJA, new BigDecimal("8.00"), 14),
            new Excursion(2, "Ruta \"Fuente Agria\" <circular> & vistas", "Sierra de Huétor",
                    Dificultad.MEDIA, new BigDecimal("9.50"), 20));

    @Test
    void escribirConDomYLeerDevuelveLoMismo(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("dom.xml");
        escritor.escribirConDom(f, FECHA, muestra);
        assertEquals(muestra, lector.leerConDom(f));
        assertEquals("2026-12-01", lector.leerFecha(f));
    }

    @Test
    void escribirConStaxYLeerDevuelveLoMismo(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("stax.xml");
        escritor.escribirConStax(f, FECHA, muestra);
        assertEquals(muestra, lector.leerConStax(f));
        assertEquals(muestra, lector.leerConSax(f));
    }

    @Test
    void domYStaxProducenElMismoContenido(@TempDir Path tmp) throws Exception {
        escritor.escribirConDom(tmp.resolve("a.xml"), FECHA, muestra);
        escritor.escribirConStax(tmp.resolve("b.xml"), FECHA, muestra);
        assertEquals(lector.leerConDom(tmp.resolve("a.xml")), lector.leerConStax(tmp.resolve("b.xml")));
    }

    @Test
    void losCaracteresEspecialesSeEscapanYElXmlQuedaBienFormado(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("escape.xml");
        escritor.escribirConDom(f, FECHA, muestra);
        String contenido = Files.readString(f);
        assertTrue(contenido.contains("&amp;"));
        assertTrue(contenido.contains("&lt;circular&gt;"));
        assertFalse(contenido.contains("<circular>"));
    }

    @Test
    void sobrescribirUnFicheroExistenteLoSustituyeEntero(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("excursiones.xml");
        escritor.escribirConDom(f, FECHA, muestra);
        escritor.escribirConDom(f, FECHA, muestra.subList(0, 1));
        assertEquals(1, lector.leerConDom(f).size());
    }

    @Test
    void noQuedanFicherosTemporalesTrasEscribir(@TempDir Path tmp) throws Exception {
        escritor.escribirConDom(tmp.resolve("a.xml"), FECHA, muestra);
        escritor.escribirConStax(tmp.resolve("b.xml"), FECHA, muestra);
        try (var flujo = Files.list(tmp)) {
            assertEquals(2L, flujo.count());
        }
    }

    @Test
    void anadirExcursionLaAgregaAlFinal(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("exc.xml");
        Files.copy(Path.of("datos", "excursiones.xml"), f);
        Excursion nueva = new Excursion(7, "Ruta \"Fuente Agria\" <circular> & vistas", "Sierra de Huétor",
                Dificultad.MEDIA, new BigDecimal("11.30"), 12);
        escritor.anadirExcursion(f, nueva);
        List<Excursion> excursiones = lector.leerConDom(f);
        assertEquals(7, excursiones.size());
        assertEquals(nueva, excursiones.get(6)); 
    }

    @Test
    void anadirUnIdRepetidoSeRechaza(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("exc.xml");
        Files.copy(Path.of("datos", "excursiones.xml"), f);
        assertThrows(IllegalArgumentException.class,
                () -> escritor.anadirExcursion(f, new Excursion(1, "Repetida", "x", Dificultad.BAJA, BigDecimal.ONE, 1)));
        assertEquals(6, lector.leerConDom(f).size()); 
    }

    @Test
    void actualizarPlazasCambiaSoloEsaExcursion(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("exc.xml");
        Files.copy(Path.of("datos", "excursiones.xml"), f);
        assertTrue(escritor.actualizarPlazas(f, 4, 2));
        assertEquals(2, lector.leerConDom(f).get(3).plazas());
        assertEquals(20, lector.leerConDom(f).get(4).plazas()); 
        assertFalse(escritor.actualizarPlazas(f, 99, 5));
        assertThrows(IllegalArgumentException.class, () -> escritor.actualizarPlazas(f, 4, -1));
    }

    @Test
    void eliminarExcursionLaQuita(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("exc.xml");
        Files.copy(Path.of("datos", "excursiones.xml"), f);
        assertTrue(escritor.eliminarExcursion(f, 2));
        assertEquals(5, lector.leerConDom(f).size());
        assertFalse(escritor.eliminarExcursion(f, 2));
    }
}
