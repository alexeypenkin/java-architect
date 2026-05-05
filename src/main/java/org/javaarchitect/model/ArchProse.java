package org.javaarchitect.model;

/**
 * A prose element (intent, summary, pre, post, effects, example, invariant)
 * with provenance metadata.
 */
public record ArchProse(String text, Confidence confidence, ProseSource source) {

    public static ArchProse fromJavadoc(String text) {
        return new ArchProse(text, Confidence.EXACT, ProseSource.JAVADOC);
    }

    public static ArchProse inferred(String text) {
        return new ArchProse(text, Confidence.INFERRED, ProseSource.INFERRED);
    }

    public static ArchProse fromAnnotation(String text) {
        return new ArchProse(text, Confidence.EXACT, ProseSource.ANNOTATION);
    }
}
