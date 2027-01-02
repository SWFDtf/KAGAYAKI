package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;

/**
 * One round trip timeline negotiation: the client sends a bloom filter of the nodes it has, the server answers
 * with all others ({@code #2332}). With 64 bits per entry a node is practically never taken for present by mistake.
 * The transport is up to the caller.
 */
public final class CloudDeltaPackNegotiator {

    private static final int BITS_PER_ENTRY = 64;
    private static final int HASHES = 7;

    private CloudDeltaPackNegotiator() {
    }

    /**
     * Client side request.
     *
     * @param present node ids the client has
     * @return filter bytes
     */
    public static byte[] request(Collection<ContentHash> present) {
        int bits = Math.max(64, present.size() * BITS_PER_ENTRY);
        BitSet set = new BitSet(bits);
        for (ContentHash hash : present) {
            for (int i = 0; i < HASHES; i++) {
                set.set(position(hash, i, bits));
            }
        }
        byte[] data = set.toByteArray();
        return ByteBuffer.allocate(Integer.BYTES + data.length).putInt(bits).put(data).array();
    }

    /**
     * Server side answer.
     *
     * @param server timeline on the server
     * @param filter request of the client
     * @return nodes to send, parents before children
     */
    public static List<TimelineNode> respond(MerkleTimelineDag server, byte[] filter) {
        ByteBuffer in = ByteBuffer.wrap(filter);
        int bits = in.getInt();
        BitSet set = BitSet.valueOf(in);
        return server.nodesInTopologicalOrder().stream().filter(node -> {
            for (int i = 0; i < HASHES; i++) {
                if (!set.get(position(node.id(), i, bits))) {
                    return true;
                }
            }
            return false;
        }).toList();
    }

    private static int position(ContentHash hash, int index, int bits) {
        // A content hash is already uniform, so two words of it make all positions.
        ByteBuffer words = ByteBuffer.wrap(hash.toBytes());
        return (int) Math.floorMod(words.getLong() + index * words.getLong(), (long) bits);
    }
}
