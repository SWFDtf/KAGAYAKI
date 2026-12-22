package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #2838}: Der {@code --dry-run}-Aufruf erzeugt ein valides {@code .itch.toml} und prüft es
 * mit {@code butler validate} ohne Fehler. Das echte {@code butler}-Programm liegt in dieser Umgebung nicht vor; der
 * Prozesstest nutzt daher ein Shell-Skript als {@code butler}-Ersatz, das {@code validate} nachbildet.
 */
class ItchPushAdapterTest {

    @TempDir
    Path work;

    private static String run(ItchPushAdapter adapter, int expectedExit, String... args) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int exit = adapter.run(args, new PrintStream(bytes, true, StandardCharsets.UTF_8));
        String text = bytes.toString(StandardCharsets.UTF_8);
        assertEquals(expectedExit, exit, text);
        return text;
    }

    @Test
    void channelsAreDerivedFromBuildTargets() {
        assertEquals("win-x64", ItchChannel.fromTriple("windows-x86_64").name());
        assertEquals("win-x64", ItchChannel.fromTriple("win-x64").name());
        assertEquals("win-arm64", ItchChannel.fromTriple("windows-arm64").name());
        assertEquals("osx-universal", ItchChannel.fromTriple("macos-arm64").name());
        assertEquals("osx-universal", ItchChannel.of("Mac OS X", "x86_64").name());
        assertEquals("linux-x64", ItchChannel.fromTriple("linux-x64").name());
        assertEquals("linux-x64", ItchChannel.of("Linux", "amd64").name());
        assertEquals("linux-arm64", ItchChannel.of("Linux", "aarch64").name());
        assertEquals("windows", ItchChannel.fromTriple("windows-x64").platform());
        assertThrows(IllegalArgumentException.class, () -> ItchChannel.fromTriple("web-wasm32"));
        assertThrows(IllegalArgumentException.class, () -> ItchChannel.fromTriple("nonsense"));
        assertFalse(ItchChannel.host().name().isBlank());
    }

    @Test
    void generatedManifestIsValidAndDetectsBrokenOnes() throws IOException {
        Files.writeString(work.resolve("KAGAYAKI.exe"), "x");
        String toml = ItchManifest.generate(ItchChannel.fromTriple("windows-x64"), "KAGAYAKI.exe");
        assertTrue(toml.contains("[[actions]]") && toml.contains("path = \"KAGAYAKI.exe\""), toml);
        assertEquals(List.of(), ItchManifest.validate(toml, work));
        assertEquals(List.of(), ItchManifest.validate(toml, null));

        assertFalse(ItchManifest.validate("", null).isEmpty());
        assertFalse(ItchManifest.validate("[[actions]]\nname = \"play\"\n", null).isEmpty());
        assertFalse(ItchManifest.validate("[[actions]]\nname = play\npath = \"a\"\n", null).isEmpty());
        assertFalse(ItchManifest.validate("[[actions]]\nname = \"p\"\npath = \"../a\"\n", null).isEmpty());
        assertFalse(ItchManifest.validate("[[actions]]\nname = \"p\"\npath = \"missing.exe\"\n", work).isEmpty());
        assertFalse(ItchManifest.validate("[[actions]]\nname = \"p\"\npath = \"a\"\nplatform = \"beos\"\n", null)
                .isEmpty());
        assertFalse(ItchManifest.validate("[[actions]]\nname = \"p\"\npath = \"a\"\n[[actions]]\nname = \"p\"\n"
                + "path = \"b\"\n", null).isEmpty());
        assertFalse(ItchManifest.validate("name = \"p\"\n", null).isEmpty());
        assertFalse(ItchManifest.validate("[[actions]]\nname = \"p\"\npath = \"a\"\nsandbox = yes\n", null).isEmpty());
        assertThrows(IllegalArgumentException.class,
                () -> ItchManifest.generate(ItchChannel.fromTriple("linux-x64"), "/abs"));
    }

    @Test
    void dryRunWritesValidManifestAndRunsButlerValidateWithoutPushing() throws IOException {
        Files.writeString(work.resolve("game.AppImage"), "x");
        List<List<String>> calls = new ArrayList<>();
        ItchPushAdapter adapter = new ItchPushAdapter(arguments -> {
            calls.add(arguments);
            if (arguments.get(0).equals("validate")) {
                String toml = Files.readString(work.resolve(".itch.toml"));
                return new ItchPushAdapter.ButlerResult(ItchManifest.validate(toml, work).isEmpty() ? 0 : 1, "ok\n");
            }
            throw new AssertionError("Push im Dry-Run: " + arguments);
        });
        String out = run(adapter, 0, "--dry-run", "--dir", work.toString(), "--launch", "game.AppImage", "--user",
                "swfd", "--game", "kagayaki", "--target", "linux-x64", "--version", "1.2.3");
        assertEquals(1, calls.size());
        assertEquals(List.of("validate", work.toString()), calls.get(0));
        assertTrue(out.contains("[dry-run] butler push " + work + " swfd/kagayaki:linux-x64 --userversion 1.2.3"), out);
        String toml = Files.readString(work.resolve(".itch.toml"));
        assertTrue(toml.contains("platform = \"linux\""));
        assertEquals(List.of(), ItchManifest.validate(toml, work));
    }

    @Test
    void realPushRunsAfterSuccessfulValidationAndPropagatesFailures() throws IOException {
        Files.writeString(work.resolve("KAGAYAKI.exe"), "x");
        List<List<String>> calls = new ArrayList<>();
        ItchPushAdapter ok = new ItchPushAdapter(arguments -> {
            calls.add(arguments);
            return new ItchPushAdapter.ButlerResult(0, "");
        });
        run(ok, 0, "--dir", work.toString(), "--launch", "KAGAYAKI.exe", "--user", "u", "--game", "g",
                "--target", "windows-x64");
        assertEquals(List.of("push", work.toString(), "u/g:win-x64"), calls.get(1));

        ItchPushAdapter invalid = new ItchPushAdapter(arguments -> new ItchPushAdapter.ButlerResult(1, "kaputt\n"));
        assertTrue(run(invalid, 2, "--dir", work.toString(), "--launch", "KAGAYAKI.exe", "--user", "u", "--game",
                "g", "--target", "windows-x64").contains("kaputt"));
        ItchPushAdapter missing = new ItchPushAdapter(arguments -> {
            throw new IOException("butler: not found");
        });
        run(missing, 3, "--dir", work.toString(), "--launch", "KAGAYAKI.exe", "--user", "u", "--game", "g");
    }

    @Test
    void invalidArgumentsAreRejected() {
        ItchPushAdapter adapter = new ItchPushAdapter(arguments -> {
            throw new AssertionError("butler darf nicht laufen");
        });
        run(adapter, 1);
        run(adapter, 1, "--bogus");
        run(adapter, 1, "--dir");
        run(adapter, 1, "--dir", work.toString(), "--launch", "missing.exe", "--user", "u", "--game", "g");
        run(adapter, 1, "--dir", work.toString(), "--launch", "a", "--user", "u/../x", "--game", "g");
        run(adapter, 1, "--dir", work.toString(), "--launch", "a", "--user", "u", "--game", "g", "--target",
                "web-wasm32");
    }

    @Test
    void dryRunWorksWithAnExternalButlerProcess() throws Exception {
        assumeTrue(!System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("win"), "Shell-Skript");
        Path fakeButler = work.resolve("butler");
        Files.writeString(fakeButler, """
                #!/bin/sh
                # Ersatz für 'butler validate <dir>': prüft Existenz und Grundstruktur von .itch.toml
                [ "$1" = "validate" ] || { echo "unerwartet: $*"; exit 9; }
                grep -q '^\\[\\[actions\\]\\]' "$2/.itch.toml" || { echo "keine actions"; exit 1; }
                grep -q '^path = ' "$2/.itch.toml" || { echo "kein path"; exit 1; }
                echo "validate ok"
                """);
        Files.setPosixFilePermissions(fakeButler, PosixFilePermissions.fromString("rwxr-xr-x"));
        Path build = Files.createDirectory(work.resolve("build"));
        Files.writeString(build.resolve("KAGAYAKI.exe"), "x");
        ItchPushAdapter adapter = new ItchPushAdapter(ItchPushAdapter.processClient(fakeButler.toString()));
        String out = run(adapter, 0, "--dry-run", "--dir", build.toString(), "--launch", "KAGAYAKI.exe", "--user",
                "swfd", "--game", "kagayaki", "--target", "windows-x86_64");
        assertTrue(out.contains("validate ok"), out);
        assertTrue(out.contains("swfd/kagayaki:win-x64"), out);
        ItchPushAdapter notFound = new ItchPushAdapter(ItchPushAdapter.processClient(work.resolve("nope").toString()));
        run(notFound, 3, "--dry-run", "--dir", build.toString(), "--launch", "KAGAYAKI.exe", "--user", "u",
                "--game", "g");
    }
}
