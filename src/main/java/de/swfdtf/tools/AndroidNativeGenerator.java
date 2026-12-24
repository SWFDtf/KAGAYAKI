package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.platform.AndroidBackupRules;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Schreibt die projektabhängigen Teile der nativen Android-App (Gradle-Task {@code buildAndroidNative}): Manifest,
 * Name, Icons, Sicherungsregeln und {@code app.properties} (App-ID, Version). Die App selbst liegt in
 * {@code experiments/android-native}.
 *
 * <p>Die Einstellungen kommen wie bei der WebView-Hülle ({@link AndroidWrapperGenerator}) aus {@code kagayaki.toml}
 * ({@code [android]}, {@code [platform.android]}) und {@code project.vjava.json}.</p>
 */
public final class AndroidNativeGenerator {

    private AndroidNativeGenerator() {
    }

    /**
     * Kommandozeilenaufruf für den Gradle-Task.
     *
     * @param args {@code <projectDir> <outputDir>}
     * @throws IOException wenn die Erzeugung fehlschlägt
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            throw new IllegalArgumentException("Aufruf: <projectDir> <outputDir>");
        }
        String id = generate(Path.of(args[0]), Path.of(args[1]));
        System.out.println("Native Android-App " + id + " vorbereitet: " + args[1]);
    }

    /**
     * Schreibt {@code AndroidManifest.xml}, {@code res/} und {@code app.properties}; {@code res/} wird vorher geleert.
     *
     * @param projectDir vJava-Projekt mit {@code project.vjava.json}
     * @param outputDir  Zielverzeichnis
     * @return die App-ID
     * @throws IOException              wenn Dateien fehlen oder nicht geschrieben werden können
     * @throws IllegalArgumentException bei ungültigen Werten in der Konfiguration
     */
    static String generate(Path projectDir, Path outputDir) throws IOException {
        if (!Files.isRegularFile(projectDir.resolve("project.vjava.json"))) {
            throw new IOException("Kein vJava-Projekt (project.vjava.json fehlt): " + projectDir);
        }
        ProjectDescriptor descriptor = ProjectDescriptor.load(projectDir);
        Path tomlFile = projectDir.resolve("kagayaki.toml");
        String toml = Files.isRegularFile(tomlFile) ? Files.readString(tomlFile, StandardCharsets.UTF_8) : "";

        String applicationId = AndroidWrapperGenerator.config(toml, "application_id",
                AndroidWrapperGenerator.defaultApplicationId(projectDir));
        String name = AndroidWrapperGenerator.config(toml, "name", descriptor.getTitle());
        String version = AndroidWrapperGenerator.config(toml, "version", descriptor.getVersion());
        String orientation = AndroidWrapperGenerator.config(toml, "orientation", "landscape");
        AndroidWrapperGenerator.validate(applicationId, name, version, orientation);

        Path res = outputDir.resolve("res");
        AndroidWrapperGenerator.deleteTree(res);
        AndroidWrapperGenerator.write(outputDir.resolve("app.properties"), "applicationId=" + applicationId
                + "\nversionName=" + version + "\nversionCode=" + AndroidWrapperGenerator.versionCode(version) + "\n");
        AndroidWrapperGenerator.write(outputDir.resolve("AndroidManifest.xml"), manifest(orientation));
        AndroidWrapperGenerator.write(res.resolve("values/strings.xml"), AndroidWrapperGenerator.strings(name));
        // Die native App speichert neben dem entpackten Projekt, nicht wie die WebView-Hülle unter files/saves.
        AndroidWrapperGenerator.write(res.resolve("xml/backup_rules.xml"),
                inProject(AndroidBackupRules.fullBackupContentXml()));
        AndroidWrapperGenerator.write(res.resolve("xml/data_extraction_rules.xml"),
                inProject(AndroidBackupRules.dataExtractionRulesXml()));
        AndroidWrapperGenerator.writeIcons(descriptor, projectDir, res);
        return applicationId;
    }

    private static String inProject(String backupRules) {
        return backupRules.replace("path=\"", "path=\"project/");
    }

    private static String manifest(String orientation) {
        return """
                <?xml version="1.0" encoding="utf-8"?>
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <uses-feature android:glEsVersion="0x00030000" android:required="true" />
                    <application
                        android:allowBackup="true"
                        android:largeHeap="true"
                        android:fullBackupContent="@xml/backup_rules"
                        android:dataExtractionRules="@xml/data_extraction_rules"
                        android:icon="@mipmap/ic_launcher"
                        android:label="@string/app_name">
                        <activity
                            android:name=".MainActivity"
                            android:configChanges="keyboard|keyboardHidden|navigation|orientation|screenLayout\
                |screenSize|smallestScreenSize|uiMode|density"
                            android:exported="true"
                            android:screenOrientation="__ORIENTATION__"
                            android:theme="@android:style/Theme.Black.NoTitleBar.Fullscreen">
                            <intent-filter>
                                <action android:name="android.intent.action.MAIN" />
                                <category android:name="android.intent.category.LAUNCHER" />
                            </intent-filter>
                        </activity>
                    </application>
                </manifest>
                """.replace("__ORIENTATION__", "portrait".equals(orientation) ? "sensorPortrait" : "sensorLandscape");
    }
}
