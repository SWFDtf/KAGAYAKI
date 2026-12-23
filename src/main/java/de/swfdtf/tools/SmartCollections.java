package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;

/** Gespeicherte Suchabfragen als virtuelle Ordner, die bei Index-Änderungen nachgeführt werden ({@code #1278}). */
public final class SmartCollections {

    /**
     * Abfrage; {@code null} bzw. {@code 0}/{@code false} bedeutet keine Einschränkung.
     *
     * @param name       Ordnername
     * @param mediaType  Medienart
     * @param tag        verlangtes Tag
     * @param untagged   nur Assets ohne Tags
     * @param minBytes   Mindestgröße (exklusiv)
     * @param pathPrefix Pfadanfang
     * @param usedBy     nur Assets, die dieser Verwender referenziert (z. B. {@code kapitel1.vjava})
     */
    public record Query(String name, AssetMetadataInspector.MediaType mediaType, String tag, boolean untagged,
            long minBytes, String pathPrefix, String usedBy) {
        boolean matches(AssetCatalogIndex.AssetRecord a) {
            return (mediaType == null || a.mediaType() == mediaType)
                    && (tag == null || a.tags().contains(tag))
                    && (!untagged || a.tags().isEmpty())
                    && (minBytes <= 0 || a.size() > minBytes)
                    && (pathPrefix == null || a.path().startsWith(pathPrefix))
                    && (usedBy == null || a.references().stream().anyMatch(r -> r.contains(usedBy)));
        }
    }

    private final Map<String, Query> queries = new LinkedHashMap<>();
    private final Map<String, SortedSet<String>> members = new LinkedHashMap<>();
    private final Map<String, AssetCatalogIndex.AssetRecord> assets = new LinkedHashMap<>();

    /** Leere Sammlung. */
    public SmartCollections() {
    }

    /**
     * Legt eine Sammlung an oder ersetzt sie.
     *
     * @param query Abfrage
     */
    public void define(Query query) {
        queries.put(query.name(), query);
        SortedSet<String> set = new TreeSet<>();
        assets.values().stream().filter(query::matches).forEach(a -> set.add(a.path()));
        members.put(query.name(), set);
    }

    /**
     * Führt geänderte oder neue Assets nach.
     *
     * @param changed Datensätze aus dem Index
     */
    public void update(Collection<AssetCatalogIndex.AssetRecord> changed) {
        for (AssetCatalogIndex.AssetRecord a : changed) {
            assets.put(a.path(), a);
            queries.values().forEach(q -> {
                if (q.matches(a)) {
                    members.get(q.name()).add(a.path());
                } else {
                    members.get(q.name()).remove(a.path());
                }
            });
        }
    }

    /**
     * Entfernt gelöschte oder umbenannte Assets.
     *
     * @param path alter Pfad
     */
    public void remove(String path) {
        assets.remove(path);
        members.values().forEach(set -> set.remove(path));
    }

    /**
     * Inhalt eines virtuellen Ordners.
     *
     * @param name Ordnername
     * @return sortierte Pfade
     */
    public List<String> members(String name) {
        return List.copyOf(members.getOrDefault(name, new TreeSet<>()));
    }

    /**
     * Speichert die Abfragen als JSON.
     *
     * @param file Ziel
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path file) throws IOException {
        Files.writeString(file, new Gson().toJson(new ArrayList<>(queries.values())));
    }

    /**
     * Lädt gespeicherte Abfragen.
     *
     * @param file Quelle
     * @throws IOException bei Lesefehlern
     */
    public void load(Path file) throws IOException {
        List<Query> loaded = new Gson().fromJson(Files.readString(file),
                new TypeToken<List<Query>>() { }.getType());
        loaded.forEach(this::define);
    }
}
