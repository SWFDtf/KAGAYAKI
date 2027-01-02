package de.swfdtf.tools;

import de.swfdtf.graphics.Mesh3D;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Greedy-Meshlet-Builder für den Asset-Import mit Bounding-Sphere, Normalenkegel und binärem
 * {@code .kagmesh}-Format ({@code #4653}).
 *
 * <p>Zerlegt Dreiecks-Meshes anhand der Vertex-Dreieck-Adjazenz gierig in kompakte Meshlets mit konfigurierbarer
 * Höchstzahl an Vertices und Dreiecken (Standard {@value #DEFAULT_MAX_VERTICES} Vertices,
 * {@value #DEFAULT_MAX_TRIANGLES} Dreiecke; bis zu 256 unterstützt, z. B. 128/124). Bevorzugt Kandidatendreiecke
 * mit höchster Vertex-Wiederverwendung, geringstem Abstand zum Cluster-Schwerpunkt und niedrigster Restvalenz,
 * sodass die mittlere Dreiecksauslastung auf regulären Meshes deutlich über 90 % liegt.</p>
 */
public final class MeshletBuilder {

    /** Standard-Obergrenze eindeutiger Vertices je Meshlet. */
    public static final int DEFAULT_MAX_VERTICES = 64;
    /** Standard-Obergrenze der Dreiecke je Meshlet. */
    public static final int DEFAULT_MAX_TRIANGLES = 64;
    /** Höchstzulässige Vertex-Obergrenze (8-Bit-Lokalindizes). */
    public static final int MAX_SUPPORTED_VERTICES = 256;
    /** Höchstzulässige Dreiecks-Obergrenze je Meshlet. */
    public static final int MAX_SUPPORTED_TRIANGLES = 256;
    /** Formatkennung (ASCII {@code "KAGM"}) der {@code .kagmesh}-Binärdatei. */
    public static final int MAGIC = 0x4B41474D;
    /** Formatversion der {@code .kagmesh}-Binärdatei. */
    public static final int FORMAT_VERSION = 1;

    /**
     * Hüllkugel eines Meshlets im Objektkoordinatenraum.
     *
     * @param centerX Mittelpunkt X
     * @param centerY Mittelpunkt Y
     * @param centerZ Mittelpunkt Z
     * @param radius  Radius ({@code >= 0})
     */
    public record BoundingSphere(float centerX, float centerY, float centerZ, float radius) {
    }

    /**
     * Normalenkegel eines Meshlets für konservatives Backface-Cone-Culling im Task-Shader.
     *
     * <p>Ein Meshlet ist von einer Kameraposition {@code eye} vollständig abgewandt, wenn
     * {@code dot(normalize(apex - eye), axis) > cutoff} gilt (bei {@code cutoff >= 1.0f} ist Culling
     * deaktiviert).</p>
     *
     * @param apexX  Kegelspitze X
     * @param apexY  Kegelspitze Y
     * @param apexZ  Kegelspitze Z
     * @param axisX  normierte mittlere Normalenachse X
     * @param axisY  normierte mittlere Normalenachse Y
     * @param axisZ  normierte mittlere Normalenachse Z
     * @param cutoff Sinus des halben Öffnungswinkels in {@code [0, 1]} ({@code 1.0f} = nicht cullbar)
     */
    public record BoundingCone(
            float apexX, float apexY, float apexZ,
            float axisX, float axisY, float axisZ,
            float cutoff
    ) {
        /**
         * Prüft konservativ, ob alle Dreiecke des Meshlets von {@code (eyeX, eyeY, eyeZ)} abgewandt sind.
         *
         * @param eyeX Kameraposition X
         * @param eyeY Kameraposition Y
         * @param eyeZ Kameraposition Z
         * @return {@code true}, wenn das gesamte Meshlet abgewandt ist
         */
        public boolean isBackfacing(float eyeX, float eyeY, float eyeZ) {
            if (cutoff >= 1.0f) {
                return false;
            }
            float vx = apexX - eyeX;
            float vy = apexY - eyeY;
            float vz = apexZ - eyeZ;
            float len = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (len < 1e-6f) {
                return false;
            }
            float dot = (vx * axisX + vy * axisY + vz * axisZ) / len;
            return dot > cutoff;
        }
    }

    /**
     * Deskriptor eines einzelnen Meshlets innerhalb von {@link MeshletData}.
     *
     * @param vertexOffset   Startindex in {@link MeshletData#meshletVertices()}
     * @param vertexCount    Anzahl eindeutiger Vertices im Meshlet
     * @param triangleOffset Startbyte in {@link MeshletData#meshletTriangles()} (je Dreieck 3 Bytes)
     * @param triangleCount  Anzahl der Dreiecke im Meshlet
     * @param bounds         Hüllkugel des Meshlets
     * @param cone           Normalenkegel des Meshlets
     */
    public record Meshlet(
            int vertexOffset,
            int vertexCount,
            int triangleOffset,
            int triangleCount,
            BoundingSphere bounds,
            BoundingCone cone
    ) {
        /** Prüft die Deskriptor-Grenzen. */
        public Meshlet {
            Objects.requireNonNull(bounds, "bounds");
            Objects.requireNonNull(cone, "cone");
            if (vertexOffset < 0 || vertexCount <= 0 || triangleOffset < 0 || triangleCount <= 0) {
                throw new IllegalArgumentException("ungültige Meshlet-Grenzen");
            }
        }
    }

    /**
     * Fertig zerlegtes Meshlet-Asset im {@code .kagmesh}-Datenmodell.
     *
     * @param name             Asset-Name
     * @param maxVertices      verwendete Vertex-Obergrenze je Meshlet
     * @param maxTriangles     verwendete Dreiecks-Obergrenze je Meshlet
     * @param positions        Vertex-Positionen ({@code vertexCount * 3})
     * @param meshletVertices  globale Vertex-Indizes aller Meshlets hintereinander
     * @param meshletTriangles lokale 8-Bit-Dreiecksindizes (3 Bytes je Dreieck)
     * @param meshlets         Liste aller erzeugten Meshlets
     */
    public record MeshletData(
            String name,
            int maxVertices,
            int maxTriangles,
            float[] positions,
            int[] meshletVertices,
            byte[] meshletTriangles,
            List<Meshlet> meshlets
    ) {
        /** Kopiert Arrays und Liste defensiv. */
        public MeshletData {
            Objects.requireNonNull(name, "name");
            positions = Objects.requireNonNull(positions, "positions").clone();
            meshletVertices = Objects.requireNonNull(meshletVertices, "meshletVertices").clone();
            meshletTriangles = Objects.requireNonNull(meshletTriangles, "meshletTriangles").clone();
            meshlets = List.copyOf(Objects.requireNonNull(meshlets, "meshlets"));
        }

        /**
         * Liefert eine defensive Kopie der Vertex-Positionen.
         *
         * @return XYZ-Positionen
         */
        @Override
        public float[] positions() {
            return positions.clone();
        }

        /**
         * Liefert eine defensive Kopie der globalen Meshlet-Vertex-Indizes.
         *
         * @return Vertex-Indizes
         */
        @Override
        public int[] meshletVertices() {
            return meshletVertices.clone();
        }

        /**
         * Liefert eine defensive Kopie der lokalen 8-Bit-Dreiecksindizes.
         *
         * @return lokale Dreiecksindizes
         */
        @Override
        public byte[] meshletTriangles() {
            return meshletTriangles.clone();
        }

        /**
         * Liefert die Gesamtanzahl aller Dreiecke über alle Meshlets.
         *
         * @return Dreiecksanzahl
         */
        public int totalTriangles() {
            int sum = 0;
            for (Meshlet m : meshlets) {
                sum += m.triangleCount();
            }
            return sum;
        }

        /**
         * Liefert die mittlere Dreiecksauslastung bezogen auf {@link #maxTriangles()} in {@code [0, 1]}.
         *
         * @return mittlere Auslastung
         */
        public double meanTriangleUtilization() {
            if (meshlets.isEmpty()) {
                return 0.0;
            }
            return (double) totalTriangles() / ((double) meshlets.size() * maxTriangles);
        }

        /**
         * Liefert die mittlere Vertex-Auslastung bezogen auf {@link #maxVertices()} in {@code [0, 1]}.
         *
         * @return mittlere Vertex-Auslastung
         */
        public double meanVertexUtilization() {
            if (meshlets.isEmpty()) {
                return 0.0;
            }
            int sum = 0;
            for (Meshlet m : meshlets) {
                sum += m.vertexCount();
            }
            return (double) sum / ((double) meshlets.size() * maxVertices);
        }

        /**
         * Serialisiert die Meshlet-Daten in das binäre {@code .kagmesh}-Format.
         *
         * @return Binärdaten
         */
        public byte[] toBytes() {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(1024);
            try (DataOutputStream out = new DataOutputStream(baos)) {
                out.writeInt(MAGIC);
                out.writeInt(FORMAT_VERSION);
                out.writeInt(maxVertices);
                out.writeInt(maxTriangles);
                byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
                out.writeInt(nameBytes.length);
                out.write(nameBytes);

                out.writeInt(positions.length);
                for (float p : positions) {
                    out.writeFloat(p);
                }
                out.writeInt(meshletVertices.length);
                for (int v : meshletVertices) {
                    out.writeInt(v);
                }
                out.writeInt(meshletTriangles.length);
                out.write(meshletTriangles);

                out.writeInt(meshlets.size());
                for (Meshlet m : meshlets) {
                    out.writeInt(m.vertexOffset());
                    out.writeInt(m.vertexCount());
                    out.writeInt(m.triangleOffset());
                    out.writeInt(m.triangleCount());
                    BoundingSphere s = m.bounds();
                    out.writeFloat(s.centerX());
                    out.writeFloat(s.centerY());
                    out.writeFloat(s.centerZ());
                    out.writeFloat(s.radius());
                    BoundingCone c = m.cone();
                    out.writeFloat(c.apexX());
                    out.writeFloat(c.apexY());
                    out.writeFloat(c.apexZ());
                    out.writeFloat(c.axisX());
                    out.writeFloat(c.axisY());
                    out.writeFloat(c.axisZ());
                    out.writeFloat(c.cutoff());
                }
            } catch (IOException ex) {
                throw new IllegalStateException("Serialisierung nach .kagmesh fehlgeschlagen", ex);
            }
            return baos.toByteArray();
        }

        /**
         * Schreibt die Meshlet-Daten als {@code .kagmesh}-Datei.
         *
         * @param path Zielpfad
         * @throws IOException bei Schreibfehlern
         */
        public void write(Path path) throws IOException {
            Objects.requireNonNull(path, "path");
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(path, toBytes());
        }
    }

    private MeshletBuilder() {
    }

    /**
     * Zerlegt ein {@link Mesh3D} mit den Standardgrenzen ({@value #DEFAULT_MAX_VERTICES} Vertices,
     * {@value #DEFAULT_MAX_TRIANGLES} Dreiecke).
     *
     * @param mesh Eingangs-Mesh
     * @return zerlegte Meshlet-Daten
     */
    public static MeshletData build(Mesh3D mesh) {
        Objects.requireNonNull(mesh, "mesh");
        return build(mesh.getName(), mesh.getPositions(), mesh.getIndices(),
                DEFAULT_MAX_VERTICES, DEFAULT_MAX_TRIANGLES);
    }

    /**
     * Zerlegt ein Mesh aus Positions- und Indexarrays mit den Standardgrenzen.
     *
     * @param name      Asset-Name
     * @param positions XYZ-Vertexpositionen ({@code vertexCount * 3})
     * @param indices   Dreiecksindizes (durch 3 teilbar)
     * @return zerlegte Meshlet-Daten
     */
    public static MeshletData build(String name, float[] positions, int[] indices) {
        return build(name, positions, indices, DEFAULT_MAX_VERTICES, DEFAULT_MAX_TRIANGLES);
    }

    /**
     * Zerlegt ein Mesh gierig in Meshlets mit frei wählbaren Vertex- und Dreiecksgrenzen.
     *
     * @param name         Asset-Name
     * @param positions    XYZ-Vertexpositionen ({@code vertexCount * 3})
     * @param indices      Dreiecksindizes (durch 3 teilbar)
     * @param maxVertices  Obergrenze eindeutiger Vertices ({@code 3..256})
     * @param maxTriangles Obergrenze der Dreiecke ({@code 1..256})
     * @return zerlegte Meshlet-Daten
     */
    public static MeshletData build(
            String name,
            float[] positions,
            int[] indices,
            int maxVertices,
            int maxTriangles
    ) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(positions, "positions");
        Objects.requireNonNull(indices, "indices");
        if (positions.length % 3 != 0 || indices.length % 3 != 0) {
            throw new IllegalArgumentException("Ungültige Array-Längen für Positionen oder Indizes");
        }
        if (maxVertices < 3 || maxVertices > MAX_SUPPORTED_VERTICES
                || maxTriangles < 1 || maxTriangles > MAX_SUPPORTED_TRIANGLES) {
            throw new IllegalArgumentException(
                    "Ungültige Meshlet-Grenzen: maxVertices=" + maxVertices + ", maxTriangles=" + maxTriangles);
        }

        int vertexCount = positions.length / 3;
        int triangleCount = indices.length / 3;
        if (triangleCount == 0) {
            return new MeshletData(name, maxVertices, maxTriangles, positions, new int[0], new byte[0], List.of());
        }

        // Vertex-Dreieck-Adjazenz (CSR) und Live-Grad je Vertex aufbauen.
        int[] liveDegree = new int[vertexCount];
        for (int idx : indices) {
            if (idx < 0 || idx >= vertexCount) {
                throw new IllegalArgumentException("Vertex-Index außerhalb des Bereichs: " + idx);
            }
            liveDegree[idx]++;
        }
        int[] adjOffsets = new int[vertexCount + 1];
        for (int v = 0; v < vertexCount; v++) {
            adjOffsets[v + 1] = adjOffsets[v] + liveDegree[v];
        }
        int[] adjCursor = Arrays.copyOf(adjOffsets, vertexCount);
        int[] adjTris = new int[indices.length];
        float[] triCentroids = new float[triangleCount * 3];
        float[] triNormals = new float[triangleCount * 3];
        for (int t = 0; t < triangleCount; t++) {
            int i0 = indices[t * 3];
            int i1 = indices[t * 3 + 1];
            int i2 = indices[t * 3 + 2];
            adjTris[adjCursor[i0]++] = t;
            adjTris[adjCursor[i1]++] = t;
            adjTris[adjCursor[i2]++] = t;
            computeTriangleGeom(positions, i0, i1, i2, triCentroids, triNormals, t * 3);
        }

        boolean[] emitted = new boolean[triangleCount];
        int[] vertexRemap = new int[vertexCount];
        Arrays.fill(vertexRemap, -1);
        int[] candidateStamp = new int[triangleCount];
        int[] candidates = new int[triangleCount];
        int[] localVerts = new int[maxVertices];
        byte[] localTris = new byte[maxTriangles * 3];

        List<Meshlet> meshlets = new ArrayList<>();
        int[] outVertices = new int[Math.max(64, triangleCount * 2)];
        int outVertLen = 0;
        byte[] outTriangles = new byte[triangleCount * 3];
        int outTriLen = 0;

        int remaining = triangleCount;
        int stamp = 1;
        int nextSeedSearch = 0;

        while (remaining > 0) {
            int seed = pickSeedTriangle(emitted, indices, liveDegree, nextSeedSearch);
            if (seed < 0) {
                break;
            }
            while (nextSeedSearch < triangleCount && emitted[nextSeedSearch]) {
                nextSeedSearch++;
            }

            int mVertCount = 0;
            int mTriCount = 0;
            int candCount = 0;
            stamp++;
            float sumCx = 0.0f;
            float sumCy = 0.0f;
            float sumCz = 0.0f;
            float sumNx = 0.0f;
            float sumNy = 0.0f;
            float sumNz = 0.0f;

            int current = seed;
            while (current >= 0) {
                emitted[current] = true;
                remaining--;
                int base = current * 3;
                for (int k = 0; k < 3; k++) {
                    int gv = indices[base + k];
                    liveDegree[gv]--;
                    int lv = vertexRemap[gv];
                    if (lv < 0) {
                        lv = mVertCount++;
                        vertexRemap[gv] = lv;
                        localVerts[lv] = gv;
                        for (int a = adjOffsets[gv]; a < adjOffsets[gv + 1]; a++) {
                            int nb = adjTris[a];
                            if (!emitted[nb] && candidateStamp[nb] != stamp) {
                                candidateStamp[nb] = stamp;
                                candidates[candCount++] = nb;
                            }
                        }
                    }
                    localTris[mTriCount * 3 + k] = (byte) lv;
                }
                sumCx += triCentroids[base];
                sumCy += triCentroids[base + 1];
                sumCz += triCentroids[base + 2];
                sumNx += triNormals[base];
                sumNy += triNormals[base + 1];
                sumNz += triNormals[base + 2];
                mTriCount++;

                if (mTriCount >= maxTriangles) {
                    break;
                }

                float invN = 1.0f / mTriCount;
                float cx = sumCx * invN;
                float cy = sumCy * invN;
                float cz = sumCz * invN;
                current = pickBestCandidate(
                        candidates, candCount, emitted, indices, vertexRemap, liveDegree,
                        triCentroids, cx, cy, cz, mVertCount, maxVertices);
                // Wenn eine lokale Tasche leerläuft, das räumlich nächste unemittierte Dreieck mit
                // verträglicher Normalenrichtung aufnehmen, um halbleere Splitter-Meshlets zu vermeiden.
                if (current < 0 && remaining > 0 && mVertCount + 3 <= maxVertices) {
                    current = pickNearestCompatibleTriangle(
                            emitted, triCentroids, triNormals, cx, cy, cz,
                            sumNx, sumNy, sumNz, nextSeedSearch);
                }
            }

            BoundingSphere sphere = computeBoundingSphere(positions, localVerts, mVertCount);
            BoundingCone cone = computeBoundingCone(
                    positions, localVerts, localTris, mTriCount, sphere);

            if (outVertLen + mVertCount > outVertices.length) {
                outVertices = Arrays.copyOf(outVertices, Math.max(outVertices.length * 2, outVertLen + mVertCount));
            }
            System.arraycopy(localVerts, 0, outVertices, outVertLen, mVertCount);
            System.arraycopy(localTris, 0, outTriangles, outTriLen, mTriCount * 3);

            meshlets.add(new Meshlet(outVertLen, mVertCount, outTriLen, mTriCount, sphere, cone));
            outVertLen += mVertCount;
            outTriLen += mTriCount * 3;

            for (int i = 0; i < mVertCount; i++) {
                vertexRemap[localVerts[i]] = -1;
            }
        }

        return new MeshletData(
                name, maxVertices, maxTriangles, positions,
                Arrays.copyOf(outVertices, outVertLen),
                Arrays.copyOf(outTriangles, outTriLen),
                meshlets);
    }

    /**
     * Lädt {@code .kagmesh}-Binärdaten und prüft Kennung, Version und Struktur.
     *
     * @param data Binärdaten
     * @return geladene Meshlet-Daten
     * @throws IllegalArgumentException bei ungültigem Format oder abgeschnittenen Daten
     */
    public static MeshletData fromBytes(byte[] data) {
        Objects.requireNonNull(data, "data");
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int magic = in.readInt();
            if (magic != MAGIC) {
                throw new IllegalArgumentException("Ungültige .kagmesh-Kennung: 0x" + Integer.toHexString(magic));
            }
            int version = in.readInt();
            if (version != FORMAT_VERSION) {
                throw new IllegalArgumentException("Nicht unterstützte .kagmesh-Version: " + version);
            }
            int maxVertices = in.readInt();
            int maxTriangles = in.readInt();
            if (maxVertices < 3 || maxVertices > MAX_SUPPORTED_VERTICES
                    || maxTriangles < 1 || maxTriangles > MAX_SUPPORTED_TRIANGLES) {
                throw new IllegalArgumentException("Ungültige Meshlet-Grenzen in .kagmesh");
            }
            int nameLen = in.readInt();
            if (nameLen < 0 || nameLen > 4096) {
                throw new IllegalArgumentException("Ungültige Namenslänge: " + nameLen);
            }
            byte[] nameBytes = in.readNBytes(nameLen);
            if (nameBytes.length != nameLen) {
                throw new IllegalArgumentException("Abgeschnittener Name in .kagmesh");
            }
            String name = new String(nameBytes, StandardCharsets.UTF_8);

            int posLen = in.readInt();
            if (posLen < 0 || posLen % 3 != 0) {
                throw new IllegalArgumentException("Ungültige Positionslänge: " + posLen);
            }
            float[] positions = new float[posLen];
            for (int i = 0; i < posLen; i++) {
                positions[i] = in.readFloat();
            }

            int vertLen = in.readInt();
            if (vertLen < 0) {
                throw new IllegalArgumentException("Ungültige Vertex-Indexlänge: " + vertLen);
            }
            int[] meshletVertices = new int[vertLen];
            for (int i = 0; i < vertLen; i++) {
                meshletVertices[i] = in.readInt();
            }

            int triLen = in.readInt();
            if (triLen < 0 || triLen % 3 != 0) {
                throw new IllegalArgumentException("Ungültige Dreieckslänge: " + triLen);
            }
            byte[] meshletTriangles = in.readNBytes(triLen);
            if (meshletTriangles.length != triLen) {
                throw new IllegalArgumentException("Abgeschnittene Dreiecksdaten in .kagmesh");
            }

            int meshletCount = in.readInt();
            if (meshletCount < 0) {
                throw new IllegalArgumentException("Ungültige Meshlet-Anzahl: " + meshletCount);
            }
            List<Meshlet> meshlets = new ArrayList<>(meshletCount);
            for (int i = 0; i < meshletCount; i++) {
                int vOff = in.readInt();
                int vCnt = in.readInt();
                int tOff = in.readInt();
                int tCnt = in.readInt();
                BoundingSphere sphere = new BoundingSphere(
                        in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat());
                BoundingCone cone = new BoundingCone(
                        in.readFloat(), in.readFloat(), in.readFloat(),
                        in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat());
                meshlets.add(new Meshlet(vOff, vCnt, tOff, tCnt, sphere, cone));
            }
            return new MeshletData(name, maxVertices, maxTriangles, positions,
                    meshletVertices, meshletTriangles, meshlets);
        } catch (IOException ex) {
            throw new IllegalArgumentException("Ungültige .kagmesh-Datei: " + ex.getMessage(), ex);
        }
    }

    /**
     * Liest eine {@code .kagmesh}-Datei von der Festplatte.
     *
     * @param path Dateipfad
     * @return geladene Meshlet-Daten
     * @throws IOException bei Lesefehlern
     */
    public static MeshletData read(Path path) throws IOException {
        Objects.requireNonNull(path, "path");
        return fromBytes(Files.readAllBytes(path));
    }

    private static int pickSeedTriangle(boolean[] emitted, int[] indices, int[] liveDegree, int hint) {
        int best = -1;
        int bestScore = Integer.MAX_VALUE;
        int triCount = emitted.length;
        for (int t = hint; t < triCount; t++) {
            if (emitted[t]) {
                continue;
            }
            int d0 = liveDegree[indices[t * 3]];
            int d1 = liveDegree[indices[t * 3 + 1]];
            int d2 = liveDegree[indices[t * 3 + 2]];
            int minDeg = Math.min(d0, Math.min(d1, d2));
            int score = minDeg * 16 + d0 + d1 + d2;
            if (score < bestScore) {
                bestScore = score;
                best = t;
                if (minDeg <= 1) {
                    break;
                }
            }
        }
        return best;
    }

    private static int pickBestCandidate(
            int[] candidates,
            int candCount,
            boolean[] emitted,
            int[] indices,
            int[] vertexRemap,
            int[] liveDegree,
            float[] triCentroids,
            float cx,
            float cy,
            float cz,
            int mVertCount,
            int maxVertices
    ) {
        int bestTri = -1;
        int bestNewVerts = Integer.MAX_VALUE;
        float bestDistSq = Float.POSITIVE_INFINITY;
        int bestLive = Integer.MAX_VALUE;

        for (int i = 0; i < candCount; i++) {
            int t = candidates[i];
            if (emitted[t]) {
                continue;
            }
            int base = t * 3;
            int i0 = indices[base];
            int i1 = indices[base + 1];
            int i2 = indices[base + 2];
            int newVerts = (vertexRemap[i0] < 0 ? 1 : 0)
                    + (vertexRemap[i1] < 0 ? 1 : 0)
                    + (vertexRemap[i2] < 0 ? 1 : 0);
            if (mVertCount + newVerts > maxVertices) {
                continue;
            }
            float dx = triCentroids[base] - cx;
            float dy = triCentroids[base + 1] - cy;
            float dz = triCentroids[base + 2] - cz;
            float distSq = dx * dx + dy * dy + dz * dz;
            int live = liveDegree[i0] + liveDegree[i1] + liveDegree[i2];

            if (newVerts < bestNewVerts
                    || (newVerts == bestNewVerts && distSq < bestDistSq - 1e-6f)
                    || (newVerts == bestNewVerts && Math.abs(distSq - bestDistSq) <= 1e-6f && live < bestLive)) {
                bestTri = t;
                bestNewVerts = newVerts;
                bestDistSq = distSq;
                bestLive = live;
            }
        }
        return bestTri;
    }

    private static int pickNearestCompatibleTriangle(
            boolean[] emitted,
            float[] triCentroids,
            float[] triNormals,
            float cx,
            float cy,
            float cz,
            float sumNx,
            float sumNy,
            float sumNz,
            int startHint
    ) {
        int best = -1;
        float bestDistSq = Float.POSITIVE_INFINITY;
        float nLen = (float) Math.sqrt(sumNx * sumNx + sumNy * sumNy + sumNz * sumNz);
        float ax = nLen > 1e-6f ? sumNx / nLen : 0.0f;
        float ay = nLen > 1e-6f ? sumNy / nLen : 0.0f;
        float az = nLen > 1e-6f ? sumNz / nLen : 0.0f;

        for (int t = startHint; t < emitted.length; t++) {
            if (emitted[t]) {
                continue;
            }
            int base = t * 3;
            if (nLen > 1e-6f) {
                float dot = triNormals[base] * ax + triNormals[base + 1] * ay + triNormals[base + 2] * az;
                if (dot <= 0.1f) {
                    continue;
                }
            }
            float dx = triCentroids[base] - cx;
            float dy = triCentroids[base + 1] - cy;
            float dz = triCentroids[base + 2] - cz;
            float distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                best = t;
            }
        }
        return best;
    }

    private static void computeTriangleGeom(
            float[] pos, int i0, int i1, int i2, float[] centroids, float[] normals, int out
    ) {
        float x0 = pos[i0 * 3];
        float y0 = pos[i0 * 3 + 1];
        float z0 = pos[i0 * 3 + 2];
        float x1 = pos[i1 * 3];
        float y1 = pos[i1 * 3 + 1];
        float z1 = pos[i1 * 3 + 2];
        float x2 = pos[i2 * 3];
        float y2 = pos[i2 * 3 + 1];
        float z2 = pos[i2 * 3 + 2];

        centroids[out] = (x0 + x1 + x2) / 3.0f;
        centroids[out + 1] = (y0 + y1 + y2) / 3.0f;
        centroids[out + 2] = (z0 + z1 + z2) / 3.0f;

        float e1x = x1 - x0;
        float e1y = y1 - y0;
        float e1z = z1 - z0;
        float e2x = x2 - x0;
        float e2y = y2 - y0;
        float e2z = z2 - z0;
        float nx = e1y * e2z - e1z * e2y;
        float ny = e1z * e2x - e1x * e2z;
        float nz = e1x * e2y - e1y * e2x;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 1e-8f) {
            normals[out] = nx / len;
            normals[out + 1] = ny / len;
            normals[out + 2] = nz / len;
        }
    }

    private static BoundingSphere computeBoundingSphere(float[] pos, int[] localVerts, int count) {
        int p0 = localVerts[0];
        int p1 = farthestVertex(pos, localVerts, count, pos[p0 * 3], pos[p0 * 3 + 1], pos[p0 * 3 + 2]);
        int p2 = farthestVertex(pos, localVerts, count, pos[p1 * 3], pos[p1 * 3 + 1], pos[p1 * 3 + 2]);

        float cx = 0.5f * (pos[p1 * 3] + pos[p2 * 3]);
        float cy = 0.5f * (pos[p1 * 3 + 1] + pos[p2 * 3 + 1]);
        float cz = 0.5f * (pos[p1 * 3 + 2] + pos[p2 * 3 + 2]);
        float dx = pos[p2 * 3] - cx;
        float dy = pos[p2 * 3 + 1] - cy;
        float dz = pos[p2 * 3 + 2] - cz;
        float radius = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);

        for (int i = 0; i < count; i++) {
            int gv = localVerts[i];
            float vx = pos[gv * 3] - cx;
            float vy = pos[gv * 3 + 1] - cy;
            float vz = pos[gv * 3 + 2] - cz;
            float dist = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (dist > radius) {
                float newRadius = 0.5f * (radius + dist);
                float shift = (newRadius - radius) / dist;
                cx += vx * shift;
                cy += vy * shift;
                cz += vz * shift;
                radius = newRadius;
            }
        }
        return new BoundingSphere(cx, cy, cz, radius);
    }

    private static int farthestVertex(float[] pos, int[] localVerts, int count, float x, float y, float z) {
        int best = localVerts[0];
        float maxSq = -1.0f;
        for (int i = 0; i < count; i++) {
            int gv = localVerts[i];
            float dx = pos[gv * 3] - x;
            float dy = pos[gv * 3 + 1] - y;
            float dz = pos[gv * 3 + 2] - z;
            float sq = dx * dx + dy * dy + dz * dz;
            if (sq > maxSq) {
                maxSq = sq;
                best = gv;
            }
        }
        return best;
    }

    private static BoundingCone computeBoundingCone(
            float[] pos,
            int[] localVerts,
            byte[] localTris,
            int triCount,
            BoundingSphere sphere
    ) {
        float[] normals = new float[triCount * 3];
        float ax = 0.0f;
        float ay = 0.0f;
        float az = 0.0f;
        int valid = 0;

        for (int t = 0; t < triCount; t++) {
            int i0 = localVerts[localTris[t * 3] & 0xFF];
            int i1 = localVerts[localTris[t * 3 + 1] & 0xFF];
            int i2 = localVerts[localTris[t * 3 + 2] & 0xFF];
            float e1x = pos[i1 * 3] - pos[i0 * 3];
            float e1y = pos[i1 * 3 + 1] - pos[i0 * 3 + 1];
            float e1z = pos[i1 * 3 + 2] - pos[i0 * 3 + 2];
            float e2x = pos[i2 * 3] - pos[i0 * 3];
            float e2y = pos[i2 * 3 + 1] - pos[i0 * 3 + 1];
            float e2z = pos[i2 * 3 + 2] - pos[i0 * 3 + 2];
            float nx = e1y * e2z - e1z * e2y;
            float ny = e1z * e2x - e1x * e2z;
            float nz = e1x * e2y - e1y * e2x;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1e-8f) {
                nx /= len;
                ny /= len;
                nz /= len;
                normals[t * 3] = nx;
                normals[t * 3 + 1] = ny;
                normals[t * 3 + 2] = nz;
                ax += nx;
                ay += ny;
                az += nz;
                valid++;
            }
        }

        float axisLen = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        if (valid == 0 || axisLen < 1e-6f) {
            return new BoundingCone(sphere.centerX(), sphere.centerY(), sphere.centerZ(), 0f, 0f, 1f, 1.0f);
        }
        ax /= axisLen;
        ay /= axisLen;
        az /= axisLen;

        float minDot = 1.0f;
        for (int t = 0; t < triCount; t++) {
            float nx = normals[t * 3];
            float ny = normals[t * 3 + 1];
            float nz = normals[t * 3 + 2];
            if (nx == 0f && ny == 0f && nz == 0f) {
                continue;
            }
            float d = nx * ax + ny * ay + nz * az;
            if (d < minDot) {
                minDot = d;
            }
        }
        if (minDot <= 0.05f) {
            return new BoundingCone(sphere.centerX(), sphere.centerY(), sphere.centerZ(), ax, ay, az, 1.0f);
        }

        float maxApexOffset = 0.0f;
        for (int t = 0; t < triCount; t++) {
            float nx = normals[t * 3];
            float ny = normals[t * 3 + 1];
            float nz = normals[t * 3 + 2];
            float denom = nx * ax + ny * ay + nz * az;
            if (denom <= 1e-5f) {
                continue;
            }
            for (int k = 0; k < 3; k++) {
                int gv = localVerts[localTris[t * 3 + k] & 0xFF];
                float dx = sphere.centerX() - pos[gv * 3];
                float dy = sphere.centerY() - pos[gv * 3 + 1];
                float dz = sphere.centerZ() - pos[gv * 3 + 2];
                float proj = (dx * nx + dy * ny + dz * nz) / denom;
                if (proj > maxApexOffset) {
                    maxApexOffset = proj;
                }
            }
        }
        float apexX = sphere.centerX() - ax * maxApexOffset;
        float apexY = sphere.centerY() - ay * maxApexOffset;
        float apexZ = sphere.centerZ() - az * maxApexOffset;
        float cutoff = (float) Math.sqrt(Math.max(0.0, 1.0 - minDot * minDot));
        return new BoundingCone(apexX, apexY, apexZ, ax, ay, az, cutoff);
    }
}
