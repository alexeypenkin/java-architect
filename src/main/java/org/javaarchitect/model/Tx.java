package org.javaarchitect.model;

public enum Tx {
    NONE, INHERIT, REQUIRED, REQUIRES_NEW, SUPPORTS, MANDATORY,
    NEVER, NOT_SUPPORTED, READ_ONLY;

    public String xmlValue() { return name(); }
}
