package org.javaarchitect.extractor;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.ast.expr.SingleMemberAnnotationExpr;
import com.github.javaparser.ast.nodeTypes.NodeWithAnnotations;
import org.javaarchitect.model.ArchProse;
import org.javaarchitect.model.Tx;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pulls semantic info from annotations: @Transactional propagation,
 * Bean Validation / JSpecify nullability and constraints, Spring Web
 * HTTP mapping.
 */
public final class AnnotationAnalyzer {

    private static final Set<String> NON_NULL_ANNOTATIONS = Set.of(
            "NonNull", "NotNull", "Nonnull");
    private static final Set<String> NULLABLE_ANNOTATIONS = Set.of(
            "Nullable", "CheckForNull");
    private static final Set<String> BEAN_VALIDATION_ANNOTATIONS = Set.of(
            "NotNull", "NotBlank", "NotEmpty", "Size", "Min", "Max",
            "Positive", "PositiveOrZero", "Negative", "NegativeOrZero",
            "Pattern", "Email", "Past", "Future", "PastOrPresent", "FutureOrPresent",
            "Digits", "DecimalMin", "DecimalMax");
    private static final Set<String> WEB_MAPPING_ANNOTATIONS = Set.of(
            "GetMapping", "PostMapping", "PutMapping", "DeleteMapping", "PatchMapping",
            "RequestMapping");
    private static final Set<String> INJECT_ANNOTATIONS = Set.of(
            "Autowired", "Inject", "Resource");

    private AnnotationAnalyzer() {}

    public static Tx classTx(TypeDeclaration<?> td) {
        return findAnnotation(td, "Transactional")
                .map(AnnotationAnalyzer::txFromAnnotation)
                .orElse(Tx.NONE);
    }

    public static Tx methodTx(MethodDeclaration md) {
        return findAnnotation(md, "Transactional")
                .map(AnnotationAnalyzer::txFromAnnotation)
                .orElse(Tx.INHERIT);
    }

    private static Tx txFromAnnotation(AnnotationExpr ann) {
        if (ann instanceof NormalAnnotationExpr normal) {
            for (MemberValuePair pair : normal.getPairs()) {
                if (pair.getNameAsString().equals("propagation")) {
                    String value = pair.getValue().toString();
                    int dot = value.lastIndexOf('.');
                    String token = dot >= 0 ? value.substring(dot + 1) : value;
                    return parseTx(token);
                }
                if (pair.getNameAsString().equals("readOnly")
                        && pair.getValue().toString().equals("true")) {
                    return Tx.READ_ONLY;
                }
            }
        }
        return Tx.REQUIRED;
    }

    private static Tx parseTx(String token) {
        try {
            return Tx.valueOf(token);
        } catch (IllegalArgumentException e) {
            return Tx.REQUIRED;
        }
    }

    /** Returns prose entries derived from Bean Validation constraints on parameters. */
    public static List<ArchProse> preconditionsFromParameters(MethodDeclaration md) {
        List<ArchProse> out = new ArrayList<>();
        for (Parameter p : md.getParameters()) {
            for (AnnotationExpr ann : p.getAnnotations()) {
                String simple = ann.getNameAsString();
                if (NON_NULL_ANNOTATIONS.contains(simple)) {
                    out.add(ArchProse.fromAnnotation(p.getNameAsString() + " is non-null"));
                } else if (BEAN_VALIDATION_ANNOTATIONS.contains(simple)) {
                    out.add(ArchProse.fromAnnotation(
                            p.getNameAsString() + " satisfies @" + simple + describeArgs(ann)));
                }
            }
        }
        return out;
    }

    /** Returns post-condition prose derived from a non-null return annotation. */
    public static Optional<ArchProse> postconditionFromReturn(MethodDeclaration md) {
        for (AnnotationExpr ann : md.getAnnotations()) {
            if (NON_NULL_ANNOTATIONS.contains(ann.getNameAsString())) {
                return Optional.of(ArchProse.fromAnnotation("returned value is non-null"));
            }
            if (NULLABLE_ANNOTATIONS.contains(ann.getNameAsString())) {
                return Optional.of(ArchProse.fromAnnotation("returned value may be null"));
            }
        }
        return Optional.empty();
    }

    /** Returns the HTTP mapping descriptor (e.g., "GET /invoices") or null. */
    public static String httpMapping(MethodDeclaration md) {
        for (AnnotationExpr ann : md.getAnnotations()) {
            String name = ann.getNameAsString();
            if (!WEB_MAPPING_ANNOTATIONS.contains(name)) continue;
            String method = switch (name) {
                case "GetMapping" -> "GET";
                case "PostMapping" -> "POST";
                case "PutMapping" -> "PUT";
                case "DeleteMapping" -> "DELETE";
                case "PatchMapping" -> "PATCH";
                default -> "ANY";
            };
            String path = extractPath(ann);
            return path == null ? method : method + " " + path;
        }
        return null;
    }

    public static boolean isInjected(NodeWithAnnotations<?> node) {
        for (AnnotationExpr ann : node.getAnnotations()) {
            if (INJECT_ANNOTATIONS.contains(ann.getNameAsString())) return true;
        }
        return false;
    }

    private static Optional<AnnotationExpr> findAnnotation(NodeWithAnnotations<?> node, String simpleName) {
        for (AnnotationExpr ann : node.getAnnotations()) {
            if (ann.getNameAsString().equals(simpleName)) return Optional.of(ann);
        }
        return Optional.empty();
    }

    private static String extractPath(AnnotationExpr ann) {
        if (ann instanceof SingleMemberAnnotationExpr s) {
            return unquote(s.getMemberValue().toString());
        }
        if (ann instanceof NormalAnnotationExpr n) {
            for (MemberValuePair pair : n.getPairs()) {
                if (pair.getNameAsString().equals("value") || pair.getNameAsString().equals("path")) {
                    return unquote(pair.getValue().toString());
                }
            }
        }
        return null;
    }

    private static String describeArgs(AnnotationExpr ann) {
        if (ann instanceof NormalAnnotationExpr n) {
            NodeList<MemberValuePair> pairs = n.getPairs();
            if (pairs.isEmpty()) return "";
            StringBuilder sb = new StringBuilder("(");
            for (int i = 0; i < pairs.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append(pairs.get(i).getNameAsString()).append("=").append(pairs.get(i).getValue());
            }
            return sb.append(")").toString();
        }
        if (ann instanceof SingleMemberAnnotationExpr s) {
            return "(" + s.getMemberValue() + ")";
        }
        return "";
    }

    private static String unquote(String s) {
        if (s == null) return null;
        if (s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}
