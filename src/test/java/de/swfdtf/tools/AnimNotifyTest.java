package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link AnimNotifyTrack} und {@link AnimNotifyBlender} ({@code #4841}): Fußschritt-Notify feuert
 * bei Blending genau einmal pro Kontakt und nie doppelt.
 */
class AnimNotifyTest {

    private static final double EPS = 1e-6;

    @Test
    void einzelnerClipFeuertJedenKontaktGenauEinmal() {
        AnimNotifyTrack walk = new AnimNotifyTrack(1f, List.of(
                new AnimNotifyTrack.Notify("step", 0.25f), new AnimNotifyTrack.Notify("step", 0.75f)));
        AnimNotifyBlender blender = new AnimNotifyBlender(Map.of("walk", walk));
        List<AnimNotifyBlender.Contact> all = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            all.addAll(blender.advance(0.01, Map.of("walk", 1f)));
        }
        // 3 s Laufzeit: Kontakte bei 0.25, 0.75, 1.25, ..., 2.75
        assertEquals(6, all.size());
        assertNoDuplicates(all);
        assertTrue(all.stream().allMatch(c -> isContact(c.phase())));
    }

    @Test
    void loopGrenzeFeuertNullePositionEinmalProUmlauf() {
        AnimNotifyTrack loop = new AnimNotifyTrack(1f, List.of(new AnimNotifyTrack.Notify("spawn", 0f)));
        AnimNotifyBlender blender = new AnimNotifyBlender(Map.of("loop", loop));
        int fired = 0;
        for (int i = 0; i < 5; i++) {
            fired += blender.advance(1.0, Map.of("loop", 1f)).size();
        }
        assertEquals(5, fired, "Position bei t=0 muss je Umlauf genau einmal feuern (nicht null, nicht doppelt)");
    }

    @Test
    void grosserZeitschrittUeberspringtKeinenKontaktUndDoppeltNicht() {
        AnimNotifyTrack track = new AnimNotifyTrack(1f, List.of(
                new AnimNotifyTrack.Notify("a", 0f), new AnimNotifyTrack.Notify("b", 0.5f)));
        List<AnimNotifyTrack.Event> events = track.firedBetween(0.0, 2.5);
        assertEquals(List.of("b", "a", "b", "a", "b"), events.stream().map(AnimNotifyTrack.Event::id).toList());
        assertEquals(0.5, events.get(0).time(), 0.0);
        assertEquals(2.5, events.get(4).time(), 0.0);
        AnimNotifyBlender blender = new AnimNotifyBlender(Map.of("c", track));
        assertEquals(5, blender.advance(2.5, Map.of("c", 1f)).size());
    }

    @Test
    void blendVonGehenNachLaufenFeuertJedenKontaktGenauEinmal() {
        AnimNotifyTrack walk = new AnimNotifyTrack(1f, List.of(
                new AnimNotifyTrack.Notify("footstep", 0.25f), new AnimNotifyTrack.Notify("footstep", 0.75f)));
        // Gleiche normierte Kontaktpositionen (0.25 und 0.75 des Zyklus) bei halber Dauer.
        AnimNotifyTrack run = new AnimNotifyTrack(0.5f, List.of(
                new AnimNotifyTrack.Notify("footstep", 0.125f), new AnimNotifyTrack.Notify("footstep", 0.375f)));
        Map<String, AnimNotifyTrack> clips = new LinkedHashMap<>();
        clips.put("walk", walk);
        clips.put("run", run);
        AnimNotifyBlender blender = new AnimNotifyBlender(clips);

        double dt = 1.0 / 60.0;
        double steps = 3.0 * 60.0;
        List<AnimNotifyBlender.Contact> contacts = new ArrayList<>();
        double phaseExpected = 0.0;
        for (int i = 0; i < steps; i++) {
            double t = i * dt;
            float runWeight = (float) Math.max(0.0, Math.min(1.0, (t - 0.5) / 0.5));
            float walkWeight = 1f - runWeight;
            Map<String, Float> weights = Map.of("walk", walkWeight, "run", runWeight);
            // Unabhängige Grundwahrheit: dominanter Clip nach Gewicht (bei Gleichstand gewinnt "walk").
            double dur = runWeight > walkWeight ? 0.5 : 1.0;
            phaseExpected += dt / dur;
            contacts.addAll(blender.advance(dt, weights));
        }
        assertEquals(phaseExpected, blender.phase(), 1e-9);

        // Erwartet: jede Position k+0.25 und k+0.75 im Intervall (0, Phase] genau einmal.
        List<Double> expected = new ArrayList<>();
        for (int k = 0; k < 10; k++) {
            for (double p : new double[] {0.25, 0.75}) {
                double pos = k + p;
                if (pos > EPS && pos <= blender.phase() + EPS) {
                    expected.add(pos);
                }
            }
        }
        assertEquals(expected.size(), contacts.size(), "Kontaktanzahl weicht ab");
        assertNoDuplicates(contacts);
        for (double pos : expected) {
            long matches = contacts.stream().filter(c -> Math.abs(c.phase() - pos) < EPS).count();
            assertEquals(1, matches, "Kontakt bei " + pos + " muss genau einmal feuern");
        }
    }

    @Test
    void ohneGewichtBleibtDiePhaseStehen() {
        AnimNotifyTrack track = new AnimNotifyTrack(1f, List.of(new AnimNotifyTrack.Notify("x", 0.5f)));
        AnimNotifyBlender blender = new AnimNotifyBlender(Map.of("x", track));
        assertTrue(blender.advance(1.0, Map.of("x", 0f)).isEmpty());
        assertEquals(0.0, blender.phase(), 0.0);
    }

    @Test
    void ungueltigeEingabenWerdenAbgelehnt() {
        assertThrows(IllegalArgumentException.class,
                () -> new AnimNotifyTrack(1f, List.of(new AnimNotifyTrack.Notify("x", 1.0f))));
        assertThrows(IllegalArgumentException.class, () -> new AnimNotifyTrack(0f, List.of()));
        AnimNotifyTrack track = new AnimNotifyTrack(1f, List.of());
        assertThrows(IllegalArgumentException.class, () -> track.firedBetween(2.0, 1.0));
    }

    private static boolean isContact(double phase) {
        double frac = phase - Math.floor(phase);
        return Math.abs(frac - 0.25) < EPS || Math.abs(frac - 0.75) < EPS;
    }

    private static void assertNoDuplicates(List<AnimNotifyBlender.Contact> contacts) {
        Set<String> keys = new HashSet<>();
        for (AnimNotifyBlender.Contact c : contacts) {
            assertTrue(keys.add(c.id() + "@" + Math.round(c.phase() * 1e6)), "doppelter Kontakt: " + c);
        }
    }
}
