package de.swfdtf.liveops;

import java.nio.file.Path;

/**
 * Installierter Mod.
 *
 * @param manifest Manifest
 * @param directory Mod-Verzeichnis
 * @param enabled vom Nutzer aktiviert
 */
public record InstalledMod(ModManifest manifest, Path directory, boolean enabled) {
}
