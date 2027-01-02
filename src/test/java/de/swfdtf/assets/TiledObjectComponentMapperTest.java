package de.swfdtf.assets;

import de.swfdtf.assets.TiledObjectComponentMapper.MappedComponent;
import de.swfdtf.assets.TiledObjectComponentMapper.MappedEntity;
import de.swfdtf.assets.TiledObjectComponentMapper.MappingRule;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link TiledObjectComponentMapper} ({@code #5658}). */
class TiledObjectComponentMapperTest {

    /** Akzeptanz: Objekt mit Klasse {@code Door} erhält automatisch {@code DoorComponent} mit Zielraum. */
    @Test
    void doorObjectMapsAutomaticallyToDoorComponentWithTargetRoom() {
        String tmj = """
                {
                  "type": "map",
                  "orientation": "orthogonal",
                  "infinite": false,
                  "width": 4,
                  "height": 4,
                  "tilewidth": 16,
                  "tileheight": 16,
                  "tilesets": [],
                  "layers": [
                    {
                      "id": 1,
                      "name": "group",
                      "type": "group",
                      "layers": [
                        {
                          "id": 2,
                          "name": "entities",
                          "type": "objectgroup",
                          "objects": [
                            {
                              "id": 10,
                              "name": "north_door",
                              "class": "Door",
                              "x": 32,
                              "y": 48,
                              "width": 16,
                              "height": 16,
                              "properties": [
                                {"name": "target", "type": "string", "value": "hallway"},
                                {"name": "locked", "type": "bool", "value": true},
                                {"name": "keyId", "type": "int", "value": 7}
                              ]
                            },
                            {
                              "id": 11,
                              "name": "decor",
                              "type": "Prop",
                              "x": 0,
                              "y": 0
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
                """;
        TiledMap map = TiledMapReader.read(tmj.getBytes(StandardCharsets.UTF_8), null);
        TiledObjectComponentMapper mapper = new TiledObjectComponentMapper()
                .register(MappingRule.builder("Door", "DoorComponent")
                        .rename("target", "targetRoom")
                        .defaultValue("locked", false)
                        .defaultValue("transitionSpeed", 0.5)
                        .require("targetRoom")
                        .build());

        List<MappedEntity> entities = mapper.mapAll(map);
        assertEquals(1, entities.size());
        MappedEntity door = entities.get(0);
        assertEquals(10, door.objectId());
        assertEquals("north_door", door.objectName());
        assertEquals("entities", door.layerName());
        MappedComponent component = door.component();
        assertEquals("DoorComponent", component.componentName());
        assertEquals("hallway", component.stringField("targetRoom"));
        assertEquals(Boolean.TRUE, component.fields().get("locked"));
        assertEquals(7, component.fields().get("keyId"));
        assertEquals(0.5, component.fields().get("transitionSpeed"));
    }

    @Test
    void missingRequiredFieldAndInvalidPropertyTypeThrowClearErrors() {
        TiledObjectComponentMapper mapper = new TiledObjectComponentMapper()
                .register(MappingRule.builder("Door", "DoorComponent")
                        .rename("target", "targetRoom")
                        .require("targetRoom")
                        .build());

        TiledMap.MapObject missingTarget = new TiledMap.MapObject(1, "broken_door", "Door",
                0, 0, 16, 16, 0, 0, true, TiledMap.Shape.RECTANGLE, List.of(), List.of());
        assertTrue(assertThrows(IllegalArgumentException.class, () -> mapper.mapObject(missingTarget))
                .getMessage().contains("targetRoom"));

        TiledMap.MapObject badInt = new TiledMap.MapObject(2, "bad_door", "Door",
                0, 0, 16, 16, 0, 0, true, TiledMap.Shape.RECTANGLE, List.of(),
                List.of(new TiledMap.Property("target", "string", "lab"),
                        new TiledMap.Property("weight", "int", "not-a-number")));
        assertThrows(IllegalArgumentException.class, () -> mapper.mapObject(badInt));
    }
}
