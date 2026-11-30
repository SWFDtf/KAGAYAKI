package de.swfdtf.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * DRM-freier Offline-Store-Dienst ({@code #2826}): Standard für Standalone-Builds und automatischer Fallback,
 * wenn kein Store-Client läuft.
 *
 * <p>Persistiert unter einem lokalen Verzeichnis ({@code achievements.txt}, {@code cloud/<slot>.sav},
 * {@code workshop/<id>.ugc}); Schreibvorgänge erfolgen atomar (temporäre Datei + {@code ATOMIC_MOVE}). Ohne
 * Verzeichnis arbeitet der Dienst rein im Speicher. Ein Overlay gibt es nicht.</p>
 */
public final class OfflineStorefrontService implements StorefrontService {

    private static final Pattern SLOT = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    private final Path root;
    private final String userId;
    private final Set<String> achievements = new TreeSet<>();
    private final Map<String, byte[]> saves = new TreeMap<>();
    private final Map<String, WorkshopItem> workshop = new TreeMap<>();

    /**
     * Erzeugt einen Offline-Dienst.
     *
     * @param root   Datenverzeichnis oder {@code null} für reinen Speicherbetrieb
     * @param userId lokale Benutzer-ID (z. B. Profilname)
     */
    public OfflineStorefrontService(Path root, String userId) {
        this.root = root;
        this.userId = Objects.requireNonNull(userId, "userId");
        if (root != null) {
            load();
        }
    }

    @Override
    public StorefrontKind kind() {
        return StorefrontKind.STANDALONE;
    }

    @Override
    public String userId() {
        return userId;
    }

    @Override
    public synchronized boolean unlockAchievement(String achievementId) {
        boolean added = achievements.add(requireId(achievementId));
        if (added && root != null) {
            writeAtomic(root.resolve("achievements.txt"),
                    String.join("\n", achievements).getBytes(StandardCharsets.UTF_8));
        }
        return added;
    }

    @Override
    public synchronized boolean isAchievementUnlocked(String achievementId) {
        return achievements.contains(achievementId);
    }

    @Override
    public synchronized Set<String> unlockedAchievements() {
        return Collections.unmodifiableSet(new TreeSet<>(achievements));
    }

    @Override
    public synchronized void writeCloudSave(String slot, byte[] data) {
        requireSlot(slot);
        saves.put(slot, data.clone());
        if (root != null) {
            writeAtomic(root.resolve("cloud").resolve(slot + ".sav"), data);
        }
    }

    @Override
    public synchronized Optional<byte[]> readCloudSave(String slot) {
        requireSlot(slot);
        byte[] data = saves.get(slot);
        return data == null ? Optional.empty() : Optional.of(data.clone());
    }

    @Override
    public OverlayStatus overlayStatus() {
        return OverlayStatus.UNAVAILABLE;
    }

    @Override
    public synchronized List<WorkshopItem> workshopItems() {
        return List.copyOf(workshop.values());
    }

    @Override
    public synchronized WorkshopItem publishWorkshopItem(String title, byte[] content) {
        String id = "local-" + HexFormat.of().toHexDigits(title.hashCode()) + "-" + workshop.size();
        WorkshopItem item = new WorkshopItem(id, title, content.length);
        workshop.put(id, item);
        if (root != null) {
            writeAtomic(root.resolve("workshop").resolve(id + ".ugc"), content);
            writeAtomic(root.resolve("workshop").resolve(id + ".title"), title.getBytes(StandardCharsets.UTF_8));
        }
        return item;
    }

    private void load() {
        try {
            Path ach = root.resolve("achievements.txt");
            if (Files.isRegularFile(ach)) {
                for (String line : Files.readAllLines(ach, StandardCharsets.UTF_8)) {
                    if (!line.isBlank()) {
                        achievements.add(line.trim());
                    }
                }
            }
            Path cloud = root.resolve("cloud");
            if (Files.isDirectory(cloud)) {
                try (Stream<Path> files = Files.list(cloud)) {
                    for (Path f : files.filter(p -> p.toString().endsWith(".sav")).sorted().toList()) {
                        String name = f.getFileName().toString();
                        saves.put(name.substring(0, name.length() - 4), Files.readAllBytes(f));
                    }
                }
            }
            Path ugc = root.resolve("workshop");
            if (Files.isDirectory(ugc)) {
                try (Stream<Path> files = Files.list(ugc)) {
                    for (Path f : files.filter(p -> p.toString().endsWith(".ugc")).sorted().toList()) {
                        String name = f.getFileName().toString();
                        String id = name.substring(0, name.length() - 4);
                        Path titleFile = ugc.resolve(id + ".title");
                        String title = Files.isRegularFile(titleFile)
                                ? Files.readString(titleFile, StandardCharsets.UTF_8) : id;
                        workshop.put(id, new WorkshopItem(id, title, Files.size(f)));
                    }
                }
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Offline-Store-Daten nicht lesbar: " + root, ex);
        }
    }

    private static void writeAtomic(Path target, byte[] data) {
        try {
            Files.createDirectories(target.getParent());
            Path tmp = Files.createTempFile(target.getParent(), target.getFileName().toString(), ".tmp");
            Files.write(tmp, data);
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            throw new UncheckedIOException("Offline-Store-Daten nicht schreibbar: " + target, ex);
        }
    }

    private static String requireId(String id) {
        if (id == null || id.isBlank() || id.contains("\n")) {
            throw new IllegalArgumentException("Ungültige Achievement-ID: " + id);
        }
        return id;
    }

    private static void requireSlot(String slot) {
        if (slot == null || !SLOT.matcher(slot).matches()) {
            throw new IllegalArgumentException("Ungültiger Save-Slot: " + slot);
        }
    }

    /**
     * Liefert alle gespeicherten Slot-Namen.
     *
     * @return sortierte Slot-Namen
     */
    public synchronized List<String> cloudSlots() {
        return List.copyOf(saves.keySet());
    }
}
