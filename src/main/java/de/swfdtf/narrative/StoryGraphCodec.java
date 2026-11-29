package de.swfdtf.narrative;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Kanonische Binärserialisierung des {@link StoryGraph} ({@code #4222}).
 *
 * <p>Format (Big Endian): Magic {@code KSTG}, Version, Knotenzahl, Knoten (Tag, Schlüssel, Label, Datei, Zeile),
 * Kantenzahl, Kanten (Quelle, Ziel, Art, Text, Zeile, Bedingung mit vollständigem {@link GuardExpr}-Baum in
 * Präfixnotation). Zeichenketten werden als Länge + UTF-8 geschrieben, {@code null} als Länge {@code -1}. Literale
 * bleiben Quelltext; es gibt keine Gleitkommawerte, daher ist ein Round-Trip bitgenau.</p>
 */
public final class StoryGraphCodec {

    /** Magic-Zahl {@code KSTG}. */
    public static final int MAGIC = 0x4B535447;
    /** Aktuelle Formatversion. */
    public static final int VERSION = 1;

    private static final int TAG_SCENE = 1;
    private static final int TAG_MERGE = 2;
    private static final int G_LITERAL = 1;
    private static final int G_REF = 2;
    private static final int G_UNARY = 3;
    private static final int G_BINARY = 4;
    private static final int G_CALL = 5;
    private static final int G_MEMBER = 6;
    private static final int G_INDEX = 7;
    private static final int G_RAW = 8;

    private StoryGraphCodec() {
    }

    /**
     * Serialisiert einen Graphen.
     *
     * @param graph Graph
     * @return kanonische Bytes
     */
    public static byte[] encode(StoryGraph graph) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(graph.nodes().size());
            for (StoryNode node : graph.nodes()) {
                switch (node) {
                    case SceneNode s -> {
                        out.writeByte(TAG_SCENE);
                        writeString(out, s.key());
                        writeString(out, s.label());
                        writeString(out, s.sourceFile());
                        out.writeInt(s.lineNumber());
                    }
                    case MergeJoinNode m -> {
                        out.writeByte(TAG_MERGE);
                        writeString(out, m.key());
                        writeString(out, m.ownerLabel());
                    }
                }
            }
            out.writeInt(graph.edges().size());
            for (ChoiceEdge e : graph.edges()) {
                out.writeInt(e.from());
                out.writeInt(e.to());
                out.writeByte(e.kind().ordinal());
                writeString(out, e.text());
                out.writeInt(e.lineNumber());
                if (e.guard() == null) {
                    out.writeBoolean(false);
                } else {
                    out.writeBoolean(true);
                    writeString(out, e.guard().source());
                    writeGuard(out, e.guard().ast());
                }
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    /**
     * Liest einen Graphen.
     *
     * @param data Bytes aus {@link #encode(StoryGraph)}
     * @return Graph
     * @throws IllegalArgumentException bei ungültigem Format
     */
    public static StoryGraph decode(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC) {
                throw new IllegalArgumentException("kein Story-Graph (Magic)");
            }
            int version = in.readInt();
            if (version != VERSION) {
                throw new IllegalArgumentException("nicht unterstützte Version " + version);
            }
            int nodeCount = in.readInt();
            List<StoryNode> nodes = new ArrayList<>(nodeCount);
            for (int i = 0; i < nodeCount; i++) {
                int tag = in.readByte();
                if (tag == TAG_SCENE) {
                    nodes.add(new SceneNode(i, readString(in), readString(in), readString(in), in.readInt()));
                } else if (tag == TAG_MERGE) {
                    nodes.add(new MergeJoinNode(i, readString(in), readString(in)));
                } else {
                    throw new IllegalArgumentException("unbekannter Knotentyp " + tag);
                }
            }
            int edgeCount = in.readInt();
            ChoiceEdge.Kind[] kinds = ChoiceEdge.Kind.values();
            List<ChoiceEdge> edges = new ArrayList<>(edgeCount);
            for (int i = 0; i < edgeCount; i++) {
                int from = in.readInt();
                int to = in.readInt();
                ChoiceEdge.Kind kind = kinds[in.readByte()];
                String text = readString(in);
                int line = in.readInt();
                ConditionGuard guard = null;
                if (in.readBoolean()) {
                    String source = readString(in);
                    guard = new ConditionGuard(source, readGuard(in));
                }
                edges.add(new ChoiceEdge(i, from, to, kind, text, guard, line));
            }
            if (in.read() != -1) {
                throw new IllegalArgumentException("überzählige Bytes");
            }
            return new StoryGraph(nodes, edges);
        } catch (EOFException ex) {
            throw new IllegalArgumentException("abgeschnittener Story-Graph", ex);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private static void writeGuard(DataOutputStream out, GuardExpr expr) throws IOException {
        switch (expr) {
            case GuardExpr.Literal l -> {
                out.writeByte(G_LITERAL);
                out.writeByte(l.kind().ordinal());
                writeString(out, l.text());
            }
            case GuardExpr.Ref r -> {
                out.writeByte(G_REF);
                writeString(out, r.name());
            }
            case GuardExpr.Unary u -> {
                out.writeByte(G_UNARY);
                writeString(out, u.op());
                writeGuard(out, u.operand());
            }
            case GuardExpr.Binary b -> {
                out.writeByte(G_BINARY);
                writeString(out, b.op());
                writeGuard(out, b.left());
                writeGuard(out, b.right());
            }
            case GuardExpr.Call c -> {
                out.writeByte(G_CALL);
                writeGuard(out, c.callee());
                out.writeInt(c.args().size());
                for (GuardExpr arg : c.args()) {
                    writeGuard(out, arg);
                }
            }
            case GuardExpr.Member m -> {
                out.writeByte(G_MEMBER);
                writeGuard(out, m.target());
                writeString(out, m.name());
            }
            case GuardExpr.Index ix -> {
                out.writeByte(G_INDEX);
                writeGuard(out, ix.target());
                writeGuard(out, ix.index());
            }
            case GuardExpr.Raw raw -> {
                out.writeByte(G_RAW);
                writeString(out, raw.source());
            }
        }
    }

    private static GuardExpr readGuard(DataInputStream in) throws IOException {
        int tag = in.readByte();
        return switch (tag) {
            case G_LITERAL -> new GuardExpr.Literal(GuardExpr.LiteralKind.values()[in.readByte()], readString(in));
            case G_REF -> new GuardExpr.Ref(readString(in));
            case G_UNARY -> new GuardExpr.Unary(readString(in), readGuard(in));
            case G_BINARY -> {
                String op = readString(in);
                GuardExpr left = readGuard(in);
                yield new GuardExpr.Binary(op, left, readGuard(in));
            }
            case G_CALL -> {
                GuardExpr callee = readGuard(in);
                int n = in.readInt();
                List<GuardExpr> args = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    args.add(readGuard(in));
                }
                yield new GuardExpr.Call(callee, args);
            }
            case G_MEMBER -> {
                GuardExpr target = readGuard(in);
                yield new GuardExpr.Member(target, readString(in));
            }
            case G_INDEX -> {
                GuardExpr target = readGuard(in);
                yield new GuardExpr.Index(target, readGuard(in));
            }
            case G_RAW -> new GuardExpr.Raw(readString(in));
            default -> throw new IllegalArgumentException("unbekannter Guard-Knoten " + tag);
        };
    }

    private static void writeString(DataOutputStream out, String s) throws IOException {
        if (s == null) {
            out.writeInt(-1);
            return;
        }
        byte[] utf8 = s.getBytes(StandardCharsets.UTF_8);
        out.writeInt(utf8.length);
        out.write(utf8);
    }

    private static String readString(DataInputStream in) throws IOException {
        int len = in.readInt();
        if (len < 0) {
            return null;
        }
        byte[] utf8 = new byte[len];
        in.readFully(utf8);
        return new String(utf8, StandardCharsets.UTF_8);
    }
}
