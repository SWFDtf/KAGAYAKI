package io.github.swfdtf.androidprobe;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Ein Sprite, eine Dialogzeile, Tippen = weiter. */
public final class MainActivity extends Activity {

    private static final String TAG = "Probe";

    private final SpriteRenderer renderer = new SpriteRenderer();
    private GLSurfaceView surface;
    private TextView text;
    private ScriptDriver driver;
    private Path project;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(3);
        surface.setRenderer(renderer);
        text = new TextView(this);
        text.setTextColor(Color.WHITE);
        text.setTextSize(20);
        text.setBackgroundColor(0xC0000000);
        text.setPadding(80, 30, 80, 40);
        FrameLayout root = new FrameLayout(this);
        root.addView(surface);
        root.addView(text, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        root.setOnClickListener(v -> {
            if (driver != null) {
                advance();
            }
        });
        setContentView(root);
        try {
            start();
        } catch (Throwable t) {
            Log.e(TAG, "Start fehlgeschlagen", t);
            text.setText(t.toString());
        }
    }

    private void start() throws IOException {
        System.setProperty("user.home", getFilesDir().getAbsolutePath());
        project = new File(getFilesDir(), "project").toPath();
        for (String name : assetLines("project.txt")) {
            Path target = project.resolve(name);
            Files.createDirectories(target.getParent());
            try (InputStream in = getAssets().open("project/" + name)) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        driver = new ScriptDriver(project, readBlocks());
        show();
        // --ez load true: zuerst den Schnellspielstand laden; --ez save true: nach autoplay speichern.
        if (getIntent().getBooleanExtra("load", false)) {
            driver.session().quickLoad();
            logState("LOADED");
            show();
        }
        int autoplay = getIntent().getIntExtra("autoplay", 0);
        for (int i = 0; i < autoplay && !driver.ended(); i++) {
            advance();
        }
        if (getIntent().getBooleanExtra("save", false)) {
            driver.session().quickSave();
            logState("SAVED");
        }
        Log.i(TAG, "DONE ended=" + driver.ended());
        if (getIntent().getBooleanExtra("probe", false)) {
            List<String> classes = assetLines("classes.txt");
            new Thread(() -> EngineProbe.run(classes, driver), "probe").start();
        }
    }

    private void logState(String tag) {
        for (String entry : driver.state()) {
            Log.i(TAG, tag + " " + entry);
        }
    }

    private void advance() {
        try {
            driver.step();
            show();
        } catch (Throwable t) {
            Log.e(TAG, "Schritt fehlgeschlagen", t);
            text.setText(t.toString());
        }
    }

    private void show() {
        String line = driver.line();
        Log.i(TAG, "LINE " + line.replace('\n', ' '));
        text.setText(line);
        // Sprite des Sprechers; der Erzaehler behaelt das letzte Bild.
        ScriptRuntime.DialoguePrompt dialogue = driver.runtime().getActiveDialogue();
        VJavaAst.CharacterDef speaker = dialogue == null || dialogue.speakerId() == null
                ? null : driver.ast().characters().get(dialogue.speakerId());
        String tag = speaker == null || speaker.imageTag() == null ? null : speaker.imageTag();
        Bitmap bitmap = tag == null ? null
                : BitmapFactory.decodeFile(project.resolve("assets/images/char/" + tag + ".png").toString());
        if (bitmap != null) {
            renderer.setSprite(bitmap);
        }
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
        try (InputStream in = getAssets().open(name)) {
            return new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .lines().collect(Collectors.toList());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        surface.onResume();
    }

    @Override
    protected void onPause() {
        surface.onPause();
        super.onPause();
    }
}
