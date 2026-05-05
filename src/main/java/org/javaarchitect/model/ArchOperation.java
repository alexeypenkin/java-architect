package org.javaarchitect.model;

import java.util.ArrayList;
import java.util.List;

public final class ArchOperation {
    private final String id;
    private final String name;
    private final String signature;
    private final Visibility visibility;
    private final boolean isStatic;
    private final boolean isAbstract;
    private final Tx tx;
    private final String api;
    private final ArchProse summary;
    private final List<ArchProse> preconditions;
    private final List<ArchProse> postconditions;
    private final List<ArchProse> effects;
    private final List<ArchThrows> throwsList;
    private final List<ArchProse> examples;
    private final Confidence confidence;

    public ArchOperation(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.signature = b.signature;
        this.visibility = b.visibility;
        this.isStatic = b.isStatic;
        this.isAbstract = b.isAbstract;
        this.tx = b.tx;
        this.api = b.api;
        this.summary = b.summary;
        this.preconditions = List.copyOf(b.preconditions);
        this.postconditions = List.copyOf(b.postconditions);
        this.effects = List.copyOf(b.effects);
        this.throwsList = List.copyOf(b.throwsList);
        this.examples = List.copyOf(b.examples);
        this.confidence = b.confidence;
    }

    public String id() { return id; }
    public String name() { return name; }
    public String signature() { return signature; }
    public Visibility visibility() { return visibility; }
    public boolean isStatic() { return isStatic; }
    public boolean isAbstract() { return isAbstract; }
    public Tx tx() { return tx; }
    public String api() { return api; }
    public ArchProse summary() { return summary; }
    public List<ArchProse> preconditions() { return preconditions; }
    public List<ArchProse> postconditions() { return postconditions; }
    public List<ArchProse> effects() { return effects; }
    public List<ArchThrows> throwsList() { return throwsList; }
    public List<ArchProse> examples() { return examples; }
    public Confidence confidence() { return confidence; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String id;
        private String name;
        private String signature;
        private Visibility visibility = Visibility.PUBLIC;
        private boolean isStatic;
        private boolean isAbstract;
        private Tx tx = Tx.INHERIT;
        private String api;
        private ArchProse summary;
        private final List<ArchProse> preconditions = new ArrayList<>();
        private final List<ArchProse> postconditions = new ArrayList<>();
        private final List<ArchProse> effects = new ArrayList<>();
        private final List<ArchThrows> throwsList = new ArrayList<>();
        private final List<ArchProse> examples = new ArrayList<>();
        private Confidence confidence = Confidence.EXACT;

        public Builder id(String v) { this.id = v; return this; }
        public Builder name(String v) { this.name = v; return this; }
        public Builder signature(String v) { this.signature = v; return this; }
        public Builder visibility(Visibility v) { this.visibility = v; return this; }
        public Builder isStatic(boolean v) { this.isStatic = v; return this; }
        public Builder isAbstract(boolean v) { this.isAbstract = v; return this; }
        public Builder tx(Tx v) { this.tx = v; return this; }
        public Builder api(String v) { this.api = v; return this; }
        public Builder summary(ArchProse v) { this.summary = v; return this; }
        public Builder addPre(ArchProse v) { if (v != null) preconditions.add(v); return this; }
        public Builder addPost(ArchProse v) { if (v != null) postconditions.add(v); return this; }
        public Builder addEffect(ArchProse v) { if (v != null) effects.add(v); return this; }
        public Builder addThrows(ArchThrows v) { if (v != null) throwsList.add(v); return this; }
        public Builder addExample(ArchProse v) { if (v != null) examples.add(v); return this; }
        public Builder confidence(Confidence v) { this.confidence = v; return this; }

        public ArchOperation build() { return new ArchOperation(this); }
    }
}
