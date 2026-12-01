package de.swfdtf.core;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * GPU-Formatverhandlung für komprimierte Texturen ({@code #5446}).
 *
 * <p>Prüft zur Laufzeit die Auswahlkette {@code BC7 → S3TC → ASTC → ETC2 → RGBA8} gegen API, Version und
 * Extensions des aktiven Kontexts und lädt die erste Texturvariante, die sowohl unterstützt als auch im Archiv
 * vorhanden ist. Desktop-Familien (BCn) haben Vorrang, weil sie dort nativ dekodiert werden; ein GLES-Gerät ohne
 * S3TC/BPTC fällt damit auf ASTC bzw. ETC2 zurück. Jeder Prüfschritt wird unter Kategorie {@value #LOG_CATEGORY}
 * protokolliert (Log-Test der Auswahlkette).</p>
 *
 * <p>Variantenschema im Archiv: {@code <basis>.<suffix>.ktx} für komprimierte Formate
 * (z. B. {@code textures/bg.astc.ktx}), {@code <basis>.png} als unkomprimierter Rückfall.</p>
 */
public final class GpuFormatNegotiator {

    /** Log-Kategorie der Auswahlkette. */
    public static final String LOG_CATEGORY = "GpuFormat";

    /** Grafik-API des Kontexts. */
    public enum Api {
        /** Desktop-OpenGL (Core/Compat). */
        OPENGL,
        /** OpenGL ES / WebGL 2. */
        OPENGL_ES
    }

    /** Texturformatfamilien in Präferenzreihenfolge. */
    public enum TextureFormat {
        /** BC7 (BPTC). */
        BC7("bc7", ".bc7.ktx"),
        /** S3TC/BC3 (DXT5). */
        S3TC("s3tc", ".s3tc.ktx"),
        /** ASTC LDR. */
        ASTC("astc", ".astc.ktx"),
        /** ETC2/EAC. */
        ETC2("etc2", ".etc2.ktx"),
        /** Unkomprimiert. */
        RGBA8("rgba8", ".png");

        private final String id;
        private final String suffix;

        TextureFormat(String id, String suffix) {
            this.id = id;
            this.suffix = suffix;
        }

        /**
         * Kurz-ID des Formats.
         *
         * @return ID
         */
        public String id() {
            return id;
        }

        /**
         * Dateisuffix der Variante.
         *
         * @return Suffix inklusive Punkt
         */
        public String suffix() {
            return suffix;
        }
    }

    /**
     * Fähigkeiten des Grafikkontexts.
     *
     * @param api        API
     * @param major      Hauptversion
     * @param minor      Nebenversion
     * @param extensions Extension-Namen
     */
    public record Capabilities(Api api, int major, int minor, Set<String> extensions) {

        /** Kopiert die Extensions unveränderlich. */
        public Capabilities {
            Objects.requireNonNull(api, "api");
            extensions = Set.copyOf(extensions);
        }

        /**
         * Prüft eine Mindestversion.
         *
         * @param maj Hauptversion
         * @param min Nebenversion
         * @return {@code true}, wenn erfüllt
         */
        public boolean atLeast(int maj, int min) {
            return major > maj || (major == maj && minor >= min);
        }

        /**
         * Liest die Fähigkeiten des aktuell gebundenen OpenGL-Kontexts (benötigt einen aktiven Kontext).
         *
         * @return Fähigkeiten
         */
        public static Capabilities fromCurrentGlContext() {
            String version = GL11.glGetString(GL11.GL_VERSION);
            String v = version != null ? version : "";
            Api api = v.startsWith("OpenGL ES") ? Api.OPENGL_ES : Api.OPENGL;
            String numeric = v.replaceFirst("^OpenGL ES\\s*", "").trim();
            int major = 0;
            int minor = 0;
            String[] parts = numeric.split("[ .]");
            try {
                major = Integer.parseInt(parts[0]);
                minor = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            } catch (NumberFormatException ex) {
                // unbekanntes Format → 0.0
            }
            Set<String> ext = new LinkedHashSet<>();
            int count = GL11.glGetInteger(GL30.GL_NUM_EXTENSIONS);
            for (int i = 0; i < count; i++) {
                String name = GL30.glGetStringi(GL11.GL_EXTENSIONS, i);
                if (name != null) {
                    ext.add(name);
                }
            }
            return new Capabilities(api, major, minor, ext);
        }
    }

    /**
     * Ergebnis einer Verhandlung.
     *
     * @param format gewähltes Format
     * @param path   geladener Archivpfad
     * @param data   Dateiinhalt
     * @param chain  protokollierte Prüfschritte in Reihenfolge
     */
    public record Selection(TextureFormat format, String path, byte[] data, List<String> chain) {

        /** Kopiert die Kette unveränderlich. */
        public Selection {
            chain = List.copyOf(chain);
        }
    }

    private final EngineLogger logger;

    /**
     * Erzeugt einen Verhandler.
     *
     * @param logger Logger für die Auswahlkette ({@code null} = kein Logging)
     */
    public GpuFormatNegotiator(EngineLogger logger) {
        this.logger = logger;
    }

    /**
     * Liefert den Grund, warum ein Format nicht unterstützt wird, oder {@code null}, wenn es unterstützt ist.
     *
     * @param format Format
     * @param caps   Fähigkeiten
     * @return Ablehnungsgrund oder {@code null}
     */
    public static String unsupportedReason(TextureFormat format, Capabilities caps) {
        Set<String> ext = caps.extensions();
        boolean gl = caps.api() == Api.OPENGL;
        return switch (format) {
            case BC7 -> (gl && caps.atLeast(4, 2)) || ext.contains("GL_ARB_texture_compression_bptc")
                    || ext.contains("GL_EXT_texture_compression_bptc")
                    ? null : "GL_ARB/EXT_texture_compression_bptc fehlt";
            case S3TC -> ext.contains("GL_EXT_texture_compression_s3tc")
                    || ext.contains("WEBGL_compressed_texture_s3tc")
                    ? null : "GL_EXT_texture_compression_s3tc fehlt";
            case ASTC -> ext.contains("GL_KHR_texture_compression_astc_ldr")
                    || (!gl && caps.atLeast(3, 2))
                    ? null : "GL_KHR_texture_compression_astc_ldr fehlt";
            case ETC2 -> (!gl && caps.atLeast(3, 0)) || (gl && caps.atLeast(4, 3))
                    || ext.contains("GL_ARB_ES3_compatibility")
                    ? null : "weder GLES 3.0 noch GL 4.3/GL_ARB_ES3_compatibility";
            case RGBA8 -> null;
        };
    }

    /**
     * Liefert alle unterstützten Formate in Präferenzreihenfolge.
     *
     * @param caps Fähigkeiten
     * @return unterstützte Formate (endet immer mit {@link TextureFormat#RGBA8})
     */
    public static List<TextureFormat> supportedChain(Capabilities caps) {
        List<TextureFormat> out = new ArrayList<>();
        for (TextureFormat f : TextureFormat.values()) {
            if (unsupportedReason(f, caps) == null) {
                out.add(f);
            }
        }
        return out;
    }

    /**
     * Wählt das beste Format und lädt die passende Variante aus dem Archiv.
     *
     * @param archive  Archiv-/Dateiquelle (z. B. {@code VpakVfsSource})
     * @param basePath Basispfad ohne Suffix, z. B. {@code textures/bg}
     * @param caps     Fähigkeiten
     * @return Auswahl
     * @throws IOException wenn keine Variante (auch nicht {@code .png}) vorhanden ist
     */
    public Selection load(VfsSource archive, String basePath, Capabilities caps) throws IOException {
        Objects.requireNonNull(archive, "archive");
        String base = VirtualFileSystem.normalizePath(Objects.requireNonNull(basePath, "basePath"));
        List<String> chain = new ArrayList<>();
        log(chain, "Verhandlung für '" + base + "' auf " + caps.api() + " " + caps.major() + "." + caps.minor());
        for (TextureFormat format : TextureFormat.values()) {
            String label = format.name();
            String reason = unsupportedReason(format, caps);
            if (reason != null) {
                log(chain, label + ": übersprungen (" + reason + ")");
                continue;
            }
            String path = base + format.suffix();
            if (!archive.exists(path)) {
                log(chain, label + ": unterstützt, Variante fehlt im Archiv (" + path + ")");
                continue;
            }
            byte[] data = archive.read(path);
            log(chain, label + ": gewählt (" + path + ", " + data.length + " Bytes)");
            return new Selection(format, path, data, chain);
        }
        log(chain, "keine Variante für '" + base + "' gefunden");
        throw new NoSuchFileException(base + ".*", null, "Keine Texturvariante in " + archive.describe());
    }

    private void log(List<String> chain, String message) {
        chain.add(message);
        if (logger != null) {
            logger.info(LOG_CATEGORY, message);
        }
    }
}
