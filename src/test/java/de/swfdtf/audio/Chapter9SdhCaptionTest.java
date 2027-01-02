package de.swfdtf.audio;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.state.LocalizationManager;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2692}: lokalisierte Geräuschbeschreibungen beim Audio-Start. */
class Chapter9SdhCaptionTest {

    @Test
    void soundCuesAreDescribedInTheActiveLanguage() {
        PreferencesState prefs = new PreferencesState();
        prefs.setAccessibilitySdhCaptions(true);
        LocalizationManager localization = new LocalizationManager("english");
        localization.registerTranslation("deutsch", "sdh.door", "Tür knarrt");
        localization.setLanguage("deutsch");
        AudioEngine audio = new AudioEngine(null, prefs, localization, new EngineLogger(), true);
        audio.registerInMemoryAudio("sfx/door.wav",
                new AudioDecoder.DecodedAudio(new float[800], new short[800], 1, 8000, 0.1));

        audio.play("sound", "sfx/door.wav", false, 0.0, 1.0f);

        assertEquals(List.of("[Tür knarrt]"), audio.getClosedCaptionQueue().getVisibleCaptions().stream()
                .map(ClosedCaptionQueue.CaptionEntry::text).toList());
        audio.dispose();
    }
}
