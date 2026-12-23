package de.swfdtf.platform;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Warnung bei GPU-Treibern unterhalb eines bekannten Mindeststands mit Verweis auf Aktualisierungshinweise
 * ({@code #5589}).
 *
 * <p>Die Versionen werden segmentweise numerisch verglichen ({@code 21.10.0} ist neuer als {@code 21.9}). Die
 * Mindeststände und Links liefert der Aufrufer. Nicht belegt: das Auslesen echter Windows-Treiberversionen; die
 * Abnahme prüft die Entscheidung mit gemeldeten Mock-Treibern.</p>
 */
public final class DriverVersionWarning {

    /**
     * Mindeststand für einen Hersteller und Renderer.
     *
     * @param vendorContains   Teilzeichenkette des Herstellers
     * @param rendererContains Teilzeichenkette des Renderers
     * @param minimumVersion   kleinste unbedenkliche Treiberversion, z. B. {@code 31.0.101.2115}
     * @param updateUrl        Verweis auf den Aktualisierungshinweis
     */
    public record MinimumDriver(String vendorContains, String rendererContains, String minimumVersion,
                                String updateUrl) {

        /** Prüft, dass alle Felder gesetzt und die Muster nicht leer sind. */
        public MinimumDriver {
            Objects.requireNonNull(vendorContains, "vendorContains");
            Objects.requireNonNull(rendererContains, "rendererContains");
            Objects.requireNonNull(minimumVersion, "minimumVersion");
            Objects.requireNonNull(updateUrl, "updateUrl");
            if (vendorContains.isBlank() || rendererContains.isBlank() || minimumVersion.isBlank()) {
                throw new IllegalArgumentException("Mindeststand braucht Muster und Version");
            }
        }
    }

    private final List<MinimumDriver> minimums;

    /**
     * Erstellt die Prüfung.
     *
     * @param minimums bekannte Mindeststände
     */
    public DriverVersionWarning(List<MinimumDriver> minimums) {
        this.minimums = List.copyOf(Objects.requireNonNull(minimums, "minimums"));
    }

    /**
     * Prüft einen gemeldeten Treiber gegen die Mindeststände.
     *
     * @param driver gemeldete Treiberdaten
     * @return Warntext mit Version und Link, wenn der Treiber unterhalb des Mindeststands liegt; sonst leer
     */
    public Optional<String> check(GpuDriverBlocklist.DriverInfo driver) {
        Objects.requireNonNull(driver, "driver");
        String vendor = driver.vendor().toLowerCase(Locale.ROOT);
        String renderer = driver.renderer().toLowerCase(Locale.ROOT);
        for (MinimumDriver minimum : minimums) {
            boolean matches = vendor.contains(minimum.vendorContains().toLowerCase(Locale.ROOT))
                    && renderer.contains(minimum.rendererContains().toLowerCase(Locale.ROOT));
            if (matches && compareVersions(driver.version(), minimum.minimumVersion()) < 0) {
                return Optional.of("Treiberversion " + driver.version() + " liegt unter dem Mindeststand "
                        + minimum.minimumVersion() + ". Aktualisierung: " + minimum.updateUrl());
            }
        }
        return Optional.empty();
    }

    /**
     * Vergleicht zwei Versionen segmentweise numerisch.
     *
     * @param left  erste Version
     * @param right zweite Version
     * @return negativ, wenn {@code left} älter ist; 0 bei Gleichheit; positiv, wenn {@code left} neuer ist
     */
    static int compareVersions(String left, String right) {
        String[] a = left.trim().split("\\.");
        String[] b = right.trim().split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int diff = segment(i < a.length ? a[i] : "") - segment(i < b.length ? b[i] : "");
            if (diff != 0) {
                return diff;
            }
        }
        return 0;
    }

    private static int segment(String token) {
        int end = 0;
        while (end < token.length() && Character.isDigit(token.charAt(end))) {
            end++;
        }
        if (end == 0) {
            return 0;
        }
        return end > 9 ? Integer.MAX_VALUE : Integer.parseInt(token.substring(0, end));
    }
}
