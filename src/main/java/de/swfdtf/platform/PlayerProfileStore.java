package de.swfdtf.platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Getrennte Spielerprofile auf geteilten Rechnern, etwa in Schullaboren, ohne Betriebssystemkonten ({@code #5598}).
 *
 * <p>Jedes Profil liegt in einem eigenen Unterverzeichnis {@code <root>/<profil>/} und besitzt seinen eigenen
 * {@link ScopedSaveStore}. Dadurch sieht ein Profil nur die eigenen Spielstände. Profilkennungen sind auf
 * {@code [A-Za-z0-9_-]} beschränkt, damit keine Pfade ausbrechen können.</p>
 */
public final class PlayerProfileStore {

    private static final Pattern PROFILE_ID = Pattern.compile("[A-Za-z0-9_-]{1,32}");

    private final Path root;

    /**
     * Erzeugt den Profilspeicher.
     *
     * @param root Wurzelverzeichnis aller Profile (wird angelegt)
     * @throws IOException wenn das Verzeichnis nicht angelegt werden kann
     */
    public PlayerProfileStore(Path root) throws IOException {
        this.root = Files.createDirectories(Objects.requireNonNull(root, "root"));
    }

    /**
     * Legt ein Profil an. Ein bereits vorhandenes Profil bleibt unverändert.
     *
     * @param profileId Profilkennung
     * @throws IOException bei Dateisystemfehlern
     */
    public void createProfile(String profileId) throws IOException {
        Files.createDirectories(profileDir(profileId));
    }

    /**
     * Alle angelegten Profile, sortiert.
     *
     * @return Profilkennungen
     * @throws IOException bei Lesefehlern
     */
    public List<String> profiles() throws IOException {
        try (Stream<Path> dirs = Files.list(root)) {
            return dirs.filter(Files::isDirectory).map(p -> p.getFileName().toString())
                    .filter(n -> PROFILE_ID.matcher(n).matches()).sorted().toList();
        }
    }

    /**
     * Spielstandspeicher eines bestehenden Profils.
     *
     * @param profileId Profilkennung
     * @return Speicher, der nur auf das Profil zugreift
     * @throws IOException         bei Dateisystemfehlern
     * @throws IllegalArgumentException wenn das Profil nicht angelegt ist
     */
    public ScopedSaveStore savesOf(String profileId) throws IOException {
        Path dir = profileDir(profileId);
        if (!Files.isDirectory(dir)) {
            throw new IllegalArgumentException("Profil nicht angelegt: " + profileId);
        }
        return new ScopedSaveStore(dir);
    }

    private Path profileDir(String profileId) {
        if (profileId == null || !PROFILE_ID.matcher(profileId).matches()) {
            throw new IllegalArgumentException("Ungueltige Profilkennung: " + profileId);
        }
        return root.resolve(profileId);
    }
}
