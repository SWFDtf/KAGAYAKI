package de.swfdtf.tools;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.Gles3RenderDevice;
import de.swfdtf.core.RenderDevice;
import de.swfdtf.core.ShaderDialect;
import de.swfdtf.core.WebGl2RenderDevice;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ziel-Deskriptor {@code <os>-<arch>} für Cross-Builds ({@code #5426}), z. B. {@code macos-aarch64},
 * {@code linux-x86_64}, {@code windows-x86_64}, {@code web-wasm32}, {@code android-arm64}.
 *
 * <p>Aus dem Tripel leitet die Build-Pipeline LWJGL-Natives, Render-Backend, Shader-Dialekt und die Menge der
 * lauffähigen {@link BuildModule}s ab.</p>
 *
 * @param os   Betriebssystem
 * @param arch Architektur
 */
public record TargetTriple(Os os, Arch arch) {

    /** Zielbetriebssystem. */
    public enum Os {
        /** macOS. */
        MACOS,
        /** Linux. */
        LINUX,
        /** Windows. */
        WINDOWS,
        /** Browser (WebAssembly). */
        WEB,
        /** Android. */
        ANDROID
    }

    /** Zielarchitektur. */
    public enum Arch {
        /** 64-Bit-ARM (Desktop-Bezeichnung). */
        AARCH64,
        /** 64-Bit-x86. */
        X86_64,
        /** 32-Bit-WebAssembly. */
        WASM32,
        /** 64-Bit-ARM (Android-Bezeichnung). */
        ARM64
    }

    /**
     * Validiert die Kombination.
     *
     * @param os   Betriebssystem
     * @param arch Architektur
     */
    public TargetTriple {
        boolean valid = switch (os) {
            case MACOS, LINUX, WINDOWS -> arch == Arch.AARCH64 || arch == Arch.X86_64;
            case WEB -> arch == Arch.WASM32;
            case ANDROID -> arch == Arch.ARM64;
        };
        if (!valid) {
            throw new IllegalArgumentException("Nicht unterstützte Zielkombination: " + id(os, arch));
        }
    }

    /**
     * Parst {@code <os>-<arch>} (Groß-/Kleinschreibung egal).
     *
     * @param text Tripel, z. B. {@code web-wasm32}
     * @return Ziel
     * @throws IllegalArgumentException bei unbekanntem Format, Betriebssystem, Architektur oder Kombination
     */
    public static TargetTriple parse(String text) {
        String normalized = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        int dash = normalized.indexOf('-');
        if (dash <= 0 || dash == normalized.length() - 1) {
            throw new IllegalArgumentException("Erwartet <os>-<arch>, erhalten: '" + text + "'");
        }
        Os os = lookup(Os.class, normalized.substring(0, dash), text);
        Arch arch = lookup(Arch.class, normalized.substring(dash + 1), text);
        return new TargetTriple(os, arch);
    }

    /**
     * Kanonische ID, z. B. {@code macos-aarch64}.
     *
     * @return ID
     */
    public String id() {
        return id(os, arch);
    }

    @Override
    public String toString() {
        return id();
    }

    /**
     * Gibt an, ob das Ziel ein Browser ist.
     *
     * @return {@code true} für {@code web-*}
     */
    public boolean isWeb() {
        return os == Os.WEB;
    }

    /**
     * Native Bibliotheken des Ziels: LWJGL-Classifier auf Desktop, JNI-ABI-Verzeichnis auf Android, leer im Web.
     *
     * @return Classifier bzw. ABI-Verzeichnis
     */
    public Optional<String> nativesClassifier() {
        boolean arm = arch == Arch.AARCH64;
        return switch (os) {
            case MACOS -> Optional.of(arm ? "natives-macos-arm64" : "natives-macos");
            case LINUX -> Optional.of(arm ? "natives-linux-arm64" : "natives-linux");
            case WINDOWS -> Optional.of(arm ? "natives-windows-arm64" : "natives-windows");
            case ANDROID -> Optional.of("jniLibs/arm64-v8a");
            case WEB -> Optional.empty();
        };
    }

    /**
     * Render-Backend des Ziels.
     *
     * @return Backend-Klasse
     */
    public Class<? extends RenderDevice> renderBackend() {
        return switch (os) {
            case MACOS, LINUX, WINDOWS -> Gl33RenderDevice.class;
            case ANDROID -> Gles3RenderDevice.class;
            case WEB -> WebGl2RenderDevice.class;
        };
    }

    /**
     * Shader-Dialekt des Ziels.
     *
     * @return Dialekt
     */
    public ShaderDialect shaderDialect() {
        return switch (os) {
            case MACOS, LINUX, WINDOWS -> ShaderDialect.GLSL_330_CORE;
            case ANDROID -> ShaderDialect.GLSL_300_ES;
            case WEB -> ShaderDialect.GLSL_300_ES_WEBGL2;
        };
    }

    /**
     * Alle auf dem Ziel lauffähigen Module.
     *
     * @return Module in Deklarationsreihenfolge
     */
    public Set<BuildModule> modules() {
        Set<BuildModule> modules = EnumSet.noneOf(BuildModule.class);
        for (BuildModule module : BuildModule.values()) {
            if (module.supports(this)) {
                modules.add(module);
            }
        }
        return modules;
    }

    private static String id(Os os, Arch arch) {
        return os.name().toLowerCase(Locale.ROOT) + "-" + arch.name().toLowerCase(Locale.ROOT);
    }

    private static <E extends Enum<E>> E lookup(Class<E> type, String token, String original) {
        for (E constant : type.getEnumConstants()) {
            if (constant.name().toLowerCase(Locale.ROOT).equals(token)) {
                return constant;
            }
        }
        String allowed = Arrays.stream(type.getEnumConstants())
                .map(c -> c.name().toLowerCase(Locale.ROOT))
                .collect(Collectors.joining(", "));
        throw new IllegalArgumentException("Unbekannter Bestandteil '" + token + "' in '" + original
                + "' (erlaubt: " + allowed + ")");
    }
}
