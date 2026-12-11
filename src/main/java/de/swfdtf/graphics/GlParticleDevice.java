package de.swfdtf.graphics;

import de.swfdtf.vfx.ParticleDevice;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL40;

import java.nio.FloatBuffer;

/**
 * OpenGL-4.1-Gerät für die GPU-Partikel aus {@code vfx} ({@code #1441}, {@code #4842}): Transform-Feedback mit
 * zwei getauschten Puffersätzen ({@code posAge}, {@code velInvLife}) und {@code glDrawArraysIndirect}; tote Plätze
 * verwirft der Vertex-Shader durch Clipping. {@link #dispatch} und {@link #draw} sind allokationsfrei. Alle
 * Methoden brauchen einen aktuellen GL-Kontext; Blending und Ziel-Framebuffer wählt der Aufrufer.
 */
public final class GlParticleDevice implements ParticleDevice {

    private static final int FLOATS = 4;

    private static final String VERTEX = """
            #version 410 core
            layout(location = 0) in vec4 posAge;
            void main() {
                gl_Position = posAge.w < 1.0 ? vec4(posAge.xy, 0.0, 1.0) : vec4(2.0, 2.0, 2.0, 1.0);
            }
            """;
    private static final String FRAGMENT = """
            #version 410 core
            out vec4 color;
            void main() {
                color = vec4(0.25);
            }
            """;

    private final int[] positions = new int[2];
    private final int[] velocities = new int[2];
    private final int[] vaos = new int[2];
    private int capacity;
    private int updateProgram;
    private int drawProgram;
    private int indirect;
    private int dtLocation;
    private int startLocation;
    private int countLocation;
    private int seedLocation;
    private int front;

    /** Erstellt das Gerät (GL-Objekte entstehen in {@link #create}). */
    public GlParticleDevice() {
    }

    @Override
    public void create(String updateShader, int slots) {
        if (capacity != 0) {
            throw new IllegalStateException("Gerät ist bereits belegt");
        }
        capacity = slots;
        updateProgram = VfxGlSupport.program(updateShader, null, "outPosAge", "outVelInvLife");
        drawProgram = VfxGlSupport.program(VERTEX, FRAGMENT);
        dtLocation = GL20.glGetUniformLocation(updateProgram, "uDt");
        startLocation = GL20.glGetUniformLocation(updateProgram, "uSpawnStart");
        countLocation = GL20.glGetUniformLocation(updateProgram, "uSpawnCount");
        seedLocation = GL20.glGetUniformLocation(updateProgram, "uSeed");
        GL20.glUseProgram(updateProgram);
        GL20.glUniform1i(GL20.glGetUniformLocation(updateProgram, "uCapacity"), capacity);
        GL20.glUseProgram(0);
        FloatBuffer dead = BufferUtils.createFloatBuffer(capacity * FLOATS);
        for (int i = 0; i < capacity; i++) {
            dead.put(i * FLOATS + 3, 1f);
        }
        for (int s = 0; s < 2; s++) {
            vaos[s] = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vaos[s]);
            positions[s] = buffer(0, dead);
            velocities[s] = buffer(1, dead);
        }
        GL30.glBindVertexArray(0);
        indirect = GL15.glGenBuffers();
        GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, indirect);
        // count, instanceCount, first, reservedMustBeZero
        GL15.glBufferData(GL40.GL_DRAW_INDIRECT_BUFFER, new int[] {capacity, 1, 0, 0}, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, 0);
    }

    private static int buffer(int attribute, FloatBuffer data) {
        int id = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, id);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_DYNAMIC_COPY);
        GL20.glEnableVertexAttribArray(attribute);
        GL20.glVertexAttribPointer(attribute, FLOATS, GL11.GL_FLOAT, false, 0, 0L);
        return id;
    }

    @Override
    public void dispatch(float dt, int spawnStart, int spawnCount, int seed) {
        int back = 1 - front;
        GL20.glUseProgram(updateProgram);
        GL20.glUniform1f(dtLocation, dt);
        GL20.glUniform1i(startLocation, spawnStart);
        GL20.glUniform1i(countLocation, spawnCount);
        GL20.glUniform1i(seedLocation, seed);
        GL30.glBindVertexArray(vaos[front]);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, positions[back]);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 1, velocities[back]);
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBeginTransformFeedback(GL11.GL_POINTS);
        GL11.glDrawArrays(GL11.GL_POINTS, 0, capacity);
        GL30.glEndTransformFeedback();
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, 0);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 1, 0);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
        front = back;
    }

    @Override
    public void draw() {
        GL20.glUseProgram(drawProgram);
        GL30.glBindVertexArray(vaos[front]);
        GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, indirect);
        GL40.glDrawArraysIndirect(GL11.GL_POINTS, 0L);
        GL15.glBindBuffer(GL40.GL_DRAW_INDIRECT_BUFFER, 0);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    @Override
    public void readPositionAge(float[] out) {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, positions[front]);
        GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, out);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    @Override
    public void close() {
        if (capacity == 0) {
            return;
        }
        GL20.glDeleteProgram(updateProgram);
        GL20.glDeleteProgram(drawProgram);
        GL15.glDeleteBuffers(indirect);
        for (int s = 0; s < 2; s++) {
            GL15.glDeleteBuffers(positions[s]);
            GL15.glDeleteBuffers(velocities[s]);
            GL30.glDeleteVertexArrays(vaos[s]);
        }
        capacity = 0;
    }
}
