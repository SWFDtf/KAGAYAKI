package de.swfdtf.tools;

import de.swfdtf.graphics.DynamicTextureAtlas;
import de.swfdtf.graphics.MultiDrawIndirectBatcher;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;

/**
 * Draw-Call-Batching-Effizienz-Benchmark für gemischte Sprites, Partikel und Text-Glyphen ({@code #3254}).
 *
 * <p>Speist {@value #DEFAULT_ITEM_COUNT} gemischte, verschachtelt eingereichte Renderelemente
 * (Sprites, Partikel und Glyphen) in den produktiven {@link MultiDrawIndirectBatcher} samt
 * {@link MultiDrawIndirectBatcher.TextureArrayIndirection} und prüft, dass identische Material-Layer
 * auf höchstens {@value #DEFAULT_MAX_DRAW_CALLS} Draw-Calls zusammengefasst werden. Zusätzlich misst
 * {@link DynamicTextureAtlas#computeBatchStats(List)} die Textur-Bind-Reduktion.</p>
 */
public final class DrawCallBatchBenchmark {

    /** Standardanzahl gemischter Elemente pro Frame. */
    public static final int DEFAULT_ITEM_COUNT = 1_000;

    /** Standard-Obergrenze für Draw-Calls pro Frame. */
    public static final int DEFAULT_MAX_DRAW_CALLS = 12;

    /** Standard-Anzahl gemessener Frames. */
    public static final int DEFAULT_FRAMES = 100;

    /** Standard-Anzahl Warmup-Frames. */
    public static final int DEFAULT_WARMUP = 20;

    /**
     * Messbericht des Batching-Benchmarks.
     *
     * @param itemsPerFrame        Anzahl eingereichter Sprites/Partikel/Glyphen pro Frame
     * @param distinctMaterials    Anzahl genutzter Material-Buckets
     * @param unbatchedDrawCalls   Draw-Calls ohne Batching (= {@code itemsPerFrame})
     * @param batchedDrawCalls     Draw-Calls mit {@link MultiDrawIndirectBatcher}
     * @param materialStateChanges Anzahl {@code bindMaterial}-Zustandswechsel pro Frame
     * @param maxAllowedDrawCalls  konfiguriertes Draw-Call-Limit
     * @param atlasBindReduction   Bind-Reduktion laut {@link DynamicTextureAtlas} in {@code [0, 1]}
     * @param avgFrameMicros       durchschnittliche CPU-Zeit pro Batch-Frame in Mikrosekunden
     */
    public record Report(
            int itemsPerFrame,
            int distinctMaterials,
            int unbatchedDrawCalls,
            int batchedDrawCalls,
            int materialStateChanges,
            int maxAllowedDrawCalls,
            double atlasBindReduction,
            double avgFrameMicros
    ) {
        /**
         * Prüft, ob Draw-Calls und State-Changes das Limit einhalten.
         *
         * @return {@code true} bei {@code batchedDrawCalls <= maxAllowedDrawCalls}
         */
        public boolean passed() {
            return batchedDrawCalls <= maxAllowedDrawCalls && materialStateChanges <= maxAllowedDrawCalls;
        }

        /**
         * Formatiert eine kompakte Ergebniszeile.
         *
         * @return formatierte Kennzahlenzeile
         */
        public String formatSummary() {
            return String.format(
                    Locale.ROOT,
                    "items=%d materials=%d drawCalls=%d/%d stateChanges=%d unbatched=%d "
                            + "atlasReduction=%.1f%% avg=%.2f us passed=%s",
                    itemsPerFrame, distinctMaterials, batchedDrawCalls, maxAllowedDrawCalls,
                    materialStateChanges, unbatchedDrawCalls, atlasBindReduction * 100.0,
                    avgFrameMicros, passed());
        }
    }

    private DrawCallBatchBenchmark() {
    }

    /**
     * Führt den Standard-Benchmark mit 1.000 gemischten Sprites (500), Partikeln (300) und Glyphen (200)
     * über 8 Material-Layer aus (Limit: {@value #DEFAULT_MAX_DRAW_CALLS} Draw-Calls).
     *
     * @return {@link Report}
     */
    public static Report runDefault() {
        return run(DEFAULT_ITEM_COUNT, 4, 2, 2, DEFAULT_MAX_DRAW_CALLS, DEFAULT_FRAMES, DEFAULT_WARMUP);
    }

    /**
     * Führt den Batching-Benchmark mit konfigurierbarer Material- und Elementverteilung aus.
     *
     * @param itemCount           Gesamtanzahl Elemente pro Frame ({@code > 0})
     * @param spriteMaterials     Anzahl Sprite-Material-Buckets ({@code >= 1})
     * @param particleMaterials   Anzahl Partikel-Material-Buckets ({@code >= 0})
     * @param glyphMaterials      Anzahl Text-Glyphen-Material-Buckets ({@code >= 0})
     * @param maxAllowedDrawCalls erlaubtes Draw-Call-Limit ({@code >= 1})
     * @param frames              gemessene Frames ({@code >= 1})
     * @param warmup              Warmup-Frames ({@code >= 0})
     * @return {@link Report}
     */
    public static Report run(
            int itemCount,
            int spriteMaterials,
            int particleMaterials,
            int glyphMaterials,
            int maxAllowedDrawCalls,
            int frames,
            int warmup
    ) {
        if (itemCount <= 0 || maxAllowedDrawCalls <= 0 || frames <= 0 || warmup < 0) {
            throw new IllegalArgumentException("Ungültige Benchmark-Parameter");
        }
        int totalMaterials = spriteMaterials + particleMaterials + glyphMaterials;
        if (spriteMaterials < 1 || particleMaterials < 0 || glyphMaterials < 0 || totalMaterials < 1) {
            throw new IllegalArgumentException("Mindestens ein Material-Bucket erforderlich");
        }

        MultiDrawIndirectBatcher.TextureArrayIndirection indirection =
                new MultiDrawIndirectBatcher.TextureArrayIndirection(2048);
        MultiDrawIndirectBatcher.RecordingBackend backend =
                new MultiDrawIndirectBatcher.RecordingBackend(totalMaterials);
        MultiDrawIndirectBatcher batcher = new MultiDrawIndirectBatcher(itemCount, totalMaterials, backend);

        int[] materialIds = new int[totalMaterials];
        int idx = 0;
        for (int i = 0; i < spriteMaterials; i++) {
            MultiDrawIndirectBatcher.TextureSlot slot = indirection.register("sprite_mat_" + i, 256, 256);
            materialIds[idx++] = batcher.registerMaterial("sprite_alpha_" + i, slot.arrayIndex());
        }
        for (int i = 0; i < particleMaterials; i++) {
            MultiDrawIndirectBatcher.TextureSlot slot = indirection.register("particle_mat_" + i, 64, 64);
            materialIds[idx++] = batcher.registerMaterial("particle_add_" + i, slot.arrayIndex());
        }
        for (int i = 0; i < glyphMaterials; i++) {
            MultiDrawIndirectBatcher.TextureSlot slot = indirection.register("glyph_atlas_" + i, 512, 512);
            materialIds[idx++] = batcher.registerMaterial("msdf_text_" + i, slot.arrayIndex());
        }

        // Realistische, gemischt verschachtelte Reihenfolge (50 % Sprites, 30 % Partikel, 20 % Glyphen).
        int[] itemMaterials = new int[itemCount];
        float[] itemX = new float[itemCount];
        float[] itemY = new float[itemCount];
        Random rng = new Random(3254L);
        for (int i = 0; i < itemCount; i++) {
            int bucket;
            int roll = i % 10;
            if (roll < 5) {
                bucket = i % spriteMaterials;
            } else if (roll < 8 && particleMaterials > 0) {
                bucket = spriteMaterials + (i % particleMaterials);
            } else if (glyphMaterials > 0) {
                bucket = spriteMaterials + particleMaterials + (i % glyphMaterials);
            } else {
                bucket = i % totalMaterials;
            }
            itemMaterials[i] = materialIds[bucket];
            itemX[i] = rng.nextInt(1920);
            itemY[i] = rng.nextInt(1080);
        }

        for (int f = 0; f < warmup; f++) {
            submitFrame(batcher, itemCount, itemMaterials, itemX, itemY);
        }

        int lastDraws = 0;
        int lastBinds = 0;
        long start = System.nanoTime();
        for (int f = 0; f < frames; f++) {
            lastDraws = submitFrame(batcher, itemCount, itemMaterials, itemX, itemY);
            lastBinds = backend.materialBinds();
        }
        long elapsedNanos = Math.max(1L, System.nanoTime() - start);
        double avgMicros = (elapsedNanos / 1_000.0) / frames;

        double atlasReduction = measureAtlasBindReduction(itemCount, totalMaterials);
        return new Report(
                itemCount,
                totalMaterials,
                itemCount,
                lastDraws,
                lastBinds,
                maxAllowedDrawCalls,
                atlasReduction,
                avgMicros
        );
    }

    private static int submitFrame(
            MultiDrawIndirectBatcher batcher,
            int itemCount,
            int[] itemMaterials,
            float[] itemX,
            float[] itemY
    ) {
        batcher.beginFrame();
        for (int i = 0; i < itemCount; i++) {
            batcher.submit(itemMaterials[i], itemX[i], itemY[i], 32.0f, 32.0f, 0.0f, i % 4, 0xFFFFFFFF, i * 0.001f);
        }
        return batcher.endFrame();
    }

    private static double measureAtlasBindReduction(int itemCount, int keyCount) {
        try (DynamicTextureAtlas atlas = new DynamicTextureAtlas(256, 2048, 2)) {
            byte[] texel = new byte[16 * 16 * 4];
            for (int i = 0; i < texel.length; i += 4) {
                texel[i] = (byte) 200;
                texel[i + 1] = (byte) 200;
                texel[i + 2] = (byte) 255;
                texel[i + 3] = (byte) 255;
            }
            for (int k = 0; k < keyCount; k++) {
                atlas.pack("tex_" + k, 16, 16, texel);
            }
            List<String> keys = new ArrayList<>(itemCount);
            for (int i = 0; i < itemCount; i++) {
                keys.add("tex_" + (i % keyCount));
            }
            return atlas.computeBatchStats(keys).bindReductionRatio();
        }
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code [--max-draw-calls N]}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return {@code 0} bestanden, {@code 1} Limit überschritten, {@code 2} falscher Aufruf
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        int maxDraws = DEFAULT_MAX_DRAW_CALLS;
        try {
            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    if ("--max-draw-calls".equals(args[i])) {
                        maxDraws = Integer.parseInt(args[++i]);
                    } else {
                        throw new IllegalArgumentException("Unbekanntes Argument: " + args[i]);
                    }
                }
            }
            Report report = run(DEFAULT_ITEM_COUNT, 4, 2, 2, maxDraws, DEFAULT_FRAMES, DEFAULT_WARMUP);
            out.println("DrawCallBatchBenchmark: " + report.formatSummary());
            return report.passed() ? 0 : 1;
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException ex) {
            err.println("Aufruf: DrawCallBatchBenchmark [--max-draw-calls N] (" + ex.getMessage() + ")");
            return 2;
        }
    }

    /**
     * Startpunkt für den Gradle-Task {@code drawCallBenchmark}.
     *
     * @param args CLI-Argumente
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }
}
