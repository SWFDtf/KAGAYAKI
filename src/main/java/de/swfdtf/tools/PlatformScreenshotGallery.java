package de.swfdtf.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Plattformvergleichs-Galerie für eine Szene ({@code #5570}). Sie hält die Screenshots derselben Szene je Plattform,
 * schaltet zwischen ihnen um und berechnet ein Differenzbild.
 *
 * <p>Ein Szenenordner enthält je Plattform eine Datei {@code <plattform>.png}. Die Galerie ist das Modell hinter
 * der Oberfläche; eine Anzeige in der Studio-Oberfläche ist hier nicht enthalten.</p>
 */
public final class PlatformScreenshotGallery {

    /**
     * Screenshot einer Plattform.
     *
     * @param platform Plattformname
     * @param image    Pixeldaten
     */
    public record Shot(String platform, PngImageCodec.Image image) {

        /**
         * Prüft die Angaben.
         *
         * @param platform Plattformname, nicht leer
         * @param image    Pixeldaten
         */
        public Shot {
            Objects.requireNonNull(platform, "platform");
            Objects.requireNonNull(image, "image");
            if (platform.isBlank()) {
                throw new IllegalArgumentException("Plattformname leer");
            }
        }
    }

    private static final String PNG_SUFFIX = ".png";

    private final String scene;
    private final List<Shot> shots;
    private int selected;

    /**
     * Erzeugt eine Galerie.
     *
     * @param scene Szenenname
     * @param shots Screenshots in Anzeigereihenfolge; mindestens einer, Plattformnamen eindeutig, gleiche Größe
     * @throws IllegalArgumentException bei leerer Liste, doppelter Plattform oder abweichender Bildgröße
     */
    public PlatformScreenshotGallery(String scene, List<Shot> shots) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.shots = List.copyOf(Objects.requireNonNull(shots, "shots"));
        if (this.shots.isEmpty()) {
            throw new IllegalArgumentException("Keine Screenshots");
        }
        Shot first = this.shots.get(0);
        for (Shot shot : this.shots) {
            if (this.shots.stream().filter(s -> s.platform().equals(shot.platform())).count() > 1) {
                throw new IllegalArgumentException("Plattform doppelt: " + shot.platform());
            }
            if (shot.image().width() != first.image().width() || shot.image().height() != first.image().height()) {
                throw new IllegalArgumentException("Bildgröße weicht ab: " + shot.platform());
            }
        }
    }

    /**
     * Lädt alle {@code <plattform>.png} eines Szenenordners in alphabetischer Reihenfolge.
     *
     * @param sceneDir Ordner der Szene
     * @return Galerie mit der Szene als Name
     * @throws IOException bei Lesefehlern oder ungültigen PNG-Dateien
     */
    public static PlatformScreenshotGallery load(Path sceneDir) throws IOException {
        List<Shot> shots = new ArrayList<>();
        try (Stream<Path> files = Files.list(sceneDir)) {
            List<Path> pngs = files.filter(p -> p.getFileName().toString().endsWith(PNG_SUFFIX))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
            for (Path png : pngs) {
                String name = png.getFileName().toString();
                String platform = name.substring(0, name.length() - PNG_SUFFIX.length());
                shots.add(new Shot(platform, PngImageCodec.decode(Files.readAllBytes(png))));
            }
        }
        return new PlatformScreenshotGallery(sceneDir.getFileName().toString(), shots);
    }

    /**
     * Szenenname.
     *
     * @return Name der Szene
     */
    public String scene() {
        return scene;
    }

    /**
     * Plattformen in Anzeigereihenfolge.
     *
     * @return unveränderliche Liste der Plattformnamen
     */
    public List<String> platforms() {
        return shots.stream().map(Shot::platform).toList();
    }

    /**
     * Aktuell angezeigter Screenshot.
     *
     * @return ausgewählter Screenshot
     */
    public Shot selected() {
        return shots.get(selected);
    }

    /**
     * Wählt eine Plattform aus.
     *
     * @param platform Plattformname
     * @return ausgewählter Screenshot
     * @throws IllegalArgumentException wenn die Plattform nicht in der Galerie liegt
     */
    public Shot select(String platform) {
        for (int i = 0; i < shots.size(); i++) {
            if (shots.get(i).platform().equals(platform)) {
                selected = i;
                return shots.get(i);
            }
        }
        throw new IllegalArgumentException("Unbekannte Plattform: " + platform);
    }

    /**
     * Schaltet zur nächsten Plattform weiter; nach der letzten folgt wieder die erste.
     *
     * @return neu ausgewählter Screenshot
     */
    public Shot next() {
        selected = (selected + 1) % shots.size();
        return shots.get(selected);
    }

    /**
     * Differenzbild zweier Plattformen: unterschiedliche Pixel rot, gleiche schwarz, jeweils undurchsichtig.
     *
     * @param first  erste Plattform
     * @param second zweite Plattform
     * @return Differenzbild in derselben Größe
     * @throws IllegalArgumentException wenn eine Plattform unbekannt ist
     */
    public PngImageCodec.Image difference(String first, String second) {
        PngImageCodec.Image a = image(first);
        PngImageCodec.Image b = image(second);
        byte[] out = new byte[a.rgba().length];
        for (int p = 0; p < out.length; p += 4) {
            boolean same = a.rgba()[p] == b.rgba()[p] && a.rgba()[p + 1] == b.rgba()[p + 1]
                    && a.rgba()[p + 2] == b.rgba()[p + 2] && a.rgba()[p + 3] == b.rgba()[p + 3];
            out[p] = (byte) (same ? 0 : 0xFF);
            out[p + 3] = (byte) 0xFF;
        }
        return new PngImageCodec.Image(a.width(), a.height(), out);
    }

    /**
     * Anzahl der Pixel, die sich zwischen zwei Plattformen unterscheiden.
     *
     * @param first  erste Plattform
     * @param second zweite Plattform
     * @return Anzahl unterschiedlicher Pixel
     * @throws IllegalArgumentException wenn eine Plattform unbekannt ist
     */
    public int differingPixels(String first, String second) {
        byte[] diff = difference(first, second).rgba();
        int count = 0;
        for (int p = 0; p < diff.length; p += 4) {
            if (diff[p] != 0) {
                count++;
            }
        }
        return count;
    }

    private PngImageCodec.Image image(String platform) {
        return shots.stream().filter(s -> s.platform().equals(platform)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unbekannte Plattform: " + platform))
                .image();
    }
}
