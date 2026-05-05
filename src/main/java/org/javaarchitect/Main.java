package org.javaarchitect;

import org.javaarchitect.cli.AssistCommand;
import org.javaarchitect.cli.BootstrapCommand;
import org.javaarchitect.cli.VerifyCommand;
import picocli.CommandLine;
import picocli.CommandLine.Command;

@Command(
        name = "java-architect",
        mixinStandardHelpOptions = true,
        version = "java-architect 0.1.0",
        description = "Extracts a contract-style architecture artefact from Java source.",
        subcommands = {
                BootstrapCommand.class,
                AssistCommand.class,
                VerifyCommand.class,
                CommandLine.HelpCommand.class
        }
)
public final class Main implements Runnable {

    @Override
    public void run() {
        new CommandLine(this).usage(System.out);
    }

    public static void main(String[] args) {
        int code = new CommandLine(new Main()).execute(args);
        System.exit(code);
    }
}
