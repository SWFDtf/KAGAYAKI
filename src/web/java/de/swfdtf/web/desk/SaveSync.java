package de.swfdtf.web.desk;

import org.teavm.interop.Async;
import org.teavm.interop.AsyncCallback;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.typedarrays.Int8Array;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Hält den Ordner {@code saves/} in IndexedDB: das Dateisystem des Browsers lebt nur bis zum Neuladen. */
final class SaveSync {

    @JSFunctor
    private interface Done extends JSObject {
        void done(JSObject result);
    }

    private final Path saves;
    // Zuletzt gesicherter Stand je Datei.
    private final Map<String, String> stored = new HashMap<>();

    private SaveSync(Path saves) {
        this.saves = saves;
    }

    static SaveSync restore(Path saves, String database) throws IOException {
        SaveSync sync = new SaveSync(saves);
        saves.toFile().mkdirs();
        int count = open(database);
        for (int i = 0; i < count; i++) {
            Path file = saves.resolve(name(i));
            file.getParent().toFile().mkdirs();
            Files.write(file, content(i).copyToJavaArray());
            sync.stored.put(name(i), sync.stamp(file));
        }
        return sync;
    }

    /** Sichert Geändertes und vergisst Gelöschtes. */
    void sync() {
        try {
            Set<String> present = new HashSet<>();
            List<Path> files;
            try (Stream<Path> walk = Files.walk(saves)) {
                files = walk.filter(Files::isRegularFile).toList();
            }
            for (Path file : files) {
                String name = saves.relativize(file).toString().replace('\\', '/');
                if (name.endsWith(".tmp")) {
                    continue;
                }
                present.add(name);
                String stamp = stamp(file);
                if (!stamp.equals(stored.put(name, stamp))) {
                    put(name, Int8Array.copyFromJavaArray(Files.readAllBytes(file)));
                }
            }
            for (String name : List.copyOf(stored.keySet())) {
                if (!present.contains(name)) {
                    stored.remove(name);
                    remove(name);
                }
            }
        } catch (IOException ex) {
            System.err.println("Spielstand nicht gesichert: " + ex.getMessage());
        }
    }

    private String stamp(Path file) throws IOException {
        return Files.size(file) + ":" + Files.getLastModifiedTime(file).toMillis();
    }

    @Async
    private static native Integer open(String database);

    private static void open(String database, AsyncCallback<Integer> callback) {
        load(database, result -> callback.complete(count()));
    }

    // Ohne IndexedDB (etwa im privaten Fenster) läuft das Spiel, nur ohne bleibende Spielstände.
    @JSBody(params = {"database", "done"}, script = "window.ksave = {db: null, rows: []};"
            + "var fail = function () { done(null); };"
            + "try { var request = indexedDB.open(database, 1); } catch (error) { fail(); return; }"
            + "request.onupgradeneeded = function () { request.result.createObjectStore('files', "
            + "{keyPath: 'name'}); };"
            + "request.onerror = fail;"
            + "request.onsuccess = function () { window.ksave.db = request.result;"
            + "var all = window.ksave.db.transaction('files').objectStore('files').getAll();"
            + "all.onerror = fail;"
            + "all.onsuccess = function () { window.ksave.rows = all.result; done(null); }; };")
    private static native void load(String database, Done done);

    @JSBody(script = "return window.ksave.rows.length;")
    private static native int count();

    @JSBody(params = "index", script = "return window.ksave.rows[index].name;")
    private static native String name(int index);

    @JSBody(params = "index", script = "return window.ksave.rows[index].data;")
    private static native Int8Array content(int index);

    @JSBody(params = {"name", "data"}, script = "if (window.ksave.db) { window.ksave.db.transaction('files', "
            + "'readwrite').objectStore('files').put({name: name, data: data}); }")
    private static native void put(String name, Int8Array data);

    @JSBody(params = "name", script = "if (window.ksave.db) { window.ksave.db.transaction('files', "
            + "'readwrite').objectStore('files').delete(name); }")
    private static native void remove(String name);
}
