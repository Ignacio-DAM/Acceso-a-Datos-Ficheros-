package ad.ra1.app;

import ad.ra1.ficheros.AccesoFicheros;
import ad.ra1.ficheros.BenchmarkLectura;
import ad.ra1.ficheros.GestorFicheros;
import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;
import ad.ra1.servicio.ExcursionesException;
import ad.ra1.servicio.ServicioExcursiones;
import ad.ra1.servicio.ServicioExcursiones.Metodo;
import ad.ra1.xml.EscritorXml;
import ad.ra1.xml.LectorXml;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public class Main {

    private static final Path DATOS = Path.of("datos");
    private static final Path SALIDA = Path.of("salida");
    private static final Path EXCURSIONES = DATOS.resolve("excursiones.xml");

    private static final GestorFicheros gestor = new GestorFicheros();
    private static final AccesoFicheros acceso = new AccesoFicheros();
    private static final ServicioExcursiones servicio = new ServicioExcursiones();
    private static final Scanner teclado = new Scanner(System.in);

    public static void main(String[] args) {
        boolean salir = false;
        while (!salir) {
            System.out.println();
            System.out.println("CLUB DE SENDERISMO");
            System.out.println("1. Ficheros y directorios                  (a)");
            System.out.println("2. Formas de acceso: texto, binario, azar  (b)");
            System.out.println("3. Leer XML: DOM, SAX, StAX y XPath        (c)");
            System.out.println("4. Escribir y modificar XML                (d)");
            System.out.println("5. Convertir XML a HTML, CSV y JSON        (e)");
            System.out.println("6. Excepciones: casos de error             (f)");
            System.out.println("7. Comparar velocidades de lectura         (b)");
            System.out.println("0. Salir");
            System.out.print("Elige: ");
            String opcion = teclado.nextLine().trim();
            try {
                switch (opcion) {
                    case "1" -> demoFicheros();
                    case "2" -> demoAcceso();
                    case "3" -> demoLecturaXml();
                    case "4" -> demoEscrituraXml();
                    case "5" -> demoConversion();
                    case "6" -> demoExcepciones();
                    case "7" -> BenchmarkLectura.ejecutar(200_000, System.out);
                    case "0" -> salir = true;
                    default -> System.out.println("Opción no válida.");
                }
            } catch (ExcursionesException e) {
                System.out.println("[ERROR] " + e.getMessage());
            } catch (IOException | RuntimeException e) {
                System.out.println("[ERROR] " + e.getMessage());
            } catch (Exception e) {
                System.out.println("[ERROR INESPERADO] " + e);
            }
        }
        System.out.println("Fin.");
    }


    private static void pausa(String mensaje) {
        System.out.print(mensaje + " [ENTER] ");
        teclado.nextLine();
    }


    private static void demoFicheros() throws IOException {
        Path base = SALIDA.resolve("prueba");
        gestor.eliminarRecursivo(base);
        pausa("Captura AD-1.a_antes.png (la carpeta salida/ vacía) y pulsa");

        System.out.println("-- Crear directorios y ficheros --");
        Path informes = gestor.crearDirectorio(base.resolve("informes").resolve("2026"));
        gestor.crearDirectorio(base.resolve("copias"));
        Path vacio = gestor.crearFichero(informes.resolve("pendientes.txt"));
        System.out.println("Creados: " + informes + " y " + vacio.getFileName());

        System.out.println("-- Copiar y mover --");
        Path copiaXml = gestor.copiar(EXCURSIONES, informes.resolve("excursiones-copia.xml"), false);
        gestor.copiar(DATOS.resolve("excursiones.csv"), informes.resolve("excursiones.csv"), false);
        gestor.mover(copiaXml, base.resolve("copias").resolve("excursiones-2026.xml"), false);
        System.out.println("Copiado excursiones.xml y excursiones.csv; el XML se ha movido a copias/");

        System.out.println("-- Listar y buscar --");
        gestor.listar(informes).forEach(p -> System.out.println("  " + p.getFileName() + (Files.isDirectory(p) ? "/" : "")));
        System.out.println("Ficheros *.xml (recursivo): " + gestor.buscarRecursivo(base, "*.xml"));
        System.out.println("Ficheros *.{xml,csv} solo en informes/2026: " + gestor.buscar(informes, "*.{xml,csv}"));

        System.out.println("-- Atributos --");
        System.out.println(gestor.describir(informes.resolve("excursiones.csv")));
        System.out.println("Tamaño total del directorio: " + gestor.tamanoTotal(base) + " bytes");

        System.out.println("-- Ruta segura --");
        System.out.println("Permitida:  " + gestor.resolverSeguro(base, "copias/excursiones-2026.xml").getFileName());
        try {
            gestor.resolverSeguro(base, "../../secreto.txt");
        } catch (IllegalArgumentException e) {
            System.out.println("Rechazada:  " + e.getMessage());
        }

        pausa("Captura AD-1.a_despues.png (carpeta salida/prueba con todo creado) y pulsa");

        System.out.println("-- Eliminar --");
        try {
            gestor.eliminar(base);
        } catch (DirectoryNotEmptyException e) {
            System.out.println("eliminar() no borra un directorio con contenido (DirectoryNotEmptyException).");
        }
        gestor.eliminarRecursivo(base);
        System.out.println("¿Existe todavía? " + Files.exists(base));
    }


    private static void demoAcceso() throws IOException {
        Files.createDirectories(SALIDA);
        Path csv = DATOS.resolve("excursiones.csv");
        Path binario = SALIDA.resolve("excursiones.dat");
        Path texto = SALIDA.resolve("registro.txt");

        System.out.println("-- Texto secuencial: leer el CSV --");
        List<Excursion> excursiones = acceso.leerCsv(csv);
        excursiones.forEach(e -> System.out.println("  " + e));

        System.out.println("-- Texto: escribir y añadir al final --");
        acceso.escribirLineas(texto, List.of("Primera ejecución"), false);
        acceso.escribirLineas(texto, List.of("Segunda ejecución"), true);
        System.out.println("  " + acceso.leerLineasEnMemoria(texto));

        System.out.println("-- Binario secuencial --");
        acceso.escribirBinario(binario, excursiones);
        System.out.println("  " + excursiones.size() + " registros × " + AccesoFicheros.TAM_REGISTRO
                + " bytes = " + Files.size(binario) + " bytes");
        System.out.println("  Leídos de nuevo: " + acceso.leerBinario(binario).size());

        System.out.println("-- Binario aleatorio: ir directo al registro 2 (el tercero) --");
        System.out.println("  Antes:   " + acceso.leerRegistro(binario, 2));
        acceso.actualizarPlazas(binario, 2, 5);
        System.out.println("  Después: " + acceso.leerRegistro(binario, 2));
    }


    private static void demoLecturaXml() throws Exception {
        LectorXml lector = new LectorXml();
        System.out.println("-- Fecha del listado (XPath): " + lector.leerFecha(EXCURSIONES));

        List<Excursion> dom = servicio.cargar(EXCURSIONES, Metodo.DOM);
        List<Excursion> sax = servicio.cargar(EXCURSIONES, Metodo.SAX);
        List<Excursion> stax = servicio.cargar(EXCURSIONES, Metodo.STAX);
        System.out.println("DOM: " + dom.size() + " excursiones | SAX: " + sax.size() + " | StAX: " + stax.size());
        System.out.println("¿Los tres métodos devuelven lo mismo? " + (dom.equals(sax) && sax.equals(stax)));
        dom.forEach(e -> System.out.println("  " + e));

        System.out.println("-- XPath 1 (por atributo): la excursión con id 3 --");
        System.out.println("  " + lector.buscarPorId(EXCURSIONES, 3).map(Excursion::nombre).orElse("(no existe)"));
        System.out.println("  Con id 99: " + lector.buscarPorId(EXCURSIONES, 99).map(Excursion::nombre).orElse("(no existe)"));

        System.out.println("-- XPath 2 (condición numérica con variable): más de 15 km --");
        lector.filtrarPorDistanciaMinima(EXCURSIONES, new BigDecimal("15"))
                .forEach(e -> System.out.println("  " + e.nombre() + " (" + e.distanciaKm() + " km)"));
    }


    private static void demoEscrituraXml() throws Exception {
        Files.createDirectories(SALIDA);
        List<Excursion> excursiones = servicio.cargar(EXCURSIONES, Metodo.DOM);
        EscritorXml escritor = new EscritorXml();

        Path conDom = SALIDA.resolve("excursiones-dom.xml");
        Path conStax = SALIDA.resolve("excursiones-stax.xml");
        escritor.escribirConDom(conDom, LocalDate.of(2026, 12, 1), excursiones);
        servicio.guardar(conStax, LocalDate.of(2026, 12, 1), excursiones);
        System.out.println("Escritos: " + conDom + " y " + conStax);
        System.out.println("¿Se leen igual? " + servicio.cargar(conDom, Metodo.DOM).equals(servicio.cargar(conStax, Metodo.STAX)));

        System.out.println("-- Modificar un fichero existente --");
        System.out.println("ANTES:");
        System.out.println(Files.readString(conDom));
        servicio.anadirExcursion(conDom, new Excursion(7, "Ruta \"Fuente Agria\" <circular> & vistas", "Sierra de Huétor",
                Dificultad.MEDIA, new BigDecimal("11.30"), 12));
        escritor.actualizarPlazas(conDom, 4, 2);
        escritor.eliminarExcursion(conDom, 2);
        System.out.println("Añadida la excursión 7 (con caracteres especiales), cambiadas las plazas de la 4 y eliminada la 2.");
        System.out.println("DESPUÉS:");
        System.out.println(Files.readString(conDom));
    }


    private static void demoConversion() throws Exception {
        Files.createDirectories(SALIDA);
        servicio.exportar(EXCURSIONES, Path.of("xslt", "excursiones-html.xsl"), SALIDA.resolve("excursiones.html"));
        servicio.exportar(EXCURSIONES, Path.of("xslt", "excursiones-csv.xsl"), SALIDA.resolve("excursiones.csv"));
        servicio.exportarJson(EXCURSIONES, SALIDA.resolve("excursiones.json"));
        System.out.println("Generados en salida/: excursiones.html, excursiones.csv y excursiones.json");
        System.out.println("-- excursiones.csv --");
        System.out.println(Files.readString(SALIDA.resolve("excursiones.csv")));
        System.out.println("-- excursiones.json --");
        System.out.println(Files.readString(SALIDA.resolve("excursiones.json")));
    }


    private static void demoExcepciones() {
        Path copia = SALIDA.resolve("copia-excursiones.xml");
        probar("Fichero que no existe", () -> servicio.cargar(DATOS.resolve("no-existe.xml"), Metodo.DOM));
        probar("XML mal formado (DOM)", () -> servicio.cargar(DATOS.resolve("excursiones-malformado.xml"), Metodo.DOM));
        probar("XML mal formado (StAX)", () -> servicio.cargar(DATOS.resolve("excursiones-malformado.xml"), Metodo.STAX));
        probar("XML con DOCTYPE (ataque XXE)", () -> servicio.cargar(DATOS.resolve("excursiones-peligroso.xml"), Metodo.SAX));
        probar("Distancia que no es un número", () -> servicio.cargar(DATOS.resolve("excursiones-numero-erroneo.xml"), Metodo.DOM));
        probar("Dificultad inventada (dato no válido)", () -> servicio.cargar(DATOS.resolve("excursiones-dificultad-invalida.xml"), Metodo.DOM));
        probar("Excursión duplicada", () -> servicio.anadirExcursion(EXCURSIONES,
                new Excursion(1, "Repetida", "x", Dificultad.BAJA, BigDecimal.ONE, 1)));
        probar("Copia de seguridad sobre un fichero que ya existe", () -> {
            Files.createDirectories(SALIDA);
            Files.deleteIfExists(copia);
            servicio.copiaDeSeguridad(EXCURSIONES, copia);
            servicio.copiaDeSeguridad(EXCURSIONES, copia);
        });
        System.out.println("\nCada caso se ha manejado SIN que el programa se detenga.");
    }

    @FunctionalInterface
    private interface Caso {
        void ejecutar() throws Exception;
    }

    private static void probar(String descripcion, Caso caso) {
        System.out.println("\n>> " + descripcion);
        try {
            caso.ejecutar();
            System.out.println("   (no ha fallado)");
        } catch (ExcursionesException e) {
            System.out.println("   Mensaje al usuario: " + e.getMessage());
            System.out.println("   Causa técnica (solo para el log): "
                    + (e.getCause() == null ? "ninguna" : e.getCause().getClass().getSimpleName()));
        } catch (Exception e) {
            System.out.println("   Excepción no prevista: " + e);
        }
    }
}
