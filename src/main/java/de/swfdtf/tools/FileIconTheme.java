package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Datei-Icon-Theme für die Engine-Formate ({@code #5380}): {@code .vjava}, {@code .kagshader}, {@code .kagvfx},
 * {@code .kagrec}, {@code .vpak} und {@code .ksav}. Jede Endung erhält ein eigenes SVG-Icon mit eindeutiger ID.
 *
 * <p>Erzeugt wird ein VSCode-Icon-Theme (JSON plus SVG-Dateien). Die Registrierung im IntelliJ-Plugin fehlt.</p>
 */
public final class FileIconTheme {

    /**
     * Icon einer Dateiendung.
     *
     * @param extension Endung ohne Punkt
     * @param label     Zwei Buchstaben im Icon
     * @param color     Hintergrundfarbe als {@code #rrggbb}, mit weißer Schrift AA-lesbar
     */
    public record Icon(String extension, String label, String color) {

        /**
         * Prüft, dass alle Felder gesetzt sind.
         *
         * @param extension Endung
         * @param label     Beschriftung
         * @param color     Farbe
         */
        public Icon {
            Objects.requireNonNull(extension, "extension");
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(color, "color");
        }

        /**
         * Eindeutige Icon-ID, abgeleitet von der Endung.
         *
         * @return ID der Form {@code kag-<endung>}
         */
        public String id() {
            return "kag-" + extension;
        }
    }

    /** Alle Engine-Dateiendungen mit Icon. */
    public static final List<Icon> ENGINE_ICONS = List.of(
            new Icon("vjava", "VJ", "#1d4ed8"),
            new Icon("kagshader", "KS", "#7c3aed"),
            new Icon("kagvfx", "KV", "#be185d"),
            new Icon("kagrec", "KR", "#b45309"),
            new Icon("vpak", "VP", "#047857"),
            new Icon("ksav", "SV", "#374151"));

    private FileIconTheme() {
    }

    /**
     * Erzeugt das SVG eines Icons: farbiges Rechteck mit weißer Beschriftung.
     *
     * @param icon Icon
     * @return SVG-Text
     */
    public static String svg(Icon icon) {
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 16 16\">"
                + "<rect width=\"16\" height=\"16\" rx=\"3\" fill=\"" + icon.color() + "\"/>"
                + "<text x=\"8\" y=\"11\" font-family=\"sans-serif\" font-size=\"6\" font-weight=\"bold\""
                + " text-anchor=\"middle\" fill=\"#ffffff\">" + icon.label() + "</text></svg>\n";
    }

    /**
     * Erzeugt das VSCode-Icon-Theme ({@code iconDefinitions} und {@code fileExtensions}).
     *
     * @return JSON-Text; die Icon-Pfade zeigen auf {@code icons/<id>.svg}
     */
    public static String toVsCodeIconTheme() {
        JsonObject definitions = new JsonObject();
        JsonObject extensions = new JsonObject();
        for (Icon icon : ENGINE_ICONS) {
            JsonObject definition = new JsonObject();
            definition.addProperty("iconPath", "./icons/" + icon.id() + ".svg");
            definitions.add(icon.id(), definition);
            extensions.addProperty(icon.extension(), icon.id());
        }
        JsonObject theme = new JsonObject();
        theme.add("iconDefinitions", definitions);
        theme.add("fileExtensions", extensions);
        return new GsonBuilder().setPrettyPrinting().create().toJson(theme) + "\n";
    }

    /**
     * Schreibt das Icon-Theme: {@code icon-theme.json} und je Icon eine SVG-Datei unter {@code icons/}.
     *
     * @param dir Zielverzeichnis
     * @return Pfade je relativem Namen
     * @throws IOException wenn Dateien nicht geschrieben werden können
     */
    public static Map<String, Path> write(Path dir) throws IOException {
        Path icons = dir.resolve("icons");
        Files.createDirectories(icons);
        Map<String, Path> written = new LinkedHashMap<>();
        Path theme = dir.resolve("icon-theme.json");
        Files.writeString(theme, toVsCodeIconTheme(), StandardCharsets.UTF_8);
        written.put("icon-theme.json", theme);
        for (Icon icon : ENGINE_ICONS) {
            Path file = icons.resolve(icon.id() + ".svg");
            Files.writeString(file, svg(icon), StandardCharsets.UTF_8);
            written.put("icons/" + icon.id() + ".svg", file);
        }
        return written;
    }
}
