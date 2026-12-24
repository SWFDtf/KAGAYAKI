package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Erzeugt ein Android-Wrapper-Projekt ({@code #2883}): eine Vollbild-WebView-Hülle um den Web-Build, ohne externe
 * Bibliotheken (nur {@code android.*}). Die Ausgabe ist ein Gradle-Projekt mit Modul {@code app/}, dessen
 * Debug-APK {@link AdbDeployTask} erwartet. Der APK-Build selbst findet hier nicht statt.
 *
 * <p>Einstellungen aus {@code kagayaki.toml}, Abschnitt {@code [android]} und überschrieben durch
 * {@code [platform.android]}: {@code application_id}, {@code name}, {@code version}, {@code orientation}
 * ({@code landscape} oder {@code portrait}, Standard {@code landscape}). Fehlende Werte kommen aus
 * {@code project.vjava.json}; die App-ID fällt auf {@code io.github.swfdtf.<projekt>} zurück. Der
 * {@code versionCode} entsteht aus {@code version} als {@code major*10000 + minor*100 + patch}.</p>
 */
public final class AndroidWrapperGenerator {

    /** Mindest-API der WebView-Hülle. */
    public static final int MIN_SDK = 29;

    /** Ziel-API 36 (Android 16): die Zurück-Taste läuft dort über {@code OnBackInvokedCallback}, siehe Activity. */
    public static final int TARGET_SDK = 36;

    /**
     * Android-Gradle-Plugin-Version. Ungeprüft: der APK-Build ist ein späterer Schritt.
     */
    public static final String AGP_VERSION = "9.5.3";

    /** Startdatei des Web-Builds; die Activity lädt sie beim Start. */
    public static final String START_FILE = "index.html";

    /** Unterstützte Ausrichtungen. */
    private static final List<String> ORIENTATIONS = List.of("landscape", "portrait");

    /** Änderungen, die die Activity nicht neu erzeugen, damit ein laufendes Spiel erhalten bleibt. */
    private static final String CONFIG_CHANGES = "keyboard|keyboardHidden|navigation|orientation|screenLayout"
            + "|screenSize|smallestScreenSize|uiMode|density";

    private static final String[] DPI_NAMES = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
    private static final int[] DPI_SIZES = {48, 72, 96, 144, 192};
    private static final String ORIGIN_HOST = "appassets.androidplatform.net";
    private static final Pattern APP_ID = Pattern.compile("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+");
    private static final Pattern VERSION = Pattern.compile("[0-9A-Za-z._-]+");
    private static final Pattern NUMBER = Pattern.compile("\\d+");
    private static final Pattern HEX = Pattern.compile("#[0-9a-fA-F]{6}");

    private AndroidWrapperGenerator() {
    }

    /**
     * Kommandozeilenaufruf für den Gradle-Task {@code buildAndroid}.
     *
     * @param args {@code <projectDir> <webBuildDir> <outputDir>}
     * @throws IOException wenn die Erzeugung fehlschlägt
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            throw new IllegalArgumentException("Aufruf: <projectDir> <webBuildDir> <outputDir>");
        }
        Result result = generate(Path.of(args[0]), Path.of(args[1]), Path.of(args[2]));
        System.out.println("Android-Projekt für " + result.applicationId() + " geschrieben: " + args[2]);
    }

    /**
     * Ergebnis einer Erzeugung.
     *
     * @param applicationId Paket- und Namespace-Name
     * @param files         alle geschriebenen Dateien
     */
    public record Result(String applicationId, List<Path> files) {
    }

    /**
     * Schreibt das Wrapper-Projekt. Vorhandene Assets in {@code outputDir/app/src/main/assets} werden vorher gelöscht,
     * alles andere wird überschrieben.
     *
     * @param projectDir  vJava-Projekt mit {@code project.vjava.json} und optional {@code kagayaki.toml}
     * @param webBuildDir Web-Build, dessen Inhalt nach {@code assets/} kommt; muss {@code index.html} enthalten
     * @param outputDir   Zielverzeichnis des Gradle-Projekts
     * @return Ergebnis mit App-ID und Dateiliste
     * @throws IOException              wenn Dateien fehlen oder nicht geschrieben werden können
     * @throws IllegalArgumentException bei ungültigen Werten in der Konfiguration
     */
    public static Result generate(Path projectDir, Path webBuildDir, Path outputDir) throws IOException {
        if (!Files.isRegularFile(webBuildDir.resolve(START_FILE))) {
            throw new IOException("Web-Build ohne " + START_FILE + ": " + webBuildDir);
        }
        ProjectDescriptor descriptor = ProjectDescriptor.load(projectDir);
        Path tomlFile = projectDir.resolve("kagayaki.toml");
        String toml = Files.isRegularFile(tomlFile) ? Files.readString(tomlFile, StandardCharsets.UTF_8) : "";

        String applicationId = config(toml, "application_id", defaultApplicationId(projectDir));
        String name = config(toml, "name", descriptor.getTitle());
        String version = config(toml, "version", descriptor.getVersion());
        String orientation = config(toml, "orientation", "landscape");
        validate(applicationId, name, version, orientation);
        int versionCode = versionCode(version);

        Path app = outputDir.resolve("app");
        Path main = app.resolve("src/main");
        Path assets = main.resolve("assets");
        deleteTree(assets);
        List<Path> files = new ArrayList<>();
        files.add(write(outputDir.resolve("settings.gradle.kts"), settingsGradle(applicationId)));
        files.add(write(app.resolve("build.gradle.kts"), appGradle(applicationId, version, versionCode)));
        files.add(write(main.resolve("AndroidManifest.xml"), manifest(orientation)));
        files.add(write(main.resolve("res/values/strings.xml"), strings(name)));
        Path activityDir = main.resolve("java").resolve(applicationId.replace('.', '/'));
        files.add(write(activityDir.resolve("MainActivity.java"), activity(applicationId)));
        files.addAll(copyAssets(webBuildDir, assets));
        files.addAll(writeIcons(descriptor, projectDir, main.resolve("res")));
        return new Result(applicationId, List.copyOf(files));
    }

    /**
     * Liefert den Standardpaketnamen {@code io.github.swfdtf.<projekt>}; der Projektordnername wird auf
     * Kleinbuchstaben und Ziffern reduziert.
     *
     * @param projectDir Projektordner
     * @return Paketname
     */
    static String defaultApplicationId(Path projectDir) {
        Path fileName = projectDir.toAbsolutePath().normalize().getFileName();
        String raw = fileName == null ? "" : fileName.toString().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if (raw.isEmpty()) {
            raw = "app";
        } else if (Character.isDigit(raw.charAt(0))) {
            raw = "p" + raw;
        }
        return "io.github.swfdtf." + raw;
    }

    /**
     * Berechnet den {@code versionCode} aus {@code major.minor.patch}; fehlende Teile zählen als 0.
     *
     * @param version Versionstext
     * @return ganzzahliger Versionscode
     * @throws IllegalArgumentException wenn das Ergebnis nicht in einen {@code int} passt
     */
    static int versionCode(String version) {
        long[] parts = new long[3];
        Matcher matcher = NUMBER.matcher(version);
        for (int i = 0; i < parts.length && matcher.find(); i++) {
            parts[i] = Long.parseLong(matcher.group());
        }
        long code = parts[0] * 10000L + parts[1] * 100L + parts[2];
        if (code < 1 || code > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Version ergibt keinen gültigen versionCode: " + version);
        }
        return (int) code;
    }

    private static String config(String toml, String key, String fallback) {
        return AdbDeployTask.setting(toml, "platform.android", key,
                AdbDeployTask.setting(toml, "android", key, fallback));
    }

    private static void validate(String applicationId, String name, String version, String orientation) {
        if (!APP_ID.matcher(applicationId).matches()) {
            throw new IllegalArgumentException("Ungültige application_id: " + applicationId);
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name der App ist leer");
        }
        if (version == null || !VERSION.matcher(version).matches()) {
            throw new IllegalArgumentException("Ungültige Version: " + version);
        }
        if (!ORIENTATIONS.contains(orientation)) {
            throw new IllegalArgumentException("Ausrichtung muss landscape oder portrait sein: " + orientation);
        }
    }

    private static String settingsGradle(String applicationId) {
        String rootName = applicationId.substring(applicationId.lastIndexOf('.') + 1);
        return """
                pluginManagement {
                    repositories {
                        google()
                        mavenCentral()
                        gradlePluginPortal()
                    }
                }

                dependencyResolutionManagement {
                    repositories {
                        google()
                        mavenCentral()
                    }
                }

                rootProject.name = "__ROOT_NAME__"
                include(":app")
                """.replace("__ROOT_NAME__", rootName);
    }

    private static String appGradle(String applicationId, String version, int versionCode) {
        return """
                plugins {
                    id("com.android.application") version "__AGP__"
                }

                android {
                    namespace = "__APP_ID__"
                    compileSdk = __TARGET__

                    defaultConfig {
                        applicationId = "__APP_ID__"
                        minSdk = __MIN__
                        targetSdk = __TARGET__
                        versionCode = __CODE__
                        versionName = "__VERSION__"
                    }
                }
                """.replace("__AGP__", AGP_VERSION)
                .replace("__APP_ID__", applicationId)
                .replace("__TARGET__", Integer.toString(TARGET_SDK))
                .replace("__MIN__", Integer.toString(MIN_SDK))
                .replace("__CODE__", Integer.toString(versionCode))
                .replace("__VERSION__", version);
    }

    private static String manifest(String orientation) {
        return """
                <?xml version="1.0" encoding="utf-8"?>
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <application
                        android:allowBackup="false"
                        android:hardwareAccelerated="true"
                        android:icon="@mipmap/ic_launcher"
                        android:label="@string/app_name">
                        <activity
                            android:name=".MainActivity"
                            android:configChanges="__CONFIG_CHANGES__"
                            android:exported="true"
                            android:screenOrientation="__ORIENTATION__"
                            android:theme="@android:style/Theme.DeviceDefault.NoActionBar.Fullscreen">
                            <intent-filter>
                                <action android:name="android.intent.action.MAIN" />
                                <category android:name="android.intent.category.LAUNCHER" />
                            </intent-filter>
                        </activity>
                    </application>
                </manifest>
                """.replace("__ORIENTATION__", orientation)
                .replace("__CONFIG_CHANGES__", CONFIG_CHANGES);
    }

    private static String strings(String name) {
        return """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <string name="app_name">__NAME__</string>
                </resources>
                """.replace("__NAME__", androidString(name));
    }

    /** Maskiert Text für {@code strings.xml} (Backslash, Quotes, führendes {@code @} oder {@code ?}, XML). */
    static String androidString(String text) {
        String escaped = text.replace("\\", "\\\\").replace("'", "\\'").replace("\"", "\\\"")
                .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return escaped.startsWith("@") || escaped.startsWith("?") ? "\\" + escaped : escaped;
    }

    private static String activity(String applicationId) {
        return """
                package __APP_ID__;

                import android.annotation.SuppressLint;
                import android.app.Activity;
                import android.net.Uri;
                import android.os.Build;
                import android.os.Bundle;
                import android.view.View;
                import android.webkit.WebResourceRequest;
                import android.webkit.WebResourceResponse;
                import android.webkit.WebSettings;
                import android.webkit.WebView;
                import android.webkit.WebViewClient;
                import android.window.OnBackInvokedDispatcher;

                import java.io.IOException;
                import java.io.InputStream;
                import java.util.Collections;
                import java.util.Locale;

                /** Vollbild-WebView für den Web-Build aus den Assets; erzeugt vom AndroidWrapperGenerator. */
                public final class MainActivity extends Activity {

                    private static final String ORIGIN_HOST = "__ORIGIN_HOST__";
                    private static final String START_URL = "https://" + ORIGIN_HOST + "/__START__";

                    private WebView webView;

                    @Override
                    @SuppressLint("SetJavaScriptEnabled")
                    protected void onCreate(Bundle savedInstanceState) {
                        super.onCreate(savedInstanceState);
                        webView = new WebView(this);
                        WebSettings settings = webView.getSettings();
                        settings.setJavaScriptEnabled(true);
                        settings.setDomStorageEnabled(true);
                        settings.setMediaPlaybackRequiresUserGesture(false);
                        settings.setAllowFileAccess(false);
                        settings.setAllowContentAccess(false);
                        webView.setWebViewClient(new AssetClient());
                        setContentView(webView);
                        webView.loadUrl(START_URL);
                        registerBackCallback();
                    }

                    @Override
                    public void onWindowFocusChanged(boolean hasFocus) {
                        super.onWindowFocusChanged(hasFocus);
                        if (hasFocus) {
                            hideSystemBars();
                        }
                    }

                    /** Vor API 33 bzw. ohne registrierten Callback: klassischer Pfad. */
                    @Override
                    public void onBackPressed() {
                        handleBack();
                    }

                    /** Ab API 33 (Pflicht bei targetSdk 36): Zurück läuft über den System-Callback. */
                    @SuppressLint("NewApi")
                    private void registerBackCallback() {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
                        }
                    }

                    private void handleBack() {
                        // Erst schließt das Spiel offene Overlays (window.kagayakiBack), sonst geht die App in den Hintergrund.
                        webView.evaluateJavascript("!!(window.kagayakiBack && window.kagayakiBack())", handled -> {
                            if (!"true".equals(handled)) {
                                moveTaskToBack(true);
                            }
                        });
                    }

                    @SuppressWarnings("deprecation")
                    private void hideSystemBars() {
                        getWindow().getDecorView().setSystemUiVisibility(
                                View.SYSTEM_UI_FLAG_FULLSCREEN
                                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                    }

                    /** Liefert Assets nur für den eigenen https-Ursprung; alles andere bekommt 404. */
                    private final class AssetClient extends WebViewClient {
                        @Override
                        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                            Uri uri = request.getUrl();
                            if (!"https".equals(uri.getScheme()) || !ORIGIN_HOST.equals(uri.getHost())) {
                                return notFound();
                            }
                            String path = uri.getPath() == null ? "" : uri.getPath();
                            String asset = path.isEmpty() || "/".equals(path) ? "__START__" : path.substring(1);
                            if (asset.contains("..") || asset.startsWith("/")) {
                                return notFound();
                            }
                            try {
                                InputStream in = getAssets().open(asset);
                                String mime = mimeType(asset);
                                String encoding = mime.startsWith("text/") || "application/json".equals(mime)
                                        ? "UTF-8" : null;
                                return new WebResourceResponse(mime, encoding, 200, "OK",
                                        Collections.<String, String>emptyMap(), in);
                            } catch (IOException ex) {
                                return notFound();
                            }
                        }
                    }

                    private static WebResourceResponse notFound() {
                        return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found",
                                Collections.<String, String>emptyMap(), new java.io.ByteArrayInputStream(new byte[0]));
                    }

                    /** MIME-Typ nach Dateiendung; {@code .wasm} muss exakt {@code application/wasm} sein. */
                    static String mimeType(String path) {
                        int dot = path.lastIndexOf('.');
                        String ext = dot < 0 ? "" : path.substring(dot + 1).toLowerCase(Locale.ROOT);
                        switch (ext) {
                            case "html":
                            case "htm":
                                return "text/html";
                            case "js":
                            case "mjs":
                                return "text/javascript";
                            case "css":
                                return "text/css";
                            case "json":
                                return "application/json";
                            case "wasm":
                                return "application/wasm";
                            case "png":
                                return "image/png";
                            case "jpg":
                            case "jpeg":
                                return "image/jpeg";
                            case "gif":
                                return "image/gif";
                            case "svg":
                                return "image/svg+xml";
                            case "ogg":
                                return "audio/ogg";
                            case "wav":
                                return "audio/wav";
                            case "mp3":
                                return "audio/mpeg";
                            case "woff":
                                return "font/woff";
                            case "woff2":
                                return "font/woff2";
                            case "ttf":
                                return "font/ttf";
                            case "webmanifest":
                                return "application/manifest+json";
                            default:
                                return "application/octet-stream";
                        }
                    }
                }
                """.replace("__APP_ID__", applicationId)
                .replace("__ORIGIN_HOST__", ORIGIN_HOST)
                .replace("__START__", START_FILE);
    }

    private static List<Path> copyAssets(Path webBuildDir, Path assets) throws IOException {
        List<Path> copied = new ArrayList<>();
        List<Path> sources;
        try (Stream<Path> walk = Files.walk(webBuildDir)) {
            sources = walk.filter(Files::isRegularFile).sorted().toList();
        }
        for (Path source : sources) {
            Path relative = webBuildDir.relativize(source);
            for (Path part : relative) {
                String name = part.toString();
                if (name.startsWith(".") || name.startsWith("_")) {
                    throw new IOException("aapt verwirft Assets mit Namen wie " + name + ": " + source);
                }
            }
            Path target = assets.resolve(relative.toString());
            Files.createDirectories(target.getParent());
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            copied.add(target);
        }
        return copied;
    }

    private static List<Path> writeIcons(ProjectDescriptor descriptor, Path projectDir, Path resDir)
            throws IOException {
        String accent = descriptor.getAccentColorHex();
        String color = accent != null && HEX.matcher(accent).matches() ? accent : WebManifestGenerator.DEFAULT_COLOR;
        String iconPath = descriptor.getIconPath();
        PngImageCodec.Image source = iconPath == null || iconPath.isBlank()
                ? WebManifestGenerator.solid(Integer.parseInt(color.substring(1), 16))
                : PngImageCodec.decode(Files.readAllBytes(projectDir.resolve(iconPath)));
        List<Path> written = new ArrayList<>();
        for (int i = 0; i < DPI_NAMES.length; i++) {
            byte[] png = PngImageCodec.encode(WebManifestGenerator.scaleToSquare(source, DPI_SIZES[i]));
            written.add(write(resDir.resolve("mipmap-" + DPI_NAMES[i]).resolve("ic_launcher.png"), png));
        }
        return written;
    }

    private static Path write(Path file, String text) throws IOException {
        return write(file, text.getBytes(StandardCharsets.UTF_8));
    }

    private static Path write(Path file, byte[] bytes) throws IOException {
        Files.createDirectories(file.getParent());
        Files.write(file, bytes);
        return file;
    }

    private static void deleteTree(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
