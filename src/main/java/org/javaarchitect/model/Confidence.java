package org.javaarchitect.model;

public enum Confidence {
    EXACT, INFERRED, AUTO, MANUAL;

    public String xmlValue() {
        return name().toLowerCase();
    }
}
