package org.javaarchitect.extractor;

import com.github.javaparser.ast.body.AnnotationDeclaration;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import org.javaarchitect.model.ClassKind;
import org.javaarchitect.model.Stereotype;

import java.util.Map;
import java.util.Optional;

/**
 * Maps annotation simple names and structural cues to a Stereotype enum value.
 *
 * Annotation simple-name mapping is intentional — without a SymbolSolver
 * we can't reliably resolve FQNs, and Spring/JPA stereotype names are
 * unique enough in practice that simple-name matching is reliable.
 */
public final class StereotypeClassifier {

    private static final Map<String, Stereotype> ANNOTATION_TO_STEREOTYPE = Map.ofEntries(
            Map.entry("RestController", Stereotype.REST_CONTROLLER),
            Map.entry("Controller",     Stereotype.CONTROLLER),
            Map.entry("Service",        Stereotype.APPLICATION_SERVICE),
            Map.entry("Repository",     Stereotype.REPOSITORY),
            Map.entry("Component",      Stereotype.COMPONENT),
            Map.entry("Configuration",  Stereotype.CONFIGURATION),
            Map.entry("Aspect",         Stereotype.ASPECT),
            Map.entry("Entity",         Stereotype.ENTITY),
            Map.entry("Embeddable",     Stereotype.EMBEDDABLE),
            Map.entry("MappedSuperclass", Stereotype.MAPPED_SUPERCLASS)
    );

    private StereotypeClassifier() {}

    public static Stereotype classify(TypeDeclaration<?> td) {
        for (AnnotationExpr ann : td.getAnnotations()) {
            Stereotype mapped = ANNOTATION_TO_STEREOTYPE.get(ann.getNameAsString());
            if (mapped != null) return mapped;
        }
        if (td instanceof RecordDeclaration) return Stereotype.DTO;
        if (td instanceof ClassOrInterfaceDeclaration ci) {
            String name = ci.getNameAsString();
            if (extendsThrowable(ci) || name.endsWith("Exception") || name.endsWith("Error")) {
                return Stereotype.EXCEPTION;
            }
            if (name.endsWith("Factory")) return Stereotype.FACTORY;
            if (name.endsWith("Dto") || name.endsWith("DTO") || name.endsWith("Request") || name.endsWith("Response")) {
                return Stereotype.DTO;
            }
        }
        return Stereotype.NONE;
    }

    public static ClassKind kind(TypeDeclaration<?> td) {
        if (td instanceof RecordDeclaration) return ClassKind.RECORD;
        if (td instanceof EnumDeclaration) return ClassKind.ENUM;
        if (td instanceof AnnotationDeclaration) return ClassKind.ANNOTATION;
        if (td instanceof ClassOrInterfaceDeclaration ci) {
            return ci.isInterface() ? ClassKind.INTERFACE : ClassKind.CLASS;
        }
        return ClassKind.CLASS;
    }

    private static boolean extendsThrowable(ClassOrInterfaceDeclaration ci) {
        Optional<com.github.javaparser.ast.type.ClassOrInterfaceType> ext =
                ci.getExtendedTypes().stream().findFirst();
        if (ext.isEmpty()) return false;
        String name = ext.get().getNameAsString();
        return switch (name) {
            case "Throwable", "Exception", "RuntimeException", "Error" -> true;
            default -> name.endsWith("Exception") || name.endsWith("Error");
        };
    }
}
