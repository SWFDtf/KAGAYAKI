package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3264}: {@link AssetBudgetLinter} und {@link VJavaLinter} melden Schwellenwert-Überschreitungen
 * präzise mit Diagnosecode {@code ASSET_BUDGET_EXCEEDED}.
 */
class AssetBudgetLinterTest {

    @Test
    void flagsOversizedNonPotTextureUncompressedWavMusicAndLargeUiIcon(@TempDir Path dir) throws IOException {
        writeMinimalProject(dir);
        writePngHeader(dir.resolve("assets/images/bg/huge_non_pot.png"), 4100, 2048);
        writePngHeader(dir.resolve("assets/images/ui/big_icon.png"), 1024, 1024);
        writeWav(dir.resolve("assets/audio/music/theme.wav"), 8000, 12);

        List<VJavaLinter.LintIssue> issues = AssetBudgetLinter.lint(dir);
        assertEquals(3, issues.size(), issues.toString());
        assertTrue(issues.stream().allMatch(i -> AssetBudgetLinter.CODE.equals(i.code())));
        assertTrue(issues.stream().anyMatch(i -> i.sourceFile().endsWith("huge_non_pot.png")
                && i.message().contains("nicht Potenz von Zwei")));
        assertTrue(issues.stream().anyMatch(i -> i.sourceFile().endsWith("big_icon.png")
                && i.message().contains("UI-Icon")));
        assertTrue(issues.stream().anyMatch(i -> i.sourceFile().endsWith("theme.wav")
                && i.message().contains("WAV-Musikdatei")));

        VJavaLinter.LintReport lintReport = VJavaLinter.lint(dir);
        long budgetWarnings = lintReport.issues().stream()
                .filter(i -> AssetBudgetLinter.CODE.equals(i.code())).count();
        assertEquals(3, budgetWarnings, lintReport.issues().toString());
    }

    @Test
    void acceptsCompliantAssetsWithoutBudgetWarnings(@TempDir Path dir) throws IOException {
        writeMinimalProject(dir);
        writePngHeader(dir.resolve("assets/images/bg/normal.png"), 1024, 1024);
        writePngHeader(dir.resolve("assets/images/ui/ok_icon.png"), 64, 64);
        writeWav(dir.resolve("assets/audio/sfx/click.wav"), 8000, 1);

        List<VJavaLinter.LintIssue> issues = AssetBudgetLinter.lint(dir);
        assertEquals(List.of(), issues);
    }

    private static void writeMinimalProject(Path dir) throws IOException {
        ProjectDescriptor.save(dir, ProjectDescriptor.createDefault("BudgetTest"));
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"OK\"\n    return\n",
                StandardCharsets.UTF_8);
    }

    private static void writePngHeader(Path file, int width, int height) throws IOException {
        Files.createDirectories(file.getParent());
        ByteBuffer buf = ByteBuffer.allocate(33).order(ByteOrder.BIG_ENDIAN);
        buf.put(new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        buf.putInt(13);
        buf.put(new byte[] {'I', 'H', 'D', 'R'});
        buf.putInt(width);
        buf.putInt(height);
        buf.put(new byte[] {8, 6, 0, 0, 0});
        buf.putInt(0);
        Files.write(file, buf.array());
    }

    private static void writeWav(Path file, int sampleRate, int seconds) throws IOException {
        Files.createDirectories(file.getParent());
        short[] samples = new short[sampleRate * seconds];
        byte[] wav = AudioDecoder.encodeWav(samples, 1, sampleRate);
        Files.write(file, wav);
    }
}
