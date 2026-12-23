package de.swfdtf.platform;

import java.util.Objects;
import java.util.Set;

/**
 * Offene Hardware-Referenz für Community-Handhelds mit garantierter Engine-Kompatibilität ({@code #5611}).
 *
 * <p>Die Spezifikation beschreibt drei Bereiche vollständig: SoC (Architektur, CPU-Kerne, Grafik-API), Display
 * (Mindest- und Referenzauflösung, Bildwiederholrate) und Speicher (Arbeitsspeicher, Massenspeicher, Speicherstände).
 * Ein Gerät ist kompatibel, wenn es mindestens diese Werte erreicht. Die Grenzwerte in {@link #draft()} sind ein
 * Vorschlag und an die Annahmen der Engine gebunden: GLES 3.0 als Grafik-API, Referenzbild 1920×1080 aus
 * {@code RenderPipeline2D}.</p>
 *
 * @param soc     Anforderungen an den Prozessor und die Grafik
 * @param display Anforderungen an das Display
 * @param memory  Anforderungen an Arbeits- und Massenspeicher
 */
public record HandheldReferenceSpecification(Soc soc, Display display, Memory memory) {

    /**
     * Grafik-API, die ein Referenzgerät mindestens bereitstellt.
     */
    public enum GraphicsApi {
        /** OpenGL ES 3.0. */
        GLES_3_0,

        /** OpenGL 3.3 Core. */
        GL_3_3
    }

    /**
     * Prozessor- und Grafikanforderungen.
     *
     * @param architecture Befehlssatz: {@code aarch64}, {@code x86_64} oder {@code riscv64}
     * @param cpuCores     Anzahl der CPU-Kerne, mindestens 2
     * @param graphicsApi  Mindestversion der Grafik-API
     */
    public record Soc(String architecture, int cpuCores, GraphicsApi graphicsApi) {

        /**
         * Prüft die Werte.
         *
         * @throws NullPointerException     wenn ein Feld {@code null} ist
         * @throws IllegalArgumentException wenn die Architektur unbekannt oder die Kernzahl unter 2 liegt
         */
        public Soc {
            Objects.requireNonNull(architecture, "architecture");
            Objects.requireNonNull(graphicsApi, "graphicsApi");
            if (!Set.of("aarch64", "x86_64", "riscv64").contains(architecture)) {
                throw new IllegalArgumentException("Unbekannte Architektur: " + architecture);
            }
            if (cpuCores < 2) {
                throw new IllegalArgumentException("Mindestens 2 CPU-Kerne erforderlich");
            }
        }
    }

    /**
     * Display-Anforderungen.
     *
     * @param minWidth          kleinste unterstützte Breite in Pixeln
     * @param minHeight         kleinste unterstützte Höhe in Pixeln
     * @param referenceWidth    Referenzbreite des Spielbilds
     * @param referenceHeight   Referenzhöhe des Spielbilds
     * @param minRefreshHz      kleinste Bildwiederholrate in Hertz
     */
    public record Display(int minWidth, int minHeight, int referenceWidth, int referenceHeight, int minRefreshHz) {

        /**
         * Prüft die Werte.
         *
         * @throws IllegalArgumentException wenn eine Größe nicht positiv ist oder das Referenzbild kleiner als das
         *                                  Mindestbild
         */
        public Display {
            if (minWidth <= 0 || minHeight <= 0 || referenceWidth <= 0 || referenceHeight <= 0 || minRefreshHz <= 0) {
                throw new IllegalArgumentException("Display-Werte müssen positiv sein");
            }
            if (referenceWidth < minWidth || referenceHeight < minHeight) {
                throw new IllegalArgumentException("Referenzbild darf nicht kleiner als das Mindestbild sein");
            }
        }
    }

    /**
     * Speicheranforderungen.
     *
     * @param minRamMegabytes     Arbeitsspeicher in Megabyte
     * @param minStorageMegabytes freier Massenspeicher in Megabyte
     * @param saveCacheMegabytes  Platz für Speicherstände und Vorschaubilder in Megabyte
     */
    public record Memory(int minRamMegabytes, int minStorageMegabytes, int saveCacheMegabytes) {

        /**
         * Prüft die Werte.
         *
         * @throws IllegalArgumentException wenn ein Wert nicht positiv ist oder der Speicherstand-Cache größer als der
         *                                  freie Massenspeicher ist
         */
        public Memory {
            if (minRamMegabytes <= 0 || minStorageMegabytes <= 0 || saveCacheMegabytes <= 0) {
                throw new IllegalArgumentException("Speicherwerte müssen positiv sein");
            }
            if (saveCacheMegabytes > minStorageMegabytes) {
                throw new IllegalArgumentException("Speicherstände dürfen nicht mehr Platz brauchen als vorhanden");
            }
        }
    }

    /**
     * Liefert den Vorschlag der Referenz: Arm-64, vier Kerne, GLES 3.0, 1280×720 bis 1920×1080 bei 60 Hz,
     * 2 GB RAM, 4 GB Massenspeicher und 256 MB für Speicherstände.
     *
     * @return unveränderlicher Vorschlag
     */
    public static HandheldReferenceSpecification draft() {
        return new HandheldReferenceSpecification(
                new Soc("aarch64", 4, GraphicsApi.GLES_3_0),
                new Display(1280, 720, 1920, 1080, 60),
                new Memory(2048, 4096, 256));
    }
}
