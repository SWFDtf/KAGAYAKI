package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4868}: Import einer Live-Link-Aufnahme spielt alle 52 ARKit-Kanäle ohne fehlende
 * Zuordnung ab.
 */
class ArkitFaceMapperTest {

    @Test
    void importsLiveLinkRecordingAndMapsAllFiftyTwoChannelsWithoutGaps() {
        assertEquals(52, ArkitFaceMapper.ARKIT_52_CHANNELS.size());
        ArkitFaceMapper mapper = new ArkitFaceMapper();
        assertTrue(mapper.unmappedChannels().isEmpty());

        StringBuilder csv = new StringBuilder();
        csv.append("Time");
        for (String channel : ArkitFaceMapper.ARKIT_52_CHANNELS) {
            csv.append(',').append(channel);
        }
        csv.append('\n');

        for (int f = 0; f < 3; f++) {
            csv.append(f / 60f);
            for (int c = 0; c < 52; c++) {
                float val = Math.min(1f, (c + f) / 60f);
                csv.append(',').append(val);
            }
            csv.append('\n');
        }

        List<ArkitFaceMapper.LiveLinkFrame> frames = ArkitFaceMapper.parseLiveLinkCsv(csv.toString());
        assertEquals(3, frames.size());

        for (int f = 0; f < frames.size(); f++) {
            Map<String, Float> mapped = mapper.mapFrame(frames.get(f).values());
            assertEquals(52, mapped.size());
            for (int c = 0; c < 52; c++) {
                String name = ArkitFaceMapper.ARKIT_52_CHANNELS.get(c);
                assertTrue(mapped.containsKey(name), "Fehlender Kanal: " + name);
                assertEquals(Math.min(1f, (c + f) / 60f), mapped.get(name), 1e-5f);
            }
        }
    }

    @Test
    void supportsCustomChannelRemapping() {
        ArkitFaceMapper mapper = new ArkitFaceMapper();
        mapper.setMapping("jawOpen", "rig_jaw_open");
        float[] vals = new float[52];
        int jawIdx = ArkitFaceMapper.ARKIT_52_CHANNELS.indexOf("jawOpen");
        vals[jawIdx] = 0.72f;
        Map<String, Float> mapped = mapper.mapFrame(vals);
        assertEquals(0.72f, mapped.get("rig_jaw_open"), 1e-5f);
        assertTrue(mapper.unmappedChannels().isEmpty());
    }
}
