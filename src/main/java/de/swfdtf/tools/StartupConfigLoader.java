package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.ResourceProvider;
import de.swfdtf.core.StartupConfig;
import de.swfdtf.parser.CompiledGameJar;
import de.swfdtf.parser.VJavaParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/**
 * Liest den {@code startup:}-Block der {@code main.vjava} ({@code #5621d}) und installiert den
 * {@link StartupScreen} an der {@link EngineApplication}.
 *
 * <p>Es wird nur die {@code main.vjava} geparst (nicht das ganze Projekt), damit der Startbildschirm im ersten Frame
 * stehen kann, bevor das Projekt geladen ist. Fehler im Block werden protokolliert; dann gelten die Standardwerte.</p>
 */
public final class StartupConfigLoader {

    /** Name der Hauptskriptdatei im Projektstamm. */
    public static final String MAIN_SCRIPT = "main.vjava";

    private StartupConfigLoader() {
    }

    /**
     * Liefert die Standardkonfiguration: im Studio {@code KAGAYAKI / Studio}, sonst der Projekttitel.
     *
     * @param studio       {@code true} im Studio-Modus
     * @param projectTitle Projekttitel (darf {@code null} sein)
     * @return Standardwerte
     */
    public static StartupConfig defaultsFor(boolean studio, String projectTitle) {
        if (studio) {
            return StartupConfig.defaults("KAGAYAKI", "Studio");
        }
        return StartupConfig.defaults(projectTitle == null || projectTitle.isBlank() ? "KAGAYAKI" : projectTitle, "");
    }

    /**
     * Parst {@code scriptSource} und überlagert {@code base} mit dem enthaltenen {@code startup:}-Block.
     *
     * @param base         Ausgangswerte
     * @param scriptPath   Pfad für Fehlermeldungen
     * @param scriptSource Quelltext der {@code main.vjava}
     * @return Konfiguration inklusive {@code startup:}-Block
     * @throws IllegalArgumentException bei ungültigen {@code startup}-Werten
     * @throws de.swfdtf.parser.VJavaParseException bei Syntaxfehlern
     */
    public static StartupConfig fromScript(StartupConfig base, Path scriptPath, String scriptSource) {
        Map<String, String> values = VJavaParser.parse(scriptPath, scriptSource).configValues();
        return StartupConfig.fromConfigValues(base, values);
    }

    /**
     * Lädt die Konfiguration eines Projekts aus {@code main.vjava} (Verzeichnis oder {@code .vpak}).
     *
     * @param base     Ausgangswerte
     * @param projectDir Projektverzeichnis (darf {@code null} sein)
     * @param provider Ressourcenanbieter eines {@code .vpak} (darf {@code null} sein)
     * @return Konfiguration; {@code base}, wenn keine {@code main.vjava} existiert
     * @throws IOException bei Lesefehlern
     */
    public static StartupConfig load(StartupConfig base, Path projectDir, ResourceProvider provider)
            throws IOException {
        if (provider instanceof CompiledGameJar jar) {
            return jar.scripts(projectDir).stream()
                    .filter(s -> s.filePath().equals(projectDir.resolve(MAIN_SCRIPT)))
                    .findFirst()
                    .map(s -> StartupConfig.fromConfigValues(base, s.configValues()))
                    .orElse(base);
        }
        Optional<String> source = Optional.empty();
        Path script = projectDir != null ? projectDir.resolve(MAIN_SCRIPT) : Path.of(MAIN_SCRIPT);
        if (provider != null && provider.contains(MAIN_SCRIPT)) {
            source = Optional.of(new String(provider.readBytes(MAIN_SCRIPT), StandardCharsets.UTF_8));
        } else if (projectDir != null && Files.isRegularFile(script)) {
            source = Optional.of(Files.readString(script, StandardCharsets.UTF_8));
        }
        if (source.isEmpty()) {
            return base;
        }
        return fromScript(base, script, source.get());
    }

    /**
     * Erzeugt aus der Konfiguration der Anwendung den Startbildschirm und setzt ihn in {@code app} (außer im
     * Headless-Betrieb oder bei {@code startup.enabled = false}).
     *
     * @param app    noch nicht initialisierte Anwendung
     * @param config Engine-Konfiguration
     * @return installierter Startbildschirm oder leer
     */
    public static Optional<StartupScreen> install(EngineApplication app, EngineConfig config) {
        if (config.headless()) {
            return Optional.empty();
        }
        EngineAPI api = app.getApi();
        StartupConfig defaults = defaultsFor(config.isStudioMode(),
                api.getProjectDescriptor() != null ? api.getProjectDescriptor().getTitle() : null);
        StartupConfig resolved;
        try {
            resolved = load(defaults, config.projectDir(), api.getService(ResourceProvider.class));
        } catch (IOException | RuntimeException ex) {
            api.getLogger().warn("Startup", "startup-Block nicht lesbar, Standardwerte aktiv: " + ex.getMessage());
            resolved = defaults;
        }
        if (!resolved.enabled()) {
            return Optional.empty();
        }
        StartupScreen screen = new StartupScreen(resolved);
        app.setStartupOverlay(screen);
        return Optional.of(screen);
    }
}
