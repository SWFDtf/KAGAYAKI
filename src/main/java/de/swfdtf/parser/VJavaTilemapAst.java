package de.swfdtf.parser;

import java.util.List;
import java.util.Objects;

/**
 * Unveränderliches AST-Modell der {@code @tilemap}-/{@code @layer}-Deklaration ({@code #3833}).
 *
 * <p>Syntax: Annotationszeilen stehen direkt vor einer {@code tilemap <Name>}-Zeile auf oberster Ebene:</p>
 * <pre>
 * &#64;tilemap(width=64, height=48, tileSize=16, atlas="tiles/world.png")
 * &#64;layer(name="ground", parallax=1.0)
 * &#64;layer(name="clouds", parallax=0.5, after="ground")
 * &#64;autotile(layer="ground", rule="blob47")
 * tilemap Overworld
 * </pre>
 */
public final class VJavaTilemapAst {

    private VJavaTilemapAst() {
    }

    /**
     * Ebene einer Tilemap.
     *
     * @param name       Ebenenname
     * @param atlas      Atlas-Pfad der Ebene; {@code null} = Atlas der Tilemap erben
     * @param parallax   Parallax-Faktor (1 = kamerafest mit der Welt)
     * @param after      Namen der Ebenen, hinter denen diese gezeichnet wird (Abhängigkeiten)
     * @param lineNumber 1-basierte Zeilennummer der Annotation
     */
    public record Layer(String name, String atlas, double parallax, List<String> after, int lineNumber) {

        /** Kopiert die Abhängigkeiten defensiv. */
        public Layer {
            Objects.requireNonNull(name, "name");
            after = after == null ? List.of() : List.copyOf(after);
        }
    }

    /**
     * Auto-Tile-Regelsatz einer Ebene.
     *
     * @param layer      Ebenenname
     * @param rule       {@code blob47}, {@code wang-edge} oder {@code wang-corner}
     * @param atlas      optionaler eigener Atlas ({@code null} = Ebenen-Atlas)
     * @param lineNumber 1-basierte Zeilennummer
     */
    public record AutoTile(String layer, String rule, String atlas, int lineNumber) {
    }

    /**
     * Deklarierte Tilemap.
     *
     * @param name       Tilemap-Name
     * @param width      Breite in Kacheln
     * @param height     Höhe in Kacheln
     * @param tileSize   Kachelgröße in Pixeln
     * @param atlas      Standard-Atlas ({@code null} = nicht angegeben)
     * @param layers     Ebenen in Deklarationsreihenfolge (= Zeichenreihenfolge)
     * @param autoTiles  Auto-Tile-Regelsätze
     * @param sourceFile logische Quelldatei
     * @param lineNumber 1-basierte Zeilennummer der ersten Annotation
     */
    public record TilemapDecl(String name, int width, int height, int tileSize, String atlas, List<Layer> layers,
                              List<AutoTile> autoTiles, String sourceFile, int lineNumber) {

        /** Kopiert die Listen defensiv. */
        public TilemapDecl {
            Objects.requireNonNull(name, "name");
            layers = layers == null ? List.of() : List.copyOf(layers);
            autoTiles = autoTiles == null ? List.of() : List.copyOf(autoTiles);
        }
    }

    /**
     * Semantische Diagnose der Tilemap-Prüfung.
     *
     * @param code       Fehlercode ({@code WLD-104}, {@code WLD-105})
     * @param message    Beschreibung
     * @param sourceFile Quelldatei
     * @param lineNumber 1-basierte Zeilennummer
     */
    public record Diagnostic(String code, String message, String sourceFile, int lineNumber) {
    }
}
