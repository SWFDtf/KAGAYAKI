package de.swfdtf.ui;

import de.swfdtf.audio.AudioChannel;
import de.swfdtf.audio.AudioEngine;
import de.swfdtf.audio.VirtualVoiceSystem;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Speicheransicht für Audio ({@code #2095}): dekodierte Puffer nach Größe, gestreamte Kanäle und Stimmen. Ein Klick
 * auf einen Puffer springt zur Skriptzeile, die die Datei nennt.
 */
public final class AudioMemoryPanel extends VBox {

    /**
     * Fundstelle im Skript.
     *
     * @param file Skriptdatei
     * @param line 1-basierte Zeile
     */
    public record Source(Path file, int line) {
    }

    /**
     * Eine Zeile der Liste.
     *
     * @param label  angezeigter Text
     * @param bytes  Pufferbytes, {@code 0} für Streams und Summen
     * @param source Deklaration oder {@code null}
     */
    public record Row(String label, long bytes, Source source) {
    }

    private static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");

    private final Consumer<Source> jump;
    private List<Row> rows = List.of();

    /**
     * Erzeugt die Ansicht.
     *
     * @param jump öffnet eine Fundstelle
     */
    public AudioMemoryPanel(Consumer<Source> jump) {
        this.jump = jump;
    }

    /**
     * Liest den aktuellen Stand.
     *
     * @param engine  Audio-Engine
     * @param voices  virtuelle Stimmen oder {@code null}
     * @param scripts Skriptdateien, in denen Deklarationen gesucht werden
     */
    public void refresh(AudioEngine engine, VirtualVoiceSystem voices, List<Path> scripts) {
        List<Row> next = new ArrayList<>();
        engine.getDecodedBufferSizes().entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .forEach(e -> next.add(new Row(String.format(Locale.GERMANY, "%s · %.1f MB", e.getKey(),
                        e.getValue() / 1_048_576.0), e.getValue(), find(e.getKey(), scripts))));
        for (AudioChannel channel : engine.getChannels().values()) {
            if (channel.isStreaming()) {
                next.add(new Row("Stream: " + channel.getAssetPath(), 0, find(channel.getAssetPath(), scripts)));
            }
        }
        if (voices != null) {
            next.add(new Row("Stimmen: " + voices.realVoices() + " auf Quellen, " + voices.totalVoices()
                    + " insgesamt", 0, null));
        }
        rows = List.copyOf(next);
        clearChildren();
        for (Row row : rows) {
            addChild(new TextButton(row.label(), () -> open(row)));
        }
    }

    /**
     * Aktuelle Zeilen.
     *
     * @return Zeilen, größte Puffer zuerst
     */
    public List<Row> rows() {
        return rows;
    }

    /**
     * Springt zur Deklaration einer Zeile.
     *
     * @param row Zeile
     */
    public void open(Row row) {
        if (row.source() != null) {
            jump.accept(row.source());
        }
    }

    private static Source find(String assetPath, List<Path> scripts) {
        // Cache-Schlüssel sind absolute Pfade oder "vpak:…", Skripte nennen den Projektpfad.
        String key = '/' + assetPath.replace('\\', '/').replaceFirst("^vpak:", "");
        for (Path script : scripts) {
            try {
                List<String> lines = Files.readAllLines(script, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    Matcher quoted = QUOTED.matcher(lines.get(i));
                    while (quoted.find()) {
                        if (key.endsWith('/' + quoted.group(1))) {
                            return new Source(script, i + 1);
                        }
                    }
                }
            } catch (IOException unreadable) {
                // Unlesbare Skripte liefern keine Fundstelle.
                continue;
            }
        }
        return null;
    }
}
