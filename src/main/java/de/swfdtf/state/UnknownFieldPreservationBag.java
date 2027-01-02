package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Set;

/**
 * Keeps the fields of a newer save schema that an older client does not know, and writes them back unchanged
 * ({@code #2304}). Works on the top-level fields of one {@link BinaryCodec} object.
 */
public final class UnknownFieldPreservationBag {

    private final byte[] unknown;

    private UnknownFieldPreservationBag(byte[] unknown) {
        this.unknown = unknown;
    }

    /**
     * Collects the unknown fields.
     *
     * @param encoded  object as written by the newer client
     * @param knownIds field ids of this client's schema
     * @return bag
     */
    public static UnknownFieldPreservationBag collect(byte[] encoded, Set<Integer> knownIds) {
        ByteBuffer in = ByteBuffer.wrap(encoded);
        ByteArrayOutputStream kept = new ByteArrayOutputStream();
        while (in.hasRemaining()) {
            int start = in.position();
            long tag = VarInt.readUnsigned(in);
            if (tag == 0) {
                break;
            }
            switch ((int) (tag & 7)) {
                case BinaryCodec.WIRE_VARINT -> VarInt.readUnsigned(in);
                case BinaryCodec.WIRE_FIXED64 -> skip(in, 8);
                case BinaryCodec.WIRE_FIXED32 -> skip(in, 4);
                case BinaryCodec.WIRE_LENGTH -> skip(in, VarInt.readUnsigned(in));
                default -> throw new IllegalArgumentException("unknown wire type");
            }
            if (!knownIds.contains((int) (tag >>> 3))) {
                kept.write(encoded, start, in.position() - start);
            }
        }
        return new UnknownFieldPreservationBag(kept.toByteArray());
    }

    /**
     * Adds the kept fields to a re-encoded object.
     *
     * @param encoded object as written by this client, ending with the end marker
     * @return object including the unknown fields
     */
    public byte[] appendTo(byte[] encoded) {
        if (encoded.length == 0 || encoded[encoded.length - 1] != 0) {
            throw new IllegalArgumentException("object has no end marker");
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(encoded.length + unknown.length);
        out.write(encoded, 0, encoded.length - 1);
        out.writeBytes(unknown);
        out.write(0);
        return out.toByteArray();
    }

    private static void skip(ByteBuffer in, long count) {
        if (count < 0 || count > in.remaining()) {
            throw new IllegalArgumentException("truncated field");
        }
        in.position(in.position() + (int) count);
    }
}
