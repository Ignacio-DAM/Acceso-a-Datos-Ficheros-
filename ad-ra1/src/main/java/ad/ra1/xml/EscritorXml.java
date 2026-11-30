package ad.ra1.xml;

import ad.ra1.ficheros.GestorFicheros;
import ad.ra1.modelo.Excursion;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;


public class EscritorXml {

    private final GestorFicheros gestor = new GestorFicheros();

    public void escribirConDom(Path destino, LocalDate fecha, List<Excursion> excursiones)
            throws IOException, ParserConfigurationException, TransformerException {
        Document doc = XmlSeguro.fabricaDom().newDocumentBuilder().newDocument();
        Element raiz = doc.createElement("excursiones");
        raiz.setAttribute("fecha", fecha.toString());
        doc.appendChild(raiz);
        for (Excursion e : excursiones) {
            raiz.appendChild(crearElemento(doc, e));
        }
        guardar(doc, destino);
    }

    public void anadirExcursion(Path fichero, Excursion nueva)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        Document doc = XmlSeguro.parsearDom(fichero);
        if (buscar(doc, nueva.id()) != null) {
            throw new IllegalArgumentException("Ya existe una excursión con id " + nueva.id());
        }
        doc.getDocumentElement().appendChild(crearElemento(doc, nueva));
        guardar(doc, fichero);
    }
    public boolean actualizarPlazas(Path fichero, int id, int nuevasPlazas)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        if (nuevasPlazas < 0) {
            throw new IllegalArgumentException("Las plazas no pueden ser negativas");
        }
        Document doc = XmlSeguro.parsearDom(fichero);
        Element excursion = buscar(doc, id);
        if (excursion == null) {
            return false;
        }
        excursion.getElementsByTagName("plazas").item(0).setTextContent(Integer.toString(nuevasPlazas));
        guardar(doc, fichero);
        return true;
    }

    public boolean eliminarExcursion(Path fichero, int id)
            throws IOException, SAXException, ParserConfigurationException, TransformerException {
        Document doc = XmlSeguro.parsearDom(fichero);
        Element excursion = buscar(doc, id);
        if (excursion == null) {
            return false;
        }
        excursion.getParentNode().removeChild(excursion);
        guardar(doc, fichero);
        return true;
    }

    private Element buscar(Document doc, int id) {
        NodeList nodos = doc.getElementsByTagName("excursion");
        for (int i = 0; i < nodos.getLength(); i++) {
            Element e = (Element) nodos.item(i);
            if (e.getAttribute("id").trim().equals(Integer.toString(id))) {
                return e;
            }
        }
        return null;
    }

    private Element crearElemento(Document doc, Excursion x) {
        Element e = doc.createElement("excursion");
        e.setAttribute("id", Integer.toString(x.id()));
        e.appendChild(campo(doc, "nombre", x.nombre()));
        e.appendChild(campo(doc, "zona", x.zona()));
        e.appendChild(campo(doc, "dificultad", x.dificultad().etiqueta()));
        Element distancia = campo(doc, "distancia", x.distanciaKm().toPlainString());
        distancia.setAttribute("unidad", "km");
        e.appendChild(distancia);
        e.appendChild(campo(doc, "plazas", Integer.toString(x.plazas())));
        return e;
    }

    private Element campo(Document doc, String nombre, String valor) {
        Element e = doc.createElement(nombre);
        e.setTextContent(valor); 
        return e;
    }

    
    private void guardar(Document doc, Path destino) throws IOException, TransformerException {
        quitarEspaciosVacios(doc.getDocumentElement()); 

        Transformer t = XmlSeguro.fabricaTransformer().newTransformer();
        t.setOutputProperty(OutputKeys.INDENT, "yes");
        t.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "4");
        t.setOutputProperty(OutputKeys.ENCODING, "UTF-8");

        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            try (OutputStream salida = Files.newOutputStream(temporal)) {
                t.transform(new DOMSource(doc), new StreamResult(salida));
            }
            gestor.reemplazar(temporal, destino);
        } finally {
            Files.deleteIfExists(temporal); 
        }
    }

    private void quitarEspaciosVacios(Node nodo) {
        NodeList hijos = nodo.getChildNodes();
        for (int i = hijos.getLength() - 1; i >= 0; i--) {
            Node hijo = hijos.item(i);
            if (hijo.getNodeType() == Node.TEXT_NODE && hijo.getTextContent().isBlank()) {
                nodo.removeChild(hijo);
            } else if (hijo.getNodeType() == Node.ELEMENT_NODE) {
                quitarEspaciosVacios(hijo);
            }
        }
    }

    public void escribirConStax(Path destino, LocalDate fecha, List<Excursion> excursiones)
            throws IOException, XMLStreamException {
        Path temporal = gestor.crearTemporalJuntoA(destino);
        try {
            try (OutputStream salida = Files.newOutputStream(temporal)) {
                XMLStreamWriter w = XMLOutputFactory.newFactory().createXMLStreamWriter(salida, "UTF-8");
                try {
                    w.writeStartDocument("UTF-8", "1.0");
                    w.writeCharacters("\n");
                    w.writeStartElement("excursiones");
                    w.writeAttribute("fecha", fecha.toString());
                    for (Excursion e : excursiones) {
                        w.writeCharacters("\n    ");
                        w.writeStartElement("excursion");
                        w.writeAttribute("id", Integer.toString(e.id()));
                        campo(w, "nombre", e.nombre());
                        campo(w, "zona", e.zona());
                        campo(w, "dificultad", e.dificultad().etiqueta());
                        w.writeCharacters("\n        ");
                        w.writeStartElement("distancia");
                        w.writeAttribute("unidad", "km");
                        w.writeCharacters(e.distanciaKm().toPlainString());
                        w.writeEndElement();
                        campo(w, "plazas", Integer.toString(e.plazas()));
                        w.writeCharacters("\n    ");
                        w.writeEndElement(); 
                    }
                    w.writeCharacters("\n");
                    w.writeEndElement(); 
                    w.writeEndDocument();
                    w.flush();
                } finally {
                    w.close();
                }
            }
            gestor.reemplazar(temporal, destino);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private void campo(XMLStreamWriter w, String nombre, String valor) throws XMLStreamException {
        w.writeCharacters("\n        ");
        w.writeStartElement(nombre);
        w.writeCharacters(valor); 
        w.writeEndElement();
    }
}
