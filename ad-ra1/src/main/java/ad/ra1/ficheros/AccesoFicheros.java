package ad.ra1.ficheros;

import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.DataInput;
import java.io.DataInputStream;
import java.io.DataOutput;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;





public final class AccesoFicheros {

    
    public static final int CARACTERES_NOMBRE = 40;

    
    public static final int CARACTERES_ZONA = 20;

    
    public static final int CARACTERES_DIFICULTAD = 5;

    



    public static final int TAM_REGISTRO = 4
            + 2 * CARACTERES_NOMBRE + 2 * CARACTERES_ZONA + 2 * CARACTERES_DIFICULTAD
            + 8 + 4;

    
    private static final int OFFSET_PLAZAS = TAM_REGISTRO - 4;

    

    public List<String> leerLineasBuffered(Path fichero) throws IOException {
        List<String> lineas = new ArrayList<>();
        try (BufferedReader lector = Files.newBufferedReader(fichero, StandardCharsets.UTF_8)) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                lineas.add(linea);
            }
        }
        return lineas;
    }

    public List<String> leerLineasEnMemoria(Path fichero) throws IOException {
        return Files.readAllLines(fichero, StandardCharsets.UTF_8);
    }

    public long contarLineas(Path fichero) throws IOException {
        try (Stream<String> flujo = Files.lines(fichero, StandardCharsets.UTF_8)) {
            return flujo.count();
        }
    }

    public void escribirLineas(Path fichero, List<String> lineas, boolean anadir) throws IOException {
        StandardOpenOption modo = anadir ? StandardOpenOption.APPEND : StandardOpenOption.TRUNCATE_EXISTING;
        Files.write(fichero, lineas, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.WRITE, modo);
    }

    public List<Excursion> leerCsv(Path fichero) throws IOException {
        List<Excursion> excursiones = new ArrayList<>();
        List<String> lineas = leerLineasBuffered(fichero);
        for (int i = 1; i < lineas.size(); i++) { 
            String linea = lineas.get(i);
            if (linea.isBlank()) {
                continue;
            }
            String[] c = linea.split(";", -1);
            if (c.length != 6) {
                throw new IllegalArgumentException("Línea " + (i + 1) + ": se esperaban 6 columnas y hay " + c.length);
            }
            try {
                excursiones.add(new Excursion(Integer.parseInt(c[0].trim()), c[1].trim(), c[2].trim(),
                        Dificultad.deTexto(c[3]), new BigDecimal(c[4].trim()), Integer.parseInt(c[5].trim())));
            } catch (NumberFormatException e) { 
                throw new IllegalArgumentException("Línea " + (i + 1) + ": número con formato incorrecto", e);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Línea " + (i + 1) + ": " + e.getMessage(), e);
            }
        }
        return excursiones;
    }

    public void escribirBinario(Path fichero, List<Excursion> excursiones) throws IOException {
        try (DataOutputStream salida = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(fichero)))) {
            for (Excursion e : excursiones) {
                salida.writeInt(e.id());
                escribirTextoFijo(salida, e.nombre(), CARACTERES_NOMBRE);
                escribirTextoFijo(salida, e.zona(), CARACTERES_ZONA);
                escribirTextoFijo(salida, e.dificultad().etiqueta(), CARACTERES_DIFICULTAD);
                salida.writeDouble(e.distanciaKm().doubleValue());
                salida.writeInt(e.plazas());
            }
        }
    }

    public List<Excursion> leerBinario(Path fichero) throws IOException {
        long tamano = Files.size(fichero);
        if (tamano % TAM_REGISTRO != 0) {
            throw new IOException("El fichero binario está dañado: su tamaño (" + tamano
                    + " bytes) no es múltiplo del registro (" + TAM_REGISTRO + ")");
        }
        List<Excursion> excursiones = new ArrayList<>();
        try (DataInputStream entrada = new DataInputStream(new BufferedInputStream(Files.newInputStream(fichero)))) {
            for (long i = 0; i < tamano / TAM_REGISTRO; i++) {
                excursiones.add(leerRegistro(entrada));
            }
        } catch (EOFException e) {
            throw new IOException("El fichero binario terminó antes de lo esperado", e);
        }
        return excursiones;
    }

    public Excursion leerRegistro(Path fichero, int indice) throws IOException {
        try (RandomAccessFile f = new RandomAccessFile(fichero.toFile(), "r")) {
            comprobarIndice(f, indice);
            f.seek((long) indice * TAM_REGISTRO);
            return leerRegistro(f);
        }
    }

    public void actualizarPlazas(Path fichero, int indice, int nuevasPlazas) throws IOException {
        if (nuevasPlazas < 0) {
            throw new IllegalArgumentException("Las plazas no pueden ser negativas");
        }
        try (RandomAccessFile f = new RandomAccessFile(fichero.toFile(), "rw")) {
            comprobarIndice(f, indice);
            f.seek((long) indice * TAM_REGISTRO + OFFSET_PLAZAS);
            f.writeInt(nuevasPlazas);
        }
    }

    public long contarRegistros(Path fichero) throws IOException {
        return Files.size(fichero) / TAM_REGISTRO;
    }
    

    private void comprobarIndice(RandomAccessFile f, int indice) throws IOException {
        if (indice < 0 || (long) (indice + 1) * TAM_REGISTRO > f.length()) {
            throw new IllegalArgumentException("No existe el registro " + indice);
        }
    }

    private Excursion leerRegistro(DataInput entrada) throws IOException {
        int id = entrada.readInt();
        String nombre = leerTextoFijo(entrada, CARACTERES_NOMBRE);
        String zona = leerTextoFijo(entrada, CARACTERES_ZONA);
        Dificultad dificultad = Dificultad.deTexto(leerTextoFijo(entrada, CARACTERES_DIFICULTAD));
        double distancia = entrada.readDouble();
        int plazas = entrada.readInt();
        
        return new Excursion(id, nombre, zona, dificultad,
                BigDecimal.valueOf(distancia).setScale(2, RoundingMode.HALF_UP), plazas);
    }

    private void escribirTextoFijo(DataOutput salida, String texto, int caracteres) throws IOException {
        for (int i = 0; i < caracteres; i++) {
            salida.writeChar(i < texto.length() ? texto.charAt(i) : '\0'); 
        }
    }

    private String leerTextoFijo(DataInput entrada, int caracteres) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < caracteres; i++) {
            char c = entrada.readChar();
            if (c != '\0') {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
