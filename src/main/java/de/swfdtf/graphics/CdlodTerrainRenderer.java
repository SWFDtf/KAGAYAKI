package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * GPU-instanziierter OpenGL-Renderer für {@link CdlodTerrain} ({@code #3825}).
 *
 * <p>Zeichnet die CDLOD-Auswahl mit genau zwei instanziierten Draw-Calls (volles Gitter und Viertelgitter) über
 * {@link CdlodTerrain#VERTEX_SHADER_GLSL} / {@link CdlodTerrain#FRAGMENT_SHADER_GLSL}; die Höhenkarte liegt als
 * {@code R32F}-Textur mit linearer Filterung vor. {@link #captureVertices} führt denselben Vertex-Shader per
 * Transform-Feedback aus und liefert die gemorphten Weltpositionen aller Gitter-Vertices — die Grundlage des
 * Shader-Unit-Tests auf echter GPU (lückenlose LOD-Übergänge, keine T-Junctions). Benötigt einen aktuellen
 * GL-Kontext (3.3 Core oder neuer).</p>
 */
public final class CdlodTerrainRenderer {

    private static final float[] IDENTITY = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};

    private final CdlodTerrain terrain;
    private final int drawProgram;
    private final int captureProgram;
    private int holeProgram;
    private int holeTexture;
    private TerrainHoleMask holeMask;
    private int holeVersion = -1;
    private final int heightTexture;
    private final int[] vaos = new int[2];
    private final int[] vertexBuffers = new int[2];
    private final int[] indexBuffers = new int[2];
    private final int[] instanceBuffers = new int[2];
    private final int[] meshQuads = new int[2];
    private final int[] indexCounts = new int[2];
    private final int captureBuffer;
    private final float heightMin;
    private final float heightMax;

    /**
     * Kompiliert die Shader und lädt Höhenkarte und Gitter-Meshes hoch.
     *
     * @param terrain Terrain
     */
    public CdlodTerrainRenderer(CdlodTerrain terrain) {
        this.terrain = Objects.requireNonNull(terrain, "terrain");
        drawProgram = link(CdlodTerrain.FRAGMENT_SHADER_GLSL, null);
        captureProgram = link(CdlodTerrain.FRAGMENT_SHADER_GLSL, new String[] {"gl_Position"});
        TerrainHeightmap hm = terrain.heightmap();
        float[] heights = hm.toArray();
        float min = Float.POSITIVE_INFINITY;
        float max = Float.NEGATIVE_INFINITY;
        for (float h : heights) {
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        heightMin = min;
        heightMax = max;
        heightTexture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, heightTexture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R32F, hm.samplesX(), hm.samplesZ(), 0, GL11.GL_RED,
                GL11.GL_FLOAT, heights);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        meshQuads[0] = terrain.gridDim();
        meshQuads[1] = terrain.gridDim() / 2;
        for (int m = 0; m < 2; m++) {
            CdlodTerrain.GridMesh mesh = CdlodTerrain.gridMesh(meshQuads[m]);
            vaos[m] = GL30.glGenVertexArrays();
            vertexBuffers[m] = GL15.glGenBuffers();
            indexBuffers[m] = GL15.glGenBuffers();
            instanceBuffers[m] = GL15.glGenBuffers();
            GL30.glBindVertexArray(vaos[m]);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vertexBuffers[m]);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, mesh.positions(), GL15.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffers[m]);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, 16, 0L);
            GL33.glVertexAttribDivisor(1, 1);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indexBuffers[m]);
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, mesh.indices(), GL15.GL_STATIC_DRAW);
            indexCounts[m] = mesh.indices().length;
            GL30.glBindVertexArray(0);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        captureBuffer = GL15.glGenBuffers();
    }

    private static int link(String fragmentSource, String[] feedbackVaryings) {
        int vs = compile(GL20.GL_VERTEX_SHADER, CdlodTerrain.VERTEX_SHADER_GLSL);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, fragmentSource);
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        if (feedbackVaryings != null) {
            GL30.glTransformFeedbackVaryings(program, feedbackVaryings, GL30.GL_INTERLEAVED_ATTRIBS);
        }
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
            String log = GL20.glGetProgramInfoLog(program);
            GL20.glDeleteProgram(program);
            throw new IllegalStateException("CDLOD-Shader nicht linkbar: " + log);
        }
        return program;
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != GL11.GL_TRUE) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("CDLOD-Shader nicht kompilierbar: " + log);
        }
        return shader;
    }

    private void bindUniforms(int program, double camX, double camY, double camZ, float[] viewProjection) {
        GL20.glUseProgram(program);
        TerrainHeightmap hm = terrain.heightmap();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, heightTexture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uHeightmap"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uHeightmapSamples"), hm.samplesX(), hm.samplesZ());
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uSampleSpacing"), (float) hm.spacing());
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "uCamera"), (float) camX, (float) camY, (float) camZ);
        GL20.glUniform2fv(GL20.glGetUniformLocation(program, "uMorph"), terrain.morphUniforms());
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "uViewProjection"), false, viewProjection);
        int range = GL20.glGetUniformLocation(program, "uHeightRange");
        if (range >= 0) {
            GL20.glUniform2f(range, heightMin, heightMax);
        }
        if (program == holeProgram) {
            uploadHoleMask();
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, holeTexture);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uHoleMask"), 1);
            GL20.glUniform2i(GL20.glGetUniformLocation(program, "uHoleCells"), holeMask.cellsX(),
                    holeMask.cellsZ());
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
        }
    }

    private void uploadHoleMask() {
        if (holeVersion == holeMask.version()) {
            return;
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, holeTexture);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R32UI, holeMask.wordsX(), holeMask.cellsZ(), 0,
                GL30.GL_RED_INTEGER, GL11.GL_UNSIGNED_INT, holeMask.words());
        holeVersion = holeMask.version();
    }

    /**
     * Aktiviert eine Lochmaske ({@code #3839}): Fragmente in markierten Zellen werden verworfen, Nachbarzellen bleiben
     * unverändert. Spätere Änderungen an der Maske werden beim nächsten {@link #draw} hochgeladen.
     *
     * @param mask Maske mit {@code samplesX - 1} × {@code samplesZ - 1} Zellen oder {@code null} zum Abschalten
     * @throws IllegalArgumentException wenn die Zellzahl nicht zur Höhenkarte passt
     */
    public void setHoleMask(TerrainHoleMask mask) {
        if (mask != null) {
            TerrainHeightmap hm = terrain.heightmap();
            if (mask.cellsX() != hm.samplesX() - 1 || mask.cellsZ() != hm.samplesZ() - 1) {
                throw new IllegalArgumentException("Lochmaske passt nicht zur Höhenkarte");
            }
            if (holeProgram == 0) {
                holeProgram = link(TerrainHoleMask.FRAGMENT_SHADER_GLSL, null);
                holeTexture = GL11.glGenTextures();
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, holeTexture);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);
            }
        }
        holeMask = mask;
        holeVersion = -1;
    }

    private static List<List<CdlodTerrain.SelectedNode>> split(List<CdlodTerrain.SelectedNode> selection,
                                                              int fullQuads) {
        List<CdlodTerrain.SelectedNode> full = new ArrayList<>();
        List<CdlodTerrain.SelectedNode> quarter = new ArrayList<>();
        for (CdlodTerrain.SelectedNode n : selection) {
            (n.quads() == fullQuads ? full : quarter).add(n);
        }
        return List.of(full, quarter);
    }

    /**
     * Zeichnet die Auswahl mit zwei instanziierten Draw-Calls in den aktuell gebundenen Framebuffer.
     *
     * @param selection      Auswahl aus {@link CdlodTerrain#select}
     * @param camX           Kamera X (für Morphing)
     * @param camY           Kamera Y
     * @param camZ           Kamera Z
     * @param viewProjection View-Projection-Matrix (16 Floats, spaltenweise)
     * @return Anzahl der abgesetzten Draw-Calls
     */
    public int draw(List<CdlodTerrain.SelectedNode> selection, double camX, double camY, double camZ,
                    float[] viewProjection) {
        int program = holeMask == null ? drawProgram : holeProgram;
        bindUniforms(program, camX, camY, camZ, viewProjection);
        List<List<CdlodTerrain.SelectedNode>> groups = split(selection, meshQuads[0]);
        int drawCalls = 0;
        for (int m = 0; m < 2; m++) {
            List<CdlodTerrain.SelectedNode> nodes = groups.get(m);
            if (nodes.isEmpty()) {
                continue;
            }
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffers[m]);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, CdlodTerrain.instanceData(nodes), GL15.GL_STREAM_DRAW);
            GL30.glBindVertexArray(vaos[m]);
            GL31.glDrawElementsInstanced(GL11.GL_TRIANGLES, indexCounts[m], GL11.GL_UNSIGNED_INT, 0L, nodes.size());
            drawCalls++;
        }
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL20.glUseProgram(0);
        return drawCalls;
    }

    /**
     * Führt den Vertex-Shader per Transform-Feedback für alle Gitter-Vertices der Auswahl aus.
     *
     * @param selection Auswahl aus {@link CdlodTerrain#select}
     * @param camX      Kamera X
     * @param camY      Kamera Y
     * @param camZ      Kamera Z
     * @return je Knoten (in Auswahl-Reihenfolge) {@code (quads+1)²} Vertices zeilenweise ({@code gz} außen) mit je
     *         {@code (x, y, z)} der gemorphten Weltposition
     */
    public float[][] captureVertices(List<CdlodTerrain.SelectedNode> selection, double camX, double camY,
                                     double camZ) {
        bindUniforms(captureProgram, camX, camY, camZ, IDENTITY);
        List<List<CdlodTerrain.SelectedNode>> groups = split(selection, meshQuads[0]);
        float[][] result = new float[selection.size()][];
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        for (int m = 0; m < 2; m++) {
            List<CdlodTerrain.SelectedNode> nodes = groups.get(m);
            if (nodes.isEmpty()) {
                continue;
            }
            int verts = (meshQuads[m] + 1) * (meshQuads[m] + 1);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffers[m]);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, CdlodTerrain.instanceData(nodes), GL15.GL_STREAM_DRAW);
            GL15.glBindBuffer(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, captureBuffer);
            GL15.glBufferData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, (long) nodes.size() * verts * 16L,
                    GL15.GL_STREAM_READ);
            GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, captureBuffer);
            GL30.glBindVertexArray(vaos[m]);
            GL30.glBeginTransformFeedback(GL11.GL_POINTS);
            GL31.glDrawArraysInstanced(GL11.GL_POINTS, 0, verts, nodes.size());
            GL30.glEndTransformFeedback();
            GL30.glBindVertexArray(0);
            float[] raw = new float[nodes.size() * verts * 4];
            GL15.glGetBufferSubData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0L, raw);
            GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, 0);
            int cursor = 0;
            for (int s = 0; s < selection.size(); s++) {
                if (selection.get(s).quads() != meshQuads[m]) {
                    continue;
                }
                float[] xyz = new float[verts * 3];
                for (int v = 0; v < verts; v++) {
                    int o = (cursor * verts + v) * 4;
                    xyz[v * 3] = raw[o];
                    xyz[v * 3 + 1] = raw[o + 1];
                    xyz[v * 3 + 2] = raw[o + 2];
                }
                result[s] = xyz;
                cursor++;
            }
        }
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL20.glUseProgram(0);
        return result;
    }

    /**
     * Kleinste Höhe der Höhenkarte (unteres Ende von {@code uHeightRange}).
     *
     * @return Höhe
     */
    public float heightMin() {
        return heightMin;
    }

    /**
     * Größte Höhe der Höhenkarte (oberes Ende von {@code uHeightRange}).
     *
     * @return Höhe
     */
    public float heightMax() {
        return heightMax;
    }

    /**
     * Gibt alle GL-Ressourcen frei.
     */
    public void dispose() {
        GL20.glDeleteProgram(drawProgram);
        GL20.glDeleteProgram(captureProgram);
        if (holeProgram != 0) {
            GL20.glDeleteProgram(holeProgram);
            GL11.glDeleteTextures(holeTexture);
        }
        GL11.glDeleteTextures(heightTexture);
        GL30.glDeleteVertexArrays(vaos);
        GL15.glDeleteBuffers(vertexBuffers);
        GL15.glDeleteBuffers(indexBuffers);
        GL15.glDeleteBuffers(instanceBuffers);
        GL15.glDeleteBuffers(captureBuffer);
    }
}
