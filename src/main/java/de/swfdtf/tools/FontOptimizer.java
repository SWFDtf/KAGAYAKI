package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Entfernt aus TrueType-Schriften, was weder Shaping noch unser Rastern braucht ({@code #2695}): Signatur,
 * Gerätemaße, Hinting, Glyphnamen und auf Wunsch die Variationsdaten. {@code GSUB}, {@code GPOS},
 * {@code GDEF}, {@code cmap} und die Vorschübe bleiben Byte für Byte gleich.
 */
public final class FontOptimizer {

    private static final Set<String> UNUSED = Set.of("DSIG", "hdmx", "VDMX", "LTSH", "fpgm", "prep", "cvt ",
            "gasp", "cvar");
    private static final Set<String> VARIATIONS = Set.of("fvar", "gvar", "avar", "HVAR", "VVAR", "MVAR", "STAT");

    private FontOptimizer() {
    }

    /**
     * Verkleinert eine Schrift.
     *
     * @param font           TrueType-Schrift mit {@code glyf}
     * @param keepVariations {@code false} behält nur die Standard-Instanz einer variablen Schrift
     * @return neue Schrift; CFF-Schriften unverändert
     */
    public static byte[] optimize(byte[] font, boolean keepVariations) {
        OpenTypeFontFile parsed = OpenTypeFontFile.parse(font);
        if (!parsed.hasGlyfOutlines()) {
            return font.clone();
        }
        Map<String, byte[]> tables = new TreeMap<>();
        for (String tag : parsed.tableTags()) {
            if (!UNUSED.contains(tag) && (keepVariations || !VARIATIONS.contains(tag))) {
                tables.put(tag, parsed.tableBytes(tag));
            }
        }
        // Mit Variationen bleiben die Glyphdaten unberührt: gvar zählt die Punkte jeder Glyphe.
        ByteArrayOutputStream glyf = new ByteArrayOutputStream();
        ByteBuffer loca = ByteBuffer.allocate((parsed.numGlyphs() + 1) * 4);
        for (int glyph = 0; glyph < parsed.numGlyphs(); glyph++) {
            loca.putInt(glyf.size());
            glyf.writeBytes(withoutInstructions(parsed.rawGlyphData(glyph)));
            while (glyf.size() % 4 != 0) {
                glyf.write(0);
            }
        }
        loca.putInt(glyf.size());
        tables.put("glyf", glyf.toByteArray());
        tables.put("loca", loca.array());
        byte[] head = parsed.tableBytes("head");
        head[50] = 0;
        head[51] = 1;
        tables.put("head", head);
        tables.put("post", FontSubsetterService.postVersion3(parsed));
        return OpenTypeFontBuilder.assemble(tables);
    }

    /** Glyphe ohne TrueType-Programm; unser Rasterer führt keines aus. */
    private static byte[] withoutInstructions(byte[] glyph) {
        if (glyph.length < 10) {
            return glyph;
        }
        ByteBuffer data = ByteBuffer.wrap(glyph);
        int contours = data.getShort(0);
        if (contours >= 0) {
            int at = 10 + contours * 2;
            int length = data.getShort(at) & 0xFFFF;
            byte[] out = new byte[glyph.length - length];
            System.arraycopy(glyph, 0, out, 0, at);
            System.arraycopy(glyph, at + 2 + length, out, at + 2, glyph.length - at - 2 - length);
            return out;
        }
        byte[] out = glyph.clone();
        int at = 10;
        int flags;
        do {
            flags = data.getShort(at) & 0xFFFF;
            // WE_HAVE_INSTRUCTIONS aus: das Programm am Ende fällt weg.
            out[at] &= (byte) ~0x01;
            at += 4 + ((flags & 0x0001) != 0 ? 4 : 2)
                    + ((flags & 0x0008) != 0 ? 2 : (flags & 0x0040) != 0 ? 4 : (flags & 0x0080) != 0 ? 8 : 0);
        } while ((flags & 0x0020) != 0);
        return Arrays.copyOf(out, at);
    }
}
