package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.core.ResourceProvider;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.stage3d.Stage3DAssets;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Assets eines Projekts: erst Dateien im Projektordner, dann der {@link ResourceProvider} (Archiv). Ein Pfad wird
 * der Reihe nach in {@link Stage3DBuiltins#ASSET_FOLDERS} gesucht; Pfade aus dem Projekt hinaus werden abgelehnt.
 */
public final class ProjectStage3DAssets implements Stage3DAssets {

    private final Path root;
    private final ResourceProvider provider;

    /**
     * Erzeugt die Quelle.
     *
     * @param projectDir Projektordner
     * @param provider   Archivzugriff oder {@code null}
     */
    public ProjectStage3DAssets(Path projectDir, ResourceProvider provider) {
        this.root = projectDir.toAbsolutePath().normalize();
        this.provider = provider;
    }

    @Override
    public byte[] bytes(String path) throws IOException {
        for (String folder : Stage3DBuiltins.ASSET_FOLDERS) {
            Path file = root.resolve(folder + path).normalize();
            if (!file.startsWith(root)) {
                continue;
            }
            if (Files.isRegularFile(file)) {
                return Files.readAllBytes(file);
            }
            String key = root.relativize(file).toString().replace('\\', '/');
            if (provider != null && provider.contains(key)) {
                return provider.readBytes(key);
            }
        }
        throw new IOException("Asset nicht gefunden: " + path);
    }

    @Override
    public Image decode(byte[] encoded, String name) {
        int[] size = new int[2];
        byte[] rgba = TextureManager.decodeImageBytesRgba(encoded, size, name);
        return new Image(size[0], size[1], rgba);
    }
}
