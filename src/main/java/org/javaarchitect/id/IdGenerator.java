package org.javaarchitect.id;

import java.util.List;

/**
 * Stable identifier generation for classes and operations.
 *
 * Class id:     cls:com.acme.Foo
 * Operation id: op:com.acme.Foo#bar(java.lang.String,int)
 *
 * Once written into an arch file these IDs are sticky — even if the
 * code's FQN later changes, the id should be preserved by the architect
 * agent via an explicit rename, not regenerated. The default policy
 * here derives the id from the current FQN; rename detection is the
 * responsibility of the verify/assist passes.
 */
public final class IdGenerator {

    private IdGenerator() {}

    public static String classId(String fqn) {
        return "cls:" + fqn;
    }

    public static String operationId(String classFqn, String methodName, List<String> paramTypes) {
        return "op:" + classFqn + "#" + methodName + "(" + String.join(",", paramTypes) + ")";
    }
}
