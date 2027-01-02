package de.swfdtf.state;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Huffman coding for replay events of tick delta and key code, so that frequent events take less than a byte
 * ({@code #2354}). The stream starts with the event count and the code table.
 */
public final class SubByteHuffmanEventEncoder {

    /**
     * One input event.
     *
     * @param tickDelta ticks since the previous event, not negative
     * @param keyCode   key, not negative
     */
    public record Event(int tickDelta, int keyCode) {
    }

    private record Node(long weight, int order, int symbol, Node zero, Node one) {
    }

    private static final int MAX_EVENTS = 1 << 24;

    private SubByteHuffmanEventEncoder() {
    }

    /**
     * Packs events. Each byte of the varint form of the events is Huffman coded.
     *
     * @param events events
     * @return packed stream
     */
    public static byte[] encode(List<Event> events) {
        ByteArrayOutputStream plain = new ByteArrayOutputStream();
        for (Event event : events) {
            plain.writeBytes(KStateV2Codec.leb128(event.tickDelta()));
            plain.writeBytes(KStateV2Codec.leb128(event.keyCode()));
        }
        byte[] symbols = plain.toByteArray();
        long[] weights = new long[256];
        for (byte b : symbols) {
            weights[b & 0xFF]++;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(KStateV2Codec.leb128(events.size()));
        int used = (int) Arrays.stream(weights).filter(w -> w > 0).count();
        out.writeBytes(KStateV2Codec.leb128(used));
        for (int i = 0; i < 256; i++) {
            if (weights[i] > 0) {
                out.write(i);
                out.writeBytes(KStateV2Codec.leb128(weights[i]));
            }
        }
        if (used == 0) {
            return out.toByteArray();
        }
        String[] codes = new String[256];
        assign(tree(weights), "", codes);
        int bits = 0;
        int filled = 0;
        for (byte b : symbols) {
            for (char bit : codes[b & 0xFF].toCharArray()) {
                bits = bits << 1 | bit - '0';
                if (++filled == 8) {
                    out.write(bits);
                    bits = 0;
                    filled = 0;
                }
            }
        }
        if (filled > 0) {
            out.write(bits << 8 - filled);
        }
        return out.toByteArray();
    }

    /**
     * Unpacks events.
     *
     * @param data stream from {@link #encode}
     * @return events
     * @throws IllegalArgumentException if the stream is damaged
     */
    public static List<Event> decode(byte[] data) {
        int[] at = {0};
        int count = varint(data, at);
        int used = varint(data, at);
        if (count > MAX_EVENTS || used > 256 || (used == 0 && count > 0)) {
            throw new IllegalArgumentException("damaged event stream");
        }
        long[] weights = new long[256];
        for (int i = 0; i < used; i++) {
            int symbol = next(data, at) & 0xFF;
            weights[symbol] = varint(data, at);
        }
        List<Event> events = new ArrayList<>();
        if (count == 0) {
            return events;
        }
        Node root = tree(weights);
        int[] bit = {at[0] * 8};
        for (int i = 0; i < count; i++) {
            events.add(new Event(value(data, bit, root), value(data, bit, root)));
        }
        return events;
    }

    private static int value(byte[] data, int[] bit, Node root) {
        int result = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            Node node = root;
            // A tree of one symbol has a one bit code.
            do {
                if (bit[0] >= data.length * 8L) {
                    throw new IllegalArgumentException("event stream ends early");
                }
                boolean one = (data[bit[0] / 8] & 0x80 >>> bit[0] % 8) != 0;
                bit[0]++;
                node = node.zero() == null ? node : one ? node.one() : node.zero();
            } while (node.zero() != null);
            result |= (node.symbol() & 0x7F) << shift;
            if (node.symbol() < 0x80) {
                return result;
            }
        }
        throw new IllegalArgumentException("number too long");
    }

    private static Node tree(long[] weights) {
        PriorityQueue<Node> queue = new PriorityQueue<>((a, b) -> a.weight() != b.weight()
                ? Long.compare(a.weight(), b.weight()) : Integer.compare(a.order(), b.order()));
        for (int i = 0; i < 256; i++) {
            if (weights[i] > 0) {
                queue.add(new Node(weights[i], i, i, null, null));
            }
        }
        for (int order = 256; queue.size() > 1; order++) {
            Node zero = queue.poll();
            Node one = queue.poll();
            queue.add(new Node(zero.weight() + one.weight(), order, -1, zero, one));
        }
        return queue.poll();
    }

    private static void assign(Node node, String prefix, String[] codes) {
        if (node.zero() == null) {
            codes[node.symbol()] = prefix.isEmpty() ? "0" : prefix;
            return;
        }
        assign(node.zero(), prefix + "0", codes);
        assign(node.one(), prefix + "1", codes);
    }

    private static byte next(byte[] data, int[] at) {
        if (at[0] >= data.length) {
            throw new IllegalArgumentException("event stream ends early");
        }
        return data[at[0]++];
    }

    private static int varint(byte[] data, int[] at) {
        long result = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            byte b = next(data, at);
            result |= (long) (b & 0x7F) << shift;
            if (b >= 0 && result <= Integer.MAX_VALUE) {
                return (int) result;
            }
        }
        throw new IllegalArgumentException("number too long");
    }
}
