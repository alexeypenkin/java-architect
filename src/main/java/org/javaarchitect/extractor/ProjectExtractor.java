package org.javaarchitect.extractor;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.TypeDeclaration;
import org.javaarchitect.model.ArchClass;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Walks one or more source roots, parses every .java file with JavaParser,
 * and emits ArchClass objects for every top-level (non-nested) type.
 */
public final class ProjectExtractor {

    private static final Logger log = LoggerFactory.getLogger(ProjectExtractor.class);

    private final List<Path> sourceRoots;
    private final JavaParser parser;

    public ProjectExtractor(List<Path> sourceRoots) {
        this.sourceRoots = List.copyOf(sourceRoots);
        ParserConfiguration cfg = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
        this.parser = new JavaParser(cfg);
    }

    public List<ArchClass> extract() throws IOException {
        List<ArchClass> result = new ArrayList<>();
        for (Path root : sourceRoots) {
            if (!Files.isDirectory(root)) {
                log.warn("Source root not a directory, skipping: {}", root);
                continue;
            }
            try (Stream<Path> walk = Files.walk(root)) {
                walk.filter(p -> p.toString().endsWith(".java"))
                        .filter(Files::isRegularFile)
                        .forEach(p -> extractFile(p, root, result));
            }
        }
        return result;
    }

    private void extractFile(Path file, Path root, List<ArchClass> out) {
        try {
            ParseResult<CompilationUnit> pr = parser.parse(file);
            if (!pr.isSuccessful() || pr.getResult().isEmpty()) {
                log.warn("Parse failed: {}", file);
                return;
            }
            CompilationUnit cu = pr.getResult().get();
            String relative = root.relativize(file).toString().replace('\\', '/');
            for (TypeDeclaration<?> td : cu.getTypes()) {
                out.add(ClassExtractor.extract(td, relative));
            }
        } catch (IOException e) {
            log.warn("IO error reading {}: {}", file, e.getMessage());
        }
    }
}
