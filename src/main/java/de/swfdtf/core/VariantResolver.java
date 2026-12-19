package de.swfdtf.core;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Plattform-Asset-Varianten ({@code #5462}): löst {@code button.png@mobile} oder {@code bg.png@web} automatisch auf.
 *
 * <p>Für eine VFS-Adresse wie {@code res://ui/button.png} wird der Reihe nach {@code res://ui/button.png@<tag>}
 * für jedes Tag des Profils (spezifischstes zuerst) geprüft; die erste vorhandene Variante gewinnt, sonst gilt die
 * Basisdatei. Adressen, deren Dateiname bereits ein {@code @} enthält, werden unverändert durchgereicht (explizite
 * Variante).</p>
 */
public final class VariantResolver {

    private final VirtualFileSystem vfs;
    private final List<String> profileTags;

    /**
     * Erzeugt einen Resolver für ein Profil.
     *
     * @param vfs         virtuelles Dateisystem, in dem Varianten gesucht werden
     * @param profileTags Variantentags in Prioritätsreihenfolge (spezifischstes zuerst), z. B. {@code [android,
     *                    mobile]}; leer = immer Basisdatei
     */
    public VariantResolver(VirtualFileSystem vfs, List<String> profileTags) {
        this.vfs = Objects.requireNonNull(vfs, "vfs");
        List<String> tags = new ArrayList<>();
        for (String tag : Objects.requireNonNull(profileTags, "profileTags")) {
            String normalized = tag.trim().toLowerCase(Locale.ROOT);
            if (normalized.isEmpty() || normalized.contains("@") || normalized.contains("/")) {
                throw new IllegalArgumentException("Ungültiges Variantentag: '" + tag + "'");
            }
            tags.add(normalized);
        }
        this.profileTags = List.copyOf(tags);
    }

    /**
     * Profil-Tags einer Ziel-ID: {@code android} → {@code [android, mobile]}, {@code ios} → {@code [ios, mobile]},
     * {@code web} → {@code [web]}, Desktop → leer (nur Basisdateien).
     *
     * @param targetId Ziel-ID, z. B. {@code android-arm64}
     * @return Tags in Prioritätsreihenfolge
     */
    public static List<String> profileFor(String targetId) {
        if (targetId == null || targetId.isBlank()) {
            throw new IllegalArgumentException("targetId darf nicht leer sein");
        }
        String normalized = targetId.trim().toLowerCase(Locale.ROOT);
        int dash = normalized.indexOf('-');
        String os = dash < 0 ? normalized : normalized.substring(0, dash);
        return switch (os) {
            case "android" -> List.of("android", "mobile");
            case "ios" -> List.of("ios", "mobile");
            case "web" -> List.of("web");
            default -> List.of();
        };
    }

    /**
     * Erzeugt einen Resolver für eine Ziel-ID.
     *
     * @param vfs      virtuelles Dateisystem
     * @param targetId Ziel-ID, z. B. {@code android-arm64}
     * @return Resolver mit dem Profil des Ziels
     */
    public static VariantResolver forTarget(VirtualFileSystem vfs, String targetId) {
        return new VariantResolver(vfs, profileFor(targetId));
    }

    /**
     * Liefert die Tags dieses Profils.
     *
     * @return unveränderliche Tag-Liste in Prioritätsreihenfolge
     */
    public List<String> profileTags() {
        return profileTags;
    }

    /**
     * Löst eine Adresse auf die passende Variante oder die Basisdatei auf.
     *
     * @param uri VFS-Adresse der Basisdatei, z. B. {@code res://ui/button.png}
     * @return Adresse der Variante, falls vorhanden, sonst {@code uri}
     * @throws IOException bei Zugriffsfehlern des VFS
     */
    public String resolve(String uri) throws IOException {
        VirtualFileSystem.Location location = VirtualFileSystem.Location.parse(uri);
        String path = location.path();
        String fileName = path.substring(path.lastIndexOf('/') + 1);
        if (fileName.indexOf('@') >= 0) {
            return uri;
        }
        for (String tag : profileTags) {
            String candidate = location.scheme() + "://" + path + "@" + tag;
            if (vfs.exists(candidate)) {
                return candidate;
            }
        }
        return uri;
    }

    /**
     * Liest die aufgelöste Datei.
     *
     * @param uri VFS-Adresse der Basisdatei
     * @return Inhalt der Variante oder der Basisdatei
     * @throws IOException wenn weder Variante noch Basisdatei existiert oder das Lesen scheitert
     */
    public byte[] read(String uri) throws IOException {
        return vfs.read(resolve(uri));
    }
}
