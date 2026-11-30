package ad.ra1.ficheros;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystems;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public final class GestorFicheros {

    public Path crearDirectorio(Path directorio) throws IOException {
        return Files.createDirectories(directorio);
    }

    public Path crearFichero(Path fichero) throws IOException {
        Path padre = fichero.toAbsolutePath().getParent();
        if (padre != null) {
            Files.createDirectories(padre);
        }
        return Files.createFile(fichero);
    }

    public Path copiar(Path origen, Path destino, boolean sobrescribir) throws IOException {
        if (sobrescribir) {
            return Files.copy(origen, destino, StandardCopyOption.REPLACE_EXISTING);
        }
        return Files.copy(origen, destino);
    }

    public Path mover(Path origen, Path destino, boolean sobrescribir) throws IOException {
        if (sobrescribir) {
            return Files.move(origen, destino, StandardCopyOption.REPLACE_EXISTING);
        }
        return Files.move(origen, destino);
    }

    public boolean eliminar(Path ruta) throws IOException {
        return Files.deleteIfExists(ruta);
    }
    public void eliminarRecursivo(Path raiz) throws IOException {
        if (!Files.exists(raiz)) {
            return;
        }
        Files.walkFileTree(raiz, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;
                }
                Files.delete(dir); 
                return FileVisitResult.CONTINUE;
            }
        });
    }
    public List<Path> listar(Path directorio) throws IOException {
        try (Stream<Path> flujo = Files.list(directorio)) { 
            return flujo.sorted().toList();
        }
    }
    public List<Path> buscar(Path directorio, String patronGlob) throws IOException {
        List<Path> resultado = new ArrayList<>();
        try (DirectoryStream<Path> flujo = Files.newDirectoryStream(directorio, patronGlob)) {
            for (Path p : flujo) {
                resultado.add(p);
            }
        }
        resultado.sort(null);
        return resultado;
    }

    public List<Path> buscarRecursivo(Path directorio, String patronGlob) throws IOException {
        PathMatcher comparador = FileSystems.getDefault().getPathMatcher("glob:" + patronGlob);
        try (Stream<Path> flujo = Files.walk(directorio)) {
            return flujo.filter(Files::isRegularFile)
                    .filter(p -> comparador.matches(p.getFileName()))
                    .sorted()
                    .toList();
        }
    }

    public long tamanoTotal(Path directorio) throws IOException {
        try (Stream<Path> flujo = Files.walk(directorio)) {
            long total = 0;
            for (Path p : flujo.filter(Files::isRegularFile).toList()) {
                total += Files.size(p);
            }
            return total;
        }
    }

    public String describir(Path ruta) throws IOException {
        BasicFileAttributes attrs = Files.readAttributes(ruta, BasicFileAttributes.class);
        LocalDateTime modificado = LocalDateTime.ofInstant(attrs.lastModifiedTime().toInstant(), ZoneId.systemDefault());
        return "Nombre:       " + ruta.getFileName() + "\n"
                + "Tipo:         " + (attrs.isDirectory() ? "directorio" : "fichero") + "\n"
                + "Tamaño:       " + attrs.size() + " bytes\n"
                + "Modificado:   " + modificado.withNano(0) + "\n"
                + "Legible:      " + Files.isReadable(ruta) + "\n"
                + "Escribible:   " + Files.isWritable(ruta);
    }

    public Path resolverSeguro(Path base, String relativa) {
        Path baseNormal = base.toAbsolutePath().normalize();
        Path resultado = baseNormal.resolve(relativa).normalize();
        if (!resultado.startsWith(baseNormal)) {
            throw new IllegalArgumentException("La ruta «" + relativa + "» se sale del directorio permitido");
        }
        return resultado;
    }

    public Path crearTemporalJuntoA(Path destino) throws IOException {
        Path padre = destino.toAbsolutePath().getParent();
        Files.createDirectories(padre);
        return Files.createTempFile(padre, "tmp-", ".part");
    }

    public void reemplazar(Path temporal, Path destino) throws IOException {
        try {
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
