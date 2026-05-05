package org.javaarchitect.model;

public enum ClassKind {
    CLASS, INTERFACE, ENUM, RECORD, ANNOTATION;

    public String xmlValue() { return name().toLowerCase(); }
}
