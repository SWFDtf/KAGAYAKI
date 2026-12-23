package de.swfdtf.tools;

import java.util.Arrays;

/**
 * Ordnet jedem Zeichen eines {@code .vjava}-Quelltexts eine Region zu (Code, Zeichenkette, Kommentar, Java-Block).
 */
final class VJavaSourceRegions {

    /** Regionsart eines Zeichens. */
    enum Region {
        CODE, STRING, COMMENT, JAVA_CODE, JAVA_STRING, JAVA_COMMENT
    }

    private VJavaSourceRegions() {
    }

    static Region[] classify(String source) {
        Region[] regions = new Region[source.length()];
        boolean java = false;
        int i = 0;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (!java && source.startsWith("@->{", i)) {
                Arrays.fill(regions, i, i + 4, Region.CODE);
                java = true;
                i += 4;
            } else if (java && source.startsWith("}<<", i)) {
                Arrays.fill(regions, i, i + 3, Region.CODE);
                java = false;
                i += 3;
            } else if (java ? source.startsWith("//", i) : c == '#') {
                int end = source.indexOf('\n', i);
                end = end < 0 ? source.length() : end;
                Arrays.fill(regions, i, end, java ? Region.JAVA_COMMENT : Region.COMMENT);
                i = end;
            } else if (java && source.startsWith("/*", i)) {
                int end = source.indexOf("*/", i + 2);
                end = end < 0 ? source.length() : end + 2;
                Arrays.fill(regions, i, end, Region.JAVA_COMMENT);
                i = end;
            } else if (c == '"' || c == '\'') {
                int end = i + 1;
                while (end < source.length() && source.charAt(end) != c && source.charAt(end) != '\n') {
                    end += source.charAt(end) == '\\' ? 2 : 1;
                }
                end = Math.min(source.length(), end < source.length() && source.charAt(end) == c ? end + 1 : end);
                Arrays.fill(regions, i, end, java ? Region.JAVA_STRING : Region.STRING);
                i = end;
            } else {
                regions[i++] = java ? Region.JAVA_CODE : Region.CODE;
            }
        }
        return regions;
    }
}
