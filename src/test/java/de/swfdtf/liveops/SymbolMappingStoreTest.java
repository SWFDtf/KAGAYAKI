package de.swfdtf.liveops;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #5831}: Obfuskierter Release-Stacktrace wird über die Build-ID mit Originalklassennamen angezeigt.
 */
class SymbolMappingStoreTest {

    private static final String MAPPING = """
            de.swfdtf.gameplay.Combat -> a.b:
                int hp -> a
                1:3:void attack(int):40:42 -> c
                4:6:void heal() -> d
            de.swfdtf.core.Engine -> x:
                void start() -> run
            """;

    private static final String RELEASE_STACK = """
            java.lang.IllegalStateException: Waffe fehlt
            \tat a.b.c(SourceFile:41)
            \tat x.run(SourceFile:10)
            \tat java.base/java.util.ArrayList.get(ArrayList.java:7)
            Caused by: x.y.Unbekannt: nicht gemappt
            """;

    @TempDir
    Path tmp;

    @Test
    void obfuscatedReleaseStackShowsOriginalClassNames() throws Exception {
        SymbolMappingStore store = new SymbolMappingStore(tmp);
        store.upload("release-1.0.0-42", MAPPING);

        Optional<String> symbolic = store.symbolicate("release-1.0.0-42", RELEASE_STACK);

        assertTrue(symbolic.isPresent());
        String text = symbolic.get();
        assertTrue(text.contains("\tat de.swfdtf.gameplay.Combat.attack(SourceFile:41)"), text);
        assertTrue(text.contains("\tat de.swfdtf.core.Engine.start(SourceFile:10)"), text);
        assertFalse(text.contains("a.b.c("), "obfuskierter Name darf nicht übrig bleiben: " + text);
        assertTrue(text.contains("java.base/java.util.ArrayList.get"), "Bibliotheksframe bleibt: " + text);
        assertTrue(text.contains("Caused by: x.y.Unbekannt"), "nicht gemappte Klassen bleiben: " + text);
    }

    @Test
    void unknownBuildYieldsNoSymbolisation() throws Exception {
        SymbolMappingStore store = new SymbolMappingStore(tmp);
        assertEquals(Optional.empty(), store.symbolicate("nie-hochgeladen", RELEASE_STACK));
    }

    @Test
    void mappingsAreKeptPerBuild() throws Exception {
        SymbolMappingStore store = new SymbolMappingStore(tmp);
        store.upload("build-a", MAPPING);
        assertTrue(store.hasBuild("build-a"));
        assertFalse(store.hasBuild("build-b"));
        assertEquals(Optional.empty(), store.symbolicate("build-b", RELEASE_STACK));
    }

    @Test
    void invalidBuildIdAndEmptyMappingAreRejected() {
        SymbolMappingStore store = new SymbolMappingStore(tmp);
        assertThrows(IllegalArgumentException.class, () -> store.upload("../evil", MAPPING));
        assertThrows(IllegalArgumentException.class, () -> store.upload("build-x", "kein Mapping\n"));
    }
}
