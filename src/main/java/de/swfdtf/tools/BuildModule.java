package de.swfdtf.tools;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Baustein einer Cross-Build-Distribution mit den Betriebssystemen, auf denen er lauffähig ist ({@code #5426}).
 */
public enum BuildModule {
    /** Engine-Kern ({@code de.swfdtf.core}, {@code state}, {@code math}, {@code ecs}, {@code physics}). */
    ENGINE_CORE(EnumSet.allOf(TargetTriple.Os.class)),
    /** vJava-Lexer, -Parser und Interpreter ohne Laufzeit-{@code javac}. */
    SCRIPT_RUNTIME(EnumSet.allOf(TargetTriple.Os.class)),
    /** In-Memory-{@code javac} für {@code @->{ … }<<}-Blöcke ({@code javax.tools}, nur volle JDK-Laufzeit). */
    JAVA_BLOCK_COMPILER(desktop()),
    /** {@code Gl33RenderDevice}. */
    RENDER_GL33(desktop()),
    /** {@code Gles3RenderDevice}. */
    RENDER_GLES3(EnumSet.of(TargetTriple.Os.ANDROID)),
    /** {@code WebGl2RenderDevice}. */
    RENDER_WEBGL2(EnumSet.of(TargetTriple.Os.WEB)),
    /** LWJGL GLFW (Fenster, Input). */
    LWJGL_GLFW(desktop()),
    /** LWJGL OpenGL-Bindings. */
    LWJGL_OPENGL(desktop()),
    /** LWJGL OpenAL (Audio). */
    LWJGL_OPENAL(desktop()),
    /** LWJGL STB (Bild-/Font-/Vorbis-Dekodierung, auch als Android-JNI). */
    LWJGL_STB(EnumSet.of(TargetTriple.Os.MACOS, TargetTriple.Os.LINUX, TargetTriple.Os.WINDOWS,
            TargetTriple.Os.ANDROID)),
    /** Web-Audio-Ausgabe. */
    AUDIO_WEBAUDIO(EnumSet.of(TargetTriple.Os.WEB)),
    /** AAudio-Ausgabe (Android). */
    AUDIO_AAUDIO(EnumSet.of(TargetTriple.Os.ANDROID)),
    /** {@code HttpVfsSource} als {@code res://}-Quelle. */
    VFS_HTTP(EnumSet.of(TargetTriple.Os.WEB)),
    /** {@code .vpak}-Archivquelle. */
    VFS_VPAK(EnumSet.of(TargetTriple.Os.MACOS, TargetTriple.Os.LINUX, TargetTriple.Os.WINDOWS,
            TargetTriple.Os.ANDROID)),
    /** Studio-IDE und Entwicklerwerkzeuge. */
    STUDIO_TOOLS(desktop()),
    /** Git-CLI-Anbindung des Studios. */
    GIT_CLI(desktop());

    private final Set<TargetTriple.Os> supported;

    BuildModule(Set<TargetTriple.Os> supported) {
        this.supported = Set.copyOf(supported);
    }

    /**
     * Unterstützte Betriebssysteme.
     *
     * @return unveränderliche Menge
     */
    public Set<TargetTriple.Os> supportedOs() {
        return supported;
    }

    /**
     * Prüft die Lauffähigkeit auf einem Ziel.
     *
     * @param triple Ziel
     * @return {@code true}, wenn das Modul auf dem Ziel lauffähig ist
     */
    public boolean supports(TargetTriple triple) {
        return supported.contains(triple.os());
    }

    /**
     * Modul-ID im Build-Plan (z. B. {@code render-webgl2}).
     *
     * @return ID in Kleinbuchstaben mit Bindestrichen
     */
    public String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static Set<TargetTriple.Os> desktop() {
        return EnumSet.of(TargetTriple.Os.MACOS, TargetTriple.Os.LINUX, TargetTriple.Os.WINDOWS);
    }
}
