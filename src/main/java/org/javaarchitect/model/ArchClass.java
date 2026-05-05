package org.javaarchitect.model;

import java.util.ArrayList;
import java.util.List;

public final class ArchClass {
    private final String id;
    private final String fqn;
    private final String file;
    private final ClassKind kind;
    private final Stereotype stereotype;
    private final Tx tx;
    private final Visibility visibility;
    private final boolean isAbstract;
    private final boolean isSealed;
    private final ArchProse intent;
    private final ArchTypeRef extendsRef;
    private final List<ArchTypeRef> implementsRefs;
    private final List<ArchDependency> depends;
    private final List<ArchProse> invariants;
    private final List<ArchOperation> operations;
    private final Confidence confidence;

    private ArchClass(Builder b) {
        this.id = b.id;
        this.fqn = b.fqn;
        this.file = b.file;
        this.kind = b.kind;
        this.stereotype = b.stereotype;
        this.tx = b.tx;
        this.visibility = b.visibility;
        this.isAbstract = b.isAbstract;
        this.isSealed = b.isSealed;
        this.intent = b.intent;
        this.extendsRef = b.extendsRef;
        this.implementsRefs = List.copyOf(b.implementsRefs);
        this.depends = List.copyOf(b.depends);
        this.invariants = List.copyOf(b.invariants);
        this.operations = List.copyOf(b.operations);
        this.confidence = b.confidence;
    }

    public String id() { return id; }
    public String fqn() { return fqn; }
    public String file() { return file; }
    public ClassKind kind() { return kind; }
    public Stereotype stereotype() { return stereotype; }
    public Tx tx() { return tx; }
    public Visibility visibility() { return visibility; }
    public boolean isAbstract() { return isAbstract; }
    public boolean isSealed() { return isSealed; }
    public ArchProse intent() { return intent; }
    public ArchTypeRef extendsRef() { return extendsRef; }
    public List<ArchTypeRef> implementsRefs() { return implementsRefs; }
    public List<ArchDependency> depends() { return depends; }
    public List<ArchProse> invariants() { return invariants; }
    public List<ArchOperation> operations() { return operations; }
    public Confidence confidence() { return confidence; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String id;
        private String fqn;
        private String file;
        private ClassKind kind = ClassKind.CLASS;
        private Stereotype stereotype = Stereotype.NONE;
        private Tx tx = Tx.NONE;
        private Visibility visibility = Visibility.PUBLIC;
        private boolean isAbstract;
        private boolean isSealed;
        private ArchProse intent;
        private ArchTypeRef extendsRef;
        private final List<ArchTypeRef> implementsRefs = new ArrayList<>();
        private final List<ArchDependency> depends = new ArrayList<>();
        private final List<ArchProse> invariants = new ArrayList<>();
        private final List<ArchOperation> operations = new ArrayList<>();
        private Confidence confidence = Confidence.EXACT;

        public Builder id(String v) { this.id = v; return this; }
        public Builder fqn(String v) { this.fqn = v; return this; }
        public Builder file(String v) { this.file = v; return this; }
        public Builder kind(ClassKind v) { this.kind = v; return this; }
        public Builder stereotype(Stereotype v) { this.stereotype = v; return this; }
        public Builder tx(Tx v) { this.tx = v; return this; }
        public Builder visibility(Visibility v) { this.visibility = v; return this; }
        public Builder isAbstract(boolean v) { this.isAbstract = v; return this; }
        public Builder isSealed(boolean v) { this.isSealed = v; return this; }
        public Builder intent(ArchProse v) { this.intent = v; return this; }
        public Builder extendsRef(ArchTypeRef v) { this.extendsRef = v; return this; }
        public Builder addImplements(ArchTypeRef v) { if (v != null) implementsRefs.add(v); return this; }
        public Builder addDepends(ArchDependency v) { if (v != null) depends.add(v); return this; }
        public Builder addInvariant(ArchProse v) { if (v != null) invariants.add(v); return this; }
        public Builder addOperation(ArchOperation v) { if (v != null) operations.add(v); return this; }
        public Builder confidence(Confidence v) { this.confidence = v; return this; }

        public ArchClass build() { return new ArchClass(this); }
    }
}
