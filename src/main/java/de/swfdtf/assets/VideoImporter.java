package de.swfdtf.assets;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Video-Importer über die {@link FfmpegBridge} ({@code #5638}): transkodiert beliebige Quellvideos (z. B. MOV) nach
 * VP9/WebM mit Opus-Ton und festem Keyframe-Abstand.
 *
 * <p>Damit die Keyframes <em>exakt</em> im Raster liegen, wird die Bildrate auf eine ganze Zahl {@code f}
 * konstant (CFR) gerundet und der Keyframe-Abstand auf {@code round(Sekunden * f)} Bilder festgelegt
 * ({@code -g} = {@code -keyint_min}, zusätzlich {@code -force_key_frames}); bei 2 s ergibt das Keyframes bei
 * 0 s, 2 s, 4 s … Einstellungen: {@value #KEY_KEYFRAME_SECONDS} (Standard 2), {@value #KEY_CRF} (Standard 32),
 * {@value #KEY_AUDIO_KBPS} (Standard 96). Artefakte: {@value #ARTIFACT_VIDEO} und {@value #ARTIFACT_META}.</p>
 */
public final class VideoImporter implements AssetImporter {

    /** Importer-ID. */
    public static final String ID = "kagayaki.video.webm";

    /** Artefaktname des transkodierten Videos. */
    public static final String ARTIFACT_VIDEO = "video.webm";

    /** Artefaktname der Metadaten (Schlüssel=Wert je Zeile). */
    public static final String ARTIFACT_META = "video.meta";

    /** Einstellung: Keyframe-Abstand in Sekunden. */
    public static final String KEY_KEYFRAME_SECONDS = "video.keyframe.seconds";

    /** Einstellung: VP9-CRF (0–63). */
    public static final String KEY_CRF = "video.crf";

    /** Einstellung: Opus-Bitrate in kbit/s. */
    public static final String KEY_AUDIO_KBPS = "video.audio.kbps";

    private static final int MAX_FPS = 120;

    private final FfmpegBridge bridge;

    /**
     * Erzeugt einen Importer.
     *
     * @param bridge Prozessbrücke
     */
    public VideoImporter(FfmpegBridge bridge) {
        this.bridge = Objects.requireNonNull(bridge, "bridge");
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        int keySeconds = settings.getInt(KEY_KEYFRAME_SECONDS, 2);
        int crf = settings.getInt(KEY_CRF, 32);
        int audioKbps = settings.getInt(KEY_AUDIO_KBPS, 96);
        if (keySeconds < 1 || keySeconds > 60 || crf < 0 || crf > 63 || audioKbps < 16 || audioKbps > 510) {
            throw new IllegalArgumentException("Ungültige Videoeinstellungen: keyframe=" + keySeconds
                    + " crf=" + crf + " audioKbps=" + audioKbps);
        }
        Path dir = null;
        try {
            dir = Files.createTempDirectory("kagayaki-video");
            Path in = dir.resolve("source.bin");
            Path out = dir.resolve(ARTIFACT_VIDEO);
            Files.write(in, source);
            int fps = (int) Math.max(1, Math.min(MAX_FPS, Math.round(bridge.frameRate(in))));
            int gop = keySeconds * fps;
            List<String> args = new ArrayList<>(List.of("-i", in.toString(),
                    "-map", "0:v:0", "-map", "0:a:0?",
                    "-c:v", "libvpx-vp9", "-b:v", "0", "-crf", Integer.toString(crf),
                    "-r", Integer.toString(fps), "-fps_mode", "cfr",
                    "-g", Integer.toString(gop), "-keyint_min", Integer.toString(gop),
                    "-force_key_frames", "expr:gte(t,n_forced*" + keySeconds + ")",
                    "-deadline", "good", "-cpu-used", "5", "-row-mt", "1", "-pix_fmt", "yuv420p",
                    "-c:a", "libopus", "-b:a", audioKbps + "k",
                    "-f", "webm", out.toString()));
            FfmpegBridge.Result result = bridge.ffmpeg(args);
            if (!result.success() || !Files.isRegularFile(out)) {
                throw new IllegalArgumentException("ffmpeg-Transkodierung fehlgeschlagen (Exit "
                        + result.exitCode() + (result.timedOut() ? ", Zeitlimit" : "") + "): " + tail(result.output()));
            }
            context.writeArtifact(ARTIFACT_VIDEO, Files.readAllBytes(out));
            String meta = "codec.video=vp9\ncodec.audio=opus\ncontainer=webm\nfps=" + fps
                    + "\nkeyframe.seconds=" + keySeconds + "\nkeyframe.frames=" + gop + "\n";
            context.writeArtifact(ARTIFACT_META, meta.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            deleteQuietly(dir);
        }
    }

    private static String tail(String output) {
        String trimmed = output.trim();
        return trimmed.length() <= 600 ? trimmed : trimmed.substring(trimmed.length() - 600);
    }

    private static void deleteQuietly(Path dir) {
        if (dir == null) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException ignored) {
            // Temporäres Verzeichnis; Aufräumfehler sind unkritisch.
        }
    }
}
