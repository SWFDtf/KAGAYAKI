package de.swfdtf.liveops;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Installiert Mod-Pakete aus nicht vertrauenswürdigen Quellen ({@code #5847}, {@code #5848}): Prüfsumme,
 * Zip-Slip-Schutz, Größen- und Anzahlgrenzen, Abgleich von ID und Version, Entpacken in ein Zwischenverzeichnis.
 */
public final class ModInstaller {

    /** Maximale Paketgröße (gepackt). */
    public static final int MAX_PACKAGE_BYTES = 64 << 20;
    /** Maximale entpackte Gesamtgröße. */
    public static final long MAX_UNPACKED_BYTES = 256L << 20;
    /** Maximale Zahl der Einträge. */
    public static final int MAX_ENTRIES = 4096;

    private ModInstaller() {
    }

    /**
     * Installiert oder aktualisiert einen Mod nach {@code modsRoot/<id>}.
     *
     * @param zip Paket
     * @param listing erwartete ID, Version und Prüfsumme
     * @param modsRoot Mod-Wurzelverzeichnis
     * @return Manifest des installierten Mods
     * @throws IOException bei Lese-/Schreibfehlern oder abgelehntem Paket
     */
    public static ModManifest install(byte[] zip, ModListing listing, Path modsRoot) throws IOException {
        if (zip.length > MAX_PACKAGE_BYTES) {
            throw new IOException("Paket zu groß: " + listing.modId());
        }
        if (listing.md5() != null && !listing.md5().equalsIgnoreCase(md5(zip))) {
            throw new IOException("Prüfsumme stimmt nicht: " + listing.modId());
        }
        Files.createDirectories(modsRoot);
        Path staging = Files.createTempDirectory(modsRoot, ".staging-");
        try {
            unpack(zip, staging);
            ModManifest manifest = readManifest(staging);
            if (!manifest.id().equals(listing.modId()) || !manifest.version().equals(listing.version())) {
                throw new IOException("Paket enthält " + manifest.id() + " " + manifest.version() + ", erwartet "
                        + listing.modId() + " " + listing.version());
            }
            Path target = modsRoot.resolve(manifest.id());
            Path old = modsRoot.resolve(".old-" + manifest.id());
            delete(old);
            if (Files.exists(target)) {
                Files.move(target, old, StandardCopyOption.ATOMIC_MOVE);
            }
            Files.move(staging, target, StandardCopyOption.ATOMIC_MOVE);
            delete(old);
            return manifest;
        } finally {
            delete(staging);
        }
    }

    private static ModManifest readManifest(Path dir) throws IOException {
        Path file = dir.resolve(ModResolver.MANIFEST_FILE);
        if (!Files.isRegularFile(file) || Files.size(file) > 65_536) {
            throw new IOException("mod.toml fehlt oder ist zu groß");
        }
        try {
            return ModManifest.parse(ModResolver.MANIFEST_FILE, Files.readString(file, StandardCharsets.UTF_8));
        } catch (ModManifestException e) {
            throw new IOException(e.getMessage(), e);
        }
    }

    private static void unpack(byte[] zip, Path dir) throws IOException {
        Set<String> seen = new HashSet<>();
        long total = 0;
        int entries = 0;
        byte[] buffer = new byte[16_384];
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) {
                if (++entries > MAX_ENTRIES) {
                    throw new IOException("zu viele Einträge im Paket");
                }
                String name = entry.getName();
                Path target = dir.resolve(name).normalize();
                if (name.startsWith("/") || name.contains("\\") || name.contains(":")
                        || ("/" + name + "/").contains("/../") || !target.startsWith(dir) || target.equals(dir)) {
                    throw new IOException("unzulässiger Pfad im Paket: " + name);
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                    continue;
                }
                if (!seen.add(target.toString().toLowerCase(Locale.ROOT))) {
                    throw new IOException("doppelter Eintrag im Paket: " + name);
                }
                Files.createDirectories(target.getParent());
                try (OutputStream out = Files.newOutputStream(target)) {
                    for (int n = in.read(buffer); n >= 0; n = in.read(buffer)) {
                        total += n;
                        if (total > MAX_UNPACKED_BYTES) {
                            throw new IOException("Paket entpackt zu groß");
                        }
                        out.write(buffer, 0, n);
                    }
                }
            }
        }
    }

    private static String md5(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void delete(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException error) throws IOException {
                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
