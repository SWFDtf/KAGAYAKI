package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Asset-Budget-Linter für Texturgrößen, UI-Icons und Audiobitraten ({@code #3264}).
 *
 * <p>Emittiert {@link VJavaLinter.Severity#WARNING}-Diagnosen mit Code {@value #CODE} bei:</p>
 * <ul>
 *   <li>Texturen über {@code maxTextureDimensionPx} (Standard: 4096 px) — mit Hinweis bei
 *       Nicht-Potenz-von-Zwei,</li>
 *   <li>überdimensionierten UI-Icons über {@code maxUiIconDimensionPx} (Standard: 512 px),</li>
 *   <li>unkomprimierten WAV-Musikdateien (ab {@code maxWavMusicDurationSeconds} bzw.
 *       {@code maxWavMusicBytes}) sowie</li>
 *   <li>Audiodateien oberhalb der maximalen geschätzten Bitrate ({@code maxAudioBitrateKbps}).</li>
 * </ul>
 */
public final class AssetBudgetLinter {

    /** Stabiler Diagnosecode für alle Budget-Überschreitungen. */
    public static final String CODE = "ASSET_BUDGET_EXCEEDED";

    /** Standard-Budget für KAGAYAKI-Projekte. */
    public static final Budget DEFAULT_BUDGET = new Budget(4096, 512, 10.0, 2L * 1024L * 1024L, 320.0);

    /**
     * Konfigurierbare Schwellenwerte für den Asset-Budget-Linter.
     *
     * @param maxTextureDimensionPx      maximale Breite/Höhe regulärer Texturen in Pixeln
     * @param maxUiIconDimensionPx       maximale Breite/Höhe von UI-Icons in Pixeln
     * @param maxWavMusicDurationSeconds maximale Dauer unkomprimierter WAV-Musik in Sekunden
     * @param maxWavMusicBytes           maximale Dateigröße unkomprimierter WAV-Musik in Bytes
     * @param maxAudioBitrateKbps        maximale geschätzte Bitrate komprimierter Audiodateien in kbit/s
     */
    public record Budget(
            int maxTextureDimensionPx,
            int maxUiIconDimensionPx,
            double maxWavMusicDurationSeconds,
            long maxWavMusicBytes,
            double maxAudioBitrateKbps
    ) {
        /** Prüft positive Schwellenwerte. */
        public Budget {
            if (maxTextureDimensionPx <= 0 || maxUiIconDimensionPx <= 0) {
                throw new IllegalArgumentException("Textur- und Icon-Limits müssen > 0 sein");
            }
            if (!Double.isFinite(maxWavMusicDurationSeconds) || maxWavMusicDurationSeconds <= 0.0) {
                throw new IllegalArgumentException("maxWavMusicDurationSeconds muss > 0 sein");
            }
            if (maxWavMusicBytes <= 0L) {
                throw new IllegalArgumentException("maxWavMusicBytes muss > 0 sein");
            }
            if (!Double.isFinite(maxAudioBitrateKbps) || maxAudioBitrateKbps <= 0.0) {
                throw new IllegalArgumentException("maxAudioBitrateKbps muss > 0 sein");
            }
        }
    }

    private AssetBudgetLinter() {
    }

    /**
     * Prüft alle Assets unter {@code projectDir/assets} mit {@link #DEFAULT_BUDGET}.
     *
     * @param projectDir Projektwurzel
     * @return Liste gefundener {@value #CODE}-Diagnosen
     */
    public static List<VJavaLinter.LintIssue> lint(Path projectDir) {
        return lint(projectDir, DEFAULT_BUDGET);
    }

    /**
     * Prüft alle Assets unter {@code projectDir/assets} gegen das angegebene Budget.
     *
     * @param projectDir Projektwurzel
     * @param budget     Schwellenwerte
     * @return Liste gefundener {@value #CODE}-Diagnosen
     */
    public static List<VJavaLinter.LintIssue> lint(Path projectDir, Budget budget) {
        Objects.requireNonNull(projectDir, "projectDir must not be null");
        Objects.requireNonNull(budget, "budget must not be null");
        Path root = projectDir.toAbsolutePath().normalize();
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        List<AssetMetadataInspector.AssetMetadata> assets;
        try {
            assets = new AssetMetadataInspector().inspectAll(root);
        } catch (IOException ex) {
            return List.of();
        }
        List<VJavaLinter.LintIssue> issues = new ArrayList<>();
        for (AssetMetadataInspector.AssetMetadata meta : assets) {
            String rel = meta.relativePath();
            String lower = rel.toLowerCase(Locale.ROOT);
            if (meta.mediaType() == AssetMetadataInspector.MediaType.IMAGE) {
                checkImage(meta, rel, lower, budget, issues);
            } else if (meta.mediaType() == AssetMetadataInspector.MediaType.AUDIO) {
                checkAudio(root, meta, rel, lower, budget, issues);
            }
        }
        return List.copyOf(issues);
    }

    private static void checkImage(
            AssetMetadataInspector.AssetMetadata meta,
            String rel,
            String lower,
            Budget budget,
            List<VJavaLinter.LintIssue> issues
    ) {
        if (meta.widthPx().isEmpty() || meta.heightPx().isEmpty()) {
            return;
        }
        int w = meta.widthPx().get();
        int h = meta.heightPx().get();
        boolean isUiIcon = isUiIconPath(lower);
        if (isUiIcon && (w > budget.maxUiIconDimensionPx() || h > budget.maxUiIconDimensionPx())) {
            issues.add(new VJavaLinter.LintIssue(
                    VJavaLinter.Severity.WARNING,
                    CODE,
                    "UI-Icon '" + rel + "' (" + w + "x" + h + "px) überschreitet Icon-Limit von "
                            + budget.maxUiIconDimensionPx() + "px.",
                    rel,
                    0
            ));
        }
        boolean exceedsMax = w > budget.maxTextureDimensionPx() || h > budget.maxTextureDimensionPx();
        boolean nonPot = !isPowerOfTwo(w) || !isPowerOfTwo(h);
        if (exceedsMax) {
            String potNote = nonPot ? " (nicht Potenz von Zwei)" : "";
            issues.add(new VJavaLinter.LintIssue(
                    VJavaLinter.Severity.WARNING,
                    CODE,
                    "Textur '" + rel + "' (" + w + "x" + h + "px)" + potNote
                            + " überschreitet Textur-Limit von " + budget.maxTextureDimensionPx() + "px.",
                    rel,
                    0
            ));
        }
    }

    private static void checkAudio(
            Path root,
            AssetMetadataInspector.AssetMetadata meta,
            String rel,
            String lower,
            Budget budget,
            List<VJavaLinter.LintIssue> issues
    ) {
        boolean isWav = lower.endsWith(".wav") || lower.endsWith(".wave");
        if (isWav) {
            double duration = meta.durationSeconds().orElse(0.0);
            boolean musicHint = isMusicPath(lower);
            boolean exceedsDuration = duration >= budget.maxWavMusicDurationSeconds();
            boolean exceedsBytes = meta.byteSize() > budget.maxWavMusicBytes();
            if (exceedsDuration || exceedsBytes || (musicHint && duration >= budget.maxWavMusicDurationSeconds())) {
                issues.add(new VJavaLinter.LintIssue(
                        VJavaLinter.Severity.WARNING,
                        CODE,
                        String.format(Locale.ROOT,
                                "Unkomprimierte WAV-Musikdatei '%s' (%.1f s, %d Bytes) überschreitet Budget "
                                        + "(empfohlen: Ogg Vorbis .ogg).",
                                rel, duration, meta.byteSize()),
                        rel,
                        0
                ));
            }
            return;
        }
        if (lower.endsWith(".ogg") || lower.endsWith(".oga")) {
            try {
                Path file = root.resolve(rel).normalize();
                double duration = AudioDecoder.probeDuration(file);
                if (duration > 0.0 && Double.isFinite(duration)) {
                    double kbps = (meta.byteSize() * 8.0) / (duration * 1000.0);
                    if (kbps > budget.maxAudioBitrateKbps()) {
                        issues.add(new VJavaLinter.LintIssue(
                                VJavaLinter.Severity.WARNING,
                                CODE,
                                String.format(Locale.ROOT,
                                        "Audio '%s' hat geschätzte Bitrate %.1f kbit/s (Limit: %.1f kbit/s).",
                                        rel, kbps, budget.maxAudioBitrateKbps()),
                                rel,
                                0
                        ));
                    }
                }
            } catch (IOException | RuntimeException ignored) {
                // Unlesbare oder defekte Dateien meldet bereits UNSUPPORTED_AUDIO_FORMAT.
            }
        }
    }

    private static boolean isPowerOfTwo(int value) {
        return value > 0 && (value & (value - 1)) == 0;
    }

    private static boolean isUiIconPath(String lowerPath) {
        String fileName = lowerPath.contains("/") ? lowerPath.substring(lowerPath.lastIndexOf('/') + 1) : lowerPath;
        return fileName.contains("icon") || lowerPath.contains("/icons/") || lowerPath.contains("/ui/icon");
    }

    private static boolean isMusicPath(String lowerPath) {
        return lowerPath.contains("/music/") || lowerPath.contains("/bgm/")
                || lowerPath.contains("soundtrack") || lowerPath.contains("theme");
    }
}
