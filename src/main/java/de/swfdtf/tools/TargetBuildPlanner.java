package de.swfdtf.tools;

import de.swfdtf.core.ShaderDialect;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Erstellt den Build-Plan eines {@link TargetTriple} ({@code #5426}); Einstiegspunkt des Gradle-Tasks
 * {@code buildTarget -Ptarget=<triple>}.
 */
public final class TargetBuildPlanner {

    /** Dateiname des geschriebenen Plans. */
    public static final String PLAN_FILE = "build-plan.properties";

    /**
     * Build-Plan eines Ziels.
     *
     * @param target        Ziel
     * @param modules       ausgewählte Module
     * @param natives       Native-Classifier bzw. ABI-Verzeichnis
     * @param renderBackend einfacher Klassenname des Render-Backends
     * @param shaderDialect Shader-Dialekt
     */
    public record Plan(TargetTriple target, List<BuildModule> modules, Optional<String> natives,
                       String renderBackend, ShaderDialect shaderDialect) {

        /**
         * Kopiert die Modulliste.
         *
         * @param target        Ziel
         * @param modules       ausgewählte Module
         * @param natives       Native-Classifier
         * @param renderBackend Render-Backend
         * @param shaderDialect Shader-Dialekt
         */
        public Plan {
            modules = List.copyOf(modules);
        }

        /**
         * Deterministische Properties-Darstellung.
         *
         * @return Text mit {@code target}, {@code modules}, {@code natives}, {@code renderBackend},
         *         {@code shaderDialect}
         */
        public String toProperties() {
            return "target=" + target.id() + "\n"
                    + "modules=" + String.join(",", modules.stream().map(BuildModule::id).toList()) + "\n"
                    + "natives=" + natives.orElse("") + "\n"
                    + "renderBackend=" + renderBackend + "\n"
                    + "shaderDialect=" + shaderDialect.name() + "\n";
        }
    }

    private TargetBuildPlanner() {
    }

    /**
     * Leitet den Plan für ein Ziel ab.
     *
     * @param target Ziel
     * @return Plan
     */
    public static Plan plan(TargetTriple target) {
        return new Plan(target, List.copyOf(target.modules()), target.nativesClassifier(),
                target.renderBackend().getSimpleName(), target.shaderDialect());
    }

    /**
     * Schreibt den Plan nach {@code <outputRoot>/<triple>/build-plan.properties}.
     *
     * @param target     Ziel
     * @param outputRoot Ausgabewurzel
     * @return Pfad der Plandatei
     * @throws IOException bei Schreibfehlern
     */
    public static Path writePlan(TargetTriple target, Path outputRoot) throws IOException {
        Path dir = outputRoot.resolve(target.id());
        Files.createDirectories(dir);
        Path file = dir.resolve(PLAN_FILE);
        Files.writeString(file, plan(target).toProperties(), StandardCharsets.UTF_8);
        return file;
    }

    /**
     * CLI: {@code TargetBuildPlanner <triple> <outputRoot>}.
     *
     * @param args Ziel-Tripel und Ausgabewurzel
     * @throws IOException bei Schreibfehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            throw new IllegalArgumentException("Aufruf: TargetBuildPlanner <os-arch> <outputRoot>");
        }
        TargetTriple target = TargetTriple.parse(args[0]);
        Path file = writePlan(target, Path.of(args[1]));
        System.out.print(plan(target).toProperties());
        System.out.println("Build-Plan geschrieben: " + file);
    }
}
