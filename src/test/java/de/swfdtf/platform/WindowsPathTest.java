package de.swfdtf.platform;

import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prüft Langpfad- und Unicode-Pfadunterstützung ({@code #5432}).
 */
class WindowsPathTest {

    private static final String JAPANESE = "ゲーム";
    private static final String EMOJI = "🎮✨";

    /** Baut {@code C:\ゲーム\…} mit mindestens der gewünschten Länge aus Segmenten mit Japanisch und Emoji. */
    private static String longWindowsPath(int minLength) {
        StringBuilder path = new StringBuilder("C:\\" + JAPANESE);
        int i = 0;
        while (path.length() < minLength) {
            path.append('\\').append(i++ % 2 == 0 ? "プロジェクト" : EMOJI).append("_segment").append(i);
        }
        return path.toString();
    }

    @Test
    void longJapaneseAndEmojiPathGetsExtendedPrefixAndKeepsEveryCharacter() {
        String path = longWindowsPath(300);
        assertTrue(path.length() >= 300);
        assertTrue(path.startsWith("C:\\ゲーム\\"));
        String extended = WindowsLongPath.toExtended(path);
        assertEquals("\\\\?\\" + path, extended);
        assertTrue(extended.codePoints().anyMatch(cp -> cp == 0x1F3AE), "Emoji bleibt als Codepunkt erhalten");
    }

    @Test
    void shortExtendedAndRelativePathsStayUnchanged() {
        assertEquals("C:\\ゲーム\\a", WindowsLongPath.toExtended("C:\\ゲーム\\a"));
        String prefixed = "\\\\?\\" + longWindowsPath(300);
        assertEquals(prefixed, WindowsLongPath.toExtended(prefixed));
        String relative = "a\\".repeat(200);
        assertEquals(relative, WindowsLongPath.toExtended(relative));
    }

    @Test
    void normalizesSeparatorsDotsAndUncBeforePrefixing() {
        String messy = "C:/ゲーム//x/./y/../" + "z".repeat(260);
        assertEquals("\\\\?\\C:\\ゲーム\\x\\" + "z".repeat(260), WindowsLongPath.toExtended(messy));
        String unc = "\\\\server\\share\\" + "d\\".repeat(130) + "f";
        assertTrue(unc.length() >= 260);
        assertTrue(WindowsLongPath.toExtended(unc).startsWith("\\\\?\\UNC\\server\\share\\d\\"));
    }

    @Test
    void thresholdIsExactlyMaxPath() {
        String shortPath = "C:\\" + "a".repeat(256);
        String limit = "C:\\" + "a".repeat(257);
        assertEquals(259, shortPath.length());
        assertEquals(shortPath, WindowsLongPath.toExtended(shortPath));
        assertEquals(260, limit.length());
        assertEquals("\\\\?\\" + limit, WindowsLongPath.toExtended(limit));
    }

    @Test
    void opensProjectInJapaneseEmojiFolderWith300CharacterPath(@TempDir Path temp) throws IOException {
        Path dir = temp;
        int i = 0;
        while (dir.toAbsolutePath().toString().length() < 300) {
            dir = dir.resolve(i++ % 2 == 0 ? "ゲーム_プロジェクト" : "🎮✨_assets" + i);
        }
        Path forIo = WindowsLongPath.forIo(dir);
        Files.createDirectories(forIo);
        ProjectDescriptor descriptor = ProjectDescriptor.createDefault("Ünïcode ゲーム 🎮");
        ProjectDescriptor.save(forIo, descriptor);
        ProjectDescriptor loaded = ProjectDescriptor.load(forIo);
        assertEquals("Ünïcode ゲーム 🎮", loaded.getTitle());
        assertTrue(dir.toAbsolutePath().toString().length() >= 300);
        assertFalse(forIo.toString().isEmpty());
    }

    @Test
    void onWindowsHostThePrefixedPathOpensTheProject(@TempDir Path temp) throws IOException {
        assumeTrue(File.separatorChar == '\\', "nur auf Windows");
        Path dir = temp.resolve("ゲーム");
        while (dir.toString().length() < 300) {
            dir = dir.resolve("プロジェクト_🎮");
        }
        Path forIo = WindowsLongPath.forIo(dir);
        assertTrue(forIo.toString().startsWith("\\\\?\\"));
        Files.createDirectories(forIo);
        ProjectDescriptor.save(forIo, ProjectDescriptor.createDefault("Langpfad"));
        assertEquals("Langpfad", ProjectDescriptor.load(forIo).getTitle());
    }
}
