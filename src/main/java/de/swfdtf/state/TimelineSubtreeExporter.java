package de.swfdtf.state;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Packs one branch with its whole history and attachments (thumbnails, schema manifests) into a {@code .vtree}
 * file ({@code #2266}). The file ends with its BLAKE3 hash.
 */
public final class TimelineSubtreeExporter {

    /**
     * Result of an import.
     *
     * @param tip         exported node
     * @param attachments attachments by name
     */
    public record Imported(ContentHash tip, Map<String, byte[]> attachments) {
    }

    private static final int MAGIC = 0x4B565431;

    private TimelineSubtreeExporter() {
    }

    /**
     * Exports a node and its ancestors.
     *
     * @param dag         timeline
     * @param tip         end of the branch
     * @param attachments extra files by name
     * @return {@code .vtree} bytes
     */
    public static byte[] export(MerkleTimelineDag dag, ContentHash tip, Map<String, byte[]> attachments) {
        Set<ContentHash> wanted = new HashSet<>(dag.ancestors(tip));
        wanted.add(tip);
        List<TimelineNode> nodes = dag.nodesInTopologicalOrder().stream()
                .filter(node -> wanted.contains(node.id())).toList();
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(MAGIC);
            out.write(tip.toBytes());
            out.writeInt(nodes.size());
            for (TimelineNode node : nodes) {
                writeBlock(out, dag.payload(node.payloadHash()).orElseThrow());
                out.writeInt(node.parents().size());
                for (ContentHash parent : node.parents()) {
                    out.write(parent.toBytes());
                }
                out.writeUTF(node.edge().choiceId());
                out.writeInt(node.edge().optionIndex());
                out.writeUTF(node.edge().label());
            }
            out.writeInt(attachments.size());
            for (Map.Entry<String, byte[]> attachment : attachments.entrySet()) {
                out.writeUTF(attachment.getKey());
                writeBlock(out, attachment.getValue());
            }
            out.write(ContentHash.of(bytes.toByteArray()).toBytes());
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Imports into a timeline, which may be empty.
     *
     * @param dag  target
     * @param data {@code .vtree} bytes
     * @return tip and attachments
     * @throws IOException if damaged
     */
    public static Imported importInto(MerkleTimelineDag dag, byte[] data) throws IOException {
        int hashLength = ContentHash.of(new byte[0]).toBytes().length;
        int end = data.length - hashLength;
        if (end < 4 || !Arrays.equals(ContentHash.of(Arrays.copyOf(data, end)).toBytes(),
                Arrays.copyOfRange(data, end, data.length))) {
            throw new IOException("vtree checksum mismatch");
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data, 0, end));
        if (in.readInt() != MAGIC) {
            throw new IOException("not a vtree archive");
        }
        byte[] tip = in.readNBytes(hashLength);
        ContentHash last = null;
        Map<String, ContentHash> imported = new LinkedHashMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            byte[] payload = readBlock(in);
            List<ContentHash> parents = new ArrayList<>();
            for (int p = in.readInt(); p > 0; p--) {
                ContentHash parent = imported.get(Arrays.toString(in.readNBytes(hashLength)));
                if (parent == null) {
                    throw new IOException("vtree parent missing");
                }
                parents.add(parent);
            }
            TimelineNode node = dag.commit(payload, parents,
                    new TimelineNode.ChoiceEdge(in.readUTF(), in.readInt(), in.readUTF()));
            imported.put(Arrays.toString(node.id().toBytes()), node.id());
            if (Arrays.equals(node.id().toBytes(), tip)) {
                last = node.id();
            }
        }
        if (last == null) {
            throw new IOException("vtree tip missing");
        }
        Map<String, byte[]> attachments = new LinkedHashMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            attachments.put(in.readUTF(), readBlock(in));
        }
        return new Imported(last, attachments);
    }

    private static void writeBlock(DataOutputStream out, byte[] block) throws IOException {
        out.writeInt(block.length);
        out.write(block);
    }

    private static byte[] readBlock(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > in.available()) {
            throw new IOException("invalid length in vtree");
        }
        return in.readNBytes(length);
    }
}
