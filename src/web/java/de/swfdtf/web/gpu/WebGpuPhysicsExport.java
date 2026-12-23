package de.swfdtf.web.gpu;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Exportiert eine Softbody-Demo mit XPBD-Compute-Shadern in WGSL ({@code #3819}): ein Tuch aus
 * {@code columns × rows} Partikeln mit Struktur- und Scherbedingungen, Kugel- und Bodenkollision.
 */
public final class WebGpuPhysicsExport {

    private WebGpuPhysicsExport() {
    }

    /**
     * Szenenparameter.
     *
     * @param columns    Partikel je Zeile
     * @param rows       Zeilen
     * @param substeps   Teilschritte je Bild
     * @param iterations Jacobi-Runden je Teilschritt
     * @param compliance XPBD-Nachgiebigkeit
     */
    public record Scene(int columns, int rows, int substeps, int iterations, double compliance) {

        /**
         * Prüft die Werte.
         *
         * @param columns    Partikel je Zeile
         * @param rows       Zeilen
         * @param substeps   Teilschritte
         * @param iterations Runden
         * @param compliance Nachgiebigkeit
         */
        public Scene {
            if (columns < 2 || rows < 2 || substeps < 1 || iterations < 1 || compliance < 0) {
                throw new IllegalArgumentException("Ungültige Szene");
            }
        }
    }

    /**
     * Schreibt das Bundle ({@code index.html}, {@code softbody.js}, {@code scene.js}).
     *
     * @param scene Szene
     * @param dir   Zielordner
     * @throws IOException bei Schreibfehlern
     */
    public static void export(Scene scene, Path dir) throws IOException {
        Files.createDirectories(dir);
        WebGpuRenderBackend.copyResource("softbody.js", dir);
        String config = String.format(Locale.ROOT, "const SCENE = { columns: %d, rows: %d, substeps: %d, "
                        + "iterations: %d, compliance: %s };%n", scene.columns(), scene.rows(), scene.substeps(),
                scene.iterations(), scene.compliance());
        WebGpuRenderBackend.writeHtml(dir, "KAGAYAKI Softbody (WebGPU)",
                "scene.js\"></script><script src=\"softbody.js");
        Files.writeString(dir.resolve("scene.js"), config, StandardCharsets.UTF_8);
    }
}
