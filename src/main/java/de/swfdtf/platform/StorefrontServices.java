package de.swfdtf.platform;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Fabrik für den {@link StorefrontService} beim Spielstart ({@code #2826}).
 *
 * <p>Probiert die übergebenen Store-Adapter in Reihenfolge; der erste, dessen SDK initialisiert, liefert einen
 * {@link SdkStorefrontService}. Läuft kein Store-Client (oder ist es ein Standalone-Build), entsteht automatisch der
 * DRM-freie {@link OfflineStorefrontService}.</p>
 */
public final class StorefrontServices {

    private StorefrontServices() {
    }

    /**
     * Wählt den Store-Dienst.
     *
     * @param bridges        verfügbare Store-Adapter in Prioritätsreihenfolge (leer = Standalone)
     * @param achievementIds je Plattform: spielinterne ID → store-spezifische Kennung
     * @param offlineDir     Verzeichnis des Offline-Dienstes oder {@code null} (nur Speicher)
     * @param localUser      lokale Benutzer-ID für den Offline-Dienst
     * @return Store-Dienst (nie {@code null})
     */
    public static StorefrontService select(
            List<StoreSdkBridge> bridges,
            Map<StorefrontKind, Map<String, String>> achievementIds,
            Path offlineDir,
            String localUser
    ) {
        Objects.requireNonNull(bridges, "bridges");
        OfflineStorefrontService offline = new OfflineStorefrontService(offlineDir, localUser);
        for (StoreSdkBridge bridge : bridges) {
            boolean ready;
            try {
                ready = bridge.initialize();
            } catch (RuntimeException ex) {
                ready = false;
            }
            if (ready) {
                return new SdkStorefrontService(bridge, achievementIds.getOrDefault(bridge.kind(), Map.of()),
                        offline);
            }
        }
        return offline;
    }
}
