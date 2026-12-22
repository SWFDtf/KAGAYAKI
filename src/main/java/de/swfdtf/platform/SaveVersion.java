package de.swfdtf.platform;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Ein Spielstand mit Vorschaubild und Änderungszeit ({@code #5496}).
 *
 * <p>Die Revision ist der SHA-256-Hash aus Daten und Vorschaubild. Sie dient dem Abgleich, ob zwei Stände identisch
 * sind, unabhängig von Zeitstempeln.</p>
 *
 * @param data     Spielstanddaten, nicht {@code null}
 * @param preview  Vorschaubild als Bytes, nicht {@code null}
 * @param modified Zeitpunkt der letzten Änderung
 */
public record SaveVersion(byte[] data, byte[] preview, Instant modified) {

    /** Prüft die Felder und kopiert die Byte-Arrays. */
    public SaveVersion {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(preview, "preview");
        Objects.requireNonNull(modified, "modified");
        data = data.clone();
        preview = preview.clone();
    }

    /**
     * Liefert eine Kopie der Spielstanddaten.
     *
     * @return Daten
     */
    @Override
    public byte[] data() {
        return data.clone();
    }

    /**
     * Liefert eine Kopie des Vorschaubilds.
     *
     * @return Vorschaubild
     */
    @Override
    public byte[] preview() {
        return preview.clone();
    }

    /**
     * Berechnet die Revision aus Daten und Vorschaubild.
     *
     * @return hexkodierter SHA-256-Hash
     */
    public String revision() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(data);
            digest.update("|".getBytes(StandardCharsets.UTF_8));
            digest.update(preview);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nicht verfügbar", e);
        }
    }
}
