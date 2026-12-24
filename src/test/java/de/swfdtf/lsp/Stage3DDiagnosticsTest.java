package de.swfdtf.lsp;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Stage3DDiagnosticsTest {

    @Test
    @DisplayName("LSP meldet die 3D-Konstrukte nicht")
    void noDiagnostics() {
        AnalysisDatabase database = new AnalysisDatabase();
        DiagnosticsProvider provider = new DiagnosticsProvider(database, new ProjectIndex(database), asset -> true);
        database.setFileText("file:///p/a.vjava", """
                default hoehe = 1

                object3d sarg:
                    mesh "modelle/sarg.glb"
                    texture "holz.png"
                    on_click jump ansehen

                room3d huette:
                    floor 10 10 texture "dielen.png"
                    light3d lampe at 0 2.5 0 color "#ffcc88" strength 1 range 6
                    spawn3d s1 sarg at 0 0 -2

                label start:
                    scene3d huette
                    spawn3d s2 sarg at hoehe (hoehe * 2) 0
                    set3d s1 position 0 1 -2 duration 0.5
                    set3d s1 visible true
                    camera3d look_at 0 1 0 duration 1
                    fog3d "#1a2840" density 0.03
                    material3d s1 tint "#ffffff"
                    sun3d direction 0 -1 0 shadows on
                    sky3d "#223355" texture "himmel.png"
                    bloom3d on
                    light3d lampe off
                    despawn3d s2
                    $ s1.y = 1.0
                    if s1.position.y > 0.5:
                        "oben [s1.y]"
                    hide3d
                    return

                label ansehen:
                    "nah"
                """);
        var items = provider.pull("file:///p/a.vjava", null).getAsJsonArray("items");
        assertEquals(0, items.size(), items.toString());
    }
}
