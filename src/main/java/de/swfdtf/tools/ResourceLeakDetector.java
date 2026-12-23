package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Leak-Detektor für native Ressourcen ({@code #1338}): Texturen, OpenAL-Buffer und Listener werden beim Anlegen
 * mit Art, Erzeugungs-Label und Szene erfasst und beim Freigeben abgemeldet. Nach einem Szenenwechsel meldet
 * {@link #leaksAfterSceneChange(String)} alle Handles der geschlossenen Szene, die nie freigegeben wurden.
 *
 * <p>Die Erfassung ist ein expliziter Referenzzähler je Handle und kein GC-basiertes Verfahren; deshalb ist
 * die Meldung deterministisch. Der Detektor ist nicht thread-sicher und gehört dem Studio-/Renderthread.</p>
 */
public final class ResourceLeakDetector {

    /**
     * Ein offenes Ressourcen-Handle.
     *
     * @param id    fortlaufende Kennung
     * @param kind  Art der Ressource (z. B. {@code texture}, {@code al-buffer}, {@code listener})
     * @param label Erzeugungs-Label (Ort der Anlage, z. B. {@code epilog_1})
     * @param scene Szene, in der das Handle angelegt wurde
     */
    public record Handle(long id, String kind, String label, String scene) {
        /** Prüft die Pflichtfelder. */
        public Handle {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(scene, "scene");
        }
    }

    /**
     * Eine Leak-Meldung.
     *
     * @param kind  Art der Ressource
     * @param label Erzeugungs-Label
     * @param scene Szene, deren Wechsel den Leak sichtbar machte
     */
    public record Leak(String kind, String label, String scene) {
    }

    private final Map<Long, Handle> open = new LinkedHashMap<>();
    private long nextId = 1L;

    /** Erzeugt einen Detektor ohne offene Handles. */
    public ResourceLeakDetector() {
    }

    /**
     * Legt ein Handle an und merkt sich seine Erzeugung.
     *
     * @param kind  Art der Ressource
     * @param label Erzeugungs-Label
     * @param scene aktuelle Szene
     * @return das neue Handle, das beim Freigeben zu übergeben ist
     */
    public Handle acquire(String kind, String label, String scene) {
        Handle handle = new Handle(nextId++, kind, label, scene);
        open.put(handle.id(), handle);
        return handle;
    }

    /**
     * Gibt ein Handle frei. Mehrfaches Freigeben ist ein No-Op.
     *
     * @param handle zuvor angelegtes Handle
     */
    public void release(Handle handle) {
        open.remove(Objects.requireNonNull(handle, "handle").id());
    }

    /**
     * Liefert die Zahl der noch offenen Handles.
     *
     * @return offene Handles über alle Szenen
     */
    public int openCount() {
        return open.size();
    }

    /**
     * Meldet alle offenen Handles der Szene, die gerade verlassen wurde. Die Handles bleiben erfasst, damit ein
     * späterer Bericht sie erneut findet, bis sie freigegeben werden.
     *
     * @param closedScene verlassene Szene
     * @return Leaks in Anlagereihenfolge, leer wenn alles freigegeben ist
     */
    public List<Leak> leaksAfterSceneChange(String closedScene) {
        Objects.requireNonNull(closedScene, "closedScene");
        List<Leak> leaks = new ArrayList<>();
        for (Handle handle : open.values()) {
            if (handle.scene().equals(closedScene)) {
                leaks.add(new Leak(handle.kind(), handle.label(), closedScene));
            }
        }
        return List.copyOf(leaks);
    }
}
