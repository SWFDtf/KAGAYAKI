package de.swfdtf.platform;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.GameHost;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Meldet das Öffnen und Schließen von Plattform-Overlays an das Spiel ({@code #5497}).
 *
 * <p>Wird einmal pro Simulationsschritt abgefragt und meldet nur Zustandswechsel. Erkannt wird das
 * Steam-Overlay ({@code GameOverlayActivated_t} über {@link SteamStorefrontProvider}); System-Overlays
 * liefern unter GLFW kein eigenes Ereignis und sind nicht abgedeckt.</p>
 */
public final class PlatformOverlayWatcher {

    private final BooleanSupplier overlayOpen;
    private final Consumer<Boolean> listener;
    private boolean open;

    /**
     * Erzeugt den Wächter.
     *
     * @param overlayOpen Abfrage des Overlay-Zustands
     * @param listener    Empfänger der Zustandswechsel
     */
    public PlatformOverlayWatcher(BooleanSupplier overlayOpen, Consumer<Boolean> listener) {
        this.overlayOpen = overlayOpen;
        this.listener = listener;
    }

    /**
     * Initialisiert Steam und hängt den Wächter in die Hauptschleife der Engine.
     *
     * @param app   Engine, deren {@link GameHost} benachrichtigt wird
     * @param steam Steam-Anbindung
     * @return {@code true}, wenn Steam verfügbar ist und überwacht wird
     */
    public static boolean attachSteam(EngineApplication app, SteamStorefrontProvider steam) {
        if (!steam.initialize()) {
            return false;
        }
        PlatformOverlayWatcher watcher = new PlatformOverlayWatcher(() -> {
            steam.pump();
            return steam.overlayActive();
        }, state -> {
            GameHost host = app.getGameHost();
            if (host != null) {
                host.setPlatformOverlayOpen(state);
            }
        });
        app.addUpdatable(dt -> watcher.poll());
        return true;
    }

    /** Fragt den Zustand ab und meldet einen Wechsel. */
    public void poll() {
        boolean now = overlayOpen.getAsBoolean();
        if (now != open) {
            open = now;
            listener.accept(now);
        }
    }
}
