package org.javaarchitect.model;

public enum Visibility {
    PUBLIC, PROTECTED, PACKAGE, PRIVATE;

    public String xmlValue() { return name().toLowerCase(); }
}
