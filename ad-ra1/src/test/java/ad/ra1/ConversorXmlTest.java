package ad.ra1;

import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;
import ad.ra1.xml.ConversorXml;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.xml.sax.SAXException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


class ConversorXmlTest {

    private static final Path EXCURSIONES = Path.of("datos", "excursiones.xml");
    private final ConversorXml conversor = new ConversorXml();

    @Test
    void xmlAHtmlGeneraUnaTablaConUnaFilaPorExcursion(@TempDir Path tmp) throws Exception {
        Path html = tmp.resolve("salida.html");
        conversor.transformar(EXCURSIONES, Path.of("xslt", "excursiones-html.xsl"), html);
        String contenido = Files.readString(html);
        assertTrue(contenido.contains("<h1>Excursiones programadas a fecha 2026-12-01</h1>"));
        assertTrue(contenido.contains("Subida al Mulhac")); 
        assertTrue(contenido.contains("22.50 km"));
        assertEquals(7, contenido.split("<tr>", -1).length - 1); 
    }

    @Test
    void elHtmlOrdenaPorDistanciaDeMayorAMenor(@TempDir Path tmp) throws Exception {
        Path html = tmp.resolve("salida.html");
        conversor.transformar(EXCURSIONES, Path.of("xslt", "excursiones-html.xsl"), html);
        String contenido = Files.readString(html);
        int mulhacen = contenido.indexOf("22.50 km");
        int veleta = contenido.indexOf("18.00 km");
        int cahorros = contenido.indexOf("8.00 km");
        assertTrue(mulhacen < veleta && veleta < cahorros);
    }

    @Test
    void elHtmlMarcaLasExcursionesCompletasYConPocasPlazas(@TempDir Path tmp) throws Exception {
        Path html = tmp.resolve("salida.html");
        conversor.transformar(EXCURSIONES, Path.of("xslt", "excursiones-html.xsl"), html);
        String contenido = Files.readString(html);
        assertEquals(1, contenido.split("class=\"completa\"", -1).length - 1); 
        assertEquals(1, contenido.split("class=\"pocas\"", -1).length - 1);    
    }

    @Test
    void xmlACsvGeneraCabeceraYSeisLineas(@TempDir Path tmp) throws Exception {
        Path csv = tmp.resolve("salida.csv");
        conversor.transformar(EXCURSIONES, Path.of("xslt", "excursiones-csv.xsl"), csv);
        List<String> lineas = Files.readAllLines(csv);
        assertEquals(7, lineas.size());
        assertEquals("id;nombre;zona;dificultad;distanciaKm;plazas", lineas.get(0));
        assertEquals("3;Laguna de las Yeguas;Sierra Nevada;Media;15.20;0", lineas.get(3));
        assertEquals("5;Circular Alfaguara & Fuente Grande;Sierra de Huétor;Baja;9.50;20", lineas.get(5)); 
    }

    @Test
    void xmlAJsonGeneraUnObjetoPorExcursion(@TempDir Path tmp) throws Exception {
        Path json = tmp.resolve("salida.json");
        conversor.aJson(EXCURSIONES, json);
        String contenido = Files.readString(json);
        assertTrue(contenido.startsWith("{\n  \"excursiones\": ["));
        assertEquals(6, contenido.split("\"id\":", -1).length - 1);
        assertTrue(contenido.contains("\"distanciaKm\": 22.50"));
        assertTrue(contenido.contains("\"dificultad\": \"Alta\""));
    }

    @Test
    void escaparJsonProtegeLosCaracteresEspeciales() {
        assertEquals("Hola", ConversorXml.escaparJson("Hola"));
        assertEquals("dice \\\"hola\\\"", ConversorXml.escaparJson("dice \"hola\""));
        assertEquals("a\\\\b", ConversorXml.escaparJson("a\\b"));
        assertEquals("l1\\nl2\\tfin", ConversorXml.escaparJson("l1\nl2\tfin"));
        assertEquals("\\u0001", ConversorXml.escaparJson("\u0001"));
        assertEquals("ñandú ✓", ConversorXml.escaparJson("ñandú ✓")); 
    }

    @Test
    void construirJsonEscapaLosTextosDeLaExcursion() {
        String json = ConversorXml.construirJson(
                List.of(new Excursion(1, "Ruta \"Pro\"", "A\\B", Dificultad.MEDIA, new BigDecimal("1.50"), 2)));
        assertTrue(json.contains("\"nombre\": \"Ruta \\\"Pro\\\"\""));
        assertTrue(json.contains("\"zona\": \"A\\\\B\""));
    }

    @Test
    void unaHojaInexistenteFalla(@TempDir Path tmp) {
        assertThrows(Exception.class,
                () -> conversor.transformar(EXCURSIONES, Path.of("xslt", "no-existe.xsl"), tmp.resolve("x.html")));
    }

    @Test
    void unXmlConDoctypeNoSeConvierte(@TempDir Path tmp) {
        assertThrows(SAXException.class, () -> conversor.transformar(Path.of("datos", "excursiones-peligroso.xml"),
                Path.of("xslt", "excursiones-csv.xsl"), tmp.resolve("x.csv")));
    }
}
