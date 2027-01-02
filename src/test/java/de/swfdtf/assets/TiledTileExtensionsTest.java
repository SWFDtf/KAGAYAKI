package de.swfdtf.assets;

import de.swfdtf.assets.TiledTileExtensions.TileAnimation;
import de.swfdtf.assets.TiledTileExtensions.TilesetExtensions;
import de.swfdtf.assets.TiledTileExtensions.WangSet;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests für {@link TiledTileExtensions} ({@code #5660}). */
class TiledTileExtensionsTest {

    /** Akzeptanz: Animierte Wasserkacheln laufen exakt mit den in Tiled definierten Frame-Dauern. */
    @Test
    void waterAnimationStepsWithDefinedFrameDurationsInTsxAndTsj() {
        String tsx = """
                <tileset name="water_set" tilewidth="16" tileheight="16">
                  <tile id="10">
                    <animation>
                      <frame tileid="10" duration="100"/>
                      <frame tileid="11" duration="250"/>
                      <frame tileid="12" duration="150"/>
                    </animation>
                  </tile>
                  <wangsets>
                    <wangset name="terrain" type="corner" tile="-1">
                      <wangcolor name="water" color="#0000ff" tile="10" probability="1"/>
                      <wangcolor name="grass" color="#00ff00" tile="1" probability="1"/>
                      <wangtile tileid="20" wangid="0,1,0,2,0,2,0,1"/>
                    </wangset>
                  </wangsets>
                </tileset>
                """;
        String tsj = """
                {
                  "name": "water_set",
                  "tiles": [
                    {
                      "id": 10,
                      "animation": [
                        {"tileid": 10, "duration": 100},
                        {"tileid": 11, "duration": 250},
                        {"tileid": 12, "duration": 150}
                      ]
                    }
                  ],
                  "wangsets": [
                    {
                      "name": "terrain",
                      "type": "corner",
                      "colors": [
                        {"name": "water", "color": "#0000ff", "tile": 10, "probability": 1},
                        {"name": "grass", "color": "#00ff00", "tile": 1, "probability": 1}
                      ],
                      "wangtiles": [
                        {"tileid": 20, "wangid": [0, 1, 0, 2, 0, 2, 0, 1]}
                      ]
                    }
                  ]
                }
                """;

        for (String source : new String[] {tsx, tsj}) {
            TilesetExtensions ext = TiledTileExtensions.parse(source.getBytes(StandardCharsets.UTF_8));
            TileAnimation anim = ext.animations().get(10);
            assertEquals(500L, anim.totalDurationMillis());
            assertEquals(10, anim.tileIdAt(0));
            assertEquals(10, anim.tileIdAt(99));
            assertEquals(11, anim.tileIdAt(100));
            assertEquals(11, anim.tileIdAt(349));
            assertEquals(12, anim.tileIdAt(350));
            assertEquals(12, anim.tileIdAt(499));
            assertEquals(10, anim.tileIdAt(500));
            assertEquals(11, anim.tileIdAt(600));

            WangSet wangSet = ext.wangSets().get(0);
            assertEquals("terrain", wangSet.name());
            assertEquals("corner", wangSet.type());
            assertEquals(2, wangSet.colors().size());
            assertEquals(OptionalInt.of(20), wangSet.matchTile(new int[] {0, 1, 0, 2, 0, 2, 0, 1}));
            assertEquals(OptionalInt.empty(), wangSet.matchTile(new int[] {0, 2, 0, 2, 0, 2, 0, 2}));
        }
    }
}
