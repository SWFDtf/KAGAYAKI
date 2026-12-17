package de.swfdtf.ui;

import de.swfdtf.liveops.ModBrowser;
import de.swfdtf.liveops.ModCatalogEntry;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;

/**
 * Mod-Browser im Spiel ({@code #5849}): je Mod Name, Bewertung, Größe, Kurzvorschau und ein Installationsknopf.
 * Die Installation wirkt sofort über {@link ModBrowser#install}, ohne Neustart. Fehler erscheinen als Text, nicht als
 * Absturz.
 */
public final class ModBrowserScreen extends Screen {

    /** Name des Bildschirms im Screen-Stack. */
    public static final String SCREEN_NAME = "mod_browser";

    private static final double BYTES_PER_MIB = 1024.0 * 1024.0;

    private final ModBrowser browser;
    private String lastError = "";

    /**
     * Baut den Bildschirm aus dem Katalog auf.
     *
     * @param browser Browser-Logik
     * @throws IOException bei Lesefehlern des Katalogs
     */
    public ModBrowserScreen(ModBrowser browser) throws IOException {
        super(SCREEN_NAME);
        this.browser = Objects.requireNonNull(browser, "browser");
        refresh();
    }

    /**
     * Liest den Katalog neu ein und baut die Liste neu auf.
     *
     * @throws IOException bei Zugriffsfehlern
     */
    public void refresh() throws IOException {
        VBox box = new VBox().setSpacing(8.0f);
        box.addChild(new TextWidget("Mod-Browser"));
        if (!lastError.isEmpty()) {
            box.addChild(new TextWidget(lastError).setId("mod-browser-error"));
        }
        for (ModCatalogEntry entry : browser.entries()) {
            String id = entry.listing().modId();
            boolean installed = browser.isInstalled(entry);
            String line = entry.name() + " · " + String.format(Locale.GERMANY, "%.1f von 5", entry.rating())
                    + " · " + String.format(Locale.GERMANY, "%.1f MiB", entry.sizeBytes() / BYTES_PER_MIB);
            box.addChild(new TextWidget(line).setId("mod-browser-entry-" + id));
            box.addChild(new TextWidget(entry.summary()).setId("mod-browser-preview-" + id));
            box.addChild(new TextButton(installed ? "Installiert" : "Installieren",
                    () -> install(entry)).setId("mod-install-" + id));
        }
        setRoot(box);
    }

    private void install(ModCatalogEntry entry) {
        try {
            if (!browser.isInstalled(entry)) {
                browser.install(entry);
            }
            lastError = "";
        } catch (IOException e) {
            lastError = "Installation fehlgeschlagen: " + e.getMessage();
        }
        try {
            refresh();
        } catch (IOException e) {
            lastError = "Katalog nicht lesbar: " + e.getMessage();
        }
    }
}
