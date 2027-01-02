package de.swfdtf.assets;

import de.swfdtf.assets.TiledMap.MapObject;
import de.swfdtf.assets.TiledMap.Property;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link TiledTemplateResolver} ({@code #5661}). */
class TiledTemplateResolverTest {

    /** Akzeptanz: Objekt mit überschriebener Vorlage zeigt lokale statt Vorlagenwerte. */
    @Test
    void localOverridesBeatTxAndTjTemplateValues() {
        String tx = """
                <template>
                  <tileset firstgid="1" source="props.tsx"/>
                  <object name="chest_default" type="Chest" width="32" height="32" gid="5">
                    <properties>
                      <property name="loot" type="string" value="wood"/>
                      <property name="locked" type="bool" value="true"/>
                    </properties>
                  </object>
                </template>
                """;
        String tmx = """
                <map width="10" height="10" tilewidth="16" tileheight="16">
                  <objectgroup id="1" name="objects">
                    <object id="42" template="chest.tx" x="100" y="200">
                      <properties>
                        <property name="loot" type="string" value="gold"/>
                      </properties>
                    </object>
                  </objectgroup>
                </map>
                """;
        List<MapObject> xmlObjects = TiledTemplateResolver.resolveMapObjects(
                tmx.getBytes(StandardCharsets.UTF_8),
                path -> "chest.tx".equals(path) ? tx.getBytes(StandardCharsets.UTF_8) : null);
        assertEquals(1, xmlObjects.size());
        MapObject resolvedXml = xmlObjects.get(0);
        assertEquals(42, resolvedXml.id());
        assertEquals("chest_default", resolvedXml.name());
        assertEquals("Chest", resolvedXml.type());
        assertEquals(100.0, resolvedXml.x());
        assertEquals(200.0, resolvedXml.y());
        assertEquals(32.0, resolvedXml.width());
        assertEquals(5L, resolvedXml.gid());
        Map<String, String> propsXml = resolvedXml.properties().stream()
                .collect(Collectors.toMap(Property::name, Property::value));
        assertEquals("gold", propsXml.get("loot"));
        assertEquals("true", propsXml.get("locked"));

        String tj = """
                {
                  "type": "template",
                  "tileset": {"firstgid": 1, "source": "props.tsj"},
                  "object": {
                    "name": "door_default",
                    "type": "Door",
                    "width": 16,
                    "height": 32,
                    "properties": [
                      {"name": "target", "type": "string", "value": "lobby"},
                      {"name": "locked", "type": "bool", "value": false}
                    ]
                  }
                }
                """;
        String tmj = """
                {
                  "type": "map",
                  "layers": [
                    {
                      "id": 1,
                      "name": "objects",
                      "type": "objectgroup",
                      "objects": [
                        {
                          "id": 7,
                          "template": "door.tj",
                          "name": "boss_door",
                          "x": 64,
                          "y": 128,
                          "properties": [
                            {"name": "target", "type": "string", "value": "boss_room"}
                          ]
                        }
                      ]
                    }
                  ]
                }
                """;
        List<MapObject> jsonObjects = TiledTemplateResolver.resolveMapObjects(
                tmj.getBytes(StandardCharsets.UTF_8),
                path -> "door.tj".equals(path) ? tj.getBytes(StandardCharsets.UTF_8) : null);
        MapObject resolvedJson = jsonObjects.get(0);
        assertEquals("boss_door", resolvedJson.name());
        assertEquals("Door", resolvedJson.type());
        assertEquals(64.0, resolvedJson.x());
        assertEquals(16.0, resolvedJson.width());
        Map<String, String> propsJson = resolvedJson.properties().stream()
                .collect(Collectors.toMap(Property::name, Property::value));
        assertEquals("boss_room", propsJson.get("target"));
        assertEquals("false", propsJson.get("locked"));
    }

    @Test
    void missingTemplateThrowsClearException() {
        String tmx = "<map><objectgroup id=\"1\" name=\"o\"><object id=\"1\" template=\"missing.tx\"/></objectgroup>"
                + "</map>";
        assertTrue(assertThrows(IllegalArgumentException.class, () -> TiledTemplateResolver.resolveMapObjects(
                tmx.getBytes(StandardCharsets.UTF_8), p -> null)).getMessage().contains("missing.tx"));
    }
}
