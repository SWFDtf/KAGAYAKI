package de.swfdtf.ui;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.audio.AudioEngine;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ch05A5QueryChartAudioTest {

    @Test
    void invalidOperatorMarksOnlyItsTokenAndKeepsTheRest() {
        StructuredQueryFilterBar bar = new StructuredQueryFilterBar(Map.of());
        bar.setText("rarity:epic level=>10 tag:fire");
        List<StructuredQueryFilterBar.Span> errors = bar.spans().stream()
                .filter(s -> s.kind() == StructuredQueryFilterBar.SpanKind.ERROR).toList();
        assertEquals(1, errors.size());
        assertEquals("level=>10", bar.getText().substring(errors.get(0).start(), errors.get(0).end()));
        assertTrue(bar.query().matches(Map.of("rarity", "epic", "tag", List.of("ice", "fire"))));
        assertFalse(bar.query().matches(Map.of("rarity", "common", "tag", List.of("fire"))));
        bar.setText("level>=10 name:\"Iron Sword\" iron level!=12 level>abc");
        assertTrue(bar.query().matches(Map.of("level", 10, "name", "Iron Sword")));
        assertFalse(bar.query().matches(Map.of("level", 9, "name", "Iron Sword")));
        assertFalse(bar.query().matches(Map.of("level", 12, "name", "Iron Sword")));
        assertEquals("Zahl erwartet", bar.query().tokens().get(4).error());
    }

    @Test
    void autocompleteDropdownCompletesFieldsAndValues() {
        Map<String, List<String>> schema = new LinkedHashMap<>();
        schema.put("rarity", List.of("epic", "rare"));
        schema.put("tag", List.of("fire"));
        StructuredQueryFilterBar bar = new StructuredQueryFilterBar(schema);
        bar.layout(new Rect2f(0, 0, 400, 36));
        bar.setFocused(true);
        bar.dispatchCharTyped('r');
        assertEquals(List.of("rarity:"), bar.suggestions());
        bar.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
        assertEquals(List.of("rarity:epic", "rarity:rare"), bar.suggestions());
        bar.dispatchKeyPressed(GLFW.GLFW_KEY_DOWN, 0);
        bar.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        assertEquals("rarity:rare ", bar.getText());
        bar.dispatchCharTyped('t');
        assertTrue(bar.dispatchMouseDown(10, 40, 0));
        assertEquals("rarity:rare tag:", bar.getText());
    }

    @Test
    void lttbKeepsEndpointsAndSpikes() {
        float[] data = new float[1000];
        data[503] = 100;
        data[777] = -50;
        int[] picked = SparklineAndRadarChartWidget.lttb(data, 100);
        assertEquals(100, picked.length);
        assertEquals(0, picked[0]);
        assertEquals(999, picked[99]);
        assertTrue(Arrays.stream(picked).anyMatch(i -> i == 503));
        assertTrue(Arrays.stream(picked).anyMatch(i -> i == 777));
        for (int i = 1; i < picked.length; i++) {
            assertTrue(picked[i] > picked[i - 1]);
        }
    }

    @Test
    void muteLetsAllBarsFallToExactZeroWithinThreeTenths(@TempDir Path dir) {
        AudioEngine audio = new AudioEngine(dir, true);
        PreferencesState prefs = new PreferencesState();
        audio.setPreferencesState(prefs);
        audio.init();
        try {
            audio.getChannel(AudioEngine.CHANNEL_MUSIC).play("tone",
                    AudioDecoder.synthesizeTone(440.0, 5.0, 44100, 0.9f), true, 0.0, 1.0f);
            AudioSpectrumHudWidget hud = new AudioSpectrumHudWidget(16, () -> audio.getMusicSpectrumBands(16));
            for (int i = 0; i < 20; i++) {
                audio.getChannel(AudioEngine.CHANNEL_MUSIC).update(1.0 / 60.0);
                hud.update(1.0 / 60.0);
            }
            float loudest = 0;
            for (float level : hud.levels()) {
                loudest = Math.max(loudest, level);
            }
            assertTrue(loudest > 0.1f, "Ton sichtbar: " + loudest);
            prefs.setMasterVolume(0.0f);
            audio.syncVolumesFromPreferences();
            hud.update(1.0 / 60.0);
            float after = 0;
            for (float level : hud.levels()) {
                after = Math.max(after, level);
            }
            assertTrue(after > 0.0f && after < loudest, "weicher Abfall statt Sprung: " + after);
            for (int i = 1; i < 18; i++) {
                hud.update(1.0 / 60.0);
            }
            assertArrayEquals(new float[16], hud.levels());
        } finally {
            audio.dispose();
        }
    }
}
