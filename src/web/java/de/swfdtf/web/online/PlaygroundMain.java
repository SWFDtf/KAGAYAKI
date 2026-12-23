package de.swfdtf.web.online;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import java.nio.file.Path;

/** WebAssembly-Einstieg: stellt {@link PlaygroundCore} den Seiten als JavaScript-Funktionen bereit. */
public final class PlaygroundMain {

    @JSFunctor
    private interface Text extends JSObject {
        String apply(String source);
    }

    private PlaygroundMain() {
    }

    /**
     * Registriert {@code window.kagayaki.lint} und {@code window.kagayaki.run}.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        publish(source -> PlaygroundCore.lint(Path.of("/playground"), source), PlaygroundCore::run);
    }

    @JSBody(params = {"lint", "run"}, script = "window.kagayaki = { lint: lint, run: run };"
            + "window.dispatchEvent(new Event('kagayaki-ready'));")
    private static native void publish(Text lint, Text run);
}
