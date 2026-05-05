package org.javaarchitect.cli;

import org.javaarchitect.emitter.XmlEmitter;
import org.javaarchitect.emitter.XmlReader;
import org.javaarchitect.extractor.ProjectExtractor;
import org.javaarchitect.model.ArchClass;
import org.javaarchitect.model.ArchOperation;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;

/**
 * Verify mode: re-extract the architecture from current Java source and
 * compare to the committed arch/ tree. Reports drift but never writes.
 *
 * Exits 0 on match, non-zero on any drift. Designed to be a CI gate.
 */
@Command(name = "verify",
        description = "Compare arch artefact against current Java source. CI gate; never writes.")
public final class VerifyCommand implements Callable<Integer> {

    @Option(names = {"-s", "--src"}, required = true,
            description = "Java source root(s).")
    List<Path> sourceRoots;

    @Option(names = {"-a", "--arch"}, required = true,
            description = "Path to the existing arch directory.")
    Path archRoot;

    @Option(names = {"--quiet"}, description = "Print only the summary line.")
    boolean quiet;

    @Override
    public Integer call() throws Exception {
        ProjectExtractor extractor = new ProjectExtractor(sourceRoots);
        XmlEmitter pathHelper = new XmlEmitter(archRoot);
        XmlReader reader = new XmlReader();

        List<ArchClass> derived = extractor.extract();
        List<String> drift = new ArrayList<>();
        Set<Path> seenArchFiles = new HashSet<>();

        for (ArchClass cls : derived) {
            Path target = pathHelper.pathFor(cls);
            if (!Files.exists(target)) {
                drift.add("missing arch file for class: " + cls.fqn() + " (expected at " + target + ")");
                continue;
            }
            seenArchFiles.add(target.toAbsolutePath().normalize());
            XmlReader.ClassSnapshot snap = reader.readFile(target);
            if (!snap.fqn().equals(cls.fqn())) {
                drift.add("fqn mismatch in " + target + ": arch=" + snap.fqn() + " code=" + cls.fqn());
            }
            Set<String> codeOpIds = new HashSet<>();
            for (ArchOperation op : cls.operations()) codeOpIds.add(op.id());
            Set<String> archOpIds = snap.operationIds();
            for (String id : codeOpIds) {
                if (!archOpIds.contains(id)) {
                    drift.add("operation in code but not in arch: " + id);
                }
            }
            for (String id : archOpIds) {
                if (!codeOpIds.contains(id)) {
                    drift.add("operation in arch but not in code: " + id);
                }
            }
            for (ArchOperation op : cls.operations()) {
                XmlReader.OperationSnapshot archOp = snap.operations().get(op.id());
                if (archOp == null) continue;
                if (!archOp.signature().equals(op.signature())) {
                    drift.add("signature mismatch for " + op.id()
                            + ": arch=\"" + archOp.signature() + "\" code=\"" + op.signature() + "\"");
                }
            }
        }

        if (Files.isDirectory(archRoot)) {
            try (var walk = Files.walk(archRoot)) {
                walk.filter(p -> p.toString().endsWith(".arch.xml"))
                        .filter(Files::isRegularFile)
                        .forEach(p -> {
                            if (!seenArchFiles.contains(p.toAbsolutePath().normalize())) {
                                drift.add("arch file has no matching class in code: " + p);
                            }
                        });
            }
        }

        if (drift.isEmpty()) {
            System.out.println("verify: OK (" + derived.size() + " classes match)");
            return 0;
        }
        if (!quiet) {
            for (String d : drift) System.out.println("DRIFT: " + d);
        }
        System.out.println("verify: " + drift.size() + " drift(s) detected");
        return 1;
    }
}
