package de.swfdtf.ai;

import de.swfdtf.assets.AssetMeta;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Erzeugt den Abspann-Abschnitt, der KI-unterstützte Assets aus ihren Herkunftsdaten transparent benennt
 * ({@code #6043}).
 *
 * <p>Die Zeilen werden aus den {@code .vmeta}-Sidecars eines Projekts gelesen, nicht aus Angaben von Hand. Das
 * Ergebnis ist nur die Textliste; die Einbindung als Abschnitt im Abspann ({@code ui.CreditsScreen}) liegt beim
 * Aufrufer, weil das Paket {@code ai} nur von {@code assets} abhängen darf.</p>
 */
public final class AiCreditsSection {

    /** Überschrift des Abspann-Abschnitts. */
    public static final String HEADING = "KI-Unterstützung";

    private AiCreditsSection() {
    }

    /**
     * Erzeugt eine Abspann-Zeile je KI-Asset.
     *
     * @param assetsByPath Assets nach relativem Pfad; Einträge ohne Herkunftsdaten werden übersprungen
     * @return Zeilen in Reihenfolge der Pfade, leer wenn kein KI-Asset vorliegt
     * @throws NullPointerException wenn {@code assetsByPath} {@code null} ist
     */
    public static List<String> lines(Map<String, AssetMeta> assetsByPath) {
        Objects.requireNonNull(assetsByPath, "assetsByPath");
        List<String> lines = new ArrayList<>();
        assetsByPath.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> AiProvenance.from(entry.getValue())
                        .ifPresent(p -> lines.add(line(entry.getKey(), p))));
        return List.copyOf(lines);
    }

    /**
     * Liest alle {@code .vmeta}-Sidecars eines Projekts und erzeugt daraus die Abspann-Zeilen.
     *
     * @param projectRoot Wurzelverzeichnis des Projekts
     * @return Abspann-Zeilen, leer wenn kein KI-Asset vorliegt
     * @throws IOException wenn das Projekt oder ein Sidecar nicht gelesen werden kann
     */
    public static List<String> scanProject(Path projectRoot) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Map<String, AssetMeta> byPath = new TreeMap<>();
        try (Stream<Path> files = Files.walk(projectRoot)) {
            for (Path sidecar : files.filter(AssetMeta::isSidecar).sorted().toList()) {
                String relative = projectRoot.relativize(sidecar).toString().replace('\\', '/');
                String asset = relative.substring(0, relative.length() - AssetMeta.SIDECAR_EXTENSION.length());
                byPath.put(asset, AssetMeta.read(sidecar));
            }
        }
        return lines(byPath);
    }

    private static String line(String path, AiProvenance provenance) {
        String kind = provenance.editKind() == AiEditKind.GENERATED ? "KI-erzeugt" : "KI-bearbeitet";
        return path + ": " + kind + " mit " + provenance.providerId() + ", Modell " + provenance.model() + " "
                + provenance.modelVersion() + ", " + provenance.timestamp().atZone(ZoneOffset.UTC).toLocalDate();
    }
}
