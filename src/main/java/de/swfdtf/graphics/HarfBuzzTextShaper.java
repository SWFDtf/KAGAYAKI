package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Primäre Shaping-Fassade ({@code #2622}) mit HarfBuzz-kompatiblem Ergebnis ({@link TextShaper.ShapedRun}).
 *
 * <p>Das native Binding {@code org.lwjgl.util.harfbuzz} ist keine Abhängigkeit des Projekts (Leitplanke:
 * keine neuen Abhängigkeiten). Die Fassade prüft daher zur Laufzeit, ob das Binding auf dem Klassenpfad liegt
 * ({@link #isNativeBindingAvailable()}), und delegiert in jedem Fall an einen austauschbaren
 * {@link TextShaper}-Delegaten — standardmäßig die reine Java-Referenz {@link OpenTypeShaper}. Ein natives
 * Backend kann über {@link #HarfBuzzTextShaper(TextShaper)} eingehängt werden, ohne Aufrufer zu ändern.</p>
 */
public final class HarfBuzzTextShaper implements TextShaper {

    /** Klassenname des optionalen LWJGL-HarfBuzz-Bindings. */
    public static final String NATIVE_BINDING_CLASS = "org.lwjgl.util.harfbuzz.HarfBuzz";

    private final TextShaper delegate;

    /**
     * Erzeugt die Fassade mit der reinen Java-Referenz für die gegebene Schrift.
     *
     * @param font geparste Schrift
     */
    public HarfBuzzTextShaper(OpenTypeFontFile font) {
        this(new OpenTypeShaper(font));
    }

    /**
     * Erzeugt die Fassade mit einem expliziten Backend (z. B. einem nativen HarfBuzz-Adapter).
     *
     * @param delegate Shaping-Backend
     */
    public HarfBuzzTextShaper(TextShaper delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    /**
     * Gibt an, ob das native LWJGL-HarfBuzz-Binding auf dem Klassenpfad liegt.
     *
     * @return {@code true}, wenn {@value #NATIVE_BINDING_CLASS} ladbar ist
     */
    public static boolean isNativeBindingAvailable() {
        try {
            Class.forName(NATIVE_BINDING_CLASS, false, HarfBuzzTextShaper.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /**
     * Liefert das aktive Backend.
     *
     * @return Delegat
     */
    public TextShaper delegate() {
        return delegate;
    }

    @Override
    public ShapedRun shape(String text, String script, Direction direction) {
        return delegate.shape(text, script, direction);
    }

    @Override
    public ShapedRun shape(String text, String script, Direction direction, FontFeatureSet features) {
        return delegate.shape(text, script, direction, features);
    }

    @Override
    public String backendName() {
        return delegate.backendName();
    }
}
