package org.javaarchitect.extractor;

import com.github.javaparser.ast.AccessSpecifier;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import org.javaarchitect.id.IdGenerator;
import org.javaarchitect.model.ArchClass;
import org.javaarchitect.model.ArchDependency;
import org.javaarchitect.model.ArchOperation;
import org.javaarchitect.model.ArchProse;
import org.javaarchitect.model.ArchThrows;
import org.javaarchitect.model.ArchTypeRef;
import org.javaarchitect.model.ClassKind;
import org.javaarchitect.model.DependencyKind;
import org.javaarchitect.model.Stereotype;
import org.javaarchitect.model.Tx;
import org.javaarchitect.model.Visibility;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converts a JavaParser TypeDeclaration into an ArchClass.
 */
public final class ClassExtractor {

    private ClassExtractor() {}

    public static ArchClass extract(TypeDeclaration<?> td, String relativeFile) {
        String fqn = td.getFullyQualifiedName().orElse(td.getNameAsString());
        ClassKind kind = StereotypeClassifier.kind(td);
        Stereotype stereotype = StereotypeClassifier.classify(td);
        Tx classTx = AnnotationAnalyzer.classTx(td);

        ArchClass.Builder b = ArchClass.builder()
                .id(IdGenerator.classId(fqn))
                .fqn(fqn)
                .file(relativeFile)
                .kind(kind)
                .stereotype(stereotype)
                .tx(classTx)
                .visibility(visibility(td.getAccessSpecifier()))
                .isAbstract(td.isClassOrInterfaceDeclaration()
                        && td.asClassOrInterfaceDeclaration().isAbstract())
                .isSealed(hasModifier(td, Modifier.Keyword.SEALED));

        JavadocAnalyzer.intentForType(td).ifPresent(b::intent);
        for (ArchProse inv : JavadocAnalyzer.invariantsForType(td)) b.addInvariant(inv);

        if (td instanceof ClassOrInterfaceDeclaration ci) {
            ci.getExtendedTypes().stream().findFirst()
                    .map(ClassExtractor::typeRef)
                    .ifPresent(b::extendsRef);
            for (ClassOrInterfaceType impl : ci.getImplementedTypes()) {
                b.addImplements(typeRef(impl));
            }
            for (ArchDependency dep : extractDependencies(ci)) {
                b.addDepends(dep);
            }
        } else if (td instanceof RecordDeclaration rec) {
            for (ClassOrInterfaceType impl : rec.getImplementedTypes()) {
                b.addImplements(typeRef(impl));
            }
        }

        for (MethodDeclaration md : td.getMethods()) {
            if (shouldSkipOperation(md, stereotype)) continue;
            b.addOperation(extractOperation(md, fqn));
        }

        return b.build();
    }

    private static ArchOperation extractOperation(MethodDeclaration md, String classFqn) {
        List<String> paramTypes = md.getParameters().stream()
                .map(p -> p.getType().asString())
                .toList();

        ArchOperation.Builder ob = ArchOperation.builder()
                .id(IdGenerator.operationId(classFqn, md.getNameAsString(), paramTypes))
                .name(md.getNameAsString())
                .signature(buildSignature(md))
                .visibility(visibility(md.getAccessSpecifier()))
                .isStatic(md.isStatic())
                .isAbstract(md.isAbstract())
                .tx(AnnotationAnalyzer.methodTx(md));

        String http = AnnotationAnalyzer.httpMapping(md);
        if (http != null) ob.api(http);

        JavadocAnalyzer.summaryForMethod(md).ifPresent(ob::summary);

        for (ArchProse pre : JavadocAnalyzer.preForMethod(md)) ob.addPre(pre);
        for (ArchProse pre : AnnotationAnalyzer.preconditionsFromParameters(md)) ob.addPre(pre);

        for (ArchProse post : JavadocAnalyzer.postForMethod(md)) ob.addPost(post);
        AnnotationAnalyzer.postconditionFromReturn(md).ifPresent(ob::addPost);

        for (ArchProse fx : JavadocAnalyzer.effectsForMethod(md)) ob.addEffect(fx);
        for (ArchProse ex : JavadocAnalyzer.examplesForMethod(md)) ob.addExample(ex);

        Map<String, ArchThrows> throwsByType =
                new LinkedHashMap<>(JavadocAnalyzer.throwsTagsForMethod(md));
        for (var thrown : md.getThrownExceptions()) {
            String type = thrown.asString();
            throwsByType.putIfAbsent(type, new ArchThrows(type, null, null));
        }
        throwsByType.values().forEach(ob::addThrows);

        return ob.build();
    }

    private static boolean shouldSkipOperation(MethodDeclaration md, Stereotype stereotype) {
        if (md.getAccessSpecifier() == AccessSpecifier.PRIVATE) return true;
        if (stereotype == Stereotype.ENTITY || stereotype == Stereotype.DTO
                || stereotype == Stereotype.VALUE_OBJECT || stereotype == Stereotype.EMBEDDABLE) {
            String name = md.getNameAsString();
            if (isAccessor(md, name)) return true;
        }
        return false;
    }

    private static boolean isAccessor(MethodDeclaration md, String name) {
        int paramCount = md.getParameters().size();
        boolean isGetter = paramCount == 0
                && (name.startsWith("get") || name.startsWith("is"))
                && name.length() > 2 && Character.isUpperCase(name.charAt(name.startsWith("is") ? 2 : 3));
        boolean isSetter = paramCount == 1 && name.startsWith("set")
                && name.length() > 3 && Character.isUpperCase(name.charAt(3));
        return (isGetter || isSetter) && !md.getJavadoc().isPresent();
    }

    private static List<ArchDependency> extractDependencies(ClassOrInterfaceDeclaration ci) {
        Map<String, ArchDependency> byName = new LinkedHashMap<>();

        for (ConstructorDeclaration ctor : ci.getConstructors()) {
            if (ci.getConstructors().size() > 1
                    && !AnnotationAnalyzer.isInjected(ctor)) {
                continue;
            }
            for (Parameter p : ctor.getParameters()) {
                ArchDependency dep = new ArchDependency(
                        p.getType().asString(), DependencyKind.INJECTED, p.getNameAsString());
                byName.putIfAbsent(p.getNameAsString(), dep);
            }
        }
        for (FieldDeclaration f : ci.getFields()) {
            if (!AnnotationAnalyzer.isInjected(f)) continue;
            for (VariableDeclarator v : f.getVariables()) {
                ArchDependency dep = new ArchDependency(
                        f.getElementType().asString(), DependencyKind.INJECTED, v.getNameAsString());
                byName.putIfAbsent(v.getNameAsString(), dep);
            }
        }
        return List.copyOf(byName.values());
    }

    private static String buildSignature(MethodDeclaration md) {
        StringBuilder sb = new StringBuilder("(");
        boolean first = true;
        for (Parameter p : md.getParameters()) {
            if (!first) sb.append(", ");
            sb.append(p.getNameAsString()).append(": ").append(p.getType().asString());
            first = false;
        }
        sb.append(") -> ").append(md.getType().asString());
        return sb.toString();
    }

    private static ArchTypeRef typeRef(Type t) {
        return new ArchTypeRef(t.asString());
    }

    private static Visibility visibility(AccessSpecifier as) {
        return switch (as) {
            case PUBLIC -> Visibility.PUBLIC;
            case PROTECTED -> Visibility.PROTECTED;
            case PRIVATE -> Visibility.PRIVATE;
            case NONE -> Visibility.PACKAGE;
        };
    }

    private static boolean hasModifier(TypeDeclaration<?> td, Modifier.Keyword keyword) {
        return td.getModifiers().stream().anyMatch(m -> m.getKeyword() == keyword);
    }
}
