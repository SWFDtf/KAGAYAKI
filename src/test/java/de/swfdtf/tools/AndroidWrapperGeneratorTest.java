package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dry-Run des Android-Wrappers ({@code #2883}) ohne Android-SDK: Dateien, Werte und Icon-Maße werden geprüft. */
class AndroidWrapperGeneratorTest {

    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";

    private static Path webBuild(Path dir) throws IOException {
        Path web = dir.resolve("web");
        Files.createDirectories(web.resolve("js"));
        Files.writeString(web.resolve("index.html"), "<html></html>", StandardCharsets.UTF_8);
        Files.writeString(web.resolve("game.wasm"), "\0asm", StandardCharsets.UTF_8);
        Files.writeString(web.resolve("js/app.js"), "console.log(1);", StandardCharsets.UTF_8);
        return web;
    }

    private static Path project(Path dir, String folder, String title) throws IOException {
        Path project = Files.createDirectories(dir.resolve(folder));
        ProjectDescriptor.save(project, ProjectDescriptor.createDefault(title));
        return project;
    }

    private static Document xml(Path file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(file.toFile());
    }

    @Test
    void writesDefaultWrapperWithIdFromFolderName(@TempDir Path dir) throws Exception {
        Path project = project(dir, "super-game", "Super Game");
        Path out = dir.resolve("out");

        AndroidWrapperGenerator.Result result = AndroidWrapperGenerator.generate(project, webBuild(dir), out);

        assertEquals("io.github.swfdtf.supergame", result.applicationId());
        assertTrue(Files.readString(out.resolve("settings.gradle.kts")).contains("rootProject.name = \"supergame\""));
        String gradle = Files.readString(out.resolve("app/build.gradle.kts"));
        assertTrue(gradle.contains("minSdk = 29"), gradle);
        assertTrue(gradle.contains("namespace = \"io.github.swfdtf.supergame\""), gradle);
        assertTrue(gradle.contains("versionName = \"1.0.0\""), gradle);
        assertTrue(gradle.contains("versionCode = 10000"), gradle);

        Document manifest = xml(out.resolve("app/src/main/AndroidManifest.xml"));
        Element activity = (Element) manifest.getElementsByTagName("activity").item(0);
        assertEquals(".MainActivity", activity.getAttributeNS(ANDROID_NS, "name"));
        assertEquals("landscape", activity.getAttributeNS(ANDROID_NS, "screenOrientation"));
        assertEquals("@string/app_name",
                ((Element) manifest.getElementsByTagName("application").item(0)).getAttributeNS(ANDROID_NS, "label"));

        Document strings = xml(out.resolve("app/src/main/res/values/strings.xml"));
        assertEquals("Super Game", strings.getElementsByTagName("string").item(0).getTextContent());

        String activitySource = Files.readString(
                out.resolve("app/src/main/java/io/github/swfdtf/supergame/MainActivity.java"));
        assertTrue(activitySource.startsWith("package io.github.swfdtf.supergame;"));
        assertTrue(activitySource.contains("ORIGIN_HOST = \"appassets.androidplatform.net\""));
        assertTrue(activitySource.contains("ORIGIN_HOST + \"/index.html\""));
        assertTrue(activitySource.contains("return \"application/wasm\";"));
        assertTrue(activitySource.contains("setMediaPlaybackRequiresUserGesture(false)"));
        assertTrue(activitySource.contains("OnBackInvokedDispatcher.PRIORITY_DEFAULT"));
        assertFalse(activitySource.contains("__"), "Platzhalter nicht ersetzt");
        assertTrue(activitySource.contains("SAVES_DIR = \"saves\""));
        assertTrue(activitySource.contains("onRenderProcessGone"));
        assertTrue(activitySource.contains("window.kagayakiTrim"));
        assertTrue(activitySource.contains("LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS"));
        Element application = (Element) manifest.getElementsByTagName("application").item(0);
        assertEquals("true", application.getAttributeNS(ANDROID_NS, "allowBackup"));
        assertEquals("@xml/backup_rules", application.getAttributeNS(ANDROID_NS, "fullBackupContent"));
        xml(out.resolve("app/src/main/res/xml/backup_rules.xml"));
        xml(out.resolve("app/src/main/res/xml/data_extraction_rules.xml"));

        assertTrue(Files.isRegularFile(out.resolve("app/src/main/assets/index.html")));
        assertTrue(Files.isRegularFile(out.resolve("app/src/main/assets/game.wasm")));
        assertTrue(Files.isRegularFile(out.resolve("app/src/main/assets/js/app.js")));
    }

    @Test
    void generatesMipmapIconsInStandardSizes(@TempDir Path dir) throws Exception {
        Path project = project(dir, "icons", "Icons");
        Path out = dir.resolve("out");

        AndroidWrapperGenerator.generate(project, webBuild(dir), out);

        int[] sizes = {48, 72, 96, 144, 192};
        String[] dpis = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        for (int i = 0; i < dpis.length; i++) {
            PngImageCodec.Image icon = PngImageCodec.decode(Files.readAllBytes(
                    out.resolve("app/src/main/res/mipmap-" + dpis[i] + "/ic_launcher.png")));
            assertEquals(sizes[i], icon.width(), dpis[i]);
            assertEquals(sizes[i], icon.height(), dpis[i]);
        }
    }

    @Test
    void tomlOverridesBaseAndPlatformSections(@TempDir Path dir) throws Exception {
        Path project = project(dir, "anything", "Ignored Title");
        Files.writeString(project.resolve("kagayaki.toml"), """
                [android]
                application_id = "de.example.game"
                name = "Tom's A&B <$x>"
                version = "1.5.0"

                [platform.android]
                version = "2.3.4"
                orientation = "portrait"
                """, StandardCharsets.UTF_8);
        Path out = dir.resolve("out");

        AndroidWrapperGenerator.Result result = AndroidWrapperGenerator.generate(project, webBuild(dir), out);

        assertEquals("de.example.game", result.applicationId());
        String gradle = Files.readString(out.resolve("app/build.gradle.kts"));
        assertTrue(gradle.contains("versionName = \"2.3.4\""), gradle);
        assertTrue(gradle.contains("versionCode = 20304"), gradle);
        Document strings = xml(out.resolve("app/src/main/res/values/strings.xml"));
        // Android-Escape für Apostroph; der XML-Parser liefert den Rohtext, aapt wertet \' zu ' aus.
        assertEquals("Tom\\'s A&B <$x>", strings.getElementsByTagName("string").item(0).getTextContent());
        Document manifest = xml(out.resolve("app/src/main/AndroidManifest.xml"));
        assertEquals("portrait", ((Element) manifest.getElementsByTagName("activity").item(0))
                .getAttributeNS(ANDROID_NS, "screenOrientation"));
        assertTrue(Files.isRegularFile(out.resolve("app/src/main/java/de/example/game/MainActivity.java")));
    }

    @Test
    void rejectsInvalidConfiguration(@TempDir Path dir) throws Exception {
        Path project = project(dir, "bad", "Bad");
        Path web = webBuild(dir);
        Files.writeString(project.resolve("kagayaki.toml"),
                "[android]\norientation = \"sideways\"\n", StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class,
                () -> AndroidWrapperGenerator.generate(project, web, dir.resolve("out")));

        Files.writeString(project.resolve("kagayaki.toml"),
                "[android]\napplication_id = \"nodots\"\n", StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class,
                () -> AndroidWrapperGenerator.generate(project, web, dir.resolve("out")));
    }

    @Test
    void failsWithoutIndexHtml(@TempDir Path dir) throws Exception {
        Path project = project(dir, "noweb", "No Web");
        Path empty = Files.createDirectories(dir.resolve("empty"));
        assertThrows(IOException.class,
                () -> AndroidWrapperGenerator.generate(project, empty, dir.resolve("out")));
    }

    @Test
    void rejectsAssetNamesAaptWouldDrop(@TempDir Path dir) throws Exception {
        Path project = project(dir, "dotted", "Dotted");
        Path web = webBuild(dir);
        Files.createDirectories(web.resolve("_private"));
        Files.writeString(web.resolve("_private/secret.js"), "x", StandardCharsets.UTF_8);
        assertThrows(IOException.class,
                () -> AndroidWrapperGenerator.generate(project, web, dir.resolve("out")));
    }

    @Test
    void regenerationRemovesStaleAssets(@TempDir Path dir) throws Exception {
        Path project = project(dir, "stale", "Stale");
        Path web = webBuild(dir);
        Path out = dir.resolve("out");
        Files.writeString(web.resolve("old.js"), "x", StandardCharsets.UTF_8);
        AndroidWrapperGenerator.generate(project, web, out);
        assertTrue(Files.exists(out.resolve("app/src/main/assets/old.js")));

        Files.delete(web.resolve("old.js"));
        AndroidWrapperGenerator.generate(project, web, out);
        assertFalse(Files.exists(out.resolve("app/src/main/assets/old.js")));
    }

    @Test
    void defaultIdSanitizesFolderName() {
        assertEquals("io.github.swfdtf.meinspiel2",
                AndroidWrapperGenerator.defaultApplicationId(Path.of("/x/Mein Spiel-2")));
        assertEquals("io.github.swfdtf.p2d", AndroidWrapperGenerator.defaultApplicationId(Path.of("/x/2d")));
        assertEquals("io.github.swfdtf.app", AndroidWrapperGenerator.defaultApplicationId(Path.of("/x/-")));
    }

    @Test
    void escapesAndroidStringSpecials() {
        assertEquals("\\@Name", AndroidWrapperGenerator.androidString("@Name"));
        assertEquals("a\\'b\\\"c\\\\d", AndroidWrapperGenerator.androidString("a'b\"c\\d"));
    }

    @Test
    void versionCodeFromVersionText() {
        assertEquals(10203, AndroidWrapperGenerator.versionCode("1.2.3"));
        assertEquals(20000, AndroidWrapperGenerator.versionCode("2"));
        assertThrows(IllegalArgumentException.class, () -> AndroidWrapperGenerator.versionCode("0.0.0"));
    }
}
