package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Verifizierbare Hash-Kette und Merkle-Inklusionsbeweis für Speedrun-Eingaben ({@code #1220}). Jeder Eingabeframe wird
 * mit {@code BLAKE3} zu einem Blatt gehasht; eine Kette verbindet die Blätter in Reihenfolge, ein Merkle-Baum erlaubt
 * den Beweis, dass ein einzelner Frame zur Wurzel gehört. Blätter und innere Knoten sind domänengetrennt, und ein
 * ungerades letztes Blatt wird ohne Duplizierung eine Ebene nach oben gereicht.
 */
public final class InputMerkleProof {

    private static final byte LEAF_TAG = 0x00;
    private static final byte NODE_TAG = 0x01;

    /**
     * Schritt eines Beweises: Geschwisterhash und ob es links vom Pfad liegt.
     *
     * @param sibling Hash des Geschwisterknotens
     * @param siblingOnLeft {@code true}, wenn das Geschwister links steht
     */
    public record Step(byte[] sibling, boolean siblingOnLeft) {
    }

    /**
     * Inklusionsbeweis für ein Blatt.
     *
     * @param index Index des Blatts
     * @param steps Schritte von unten nach oben
     */
    public record Proof(int index, List<Step> steps) {
    }

    private InputMerkleProof() {
    }

    /**
     * Hasht einen Eingabeframe zu einem Blatt.
     *
     * @param tick Simulationstick des Frames
     * @param mask Eingabemaske
     * @return 32-Byte-Blatt
     */
    public static byte[] leafDigest(long tick, long mask) {
        return Blake3.hash(ByteBuffer.allocate(1 + Long.BYTES * 2).put(LEAF_TAG).putLong(tick).putLong(mask).array());
    }

    /**
     * Verkettet einen Blatt-Digest an den bisherigen Kettenwert.
     *
     * @param previous bisheriger Kettenwert (für den ersten Frame ein 32-Byte-Nullwert)
     * @param leaf Blatt des neuen Frames
     * @return neuer Kettenwert
     */
    public static byte[] chainNext(byte[] previous, byte[] leaf) {
        byte[] data = new byte[previous.length + leaf.length];
        System.arraycopy(previous, 0, data, 0, previous.length);
        System.arraycopy(leaf, 0, data, previous.length, leaf.length);
        return Blake3.hash(data);
    }

    /**
     * Berechnet die Merkle-Wurzel einer Blattliste.
     *
     * @param leaves Blätter in Reihenfolge
     * @return Wurzelhash; bei leerer Liste der BLAKE3-Hash einer leeren Eingabe
     */
    public static byte[] root(List<byte[]> leaves) {
        if (leaves.isEmpty()) {
            return Blake3.hash(new byte[0]);
        }
        List<byte[]> level = new ArrayList<>(leaves);
        while (level.size() > 1) {
            level = nextLevel(level);
        }
        return level.get(0);
    }

    /**
     * Erzeugt den Inklusionsbeweis für ein Blatt.
     *
     * @param leaves alle Blätter
     * @param index Index des zu beweisenden Blatts
     * @return Beweis
     * @throws IndexOutOfBoundsException wenn der Index außerhalb liegt
     */
    public static Proof prove(List<byte[]> leaves, int index) {
        if (index < 0 || index >= leaves.size()) {
            throw new IndexOutOfBoundsException("Blatt-Index außerhalb: " + index);
        }
        List<Step> steps = new ArrayList<>();
        List<byte[]> level = new ArrayList<>(leaves);
        int idx = index;
        while (level.size() > 1) {
            int sibling = idx ^ 1;
            if (sibling < level.size()) {
                steps.add(new Step(level.get(sibling), sibling < idx));
            }
            level = nextLevel(level);
            idx >>= 1;
        }
        return new Proof(index, steps);
    }

    /**
     * Prüft, ob ein Blatt mit einem Beweis zur erwarteten Wurzel führt.
     *
     * @param leaf Blatt
     * @param proof Inklusionsbeweis
     * @param root erwartete Wurzel
     * @return {@code true}, wenn der Beweis gültig ist
     */
    public static boolean verify(byte[] leaf, Proof proof, byte[] root) {
        byte[] h = leaf;
        for (Step step : proof.steps()) {
            h = step.siblingOnLeft() ? node(step.sibling(), h) : node(h, step.sibling());
        }
        return Arrays.equals(h, root);
    }

    private static List<byte[]> nextLevel(List<byte[]> level) {
        List<byte[]> next = new ArrayList<>((level.size() + 1) / 2);
        for (int i = 0; i < level.size(); i += 2) {
            next.add(i + 1 < level.size() ? node(level.get(i), level.get(i + 1)) : level.get(i));
        }
        return next;
    }

    private static byte[] node(byte[] left, byte[] right) {
        byte[] data = new byte[1 + left.length + right.length];
        data[0] = NODE_TAG;
        System.arraycopy(left, 0, data, 1, left.length);
        System.arraycopy(right, 0, data, 1 + left.length, right.length);
        return Blake3.hash(data);
    }
}
