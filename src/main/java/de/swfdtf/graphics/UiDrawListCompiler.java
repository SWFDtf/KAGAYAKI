package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Retained-Mode-UI-DrawList-Compiler ({@code #1831}): gruppiert UI-Quads, Text-Glyphs und Vektor-Primitives nach
 * Z-Layer, Scissor-Rechteck und Atlas-ID, damit je Gruppe ein einziger {@code glMultiDrawElementsIndirect} (bzw.
 * {@code vkCmdDrawIndexed} je Gruppe) genügt.
 *
 * <p>Die Eingabe ist eine beliebig geordnete Liste von {@link Item}s. Der Compiler sortiert stabil nach
 * {@code (zLayer, scissor, atlasId)} – Elemente innerhalb desselben Z-Layers gelten als überlappungsfrei bzw. als
 * unabhängig; sich überdeckende Widgets gehören auf unterschiedliche Layer. Aufeinanderfolgende Gruppen mit
 * identischem Zustand (Scissor und Atlas) werden auch über Layergrenzen hinweg zu einem Aufruf verschmolzen, da die
 * Reihenfolge der Teilbefehle innerhalb eines Multi-Draws erhalten bleibt. Alle Geometrie landet in einem Vertex- und
 * einem Index-Puffer; je Element entsteht ein {@code DrawElementsIndirectCommand} (fünf {@code int}: Anzahl,
 * Instanzen, erster Index, Basis-Vertex, Basis-Instanz).</p>
 */
public final class UiDrawListCompiler {

    /** Anzahl der {@code float}-Werte je Vertex: {@code x, y, u, v, r, g, b, a}. */
    public static final int VERTEX_FLOATS = 8;
    /** Anzahl der {@code int}-Werte je Indirect-Befehl. */
    public static final int COMMAND_INTS = 5;

    /** Art eines UI-Elements. */
    public enum Kind {
        /** Gefülltes oder texturiertes Rechteck. */
        QUAD,
        /** Textglyphe. */
        GLYPH,
        /** Vektor-Primitive (Linie, Polygon, Kreis …). */
        VECTOR
    }

    /**
     * Scissor-Rechteck in Framebuffer-Pixeln.
     *
     * @param x Spalte links
     * @param y Zeile unten
     * @param w Breite
     * @param h Höhe
     */
    public record Scissor(int x, int y, int w, int h) {
    }

    /**
     * Ein UI-Element mit Geometrie.
     *
     * @param kind     Art
     * @param zLayer   Z-Layer (größer = später gezeichnet)
     * @param scissor  Scissor oder {@code null} ohne Beschneidung
     * @param atlasId  Atlas-ID (Textur-Bindung)
     * @param vertices Vertexdaten, {@value #VERTEX_FLOATS} Werte je Vertex
     * @param indices  Indizes relativ zum ersten Vertex des Elements
     */
    public record Item(Kind kind, int zLayer, Scissor scissor, int atlasId, float[] vertices, int[] indices) {

        /**
         * Prüft die Geometrie.
         *
         * @throws IllegalArgumentException bei falscher Vertexgröße oder Indizes außerhalb der Vertices
         */
        public Item {
            Objects.requireNonNull(kind, "kind");
            if (vertices.length == 0 || vertices.length % VERTEX_FLOATS != 0 || indices.length == 0) {
                throw new IllegalArgumentException("Ungültige Geometrie");
            }
            int count = vertices.length / VERTEX_FLOATS;
            for (int index : indices) {
                if (index < 0 || index >= count) {
                    throw new IllegalArgumentException("Index außerhalb der Vertices: " + index);
                }
            }
        }

        /**
         * Erzeugt ein achsparalleles Rechteck (zwei Dreiecke).
         *
         * @param kind    Art
         * @param zLayer  Z-Layer
         * @param scissor Scissor oder {@code null}
         * @param atlasId Atlas-ID
         * @param x       linke Kante
         * @param y       untere Kante
         * @param w       Breite
         * @param h       Höhe
         * @param rgba    Farbe (vier Werte)
         * @return Element
         */
        public static Item rect(Kind kind, int zLayer, Scissor scissor, int atlasId, float x, float y, float w,
                                float h, float... rgba) {
            float[] v = new float[4 * VERTEX_FLOATS];
            float[][] corners = {{x, y, 0, 0}, {x + w, y, 1, 0}, {x + w, y + h, 1, 1}, {x, y + h, 0, 1}};
            for (int i = 0; i < 4; i++) {
                System.arraycopy(corners[i], 0, v, i * VERTEX_FLOATS, 4);
                System.arraycopy(rgba, 0, v, i * VERTEX_FLOATS + 4, 4);
            }
            return new Item(kind, zLayer, scissor, atlasId, v, new int[]{0, 1, 2, 0, 2, 3});
        }
    }

    /**
     * Eine Gruppe mit gemeinsamem Zustand = ein GPU-Draw-Call.
     *
     * @param zFrom        kleinster enthaltener Z-Layer
     * @param zTo          größter enthaltener Z-Layer
     * @param scissor      Scissor oder {@code null}
     * @param atlasId      Atlas-ID
     * @param firstCommand Index des ersten Indirect-Befehls
     * @param commandCount Anzahl der Indirect-Befehle
     */
    public record Batch(int zFrom, int zTo, Scissor scissor, int atlasId, int firstCommand, int commandCount) {
    }

    /**
     * Übersetzte DrawList.
     *
     * @param vertices Vertexpuffer ({@value #VERTEX_FLOATS} Floats je Vertex)
     * @param indices  Indexpuffer
     * @param commands Indirect-Befehle ({@value #COMMAND_INTS} Ints je Befehl)
     * @param batches  Gruppen in Zeichenreihenfolge
     */
    public record DrawList(float[] vertices, int[] indices, int[] commands, List<Batch> batches) {

        /**
         * Liefert die Zahl der GPU-Draw-Calls (ein Multi-Draw je Gruppe).
         *
         * @return Anzahl der Gruppen
         */
        public int drawCalls() {
            return batches.size();
        }

        /**
         * Liefert die Zahl der Indirect-Befehle (= UI-Elemente).
         *
         * @return Anzahl
         */
        public int commandCount() {
            return commands.length / COMMAND_INTS;
        }
    }

    /** Abstraktion der GPU-Seite ({@code glMultiDrawElementsIndirect} bzw. {@code vkCmdDrawIndexed}). */
    public interface DrawBackend {

        /**
         * Setzt den Scissor.
         *
         * @param scissor Scissor oder {@code null} für den ganzen Bildschirm
         */
        void setScissor(Scissor scissor);

        /**
         * Bindet den Atlas.
         *
         * @param atlasId Atlas-ID
         */
        void bindAtlas(int atlasId);

        /**
         * Führt einen Multi-Draw aus.
         *
         * @param firstCommand Index des ersten Befehls
         * @param commandCount Anzahl der Befehle
         */
        void multiDrawElementsIndirect(int firstCommand, int commandCount);
    }

    private static final Comparator<Scissor> SCISSOR_ORDER = Comparator.nullsFirst(
            Comparator.comparingInt(Scissor::x).thenComparingInt(Scissor::y).thenComparingInt(Scissor::w)
                    .thenComparingInt(Scissor::h));
    private static final Comparator<Item> STATE_ORDER = Comparator.comparingInt(Item::zLayer)
            .thenComparing(Item::scissor, SCISSOR_ORDER).thenComparingInt(Item::atlasId);

    /** Erzeugt den Compiler (zustandslos). */
    public UiDrawListCompiler() {
    }

    /**
     * Übersetzt die Elemente in eine DrawList.
     *
     * @param items Elemente in beliebiger Reihenfolge
     * @return DrawList
     */
    public DrawList compile(List<Item> items) {
        List<Item> sorted = new ArrayList<>(items);
        sorted.sort(STATE_ORDER);
        int vertexFloats = 0;
        int indexCount = 0;
        for (Item item : sorted) {
            vertexFloats += item.vertices().length;
            indexCount += item.indices().length;
        }
        float[] vertices = new float[vertexFloats];
        int[] indices = new int[indexCount];
        int[] commands = new int[sorted.size() * COMMAND_INTS];
        List<Batch> batches = new ArrayList<>();
        int vOff = 0;
        int iOff = 0;
        int batchStart = 0;
        for (int i = 0; i < sorted.size(); i++) {
            Item item = sorted.get(i);
            System.arraycopy(item.vertices(), 0, vertices, vOff, item.vertices().length);
            System.arraycopy(item.indices(), 0, indices, iOff, item.indices().length);
            int c = i * COMMAND_INTS;
            commands[c] = item.indices().length;
            commands[c + 1] = 1;
            commands[c + 2] = iOff;
            commands[c + 3] = vOff / VERTEX_FLOATS;
            commands[c + 4] = 0;
            vOff += item.vertices().length;
            iOff += item.indices().length;
            Item next = i + 1 < sorted.size() ? sorted.get(i + 1) : null;
            boolean sameState = next != null && SCISSOR_ORDER.compare(next.scissor(), item.scissor()) == 0
                    && next.atlasId() == item.atlasId();
            if (!sameState) {
                batches.add(new Batch(sorted.get(batchStart).zLayer(), item.zLayer(), item.scissor(),
                        item.atlasId(), batchStart, i - batchStart + 1));
                batchStart = i + 1;
            }
        }
        return new DrawList(vertices, indices, commands, List.copyOf(batches));
    }

    /**
     * Spielt eine DrawList in Zeichenreihenfolge auf ein Backend ab.
     *
     * @param list    DrawList
     * @param backend Backend
     */
    public void submit(DrawList list, DrawBackend backend) {
        for (Batch batch : list.batches()) {
            backend.setScissor(batch.scissor());
            backend.bindAtlas(batch.atlasId());
            backend.multiDrawElementsIndirect(batch.firstCommand(), batch.commandCount());
        }
    }
}
