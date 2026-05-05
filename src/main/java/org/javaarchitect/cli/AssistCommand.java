package org.javaarchitect.cli;

import org.javaarchitect.emitter.XmlEmitter;
import org.javaarchitect.extractor.ProjectExtractor;
import org.javaarchitect.model.ArchClass;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Assist mode: emit arch files only for classes that don't already have one.
 * Existing arch files (which may contain architect-authored intent,
 * invariants, examples) are left untouched.
 */
@Command(name = "assist",
        description = "Generate arch files only for classes without an existing entry.")
public final class AssistCommand implements Callable<Integer> {

    @Option(names = {"-s", "--src"}, required = true,
            description = "Java source root(s). May be specified multiple times.")
    List<Path> sourceRoots;

    @Option(names = {"-o", "--out"}, required = true,
            description = "Output directory for arch XML files.")
    Path outputRoot;

    @Override
    public Integer call() throws Exception {
        ProjectExtractor extractor = new ProjectExtractor(sourceRoots);
        XmlEmitter emitter = new XmlEmitter(outputRoot);

        List<ArchClass> classes = extractor.extract();
        int written = 0, skipped = 0;
        for (ArchClass cls : classes) {
            Path target = emitter.pathFor(cls);
            if (Files.exists(target)) {
                skipped++;
                continue;
            }
            emitter.write(cls);
            written++;
        }
        System.out.println("Assist complete: " + written + " new, " + skipped + " preserved");
        return 0;
    }
}
