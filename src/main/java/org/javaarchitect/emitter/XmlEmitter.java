package org.javaarchitect.emitter;

import org.javaarchitect.model.ArchClass;
import org.javaarchitect.model.ArchDependency;
import org.javaarchitect.model.ArchOperation;
import org.javaarchitect.model.ArchProse;
import org.javaarchitect.model.ArchThrows;
import org.javaarchitect.model.ArchTypeRef;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes ArchClass objects to per-class XML files under an output root.
 *
 * Output is intentionally hand-rolled for stable, diff-friendly formatting
 * (fixed element order, fixed indentation, deterministic attribute order).
 */
public final class XmlEmitter {

    private static final String NAMESPACE = "https://java-architect.org/arch/v1";
    private static final String INDENT = "  ";

    private final Path outputRoot;

    public XmlEmitter(Path outputRoot) {
        this.outputRoot = outputRoot;
    }

    public Path write(ArchClass cls) throws IOException {
        Path target = pathFor(cls);
        Files.createDirectories(target.getParent());
        String xml = render(cls);
        Files.writeString(target, xml, StandardCharsets.UTF_8);
        return target;
    }

    public Path pathFor(ArchClass cls) {
        String[] parts = cls.fqn().split("\\.");
        Path p = outputRoot;
        for (int i = 0; i < parts.length - 1; i++) p = p.resolve(parts[i]);
        return p.resolve(parts[parts.length - 1] + ".arch.xml");
    }

    private String render(ArchClass cls) {
        StringBuilder sb = new StringBuilder(2048);
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append("<class xmlns=\"").append(NAMESPACE).append("\"");
        attr(sb, "id", cls.id());
        attr(sb, "fqn", cls.fqn());
        attr(sb, "file", cls.file());
        attr(sb, "kind", cls.kind().xmlValue());
        if (cls.stereotype() != org.javaarchitect.model.Stereotype.NONE) {
            attr(sb, "stereotype", cls.stereotype().xmlValue());
        }
        if (cls.tx() != org.javaarchitect.model.Tx.NONE) {
            attr(sb, "tx", cls.tx().xmlValue());
        }
        if (cls.visibility() != org.javaarchitect.model.Visibility.PUBLIC) {
            attr(sb, "visibility", cls.visibility().xmlValue());
        }
        if (cls.isAbstract()) attr(sb, "abstract", "true");
        if (cls.isSealed()) attr(sb, "sealed", "true");
        if (cls.confidence() != org.javaarchitect.model.Confidence.EXACT) {
            attr(sb, "confidence", cls.confidence().xmlValue());
        }
        sb.append(">\n");

        if (cls.intent() != null) {
            renderProse(sb, INDENT, "intent", cls.intent());
        }
        if (cls.extendsRef() != null) {
            renderTypeRef(sb, INDENT, "extends", cls.extendsRef());
        }
        for (ArchTypeRef impl : cls.implementsRefs()) {
            renderTypeRef(sb, INDENT, "implements", impl);
        }
        for (ArchDependency dep : cls.depends()) {
            renderDependency(sb, INDENT, dep);
        }
        for (ArchProse inv : cls.invariants()) {
            renderProse(sb, INDENT, "invariant", inv);
        }
        for (ArchOperation op : cls.operations()) {
            renderOperation(sb, INDENT, op);
        }
        sb.append("</class>\n");
        return sb.toString();
    }

    private void renderOperation(StringBuilder sb, String indent, ArchOperation op) {
        sb.append(indent).append("<operation");
        attr(sb, "id", op.id());
        attr(sb, "name", op.name());
        if (op.visibility() != org.javaarchitect.model.Visibility.PUBLIC) {
            attr(sb, "visibility", op.visibility().xmlValue());
        }
        if (op.isStatic()) attr(sb, "static", "true");
        if (op.isAbstract()) attr(sb, "abstract", "true");
        if (op.tx() != org.javaarchitect.model.Tx.INHERIT) {
            attr(sb, "tx", op.tx().xmlValue());
        }
        if (op.api() != null) attr(sb, "api", op.api());
        if (op.confidence() != org.javaarchitect.model.Confidence.EXACT) {
            attr(sb, "confidence", op.confidence().xmlValue());
        }
        sb.append(">\n");
        String inner = indent + INDENT;
        sb.append(inner).append("<signature>").append(escape(op.signature())).append("</signature>\n");
        if (op.summary() != null) renderProse(sb, inner, "summary", op.summary());
        for (ArchProse pre : op.preconditions()) renderProse(sb, inner, "pre", pre);
        for (ArchProse post : op.postconditions()) renderProse(sb, inner, "post", post);
        for (ArchProse fx : op.effects()) renderProse(sb, inner, "effects", fx);
        for (ArchThrows t : op.throwsList()) renderThrows(sb, inner, t);
        for (ArchProse ex : op.examples()) renderProse(sb, inner, "example", ex);
        sb.append(indent).append("</operation>\n");
    }

    private void renderProse(StringBuilder sb, String indent, String tag, ArchProse prose) {
        sb.append(indent).append("<").append(tag);
        if (prose.confidence() != org.javaarchitect.model.Confidence.EXACT) {
            attr(sb, "confidence", prose.confidence().xmlValue());
        }
        if (prose.source() != org.javaarchitect.model.ProseSource.JAVADOC) {
            attr(sb, "source", prose.source().xmlValue());
        }
        sb.append(">").append(escape(prose.text())).append("</").append(tag).append(">\n");
    }

    private void renderTypeRef(StringBuilder sb, String indent, String tag, ArchTypeRef ref) {
        sb.append(indent).append("<").append(tag);
        attr(sb, "fqn", ref.fqn());
        sb.append("/>\n");
    }

    private void renderDependency(StringBuilder sb, String indent, ArchDependency dep) {
        sb.append(indent).append("<depends");
        attr(sb, "on", dep.onFqn());
        attr(sb, "kind", dep.kind().xmlValue());
        if (dep.name() != null) attr(sb, "name", dep.name());
        sb.append("/>\n");
    }

    private void renderThrows(StringBuilder sb, String indent, ArchThrows t) {
        sb.append(indent).append("<throws");
        attr(sb, "type", t.typeFqn());
        if (t.when() != null) attr(sb, "when", t.when());
        if (t.description() != null && !t.description().isEmpty()) {
            sb.append(">").append(escape(t.description())).append("</throws>\n");
        } else {
            sb.append("/>\n");
        }
    }

    private static void attr(StringBuilder sb, String name, String value) {
        sb.append(' ').append(name).append("=\"").append(escape(value)).append('"');
    }

    private static String escape(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&'  -> out.append("&amp;");
                case '<'  -> out.append("&lt;");
                case '>'  -> out.append("&gt;");
                case '"'  -> out.append("&quot;");
                case '\'' -> out.append("&apos;");
                default   -> out.append(c);
            }
        }
        return out.toString();
    }
}
