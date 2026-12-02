package de.swfdtf.assets;

import java.util.Objects;

/**
 * Warnung beim Import eines Assets ({@code #5640}).
 *
 * @param code Maschinenlesbarer Code, z. B. {@value #MISSING_REF}
 * @param path betroffener (fehlender) Pfad relativ zum Projektstamm
 * @param location Quellstelle innerhalb der importierten Datei, z. B. {@code material "Skin"}
 * @param source Pfad der importierten Quelldatei ({@code ""}, wenn unbekannt)
 */
public record ImportWarning(String code, String path, String location, String source) {

    /** Code für eine extern referenzierte, aber nicht vorhandene Datei. */
    public static final String MISSING_REF = "MISSING_REF";

    /** Prüft die Pflichtfelder. */
    public ImportWarning {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(source, "source");
    }

    /**
     * Einzeilige Textform {@code CODE path=<pfad> at=<quellstelle> in=<quelle>}.
     *
     * @return Textzeile
     */
    public String toLine() {
        return code + " path=" + path + " at=" + location + (source.isEmpty() ? "" : " in=" + source);
    }

    @Override
    public String toString() {
        return toLine();
    }
}
