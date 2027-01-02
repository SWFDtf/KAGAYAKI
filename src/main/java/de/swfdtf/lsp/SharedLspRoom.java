package de.swfdtf.lsp;

import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Kollaborativer Sitzungsraum über dem RGA-CRDT ({@link SharedEditingSession}) für mehrere an den
 * {@link VJavaLanguageServer} angeschlossene Editoren ({@code #5327}).
 *
 * <p>Jeder Editor meldet sich mit einer eindeutigen Site-Kennung für eine Dokument-URI an ({@value #METHOD_JOIN}) und
 * erhält eine eigene {@link SharedEditingSession}-Replik. Änderungen ({@value #METHOD_EDIT}) und Cursorbewegungen
 * ({@value #METHOD_CURSOR}) werden als CRDT-Operationen ausgetauscht — wahlweise sofort oder verzögert
 * ({@code deferSync: true} mit anschließendem {@value #METHOD_SYNC}), um gleichzeitige Edits ohne Konflikte
 * zusammenzuführen.</p>
 */
public final class SharedLspRoom {

    /** LSP-Methode zum Beitreten einer kollaborativen Sitzung für eine URI. */
    public static final String METHOD_JOIN = "vjava/collab/join";
    /** LSP-Methode für eine CRDT-Einfüge- oder Löschoperation. */
    public static final String METHOD_EDIT = "vjava/collab/edit";
    /** LSP-Methode zum Verschieben des eigenen Cursors. */
    public static final String METHOD_CURSOR = "vjava/collab/cursor";
    /** LSP-Methode zum Austauschen ausstehender Operationen zwischen allen Repliken. */
    public static final String METHOD_SYNC = "vjava/collab/sync";
    /** LSP-Methode zum Abfragen von Text und Cursorpositionen einer Replik. */
    public static final String METHOD_STATE = "vjava/collab/state";

    private static final class Participant {
        private final SharedEditingSession session;
        private Consumer<String> onDocumentChanged;

        Participant(SharedEditingSession session, Consumer<String> onDocumentChanged) {
            this.session = session;
            this.onDocumentChanged = onDocumentChanged;
        }
    }

    private static final class DocumentRoom {
        private final Map<String, Participant> participants = new LinkedHashMap<>();
        private final List<SharedEditingSession.Op> history = new ArrayList<>();
    }

    private final Map<String, DocumentRoom> rooms = new LinkedHashMap<>();

    /** Erzeugt einen leeren kollaborativen Raum. */
    public SharedLspRoom() {
    }

    /**
     * Tritt dem Raum einer Dokument-URI bei und liefert den aktuellen Text samt Cursorpositionen.
     *
     * @param uri               Dokument-URI
     * @param site              eindeutige Kennung des Editors
     * @param initialText       Anfangstext (nur verwendet, wenn der Raum neu ist)
     * @param onDocumentChanged Rückruf bei Textänderungen in dieser Replik (kann {@code null} sein)
     * @return JSON-Zustand ({@code text}, {@code cursors})
     */
    public synchronized JsonObject join(String uri, String site, String initialText,
                                        Consumer<String> onDocumentChanged) {
        Objects.requireNonNull(uri, "uri must not be null");
        Objects.requireNonNull(site, "site must not be null");
        DocumentRoom room = rooms.computeIfAbsent(uri, k -> new DocumentRoom());
        Participant existing = room.participants.get(site);
        if (existing != null) {
            existing.onDocumentChanged = onDocumentChanged;
            return stateJson(room, site);
        }
        SharedEditingSession session = new SharedEditingSession(site);
        if (room.participants.isEmpty()) {
            if (initialText != null && !initialText.isEmpty()) {
                session.insert(0, initialText);
                room.history.addAll(session.drain());
            }
        } else {
            for (SharedEditingSession.Op op : room.history) {
                session.apply(op);
            }
        }
        Participant participant = new Participant(session, onDocumentChanged);
        room.participants.put(site, participant);
        notifyParticipant(participant);
        return stateJson(room, site);
    }

    /**
     * Führt eine lokale Einfüge- oder Löschoperation aus.
     *
     * @param uri       Dokument-URI
     * @param site      Editor-Kennung
     * @param kind      {@code "insert"} oder {@code "delete"}
     * @param index     sichtbare Zeichenposition
     * @param text      einzufügender Text (bei {@code "insert"})
     * @param length    Anzahl zu löschender Zeichen (bei {@code "delete"})
     * @param deferSync {@code true}, um die Zustellung an andere Repliken bis {@link #sync(String)} aufzuschieben
     * @return aktualisierter Zustand dieser Replik
     */
    public synchronized JsonObject edit(String uri, String site, String kind, int index, String text, int length,
                                        boolean deferSync) {
        DocumentRoom room = requireRoom(uri);
        Participant actor = requireParticipant(room, site);
        if ("insert".equals(kind)) {
            actor.session.insert(index, text == null ? "" : text);
        } else if ("delete".equals(kind)) {
            actor.session.delete(index, length);
        } else {
            throw new IllegalArgumentException("Unbekannte Edit-Art: " + kind);
        }
        notifyParticipant(actor);
        if (!deferSync) {
            broadcastFrom(room, site);
        }
        return stateJson(room, site);
    }

    /**
     * Aktualisiert die Cursorposition eines Editors.
     *
     * @param uri       Dokument-URI
     * @param site      Editor-Kennung
     * @param index     sichtbare Cursorposition
     * @param deferSync {@code true}, um die Zustellung bis {@link #sync(String)} aufzuschieben
     * @return aktualisierter Zustand dieser Replik
     */
    public synchronized JsonObject moveCursor(String uri, String site, int index, boolean deferSync) {
        DocumentRoom room = requireRoom(uri);
        Participant actor = requireParticipant(room, site);
        actor.session.moveCursor(index);
        if (!deferSync) {
            broadcastFrom(room, site);
        }
        return stateJson(room, site);
    }

    /**
     * Tauscht alle ausstehenden Operationen zwischen sämtlichen Repliken einer URI aus und aktualisiert alle
     * registrierten Server-Dokumente.
     *
     * @param uri Dokument-URI
     * @return konvergierter Text samt Cursorpositionen
     */
    public synchronized JsonObject sync(String uri) {
        DocumentRoom room = requireRoom(uri);
        List<Map.Entry<String, List<SharedEditingSession.Op>>> batches = new ArrayList<>();
        for (Map.Entry<String, Participant> entry : room.participants.entrySet()) {
            List<SharedEditingSession.Op> drained = entry.getValue().session.drain();
            if (!drained.isEmpty()) {
                batches.add(Map.entry(entry.getKey(), drained));
                room.history.addAll(drained);
            }
        }
        for (Map.Entry<String, List<SharedEditingSession.Op>> batch : batches) {
            String sender = batch.getKey();
            for (Map.Entry<String, Participant> entry : room.participants.entrySet()) {
                if (!entry.getKey().equals(sender)) {
                    for (SharedEditingSession.Op op : batch.getValue()) {
                        entry.getValue().session.apply(op);
                    }
                }
            }
        }
        for (Participant participant : room.participants.values()) {
            notifyParticipant(participant);
        }
        String anySite = room.participants.keySet().iterator().next();
        return stateJson(room, anySite);
    }

    /**
     * Liefert den aktuellen Zustand (Text und Cursorpositionen) einer Replik.
     *
     * @param uri  Dokument-URI
     * @param site Editor-Kennung
     * @return JSON-Zustand
     */
    public synchronized JsonObject state(String uri, String site) {
        DocumentRoom room = requireRoom(uri);
        requireParticipant(room, site);
        return stateJson(room, site);
    }

    private void broadcastFrom(DocumentRoom room, String sender) {
        Participant actor = room.participants.get(sender);
        List<SharedEditingSession.Op> ops = actor.session.drain();
        if (ops.isEmpty()) {
            return;
        }
        room.history.addAll(ops);
        for (Map.Entry<String, Participant> entry : room.participants.entrySet()) {
            if (!entry.getKey().equals(sender)) {
                for (SharedEditingSession.Op op : ops) {
                    entry.getValue().session.apply(op);
                }
                notifyParticipant(entry.getValue());
            }
        }
    }

    private static void notifyParticipant(Participant participant) {
        if (participant.onDocumentChanged != null) {
            participant.onDocumentChanged.accept(participant.session.text());
        }
    }

    private static JsonObject stateJson(DocumentRoom room, String site) {
        SharedEditingSession session = room.participants.get(site).session;
        JsonObject out = new JsonObject();
        out.addProperty("text", session.text());
        JsonObject cursors = new JsonObject();
        for (String peer : room.participants.keySet()) {
            int pos = session.cursorOf(peer);
            if (pos >= 0) {
                cursors.addProperty(peer, pos);
            }
        }
        out.add("cursors", cursors);
        return out;
    }

    private DocumentRoom requireRoom(String uri) {
        DocumentRoom room = rooms.get(uri);
        if (room == null || room.participants.isEmpty()) {
            throw new IllegalArgumentException("Keine kollaborative Sitzung für URI: " + uri);
        }
        return room;
    }

    private static Participant requireParticipant(DocumentRoom room, String site) {
        Participant p = room.participants.get(site);
        if (p == null) {
            throw new IllegalArgumentException("Editor nicht in Sitzung angemeldet: " + site);
        }
        return p;
    }
}
