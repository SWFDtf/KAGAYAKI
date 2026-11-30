package de.swfdtf.core;

import de.swfdtf.core.ChordResolver.Event;
import de.swfdtf.core.ChordResolver.Kind;
import de.swfdtf.core.ChordResolver.Policy;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanztests für die Chord-Disambiguierung ({@code #2432}). */
class ChordResolverTest {

    private static final long MS = 1_000_000L;

    @Test
    void aAndBTwentyMillisecondsApartFireExactlyTheChord() {
        ChordResolver resolver = new ChordResolver().addChord("A+B", List.of("A", "B"), Policy.HOLD);
        List<Event> all = new ArrayList<>();
        all.addAll(resolver.press("A", 0));
        for (long t = 1; t < 20; t++) {
            all.addAll(resolver.poll(t * MS));
        }
        all.addAll(resolver.press("B", 20 * MS));
        for (long t = 21; t <= 200; t++) {
            all.addAll(resolver.poll(t * MS));
        }
        all.addAll(resolver.release("A", 210 * MS));
        all.addAll(resolver.release("B", 211 * MS));
        assertEquals(List.of(new Event(Kind.FIRE, "A+B", 20 * MS)), all);
    }

    @Test
    void singleAFiresCleanlyAfterThirtyThreeMilliseconds() {
        ChordResolver resolver = new ChordResolver().addChord("A+B", List.of("A", "B"), Policy.HOLD);
        assertEquals(List.of(), resolver.press("A", 0));
        assertEquals(List.of(), resolver.poll(32 * MS), "innerhalb des 32-ms-Fensters noch zurückgehalten");
        assertEquals(List.of(new Event(Kind.FIRE, "A", 33 * MS)), resolver.poll(33 * MS));
        List<Event> later = new ArrayList<>();
        for (long t = 34; t <= 200; t++) {
            later.addAll(resolver.poll(t * MS));
        }
        // B nach Ablauf des Fensters bildet keinen Chord mehr.
        later.addAll(resolver.press("B", 210 * MS));
        later.addAll(resolver.release("A", 220 * MS));
        assertEquals(List.of(), later);
        assertEquals(List.of(new Event(Kind.FIRE, "B", 243 * MS)), resolver.poll(243 * MS));
    }

    @Test
    void speculativePolicyFiresImmediatelyAndCancelsOnChord() {
        ChordResolver resolver = new ChordResolver().addChord("L1+R1", List.of("L1", "R1"), Policy.SPECULATIVE);
        assertEquals(List.of(new Event(Kind.FIRE, "L1", 0)), resolver.press("L1", 0));
        assertEquals(List.of(new Event(Kind.CANCEL, "L1", 20 * MS), new Event(Kind.FIRE, "L1+R1", 20 * MS)),
                resolver.press("R1", 20 * MS));
        assertEquals(List.of(), resolver.release("L1", 30 * MS));
        assertEquals(List.of(), resolver.release("R1", 31 * MS));
        // Außerhalb des Fensters: beide Einzelaktionen feuern, kein Chord.
        assertEquals(List.of(new Event(Kind.FIRE, "L1", 100 * MS)), resolver.press("L1", 100 * MS));
        assertEquals(List.of(new Event(Kind.FIRE, "R1", 140 * MS)), resolver.press("R1", 140 * MS));
    }

    @Test
    void shortTapFiresOnReleaseAndUnboundKeysFireImmediately() {
        ChordResolver resolver = new ChordResolver().addChord("A+B", List.of("A", "B"), Policy.HOLD);
        assertEquals(List.of(new Event(Kind.FIRE, "X", 5)), resolver.press("X", 5));
        assertEquals(List.of(), resolver.press("A", 10 * MS));
        assertEquals(List.of(new Event(Kind.FIRE, "A", 15 * MS)), resolver.release("A", 15 * MS));
        assertEquals(List.of(), resolver.poll(100 * MS));
    }
}
