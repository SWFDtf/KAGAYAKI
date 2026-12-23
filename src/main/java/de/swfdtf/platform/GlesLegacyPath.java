package de.swfdtf.platform;

import java.util.Locale;
import java.util.Optional;

/**
 * Notfall-Renderpfad für sehr alte Geräte mit OpenGL ES 2.x ({@code #5564}).
 *
 * <p>Der Pfad schaltet Instancing, Uniform-Buffer-Objekte und Effekte ab. Die Auswahl erfolgt aus der
 * Renderer-Versionszeichenkette, so wie {@link ArmBoardProfile} sie auswertet. Ob die Referenzszene auf einem
 * echten GLES-2-Gerät fehlerfrei rendert, ist mit dieser Klasse nicht belegt.</p>
 *
 * @param name          Pfadname: {@code legacy-gles2} oder {@code full}
 * @param instancing    Instanzierte Zeichnung erlaubt
 * @param uniformBuffers Uniform-Buffer-Objekte erlaubt
 * @param effects       Nachbearbeitungseffekte erlaubt
 */
public record GlesLegacyPath(String name, boolean instancing, boolean uniformBuffers, boolean effects) {

    /** Pfad für OpenGL ES 2.x: ohne Instancing, UBOs und Effekte. */
    public static final GlesLegacyPath LEGACY = new GlesLegacyPath("legacy-gles2", false, false, false);

    /** Voller Pfad für alle übrigen Versionen. */
    public static final GlesLegacyPath FULL = new GlesLegacyPath("full", true, true, true);

    /**
     * Wählt den Renderpfad aus der Versionszeichenkette.
     *
     * @param rendererVersion Versionszeichenkette, z. B. {@code OpenGL ES 2.0 Mesa}, oder {@code null}
     * @return {@link #LEGACY} für OpenGL ES 2.x, sonst {@link #FULL}
     */
    public static GlesLegacyPath select(String rendererVersion) {
        return Optional.ofNullable(rendererVersion)
                .map(v -> v.toLowerCase(Locale.ROOT))
                .filter(v -> v.contains("opengl es 2."))
                .map(v -> LEGACY)
                .orElse(FULL);
    }
}
