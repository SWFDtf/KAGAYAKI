package de.swfdtf.platform;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineLogger;

import java.io.IOException;

/**
 * Schaltet die Desktop-Integrationen einer laufenden Engine ein: Logdatei ({@code #5507}),
 * Systemschrift-Fallback ({@code #5503}) und Overlay-Erkennung ({@code #5497}).
 */
public final class DesktopIntegrations implements AutoCloseable {

    /** Anwendungskennung des Logordners. */
    public static final String APP_ID = "KAGAYAKI";

    private final EngineLogger logger;
    private RotatingLogFile logFile;
    private SteamStorefrontProvider steam;

    private DesktopIntegrations(EngineLogger logger) {
        this.logger = logger;
    }

    /**
     * Verbindet die Integrationen mit der Engine; vor {@link EngineApplication#run()} aufrufen.
     *
     * @param app Engine
     * @return Handle, das beim Beenden geschlossen wird
     */
    public static DesktopIntegrations install(EngineApplication app) {
        EngineLogger logger = app.getApi().getLogger();
        DesktopIntegrations integrations = new DesktopIntegrations(logger);
        try {
            RotatingLogFile file = RotatingLogFile.open(PlatformLogDirectory.current(APP_ID),
                    RotatingLogFile.DEFAULT_MAX_FILES, RotatingLogFile.DEFAULT_MAX_BYTES);
            // Einträge aus dem Konstruktor der Engine nachholen.
            logger.getRecentEntries(EngineLogger.DEFAULT_CAPACITY).forEach(file);
            logger.addListener(file);
            integrations.logFile = file;
        } catch (IOException | SecurityException ex) {
            logger.warn("Platform", "Logdatei nicht verfügbar: " + ex.getMessage());
        }
        SystemFontLocator.install();
        if (!app.getApi().getConfig().headless()) {
            SteamStorefrontProvider provider = SteamStorefrontProvider.loadDefault();
            if (PlatformOverlayWatcher.attachSteam(app, provider)) {
                integrations.steam = provider;
            }
        }
        return integrations;
    }

    @Override
    public void close() {
        if (steam != null) {
            steam.close();
        }
        if (logFile != null) {
            logger.removeListener(logFile);
            logFile.close();
        }
    }
}
