package ad.ra1.servicio;

import ad.ra1.ficheros.GestorFicheros;
import ad.ra1.modelo.Excursion;
import ad.ra1.xml.ConversorXml;
import ad.ra1.xml.EscritorXml;
import ad.ra1.xml.LectorXml;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.stream.XMLStreamException;
import javax.xml.transform.TransformerException;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactoryConfigurationException;
import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ServicioExcursiones {

    private static final Logger LOG = Logger.getLogger(ServicioExcursiones.class.getName());
    
    public enum Metodo {
        
        DOM,
        
        SAX,
        
        STAX
    }

    @FunctionalInterface
    private interface Operacion<T> {
        T ejecutar() throws Exception;
    }

    private final LectorXml lector = new LectorXml();
    private final EscritorXml escritor = new EscritorXml();
    private final ConversorXml conversor = new ConversorXml();
    private final GestorFicheros gestor = new GestorFicheros();



    public List<Excursion> cargar(Path xml, Metodo metodo) throws ExcursionesException {
        return ejecutar(xml, () -> switch (metodo) {
            case DOM -> lector.leerConDom(xml);
            case SAX -> lector.leerConSax(xml);
            case STAX -> lector.leerConStax(xml);
        });
    }

    public void guardar(Path destino, LocalDate fecha, List<Excursion> excursiones) throws ExcursionesException {
        ejecutar(destino, () -> {
            escritor.escribirConStax(destino, fecha, excursiones);
            return null;
        });
    }

    public void anadirExcursion(Path xml, Excursion nueva) throws ExcursionesException {
        ejecutar(xml, () -> {
            escritor.anadirExcursion(xml, nueva);
            return null;
        });
    }

    public void exportar(Path xml, Path hoja, Path destino) throws ExcursionesException {
        ejecutar(xml, () -> {
            conversor.transformar(xml, hoja, destino);
            return null;
        });
    }

    public void exportarJson(Path xml, Path destino) throws ExcursionesException {
        ejecutar(xml, () -> {
            conversor.aJson(xml, destino);
            return null;
        });
    }

    public void copiaDeSeguridad(Path xml, Path copia) throws ExcursionesException {
        ejecutar(copia, () -> {
            gestor.copiar(xml, copia, false);
            return null;
        });
    }

    

    private <T> T ejecutar(Path fichero, Operacion<T> operacion) throws ExcursionesException {
        String nombre = fichero.getFileName().toString(); 
        try {
            return operacion.ejecutar();

        
        } catch (NoSuchFileException e) {
            throw error("No existe el fichero «" + soloNombre(e.getFile(), nombre) + "».", e);
        } catch (AccessDeniedException e) {
            throw error("No tienes permiso para acceder a «" + soloNombre(e.getFile(), nombre) + "».", e);
        } catch (FileAlreadyExistsException e) {
            throw error("El fichero «" + soloNombre(e.getFile(), nombre) + "» ya existe.", e);
        } catch (IOException e) {
            throw error("No se pudo leer o escribir «" + nombre + "».", e);

        
        } catch (SAXParseException e) {
            throw error("El XML de «" + nombre + "» no está bien formado o no está permitido "
                    + "(línea " + e.getLineNumber() + ", columna " + e.getColumnNumber() + ").", e);
        } catch (SAXException | XMLStreamException e) {
            throw error("El contenido XML de «" + nombre + "» no es válido o no está permitido.", e);
        } catch (TransformerException | ParserConfigurationException | XPathExpressionException
                 | XPathFactoryConfigurationException e) {
            throw error("Error interno al procesar el XML de «" + nombre + "».", e);

        
        } catch (NumberFormatException e) {
            throw error("Hay un número con formato incorrecto en «" + nombre + "».", e);
        } catch (IllegalArgumentException e) {
            throw error("Datos no válidos en «" + nombre + "»: " + e.getMessage(), e);

        
        } catch (Exception e) {
            throw error("Error inesperado al trabajar con «" + nombre + "».", e);
        }
    }

    
    private static String soloNombre(String ruta, String porDefecto) {
        if (ruta == null) {
            return porDefecto;
        }
        Path nombre = Path.of(ruta).getFileName();
        return nombre == null ? porDefecto : nombre.toString();
    }

    
    private ExcursionesException error(String mensajeUsuario, Exception causa) {
        LOG.log(Level.WARNING, "{0} | Causa: {1}", new Object[]{mensajeUsuario, causa});
        LOG.log(Level.FINE, "Detalle técnico", causa); 
        return new ExcursionesException(mensajeUsuario, causa);
    }
}
