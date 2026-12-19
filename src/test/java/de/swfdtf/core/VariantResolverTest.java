package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #5462}: Auf dem Mobile-Profil liefert {@code res://ui/button.png} die
 * {@code @mobile}-Variante, sonst die Basisdatei.
 */
class VariantResolverTest {

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static VirtualFileSystem vfs() {
        InMemoryVfsSource res = new InMemoryVfsSource("res");
        res.write("ui/button.png", bytes("base"));
        res.write("ui/button.png@mobile", bytes("mobile"));
        res.write("ui/bg.png", bytes("bg-base"));
        res.write("ui/bg.png@web", bytes("bg-web"));
        res.write("ui/only-base.png", bytes("only"));
        res.write("ui/icon.png", bytes("icon-base"));
        res.write("ui/icon.png@android", bytes("icon-android"));
        res.write("ui/icon.png@mobile", bytes("icon-mobile"));
        return new VirtualFileSystem().mount(VirtualFileSystem.RES, res);
    }

    @Test
    void mobileProfileGetsMobileVariantOthersGetBaseFile() throws IOException {
        VirtualFileSystem vfs = vfs();
        assertArrayEquals(bytes("mobile"), VariantResolver.forTarget(vfs, "android-arm64").read("res://ui/button.png"));
        assertArrayEquals(bytes("mobile"), VariantResolver.forTarget(vfs, "ios-arm64").read("res://ui/button.png"));
        assertArrayEquals(bytes("base"), VariantResolver.forTarget(vfs, "macos-aarch64").read("res://ui/button.png"));
        assertArrayEquals(bytes("base"), VariantResolver.forTarget(vfs, "web-wasm32").read("res://ui/button.png"));
    }

    @Test
    void webVariantAndBaseFallback() throws IOException {
        VariantResolver web = VariantResolver.forTarget(vfs(), "web-wasm32");
        assertEquals("res://ui/bg.png@web", web.resolve("res://ui/bg.png"));
        assertEquals("res://ui/only-base.png", web.resolve("res://ui/only-base.png"));
    }

    @Test
    void specificTagBeatsGroupTag() throws IOException {
        VariantResolver android = VariantResolver.forTarget(vfs(), "android-arm64");
        assertEquals("res://ui/icon.png@android", android.resolve("res://ui/icon.png"));
    }

    @Test
    void explicitVariantAddressIsPassedThrough() throws IOException {
        VariantResolver mobile = new VariantResolver(vfs(), List.of("mobile"));
        assertEquals("res://ui/button.png@mobile", mobile.resolve("res://ui/button.png@mobile"));
    }

    @Test
    void overlayMountVariantWinsLikeBaseFile() throws IOException {
        VirtualFileSystem vfs = vfs();
        InMemoryVfsSource mod = new InMemoryVfsSource("mod");
        mod.write("ui/button.png@mobile", bytes("mod-mobile"));
        vfs.mount(VirtualFileSystem.RES, mod);
        assertArrayEquals(bytes("mod-mobile"), new VariantResolver(vfs, List.of("mobile")).read("res://ui/button.png"));
    }

    @Test
    void missingBaseFileStillFails() {
        VariantResolver mobile = new VariantResolver(vfs(), List.of("mobile"));
        assertThrows(NoSuchFileException.class, () -> mobile.read("res://ui/missing.png"));
    }

    @Test
    void invalidTagsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new VariantResolver(vfs(), List.of("a@b")));
        assertThrows(IllegalArgumentException.class, () -> new VariantResolver(vfs(), List.of(" ")));
    }
}
