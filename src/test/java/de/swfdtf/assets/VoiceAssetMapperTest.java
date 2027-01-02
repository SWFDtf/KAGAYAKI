package de.swfdtf.assets;

import de.swfdtf.assets.VoiceAssetMapper.DialogueLineRef;
import de.swfdtf.assets.VoiceAssetMapper.MappingReport;
import de.swfdtf.assets.VoiceAssetMapper.ParsedVoiceFile;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link VoiceAssetMapper} ({@code #5670}). */
class VoiceAssetMapperTest {

    /** Akzeptanz: Import von 500 Voice-Dateien verknüpft alle passenden Zeilen ohne manuelle Arbeit. */
    @Test
    void mapsFiveHundredVoiceFilesAutomaticallyToMatchingDialogueLines() {
        VoiceAssetMapper mapper = new VoiceAssetMapper();
        List<String> files = new ArrayList<>(501);
        List<DialogueLineRef> lines = new ArrayList<>(500);
        String[] speakers = {"aya", "ken", "mira", "sora"};
        for (int i = 1; i <= 500; i++) {
            String chapter = String.format(Locale.ROOT, "ch%02d", ((i - 1) / 100) + 1);
            String speaker = speakers[i % speakers.length];
            String padded = String.format(Locale.ROOT, "%04d", i);
            files.add("assets/voice/" + chapter + "_" + padded + "_" + speaker + ".ogg");
            lines.add(new DialogueLineRef(chapter, String.valueOf(i), speaker, chapter + ".line." + i));
        }
        files.add("assets/voice/bonus_clip_no_match.ogg");

        MappingReport report = mapper.map(files, lines);
        assertEquals(500, report.assignments().size());
        assertEquals(List.of("assets/voice/bonus_clip_no_match.ogg"), report.unmatchedFiles());
        assertTrue(report.unmatchedLines().isEmpty());
        assertEquals("assets/voice/ch01_0042_mira.ogg", report.byLineKey().get("ch01.line.42"));
    }

    @Test
    void supportsCustomPatternAndRejectsIncompletePattern() {
        VoiceAssetMapper custom = new VoiceAssetMapper("{speaker}-{chapter}-{line}", false);
        ParsedVoiceFile parsed = custom.parseFileName("vo/Aya-ch02-0007.wav").orElseThrow();
        assertEquals("Aya", parsed.speaker());
        assertEquals("ch02", parsed.chapter());
        assertEquals("0007", parsed.lineId());

        assertThrows(IllegalArgumentException.class, () -> new VoiceAssetMapper("{chapter}_{line}", true));
    }
}
