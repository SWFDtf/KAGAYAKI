package de.swfdtf.graphics;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Unicode-Eigenschaft {@code Vertical_Orientation} nach UAX #50 ({@code #2632}).
 *
 * <p>Die Tabelle liegt als Ressource {@code unicode/VerticalOrientation.txt} vor und enthält nur Bereiche mit
 * einem Wert ungleich {@link #R}; alle übrigen Code Points sind laut UAX #50 {@link #R}.</p>
 */
public enum VerticalOrientation {
    /** Upright: aufrecht, so wie im Zeichensatz gezeichnet. */
    U,
    /** Rotated: um 90 Grad im Uhrzeigersinn gedreht. */
    R,
    /** Transformed Upright: vertikale Variante, ersatzweise aufrecht. */
    Tu,
    /** Transformed Rotated: vertikale Variante, ersatzweise gedreht. */
    Tr;

    private static final int[] RANGE_START;
    private static final int[] RANGE_END;
    private static final VerticalOrientation[] RANGE_VALUE;

    static {
        List<int[]> ranges = new ArrayList<>();
        List<VerticalOrientation> values = new ArrayList<>();
        try (InputStream in = VerticalOrientation.class.getResourceAsStream("unicode/VerticalOrientation.txt")) {
            if (in == null) {
                throw new IllegalStateException("Ressource unicode/VerticalOrientation.txt fehlt");
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] parts = line.split(";");
                ranges.add(new int[] {Integer.parseInt(parts[0], 16), Integer.parseInt(parts[1], 16)});
                values.add(VerticalOrientation.valueOf(parts[2]));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        RANGE_START = ranges.stream().mapToInt(r -> r[0]).toArray();
        RANGE_END = ranges.stream().mapToInt(r -> r[1]).toArray();
        RANGE_VALUE = values.toArray(new VerticalOrientation[0]);
    }

    /**
     * Liefert den {@code Vertical_Orientation}-Wert eines Code Points.
     *
     * @param codePoint Unicode-Skalarwert
     * @return {@link #U}, {@link #Tu}, {@link #Tr} oder (Standard) {@link #R}
     */
    public static VerticalOrientation of(int codePoint) {
        int idx = Arrays.binarySearch(RANGE_START, codePoint);
        if (idx < 0) {
            idx = -idx - 2;
        }
        return idx >= 0 && codePoint <= RANGE_END[idx] ? RANGE_VALUE[idx] : R;
    }
}
