package de.swfdtf.tools;

import de.swfdtf.core.SafeAreaProvider;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.VJavaAst;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Bildet die Grenzen eines Zielprofils auf dem Desktop ab ({@code #5485}): Fenstergröße, Safe-Area sowie Warnungen
 * zu Thread-Nutzung in Java-Blöcken und zu großen Texturen. Die Thread-Prüfung ist textbasiert; Texturlimit und
 * Single-Thread werden nur gemeldet, nicht erzwungen.
 */
public final class PlatformSimulator {

    private static final Pattern THREADING = Pattern.compile("new\\s+Thread\\b|new\\s+Timer\\b"
            + "|\\bThread\\s*\\.\\s*(sleep|startVirtualThread|ofVirtual|ofPlatform)\\b|\\bExecutors\\s*\\."
            + "|\\bForkJoinPool\\b|\\bCompletableFuture\\s*\\.\\s*(supplyAsync|runAsync)\\b"
            + "|\\.\\s*parallelStream\\s*\\(|\\.\\s*parallel\\s*\\(\\s*\\)|\\bsynchronized\\b"
            + "|\\.\\s*wait\\s*\\(|\\.\\s*join\\s*\\(\\s*\\)");

    private static final Pattern NOISE = Pattern.compile(
            "//[^\\n]*|/\\*.*?\\*/|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'", Pattern.DOTALL);

    private PlatformSimulator() {
    }

    /**
     * Sammelt die Warnungen eines Projekts für ein Profil.
     *
     * @param profile Zielprofil
     * @param project Projekt-AST oder {@code null}, wenn das Projekt nicht parsebar ist
     * @param root    Projektwurzel
     * @return Warnungen
     */
    public static List<String> analyze(TargetProfile profile, VJavaAst.ProjectAst project, Path root) {
        List<String> warnings = new ArrayList<>();
        if (profile.singleThread() && project != null) {
            for (VJavaAst.JavaBlockNode block : JavaBlockCompiler.collectJavaBlocks(project)) {
                String code = NOISE.matcher(block.code()).replaceAll(
                        m -> m.group().replaceAll("[^\\n]", " "));
                Matcher matcher = THREADING.matcher(code);
                while (matcher.find()) {
                    int line = (int) code.substring(0, matcher.start()).chars().filter(c -> c == '\n').count();
                    warnings.add(String.format(Locale.ROOT,
                            "Single-Thread: Java-Block in %s (Block ab Zeile %d, Blockzeile %d) nutzt \"%s\"",
                            Path.of(block.sourceFile()).getFileName(), block.lineNumber(), line + 1,
                            matcher.group().strip()));
                }
            }
        }
        warnings.addAll(oversizedTextures(profile.textureLimit(), root.resolve("assets")));
        return warnings;
    }

    /**
     * Safe-Area-Anbieter für den logischen Canvas 1920×1080.
     *
     * @param profile Zielprofil
     * @return Anbieter
     */
    public static SafeAreaProvider safeArea(TargetProfile profile) {
        SafeAreaProvider.Platform platform = switch (profile.platform()) {
            case "ios" -> SafeAreaProvider.Platform.IOS;
            case "android" -> SafeAreaProvider.Platform.ANDROID;
            default -> SafeAreaProvider.Platform.DESKTOP;
        };
        TargetProfile.SafeInsets in = profile.safeArea();
        return new SafeAreaProvider(new SafeAreaProvider.DeviceProfile(profile.id(), platform, profile.width(),
                profile.height(), new SafeAreaProvider.Insets(in.left(), in.top(), in.right(), in.bottom()), 0.0f,
                List.<Rect2f>of()));
    }

    /**
     * Fenstergröße im Seitenverhältnis des Profils, höchstens in den Grenzen und nie größer als das Gerät.
     *
     * @param profile   Zielprofil
     * @param maxWidth  größte Breite
     * @param maxHeight größte Höhe
     * @return {@code {Breite, Höhe}}
     */
    public static int[] windowSize(TargetProfile profile, int maxWidth, int maxHeight) {
        double scale = Math.min(1.0, Math.min(maxWidth / (double) profile.width(),
                maxHeight / (double) profile.height()));
        return new int[] {(int) Math.round(profile.width() * scale), (int) Math.round(profile.height() * scale)};
    }

    private static List<String> oversizedTextures(int limit, Path assets) {
        List<String> warnings = new ArrayList<>();
        if (!Files.isDirectory(assets)) {
            return warnings;
        }
        try (Stream<Path> walk = Files.walk(assets)) {
            for (Path file : walk.filter(PlatformSimulator::isImage).sorted().toList()) {
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer width = stack.mallocInt(1);
                    IntBuffer height = stack.mallocInt(1);
                    IntBuffer channels = stack.mallocInt(1);
                    if (STBImage.stbi_info(file.toString(), width, height, channels)
                            && Math.max(width.get(0), height.get(0)) > limit) {
                        warnings.add(String.format(Locale.ROOT, "Texturlimit %d px: %s ist %d×%d", limit,
                                assets.relativize(file), width.get(0), height.get(0)));
                    }
                }
            }
        } catch (IOException ex) {
            warnings.add("Texturprüfung fehlgeschlagen: " + ex.getMessage());
        }
        return warnings;
    }

    private static boolean isImage(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return Files.isRegularFile(file) && (name.endsWith(".png") || name.endsWith(".jpg")
                || name.endsWith(".jpeg"));
    }
}
