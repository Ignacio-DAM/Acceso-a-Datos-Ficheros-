package ad.ra1;

import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;
import ad.ra1.xml.LectorXml;
import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;

import javax.xml.stream.XMLStreamException;
import java.math.BigDecimal;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;


class LectorXmlTest {

    private static final Path EXCURSIONES = Path.of("datos", "excursiones.xml");
    private final LectorXml lector = new LectorXml();

    @Test
    void domLeeLasSeisExcursiones() throws Exception {
        List<Excursion> excursiones = lector.leerConDom(EXCURSIONES);
        assertEquals(6, excursiones.size());
        assertEquals(new Excursion(1, "Subida al Mulhacén desde Capileira", "Sierra Nevada",
                Dificultad.ALTA, new BigDecimal("22.50"), 6), excursiones.get(0));
    }

    @Test
    void domSaxYStaxDevuelvenExactamenteLoMismo() throws Exception {
        List<Excursion> dom = lector.leerConDom(EXCURSIONES);
        assertEquals(dom, lector.leerConSax(EXCURSIONES));
        assertEquals(dom, lector.leerConStax(EXCURSIONES));
    }

    @Test
    void lasEntidadesXmlSeInterpretan() throws Exception {
        
        assertEquals("Circular Alfaguara & Fuente Grande", lector.leerConDom(EXCURSIONES).get(4).nombre());
        assertEquals("Circular Alfaguara & Fuente Grande", lector.leerConSax(EXCURSIONES).get(4).nombre());
        assertEquals("Circular Alfaguara & Fuente Grande", lector.leerConStax(EXCURSIONES).get(4).nombre());
    }

    @Test
    void xpathFiltraPorDistanciaConVariable() throws Exception {
        List<Excursion> largas = lector.filtrarPorDistanciaMinima(EXCURSIONES, new BigDecimal("15"));
        assertEquals(3, largas.size());
        assertEquals(List.of("Subida al Mulhacén desde Capileira", "Laguna de las Yeguas", "Pico Veleta desde Hoya de la Mora"),
                largas.stream().map(Excursion::nombre).toList());
        assertEquals(0, lector.filtrarPorDistanciaMinima(EXCURSIONES, new BigDecimal("100")).size());
    }

    @Test
    void xpathBuscaPorAtributoId() throws Exception {
        Optional<Excursion> encontrada = lector.buscarPorId(EXCURSIONES, 3);
        assertTrue(encontrada.isPresent());
        assertEquals("Laguna de las Yeguas", encontrada.get().nombre());
        assertTrue(lector.buscarPorId(EXCURSIONES, 99).isEmpty());
    }

    @Test
    void xpathLeeUnAtributo() throws Exception {
        assertEquals("2026-12-01", lector.leerFecha(EXCURSIONES));
    }

    @Test
    void unXmlMalFormadoLanzaExcepcion() {
        Path roto = Path.of("datos", "excursiones-malformado.xml");
        assertThrows(SAXException.class, () -> lector.leerConDom(roto));
        assertThrows(SAXException.class, () -> lector.leerConSax(roto));
        assertThrows(XMLStreamException.class, () -> lector.leerConStax(roto));
    }

    @Test
    void unDoctypeSeRechazaEnLosTresAnalizadores() {
        Path peligroso = Path.of("datos", "excursiones-peligroso.xml");
        assertThrows(SAXException.class, () -> lector.leerConDom(peligroso));
        assertThrows(SAXException.class, () -> lector.leerConSax(peligroso));
        
        assertThrows(Exception.class, () -> lector.leerConStax(peligroso));
    }

    @Test
    void unaDistanciaIlegibleLanzaNumberFormatException() {
        Path f = Path.of("datos", "excursiones-numero-erroneo.xml");
        assertThrows(NumberFormatException.class, () -> lector.leerConDom(f));
        assertThrows(NumberFormatException.class, () -> lector.leerConSax(f));
        assertThrows(NumberFormatException.class, () -> lector.leerConStax(f));
    }

    @Test
    void unaDificultadInventadaLanzaIllegalArgumentException() {
        Path f = Path.of("datos", "excursiones-dificultad-invalida.xml");
        assertThrows(IllegalArgumentException.class, () -> lector.leerConDom(f));
        assertThrows(IllegalArgumentException.class, () -> lector.leerConSax(f));
        assertThrows(IllegalArgumentException.class, () -> lector.leerConStax(f));
    }

    @Test
    void unFicheroInexistenteLanzaNoSuchFile() {
        assertThrows(NoSuchFileException.class, () -> lector.leerConDom(Path.of("datos", "no-existe.xml")));
    }
}
