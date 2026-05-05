package org.javaarchitect.model;

public record ArchDependency(String onFqn, DependencyKind kind, String name) {}
