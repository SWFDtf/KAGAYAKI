package de.swfdtf.assets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Belegt {@code #5638}: MOV wird über die FFmpeg-Brücke als VP9/WebM mit Opus importiert, Keyframes im 2-s-Raster. */
class VideoImporterTest {

    private final FfmpegBridge ffmpeg = FfmpegBridge.discover();

    private Path makeMov(Path dir, String rate, int seconds) {
        Path mov = dir.resolve("source-" + rate.replace('/', '_') + ".mov");
        FfmpegBridge.Result result = ffmpeg.ffmpeg(List.of("-f", "lavfi", "-i",
                "testsrc2=size=160x120:rate=" + rate, "-f", "lavfi", "-i", "sine=frequency=440:sample_rate=48000",
                "-t", Integer.toString(seconds), "-c:v", "mpeg4", "-q:v", "5", "-c:a", "aac", mov.toString()));
        assertTrue(result.success(), result.output());
        return mov;
    }

    private void assumeToolchain() {
        assumeTrue(ffmpeg.isAvailable(), "ffmpeg/ffprobe nicht verfügbar");
        assumeTrue(ffmpeg.hasEncoder("libvpx-vp9") && ffmpeg.hasEncoder("libopus"),
                "ffmpeg ohne libvpx-vp9/libopus");
    }

    @Test
    void movBecomesPlayableVp9WebmWithKeyframesExactlyEveryTwoSeconds(@TempDir Path dir) throws IOException {
        assumeToolchain();
        Path mov = makeMov(dir, "25", 7);
        VideoImporter importer = new VideoImporter(ffmpeg);
        ImportResult result = AssetImporter.execute(importer, AssetGuid.newGuid(), Files.readAllBytes(mov),
                ImportSettings.EMPTY);
        Path webm = dir.resolve("out.webm");
        Files.write(webm, result.artifacts().get(VideoImporter.ARTIFACT_VIDEO));

        FfmpegBridge.Result codecs = ffmpeg.ffprobe(List.of("-v", "error", "-show_entries", "stream=codec_name",
                "-of", "csv=p=0", webm.toString()));
        assertTrue(codecs.output().contains("vp9") && codecs.output().contains("opus"), codecs.output());
        FfmpegBridge.Result container = ffmpeg.ffprobe(List.of("-v", "error", "-show_entries", "format=format_name",
                "-of", "csv=p=0", webm.toString()));
        assertTrue(container.output().contains("webm"), container.output());

        FfmpegBridge.Result decode = ffmpeg.ffmpeg(List.of("-v", "error", "-i", webm.toString(), "-f", "null", "-"));
        assertTrue(decode.success() && decode.output().isBlank(), "Wiedergabe-/Dekodierfehler: " + decode.output());

        List<Double> keyframes = ffmpeg.keyframeTimes(webm);
        assertEquals(List.of(0.0, 2.0, 4.0, 6.0), keyframes, "Keyframes müssen exakt im 2-s-Raster liegen");
        assertEquals(25.0, ffmpeg.frameRate(webm), 1e-9);
    }

    @Test
    void ntscSourceIsRoundedToConstantRateSoGridStaysExact(@TempDir Path dir) throws IOException {
        assumeToolchain();
        Path mov = makeMov(dir, "30000/1001", 6);
        ImportResult result = AssetImporter.execute(new VideoImporter(ffmpeg), AssetGuid.newGuid(),
                Files.readAllBytes(mov), ImportSettings.of(Map.of(VideoImporter.KEY_CRF, "40")));
        Path webm = dir.resolve("ntsc.webm");
        Files.write(webm, result.artifacts().get(VideoImporter.ARTIFACT_VIDEO));
        assertEquals(List.of(0.0, 2.0, 4.0), ffmpeg.keyframeTimes(webm));
        assertTrue(new String(result.artifacts().get(VideoImporter.ARTIFACT_META)).contains("fps=30"));
    }

    @Test
    void invalidSettingsAndBrokenSourceAreRejected() {
        assumeToolchain();
        VideoImporter importer = new VideoImporter(ffmpeg);
        assertThrows(IllegalArgumentException.class,
                () -> AssetImporter.execute(importer, AssetGuid.newGuid(), new byte[] {1, 2, 3},
                        ImportSettings.of(Map.of(VideoImporter.KEY_CRF, "99"))));
        assertThrows(IllegalArgumentException.class,
                () -> AssetImporter.execute(importer, AssetGuid.newGuid(), new byte[] {1, 2, 3, 4, 5, 6, 7, 8},
                        ImportSettings.EMPTY));
    }

    @Test
    void missingFfmpegIsReportedWithoutStartingProcesses() {
        FfmpegBridge none = new FfmpegBridge(null, null, Duration.ofSeconds(1));
        assertFalse(none.isAvailable());
        assertThrows(IllegalStateException.class,
                () -> AssetImporter.execute(new VideoImporter(none), AssetGuid.newGuid(), new byte[] {1},
                        ImportSettings.EMPTY));
    }
}
