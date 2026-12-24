package io.github.swfdtf.androidprobe;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Rect;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.text.InputFilter;
import android.util.Log;
import android.view.DisplayCutout;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.window.OnBackInvokedDispatcher;

import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.state.SaveManager;
import de.swfdtf.platform.ScopedSaveStore;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Fenster, Touch und Lebenszyklus; Spiel und Darstellung liegen im GL-Thread ({@link GameRenderer}). */
public final class MainActivity extends Activity {

    private static final String TAG = "Probe";

    private GLSurfaceView surface;
    private GameRenderer renderer;
    private File project;
    private AndroidAudio audio;
    private AlertDialog dialog;
    private ScriptDriver lastDriver;

    @Override
    @SuppressLint("ClickableViewAccessibility")
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams window = getWindow().getAttributes();
        window.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        getWindow().setAttributes(window);

        System.setProperty("user.home", getFilesDir().getAbsolutePath());
        project = new File(getFilesDir(), "project");
        audio = new AndroidAudio(project);
        renderer = new GameRenderer(this::load, project, this::asset, this::askText);
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(3);
        surface.setRenderer(renderer);
        surface.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            float x = event.getX();
            float y = event.getY();
            surface.queueEvent(() -> renderer.touch(action, x, y));
            return true;
        });
        surface.setOnApplyWindowInsetsListener((v, insets) -> {
            Rect safe = safeInsets(insets);
            surface.queueEvent(() -> renderer.setInsets(safe));
            return insets;
        });
        setContentView(surface);
        hideSystemBars();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
    }

    private void back() {
        surface.queueEvent(renderer::toggleMenu);
    }

    @Override
    @SuppressWarnings("deprecation")
    @SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        back();
    }

    @Override
    protected void onDestroy() {
        audio.stopAll();
        super.onDestroy();
    }

    @SuppressWarnings("deprecation")
    private static Rect safeInsets(WindowInsets insets) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            android.graphics.Insets safe = insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            return new Rect(safe.left, safe.top, safe.right, safe.bottom);
        }
        // Android 10: die Leisten sind ausgeblendet, es bleibt der Ausschnitt.
        DisplayCutout cutout = insets.getDisplayCutout();
        return cutout == null ? new Rect()
                : new Rect(cutout.getSafeInsetLeft(), cutout.getSafeInsetTop(), cutout.getSafeInsetRight(),
                        cutout.getSafeInsetBottom());
    }

    @SuppressWarnings("deprecation")
    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getDecorView().getWindowInsetsController();
            if (controller != null) {
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                controller.hide(WindowInsets.Type.systemBars());
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemBars();
        }
    }

    private String asset(String name) {
        try {
            return String.join("\n", assetLines(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Laeuft im GL-Thread: Assets entpacken und das Spiel starten. */
    private Game load() {
        try {
            // Ganz neu entpacken: sonst liest die Engine nach einem Update entfernte Skripte weiter mit.
            delete(project);
            for (String name : assetLines("project.txt")) {
                File target = new File(project, name);
                Files.createDirectories(target.getParentFile().toPath());
                try (InputStream in = getAssets().open("project/" + name)) {
                    Files.copy(in, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            // Die Activity ist exportiert: Pruefschalter gelten nur im Debug-Build.
            boolean debug = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
            Intent intent = debug ? getIntent() : new Intent();
            if (intent.getBooleanExtra("testszene", false)) {
                return new TestGame();
            }
            PauseMenu.Run first = newRun();
            ScriptGame game = first.game();
            ScriptDriver driver = lastDriver;
            // --ez load true: zuerst den Schnellspielstand laden; --ez save true: nach autoplay speichern.
            if (intent.getBooleanExtra("load", false)) {
                first.saves().load(SaveManager.QUICK_SAVE_SLOT);
                game.cancelFade();
                logState("LOADED", driver);
            }
            game.autoplay(intent.getIntExtra("autoplay", 0));
            if (intent.getBooleanExtra("save", false)) {
                first.saves().save(SaveManager.QUICK_SAVE_SLOT);
                logState("SAVED", driver);
            }
            Log.i(TAG, "DONE ended=" + driver.ended());
            if (intent.getBooleanExtra("probe", false)) {
                List<String> classes = assetLines("classes.txt");
                new Thread(() -> EngineProbe.run(classes, driver), "probe").start();
            }
            return new PauseMenu(first, () -> {
                try {
                    return newRun();
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }, audio, () -> runOnUiThread(this::finish));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private PauseMenu.Run newRun() throws IOException {
        audio.stopAll();
        Fades fades = new Fades(assetLines("transition-modes.txt"));
        Path saves = new File(getFilesDir(), ScopedSaveStore.SAVES_DIR).toPath();
        ScriptDriver driver = new ScriptDriver(project.toPath(), readBlocks(), audio, saves, fades::start);
        lastDriver = driver;
        return new PauseMenu.Run(new ScriptGame(driver, fades), new Saves(driver, audio, saves));
    }

    private static void delete(File file) throws IOException {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                delete(child);
            }
        }
        Files.deleteIfExists(file.toPath());
    }

    private static void logState(String tag, ScriptDriver driver) {
        for (String entry : driver.state()) {
            Log.i(TAG, tag + " " + entry);
        }
    }

    /** Aus dem GL-Thread: Tastatur fuer {@code input} oeffnen. */
    private void askText(Game.Input input) {
        runOnUiThread(() -> {
            if (dialog != null && dialog.isShowing()) {
                return;
            }
            EditText field = new EditText(this);
            field.setSingleLine();
            field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            field.setText(input.value());
            if (input.maxLength() > 0) {
                field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(input.maxLength())});
            }
            field.selectAll();
            Runnable send = () -> {
                String text = field.getText().toString();
                surface.queueEvent(() -> renderer.submit(text));
                dialog.dismiss();
            };
            dialog = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle(input.prompt()).setView(field)
                    .setPositiveButton(android.R.string.ok, (d, which) -> send.run())
                    .setNegativeButton(android.R.string.cancel, null)
                    .create();
            field.setOnEditorActionListener((v, action, event) -> {
                send.run();
                return true;
            });
            dialog.setOnDismissListener(d -> hideSystemBars());
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
            dialog.show();
            field.requestFocus();
        });
    }

    private JavaBlockCompiler.CompiledBytecodePackage readBlocks() throws IOException {
        try (DataInputStream data = new DataInputStream(getAssets().open("blocks.bin"))) {
            boolean userTypes = data.readBoolean();
            // Die Klassen liegen bereits im Dex: der Elternlader findet sie, die Bytes bleiben leer.
            Map<String, byte[]> classes = new LinkedHashMap<>();
            for (int i = data.readInt(); i > 0; i--) {
                classes.put(data.readUTF(), new byte[0]);
            }
            Map<String, String> snippets = new LinkedHashMap<>();
            for (int i = data.readInt(); i > 0; i--) {
                snippets.put(data.readUTF(), data.readUTF());
            }
            Set<String> empty = new LinkedHashSet<>();
            for (int i = data.readInt(); i > 0; i--) {
                empty.add(data.readUTF());
            }
            return new JavaBlockCompiler.CompiledBytecodePackage(userTypes, classes, snippets, empty);
        }
    }

    private List<String> assetLines(String name) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getAssets().open(name), StandardCharsets.UTF_8))) {
            List<String> lines = new ArrayList<>();
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                lines.add(line);
            }
            return lines;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        surface.queueEvent(renderer::resumeClock);
        surface.onResume();
        audio.setBackground(false);
    }

    @Override
    protected void onPause() {
        surface.onPause();
        audio.setBackground(true);
        super.onPause();
    }
}
