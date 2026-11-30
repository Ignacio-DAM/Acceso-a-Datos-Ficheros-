package ad.ra1.xml;

import ad.ra1.ficheros.GestorFicheros;
import ad.ra1.modelo.Excursion;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.stream.XMLStreamException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ConversorXml {

    private final GestorFicheros gestor = new GestorFicheros();

    public void transformar(Path xml, Path hoja, Path destino)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        Document origen = XmlSeguro.parsearDom(xml); 
        Transformer transformador = XmlSeguro.fabricaTransformer().newTransformer(new StreamSource(hoja.toFile()));

        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            try (OutputStream salida = Files.newOutputStream(temporal)) {
                transformador.transform(new DOMSource(origen), new StreamResult(salida));
            }
            gestor.reemplazar(temporal, destino);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

       public void aJson(Path xml, Path destino) throws IOException, XMLStreamException {
        List<Excursion> excursiones = new LectorXml().leerConStax(xml);
        String json = construirJson(excursiones);

        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            Files.writeString(temporal, json, StandardCharsets.UTF_8);
            gestor.reemplazar(temporal, destino);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    public static String construirJson(List<Excursion> excursiones) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"excursiones\": [\n");
        for (int i = 0; i < excursiones.size(); i++) {
            Excursion e = excursiones.get(i);
            sb.append("    {")
              .append("\"id\": ").append(e.id()).append(", ")
              .append("\"nombre\": \"").append(escaparJson(e.nombre())).append("\", ")
              .append("\"zona\": \"").append(escaparJson(e.zona())).append("\", ")
              .append("\"dificultad\": \"").append(escaparJson(e.dificultad().etiqueta())).append("\", ")
              .append("\"distanciaKm\": ").append(e.distanciaKm().toPlainString()).append(", ")
              .append("\"plazas\": ").append(e.plazas())
              .append("}");
            sb.append(i < excursiones.size() - 1 ? ",\n" : "\n");
        }
        sb.append("  ]\n}\n");
        return sb.toString();
    }

    





    public static String escaparJson(String texto) {
        StringBuilder sb = new StringBuilder(texto.length() + 8);
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
