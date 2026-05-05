package org.javaarchitect.emitter;

import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Path;

/**
 * XSD validation for arch XML files. Optional but useful in CI to catch
 * malformed architect edits before they reach the developer agent.
 */
public final class XsdValidator {

    private final Validator validator;

    public XsdValidator(Path xsdFile) throws SAXException {
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        Schema schema = factory.newSchema(xsdFile.toFile());
        this.validator = schema.newValidator();
    }

    public synchronized void validate(Path xmlFile) throws IOException, SAXException {
        validator.validate(new StreamSource(xmlFile.toFile()));
    }

    public synchronized void validate(String xml) throws IOException, SAXException {
        validator.validate(new StreamSource(new StringReader(xml)));
    }
}
