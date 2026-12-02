package de.swfdtf.assets;

import de.swfdtf.parser.ScriptRuntime;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Lädt und entlädt Assets gesammelt beim Szenenwechsel anhand eines {@link SceneAssetManifest} ({@code #5642}) und
 * bedient die {@code preload}-Anweisungen der DSL ({@code #5644}).
 *
 * <p>Die Klasse hält je Asset genau einen {@link AssetHandle}. {@link #switchTo(String)} besorgt zuerst alle
 * Assets der neuen Szene (bereits vorgeladene oder gehaltene Assets werden ohne neuen Ladevorgang übernommen) und
 * gibt erst danach die nicht mehr benötigten frei; so bleiben gemeinsam genutzte Assets durchgehend resident.
 * {@link #preloadChapter(String)} und {@link #preloadAsset(String)} stoßen das Laden an und kehren sofort zurück;
 * die Handles werden gehalten, bis eine Szene sie übernimmt oder {@link #dropPreloaded()} sie freigibt.
 * Unbekannte Kapitel werden bei {@code preload} still ignoriert (das Skript-Lint meldet sie), bei
 * {@link #switchTo(String)} aber mit {@link IllegalArgumentException} abgewiesen. Threadsicher.</p>
 *
 * @param <T> Typ der geladenen Ressource
 */
public final class SceneAssetSwitcher<T> implements ScriptRuntime.PreloadHandler {

    /**
     * Ergebnis eines Szenenwechsels.
     *
     * @param loaded neu angeforderte Assets (Ladevorgang gestartet)
     * @param reused übernommene Assets (bereits gehalten oder vorgeladen)
     * @param released freigegebene, nicht mehr benötigte Assets
     */
    public record Switch(int loaded, int reused, int released) {
    }

    private final SceneAssetManifest manifest;
    private final Function<SceneAssetManifest.AssetRef, AssetHandle<T>> acquirer;
    private final Map<SceneAssetManifest.AssetRef, AssetHandle<T>> current = new LinkedHashMap<>();
    private final Map<SceneAssetManifest.AssetRef, AssetHandle<T>> preloaded = new HashMap<>();
    private String scene;

    /**
     * Erzeugt einen Wechsler.
     *
     * @param manifest Szenen-Manifest
     * @param acquirer besorgt einen Handle zu einem Asset (z. B. über {@link AssetCache#acquire} oder
     *         {@link AssetMemoryBudget#acquire}); wird je Asset höchstens einmal gleichzeitig gehalten
     */
    public SceneAssetSwitcher(SceneAssetManifest manifest,
                              Function<SceneAssetManifest.AssetRef, AssetHandle<T>> acquirer) {
        this.manifest = Objects.requireNonNull(manifest, "manifest");
        this.acquirer = Objects.requireNonNull(acquirer, "acquirer");
    }

    /**
     * Wechselt zu einer Szene.
     *
     * @param newScene Szenenname (Label)
     * @return Bilanz des Wechsels
     * @throws IllegalArgumentException bei unbekannter Szene
     */
    public synchronized Switch switchTo(String newScene) {
        Set<SceneAssetManifest.AssetRef> needed = manifest.assetsOf(newScene);
        Map<SceneAssetManifest.AssetRef, AssetHandle<T>> next = new LinkedHashMap<>();
        int loaded = 0;
        int reused = 0;
        for (SceneAssetManifest.AssetRef ref : needed) {
            AssetHandle<T> handle = current.remove(ref);
            if (handle == null) {
                handle = preloaded.remove(ref);
            }
            if (handle == null) {
                handle = acquirer.apply(ref);
                loaded++;
            } else {
                reused++;
            }
            next.put(ref, handle);
        }
        int released = current.size();
        current.values().forEach(AssetHandle::release);
        current.clear();
        current.putAll(next);
        scene = newScene;
        return new Switch(loaded, reused, released);
    }

    @Override
    public synchronized void preloadChapter(String chapter) {
        if (!manifest.contains(chapter)) {
            return;
        }
        for (SceneAssetManifest.AssetRef ref : manifest.assetsOf(chapter)) {
            preload(ref);
        }
    }

    @Override
    public synchronized void preloadAsset(String assetPath) {
        SceneAssetManifest.AssetRef found = null;
        for (String name : manifest.scenes()) {
            for (SceneAssetManifest.AssetRef ref : manifest.assetsOf(name)) {
                if (ref.path().equals(assetPath)) {
                    found = ref;
                }
            }
        }
        preload(found != null ? found : guessKind(assetPath));
    }

    private static SceneAssetManifest.AssetRef guessKind(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        boolean audio = lower.endsWith(".ogg") || lower.endsWith(".wav") || lower.endsWith(".flac")
                || lower.endsWith(".mp3") || lower.endsWith(".opus") || lower.startsWith("audio/");
        return new SceneAssetManifest.AssetRef(path, audio ? SceneAssetManifest.Kind.AUDIO
                : SceneAssetManifest.Kind.TEXTURE);
    }

    private void preload(SceneAssetManifest.AssetRef ref) {
        if (current.containsKey(ref) || preloaded.containsKey(ref)) {
            return;
        }
        preloaded.put(ref, acquirer.apply(ref));
    }

    /** Gibt alle vorgeladenen, noch nicht von einer Szene übernommenen Assets frei. */
    public synchronized void dropPreloaded() {
        preloaded.values().forEach(AssetHandle::release);
        preloaded.clear();
    }

    /**
     * Aktuelle Szene.
     *
     * @return Szenenname oder {@code null} vor dem ersten Wechsel
     */
    public synchronized String currentScene() {
        return scene;
    }

    /**
     * Gehaltene Assets der aktuellen Szene.
     *
     * @return Anzahl
     */
    public synchronized int heldCount() {
        return current.size();
    }

    /**
     * Noch nicht übernommene vorgeladene Assets.
     *
     * @return Anzahl
     */
    public synchronized int preloadedCount() {
        return preloaded.size();
    }

    /**
     * Prüft, ob alle gehaltenen und vorgeladenen Handles fertig geladen sind.
     *
     * @return {@code true}, wenn kein Ladevorgang mehr läuft
     */
    public synchronized boolean allReady() {
        return current.values().stream().allMatch(AssetHandle::isReady)
                && preloaded.values().stream().allMatch(AssetHandle::isReady);
    }
}
