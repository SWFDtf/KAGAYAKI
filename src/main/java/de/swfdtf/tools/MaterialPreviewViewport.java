package de.swfdtf.tools;

import de.swfdtf.tools.MaterialPreviewModel.Environment;
import de.swfdtf.tools.MaterialPreviewModel.Shape;
import de.swfdtf.tools.MaterialPreviewModel.Update;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * OpenGL-Vorschau eines Materials ({@code #4639}): zeigt den {@link ShaderGraphDocument} auf Kugel, Würfel oder
 * Sprite-Quad.
 *
 * <p>Konstantenänderungen laufen über {@code glUniform*} auf dem bestehenden Programm; nur Strukturänderungen
 * (siehe {@link MaterialPreviewModel#update(ShaderGraphDocument)}) übersetzen und linken neu. Diese Klasse braucht
 * einen aktuellen OpenGL-3.3-Core-Kontext; die Entscheidungslogik ist im Headless-Kern getestet.</p>
 *
 * <p>Nicht eingebaut: Die Vorschau ist nicht in {@code StudioWindowController} verdrahtet, und es gibt keine
 * echten HDRI-Dateien; die Umgebung ist eine prozedurale Farbtönung.</p>
 */
public final class MaterialPreviewViewport implements AutoCloseable {

    private static final int FLOATS_PER_VERTEX = 6;
    private static final float CAMERA_FOV_DEGREES = 45f;

    private final MaterialPreviewModel model = new MaterialPreviewModel();
    private final Shape shape;
    private final int vao;
    private final int vbo;
    private final int ebo;
    private final int indexCount;
    private final int vertexShader;
    private final Map<String, Integer> uniformLocations = new HashMap<>();
    private int fragmentShader;
    private int program;
    private int linkCount;
    private ShaderGraphDocument document;

    /**
     * Erzeugt die Vorschau mit Geometrie und Vertex-Shader. Benötigt einen aktuellen GL-Kontext.
     *
     * @param shape Vorschauform
     */
    public MaterialPreviewViewport(Shape shape) {
        this.shape = Objects.requireNonNull(shape, "shape");
        model.setShape(shape);
        float[][] mesh = buildMesh(shape);
        float[] vertices = mesh[0];
        int[] indices = new int[mesh[1].length];
        for (int i = 0; i < indices.length; i++) {
            indices[i] = (int) mesh[1][i];
        }
        indexCount = indices.length;
        vao = GL30.glGenVertexArrays();
        vbo = GL15.glGenBuffers();
        ebo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, floatBuffer(vertices), GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ebo);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, intBuffer(indices), GL15.GL_STATIC_DRAW);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, FLOATS_PER_VERTEX * 4, 0L);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, FLOATS_PER_VERTEX * 4, 3L * 4L);
        GL20.glEnableVertexAttribArray(1);
        GL30.glBindVertexArray(0);
        vertexShader = compile(GL20.GL_VERTEX_SHADER, MaterialPreviewModel.vertexSource());
    }

    /**
     * Form der Vorschau.
     *
     * @return Form
     */
    public Shape shape() {
        return shape;
    }

    /**
     * Wählt die Umgebung (nur Uniform-Update).
     *
     * @param environment Umgebung
     */
    public void setEnvironment(Environment environment) {
        model.setEnvironment(environment);
    }

    /**
     * Übernimmt den Graphen. Bei Strukturänderung wird neu übersetzt, sonst nur die Uniforms aktualisiert.
     *
     * @param doc Graph; die Werte werden beim nächsten Aufruf erneut gelesen
     * @return Art der Aktualisierung
     * @throws IllegalArgumentException wenn der Graph nicht darstellbar ist
     * @throws IllegalStateException    wenn Shader oder Programm nicht übersetzt oder gelinkt werden können
     */
    public Update setDocument(ShaderGraphDocument doc) {
        Update update = model.update(doc);
        if (update == Update.RECOMPILED) {
            relink(doc);
        }
        document = doc;
        GL20.glUseProgram(program);
        for (Map.Entry<String, float[]> uniform : model.uniformValues(doc).entrySet()) {
            upload(uniform.getKey(), uniform.getValue());
        }
        return update;
    }

    /**
     * Zeichnet die Vorschau in den Standard-Framebuffer.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     */
    public void render(int width, int height) {
        if (document == null) {
            throw new IllegalStateException("kein Graph gesetzt");
        }
        GL11.glViewport(0, 0, width, height);
        GL11.glClearColor(0.08f, 0.08f, 0.10f, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL20.glUseProgram(program);
        Matrix4f mvp = shape == Shape.SPRITE_QUAD ? new Matrix4f() : new Matrix4f()
                .perspective((float) Math.toRadians(CAMERA_FOV_DEGREES), width / (float) height, 0.1f, 10f)
                .lookAt(0f, 0f, 3f, 0f, 0f, 0f, 0f, 1f, 0f)
                .rotateY(0.6f);
        FloatBuffer matrix = BufferUtils.createFloatBuffer(16);
        mvp.get(matrix);
        GL20.glUniformMatrix4fv(uniformLocations.get("u_mvp"), false, matrix);
        GL30.glBindVertexArray(vao);
        GL11.glDrawElements(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L);
        GL30.glBindVertexArray(0);
    }

    /**
     * Liest die Farbe des Bildmittelpunkts nach dem letzten {@link #render(int, int)} aus.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @return RGBA-Werte im Bereich 0 bis 1
     */
    public float[] centerPixel(int width, int height) {
        GL11.glFinish();
        ByteBuffer pixel = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels(width / 2, height / 2, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
        float[] rgba = new float[4];
        for (int i = 0; i < 4; i++) {
            rgba[i] = (pixel.get(i) & 0xFF) / 255f;
        }
        return rgba;
    }

    /**
     * Name des aktuellen GL-Programms; bleibt bei reinen Wertänderungen unverändert.
     *
     * @return Programm-Handle
     */
    public int programHandle() {
        return program;
    }

    /**
     * Anzahl der Programm-Links seit Erstellung.
     *
     * @return Zähler
     */
    public int linkCount() {
        return linkCount;
    }

    /**
     * Anzahl der Übersetzungen des Headless-Kerns.
     *
     * @return Zähler
     */
    public int recompileCount() {
        return model.recompileCount();
    }

    /** Gibt alle GL-Ressourcen frei. */
    @Override
    public void close() {
        if (program != 0) {
            GL20.glDeleteProgram(program);
        }
        GL20.glDeleteShader(vertexShader);
        GL15.glDeleteBuffers(vbo);
        GL15.glDeleteBuffers(ebo);
        GL30.glDeleteVertexArrays(vao);
    }

    private void relink(ShaderGraphDocument doc) {
        int newFragment = compile(GL20.GL_FRAGMENT_SHADER, MaterialPreviewModel.fragmentSource(doc));
        int newProgram = GL20.glCreateProgram();
        GL20.glAttachShader(newProgram, vertexShader);
        GL20.glAttachShader(newProgram, newFragment);
        GL20.glLinkProgram(newProgram);
        if (GL20.glGetProgrami(newProgram, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetProgramInfoLog(newProgram);
            GL20.glDeleteProgram(newProgram);
            GL20.glDeleteShader(newFragment);
            throw new IllegalStateException("Programm nicht gelinkt: " + log);
        }
        if (program != 0) {
            GL20.glDeleteProgram(program);
        }
        if (fragmentShader != 0) {
            GL20.glDeleteShader(fragmentShader);
        }
        program = newProgram;
        fragmentShader = newFragment;
        linkCount++;
        uniformLocations.clear();
        uniformLocations.put("u_mvp", GL20.glGetUniformLocation(program, "u_mvp"));
        uniformLocations.put("u_env", GL20.glGetUniformLocation(program, "u_env"));
        for (Map.Entry<String, float[]> entry : model.uniformValues(doc).entrySet()) {
            uniformLocations.put(entry.getKey(), GL20.glGetUniformLocation(program, entry.getKey()));
        }
    }

    private void upload(String name, float[] values) {
        Integer location = uniformLocations.get(name);
        if (location == null || location < 0) {
            return;
        }
        switch (values.length) {
            case 1 -> GL20.glUniform1f(location, values[0]);
            case 3 -> GL20.glUniform3f(location, values[0], values[1], values[2]);
            case 4 -> GL20.glUniform4f(location, values[0], values[1], values[2], values[3]);
            default -> throw new IllegalStateException("Uniform " + name + " mit " + values.length + " Werten");
        }
    }

    private static int compile(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            String log = GL20.glGetShaderInfoLog(id);
            GL20.glDeleteShader(id);
            throw new IllegalStateException("Shader nicht übersetzt: " + log);
        }
        return id;
    }

    private static FloatBuffer floatBuffer(float[] values) {
        FloatBuffer buffer = BufferUtils.createFloatBuffer(values.length);
        buffer.put(values).flip();
        return buffer;
    }

    private static IntBuffer intBuffer(int[] values) {
        IntBuffer buffer = BufferUtils.createIntBuffer(values.length);
        buffer.put(values).flip();
        return buffer;
    }

    /**
     * Erzeugt Vertexdaten (Position, Normale) und Indizes als {@code float[][]{vertices, indices}}; die Indizes sind
     * in den Float-Werten abgelegt, damit eine Rückgabe reicht.
     *
     * @param shape Form
     * @return Vertexdaten und Indizes
     */
    static float[][] buildMesh(Shape shape) {
        return switch (shape) {
            case SPRITE_QUAD -> quad();
            case SPHERE -> sphere(0.9f, 24, 32);
            case CUBE -> cube(0.8f);
        };
    }

    private static float[][] quad() {
        float[] vertices = {
            -1f, -1f, 0f, 0f, 0f, 1f,
            1f, -1f, 0f, 0f, 0f, 1f,
            1f, 1f, 0f, 0f, 0f, 1f,
            -1f, 1f, 0f, 0f, 0f, 1f,
        };
        return new float[][] {vertices, {0, 1, 2, 0, 2, 3}};
    }

    private static float[][] sphere(float radius, int rings, int sectors) {
        float[] vertices = new float[(rings + 1) * (sectors + 1) * FLOATS_PER_VERTEX];
        int v = 0;
        for (int r = 0; r <= rings; r++) {
            double phi = Math.PI * r / rings;
            for (int s = 0; s <= sectors; s++) {
                double theta = 2 * Math.PI * s / sectors;
                float x = (float) (Math.sin(phi) * Math.cos(theta));
                float y = (float) Math.cos(phi);
                float z = (float) (Math.sin(phi) * Math.sin(theta));
                vertices[v++] = radius * x;
                vertices[v++] = radius * y;
                vertices[v++] = radius * z;
                vertices[v++] = x;
                vertices[v++] = y;
                vertices[v++] = z;
            }
        }
        float[] indices = new float[rings * sectors * 6];
        int i = 0;
        for (int r = 0; r < rings; r++) {
            for (int s = 0; s < sectors; s++) {
                int a = r * (sectors + 1) + s;
                int b = a + sectors + 1;
                int[] tri = {a, b, a + 1, a + 1, b, b + 1};
                for (int t : tri) {
                    indices[i++] = t;
                }
            }
        }
        return new float[][] {vertices, indices};
    }

    private static float[][] cube(float h) {
        float[][] faces = {
            {0, 0, 1, -h, -h, h, h, -h, h, h, h, h, -h, h, h},
            {0, 0, -1, h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h},
            {1, 0, 0, h, -h, h, h, -h, -h, h, h, -h, h, h, h},
            {-1, 0, 0, -h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h},
            {0, 1, 0, -h, h, h, h, h, h, h, h, -h, -h, h, -h},
            {0, -1, 0, -h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h},
        };
        float[] vertices = new float[24 * FLOATS_PER_VERTEX];
        float[] indices = new float[36];
        int v = 0;
        int i = 0;
        for (int f = 0; f < 6; f++) {
            float[] face = faces[f];
            for (int c = 0; c < 4; c++) {
                vertices[v++] = face[3 + c * 3];
                vertices[v++] = face[4 + c * 3];
                vertices[v++] = face[5 + c * 3];
                vertices[v++] = face[0];
                vertices[v++] = face[1];
                vertices[v++] = face[2];
            }
            int base = f * 4;
            int[] tri = {base, base + 1, base + 2, base, base + 2, base + 3};
            for (int t : tri) {
                indices[i++] = t;
            }
        }
        return new float[][] {vertices, indices};
    }
}
