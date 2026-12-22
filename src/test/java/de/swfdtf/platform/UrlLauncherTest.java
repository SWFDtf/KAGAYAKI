package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #5505}: Whitelist und Kommandobau (der Browser selbst wird im Test nicht gestartet). */
class UrlLauncherTest {

    private final List<List<String>> started = new ArrayList<>();

    private UrlLauncher launcher(HostOs os) {
        return new UrlLauncher(os, UrlLauncher.DEFAULT_SCHEMES, started::add);
    }

    @Test
    void rejectsEverythingOutsideTheWhitelist() {
        String[] urls = {
            "file:///etc/passwd", "FILE:///etc/passwd", "javascript:alert(1)", "http://example.org", "vbscript:x",
            "https:", "https:/ohne-host", "example.org", "  ", "ht tps://a", null};
        for (String url : urls) {
            assertThrows(SecurityException.class, () -> launcher(HostOs.MACOS).open(url), String.valueOf(url));
        }
        assertTrue(started.isEmpty());
    }

    @Test
    void httpsStartsTheSystemOpenerWithoutShell() {
        String url = "https://example.org/a?b=1&c=%20;rm";
        assertTrue(launcher(HostOs.MACOS).open(url));
        assertTrue(launcher(HostOs.LINUX).open("HTTPS://example.org"));
        assertTrue(launcher(HostOs.WINDOWS).open(url));
        assertEquals(List.of("/usr/bin/open", url), started.get(0));
        assertEquals(List.of("xdg-open", "HTTPS://example.org"), started.get(1));
        assertEquals(List.of("rundll32", "url.dll,FileProtocolHandler", url), started.get(2));
        assertFalse(launcher(HostOs.OTHER).open(url));
        assertFalse(new UrlLauncher(HostOs.MACOS, UrlLauncher.DEFAULT_SCHEMES, command -> {
            throw new IOException("kein Öffner");
        }).open(url));
    }
}
