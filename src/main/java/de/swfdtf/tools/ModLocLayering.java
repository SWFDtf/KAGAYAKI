package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.LocalizationManager;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ladereihenfolge der Übersetzungen aus Spiel, DLCs und Fan-Mods ({@code #2762}): erst das Spiel, dann DLCs,
 * dann Mods, darin nach Priorität und Name. Spätere Lagen überschreiben nur die Zeilen, die sie enthalten.
 */
public final class ModLocLayering {

    /** Art einer Lage. */
    public enum Kind {
        /** Das Spiel. */
        BASE,
        /** Offizielle Erweiterung. */
        DLC,
        /** Mod der Community. */
        MOD
    }

    /**
     * Eine Lage.
     *
     * @param name Anzeigename
     * @param kind Art
     * @param priority innerhalb der Art, größer gewinnt
     * @param directory Ordner mit {@code .vjava}-Dateien
     */
    public record Layer(String name, Kind kind, int priority, Path directory) {
    }

    /**
     * Gewählte Übersetzung.
     *
     * @param text Übersetzung
     * @param layer Herkunft
     * @param overridden Namen der überschriebenen Lagen
     */
    public record Entry(String text, String layer, List<String> overridden) {
    }

    private ModLocLayering() {
    }

    /**
     * Legt die Lagen übereinander.
     *
     * @param layers Lagen in beliebiger Reihenfolge
     * @param language Name des {@code translate}-Blocks
     * @return Quelltext auf gewählte Übersetzung
     * @throws IOException bei Lesefehlern
     */
    public static Map<String, Entry> resolve(List<Layer> layers, String language) throws IOException {
        Map<String, Entry> result = new LinkedHashMap<>();
        for (Layer layer : layers.stream().sorted(Comparator.comparing(Layer::kind)
                .thenComparingInt(Layer::priority).thenComparing(Layer::name)).toList()) {
            VJavaAst.ProjectAst project = ProjectScanner.scan(layer.directory());
            LocDeltaPackager.translations(project, language).forEach((source, text) -> {
                Entry before = result.get(source);
                List<String> overridden = new ArrayList<>();
                if (before != null) {
                    overridden.addAll(before.overridden());
                    overridden.add(before.layer());
                }
                result.put(source, new Entry(text, layer.name(), List.copyOf(overridden)));
            });
        }
        return result;
    }

    /**
     * Trägt das Ergebnis in die Sprachverwaltung des Spiels ein.
     *
     * @param resolved Ergebnis von {@link #resolve}
     * @param language Sprache
     * @param target Sprachverwaltung
     */
    public static void apply(Map<String, Entry> resolved, String language, LocalizationManager target) {
        resolved.forEach((source, entry) -> target.registerTranslation(language, source, entry.text()));
    }
}
