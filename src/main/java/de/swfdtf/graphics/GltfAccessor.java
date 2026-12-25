package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Objects;

/**
 * Typisierte Sicht auf einen glTF-Accessor ({@code #5633}, {@code #5634}). Die Daten bleiben in einem direkten
 * (bei Dateien gemappten) {@link ByteBuffer}; Elemente werden erst beim Zugriff gelesen. Nur Sparse-Accessoren und
 * Accessoren ohne BufferView besitzen einen eigenen, dicht gepackten Off-Heap-Puffer.
 */
public final class GltfAccessor {

    /** glTF-componentType {@code BYTE}. */
    public static final int BYTE = 5120;
    /** glTF-componentType {@code UNSIGNED_BYTE}. */
    public static final int UNSIGNED_BYTE = 5121;
    /** glTF-componentType {@code SHORT}. */
    public static final int SHORT = 5122;
    /** glTF-componentType {@code UNSIGNED_SHORT}. */
    public static final int UNSIGNED_SHORT = 5123;
    /** glTF-componentType {@code UNSIGNED_INT}. */
    public static final int UNSIGNED_INT = 5125;
    /** glTF-componentType {@code FLOAT}. */
    public static final int FLOAT = 5126;

    private final ByteBuffer data;
    private final int offset;
    private final int stride;
    private final int componentType;
    private final int components;
    private final int count;
    private final boolean normalized;

    GltfAccessor(ByteBuffer data, int offset, int stride, int componentType, int components, int count,
                 boolean normalized) {
        int element = components * componentSize(componentType);
        if (count < 0 || offset < 0 || stride < element
                || count > 0 && offset + (long) (count - 1) * stride + element > data.limit()) {
            throw new IllegalArgumentException("Accessor liegt außerhalb seines BufferViews");
        }
        this.data = data;
        this.offset = offset;
        this.stride = stride;
        this.componentType = componentType;
        this.components = components;
        this.count = count;
        this.normalized = normalized;
    }

    // Wie ByteBuffer#slice(int, int), das im Web (TeaVM) fehlt.
    static ByteBuffer slice(ByteBuffer source, int offset, int length) {
        Objects.checkFromIndexSize(offset, length, source.limit());
        ByteBuffer view = source.duplicate();
        view.limit(offset + length).position(offset);
        return view.slice().order(ByteOrder.LITTLE_ENDIAN);
    }

    static int componentSize(int componentType) {
        return switch (componentType) {
            case BYTE, UNSIGNED_BYTE -> 1;
            case SHORT, UNSIGNED_SHORT -> 2;
            case UNSIGNED_INT, FLOAT -> 4;
            default -> throw new IllegalArgumentException("Unbekannter componentType " + componentType);
        };
    }

    /**
     * Liefert den Puffer des BufferViews (Little Endian). Accessoren desselben Views teilen sich dieses Objekt.
     *
     * @return direkter Puffer
     */
    public ByteBuffer view() {
        return data;
    }

    /**
     * Liefert nur den von diesem Accessor belegten Ausschnitt (ohne Kopie).
     *
     * @return direkter Ausschnitt
     */
    public ByteBuffer slice() {
        int length = count == 0 ? 0 : (count - 1) * stride + components * componentSize(componentType);
        return slice(data, offset, length);
    }

    /**
     * Liefert den Byte-Offset des ersten Elements in {@link #view()}.
     *
     * @return Offset
     */
    public int offset() {
        return offset;
    }

    /**
     * Liefert den Byte-Abstand zweier Elemente.
     *
     * @return Stride
     */
    public int stride() {
        return stride;
    }

    /**
     * Liefert den componentType (identisch zur GL-Typkonstante).
     *
     * @return componentType
     */
    public int componentType() {
        return componentType;
    }

    /**
     * Liefert die Komponenten je Element.
     *
     * @return Komponenten
     */
    public int components() {
        return components;
    }

    /**
     * Liefert die Elementanzahl.
     *
     * @return Anzahl
     */
    public int count() {
        return count;
    }

    /**
     * Gibt an, ob Ganzzahlen normalisiert zu lesen sind.
     *
     * @return {@code normalized}
     */
    public boolean normalized() {
        return normalized;
    }

    /**
     * Liest eine Komponente als Float (inklusive Normalisierung).
     *
     * @param element   Elementindex
     * @param component Komponentenindex
     * @return Wert
     */
    public float getFloat(int element, int component) {
        int at = offset + element * stride + component * componentSize(componentType);
        return switch (componentType) {
            case FLOAT -> data.getFloat(at);
            case UNSIGNED_BYTE -> (data.get(at) & 0xFF) / (normalized ? 255f : 1f);
            case UNSIGNED_SHORT -> (data.getShort(at) & 0xFFFF) / (normalized ? 65535f : 1f);
            case BYTE -> normalized ? Math.max(data.get(at) / 127f, -1f) : data.get(at);
            case SHORT -> normalized ? Math.max(data.getShort(at) / 32767f, -1f) : data.getShort(at);
            default -> Integer.toUnsignedLong(data.getInt(at));
        };
    }

    /**
     * Liest eine Ganzzahl-Komponente (Indizes, Gelenke).
     *
     * @param element   Elementindex
     * @param component Komponentenindex
     * @return Wert
     */
    public int getInt(int element, int component) {
        int at = offset + element * stride + component * componentSize(componentType);
        return switch (componentType) {
            case UNSIGNED_BYTE -> data.get(at) & 0xFF;
            case UNSIGNED_SHORT -> data.getShort(at) & 0xFFFF;
            case UNSIGNED_INT -> data.getInt(at);
            default -> (int) getFloat(element, component);
        };
    }

    /**
     * Kopiert alle Werte in ein Float-Array (Heap-Kopie).
     *
     * @return {@code count * components} Werte
     */
    public float[] toFloats() {
        float[] out = new float[Math.multiplyExact(count, components)];
        for (int i = 0; i < count; i++) {
            for (int c = 0; c < components; c++) {
                out[i * components + c] = getFloat(i, c);
            }
        }
        return out;
    }
}
