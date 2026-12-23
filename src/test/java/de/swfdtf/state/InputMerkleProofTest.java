package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die Hash-Kette und den Merkle-Inklusionsbeweis der Eingaben ({@code #1220}).
 */
class InputMerkleProofTest {

    private static List<byte[]> leaves(long[] masks) {
        List<byte[]> leaves = new ArrayList<>();
        for (int i = 0; i < masks.length; i++) {
            leaves.add(InputMerkleProof.leafDigest(i, masks[i]));
        }
        return leaves;
    }

    @Test
    void manipulatingOneInputFrameBreaksItsMerkleProof() {
        Random random = new Random(5);
        long[] masks = new long[1_000];
        for (int i = 0; i < masks.length; i++) {
            masks[i] = random.nextLong();
        }
        List<byte[]> leaves = leaves(masks);
        byte[] root = InputMerkleProof.root(leaves);
        InputMerkleProof.Proof proof = InputMerkleProof.prove(leaves, 437);
        assertTrue(InputMerkleProof.verify(leaves.get(437), proof, root));

        long[] tampered = masks.clone();
        tampered[437] ^= 1L << 9;
        byte[] tamperedLeaf = InputMerkleProof.leafDigest(437, tampered[437]);
        assertFalse(InputMerkleProof.verify(tamperedLeaf, proof, root));
        assertFalse(Arrays.equals(root, InputMerkleProof.root(leaves(tampered))));
    }

    @Test
    void everyLeafVerifiesForAnyTreeShapeIncludingOddCounts() {
        for (int n = 1; n <= 33; n++) {
            List<byte[]> leaves = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                leaves.add(InputMerkleProof.leafDigest(i, i * 31L));
            }
            byte[] root = InputMerkleProof.root(leaves);
            for (int i = 0; i < n; i++) {
                assertTrue(InputMerkleProof.verify(leaves.get(i), InputMerkleProof.prove(leaves, i), root),
                        "n=" + n + " i=" + i);
            }
        }
    }

    @Test
    void hashChainChangesFromTheModifiedFrameOnward() {
        byte[] chainA = new byte[32];
        byte[] chainB = new byte[32];
        for (int i = 0; i < 100; i++) {
            long mask = i == 40 ? 2L : 1L;
            chainA = InputMerkleProof.chainNext(chainA, InputMerkleProof.leafDigest(i, 1L));
            chainB = InputMerkleProof.chainNext(chainB, InputMerkleProof.leafDigest(i, mask));
        }
        assertFalse(Arrays.equals(chainA, chainB));
    }
}
