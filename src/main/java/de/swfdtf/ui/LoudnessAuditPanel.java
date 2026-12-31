package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.LoudnessNormalizer;
import de.swfdtf.audio.TruePeakDetector;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Lautheits-Prüfung aller Audiodateien eines Projekts ({@code #2130}): integrierte Lautheit und True Peak je Datei,
 * sortierbar, mit Korrektur für WAV-Dateien.
 */
public final class LoudnessAuditPanel extends UiNode {

    /** Höchster zulässiger True Peak. */
    public static final double PEAK_LIMIT_DBTP = -1.0;

    private static final double TOLERANCE_LU = 1.0;
    private static final float ROW = 18.0f;

    /** Sortierspalte. */
    public enum Column {
        /** Dateiname. */
        FILE,
        /** Lautheit. */
        LUFS,
        /** True Peak. */
        PEAK
    }

    /**
     * Messwerte einer Datei.
     *
     * @param file Datei
     * @param lufs integrierte Lautheit, nicht endlich bei zu kurzen Klängen
     * @param dbtp True Peak
     * @param ok   innerhalb beider Grenzen
     */
    public record Row(Path file, double lufs, double dbtp, boolean ok) {
    }

    private final double targetLufs;
    private final List<Row> rows = new ArrayList<>();
    private final List<Path> unreadable = new ArrayList<>();

    /**
     * Erzeugt das Panel.
     *
     * @param targetLufs Ziel-Lautheit, z. B. {@code -16}
     */
    public LoudnessAuditPanel(double targetLufs) {
        this.targetLufs = targetLufs;
        setPreferredSize(640.0f, 360.0f);
    }

    /**
     * Prüft alle {@code .wav}- und {@code .ogg}-Dateien.
     *
     * @param project Projektordner
     * @throws IOException wenn der Ordner nicht lesbar ist
     */
    public void scan(Path project) throws IOException {
        rows.clear();
        unreadable.clear();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(project)) {
            files = walk.filter(Files::isRegularFile)
                    .filter(f -> f.toString().toLowerCase(Locale.ROOT).matches(".*\\.(wav|ogg)$")).sorted().toList();
        }
        for (Path file : files) {
            try {
                rows.add(measure(file));
            } catch (IOException e) {
                unreadable.add(file);
            }
        }
    }

    private Row measure(Path file) throws IOException {
        AudioDecoder.DecodedAudio audio = AudioDecoder.decode(file);
        float[][] planar = new float[audio.channels()][audio.frameCount()];
        for (int i = 0; i < audio.monoOrInterleavedFloat().length; i++) {
            planar[i % audio.channels()][i / audio.channels()] = audio.monoOrInterleavedFloat()[i];
        }
        double lufs = LoudnessNormalizer.measure(audio);
        double dbtp = TruePeakDetector.measureDbtp(planar);
        boolean loudnessOk = !Double.isFinite(lufs) || Math.abs(lufs - targetLufs) <= TOLERANCE_LU;
        return new Row(file, lufs, dbtp, loudnessOk && dbtp <= PEAK_LIMIT_DBTP);
    }

    /**
     * Bringt eine WAV-Datei auf Ziel-Lautheit und unter die Peak-Grenze und überschreibt sie.
     *
     * @param row Zeile aus {@link #rows()}
     * @return neue Messwerte
     * @throws IOException              beim Lesen oder Schreiben
     * @throws IllegalArgumentException bei anderen Formaten
     */
    public Row autoFix(Row row) throws IOException {
        if (!row.file().toString().toLowerCase(Locale.ROOT).endsWith(".wav")) {
            throw new IllegalArgumentException("Auto-Fix schreibt nur WAV: " + row.file());
        }
        AudioDecoder.DecodedAudio audio = AudioDecoder.decode(row.file());
        float[] samples = LoudnessNormalizer.apply(audio, targetLufs).monoOrInterleavedFloat().clone();
        double lufs = LoudnessNormalizer.measure(audio);
        double gain = 1;
        if (Double.isFinite(lufs)) {
            gain = Math.pow(10, Math.min(0, PEAK_LIMIT_DBTP - 0.1 - peakOf(samples, audio.channels())) / 20);
        }
        for (int i = 0; i < samples.length; i++) {
            samples[i] *= (float) gain;
        }
        Files.write(row.file(), AudioDecoder.encodeWav(AudioDecoder.floatToPcm16(samples), audio.channels(),
                audio.sampleRate()));
        Row fixed = measure(row.file());
        rows.replaceAll(r -> r.file().equals(row.file()) ? fixed : r);
        return fixed;
    }

    private static double peakOf(float[] interleaved, int channels) {
        float[][] planar = new float[channels][interleaved.length / channels];
        for (int i = 0; i < interleaved.length; i++) {
            planar[i % channels][i / channels] = interleaved[i];
        }
        return TruePeakDetector.measureDbtp(planar);
    }

    /**
     * Sortiert die Tabelle aufsteigend.
     *
     * @param column Spalte
     */
    public void sortBy(Column column) {
        rows.sort(switch (column) {
            case FILE -> Comparator.comparing(Row::file);
            case LUFS -> Comparator.comparingDouble(Row::lufs);
            case PEAK -> Comparator.comparingDouble(Row::dbtp);
        });
    }

    /**
     * Tabelle.
     *
     * @return Zeilen in aktueller Sortierung
     */
    public List<Row> rows() {
        return List.copyOf(rows);
    }

    /**
     * Dateien, die sich nicht dekodieren ließen.
     *
     * @return Dateien
     */
    public List<Path> unreadable() {
        return List.copyOf(unreadable);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        UiRenderSupport.drawRect(pipeline, b.x(), b.y(), b.width(), b.height(), "#0d1117", getAlpha());
        for (int i = 0; i < rows.size() && (i + 1) * ROW <= b.height(); i++) {
            Row row = rows.get(i);
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, String.format(Locale.GERMANY,
                    "%s  %.1f LUFS  %.1f dBTP", row.file().getFileName(), row.lufs(), row.dbtp()),
                    new Rect2f(b.x() + 6, b.y() + i * ROW, b.width() - 12, ROW), 13.0f,
                    row.ok() ? "#e6edf3" : "#f85149", getAlpha());
        }
    }
}
