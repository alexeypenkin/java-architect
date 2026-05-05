package org.javaarchitect.model;

public enum ProseSource {
    JAVADOC, ANNOTATION, INFERRED, LLM, ARCHITECT;

    public String xmlValue() {
        return name().toLowerCase();
    }
}
