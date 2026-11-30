package ad.ra1.xml;

import ad.ra1.modelo.Dificultad;
import ad.ra1.modelo.Excursion;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.Attributes;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactoryConfigurationException;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class LectorXml {

    public List<Excursion> leerConDom(Path fichero) throws IOException, SAXException, ParserConfigurationException {
        Document doc = XmlSeguro.parsearDom(fichero);
        NodeList nodos = doc.getElementsByTagName("excursion");
        List<Excursion> excursiones = new ArrayList<>();
        for (int i = 0; i < nodos.getLength(); i++) {
            excursiones.add(aExcursion((Element) nodos.item(i)));
        }
        return excursiones;
    }

    
    static Excursion aExcursion(Element e) {
        return new Excursion(
                Integer.parseInt(e.getAttribute("id").trim()),
                texto(e, "nombre"),
                texto(e, "zona"),
                Dificultad.deTexto(texto(e, "dificultad")),
                new BigDecimal(texto(e, "distancia")),
                Integer.parseInt(texto(e, "plazas")));
    }

    private static String texto(Element padre, String hijo) {
        NodeList lista = padre.getElementsByTagName(hijo);
        if (lista.getLength() == 0) {
            throw new IllegalArgumentException("Falta el elemento <" + hijo + "> en una excursión");
        }
        Node nodo = lista.item(0);
        return nodo.getTextContent().trim();
    }

    public List<Excursion> leerConSax(Path fichero) throws IOException, SAXException, ParserConfigurationException {
        SAXParser analizador = XmlSeguro.fabricaSax().newSAXParser();
        ManejadorExcursiones manejador = new ManejadorExcursiones();
        try (InputStream entrada = Files.newInputStream(fichero)) {
            analizador.parse(entrada, manejador);
        }
        return manejador.excursiones;
    }

    
    private static final class ManejadorExcursiones extends DefaultHandler {
        private final List<Excursion> excursiones = new ArrayList<>();
        private final StringBuilder texto = new StringBuilder();
        private int id;
        private String nombre;
        private String zona;
        private Dificultad dificultad;
        private BigDecimal distancia;
        private int plazas;

        @Override
        public void startElement(String uri, String localName, String qName, Attributes atributos) {
            texto.setLength(0); 
            if (qName.equals("excursion")) {
                id = Integer.parseInt(atributos.getValue("id").trim());
                nombre = null;
                zona = null;
                dificultad = null;
                distancia = null;
                plazas = 0;
            }
        }

        @Override
        public void characters(char[] ch, int inicio, int longitud) {
            texto.append(ch, inicio, longitud); 
        }

        @Override
        public void endElement(String uri, String localName, String qName) {
            String contenido = texto.toString().trim();
            switch (qName) {
                case "nombre" -> nombre = contenido;
                case "zona" -> zona = contenido;
                case "dificultad" -> dificultad = Dificultad.deTexto(contenido);
                case "distancia" -> distancia = new BigDecimal(contenido);
                case "plazas" -> plazas = Integer.parseInt(contenido);
                case "excursion" -> excursiones.add(new Excursion(id, nombre, zona, dificultad, distancia, plazas));
                default -> {  }
            }
        }
    }


    public List<Excursion> leerConStax(Path fichero) throws IOException, XMLStreamException {
        List<Excursion> excursiones = new ArrayList<>();
        try (InputStream entrada = Files.newInputStream(fichero)) {
            XMLStreamReader lector = XmlSeguro.fabricaStax().createXMLStreamReader(entrada);
            try {
                int id = 0;
                String nombre = null;
                String zona = null;
                Dificultad dificultad = null;
                BigDecimal distancia = null;
                int plazas = 0;
                while (lector.hasNext()) {
                    int evento = lector.next();
                    if (evento == XMLStreamConstants.START_ELEMENT) {
                        switch (lector.getLocalName()) {
                            case "excursion" -> {
                                id = Integer.parseInt(lector.getAttributeValue(null, "id").trim());
                                nombre = null;
                                zona = null;
                                dificultad = null;
                                distancia = null;
                                plazas = 0;
                            }
                            case "nombre" -> nombre = lector.getElementText().trim();
                            case "zona" -> zona = lector.getElementText().trim();
                            case "dificultad" -> dificultad = Dificultad.deTexto(lector.getElementText());
                            case "distancia" -> distancia = new BigDecimal(lector.getElementText().trim());
                            case "plazas" -> plazas = Integer.parseInt(lector.getElementText().trim());
                            default -> {  }
                        }
                    } else if (evento == XMLStreamConstants.END_ELEMENT && lector.getLocalName().equals("excursion")) {
                        excursiones.add(new Excursion(id, nombre, zona, dificultad, distancia, plazas));
                    }
                }
            } finally {
                lector.close(); 
            }
        }
        return excursiones;
    }

    public List<Excursion> filtrarPorDistanciaMinima(Path fichero, BigDecimal minimo)
            throws IOException, SAXException, ParserConfigurationException, XPathExpressionException,
            XPathFactoryConfigurationException {
        Document doc = XmlSeguro.parsearDom(fichero);
        XPath xpath = XmlSeguro.fabricaXPath().newXPath();
        xpath.setXPathVariableResolver(nombre -> "min".equals(nombre.getLocalPart()) ? minimo.doubleValue() : null);

        NodeList nodos = (NodeList) xpath.evaluate("/excursiones/excursion[number(distancia) > $min]", doc, XPathConstants.NODESET);
        List<Excursion> excursiones = new ArrayList<>();
        for (int i = 0; i < nodos.getLength(); i++) {
            excursiones.add(aExcursion((Element) nodos.item(i)));
        }
        return excursiones;
    }

    public Optional<Excursion> buscarPorId(Path fichero, int id)
            throws IOException, SAXException, ParserConfigurationException, XPathExpressionException,
            XPathFactoryConfigurationException {
        Document doc = XmlSeguro.parsearDom(fichero);
        XPath xpath = XmlSeguro.fabricaXPath().newXPath();
        xpath.setXPathVariableResolver(nombre -> "id".equals(nombre.getLocalPart()) ? (double) id : null);

        NodeList nodos = (NodeList) xpath.evaluate("/excursiones/excursion[@id = $id]", doc, XPathConstants.NODESET);
        if (nodos.getLength() == 0) {
            return Optional.empty();
        }
        return Optional.of(aExcursion((Element) nodos.item(0)));
    }

    public String leerFecha(Path fichero)
            throws IOException, SAXException, ParserConfigurationException, XPathExpressionException,
            XPathFactoryConfigurationException {
        Document doc = XmlSeguro.parsearDom(fichero);
        return XmlSeguro.fabricaXPath().newXPath().evaluate("/excursiones/@fecha", doc);
    }
}
