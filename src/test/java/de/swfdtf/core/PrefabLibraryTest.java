package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link PrefabLibrary} und {@link PrefabTemplate} ({@code #1705}). */
class PrefabLibraryTest {

    private static final String OLD_COLOR = "#FFAA33";
    private static final String NEW_COLOR = "#3366FF";

    @Test
    void baseColorChangePropagatesToInstancesWithoutOverrideAndKeepsExplicitOverride() {
        PrefabLibrary library = new PrefabLibrary();
        library.put(lanternBase(OLD_COLOR));
        library.put(PrefabTemplate.variant("LaterneRot", "Laterne",
                Map.of("lantern", Map.of("intensity", "2.0"))));
        library.put(PrefabTemplate.variant("LaterneBlau", "LaterneRot", Map.of()));

        assertEquals(OLD_COLOR, library.resolveInstance("Laterne", Map.of()).get("lantern").get("color"));
        assertEquals(OLD_COLOR, library.resolveInstance("LaterneRot", Map.of()).get("lantern").get("color"));

        library.put(lanternBase(NEW_COLOR));

        assertEquals(NEW_COLOR, library.resolveInstance("Laterne", Map.of()).get("lantern").get("color"));
        assertEquals(NEW_COLOR, library.resolveInstance("LaterneRot", Map.of()).get("lantern").get("color"));
        assertEquals(NEW_COLOR, library.resolveInstance("LaterneBlau", Map.of()).get("lantern").get("color"));
        assertEquals(OLD_COLOR, library.resolveInstance("Laterne", Map.of("lantern", Map.of("color", OLD_COLOR)))
                .get("lantern").get("color"), "expliziter Override gleich dem alten Basiswert muss bleiben");
    }

    @Test
    void variantDeltaWinsOverBaseAndSurvivesBaseChange() {
        PrefabLibrary library = new PrefabLibrary();
        library.put(lanternBase(OLD_COLOR));
        library.put(PrefabTemplate.variant("LaterneRot", "Laterne",
                Map.of("lantern", Map.of("intensity", "2.0"))));

        library.put(lanternBase(NEW_COLOR));

        assertEquals("2.0", library.resolve("LaterneRot").get("lantern").get("intensity"));
        assertEquals("1.0", library.resolve("Laterne").get("lantern").get("intensity"));
    }

    @Test
    void groupKeepsAllFourComponentsAfterResolve() {
        PrefabLibrary library = new PrefabLibrary();
        library.put(lanternBase(OLD_COLOR));
        Map<String, Map<String, String>> resolved = library.resolve("Laterne");

        assertEquals(List.of("lantern", "light", "particles", "collider"), List.copyOf(resolved.keySet()));
    }

    @Test
    void unknownBaseIsRejected() {
        PrefabLibrary library = new PrefabLibrary();
        assertThrows(IllegalArgumentException.class,
                () -> library.put(PrefabTemplate.variant("X", "Fehlt", Map.of())));
    }

    @Test
    void overrideOfUnknownNodeIsRejected() {
        PrefabLibrary library = new PrefabLibrary();
        library.put(lanternBase(OLD_COLOR));
        assertThrows(IllegalArgumentException.class, () -> library.put(
                PrefabTemplate.variant("X", "Laterne", Map.of("nichtDa", Map.of("color", "#000000")))));
    }

    @Test
    void inheritanceCycleIsRejected() {
        PrefabLibrary library = new PrefabLibrary();
        library.put(lanternBase(OLD_COLOR));
        library.put(PrefabTemplate.variant("A", "Laterne", Map.of()));
        library.put(PrefabTemplate.variant("B", "A", Map.of()));

        assertThrows(IllegalArgumentException.class,
                () -> library.put(PrefabTemplate.variant("A", "B", Map.of())));
        assertEquals("Laterne", library.get("A").baseId());
    }

    @Test
    void templateRoundTripsThroughJsonWithOverrides() {
        PrefabTemplate variant = PrefabTemplate.variant("LaterneRot", "Laterne",
                Map.of("lantern", Map.of("color", OLD_COLOR, "intensity", "2.0")));

        PrefabTemplate parsed = PrefabTemplate.fromJson(variant.toJson());

        assertEquals(variant, parsed);
        PrefabTemplate base = lanternBase(OLD_COLOR);
        assertEquals(base, PrefabTemplate.fromJson(base.toJson()));
        assertTrue(base.toJson().contains("\"lantern\""));
    }

    @Test
    void brokenJsonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PrefabTemplate.fromJson("{ nicht json"));
        assertThrows(IllegalArgumentException.class, () -> PrefabTemplate.fromJson("{\"nodes\":[]}"));
    }

    private static PrefabTemplate lanternBase(String color) {
        return PrefabTemplate.base("Laterne", List.of(
                new PrefabTemplate.Node("lantern", Map.of("color", color, "intensity", "1.0")),
                new PrefabTemplate.Node("light", Map.of("type", "point", "color", color)),
                new PrefabTemplate.Node("particles", Map.of("emitter", "glow")),
                new PrefabTemplate.Node("collider", Map.of("shape", "box"))));
    }
}
