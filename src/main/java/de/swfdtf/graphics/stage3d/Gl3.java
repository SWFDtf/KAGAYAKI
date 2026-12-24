package de.swfdtf.graphics.stage3d;

/**
 * Teilmenge von OpenGL 3.3, OpenGL ES 3.0 und WebGL 2. Objekte sind positive Ganzzahlen, 0 bedeutet "keines".
 * Matrizen sind spaltenweise. Alle Daten werden als Java-Felder uebergeben, damit jede Plattform sie bedienen kann.
 *
 * <p>Die Zahlenwerte der Konstanten sind in allen drei Schnittstellen gleich. Braucht der Renderer einen weiteren
 * Aufruf, wird er hier ergaenzt, sofern es ihn in allen drei gibt.</p>
 */
public interface Gl3 {
    /** Dreiecksliste. */
    int TRIANGLES = 0x0004;
    /** Linienliste (Debug-Ansicht). */
    int LINES = 0x0001;
    /** Tiefentest. */
    int DEPTH_TEST = 0x0B71;
    /** Rueckseiten verwerfen. */
    int CULL_FACE = 0x0B44;
    /** Mischen. */
    int BLEND = 0x0BE2;
    /** Beschnitt. */
    int SCISSOR_TEST = 0x0C11;
    /** Blendfaktor Quell-Alpha. */
    int SRC_ALPHA = 0x0302;
    /** Blendfaktor eins minus Quell-Alpha. */
    int ONE_MINUS_SRC_ALPHA = 0x0303;
    /** Blendfaktor eins. */
    int ONE = 1;
    /** Farbpuffer. */
    int COLOR_BUFFER_BIT = 0x4000;
    /** Tiefenpuffer. */
    int DEPTH_BUFFER_BIT = 0x0100;

    /** Pixelformat eines Texturbildes. */
    enum TextureFormat {
        /** 8 Bit je Kanal. */
        RGBA8,
        /** Halbe Gleitkommazahl je Kanal, nur wenn {@link #supportsFloatTargets()}. */
        RGBA16F,
        /** Tiefe mit 24 Bit, fuer Schattenkarten. */
        DEPTH24
    }

    /**
     * Kopfzeilen, die vor jeden Shader-Rumpf gehoeren.
     *
     * @return {@code #version}-Zeile und Genauigkeitsangaben
     */
    String shaderHeader();

    /**
     * Ob Gleitkomma-Farbziele nutzbar sind (Bloom mit hohem Dynamikumfang).
     *
     * @return {@code true}, wenn RGBA16F renderbar ist
     */
    boolean supportsFloatTargets();

    /**
     * Uebersetzt und bindet ein Programm. Die Kopfzeilen setzt die Implementierung davor.
     *
     * @param vertexBody   Vertex-Shader ohne {@code #version}
     * @param fragmentBody Fragment-Shader ohne {@code #version}
     * @return Programm
     * @throws IllegalStateException bei Uebersetzungs- oder Bindefehlern, mit Protokoll
     */
    int createProgram(String vertexBody, String fragmentBody);

    /**
     * Gibt ein Programm frei.
     *
     * @param program Programm
     */
    void deleteProgram(int program);

    /**
     * Aktiviert ein Programm.
     *
     * @param program Programm oder 0
     */
    void useProgram(int program);

    /**
     * Ort einer Uniform.
     *
     * @param program Programm
     * @param name    Name, bei Feldern {@code name[0]}
     * @return Ort, negativ wenn unbekannt
     */
    int uniformLocation(int program, String name);

    /**
     * Setzt eine Ganzzahl- oder Sampler-Uniform.
     *
     * @param location Ort
     * @param value    Wert
     */
    void uniform1i(int location, int value);

    /**
     * Setzt eine Gleitkomma-Uniform.
     *
     * @param location Ort
     * @param value    Wert
     */
    void uniform1f(int location, float value);

    /**
     * Setzt {@code vec3}-Werte.
     *
     * @param location Ort
     * @param values   drei Werte je Element
     */
    void uniform3fv(int location, float[] values);

    /**
     * Setzt {@code vec4}-Werte.
     *
     * @param location Ort
     * @param values   vier Werte je Element
     */
    void uniform4fv(int location, float[] values);

    /**
     * Setzt 4x4-Matrizen.
     *
     * @param location Ort
     * @param values   16 Werte je Matrix
     */
    void uniformMatrix4fv(int location, float[] values);

    /**
     * Legt ein Netz an: ein Vertexpuffer mit verschraenkten Gleitkommawerten und ein Indexpuffer.
     *
     * @param vertices       Vertexdaten
     * @param attributeSizes Komponenten je Attribut in der Reihenfolge der Attributorte 0, 1, 2, ...
     * @param indices        Indizes
     * @return Netz
     */
    int createMesh(float[] vertices, int[] attributeSizes, int[] indices);

    /**
     * Zeichnet ein Netz.
     *
     * @param mesh       Netz
     * @param mode       {@link #TRIANGLES} oder {@link #LINES}
     * @param indexCount Anzahl Indizes
     */
    void drawMesh(int mesh, int mode, int indexCount);

    /**
     * Gibt ein Netz samt Puffern frei.
     *
     * @param mesh Netz
     */
    void deleteMesh(int mesh);

    /**
     * Legt eine Textur an.
     *
     * @param width  Breite in Pixeln
     * @param height Hoehe in Pixeln
     * @param format Format
     * @param pixels RGBA-Bytes, erste Zeile oben, oder {@code null} fuer ein leeres Ziel
     * @param repeat Wiederholen statt Randklemmen
     * @param smooth lineare Filterung, bei Bilddaten mit Mipmaps
     * @return Textur
     */
    int createTexture(int width, int height, TextureFormat format, byte[] pixels, boolean repeat, boolean smooth);

    /**
     * Bindet eine Textur an eine Textureinheit.
     *
     * @param unit    Einheit ab 0
     * @param texture Textur oder 0
     */
    void bindTexture(int unit, int texture);

    /**
     * Gibt eine Textur frei.
     *
     * @param texture Textur
     */
    void deleteTexture(int texture);

    /**
     * Legt ein Zeichenziel aus vorhandenen Texturen an.
     *
     * @param colorTexture Farbtextur oder 0 (nur Tiefe)
     * @param depthTexture Tiefentextur oder 0
     * @return Ziel
     */
    int createFramebuffer(int colorTexture, int depthTexture);

    /**
     * Bindet ein Zeichenziel.
     *
     * @param framebuffer Ziel; 0 ist das Fenster
     */
    void bindFramebuffer(int framebuffer);

    /**
     * Aktuell gebundenes Zeichenziel, damit der Renderer es danach wiederherstellen kann.
     *
     * @return Ziel
     */
    int currentFramebuffer();

    /**
     * Gibt ein Zeichenziel frei, nicht seine Texturen.
     *
     * @param framebuffer Ziel
     */
    void deleteFramebuffer(int framebuffer);

    /**
     * Setzt den Ausschnitt.
     *
     * @param x      links
     * @param y      unten
     * @param width  Breite
     * @param height Hoehe
     */
    void viewport(int x, int y, int width, int height);

    /**
     * Aktueller Ausschnitt.
     *
     * @return x, y, Breite, Hoehe
     */
    int[] currentViewport();

    /**
     * Loescht Puffer.
     *
     * @param mask  {@link #COLOR_BUFFER_BIT} und {@link #DEPTH_BUFFER_BIT}
     * @param red   Loeschfarbe Rot
     * @param green Loeschfarbe Gruen
     * @param blue  Loeschfarbe Blau
     * @param alpha Loeschfarbe Alpha
     */
    void clear(int mask, float red, float green, float blue, float alpha);

    /**
     * Schaltet eine Faehigkeit.
     *
     * @param capability {@link #DEPTH_TEST}, {@link #CULL_FACE}, {@link #BLEND} oder
     *                   {@link #SCISSOR_TEST}
     * @param enabled    an oder aus
     */
    void setEnabled(int capability, boolean enabled);

    /**
     * Blendfunktion.
     *
     * @param source      Quellfaktor
     * @param destination Zielfaktor
     */
    void blendFunc(int source, int destination);

    /**
     * Schreiben in den Tiefenpuffer.
     *
     * @param write an oder aus
     */
    void depthMask(boolean write);

    /**
     * Merkt sich den von dieser Schnittstelle veraenderbaren Zustand: Zeichenziel, Ausschnitt, Faehigkeiten,
     * Blendfunktion, Tiefenschreiben, Loeschfarbe, Programm, Netzbindung und die Textureinheiten 0 und 1.
     *
     * @return stellt genau diesen Zustand wieder her
     */
    Runnable saveState();
}
