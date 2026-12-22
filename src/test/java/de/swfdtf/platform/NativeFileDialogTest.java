package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prüft {@link NativeFileDialog} und {@link FileDialogFilter} ({@code #5454}). Die Dialogprozesse selbst werden
 * durch einen Prozessstarter ersetzt; auf macOS wird das erzeugte AppleScript zusätzlich mit {@code osacompile}
 * übersetzt.
 */
class NativeFileDialogTest {

    private record Capture(List<List<String>> commands, NativeFileDialog.ProcessResult result) {
        NativeFileDialog.Runner runner() {
            return command -> {
                commands.add(command);
                return result;
            };
        }
    }

    private static Capture capture(int exit, String out) {
        return new Capture(new ArrayList<>(), new NativeFileDialog.ProcessResult(exit, out));
    }

    @Test
    void filterAcceptsOnlyVJavaFilesCaseInsensitive() {
        FileDialogFilter f = FileDialogFilter.VJAVA;
        assertEquals(List.of("vjava"), f.extensions());
        assertTrue(f.accepts("main.vjava"));
        assertTrue(f.accepts("MAIN.VJAVA"));
        assertFalse(f.accepts("main.txt"));
        assertThrows(IllegalArgumentException.class, () -> new FileDialogFilter("x", List.of("vjava")));
    }

    @Test
    void macDialogCarriesTheVJavaFilter() throws IOException {
        Capture c = capture(0, "/Users/a/main.vjava\n");
        NativeFileDialog d = new NativeFileDialog(NativeFileDialog.Os.MACOS, c.runner(), t -> false);
        Optional<Path> chosen = d.openFile("Import \"Skript\"", Path.of("/Users/a"), FileDialogFilter.VJAVA);
        assertEquals(Optional.of(Path.of("/Users/a/main.vjava")), chosen);
        List<String> cmd = c.commands().get(0);
        assertEquals("osascript", cmd.get(0));
        assertTrue(cmd.get(2).contains("choose file with prompt \"Import \\\"Skript\\\"\""), cmd.get(2));
        assertTrue(cmd.get(2).contains("of type {\"vjava\"}"), cmd.get(2));
        assertTrue(cmd.get(2).contains("default location POSIX file \"/Users/a\""), cmd.get(2));
    }

    @Test
    void generatedAppleScriptCompilesOnMacOs() throws Exception {
        assumeTrue(NativeFileDialog.Os.current() == NativeFileDialog.Os.MACOS
                && Files.isExecutable(Path.of("/usr/bin/osacompile")), "nur macOS");
        Capture c = capture(0, "");
        NativeFileDialog d = new NativeFileDialog(NativeFileDialog.Os.MACOS, c.runner(), t -> false);
        Path out = Files.createTempFile("kgy-dialog", ".scpt");
        try {
            for (List<String> cmd : List.of(
                    d.openCommand("Import", Path.of("/tmp"), FileDialogFilter.VJAVA),
                    d.openCommand("Import", null, null))) {
                Process p = new ProcessBuilder("/usr/bin/osacompile", "-e", cmd.get(2), "-o", out.toString())
                        .redirectErrorStream(true).start();
                String log = new String(p.getInputStream().readAllBytes());
                assertTrue(p.waitFor(30, TimeUnit.SECONDS));
                assertEquals(0, p.exitValue(), log);
            }
        } finally {
            Files.deleteIfExists(out);
        }
    }

    @Test
    void windowsDialogUsesFormsDialogWithFilter() throws IOException {
        Capture c = capture(0, "C:\\Spiele\\main.vjava");
        NativeFileDialog d = new NativeFileDialog(NativeFileDialog.Os.WINDOWS, c.runner(), t -> false);
        d.openFile("Import", Path.of("C:\\Spiele"), FileDialogFilter.VJAVA);
        List<String> cmd = c.commands().get(0);
        assertEquals("powershell", cmd.get(0));
        assertTrue(cmd.contains("-STA"));
        String ps = cmd.get(cmd.size() - 1);
        assertTrue(ps.contains("System.Windows.Forms.OpenFileDialog"), ps);
        assertTrue(ps.contains("$d.Filter = 'vJava-Skripte (*.vjava)|*.vjava'"), ps);
        assertTrue(ps.contains("$d.Title = 'Import'"), ps);
    }

    @Test
    void windowsEscapesSingleQuotesInTitle() throws IOException {
        Capture c = capture(0, "");
        NativeFileDialog d = new NativeFileDialog(NativeFileDialog.Os.WINDOWS, c.runner(), t -> false);
        d.openFile("Karl's Skript", null, null);
        assertTrue(c.commands().get(0).get(4).contains("'Karl''s Skript'"));
    }

    @Test
    void linuxPrefersZenityThenKdialogAndFailsWithoutBoth() throws IOException {
        Capture c = capture(0, "/home/a/main.vjava\n");
        NativeFileDialog zenity = new NativeFileDialog(NativeFileDialog.Os.LINUX, c.runner(), t -> true);
        zenity.openFile("Import", Path.of("/home/a"), FileDialogFilter.VJAVA);
        List<String> z = c.commands().get(0);
        assertEquals("zenity", z.get(0));
        assertTrue(z.contains("--file-filter=vJava-Skripte | *.vjava"), z.toString());

        NativeFileDialog kde = new NativeFileDialog(NativeFileDialog.Os.LINUX, c.runner(), t -> t.equals("kdialog"));
        kde.openFile("Import", Path.of("/home/a"), FileDialogFilter.VJAVA);
        List<String> k = c.commands().get(1);
        assertEquals("kdialog", k.get(0));
        assertTrue(k.contains("*.vjava|vJava-Skripte"), k.toString());

        NativeFileDialog none = new NativeFileDialog(NativeFileDialog.Os.LINUX, c.runner(), t -> false);
        assertThrows(IOException.class, () -> none.openFile("Import", null, null));
    }

    @Test
    void cancelIsEmptyAndOtherFailuresAreErrors() throws IOException {
        NativeFileDialog cancelled = new NativeFileDialog(NativeFileDialog.Os.LINUX,
                capture(1, "").runner(), t -> true);
        assertEquals(Optional.empty(), cancelled.openFile("x", null, null));
        NativeFileDialog broken = new NativeFileDialog(NativeFileDialog.Os.LINUX,
                capture(127, "").runner(), t -> true);
        assertThrows(IOException.class, () -> broken.openFile("x", null, null));
    }

    @Test
    void osFamilyIsDerivedFromOsName() {
        assertEquals(NativeFileDialog.Os.MACOS, NativeFileDialog.Os.of("Mac OS X"));
        assertEquals(NativeFileDialog.Os.WINDOWS, NativeFileDialog.Os.of("Windows 11"));
        assertEquals(NativeFileDialog.Os.LINUX, NativeFileDialog.Os.of("Linux"));
    }
}
