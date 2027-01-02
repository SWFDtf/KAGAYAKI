package de.swfdtf.web.sub.de.swfdtf.graphics;

/** Web-Fassung: keine Umbrüche innerhalb eines Wortes. */
final class WordBreaks {

    private WordBreaks() {
    }

    static boolean[] inside(int[] codepoints) {
        return new boolean[codepoints.length];
    }
}
