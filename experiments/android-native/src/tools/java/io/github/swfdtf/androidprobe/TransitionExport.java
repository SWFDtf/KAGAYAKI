package io.github.swfdtf.androidprobe;

import de.swfdtf.graphics.Transition;
import de.swfdtf.graphics.TransitionManager;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Schreibt Ueberblend-Shader und Modusnummern der Desktop-Engine in die Assets, damit sie nicht auseinanderlaufen.
 * Getrennt von {@link Precompile}, weil {@code experiments/ios-native} jenes ohne {@code lwjgl-opengl} nutzt.
 */
public final class TransitionExport {

    private TransitionExport() {
    }

    /**
     * @param args Assets-Verzeichnis
     * @throws IOException                  bei Dateifehlern
     * @throws ReflectiveOperationException wenn sich die Engine-Uebergaenge geaendert haben
     */
    public static void main(String[] args) throws IOException, ReflectiveOperationException {
        Path assets = Path.of(args[0]);
        Field shader = TransitionManager.class.getDeclaredField("COMPOSITE_FRAGMENT_SHADER");
        shader.setAccessible(true);
        Files.writeString(assets.resolve("transition.frag"), ((String) shader.get(null)).replace("#version 330 core",
                "#version 300 es\nprecision highp float;\nprecision highp sampler2D;"));
        Method mode = TransitionManager.class.getDeclaredMethod("mapKindToShaderMode", Transition.Kind.class);
        mode.setAccessible(true);
        List<String> modes = new ArrayList<>();
        for (Transition.Kind kind : Transition.Kind.values()) {
            modes.add(kind.name() + " " + mode.invoke(null, kind));
        }
        Files.write(assets.resolve("transition-modes.txt"), modes);
    }
}
