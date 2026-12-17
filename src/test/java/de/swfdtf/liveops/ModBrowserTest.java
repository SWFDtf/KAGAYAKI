package de.swfdtf.liveops;

import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.ui.ModBrowserScreen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mod-Browser ({@code #5849}): Installation ohne Neustart, Katalogdaten und Fehlerfälle. */
class ModBrowserTest {

    private static final String ALPHA_MANIFEST = "id = \"alpha\"\nversion = \"1.2.0\"\nname = \"Alpha\"\n";

    @TempDir
    Path tmp;

    private static ModCatalogEntry alpha(byte[] zip) {
        ModListing listing = new ModListing("alpha", ModManifest.Version.parse("1.2.0"), null, "alpha-1.2.0.zip");
        return new ModCatalogEntry(listing, "Alpha", 4.5, zip.length, "Nachtszene mit neuer Musik");
    }

    private static ModProvider provider(byte[] zip) {
        return new ModProvider() {
            @Override
            public List<ModListing> subscribed() {
                return List.of();
            }

            @Override
            public byte[] download(ModListing listing) {
                return zip;
            }
        };
    }

    @Test
    void installationTakesEffectOnTheRunningOverlayWithoutRestart() throws IOException {
        ModLibrary library = new ModLibrary(tmp.resolve("mods"));
        VirtualFileSystem vfs = new VirtualFileSystem();
        ModOverlay overlay = new ModOverlay(vfs, VirtualFileSystem.RES);
        overlay.apply(library.loadOrder());
        assertFalse(vfs.exists("res://assets/bg.png"));

        byte[] zip = ModTestSupport.zip(Map.of("mod.toml", ALPHA_MANIFEST, "assets/bg.png", "night"));
        ModCatalogEntry entry = alpha(zip);
        ModBrowser browser = new ModBrowser(() -> List.of(entry), provider(zip), library, overlay);
        assertFalse(browser.isInstalled(entry));

        browser.install(entry);

        assertTrue(browser.isInstalled(entry));
        assertArrayEquals("night".getBytes(StandardCharsets.UTF_8), vfs.read("res://assets/bg.png"));
    }

    @Test
    void browserScreenInstallsWithAClickAndShowsTheEntryAsInstalled() throws IOException {
        ModLibrary library = new ModLibrary(tmp.resolve("mods"));
        VirtualFileSystem vfs = new VirtualFileSystem();
        ModOverlay overlay = new ModOverlay(vfs, VirtualFileSystem.RES);
        overlay.apply(library.loadOrder());
        byte[] zip = ModTestSupport.zip(Map.of("mod.toml", ALPHA_MANIFEST, "assets/bg.png", "night"));
        ModCatalogEntry entry = alpha(zip);
        ModBrowser browser = new ModBrowser(() -> List.of(entry), provider(zip), library, overlay);

        ModBrowserScreen screen = new ModBrowserScreen(browser);
        screen.layout(1920, 1080);
        assertEquals("Installieren", ((TextButton) child(screen, "mod-install-alpha")).getText());
        String line = ((TextWidget) child(screen, "mod-browser-entry-alpha")).getSourceText();
        assertTrue(line.contains("Alpha") && line.contains("4,5 von 5") && line.contains("MiB"), line);
        assertTrue(child(screen, "mod-browser-preview-alpha").getBounds().width() > 0);

        ((TextButton) child(screen, "mod-install-alpha")).click();
        screen.layout(1920, 1080);

        assertEquals("Installiert", ((TextButton) child(screen, "mod-install-alpha")).getText());
        assertArrayEquals("night".getBytes(StandardCharsets.UTF_8), vfs.read("res://assets/bg.png"));
        assertTrue(child(screen, "mod-browser-entry-alpha").getBounds().height() > 0);
    }

    @Test
    void failedDownloadShowsAnErrorInsteadOfCrashing() throws IOException {
        ModLibrary library = new ModLibrary(tmp.resolve("mods"));
        VirtualFileSystem vfs = new VirtualFileSystem();
        ModOverlay overlay = new ModOverlay(vfs, VirtualFileSystem.RES);
        overlay.apply(library.loadOrder());
        byte[] zip = ModTestSupport.zip(Map.of("mod.toml", ALPHA_MANIFEST));
        ModCatalogEntry entry = alpha(zip);
        ModProvider broken = new ModProvider() {
            @Override
            public List<ModListing> subscribed() {
                return List.of();
            }

            @Override
            public byte[] download(ModListing listing) throws IOException {
                throw new IOException("Netz nicht erreichbar");
            }
        };
        ModBrowserScreen screen = new ModBrowserScreen(
                new ModBrowser(() -> List.of(entry), broken, library, overlay));
        screen.layout(1920, 1080);

        ((TextButton) child(screen, "mod-install-alpha")).click();
        screen.layout(1920, 1080);

        String error = ((TextWidget) child(screen, "mod-browser-error")).getSourceText();
        assertTrue(error.contains("Netz nicht erreichbar"), error);
        assertFalse(library.installed().stream().anyMatch(m -> m.manifest().id().equals("alpha")));
    }

    @Test
    void catalogEntriesRejectOutOfRangeRatingAndNegativeSize() {
        ModListing listing = new ModListing("alpha", ModManifest.Version.parse("1.0.0"), null, "x");
        assertThrows(IllegalArgumentException.class, () -> new ModCatalogEntry(listing, "A", 5.5, 1, ""));
        assertThrows(IllegalArgumentException.class, () -> new ModCatalogEntry(listing, "A", -0.1, 1, ""));
        assertThrows(IllegalArgumentException.class, () -> new ModCatalogEntry(listing, "A", 4, -1, ""));
    }

    private static UiNode child(ModBrowserScreen screen, String id) {
        return screen.getRoot().getChildren().stream().filter(n -> id.equals(n.getId())).findFirst()
                .orElseThrow(() -> new AssertionError("fehlt: " + id));
    }
}
