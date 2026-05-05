package org.javaarchitect.extractor;

import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.nodeTypes.NodeWithJavadoc;
import com.github.javaparser.javadoc.Javadoc;
import com.github.javaparser.javadoc.JavadocBlockTag;
import org.javaarchitect.model.ArchProse;
import org.javaarchitect.model.ArchThrows;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Reads Javadoc into structured prose elements. Recognises the standard
 * tags (@param, @return, @throws) and a small set of optional custom tags
 * (@intent, @invariant, @pre, @post, @effect, @example) that architects
 * can use in source if they prefer code-as-source-of-truth.
 */
public final class JavadocAnalyzer {

    private JavadocAnalyzer() {}

    public static Optional<ArchProse> intentForType(TypeDeclaration<?> td) {
        return javadoc(td).map(jd -> {
            String custom = customTag(jd, "intent");
            if (custom != null) return ArchProse.fromJavadoc(custom);
            String desc = jd.getDescription().toText().trim();
            return desc.isEmpty() ? null : ArchProse.fromJavadoc(firstSentence(desc));
        }).filter(p -> p != null);
    }

    public static List<ArchProse> invariantsForType(TypeDeclaration<?> td) {
        List<ArchProse> out = new ArrayList<>();
        javadoc(td).ifPresent(jd -> {
            for (JavadocBlockTag tag : jd.getBlockTags()) {
                if ("invariant".equalsIgnoreCase(tag.getTagName())) {
                    out.add(ArchProse.fromJavadoc(tag.getContent().toText().trim()));
                }
            }
        });
        return out;
    }

    public static Optional<ArchProse> summaryForMethod(MethodDeclaration md) {
        return javadoc(md).map(jd -> {
            String desc = jd.getDescription().toText().trim();
            return desc.isEmpty() ? null : ArchProse.fromJavadoc(firstSentence(desc));
        }).filter(p -> p != null);
    }

    public static List<ArchProse> preForMethod(MethodDeclaration md) {
        return customTagsAsProse(md, "pre");
    }

    public static List<ArchProse> postForMethod(MethodDeclaration md) {
        List<ArchProse> out = new ArrayList<>(customTagsAsProse(md, "post"));
        javadoc(md).ifPresent(jd -> {
            for (JavadocBlockTag tag : jd.getBlockTags()) {
                if (tag.getType() == JavadocBlockTag.Type.RETURN) {
                    String content = tag.getContent().toText().trim();
                    if (!content.isEmpty()) {
                        out.add(ArchProse.fromJavadoc("returns " + content));
                    }
                }
            }
        });
        return out;
    }

    public static List<ArchProse> effectsForMethod(MethodDeclaration md) {
        List<ArchProse> out = new ArrayList<>(customTagsAsProse(md, "effect"));
        out.addAll(customTagsAsProse(md, "effects"));
        return out;
    }

    public static List<ArchProse> examplesForMethod(MethodDeclaration md) {
        return customTagsAsProse(md, "example");
    }

    /**
     * Map @throws Javadoc tags to ArchThrows. The "when" attribute is
     * filled from the tag content; the declared throws clause is merged
     * separately by the caller.
     */
    public static Map<String, ArchThrows> throwsTagsForMethod(MethodDeclaration md) {
        Map<String, ArchThrows> map = new LinkedHashMap<>();
        javadoc(md).ifPresent(jd -> {
            for (JavadocBlockTag tag : jd.getBlockTags()) {
                if (tag.getType() == JavadocBlockTag.Type.THROWS
                        || tag.getType() == JavadocBlockTag.Type.EXCEPTION) {
                    String type = tag.getName().orElse("");
                    String when = tag.getContent().toText().trim();
                    if (!type.isEmpty()) {
                        map.put(type, new ArchThrows(type, when.isEmpty() ? null : when, null));
                    }
                }
            }
        });
        return map;
    }

    private static List<ArchProse> customTagsAsProse(MethodDeclaration md, String tagName) {
        List<ArchProse> out = new ArrayList<>();
        javadoc(md).ifPresent(jd -> {
            for (JavadocBlockTag tag : jd.getBlockTags()) {
                if (tagName.equalsIgnoreCase(tag.getTagName())) {
                    out.add(ArchProse.fromJavadoc(tag.getContent().toText().trim()));
                }
            }
        });
        return out;
    }

    private static String customTag(Javadoc jd, String name) {
        for (JavadocBlockTag tag : jd.getBlockTags()) {
            if (name.equalsIgnoreCase(tag.getTagName())) {
                return tag.getContent().toText().trim();
            }
        }
        return null;
    }

    private static Optional<Javadoc> javadoc(NodeWithJavadoc<?> node) {
        return node.getJavadoc();
    }

    /** Extracts the first sentence per Javadoc convention. */
    private static String firstSentence(String text) {
        int end = text.length();
        for (int i = 0; i < text.length() - 1; i++) {
            char c = text.charAt(i);
            if (c == '.' || c == '!' || c == '?') {
                char next = text.charAt(i + 1);
                if (Character.isWhitespace(next) || next == '\n') {
                    end = i + 1;
                    break;
                }
            }
        }
        return text.substring(0, end).trim();
    }
}
