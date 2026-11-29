package de.swfdtf.tools;

import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Liest Skelett, Skin-Cluster und Animationen aus dem FBX-Binärformat (7.x) in ein {@link ImportedRig}
 * ({@code #4827}), in reinem Java ({@link Inflater} für komprimierte Arrays).
 *
 * <p>Unterstützt: Knotenbaum mit 32- und 64-Bit-Offsets (Version &lt; / ≥ 7500), alle Eigenschaftstypen,
 * {@code GlobalSettings} ({@code UpAxis}, {@code UpAxisSign}, {@code UnitScaleFactor}), {@code Model}-Knoten
 * ({@code LimbNode}/{@code Root}/{@code Null}) mit {@code Lcl Translation/Rotation/Scaling} und {@code PreRotation}
 * bei Rotationsreihenfolge XYZ, {@code Deformer}-Cluster ({@code Indexes}, {@code Weights}, {@code Transform},
 * {@code TransformLink}) und Animationen ({@code AnimationStack → Layer → CurveNode → Curve}, lineare
 * Interpolation der Schlüssel). Nicht unterstützt (wird abgelehnt statt still verzerrt): FBX-ASCII, andere
 * Rotationsreihenfolgen, Pivots/Offsets/{@code PostRotation}.</p>
 */
final class FbxSkeletonReader {

    private static final byte[] MAGIC = "Kaydara FBX Binary  \0".getBytes(StandardCharsets.ISO_8859_1);
    private static final double TICKS_PER_SECOND = 46_186_158_000.0;

    /** FBX-Knoten. */
    record Node(String name, List<Object> props, List<Node> children) {

        Node child(String childName) {
            for (Node c : children) {
                if (c.name.equals(childName)) {
                    return c;
                }
            }
            return null;
        }

        List<Node> all(String childName) {
            List<Node> out = new ArrayList<>();
            for (Node c : children) {
                if (c.name.equals(childName)) {
                    out.add(c);
                }
            }
            return out;
        }
    }

    private final ByteBuffer in;
    private final boolean wide;

    private FbxSkeletonReader(byte[] data) {
        this.in = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int version = in.getInt(23);
        this.wide = version >= 7500;
    }

    static boolean isBinaryFbx(byte[] source) {
        return source.length > 27 && Arrays.equals(Arrays.copyOf(source, MAGIC.length), MAGIC);
    }

    /**
     * Parst den Knotenbaum.
     *
     * @param source Quellbytes
     * @return Wurzelknoten (Name leer) mit allen Top-Level-Knoten
     */
    static Node parse(byte[] source) {
        if (!isBinaryFbx(source)) {
            throw new IllegalArgumentException("Kein FBX-Binärformat (FBX-ASCII wird nicht unterstützt)");
        }
        FbxSkeletonReader reader = new FbxSkeletonReader(source);
        List<Node> top = new ArrayList<>();
        int pos = 27;
        while (pos < source.length) {
            int[] next = new int[1];
            Node node = reader.readNode(pos, next);
            if (node == null) {
                break;
            }
            top.add(node);
            pos = next[0];
        }
        return new Node("", List.of(), top);
    }

    private Node readNode(int pos, int[] next) {
        long end;
        long numProps;
        int p = pos;
        if (wide) {
            end = in.getLong(p);
            numProps = in.getLong(p + 8);
            p += 24;
        } else {
            end = in.getInt(p) & 0xFFFFFFFFL;
            numProps = in.getInt(p + 4) & 0xFFFFFFFFL;
            p += 12;
        }
        int nameLen = in.get(p) & 0xFF;
        p++;
        if (end == 0) {
            next[0] = p + nameLen;
            return null;
        }
        String name = new String(in.array(), p, nameLen, StandardCharsets.UTF_8);
        p += nameLen;
        List<Object> props = new ArrayList<>();
        for (long i = 0; i < numProps; i++) {
            p = readProperty(p, props);
        }
        List<Node> children = new ArrayList<>();
        while (p < end) {
            int[] after = new int[1];
            Node child = readNode(p, after);
            p = after[0];
            if (child == null) {
                break;
            }
            children.add(child);
        }
        next[0] = (int) end;
        return new Node(name, props, children);
    }

    private int readProperty(int p, List<Object> props) {
        char type = (char) in.get(p);
        p++;
        switch (type) {
            case 'Y' -> {
                props.add((int) in.getShort(p));
                return p + 2;
            }
            case 'C' -> {
                props.add(in.get(p) != 0);
                return p + 1;
            }
            case 'I' -> {
                props.add(in.getInt(p));
                return p + 4;
            }
            case 'F' -> {
                props.add((double) in.getFloat(p));
                return p + 4;
            }
            case 'D' -> {
                props.add(in.getDouble(p));
                return p + 8;
            }
            case 'L' -> {
                props.add(in.getLong(p));
                return p + 8;
            }
            case 'S', 'R' -> {
                int len = in.getInt(p);
                byte[] raw = Arrays.copyOfRange(in.array(), p + 4, p + 4 + len);
                props.add(type == 'S' ? new String(raw, StandardCharsets.UTF_8) : raw);
                return p + 4 + len;
            }
            case 'f', 'd', 'l', 'i', 'b' -> {
                int count = in.getInt(p);
                int encoding = in.getInt(p + 4);
                int compressed = in.getInt(p + 8);
                int elem = type == 'd' || type == 'l' ? 8 : type == 'b' ? 1 : 4;
                byte[] raw = Arrays.copyOfRange(in.array(), p + 12, p + 12 + compressed);
                if (encoding == 1) {
                    raw = inflate(raw, count * elem);
                } else if (encoding != 0) {
                    throw new IllegalArgumentException("Unbekannte FBX-Array-Kodierung " + encoding);
                }
                ByteBuffer a = ByteBuffer.wrap(raw).order(ByteOrder.LITTLE_ENDIAN);
                double[] values = new double[count];
                long[] longs = type == 'l' ? new long[count] : null;
                for (int i = 0; i < count; i++) {
                    switch (type) {
                        case 'f' -> values[i] = a.getFloat(i * 4);
                        case 'd' -> values[i] = a.getDouble(i * 8);
                        case 'i' -> values[i] = a.getInt(i * 4);
                        case 'b' -> values[i] = a.get(i);
                        default -> longs[i] = a.getLong(i * 8);
                    }
                }
                props.add(longs != null ? longs : values);
                return p + 12 + compressed;
            }
            default -> throw new IllegalArgumentException("Unbekannter FBX-Eigenschaftstyp '" + type + "'");
        }
    }

    private static byte[] inflate(byte[] data, int expected) {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(data);
            ByteArrayOutputStream out = new ByteArrayOutputStream(expected);
            byte[] buf = new byte[8192];
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                out.write(buf, 0, n);
            }
            byte[] result = out.toByteArray();
            if (result.length != expected) {
                throw new IllegalArgumentException("FBX-Array hat falsche Länge");
            }
            return result;
        } catch (DataFormatException e) {
            throw new IllegalArgumentException("Defektes zlib-Array in FBX", e);
        } finally {
            inflater.end();
        }
    }

    /** Liest Properties70 als Name → Werte (ab Index 4). */
    private static Map<String, List<Object>> properties(Node node) {
        Map<String, List<Object>> out = new HashMap<>();
        Node p70 = node == null ? null : node.child("Properties70");
        if (p70 != null) {
            for (Node p : p70.all("P")) {
                out.put((String) p.props().get(0), p.props().subList(4, p.props().size()));
            }
        }
        return out;
    }

    private static double[] vec(Map<String, List<Object>> props, String key, double dx, double dy, double dz) {
        List<Object> v = props.get(key);
        if (v == null || v.size() < 3) {
            return new double[] {dx, dy, dz};
        }
        return new double[] {((Number) v.get(0)).doubleValue(), ((Number) v.get(1)).doubleValue(),
            ((Number) v.get(2)).doubleValue()};
    }

    private static double scalar(Map<String, List<Object>> props, String key, double def) {
        List<Object> v = props.get(key);
        return v == null || v.isEmpty() ? def : ((Number) v.get(0)).doubleValue();
    }

    /** Euler-Winkel (Grad, Reihenfolge XYZ: erst X, dann Y, dann Z) → Quaternion. */
    static double[] eulerXyz(double xDeg, double yDeg, double zDeg) {
        double[] qx = {Math.sin(Math.toRadians(xDeg) / 2), 0, 0, Math.cos(Math.toRadians(xDeg) / 2)};
        double[] qy = {0, Math.sin(Math.toRadians(yDeg) / 2), 0, Math.cos(Math.toRadians(yDeg) / 2)};
        double[] qz = {0, 0, Math.sin(Math.toRadians(zDeg) / 2), Math.cos(Math.toRadians(zDeg) / 2)};
        return SkeletonImporter.quatMul(qz, SkeletonImporter.quatMul(qy, qx));
    }

    /** Animationskurve (lineare Interpolation). */
    private record Curve(double[] times, double[] values) {
        double eval(double t) {
            int n = times.length;
            if (n == 0) {
                return 0;
            }
            if (t <= times[0]) {
                return values[0];
            }
            if (t >= times[n - 1]) {
                return values[n - 1];
            }
            int k = Arrays.binarySearch(times, t);
            if (k >= 0) {
                return values[k];
            }
            int k1 = -k - 1;
            int k0 = k1 - 1;
            double u = (t - times[k0]) / (times[k1] - times[k0]);
            return values[k0] + (values[k1] - values[k0]) * u;
        }
    }

    /**
     * Liest ein FBX-Binär-Rig.
     *
     * @param source Quellbytes
     * @return Rig
     */
    static ImportedRig read(byte[] source) {
        Node root;
        try {
            root = parse(source);
        } catch (IndexOutOfBoundsException | BufferUnderflowException e) {
            throw new IllegalArgumentException("Abgeschnittene FBX-Datei", e);
        }
        ImportedRig rig = new ImportedRig();
        Map<String, List<Object>> global = properties(root.child("GlobalSettings"));
        rig.upAxis = (int) scalar(global, "UpAxis", 1);
        rig.upSign = (int) scalar(global, "UpAxisSign", 1);
        rig.unitScale = scalar(global, "UnitScaleFactor", 1.0) / 100.0;
        Node objects = root.child("Objects");
        Node connections = root.child("Connections");
        if (objects == null) {
            throw new IllegalArgumentException("FBX ohne Objects");
        }
        Map<Long, Node> byId = new LinkedHashMap<>();
        for (Node o : objects.children()) {
            if (!o.props().isEmpty() && o.props().get(0) instanceof Long id) {
                byId.put(id, o);
            }
        }
        Map<Long, Long> parentOf = new HashMap<>();
        Map<Long, List<Long>> childrenOf = new HashMap<>();
        Map<Long, List<Object[]>> propertyLinks = new HashMap<>();
        if (connections != null) {
            for (Node c : connections.all("C")) {
                String kind = (String) c.props().get(0);
                long child = (Long) c.props().get(1);
                long parent = (Long) c.props().get(2);
                if ("OO".equals(kind)) {
                    childrenOf.computeIfAbsent(parent, k -> new ArrayList<>()).add(child);
                    Node pn = byId.get(parent);
                    Node cn = byId.get(child);
                    if (cn != null && "Model".equals(cn.name()) && (parent == 0 || pn != null
                            && "Model".equals(pn.name()))) {
                        parentOf.put(child, parent);
                    }
                } else if ("OP".equals(kind)) {
                    propertyLinks.computeIfAbsent(parent, k -> new ArrayList<>())
                            .add(new Object[] {child, c.props().get(3)});
                }
            }
        }
        // Skelett-Bones: LimbNode/Root/Skeleton-Modelle und ihre Modell-Vorfahren
        Map<Long, Boolean> required = new HashMap<>();
        for (Map.Entry<Long, Node> e : byId.entrySet()) {
            Node n = e.getValue();
            if ("Model".equals(n.name()) && n.props().size() > 2) {
                String type = (String) n.props().get(2);
                if ("LimbNode".equals(type) || "Root".equals(type) || "Limb".equals(type)) {
                    for (Long id = e.getKey(); id != null && id != 0; id = parentOf.get(id)) {
                        required.put(id, Boolean.TRUE);
                    }
                }
            }
        }
        Map<Long, Integer> boneOf = new HashMap<>();
        Map<Integer, double[]> preRotations = new HashMap<>();
        for (Map.Entry<Long, Node> e : byId.entrySet()) {
            long id = e.getKey();
            if (required.containsKey(id) && parentOf.getOrDefault(id, 0L) == 0L) {
                addModel(id, -1, byId, childrenOf, required, rig, boneOf, preRotations);
            }
        }
        readClusters(byId, childrenOf, boneOf, rig);
        readAnimations(root, byId, childrenOf, propertyLinks, boneOf, preRotations, rig);
        return rig;
    }

    private static void addModel(long id, int parentBone, Map<Long, Node> byId, Map<Long, List<Long>> childrenOf,
                                 Map<Long, Boolean> required, ImportedRig rig, Map<Long, Integer> boneOf,
                                 Map<Integer, double[]> preRotations) {
        Node model = byId.get(id);
        Map<String, List<Object>> props = properties(model);
        if (scalar(props, "RotationOrder", 0) != 0) {
            throw new IllegalArgumentException("Nur FBX-Rotationsreihenfolge XYZ wird unterstützt");
        }
        for (String unsupported : new String[] {"RotationOffset", "RotationPivot", "ScalingOffset", "ScalingPivot",
            "PostRotation"}) {
            double[] v = vec(props, unsupported, 0, 0, 0);
            if (v[0] != 0 || v[1] != 0 || v[2] != 0) {
                throw new IllegalArgumentException("FBX-Eigenschaft " + unsupported + " wird nicht unterstützt");
            }
        }
        double[] t = vec(props, "Lcl Translation", 0, 0, 0);
        double[] r = vec(props, "Lcl Rotation", 0, 0, 0);
        double[] s = vec(props, "Lcl Scaling", 1, 1, 1);
        double[] pre = vec(props, "PreRotation", 0, 0, 0);
        double[] qPre = eulerXyz(pre[0], pre[1], pre[2]);
        double[] q = SkeletonImporter.quatMul(qPre, eulerXyz(r[0], r[1], r[2]));
        String name = ((String) model.props().get(1)).split("\0", 2)[0];
        String unique = name.isEmpty() ? "bone" : name;
        for (int k = 2; rig.names.contains(unique); k++) {
            unique = name + "_" + k;
        }
        int bone = rig.add(unique, parentBone, new float[] {(float) t[0], (float) t[1], (float) t[2], (float) q[0],
            (float) q[1], (float) q[2], (float) q[3], (float) s[0], (float) s[1], (float) s[2]}, null);
        boneOf.put(id, bone);
        preRotations.put(bone, qPre);
        for (Long child : childrenOf.getOrDefault(id, List.of())) {
            if (required.containsKey(child)) {
                addModel(child, bone, byId, childrenOf, required, rig, boneOf, preRotations);
            }
        }
    }

    private static void readClusters(Map<Long, Node> byId, Map<Long, List<Long>> childrenOf,
                                     Map<Long, Integer> boneOf, ImportedRig rig) {
        int vertexCount = 0;
        for (Node n : byId.values()) {
            if ("Geometry".equals(n.name()) && n.child("Vertices") != null) {
                vertexCount = Math.max(vertexCount, ((double[]) n.child("Vertices").props().get(0)).length / 3);
            }
        }
        List<List<double[]>> influences = new ArrayList<>();
        for (int v = 0; v < vertexCount; v++) {
            influences.add(new ArrayList<>());
        }
        for (Map.Entry<Long, Node> e : byId.entrySet()) {
            Node n = e.getValue();
            if (!"Deformer".equals(n.name()) || n.props().size() < 3 || !"Cluster".equals(n.props().get(2))) {
                continue;
            }
            Integer bone = null;
            for (Long child : childrenOf.getOrDefault(e.getKey(), List.of())) {
                bone = boneOf.getOrDefault(child, bone);
            }
            if (bone == null) {
                continue;
            }
            if (n.child("TransformLink") == null) {
                throw new IllegalArgumentException("FBX-Cluster ohne TransformLink");
            }
            double[] link = (double[]) n.child("TransformLink").props().get(0);
            double[] transform = n.child("Transform") == null ? SkeletonImporter.trsMatrix(new double[3],
                    new double[] {0, 0, 0, 1}, 1) : (double[]) n.child("Transform").props().get(0);
            double[] ibm = SkeletonImporter.mul(SkeletonImporter.invertAffine(link), transform);
            float[] out = new float[16];
            for (int i = 0; i < 16; i++) {
                out[i] = (float) ibm[i];
            }
            rig.inverseBind.set(bone, out);
            Node indexes = n.child("Indexes");
            Node weights = n.child("Weights");
            if (indexes != null && weights != null) {
                double[] idx = (double[]) indexes.props().get(0);
                double[] w = (double[]) weights.props().get(0);
                for (int i = 0; i < idx.length; i++) {
                    int v = (int) idx[i];
                    if (v >= 0 && v < vertexCount) {
                        influences.get(v).add(new double[] {bone, w[i]});
                    }
                }
            }
        }
        rig.vertexCount = vertexCount;
        rig.skinBones = new int[vertexCount * 4];
        rig.skinWeights = new float[vertexCount * 4];
        for (int v = 0; v < vertexCount; v++) {
            List<double[]> list = influences.get(v);
            list.sort((a, b) -> Double.compare(b[1], a[1]));
            for (int k = 0; k < 4 && k < list.size(); k++) {
                rig.skinBones[v * 4 + k] = (int) list.get(k)[0];
                rig.skinWeights[v * 4 + k] = (float) list.get(k)[1];
            }
        }
    }

    private static void readAnimations(Node root, Map<Long, Node> byId, Map<Long, List<Long>> childrenOf,
                                       Map<Long, List<Object[]>> propertyLinks, Map<Long, Integer> boneOf,
                                       Map<Integer, double[]> preRotations, ImportedRig rig) {
        for (Map.Entry<Long, Node> stackEntry : byId.entrySet()) {
            Node stack = stackEntry.getValue();
            if (!"AnimationStack".equals(stack.name())) {
                continue;
            }
            // Kurvenknoten: Bone → [T, R, S] mit je drei Kurven (oder Standardwerten)
            Map<Integer, Curve[][]> tracks = new HashMap<>();
            Map<Integer, double[][]> defaults = new HashMap<>();
            double duration = 0;
            for (Long layerId : childrenOf.getOrDefault(stackEntry.getKey(), List.of())) {
                for (Long curveNodeId : childrenOf.getOrDefault(layerId, List.of())) {
                    Node curveNode = byId.get(curveNodeId);
                    if (curveNode == null || !"AnimationCurveNode".equals(curveNode.name())) {
                        continue;
                    }
                    int bone = -1;
                    int slot = -1;
                    for (Map.Entry<Long, List<Object[]>> link : propertyLinks.entrySet()) {
                        for (Object[] l : link.getValue()) {
                            if (l[0].equals(curveNodeId) && boneOf.containsKey(link.getKey())) {
                                bone = boneOf.get(link.getKey());
                                slot = switch ((String) l[1]) {
                                    case "Lcl Translation" -> 0;
                                    case "Lcl Rotation" -> 1;
                                    case "Lcl Scaling" -> 2;
                                    default -> -1;
                                };
                            }
                        }
                    }
                    if (bone < 0 || slot < 0) {
                        continue;
                    }
                    Map<String, List<Object>> cnProps = properties(curveNode);
                    double[] def = {scalar(cnProps, "d|X", 0), scalar(cnProps, "d|Y", 0), scalar(cnProps, "d|Z", 0)};
                    defaults.computeIfAbsent(bone, k -> new double[3][])[slot] = def;
                    Curve[] curves = new Curve[3];
                    for (Object[] l : propertyLinks.getOrDefault(curveNodeId, List.of())) {
                        Node curve = byId.get((Long) l[0]);
                        int axis = switch ((String) l[1]) {
                            case "d|X" -> 0;
                            case "d|Y" -> 1;
                            case "d|Z" -> 2;
                            default -> -1;
                        };
                        if (curve == null || axis < 0) {
                            continue;
                        }
                        long[] ticks = (long[]) curve.child("KeyTime").props().get(0);
                        double[] values = (double[]) curve.child("KeyValueFloat").props().get(0);
                        double[] times = new double[ticks.length];
                        for (int i = 0; i < ticks.length; i++) {
                            times[i] = ticks[i] / TICKS_PER_SECOND;
                            duration = Math.max(duration, times[i]);
                        }
                        curves[axis] = new Curve(times, values);
                    }
                    tracks.computeIfAbsent(bone, k -> new Curve[3][])[slot] = curves;
                }
            }
            String name = ((String) stack.props().get(1)).split("\0", 2)[0];
            rig.animations.add(new ImportedRig.Animation(name.isEmpty() ? "take" : name, duration,
                    (bone, time, rest, out) -> {
                        System.arraycopy(rest, 0, out, 0, 10);
                        Curve[][] bt = tracks.get(bone);
                        if (bt == null) {
                            return;
                        }
                        double[][] dv = defaults.get(bone);
                        for (int slot = 0; slot < 3; slot++) {
                            if (bt[slot] == null) {
                                continue;
                            }
                            double[] v = new double[3];
                            for (int a = 0; a < 3; a++) {
                                v[a] = bt[slot][a] != null ? bt[slot][a].eval(time) : dv[slot][a];
                            }
                            if (slot == 1) {
                                double[] q = SkeletonImporter.quatMul(preRotations.get(bone),
                                        eulerXyz(v[0], v[1], v[2]));
                                for (int c = 0; c < 4; c++) {
                                    out[3 + c] = (float) q[c];
                                }
                            } else {
                                int o = slot == 0 ? 0 : 7;
                                for (int a = 0; a < 3; a++) {
                                    out[o + a] = (float) v[a];
                                }
                            }
                        }
                    }));
        }
    }
}
