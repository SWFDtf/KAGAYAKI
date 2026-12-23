package de.swfdtf.tools;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Kommandozeilen-Einstieg, der ein vJava-Projekt anlegt (Gradle-Task {@code createProject} und Maven-{@code exec}).
 *
 * <p>Schalter: {@code --dir <ordner>} (Standard {@code project}), {@code --template <name>} (Standard
 * {@code STARTER}), {@code --with-main} (kleine Java-Startklasse {@code game.Main}; Standard: keine) und
 * {@code --java-dir <ordner>} (Standard {@code src/main/java}). Ein nicht leerer Zielordner und eine vorhandene
 * Startklasse werden nie überschrieben.</p>
 */
public final class CreateProjectCli {

    private static final String MAIN_SOURCE = """
            package game;

            /** Startklasse des Spiels: startet KAGAYAKI standalone (mit {@code --studio} das Studio). */
            public final class Main {

                private Main() {
                }

                /**
                 * Programmstart.
                 *
                 * @param args Kommandozeilenargumente der Engine
                 */
                public static void main(String[] args) {
                    de.swfdtf.Main.main(args);
                }
            }
            """;

    private CreateProjectCli() {
    }

    /**
     * Programmstart; beendet die JVM bei Fehlern mit einem Exit-Code ungleich 0.
     *
     * @param args Schalter, siehe Klassenbeschreibung
     */
    public static void main(String[] args) {
        int code = run(args, Path.of(""), System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    /**
     * Legt das Projekt an.
     *
     * @param args    Schalter, siehe Klassenbeschreibung
     * @param workDir Verzeichnis, gegen das relative Pfade aufgelöst werden
     * @param out     Ausgabe für Erfolgsmeldungen
     * @param err     Ausgabe für Fehlermeldungen
     * @return {@code 0} bei Erfolg, {@code 1} bei Schreibfehlern, {@code 2} bei ungültigen Angaben
     */
    static int run(String[] args, Path workDir, PrintStream out, PrintStream err) {
        String dir = "project";
        String javaDir = "src/main/java";
        String template = ProjectTemplateGenerator.TemplateType.STARTER.name();
        boolean withMain = false;
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if ("--with-main".equals(arg)) {
                withMain = true;
                continue;
            }
            boolean known = "--dir".equals(arg) || "--template".equals(arg) || "--java-dir".equals(arg);
            if (!known || i + 1 >= args.length || args[i + 1].isBlank()) {
                err.println("Unbekannter Schalter oder fehlender Wert: " + arg);
                return 2;
            }
            String value = args[++i];
            switch (arg) {
                case "--dir" -> dir = value;
                case "--template" -> template = value;
                default -> javaDir = value;
            }
        }

        ProjectTemplateGenerator.TemplateType type;
        try {
            type = ProjectTemplateGenerator.TemplateType.valueOf(template.toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException ex) {
            err.println("Unbekannte Vorlage '" + template + "'. Möglich: "
                    + Arrays.stream(ProjectTemplateGenerator.TemplateType.values()).map(Enum::name)
                            .collect(Collectors.joining(", ")));
            return 2;
        }

        Path target = workDir.resolve(dir).toAbsolutePath().normalize();
        Path mainFile = workDir.resolve(javaDir).resolve("game").resolve("Main.java").toAbsolutePath().normalize();
        try {
            if (Files.exists(target) && !isEmptyDirectory(target)) {
                err.println("Zielordner ist nicht leer und wird nicht überschrieben: " + target);
                return 2;
            }
            if (withMain && Files.exists(mainFile)) {
                err.println("Startklasse existiert bereits und wird nicht überschrieben: " + mainFile);
                return 2;
            }
            ProjectTemplateGenerator.generate(target, title(target), "2D", type);
            out.println("vJava-Projekt (" + type.name() + ") angelegt: " + target);
            if (withMain) {
                Files.createDirectories(mainFile.getParent());
                Files.writeString(mainFile, MAIN_SOURCE, StandardCharsets.UTF_8);
                out.println("Startklasse angelegt: " + mainFile);
            }
        } catch (IOException ex) {
            err.println("Projekt konnte nicht angelegt werden: " + ex);
            return 1;
        }
        return 0;
    }

    private static boolean isEmptyDirectory(Path path) throws IOException {
        if (!Files.isDirectory(path)) {
            return false;
        }
        try (Stream<Path> entries = Files.list(path)) {
            return entries.findAny().isEmpty();
        }
    }

    /** Titel aus dem Ordnernamen; beim Standardordner {@code project} zählt der Name des umgebenden Ordners. */
    private static String title(Path target) {
        Path name = target.getFileName();
        if (name != null && "project".equals(name.toString()) && target.getParent() != null) {
            name = target.getParent().getFileName();
        }
        return name == null ? null : name.toString();
    }
}
