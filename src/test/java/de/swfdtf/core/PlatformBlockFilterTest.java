package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit-Tests für {@link PlatformBlockFilter} ({@code #5461}); der Bytecode-Beleg liegt in
 * {@code de.swfdtf.parser.PlatformBlockCompileTest}.
 */
class PlatformBlockFilterTest {

    @Test
    void tagsFollowTargetFamilies() {
        assertEquals(Set.of("desktop", "macos"), PlatformBlockFilter.tagsFor("macos-aarch64"));
        assertEquals(Set.of("web"), PlatformBlockFilter.tagsFor("web-wasm32"));
        assertEquals(Set.of("mobile", "android"), PlatformBlockFilter.tagsFor("android-arm64"));
        assertThrows(IllegalArgumentException.class, () -> PlatformBlockFilter.tagsFor(" "));
    }

    @Test
    void sourceWithoutMarkerIsReturnedUntouched() {
        String source = "label start:\n    return\n";
        assertSame(source, PlatformBlockFilter.filter(source, "web-wasm32"));
    }

    @Test
    void nonMatchingBlockIsRemovedAndLineNumbersStayStable() {
        String source = "a\n@platform(desktop) {\n  x\n  y\n}\nb\n";
        String web = PlatformBlockFilter.filter(source, "web-wasm32");
        assertFalse(web.contains("x"));
        assertEquals(source.chars().filter(c -> c == '\n').count(), web.chars().filter(c -> c == '\n').count());
        assertTrue(web.startsWith("a\n"));
        assertTrue(web.endsWith("\nb\n"));
    }

    @Test
    void matchingBlockIsUnwrapped() {
        String web = PlatformBlockFilter.filter("@platform(web, mobile) { keep(); }", "web-wasm32");
        assertEquals(" keep(); ", web);
    }

    @Test
    void bracesInStringsAndCommentsDoNotConfuseMatching() {
        String source = "@platform(desktop) { s(\"}\"); // }\n /* } */ c('}'); t(\"\"\"\n}\n\"\"\"); } after";
        assertEquals("\n\n\n after", PlatformBlockFilter.filter(source, "web-wasm32"));
    }

    @Test
    void nestedBlocksAreResolvedRecursively() {
        String source = "@platform(mobile, desktop) { a @platform(desktop) { b } c }";
        assertEquals(" a  c ", PlatformBlockFilter.filter(source, "android-arm64"));
        assertEquals(" a  b  c ", PlatformBlockFilter.filter(source, "linux-x86_64"));
    }

    @Test
    void markerInsideLiteralIsIgnored() {
        String source = "say(\"@platform(desktop) { x }\");";
        assertEquals(source, PlatformBlockFilter.filter(source, "web-wasm32"));
    }

    @Test
    void malformedBlocksFailWithLineNumber() {
        assertThrows(IllegalArgumentException.class,
                () -> PlatformBlockFilter.filter("@platform { x }", "web-wasm32"));
        assertThrows(IllegalArgumentException.class,
                () -> PlatformBlockFilter.filter("@platform() { x }", "web-wasm32"));
        assertThrows(IllegalArgumentException.class,
                () -> PlatformBlockFilter.filter("@platform(web) x", "web-wasm32"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> PlatformBlockFilter.filter("\n\n@platform(web) { x", "web-wasm32"));
        assertTrue(e.getMessage().contains("Zeile 3"));
    }
}
