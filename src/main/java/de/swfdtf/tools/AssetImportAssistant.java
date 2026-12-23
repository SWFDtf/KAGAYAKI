package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Import-Assistent für gedroppte Bilddateien: {@code snake_case}-Namen, Tags aus Unterordnern und passende
 * {@code image}-Deklaration ({@code #1300}).
 */
public final class AssetImportAssistant {

    /**
     * Ergebnis eines Imports.
     *
     * @param file        angelegte Zieldatei
     * @param tags        aus den Unterordnern abgeleitete Tags
     * @param declaration {@code image}-Zeile für das Skript
     */
    public record ImportedAsset(Path file, List<String> tags, String declaration) {
    }

    /** Erzeugt den Assistenten. */
    public AssetImportAssistant() {
    }

    /**
     * Normalisiert einen Namen ohne Endung zu {@code snake_case}.
     *
     * @param name Rohname
     * @return Bezeichner aus {@code a-z}, {@code 0-9} und {@code _}, nie leer und nie mit Ziffer beginnend
     */
    public static String snakeCase(String name) {
        String s = name.replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
                .replace("Ä", "Ae").replace("Ö", "Oe").replace("Ü", "Ue");
        s = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (s.isEmpty()) {
            return "asset";
        }
        return Character.isDigit(s.charAt(0)) ? "asset_" + s : s;
    }

    /**
     * Kopiert eine Datei unter normalisiertem Namen ins Projekt; vorhandene Dateien werden nie überschrieben.
     *
     * @param dropped     gedroppte Datei
     * @param subfolder   relativer Ursprungsordner (z. B. {@code "Characters/Hero"}) oder {@code ""}
     * @param projectRoot Projektwurzel; Ziel ist {@code images/...}
     * @return Ergebnis mit Deklaration
     * @throws IOException bei Kopierfehlern
     */
    public ImportedAsset importFile(Path dropped, String subfolder, Path projectRoot) throws IOException {
        String raw = dropped.getFileName().toString();
        int dot = raw.lastIndexOf('.');
        String extension = dot > 0 ? raw.substring(dot).toLowerCase(Locale.ROOT) : "";
        String stem = snakeCase(dot > 0 ? raw.substring(0, dot) : raw);
        List<String> tags = new ArrayList<>();
        Path directory = projectRoot.resolve("images");
        for (String part : subfolder.split("[/\\\\]")) {
            if (!part.isBlank() && !part.equals(".") && !part.equals("..")) {
                tags.add(snakeCase(part));
                directory = directory.resolve(snakeCase(part));
            }
        }
        Files.createDirectories(directory);
        String name = stem;
        for (int i = 2; Files.exists(directory.resolve(name + extension)); i++) {
            name = stem + "_" + i;
        }
        Path target = Files.copy(dropped, directory.resolve(name + extension));
        List<String> words = new ArrayList<>(tags);
        words.add(name);
        String declaration = "image " + String.join(" ", words) + " = \""
                + projectRoot.relativize(target).toString().replace('\\', '/') + "\"";
        return new ImportedAsset(target, List.copyOf(tags), declaration);
    }
}
