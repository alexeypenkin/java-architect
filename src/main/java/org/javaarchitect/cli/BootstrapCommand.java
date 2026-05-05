package org.javaarchitect.cli;

import org.javaarchitect.emitter.XmlEmitter;
import org.javaarchitect.extractor.ProjectExtractor;
import org.javaarchitect.model.ArchClass;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Bootstrap mode: overwrite the entire arch/ tree from current Java source.
 *
 * Destructive — runs once per project (or per package, with --src targeting
 * a subtree). Architect reviews and enriches the output before relying on it.
 */
@Command(name = "bootstrap",
        description = "Generate the full architecture artefact, overwriting existing files.")
public final class BootstrapCommand implements Callable<Integer> {

    @Option(names = {"-s", "--src"}, required = true,
            description = "Java source root(s). May be specified multiple times.")
    List<Path> sourceRoots;

    @Option(names = {"-o", "--out"}, required = true,
            description = "Output directory for arch XML files (e.g. arch).")
    Path outputRoot;

    @Override
    public Integer call() throws Exception {
        ProjectExtractor extractor = new ProjectExtractor(sourceRoots);
        XmlEmitter emitter = new XmlEmitter(outputRoot);

        List<ArchClass> classes = extractor.extract();
        int written = 0;
        for (ArchClass cls : classes) {
            emitter.write(cls);
            written++;
        }
        System.out.println("Bootstrap complete: " + written + " class(es) written under " + outputRoot);
        return 0;
    }
}
