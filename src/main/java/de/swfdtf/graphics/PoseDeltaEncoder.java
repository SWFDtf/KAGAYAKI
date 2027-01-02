package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Objects;

/**
 * Kompakte Netzwerk-Kodierung von Animationszuständen über Zustands-ID und quantisierte Parameter-Deltas
 * ({@code #4932}).
 *
 * <p>Statt voller Bone-Matrizen werden lediglich geänderte Graph-Parameter (16-Bit-quantisiert in konfigurierbaren
 * Wertebereichen) sowie die Zustands-ID übertragen. Bei typischer Lokomotion mit 20 Hz bleibt die Bandbreite
 * deutlich unter 200 Byte/s, während Server und Client exakt denselben quantisierten Zustand sehen.</p>
 */
public final class PoseDeltaEncoder {

    /**
     * Wertebereich eines quantisierten Float-Parameters.
     *
     * @param min Minimalwert
     * @param max Maximalwert (&gt; {@code min})
     */
    public record ParamRange(float min, float max) {
        /**
         * Validiert den Wertebereich.
         *
         * @param min Minimalwert
         * @param max Maximalwert
         */
        public ParamRange {
            if (!(max > min) || !Float.isFinite(min) || !Float.isFinite(max)) {
                throw new IllegalArgumentException("max muss > min und endlich sein");
            }
        }

        /**
         * Quantisiert einen Wert auf {@code 0..65535}.
         *
         * @param value Eingangswert
         * @return quantisierte 16-Bit-Ganzzahl
         */
        public int quantize(float value) {
            float t = Math.max(0f, Math.min(1f, (value - min) / (max - min)));
            return Math.round(t * 65535f);
        }

        /**
         * Rekonstruiert den Float-Wert aus einem quantisierten 16-Bit-Wert.
         *
         * @param q quantisierter Wert in {@code 0..65535}
         * @return rekonstruierter Float
         */
        public float dequantize(int q) {
            return min + (q & 0xFFFF) * ((max - min) / 65535f);
        }
    }

    /**
     * Kodierter bzw. rekonstruierter Animationszustand.
     *
     * @param stateId aktive Zustands-ID ({@code 0..65535})
     * @param params Parameterwerte (Länge entspricht der Schema-Größe)
     */
    public record AnimState(int stateId, float[] params) {
        /**
         * Defensiv kopierter Konstruktor.
         *
         * @param stateId Zustands-ID
         * @param params Parameterarray
         */
        public AnimState {
            Objects.requireNonNull(params, "params");
            params = params.clone();
        }
    }

    private static final int FLAG_STATE_CHANGED = 1;
    private static final int FLAG_PARAMS_CHANGED = 2;

    private final ParamRange[] schema;
    private boolean hasBaseline;
    private int lastStateId;
    private int[] lastQuantized;

    /**
     * Erzeugt einen Delta-Encoder bzw. -Decoder für das gegebene Parameter-Schema (höchstens 16 Parameter).
     *
     * @param schema Wertebereiche je Parameter
     */
    public PoseDeltaEncoder(ParamRange[] schema) {
        Objects.requireNonNull(schema, "schema");
        if (schema.length > 16) {
            throw new IllegalArgumentException("Maximal 16 Parameter unterstützt");
        }
        this.schema = schema.clone();
        this.lastQuantized = new int[schema.length];
    }

    /**
     * Setzt den Delta-Vergleichszustand zurück (nächstes Paket überträgt wieder alle Werte).
     */
    public void reset() {
        hasBaseline = false;
        lastStateId = 0;
        Arrays.fill(lastQuantized, 0);
    }

    /**
     * Kodiert den aktuellen Animationszustand als Delta-Paket.
     *
     * @param stateId aktive Zustands-ID ({@code 0..65535})
     * @param params aktuelle Parameterwerte
     * @return kompaktes Byte-Paket
     */
    public byte[] encode(int stateId, float[] params) {
        if (params.length != schema.length) {
            throw new IllegalArgumentException("Parameteranzahl passt nicht zum Schema");
        }
        int[] q = new int[schema.length];
        int dirtyMask = 0;
        for (int i = 0; i < schema.length; i++) {
            q[i] = schema[i].quantize(params[i]);
            if (!hasBaseline || q[i] != lastQuantized[i]) {
                dirtyMask |= (1 << i);
            }
        }
        boolean stateChanged = !hasBaseline || stateId != lastStateId;
        int flags = (stateChanged ? FLAG_STATE_CHANGED : 0) | (dirtyMask != 0 ? FLAG_PARAMS_CHANGED : 0);

        int size = 1 + (stateChanged ? 2 : 0) + (dirtyMask != 0 ? 2 + Integer.bitCount(dirtyMask) * 2 : 0);
        ByteBuffer buf = ByteBuffer.allocate(size);
        buf.put((byte) flags);
        if (stateChanged) {
            buf.putShort((short) stateId);
        }
        if (dirtyMask != 0) {
            buf.putShort((short) dirtyMask);
            for (int i = 0; i < schema.length; i++) {
                if ((dirtyMask & (1 << i)) != 0) {
                    buf.putShort((short) q[i]);
                }
            }
        }
        this.hasBaseline = true;
        this.lastStateId = stateId;
        this.lastQuantized = q;
        return buf.array();
    }

    /**
     * Wendet ein empfangenes Delta-Paket auf den lokalen Zustand an und liefert den aktuellen Zustand.
     *
     * @param packet empfangene Bytes
     * @return rekonstruierter Animationszustand
     */
    public AnimState decode(byte[] packet) {
        Objects.requireNonNull(packet, "packet");
        ByteBuffer buf = ByteBuffer.wrap(packet);
        int flags = buf.get() & 0xFF;
        if ((flags & FLAG_STATE_CHANGED) != 0) {
            lastStateId = buf.getShort() & 0xFFFF;
        }
        if ((flags & FLAG_PARAMS_CHANGED) != 0) {
            int dirtyMask = buf.getShort() & 0xFFFF;
            for (int i = 0; i < schema.length; i++) {
                if ((dirtyMask & (1 << i)) != 0) {
                    lastQuantized[i] = buf.getShort() & 0xFFFF;
                }
            }
        }
        hasBaseline = true;
        float[] out = new float[schema.length];
        for (int i = 0; i < schema.length; i++) {
            out[i] = schema[i].dequantize(lastQuantized[i]);
        }
        return new AnimState(lastStateId, out);
    }

    /**
     * Quantisiert und dequantisiert einen Zustand lokal zur exakten Server-Referenzprüfung.
     *
     * @param stateId Zustands-ID
     * @param params Parameterwerte
     * @return quantisierter Zustand
     */
    public AnimState quantizeReference(int stateId, float[] params) {
        float[] out = new float[schema.length];
        for (int i = 0; i < schema.length; i++) {
            out[i] = schema[i].dequantize(schema[i].quantize(params[i]));
        }
        return new AnimState(stateId & 0xFFFF, out);
    }
}
