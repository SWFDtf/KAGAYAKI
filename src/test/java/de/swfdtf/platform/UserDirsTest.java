package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Prüft {@link UserDirs} ({@code #5434}) für Linux (XDG inkl. Overrides), Windows und macOS.
 */
class UserDirsTest {

    private static final String APP = "kagayaki";

    @Test
    void linuxUsesXdgDefaultsWithoutEnvironment() {
        UserDirs dirs = UserDirs.resolve("Linux", "/home/anna", Map.of(), APP);
        assertEquals(Path.of("/home/anna/.local/share/kagayaki"), dirs.dataDir());
        assertEquals(Path.of("/home/anna/.config/kagayaki"), dirs.configDir());
        assertEquals(Path.of("/home/anna/.cache/kagayaki"), dirs.cacheDir());
        assertEquals(Path.of("/home/anna/.local/state/kagayaki"), dirs.stateDir());
        assertEquals(Path.of("/home/anna/.local/share/kagayaki/saves"), dirs.saveDir());
    }

    @Test
    void linuxHonoursAllXdgOverrides() {
        Map<String, String> env = Map.of(
                "XDG_DATA_HOME", "/data/x",
                "XDG_CONFIG_HOME", "/conf/x",
                "XDG_CACHE_HOME", "/cache/x",
                "XDG_STATE_HOME", "/state/x");
        UserDirs dirs = UserDirs.resolve("Linux", "/home/anna", env, APP);
        assertEquals(Path.of("/data/x/kagayaki"), dirs.dataDir());
        assertEquals(Path.of("/conf/x/kagayaki"), dirs.configDir());
        assertEquals(Path.of("/cache/x/kagayaki"), dirs.cacheDir());
        assertEquals(Path.of("/state/x/kagayaki"), dirs.stateDir());
    }

    @Test
    void linuxIgnoresRelativeAndEmptyXdgValuesAsRequiredBySpecification() {
        Map<String, String> env = Map.of("XDG_DATA_HOME", "relative/dir", "XDG_CONFIG_HOME", "",
                "XDG_CACHE_HOME", "  ");
        UserDirs dirs = UserDirs.resolve("Linux", "/home/anna", env, APP);
        assertEquals(Path.of("/home/anna/.local/share/kagayaki"), dirs.dataDir());
        assertEquals(Path.of("/home/anna/.config/kagayaki"), dirs.configDir());
        assertEquals(Path.of("/home/anna/.cache/kagayaki"), dirs.cacheDir());
    }

    @Test
    void linuxPartialOverrideLeavesOthersAtDefault() {
        UserDirs dirs = UserDirs.resolve("Linux", "/home/anna", Map.of("XDG_CACHE_HOME", "/var/c"), APP);
        assertEquals(Path.of("/var/c/kagayaki"), dirs.cacheDir());
        assertEquals(Path.of("/home/anna/.config/kagayaki"), dirs.configDir());
    }

    @Test
    void windowsUsesAppDataAndLocalAppData() {
        Map<String, String> env = Map.of("APPDATA", "C:\\Users\\Anna\\AppData\\Roaming",
                "LOCALAPPDATA", "D:\\Local");
        UserDirs dirs = UserDirs.resolve("Windows 11", "C:\\Users\\Anna", env, APP);
        assertEquals(Path.of("C:\\Users\\Anna\\AppData\\Roaming").resolve(APP), dirs.dataDir());
        assertEquals(Path.of("C:\\Users\\Anna\\AppData\\Roaming").resolve(APP).resolve("Config"),
                dirs.configDir());
        assertEquals(Path.of("D:\\Local").resolve(APP).resolve("Cache"), dirs.cacheDir());
        assertEquals(Path.of("D:\\Local").resolve(APP).resolve("State"), dirs.stateDir());
    }

    @Test
    void windowsFallsBackToProfileSubfoldersWithoutEnvironment() {
        UserDirs dirs = UserDirs.resolve("Windows 10", "C:\\Users\\Anna", Map.of(), APP);
        Path home = Path.of("C:\\Users\\Anna");
        assertEquals(home.resolve("AppData").resolve("Roaming").resolve(APP), dirs.dataDir());
        assertEquals(home.resolve("AppData").resolve("Local").resolve(APP).resolve("Cache"), dirs.cacheDir());
    }

    @Test
    void windowsIgnoresXdgVariables() {
        UserDirs dirs = UserDirs.resolve("Windows 11", "C:\\Users\\Anna",
                Map.of("XDG_DATA_HOME", "/xdg", "APPDATA", "C:\\R"), APP);
        assertEquals(Path.of("C:\\R").resolve(APP), dirs.dataDir());
    }

    @Test
    void macOsUsesLibraryFolders() {
        UserDirs dirs = UserDirs.resolve("Mac OS X", "/Users/anna", Map.of("XDG_DATA_HOME", "/ignored"), APP);
        assertEquals(Path.of("/Users/anna/Library/Application Support/kagayaki"), dirs.dataDir());
        assertEquals(Path.of("/Users/anna/Library/Preferences/kagayaki"), dirs.configDir());
        assertEquals(Path.of("/Users/anna/Library/Caches/kagayaki"), dirs.cacheDir());
        assertEquals(Path.of("/Users/anna/Library/Application Support/kagayaki/saves"), dirs.saveDir());
    }

    @Test
    void currentResolvesForTheRunningProcess() {
        UserDirs dirs = UserDirs.current(APP);
        assertEquals(APP, dirs.dataDir().getFileName().toString());
    }
}
