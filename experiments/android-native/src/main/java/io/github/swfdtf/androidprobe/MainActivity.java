package io.github.swfdtf.androidprobe;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.hardware.input.InputManager;
import android.opengl.GLSurfaceView;
import android.os.Build;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.window.OnBackInvokedDispatcher;

import de.swfdtf.parser.JavaBlockCompiler;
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
import java.util.function.Consumer;

/** Fenster, Touch und Lebenszyklus; das Spiel laeuft im GL-Thread ({@link DesktopHost}). */
public final class MainActivity extends Activity implements DesktopHost.Window,
        InputManager.InputDeviceListener {

    private static final String RESUME = "resume";

    private GLSurfaceView surface;
    private DesktopHost host;
    private AndroidAudio audio;
    private AlertDialog dialog;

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
        File project = new File(getFilesDir(), "project");
        File saves = new File(project, ScopedSaveStore.SAVES_DIR);
        audio = new AndroidAudio(project);
        try {
            unpack(project, saves);
            // Die Activity ist exportiert: Pruefschalter gelten nur im Debug-Build.
            boolean debug = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
            Intent intent = debug ? getIntent() : new Intent();
            // Nach recreate() oder Prozessende zaehlt nur der gemerkte Stand, nicht noch einmal der Pruefschalter.
            boolean again = state != null;
            host = new DesktopHost(project, saves, readBlocks(), audio, this,
                    again ? 0 : intent.getIntExtra("autoplay", 0), !again && intent.getBooleanExtra("load", false),
                    !again && intent.getBooleanExtra("save", false), again && state.getBoolean(RESUME, false),
                    ViewConfiguration.get(this).getScaledTouchSlop());
            if (intent.getBooleanExtra("probe", false)) {
                List<String> classes = assetLines("classes.txt");
                ScriptDriver driver = new ScriptDriver(project.toPath(), readBlocks(), null);
                new Thread(() -> EngineProbe.run(classes, driver), "probe").start();
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(3);
        // Der Pruefschalter erzwingt beim Pausieren den Kontextverlust.
        surface.setPreserveEGLContextOnPause(!((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && getIntent().getBooleanExtra("losecontext", false)));
        surface.setRenderer(host);
        surface.setOnTouchListener((v, event) -> {
            TouchRouter.Sample sample = TouchRouter.Sample.of(event);
            surface.queueEvent(() -> host.touch(sample));
            return true;
        });
        getSystemService(InputManager.class).registerInputDeviceListener(this, null);
        setContentView(surface);
        hideSystemBars();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int button = AndroidGamepad.button(event.getKeyCode());
        if (button < 0 || !AndroidGamepad.isPad(event.getDevice(), event.getSource())) {
            return super.dispatchKeyEvent(event);
        }
        // Verbraucht, sonst macht Android aus B ein Zurueck.
        if (event.getRepeatCount() == 0) {
            boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
            int id = event.getDeviceId();
            String name = name(event.getDevice());
            surface.queueEvent(() -> host.padKey(button, down, id, name));
        }
        return true;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if ((event.getSource() & InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK
                || event.getActionMasked() != MotionEvent.ACTION_MOVE) {
            return super.dispatchGenericMotionEvent(event);
        }
        float[] axes = AndroidGamepad.axes(event);
        float hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X);
        float hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y);
        int id = event.getDeviceId();
        String name = name(event.getDevice());
        surface.queueEvent(() -> host.padMotion(axes, hatX, hatY, id, name));
        return true;
    }

    private static String name(InputDevice device) {
        return device == null ? "Gamepad" : device.getName();
    }

    @Override
    public void onInputDeviceAdded(int id) {
    }

    @Override
    public void onInputDeviceChanged(int id) {
    }

    @Override
    public void onInputDeviceRemoved(int id) {
        surface.queueEvent(() -> host.padRemoved(id));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean(RESUME, host.resumeSaved());
    }

    private void back() {
        surface.queueEvent(host::back);
    }

    @Override
    @SuppressWarnings("deprecation")
    @SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        back();
    }

    @Override
    protected void onDestroy() {
        getSystemService(InputManager.class).unregisterInputDeviceListener(this);
        audio.stopAll();
        super.onDestroy();
    }

    @Override
    public void quit() {
        runOnUiThread(this::finish);
    }

    @Override
    public void restart() {
        runOnUiThread(this::recreate);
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

    /** Projekt neu entpacken (sonst bleiben entfernte Skripte liegen); die Spielstaende bleiben stehen. */
    private void unpack(File project, File saves) throws IOException {
        File[] old = project.listFiles();
        if (old != null) {
            for (File file : old) {
                if (!file.equals(saves)) {
                    delete(file);
                }
            }
        }
        for (String name : assetLines("project.txt")) {
            File target = new File(project, name);
            Files.createDirectories(target.getParentFile().toPath());
            try (InputStream in = getAssets().open("project/" + name)) {
                Files.copy(in, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.createDirectories(saves.toPath());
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

    /** Aus dem GL-Thread: Tastatur fuer Texteingaben oeffnen. */
    @Override
    public void askText(String title, String value, Consumer<String> result) {
        runOnUiThread(() -> {
            if (dialog != null && dialog.isShowing()) {
                return;
            }
            EditText field = new EditText(this);
            field.setSingleLine();
            field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
            field.setText(value);
            field.selectAll();
            Runnable send = () -> {
                String text = field.getText().toString();
                surface.queueEvent(() -> result.accept(text));
                dialog.dismiss();
            };
            dialog = new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle(title).setView(field)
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
            List<String> own = new ArrayList<>();
            for (int i = data.readInt(); i > 0; i--) {
                own.add(data.readUTF() + "\t" + data.readUTF());
            }
            ScriptDriver.ownClasses(own);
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
        surface.queueEvent(host::resume);
        surface.onResume();
        audio.setBackground(false);
    }

    @Override
    protected void onPause() {
        surface.queueEvent(host::pause);
        surface.onPause();
        audio.setBackground(true);
        super.onPause();
    }
}
