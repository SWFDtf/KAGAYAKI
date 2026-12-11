package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * GPU-Puffer eines glTF-Meshes ({@code #5634}): Jeder BufferView wird ohne Zwischenkopie direkt aus dem gemappten
 * Speicher per {@code glBufferData} hochgeladen; die Accessoren werden zu Attributzeigern (inklusive Stride). Braucht
 * einen aktuellen OpenGL-3.3-Kontext. Attribut-Locations: 0 {@code POSITION}, 1 {@code NORMAL}, 2 {@code TEXCOORD_0},
 * 3 {@code COLOR_0}, 4 {@code JOINTS_0} (ganzzahlig), 5 {@code WEIGHTS_0}, 6 {@code TANGENT}.
 */
public final class GltfGpuMesh implements AutoCloseable {

    private static final String[] SEMANTICS = {
        "POSITION", "NORMAL", "TEXCOORD_0", "COLOR_0", "JOINTS_0", "WEIGHTS_0", "TANGENT"
    };
    private static final int JOINTS_LOCATION = 4;

    private record Draw(int vao, int mode, int count, int indexType, int material) {
    }

    private final List<Draw> draws = new ArrayList<>();
    private final List<Integer> buffers = new ArrayList<>();
    private long uploadedBytes;

    /**
     * Lädt ein Mesh hoch.
     *
     * @param model Modell
     * @param mesh  Mesh-Index
     */
    public GltfGpuMesh(GltfModel model, int mesh) {
        Map<Object, Integer> views = new IdentityHashMap<>();
        for (GltfModel.Primitive p : model.meshes().get(mesh).primitives()) {
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            for (int location = 0; location < SEMANTICS.length; location++) {
                GltfAccessor a = p.attributes().get(SEMANTICS[location]);
                if (a == null) {
                    continue;
                }
                Integer buffer = views.get(a.view());
                if (buffer == null) {
                    buffer = GL15.glGenBuffers();
                    GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
                    GL15.glBufferData(GL15.GL_ARRAY_BUFFER, a.view(), GL15.GL_STATIC_DRAW);
                    uploadedBytes += a.view().remaining();
                    views.put(a.view(), buffer);
                    buffers.add(buffer);
                }
                GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
                GL20.glEnableVertexAttribArray(location);
                if (location == JOINTS_LOCATION) {
                    GL30.glVertexAttribIPointer(location, a.components(), a.componentType(), a.stride(), a.offset());
                } else {
                    GL20.glVertexAttribPointer(location, a.components(), a.componentType(), a.normalized(),
                            a.stride(), a.offset());
                }
            }
            GltfAccessor indices = p.indices();
            if (indices != null) {
                int buffer = GL15.glGenBuffers();
                buffers.add(buffer);
                GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, buffer);
                GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices.slice(), GL15.GL_STATIC_DRAW);
                uploadedBytes += indices.slice().remaining();
            }
            draws.add(new Draw(vao, p.mode(),
                    indices != null ? indices.count() : p.attributes().get("POSITION").count(),
                    indices != null ? indices.componentType() : 0, p.material()));
            GL30.glBindVertexArray(0);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Liefert die Anzahl der Primitive.
     *
     * @return Primitive
     */
    public int primitiveCount() {
        return draws.size();
    }

    /**
     * Liefert den Materialindex eines Primitivs.
     *
     * @param primitive Primitiv
     * @return Materialindex oder -1
     */
    public int material(int primitive) {
        return draws.get(primitive).material();
    }

    /**
     * Zeichnet ein Primitiv mit dem aktuell gebundenen Programm.
     *
     * @param primitive Primitiv
     */
    public void draw(int primitive) {
        Draw d = draws.get(primitive);
        GL30.glBindVertexArray(d.vao());
        if (d.indexType() != 0) {
            GL11.glDrawElements(d.mode(), d.count(), d.indexType(), 0L);
        } else {
            GL11.glDrawArrays(d.mode(), 0, d.count());
        }
        GL30.glBindVertexArray(0);
    }

    /**
     * Liefert die hochgeladene Datenmenge.
     *
     * @return Bytes
     */
    public long uploadedBytes() {
        return uploadedBytes;
    }

    /**
     * Liefert die GL-Puffer in Erzeugungsreihenfolge (für Readback-Prüfungen).
     *
     * @return Puffernamen
     */
    public List<Integer> bufferIds() {
        return List.copyOf(buffers);
    }

    @Override
    public void close() {
        draws.forEach(d -> GL30.glDeleteVertexArrays(d.vao()));
        buffers.forEach(GL15::glDeleteBuffers);
        draws.clear();
        buffers.clear();
    }
}
