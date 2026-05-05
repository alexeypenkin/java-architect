package org.javaarchitect.model;

public enum DependencyKind {
    INJECTED, COMPOSED, ASSOCIATED, STATIC;

    public String xmlValue() { return name().toLowerCase(); }
}
