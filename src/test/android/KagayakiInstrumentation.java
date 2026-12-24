package de.swfdtf.mobiletest;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.DisplayCutout;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.WebView;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Instrumentierungstest der generierten WebView-Huelle, ohne androidx. Aufruf ueber run-instrumentation.sh;
 * {@code -e phase lifecycle|shell|save|restored}.
 */
public final class KagayakiInstrumentation extends Instrumentation {

    private static final String SPECIAL = "Zeile \u201eGr\u00fc\u00dfe\u201c \u2013 'x' <&> \uD83C\uDF4E \u96ea";

    private Bundle arguments;
    private Activity activity;
    private final StringBuilder report = new StringBuilder();

    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        arguments = bundle;
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        int code = Activity.RESULT_CANCELED;
        try {
            launch();
            String phase = arguments.getString("phase", "lifecycle");
            if ("lifecycle".equals(phase)) {
                lifecycle();
            } else if ("shell".equals(phase)) {
                shell();
            } else if ("save".equals(phase)) {
                save();
            } else {
                restored();
            }
            report.append("OK ").append(phase);
            code = Activity.RESULT_OK;
        } catch (Throwable ex) {
            report.append("FAIL ").append(android.util.Log.getStackTraceString(ex));
        }
        result.putString(REPORT_KEY_STREAMRESULT, "\n" + report + "\n");
        finish(code, result);
    }

    // 50 App-Wechsel; jeder fuenfte zusaetzlich mit erzwungenem GL-Kontextverlust.
    private void lifecycle() throws Exception {
        String before = text();
        int losses = 0;
        long slowest = 0;
        for (int i = 1; i <= 50; i++) {
            shellCommand("input keyevent KEYCODE_HOME");
            await(() -> !activity.hasWindowFocus(), "Hintergrund " + i);
            SystemClock.sleep(200);
            Activity previous = activity;
            shellCommand("am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n "
                    + previous.getPackageName() + "/" + previous.getClass().getName());
            await(previous::hasWindowFocus, "Vordergrund " + i);
            check(!previous.isDestroyed(), "Activity neu erzeugt bei " + i);
            if (i % 5 == 0) {
                js("window.kgLose = document.getElementById('stage').getContext('webgl2')"
                        + ".getExtension('WEBGL_lose_context'); kgLose.loseContext(); 1");
                SystemClock.sleep(150);
                check("true".equals(js("document.getElementById('stage').getContext('webgl2').isContextLost()")),
                        "Kontextverlust nicht ausgeloest");
                js("kgLose.restoreContext(); 1");
                losses++;
            }
            SystemClock.sleep(400);
            check(before.equals(text()), "Spielstand der Seite verloren bei " + i + ": " + text());
            long started = SystemClock.uptimeMillis();
            await(this::stageVisible, "Buehne schwarz bei " + i + ", lost=" + js(
                    "document.getElementById('stage').getContext('webgl2').isContextLost()"));
            slowest = Math.max(slowest, SystemClock.uptimeMillis() - started);
        }
        report.append("50 Wechsel, ").append(losses).append(" Kontextverluste, Seite unveraendert, Buehne sichtbar (max. "
                + slowest + " ms Wartezeit)\n");
    }

    // Vollbild/Cutout, Bildrate, Speicherwarnung, Zwischenablage.
    private void shell() throws Exception {
        SystemClock.sleep(1500);
        WebView web = web();
        int[] size = new int[2];
        onUi(() -> {
            android.graphics.Point point = new android.graphics.Point();
            activity.getWindowManager().getDefaultDisplay().getRealSize(point);
            size[0] = point.x - web.getWidth();
            size[1] = point.y - web.getHeight();
        });
        check(size[0] == 0 && size[1] == 0, "WebView kleiner als der Bildschirm um " + size[0] + "x" + size[1]);
        check(!barsVisible(), "Systemleisten sichtbar");
        DisplayCutout[] cutout = new DisplayCutout[1];
        onUi(() -> cutout[0] = web.getRootWindowInsets().getDisplayCutout());
        check(cutout[0] != null && !cutout[0].getBoundingRects().isEmpty(), "kein Cutout: Overlay aktivieren");
        report.append("Cutout ").append(cutout[0].getBoundingRects()).append(", Raender CSS ")
                .append(js("['top','right','bottom','left'].map(s => getComputedStyle(document.documentElement)"
                        + ".getPropertyValue('--kg-' + s)).join()")).append('\n');
        checkText(cutout[0], "Dialog");

        int width = web.getWidth();
        shellCommand("input swipe " + width / 2 + " 0 " + width / 2 + " 400 200");
        SystemClock.sleep(4000);
        check(!barsVisible(), "Systemleisten nach Wischgeste nicht wieder ausgeblendet");
        report.append("Vollbild ").append(width).append('x').append(web.getHeight()).append(", Leisten aus\n");

        float[] rate = new float[1];
        onUi(() -> rate[0] = activity.getWindow().getAttributes().preferredRefreshRate);
        check(rate[0] > 0, "keine Bildratenvorgabe");
        report.append("preferredRefreshRate=").append(rate[0]).append(" (Display: ")
                .append(js("KagayakiHost.refreshRates()")).append(")\n");

        shellCommand("am send-trim-memory " + activity.getPackageName() + " RUNNING_CRITICAL");
        await(() -> js("document.body.dataset.trim || ''").startsWith("CRITICAL"), "Speicherwarnung");
        report.append("Trim (Stufe, Cache-Bytes vorher, nachher): ").append(js("document.body.dataset.trim"))
                .append('\n');

        ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        onUi(() -> clipboard.setPrimaryClip(ClipData.newPlainText("studio", SPECIAL)));
        js("const f = document.body.appendChild(document.createElement('input')); f.id = 'kgPaste';"
                + "f.style.cssText = 'position:fixed;left:40%;top:10px'; f.focus(); 1");
        onUi(web::requestFocus);
        sendKeyDownUpSync(KeyEvent.KEYCODE_PASTE);
        await(() -> SPECIAL.equals(js("document.getElementById('kgPaste').value")), "Einfuegen ins Feld: "
                + js("document.getElementById('kgPaste').value"));
        check(SPECIAL.equals(js("KagayakiHost.paste()")), "Host.paste");
        js("KagayakiHost.copy('zur\u00fcck \uD83C\uDF4F'); 1");
        await(() -> {
            String[] value = new String[1];
            onUi(() -> value[0] = String.valueOf(clipboard.getPrimaryClip().getItemAt(0).getText()));
            return "zur\u00fcck \uD83C\uDF4F".equals(value[0]);
        }, "Host.copy");
        report.append("Zwischenablage: Einfuegen und Kopieren mit Sonderzeichen ok\n");
    }

    private void save() throws Exception {
        for (int i = 0; i < 3; i++) {
            js("if (document.body.dataset.status === 'WAITING_DIALOGUE') document.querySelector('#app button')"
                    + ".click(); 1");
            SystemClock.sleep(600);
        }
        String shown = text();
        js("[...document.querySelectorAll('nav button')].find(b => b.textContent === 'Speichern').click(); 1");
        File file = saveFile();
        await(file::isFile, "Spielstanddatei");
        Files.write(expected().toPath(), shown.getBytes(StandardCharsets.UTF_8));
        // Kopie des erwarteten Texts muss die Neuinstallation ueber dasselbe Backup ueberstehen.
        Files.write(new File(file.getParentFile(), "expected.sav").toPath(), shown.getBytes(StandardCharsets.UTF_8));
        report.append("gespeichert: ").append(shown).append('\n');
    }

    private void restored() throws Exception {
        File file = saveFile();
        check(file.isFile(), "Spielstand nach Neuinstallation fehlt: " + file);
        String shown = new String(Files.readAllBytes(new File(file.getParentFile(), "expected.sav").toPath()),
                StandardCharsets.UTF_8);
        check(!shown.equals(text()), "Ausgangstext gleicht dem gespeicherten, Laden waere nicht pruefbar");
        js("[...document.querySelectorAll('nav button')].find(b => b.textContent === 'Laden').click(); 1");
        await(() -> shown.equals(text()), "Laden: " + text());
        report.append("nach Neuinstallation geladen: ").append(shown).append('\n');
    }

    private File saveFile() {
        return new File(getTargetContext().getFilesDir(), "saves/quick.sav");
    }

    private File expected() {
        return new File(getTargetContext().getCacheDir(), "expected.txt");
    }

    private void launch() throws Exception {
        Intent intent = getTargetContext().getPackageManager()
                .getLaunchIntentForPackage(getTargetContext().getPackageName());
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity = startActivitySync(intent);
        await(() -> !js("document.body && document.body.dataset.status || ''").isEmpty(), "Spielstart");
        SystemClock.sleep(1500);
    }

    private WebView web() {
        ViewGroup content = activity.findViewById(android.R.id.content);
        return (WebView) content.getChildAt(0);
    }

    private String text() throws Exception {
        return js("document.querySelector('#app').textContent");
    }

    private String js(String source) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        String[] value = new String[1];
        runOnMainSync(() -> web().evaluateJavascript("Promise, (() => eval(" + quote(source) + "))()", result -> {
            value[0] = result;
            latch.countDown();
        }));
        check(latch.await(10, TimeUnit.SECONDS), "JavaScript ohne Antwort: " + source);
        String raw = value[0];
        if (raw != null && raw.startsWith("\"")) {
            return new org.json.JSONArray("[" + raw + "]").getString(0);
        }
        return raw == null ? "" : raw;
    }

    private static String quote(String source) {
        return org.json.JSONObject.quote(source);
    }

    // Die Buehne ist ein dunkler Farbverlauf; reines Schwarz heisst: nichts gezeichnet.
    private boolean stageVisible() {
        Bitmap shot = getUiAutomation().takeScreenshot();
        int visible = 0;
        for (int x = 1; x < 10; x++) {
            int color = shot.getPixel(shot.getWidth() * x / 10, shot.getHeight() / 4);
            if (Color.blue(color) > 10) {
                visible++;
            }
        }
        shot.recycle();
        return visible >= 7;
    }

    private void checkText(DisplayCutout cutout, String when) throws Exception {
        float density = activity.getResources().getDisplayMetrics().density;
        String rects = js("[...document.querySelectorAll('#app button, #app p, #app div, nav button')].map(e => {"
                + "const range = document.createRange(); range.selectNodeContents(e);"
                + "const r = range.getBoundingClientRect(); return [r.left, r.top, r.right, r.bottom].join(); })"
                + ".join(';')");
        for (String entry : rects.split(";")) {
            String[] v = entry.split(",");
            Rect text = new Rect((int) (Float.parseFloat(v[0]) * density), (int) (Float.parseFloat(v[1]) * density),
                    (int) (Float.parseFloat(v[2]) * density), (int) (Float.parseFloat(v[3]) * density));
            for (Rect hole : cutout.getBoundingRects()) {
                check(!Rect.intersects(text, hole), when + ": Text " + text + " unter Cutout " + hole);
            }
        }
        report.append(rects.split(";").length).append(" Textrechtecke ausserhalb der Aussparung\n");
    }

    private boolean barsVisible() {
        boolean[] visible = new boolean[1];
        onUi(() -> visible[0] = web().getRootWindowInsets().isVisible(WindowInsets.Type.systemBars()));
        return visible[0];
    }

    private void onUi(Runnable action) {
        runOnMainSync(action);
    }

    private void shellCommand(String command) throws IOException {
        ParcelFileDescriptor out = getUiAutomation().executeShellCommand(command);
        try (InputStream in = new FileInputStream(out.getFileDescriptor())) {
            while (in.read() >= 0) {
                continue;
            }
        } finally {
            out.close();
        }
    }

    private interface Condition {
        boolean met() throws Exception;
    }

    private static void await(Condition condition, String what) throws Exception {
        long end = SystemClock.uptimeMillis() + 20000;
        while (!condition.met()) {
            check(SystemClock.uptimeMillis() < end, "Zeitlimit: " + what);
            SystemClock.sleep(100);
        }
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }
}
