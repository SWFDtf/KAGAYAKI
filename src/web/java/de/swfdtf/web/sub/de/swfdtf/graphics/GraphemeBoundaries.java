package de.swfdtf.graphics;

import java.util.Arrays;

/** Web-Ersatz ohne {@code BreakIterator}: Zeichen samt angehängten Marken und ZWJ-Folgen. */
final class GraphemeBoundaries {

    private GraphemeBoundaries() {
    }

    static int[] of(String s) {
        int[] bounds = new int[s.length() + 1];
        int n = 1;
        for (int i = 0; i < s.length();) {
            int cp = s.codePointAt(i);
            int end = i + Character.charCount(cp);
            while (end < s.length() && joins(s.codePointBefore(end), s.codePointAt(end))) {
                end += Character.charCount(s.codePointAt(end));
            }
            bounds[n++] = end;
            i = end;
        }
        return Arrays.copyOf(bounds, n);
    }

    private static boolean joins(int previous, int next) {
        int type = Character.getType(next);
        return type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK || next == 0x200D || previous == 0x200D
                || previous == '\r' && next == '\n' || next >= 0x1F3FB && next <= 0x1F3FF;
    }
}
