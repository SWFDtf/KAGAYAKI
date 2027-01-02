package de.swfdtf.state;

import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

/** Splits a key into {@code n} fragments over GF(256), any {@code k} of which restore it ({@code #2321}). */
public final class ShamirSecretSharing {

    /**
     * One fragment.
     *
     * @param x    point, 1 to 255
     * @param data one byte per secret byte
     */
    public record Share(int x, byte[] data) {
    }

    private ShamirSecretSharing() {
    }

    /**
     * Splits a secret.
     *
     * @param secret secret
     * @param k      fragments needed, at least 2
     * @param n      fragments created, at most 255
     * @param random coefficient source; use {@link java.security.SecureRandom} outside tests
     * @return fragments
     */
    public static List<Share> split(byte[] secret, int k, int n, Random random) {
        if (k < 2 || n < k || n > 255) {
            throw new IllegalArgumentException("need 2 <= k <= n <= 255");
        }
        byte[][] data = new byte[n][secret.length];
        byte[] coefficients = new byte[k - 1];
        for (int i = 0; i < secret.length; i++) {
            random.nextBytes(coefficients);
            for (int share = 0; share < n; share++) {
                int y = 0;
                for (int c = coefficients.length - 1; c >= 0; c--) {
                    y = multiply(y, share + 1) ^ (coefficients[c] & 0xFF);
                }
                data[share][i] = (byte) (multiply(y, share + 1) ^ (secret[i] & 0xFF));
            }
        }
        return IntStream.range(0, n).mapToObj(share -> new Share(share + 1, data[share])).toList();
    }

    /**
     * Restores the secret from at least {@code k} different fragments. Fewer give a wrong result.
     *
     * @param shares fragments
     * @return secret
     */
    public static byte[] combine(List<Share> shares) {
        if (shares.isEmpty() || shares.stream().mapToInt(Share::x).distinct().count() != shares.size()) {
            throw new IllegalArgumentException("shares must be present and distinct");
        }
        byte[] secret = new byte[shares.get(0).data().length];
        for (Share share : shares) {
            int weight = 1;
            for (Share other : shares) {
                if (other != share) {
                    weight = multiply(weight, multiply(other.x(), inverse(other.x() ^ share.x())));
                }
            }
            for (int i = 0; i < secret.length; i++) {
                secret[i] ^= (byte) multiply(share.data()[i] & 0xFF, weight);
            }
        }
        return secret;
    }

    private static int multiply(int a, int b) {
        int product = 0;
        int x = a;
        for (int y = b; y != 0; y >>= 1) {
            if ((y & 1) != 0) {
                product ^= x;
            }
            x <<= 1;
            if (x >= 256) {
                x ^= 0x11B;
            }
        }
        return product;
    }

    private static int inverse(int a) {
        int result = 1;
        for (int i = 0; i < 254; i++) {
            result = multiply(result, a);
        }
        return result;
    }
}
