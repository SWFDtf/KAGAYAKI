package de.swfdtf.state;

import de.swfdtf.core.PropertyCheck;
import de.swfdtf.core.PropertyCheck.Gen;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3228}: 1 000 generierte Spielstände (Metadaten, Variablenbäume, Inventare, Skriptposition,
 * Backlog, Voice-Bookmark) bestehen {@code deserialize(serialize(s)).equals(s)} über den echten
 * {@link SaveManager} ({@code .ksav}, GZIP-JSON) ohne Datenverlust. Generatoren aus
 * {@link PropertyCheck} (reine Java-Alternative zu {@code jqwik}).
 */
class SaveRoundtripPropertyTest {

    private static final int SAVES = 1_000;
    private static final long SEED = 3228L;

    @TempDir
    Path savesDir;

    /** Skalare Variablenwerte mit exakten Java-Typen. */
    private static Gen<Object> scalar() {
        return PropertyCheck.oneOf(
                PropertyCheck.ints(Integer.MIN_VALUE, Integer.MAX_VALUE),
                PropertyCheck.longs(),
                PropertyCheck.finiteDoubles(),
                PropertyCheck.booleans(),
                PropertyCheck.strings());
    }

    /** Variablenbaum: verschachtelte Maps und Listen bis Tiefe 3. */
    private static Gen<Object> value(int depth) {
        if (depth == 0) {
            return scalar();
        }
        Gen<Object> child = value(depth - 1);
        return (r, s) -> {
            return switch (r.nextInt(6)) {
                case 0 -> PropertyCheck.listOf(child, 6).generate(r, s);
                case 1 -> PropertyCheck.mapOf(PropertyCheck.strings(), child, 6).generate(r, s);
                default -> scalar().generate(r, s);
            };
        };
    }

    /** Inventar: Item-Kennung → Anzahl, plus Ausrüstungsliste. */
    private static Gen<Map<String, Object>> inventory() {
        return (r, s) -> {
            Map<String, Object> inv = new LinkedHashMap<>();
            inv.put("items", PropertyCheck.mapOf(PropertyCheck.strings().map(k -> "item." + k),
                    PropertyCheck.ints(0, 999), 20).generate(r, s));
            inv.put("equipped", PropertyCheck.listOf(PropertyCheck.strings(), 4).generate(r, s));
            inv.put("gold", PropertyCheck.longs().generate(r, s));
            return inv;
        };
    }

    private static Gen<SaveSlotData> saveState(AtomicInteger slotCounter) {
        Gen<String> text = PropertyCheck.strings();
        Gen<Map<String, Object>> variables = PropertyCheck.mapOf(text, value(3), 12);
        return (r, s) -> {
            String slotId = "slot_" + slotCounter.incrementAndGet();
            Map<String, Object> vars = new LinkedHashMap<>(variables.generate(r, s));
            vars.put("inventory", inventory().generate(r, s));
            byte[] thumbnail = new byte[r.nextInt(64)];
            r.nextBytes(thumbnail);
            SaveSlotData.SaveMetadata meta = new SaveSlotData.SaveMetadata(slotId,
                    PropertyCheck.nullable(text, 4).generate(r, s),
                    Instant.ofEpochSecond(r.nextLong(0, 4_000_000_000L), r.nextInt(1_000_000_000)),
                    "label_" + text.generate(r, s), text.generate(r, s),
                    Math.abs(PropertyCheck.finiteDoubles().generate(r, s)), text.generate(r, s),
                    r.nextInt(0, 512), r.nextInt(0, 512), thumbnail);
            List<SaveSlotData.SavedStackFrame> stack = new ArrayList<>();
            for (int i = r.nextInt(4); i > 0; i--) {
                stack.add(new SaveSlotData.SavedStackFrame(text.generate(r, s), r.nextInt(10_000),
                        r.nextBoolean()));
            }
            SaveSlotData.SavedScriptPosition position = r.nextInt(5) == 0 ? null
                    : new SaveSlotData.SavedScriptPosition(text.generate(r, s), r.nextInt(100_000), stack,
                    "RUNNING", PropertyCheck.nullable(text, 3).generate(r, s), text.generate(r, s),
                    text.generate(r, s), r.nextBoolean(), PropertyCheck.listOf(text, 5).generate(r, s),
                    PropertyCheck.nullable(text, 2).generate(r, s), null);
            List<HistoryLog.HistoryEntry> history = new ArrayList<>();
            for (int i = r.nextInt(Math.min(s, 8) + 1); i > 0; i--) {
                history.add(new HistoryLog.HistoryEntry(r.nextLong(), r.nextLong(), text.generate(r, s),
                        text.generate(r, s), "#" + Integer.toHexString(r.nextInt(0x1000000)), text.generate(r, s),
                        PropertyCheck.nullable(text, 2).generate(r, s),
                        Instant.ofEpochSecond(r.nextLong(0, 4_000_000_000L), r.nextInt(1_000_000_000))));
            }
            SaveSlotData.SavedVoiceBookmark voice = r.nextBoolean() ? null
                    : new SaveSlotData.SavedVoiceBookmark("voice/" + text.generate(r, s) + ".ogg",
                    r.nextDouble(0, 3600));
            return new SaveSlotData(meta, vars, position, history, voice);
        };
    }

    @Test
    void thousandGeneratedSaveStatesSurviveSerializeDeserializeRoundtripLosslessly() {
        SaveManager manager = new SaveManager(savesDir);
        AtomicInteger slots = new AtomicInteger();
        AtomicInteger nestedValues = new AtomicInteger();
        int passed = PropertyCheck.forAll(SEED, SAVES, saveState(slots), state -> {
            try {
                String slot = state.metadata().slotId();
                manager.saveSlot(slot, state);
                SaveSlotData loaded = manager.loadSlot(slot);
                assertEquals(state, loaded);
                state.variables().values().stream().filter(v -> v instanceof Map || v instanceof List)
                        .forEach(v -> nestedValues.incrementAndGet());
                return state.equals(loaded);
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        });
        assertEquals(SAVES, passed);
        assertEquals(SAVES, slots.get());
        // Plausibilität des Generators: viele verschachtelte Variablenbäume (Inventar zählt je Stand mit).
        assertTrue(nestedValues.get() > 2 * SAVES, "verschachtelte Werte: " + nestedValues.get());
    }

    @Test
    void propertyCheckReportsReproducibleCounterexample() {
        PropertyCheck.PropertyFailure failure = assertThrows(PropertyCheck.PropertyFailure.class,
                () -> PropertyCheck.forAll(7L, 500, PropertyCheck.ints(0, 1000), n -> n < 900));
        PropertyCheck.PropertyFailure again = assertThrows(PropertyCheck.PropertyFailure.class,
                () -> PropertyCheck.forAll(7L, 500, PropertyCheck.ints(0, 1000), n -> n < 900));
        assertEquals(failure.attempt(), again.attempt());
        assertEquals(failure.counterexample(), again.counterexample());
        assertEquals(7L, failure.seed());
    }
}
