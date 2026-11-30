package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Konfiguration und CI-Einstieg des Mutation-Gates ({@code #3227}, {@code ./gradlew mutationGate}).
 *
 * <p>Budgets: mindestens 85 % getötete Mutanten in {@code core} und {@code state}. Ohne Argumente werden alle
 * konfigurierten Ziele geprüft; mit {@code --changed <datei>...} nur die geänderten (inkrementell, z. B. mit der
 * Ausgabe von {@code git diff --name-only}).</p>
 */
public final class MutationGateMain {

    /** Mindest-Kill-Ratio je Paket. */
    public static final Map<String, Double> BUDGETS = Map.of("de.swfdtf.core", 0.85, "de.swfdtf.state", 0.85);

    /** Höchstzahl Mutanten je Zielklasse. */
    public static final int MAX_MUTANTS_PER_TARGET = 40;

    private MutationGateMain() {
    }

    /**
     * Konfigurierte Ziele (Quelle → fokussierte Testklassen).
     *
     * @param repo Repository-Wurzel
     * @return Ziele
     */
    public static List<MutationTestingGate.Target> targets(Path repo) {
        Path main = repo.resolve("src/main/java/de/swfdtf");
        return List.of(
                new MutationTestingGate.Target("de.swfdtf.core", main.resolve("core/FrameClock.java"),
                        List.of("de.swfdtf.core.FrameDriverTest", "de.swfdtf.core.DeterministicFrameClockReplayTest",
                                "de.swfdtf.core.FrameClockAndArenaEdgeTest")),
                new MutationTestingGate.Target("de.swfdtf.core", main.resolve("core/FrameLinearArena.java"),
                        List.of("de.swfdtf.core.FrameLinearArenaTest", "de.swfdtf.core.FrameClockAndArenaEdgeTest")),
                new MutationTestingGate.Target("de.swfdtf.state", main.resolve("state/Hkdf.java"),
                        List.of("de.swfdtf.state.CrossSaveCipherTest", "de.swfdtf.state.CryptoPrimitiveEdgeTest")),
                new MutationTestingGate.Target("de.swfdtf.state", main.resolve("state/XChaCha20Poly1305.java"),
                        List.of("de.swfdtf.state.CrossSaveCipherTest", "de.swfdtf.state.CryptoPrimitiveEdgeTest")),
                new MutationTestingGate.Target("de.swfdtf.state", main.resolve("state/RevertableList.java"),
                        List.of("de.swfdtf.state.RevertableStateStoreTest")));
    }

    /**
     * Erzeugt das Gate für dieses Repository.
     *
     * @param repo    Repository-Wurzel
     * @param workDir Arbeitsverzeichnis
     * @return Gate
     */
    public static MutationTestingGate gate(Path repo, Path workDir) {
        return new MutationTestingGate(repo.resolve("build/classes/java/main"),
                System.getProperty("java.class.path"), MutationMinion.class.getName(), Duration.ofSeconds(30),
                workDir, repo.resolve("build/mutation/cache.properties"));
    }

    /**
     * CI-Einstieg; beendet sich mit dem Exit-Code des Gates.
     *
     * @param args optional {@code --changed <datei>...}
     * @throws IOException bei Fehlern
     */
    public static void main(String[] args) throws IOException {
        Path repo = Path.of("").toAbsolutePath();
        List<MutationTestingGate.Target> targets = targets(repo);
        if (args.length > 0 && args[0].equals("--changed")) {
            targets = MutationTestingGate.selectChanged(targets, List.of(args).subList(1, args.length));
        }
        MutationTestingGate.GateResult result = gate(repo, repo.resolve("build/mutation/work"))
                .run(targets, BUDGETS, MAX_MUTANTS_PER_TARGET);
        System.out.println(result.describe());
        System.exit(result.exitCode());
    }
}
