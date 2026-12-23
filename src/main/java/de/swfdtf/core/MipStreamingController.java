package de.swfdtf.core;

import de.swfdtf.graphics.MipPriorityQueue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Mip-Streaming mit Budget und Distanzpriorisierung ({@code #1708}).
 *
 * <p>Neue Texturen starten nur mit dem Basislevel, dessen größte Kante höchstens 64 Pixel misst. Die Stufen darüber
 * werden pro {@link #step()} innerhalb eines Byte-Budgets nachgeladen, Anforderungen in der Reihenfolge von
 * {@link MipPriorityQueue} (Vordergrund vor Hintergrund, dann Fläche, dann Distanz). Eine einzelne Stufe, die größer
 * als das gesamte Budget ist, wird trotzdem allein geladen, damit das Streaming nicht stecken bleibt.</p>
 *
 * <p>Der Controller arbeitet nur auf CPU-Seite und meldet, welche Stufen hochzuladen sind. Die GL-Umsetzung setzt
 * {@code GL_TEXTURE_BASE_LEVEL} und lädt die Stufe per {@code glTexImage2D}. Nicht thread-sicher.</p>
 */
public final class MipStreamingController {

    /**
     * Eine nachzuladende Stufe.
     *
     * @param texture Kennung der Textur
     * @param level   geladene Mip-Stufe
     * @param bytes   Bytes dieser Stufe
     */
    public record Upload(String texture, int level, long bytes) {
    }

    private static final int BASE_MAX_EDGE = 64;
    private static final int BYTES_PER_TEXEL = 4;

    private static final class Texture {
        final int width;
        final int height;
        final int levels;
        int base;

        Texture(int width, int height, int levels, int base) {
            this.width = width;
            this.height = height;
            this.levels = levels;
            this.base = base;
        }
    }

    private final long budgetPerStep;
    private final Map<String, Texture> textures = new HashMap<>();
    private final MipPriorityQueue queue = new MipPriorityQueue();
    private long residentBytes;

    /**
     * Erzeugt einen Controller.
     *
     * @param budgetPerStep Byte-Budget je {@link #step()}
     * @throws IllegalArgumentException wenn das Budget nicht positiv ist
     */
    public MipStreamingController(long budgetPerStep) {
        if (budgetPerStep <= 0) {
            throw new IllegalArgumentException("budget must be > 0");
        }
        this.budgetPerStep = budgetPerStep;
    }

    /**
     * Registriert eine Textur und lädt nur ihr Basislevel.
     *
     * @param id     Kennung
     * @param width  Breite des vollen Levels in Pixeln
     * @param height Höhe des vollen Levels in Pixeln
     * @throws IllegalArgumentException wenn die Kennung bereits existiert oder eine Größe nicht positiv ist
     */
    public void register(String id, int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("texture size must be > 0");
        }
        if (textures.containsKey(id)) {
            throw new IllegalArgumentException("texture already registered: " + id);
        }
        int levels = 1;
        while ((Math.max(width, height) >> (levels - 1)) > 1) {
            levels++;
        }
        int base = 0;
        while (base < levels - 1 && Math.max(width >> base, height >> base) > BASE_MAX_EDGE) {
            base++;
        }
        textures.put(id, new Texture(width, height, levels, base));
        // Die Kette ab dem Basislevel bleibt im Speicher (sonst wäre die Textur unvollständig).
        for (int level = base; level < levels; level++) {
            residentBytes += levelBytes(width, height, level);
        }
    }

    /**
     * Fordert eine Textur an. Die Zielstufe ergibt sich aus {@link MipPriorityQueue#mipLevelFor}.
     *
     * @param id         Kennung der Textur
     * @param distance   Kameradistanz
     * @param screenArea Bildschirmfläche in Pixeln
     * @param foreground {@code true} für sichtbare Vordergrundobjekte (volle Auflösung)
     * @throws IllegalArgumentException wenn die Textur unbekannt ist oder Werte ungültig sind
     */
    public void request(String id, double distance, double screenArea, boolean foreground) {
        if (!textures.containsKey(id)) {
            throw new IllegalArgumentException("unknown texture: " + id);
        }
        queue.offer(new MipPriorityQueue.Request(id, distance, screenArea, foreground, false));
    }

    /**
     * Lädt innerhalb des Budgets die fehlenden Stufen der angeforderten Texturen in Prioritätsreihenfolge.
     *
     * @return geladene Stufen in Reihenfolge
     */
    public List<Upload> step() {
        List<Upload> uploads = new ArrayList<>();
        long budget = budgetPerStep;
        int pending = queue.size();
        for (int i = 0; i < pending; i++) {
            Optional<MipPriorityQueue.Request> next = queue.poll();
            if (next.isEmpty()) {
                break;
            }
            MipPriorityQueue.Request request = next.get();
            Texture texture = textures.get(request.id());
            int desired = MipPriorityQueue.mipLevelFor(request);
            while (texture.base > desired) {
                int level = texture.base - 1;
                long bytes = levelBytes(texture.width, texture.height, level);
                boolean fitsBudget = bytes <= budget;
                boolean alone = budget == budgetPerStep && uploads.isEmpty();
                if (!fitsBudget && !alone) {
                    break;
                }
                budget -= bytes;
                texture.base = level;
                residentBytes += bytes;
                uploads.add(new Upload(request.id(), level, bytes));
            }
            if (texture.base > desired) {
                queue.offer(request);
            }
            if (budget <= 0) {
                break;
            }
        }
        return uploads;
    }

    /**
     * Liefert die Bytes aller geladenen Stufen.
     *
     * @return residente Bytes
     */
    public long residentBytes() {
        return residentBytes;
    }

    /**
     * Liefert die Bytes aller vollen Mip-Ketten der registrierten Texturen.
     *
     * @return Bytes bei vollständigem Streaming
     */
    public long fullBytes() {
        long total = 0;
        for (Texture texture : textures.values()) {
            for (int level = 0; level < texture.levels; level++) {
                total += levelBytes(texture.width, texture.height, level);
            }
        }
        return total;
    }

    /**
     * Liefert das aktuelle Basislevel einer Textur.
     *
     * @param id Kennung
     * @return Basislevel (0 = volle Auflösung)
     * @throws IllegalArgumentException wenn die Textur unbekannt ist
     */
    public int baseLevel(String id) {
        Texture texture = textures.get(id);
        if (texture == null) {
            throw new IllegalArgumentException("unknown texture: " + id);
        }
        return texture.base;
    }

    /**
     * Liefert die Anzahl Stufen einer Textur.
     *
     * @param id Kennung
     * @return Stufenanzahl
     * @throws IllegalArgumentException wenn die Textur unbekannt ist
     */
    public int levelCount(String id) {
        Texture texture = textures.get(id);
        if (texture == null) {
            throw new IllegalArgumentException("unknown texture: " + id);
        }
        return texture.levels;
    }

    private static long levelBytes(int width, int height, int level) {
        long w = Math.max(1, width >> level);
        long h = Math.max(1, height >> level);
        return w * h * BYTES_PER_TEXEL;
    }
}
