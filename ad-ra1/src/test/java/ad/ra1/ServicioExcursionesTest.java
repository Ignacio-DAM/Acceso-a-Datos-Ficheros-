package ad.ra1;

import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;
import ad.ra1.servicio.ExcursionesException;
import ad.ra1.servicio.ServicioExcursiones;
import ad.ra1.servicio.ServicioExcursiones.Metodo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


class ServicioExcursionesTest {

    private static final Path EXCURSIONES = Path.of("datos", "excursiones.xml");
    private final ServicioExcursiones servicio = new ServicioExcursiones();

    @Test
    void cargaNormal() throws ExcursionesException {
        for (Metodo m : Metodo.values()) {
            assertEquals(6, servicio.cargar(EXCURSIONES, m).size());
        }
    }

    @Test
    void ficheroInexistenteDaUnMensajeClaroYConservaLaCausa() {
        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.cargar(Path.of("datos", "no-existe.xml"), Metodo.DOM));
        assertTrue(e.getMessage().contains("No existe el fichero «no-existe.xml»"));
        assertInstanceOf(NoSuchFileException.class, e.getCause());
    }

    @Test
    void xmlMalFormadoIndicaLineaYColumna() {
        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.cargar(Path.of("datos", "excursiones-malformado.xml"), Metodo.DOM));
        assertTrue(e.getMessage().contains("línea"));
        assertTrue(e.getMessage().contains("columna"));
    }

    @Test
    void elMensajeAlUsuarioNoRevelaLaRutaCompleta() {
        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.cargar(Path.of("datos", "no-existe.xml"), Metodo.DOM));
        assertFalse(e.getMessage().contains("datos/"));
        assertFalse(e.getMessage().contains("datos\\"));
    }

    @Test
    void unDoctypeSeRechazaConMensajeClaro() {
        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.cargar(Path.of("datos", "excursiones-peligroso.xml"), Metodo.SAX));
        assertTrue(e.getMessage().contains("no está permitido"));
    }

    @Test
    void unNumeroMalEscritoSeTraduce() {
        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.cargar(Path.of("datos", "excursiones-numero-erroneo.xml"), Metodo.DOM));
        assertTrue(e.getMessage().contains("número con formato incorrecto"));
        assertInstanceOf(NumberFormatException.class, e.getCause());
    }

    @Test
    void unaDificultadInventadaSeTraduceComoDatoNoValido() {
        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.cargar(Path.of("datos", "excursiones-dificultad-invalida.xml"), Metodo.DOM));
        assertTrue(e.getMessage().contains("Datos no válidos"));
        assertTrue(e.getMessage().contains("Extrema"));
        
        assertFalse(e.getCause() instanceof NumberFormatException);
    }

    @Test
    void anadirDuplicadoSeTraduceYNoCorrompeElFichero(@TempDir Path tmp) throws Exception {
        Path f = tmp.resolve("exc.xml");
        Files.copy(EXCURSIONES, f);
        assertThrows(ExcursionesException.class,
                () -> servicio.anadirExcursion(f, new Excursion(1, "Repetida", "x", Dificultad.BAJA, BigDecimal.ONE, 1)));
        assertEquals(6, servicio.cargar(f, Metodo.DOM).size());
    }

    @Test
    void copiaDeSeguridadSobreUnFicheroExistenteSeTraduce(@TempDir Path tmp) throws Exception {
        Path copia = tmp.resolve("copia.xml");
        servicio.copiaDeSeguridad(EXCURSIONES, copia);
        assertTrue(Files.exists(copia));

        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.copiaDeSeguridad(EXCURSIONES, copia));
        assertTrue(e.getMessage().contains("«copia.xml» ya existe"));
        assertInstanceOf(FileAlreadyExistsException.class, e.getCause());
    }

    @Test
    void copiaDeUnOriginalInexistenteNombraElFicheroQueFalta(@TempDir Path tmp) {
        ExcursionesException e = assertThrows(ExcursionesException.class,
                () -> servicio.copiaDeSeguridad(Path.of("datos", "no-hay.xml"), tmp.resolve("copia.xml")));
        assertTrue(e.getMessage().contains("«no-hay.xml»")); 
    }

    @Test
    void guardarYVolverACargar(@TempDir Path tmp) throws Exception {
        List<Excursion> excursiones = servicio.cargar(EXCURSIONES, Metodo.STAX);
        Path destino = tmp.resolve("copia.xml");
        servicio.guardar(destino, java.time.LocalDate.of(2026, 1, 1), excursiones);
        assertEquals(excursiones, servicio.cargar(destino, Metodo.DOM));
    }

    @Test
    void excursionConDatosImposiblesNoSePuedeCrear() {
        assertThrows(IllegalArgumentException.class, () -> new Excursion(1, " ", "x", Dificultad.BAJA, BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class, () -> new Excursion(1, "ok", "x", null, BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class, () -> new Excursion(1, "ok", "x", Dificultad.BAJA, BigDecimal.ZERO, 1));
        assertThrows(IllegalArgumentException.class, () -> new Excursion(1, "ok", "x", Dificultad.BAJA, new BigDecimal("-3"), 1));
        assertThrows(IllegalArgumentException.class, () -> new Excursion(1, "ok", "x", Dificultad.BAJA, BigDecimal.ONE, -5));
    }

    @Test
    void laDificultadSeInterpretaSinImportarMayusculas() {
        assertEquals(Dificultad.ALTA, Dificultad.deTexto(" alta "));
        assertEquals(Dificultad.BAJA, Dificultad.deTexto("BAJA"));
        assertThrows(IllegalArgumentException.class, () -> Dificultad.deTexto(null));
    }
}
