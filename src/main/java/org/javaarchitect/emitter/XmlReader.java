package org.javaarchitect.emitter;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Minimal reader for arch XML — only the parts verify mode needs:
 * class id + fqn, and operation id + signature.
 *
 * Avoids the round-trip cost of materialising the full ArchClass model.
 */
public final class XmlReader {

    private final DocumentBuilder builder;

    public XmlReader() {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setNamespaceAware(true);
            this.builder = dbf.newDocumentBuilder();
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException(e);
        }
    }

    public ClassSnapshot readFile(Path file) throws IOException {
        try (Reader r = Files.newBufferedReader(file)) {
            return read(r);
        }
    }

    public ClassSnapshot readString(String xml) throws IOException {
        return read(new StringReader(xml));
    }

    private ClassSnapshot read(Reader r) throws IOException {
        try {
            Document doc = builder.parse(new InputSource(r));
            Element root = doc.getDocumentElement();
            String id = root.getAttribute("id");
            String fqn = root.getAttribute("fqn");
            Map<String, OperationSnapshot> ops = new LinkedHashMap<>();
            NodeList children = root.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node n = children.item(i);
                if (n.getNodeType() != Node.ELEMENT_NODE) continue;
                Element el = (Element) n;
                if (!"operation".equals(el.getLocalName())) continue;
                String opId = el.getAttribute("id");
                String name = el.getAttribute("name");
                String signature = textOfChild(el, "signature");
                ops.put(opId, new OperationSnapshot(opId, name, signature));
            }
            return new ClassSnapshot(id, fqn, ops);
        } catch (Exception e) {
            throw new IOException("Failed to parse arch XML: " + e.getMessage(), e);
        }
    }

    private static String textOfChild(Element parent, String localName) {
        NodeList kids = parent.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            Node n = kids.item(i);
            if (n.getNodeType() == Node.ELEMENT_NODE
                    && localName.equals(n.getLocalName())) {
                return n.getTextContent().trim();
            }
        }
        return "";
    }

    public record ClassSnapshot(String id, String fqn, Map<String, OperationSnapshot> operations) {
        public Set<String> operationIds() {
            return new LinkedHashSet<>(operations.keySet());
        }
    }

    public record OperationSnapshot(String id, String name, String signature) {}
}
