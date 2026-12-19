package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Projektweiter Symbolindex über alle Dokumente der {@link AnalysisDatabase}. Datei-Indizes werden nur neu gebaut,
 * wenn sich der Text ändert; die Aggregate (Deklarationen je Name, Verweise je Name, Häufigkeiten) werden nach
 * Änderungen einmal neu berechnet und danach bei Abfragen wiederverwendet.
 */
final class ProjectIndex {

    /**
     * Deklaration mit Fundort.
     *
     * @param uri  Dokument-URI
     * @param decl Deklaration
     */
    record DeclSite(String uri, FileTokenIndex.Decl decl) {
    }

    /**
     * Verweis mit Fundort.
     *
     * @param uri Dokument-URI
     * @param ref Verweis
     */
    record RefSite(String uri, FileTokenIndex.Ref ref) {
    }

    private record Aggregate(Map<String, List<DeclSite>> declsByName, List<DeclSite> allDecls,
                             Map<String, List<RefSite>> refsByName, Map<String, Integer> frequency,
                             List<String> uris) {
    }

    private final AnalysisDatabase db;
    private final Map<String, FileTokenIndex> files = new HashMap<>();
    private Aggregate aggregate;

    /**
     * Erzeugt einen Projektindex über einer Analysedatenbank.
     *
     * @param db Analysedatenbank
     */
    ProjectIndex(AnalysisDatabase db) {
        this.db = db;
    }

    /**
     * Liefert den Datei-Index eines Dokuments (neu gebaut, wenn sich der Text geändert hat).
     *
     * @param uri Dokument-URI
     * @return Datei-Index oder {@code null}, wenn das Dokument unbekannt ist
     */
    synchronized FileTokenIndex of(String uri) {
        String text = db.fileText(uri);
        if (text == null) {
            files.remove(uri);
            return null;
        }
        FileTokenIndex idx = files.get(uri);
        if (idx == null || (idx.text() != text && !idx.text().equals(text))) {
            idx = new FileTokenIndex(text);
            files.put(uri, idx);
        }
        return idx;
    }

    /**
     * Übernimmt einen aus der Indexpersistenz wiederhergestellten Datei-Index, sofern sein Text dem der Datenbank
     * entspricht.
     *
     * @param uri   Dokument-URI
     * @param index wiederhergestellter Datei-Index
     */
    synchronized void preload(String uri, FileTokenIndex index) {
        String text = db.fileText(uri);
        if (text != null && text.equals(index.text())) {
            files.put(uri, index);
        }
    }

    /**
     * Liefert alle Deklarationen eines Namens im Projekt.
     *
     * @param name Name
     * @return Fundorte in URI-Reihenfolge
     */
    synchronized List<DeclSite> declarations(String name) {
        return agg().declsByName().getOrDefault(name, Collections.emptyList());
    }

    /**
     * Liefert alle Deklarationen des Projekts.
     *
     * @return Fundorte in URI-Reihenfolge
     */
    synchronized List<DeclSite> allDeclarations() {
        return agg().allDecls();
    }

    /**
     * Liefert alle Verweise eines Namens im Projekt.
     *
     * @param name Name
     * @return Fundorte in URI-Reihenfolge
     */
    synchronized List<RefSite> references(String name) {
        return agg().refsByName().getOrDefault(name, Collections.emptyList());
    }

    /**
     * Liefert die Häufigkeit eines Bezeichners im Projekt.
     *
     * @param name Name
     * @return Anzahl der Vorkommen
     */
    synchronized int frequency(String name) {
        return agg().frequency().getOrDefault(name, 0);
    }

    /**
     * Liefert die im Projekt bekannten Deklarationsarten eines Namens.
     *
     * @param name Name
     * @return Arten (leer, wenn unbekannt)
     */
    synchronized Set<String> declaredKinds(String name) {
        Set<String> kinds = new HashSet<>();
        for (DeclSite s : declarations(name)) {
            kinds.add(s.decl().kind());
        }
        return kinds;
    }

    /**
     * Liefert die URIs aller indizierten Dokumente in sortierter Reihenfolge.
     *
     * @return sortierte URIs
     */
    synchronized List<String> uris() {
        return agg().uris();
    }

    private Aggregate agg() {
        List<String> uris = new ArrayList<>(new TreeSet<>(db.files()));
        boolean dirty = aggregate == null || !uris.equals(aggregate.uris());
        for (String uri : uris) {
            FileTokenIndex before = files.get(uri);
            FileTokenIndex now = of(uri);
            if (before != now) {
                dirty = true;
            }
        }
        if (!dirty) {
            return aggregate;
        }
        Map<String, List<DeclSite>> declsByName = new TreeMap<>();
        List<DeclSite> allDecls = new ArrayList<>();
        Map<String, List<RefSite>> refsByName = new HashMap<>();
        Map<String, Integer> frequency = new HashMap<>();
        for (String uri : uris) {
            FileTokenIndex idx = files.get(uri);
            for (FileTokenIndex.Decl d : idx.decls()) {
                DeclSite s = new DeclSite(uri, d);
                declsByName.computeIfAbsent(d.name(), k -> new ArrayList<>()).add(s);
                allDecls.add(s);
            }
            for (FileTokenIndex.Ref r : idx.refs()) {
                refsByName.computeIfAbsent(r.name(), k -> new ArrayList<>()).add(new RefSite(uri, r));
            }
            idx.identCounts().forEach((k, v) -> frequency.merge(k, v, Integer::sum));
        }
        aggregate = new Aggregate(declsByName, allDecls, refsByName, frequency, uris);
        return aggregate;
    }
}
