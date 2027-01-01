package de.swfdtf.state;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Portable replay container: build and content identity, initial snapshot, input stream and checksums, closed by
 * SHA-256 ({@code #2298}). The bytes of {@link #toBytes} can be signed with {@link Ed25519}.
 *
 * @param projectHash  hash of the project
 * @param scriptHash   hash of the scripts
 * @param engineBuild  engine build id
 * @param initialState initial state snapshot
 * @param inputs       compressed input stream
 * @param checksums    state checksum per tick
 */
public record ReplayBundle(String projectHash, String scriptHash, String engineBuild, byte[] initialState,
                           byte[] inputs, SortedMap<Long, Long> checksums) {

    private static final int MAGIC = 0x4B565231;
    private static final int DIGEST = 32;

    /**
     * Serializes the bundle.
     *
     * @return {@code .vreplay} bytes
     */
    public byte[] toBytes() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(MAGIC);
            out.writeUTF(projectHash);
            out.writeUTF(scriptHash);
            out.writeUTF(engineBuild);
            out.writeInt(initialState.length);
            out.write(initialState);
            out.writeInt(inputs.length);
            out.write(inputs);
            out.writeInt(checksums.size());
            for (var entry : checksums.entrySet()) {
                out.writeLong(entry.getKey());
                out.writeLong(entry.getValue());
            }
            out.write(digest(bytes.toByteArray(), bytes.size()));
            return bytes.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Reads and verifies a bundle.
     *
     * @param data {@code .vreplay} bytes
     * @return bundle
     * @throws IOException if damaged or not a replay
     */
    public static ReplayBundle read(byte[] data) throws IOException {
        int end = data.length - DIGEST;
        if (end < 4 || !Arrays.equals(digest(data, end), Arrays.copyOfRange(data, end, data.length))) {
            throw new IOException("replay checksum mismatch");
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data, 0, end));
        if (in.readInt() != MAGIC) {
            throw new IOException("not a replay bundle");
        }
        String project = in.readUTF();
        String script = in.readUTF();
        String build = in.readUTF();
        byte[] state = in.readNBytes(length(in));
        byte[] inputs = in.readNBytes(length(in));
        SortedMap<Long, Long> checksums = new TreeMap<>();
        for (int i = in.readInt(); i > 0; i--) {
            checksums.put(in.readLong(), in.readLong());
        }
        return new ReplayBundle(project, script, build, state, inputs, checksums);
    }

    /**
     * Compares with the running game before playback.
     *
     * @param project current project hash
     * @param script  current script hash
     * @param build   current engine build
     * @return warnings, empty if everything matches
     */
    public List<String> mismatches(String project, String script, String build) {
        List<String> warnings = new ArrayList<>();
        if (!projectHash.equals(project)) {
            warnings.add("project hash differs: replay " + projectHash + ", current " + project);
        }
        if (!scriptHash.equals(script)) {
            warnings.add("script hash differs: replay " + scriptHash + ", current " + script);
        }
        if (!engineBuild.equals(build)) {
            warnings.add("engine version differs: replay " + engineBuild + ", current " + build);
        }
        return warnings;
    }

    private static int length(DataInputStream in) throws IOException {
        int length = in.readInt();
        if (length < 0 || length > in.available()) {
            throw new IOException("invalid length in replay");
        }
        return length;
    }

    private static byte[] digest(byte[] data, int length) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            sha.update(data, 0, length);
            return sha.digest();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
