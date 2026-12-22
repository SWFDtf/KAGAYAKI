package de.swfdtf.platform;

import de.swfdtf.core.SystemGlyphSource;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Findet systemweite CJK-, Symbol- und Emoji-Schriften als Glyphen-Fallback ({@code #5503}).
 *
 * <p>Geprüft wird die cmap <em>und</em> der Glyph-Umriss: reine Bitmap-Farbschriften (z. B. Apple Color Emoji)
 * kann STB nicht rastern und sie werden deshalb übergangen. Schriftdateien werden nur eingeblendet
 * (memory-mapped), nicht kopiert.</p>
 */
public final class SystemFontLocator implements SystemGlyphSource {

    private record Face(ByteBuffer data, STBTTFontinfo info) {
    }

    private final List<Path> candidates;
    private final Map<Path, Optional<Face>> faces = new ConcurrentHashMap<>();
    private final Map<Integer, Optional<Path>> results = new ConcurrentHashMap<>();

    /**
     * Erzeugt einen Locator über eine feste Kandidatenliste.
     *
     * @param candidates Schriftdateien in Prioritätsreihenfolge; fehlende werden übersprungen
     */
    public SystemFontLocator(List<Path> candidates) {
        this.candidates = List.copyOf(candidates);
    }

    /**
     * Locator mit den üblichen Systemschriften eines Betriebssystems.
     *
     * @param os Betriebssystemfamilie
     * @return Locator
     */
    public static SystemFontLocator forOs(HostOs os) {
        List<String> paths = switch (os) {
            case MACOS -> List.of(
                    "/System/Library/Fonts/Hiragino Sans GB.ttc",
                    "/System/Library/Fonts/STHeiti Medium.ttc",
                    "/System/Library/Fonts/AppleSDGothicNeo.ttc",
                    "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
                    "/System/Library/Fonts/Apple Symbols.ttf",
                    "/System/Library/Fonts/Apple Color Emoji.ttc");
            case WINDOWS -> List.of(
                    "C:/Windows/Fonts/msyh.ttc",
                    "C:/Windows/Fonts/msgothic.ttc",
                    "C:/Windows/Fonts/malgun.ttf",
                    "C:/Windows/Fonts/seguisym.ttf",
                    "C:/Windows/Fonts/seguiemj.ttf");
            case LINUX, OTHER -> List.of(
                    "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
                    "/usr/share/fonts/noto-cjk/NotoSansCJK-Regular.ttc",
                    "/usr/share/fonts/google-noto-cjk/NotoSansCJK-Regular.ttc",
                    "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc",
                    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
                    "/usr/share/fonts/truetype/noto/NotoColorEmoji.ttf");
        };
        return new SystemFontLocator(paths.stream().map(Path::of).toList());
    }

    /**
     * Registriert den Locator des laufenden Systems als {@link SystemGlyphSource}.
     *
     * @return registrierter Locator
     */
    public static SystemFontLocator install() {
        SystemFontLocator locator = forOs(HostOs.current());
        SystemGlyphSource.install(locator);
        return locator;
    }

    @Override
    public Optional<Path> fontFor(int codepoint) {
        return results.computeIfAbsent(codepoint, cp -> candidates.stream()
                .filter(path -> faces.computeIfAbsent(path, SystemFontLocator::load)
                        .filter(face -> hasOutline(face, cp)).isPresent())
                .findFirst());
    }

    private static Optional<Face> load(Path path) {
        if (!Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try (FileChannel channel = FileChannel.open(path, StandardOpenOption.READ)) {
            ByteBuffer data = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size());
            STBTTFontinfo info = STBTTFontinfo.create();
            int offset = Math.max(0, STBTruetype.stbtt_GetFontOffsetForIndex(data, 0));
            return STBTruetype.stbtt_InitFont(info, data, offset)
                    ? Optional.of(new Face(data, info)) : Optional.empty();
        } catch (IOException ex) {
            return Optional.empty();
        }
    }

    private static boolean hasOutline(Face face, int codepoint) {
        int glyph = STBTruetype.stbtt_FindGlyphIndex(face.info(), codepoint);
        if (glyph == 0) {
            return false;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer x0 = stack.mallocInt(1);
            IntBuffer y0 = stack.mallocInt(1);
            IntBuffer x1 = stack.mallocInt(1);
            IntBuffer y1 = stack.mallocInt(1);
            return STBTruetype.stbtt_GetGlyphBox(face.info(), glyph, x0, y0, x1, y1)
                    && x1.get(0) > x0.get(0) && y1.get(0) > y0.get(0);
        }
    }
}
