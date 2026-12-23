package de.swfdtf.platform;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

/**
 * Deep-Link {@code kagayaki://resume/<kapitel>?line=<zeilenindex>} zum Fortsetzen eines Lesestands.
 *
 * <p>Wird von Sprungliste, Startbildschirm-Widget und Kurzbefehl-Aktion gemeinsam genutzt
 * ({@code #5574}, {@code #5576}, {@code #5577}).
 */
public final class ResumeDeepLink {

    /** URI-Schema der Engine. */
    public static final String SCHEME = "kagayaki";

    /** Host-Teil für das Fortsetzen eines Lesestands. */
    public static final String RESUME_HOST = "resume";

    private static final String LINE_PREFIX = "line=";

    private ResumeDeepLink() {
    }

    /**
     * Ziel eines Deep-Links.
     *
     * @param chapterId Kapitel-ID
     * @param lineIndex Zeilenindex
     */
    public record Target(String chapterId, int lineIndex) {
    }

    /**
     * Baut den Link für einen Lesestand.
     *
     * @param point Lesestand
     * @return Deep-Link
     */
    public static URI encode(ResumePoint point) {
        try {
            return new URI(SCHEME, RESUME_HOST, "/" + point.chapterId(), LINE_PREFIX + point.lineIndex(), null);
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Kapitel-ID lässt sich nicht als URI kodieren", e);
        }
    }

    /**
     * Liest ein Ziel aus einem Deep-Link.
     *
     * @param uri zu prüfender Link
     * @return Ziel oder leer, wenn Schema, Host, Pfad oder Zeilenindex nicht passen
     */
    public static Optional<Target> decode(URI uri) {
        if (uri == null || !SCHEME.equalsIgnoreCase(uri.getScheme()) || !RESUME_HOST.equals(uri.getHost())) {
            return Optional.empty();
        }
        String path = uri.getPath();
        String query = uri.getRawQuery();
        if (path == null || !path.startsWith("/") || query == null || !query.startsWith(LINE_PREFIX)) {
            return Optional.empty();
        }
        String chapter = path.substring(1);
        if (!ResumePoint.CHAPTER_ID.matcher(chapter).matches()) {
            return Optional.empty();
        }
        try {
            int line = Integer.parseInt(query.substring(LINE_PREFIX.length()));
            return line < 0 ? Optional.empty() : Optional.of(new Target(chapter, line));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
