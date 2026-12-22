package de.swfdtf.platform;

import de.swfdtf.core.PlatformConfigMerger;
import de.swfdtf.platform.AudioSessionPolicy.Category;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Audiositzungs-Kategorie ({@code #5475}). Das Umlegen des Stummschalters auf einem echten iPhone ist
 * damit nicht belegt; hier wird nur die Regel gegen die Konfiguration geprüft.
 */
class AudioSessionPolicyTest {

    @Test
    void ambientCategoryFollowsTheMuteSwitchAndPlaybackDoesNot() {
        assertFalse(AudioSessionPolicy.musicAudible(Category.AMBIENT, true));
        assertTrue(AudioSessionPolicy.musicAudible(Category.AMBIENT, false));
        assertTrue(AudioSessionPolicy.musicAudible(Category.PLAYBACK, true));
        assertTrue(AudioSessionPolicy.musicAudible(Category.PLAYBACK, false));
    }

    @Test
    void categoryComesFromEffectivePlatformConfigWithPlaybackAsDefault() {
        Map<String, String> base = Map.of(AudioSessionPolicy.CONFIG_KEY, "playback");
        Map<String, Map<String, String>> sections = Map.of("ios", Map.of(AudioSessionPolicy.CONFIG_KEY, "ambient"));

        assertEquals(Category.AMBIENT,
                AudioSessionPolicy.fromConfig(PlatformConfigMerger.effective(base, sections, "ios")));
        assertEquals(Category.PLAYBACK,
                AudioSessionPolicy.fromConfig(PlatformConfigMerger.effective(base, sections, "web")));
        assertEquals(Category.PLAYBACK, AudioSessionPolicy.fromConfig(Map.of()));
        assertEquals(Category.AMBIENT,
                AudioSessionPolicy.fromConfig(Map.of(AudioSessionPolicy.CONFIG_KEY, " Ambient ")));
    }

    @Test
    void unknownCategoryValueIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> AudioSessionPolicy.fromConfig(Map.of(AudioSessionPolicy.CONFIG_KEY, "voice")));
    }
}
