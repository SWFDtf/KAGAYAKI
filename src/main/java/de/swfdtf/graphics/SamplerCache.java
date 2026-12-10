package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Bindless-Sampler-Deduplizierung ({@code #4647}): Sampler-Beschreibungen werden normalisiert und gehasht; gleiche
 * Beschreibungen teilen sich ein Sampler-Objekt. Die Zahl lebender Objekte ist durch
 * {@code min(}{@link #MAX_SAMPLERS}{@code , maxSamplerAllocationCount)} begrenzt; ist das Limit erreicht, wird der
 * ähnlichste vorhandene Sampler wiederverwendet statt einen neuen anzulegen.
 *
 * <p>Der Cache ist threadsicher. Die {@linkplain #acquire Indizes} sind stabil und eignen sich direkt als Index in den
 * Sampler-Array des {@link BindlessDescriptorHeap}.</p>
 */
public final class SamplerCache implements AutoCloseable {

    /** Harte Obergrenze lebender Sampler (Vulkan garantiert mindestens 4000 für {@code maxSamplerAllocationCount}). */
    public static final int MAX_SAMPLERS = 4000;

    /** Größte unterstützte Anisotropie. */
    public static final float MAX_ANISOTROPY = 16f;

    /** Filtermodus. */
    public enum Filter {
        /** Nächster Nachbar. */
        NEAREST,
        /** Lineare Interpolation. */
        LINEAR
    }

    /** Mipmap-Modus. */
    public enum MipmapMode {
        /** Nächste Mip-Stufe. */
        NEAREST,
        /** Trilineare Mischung. */
        LINEAR
    }

    /** Adressmodus je Achse. */
    public enum AddressMode {
        /** Wiederholen. */
        REPEAT,
        /** Gespiegelt wiederholen. */
        MIRRORED_REPEAT,
        /** Randpixel klemmen. */
        CLAMP_TO_EDGE,
        /** Randfarbe verwenden. */
        CLAMP_TO_BORDER
    }

    /** Vergleichsoperation für Shadow-Sampler. */
    public enum CompareOp {
        /** Kein Vergleich (normaler Sampler). */
        NONE,
        /** Nie. */
        NEVER,
        /** Kleiner. */
        LESS,
        /** Gleich. */
        EQUAL,
        /** Kleiner oder gleich. */
        LESS_OR_EQUAL,
        /** Größer. */
        GREATER,
        /** Ungleich. */
        NOT_EQUAL,
        /** Größer oder gleich. */
        GREATER_OR_EQUAL,
        /** Immer. */
        ALWAYS
    }

    /**
     * Sampler-Beschreibung (Filter, Adressmodus, Anisotropie, Compare-Op).
     *
     * @param minFilter Minification-Filter
     * @param magFilter Magnification-Filter
     * @param mipmapMode Mipmap-Modus
     * @param addressU Adressmodus U
     * @param addressV Adressmodus V
     * @param addressW Adressmodus W
     * @param maxAnisotropy angeforderte Anisotropie (wird beim Normalisieren auf eine Zweierpotenz in [1, 16] gesetzt)
     * @param compareOp Vergleichsoperation
     */
    public record Description(Filter minFilter, Filter magFilter, MipmapMode mipmapMode, AddressMode addressU,
                              AddressMode addressV, AddressMode addressW, float maxAnisotropy, CompareOp compareOp) {

        /** Prüft Pflichtfelder. */
        public Description {
            Objects.requireNonNull(minFilter, "minFilter");
            Objects.requireNonNull(magFilter, "magFilter");
            Objects.requireNonNull(mipmapMode, "mipmapMode");
            Objects.requireNonNull(addressU, "addressU");
            Objects.requireNonNull(addressV, "addressV");
            Objects.requireNonNull(addressW, "addressW");
            Objects.requireNonNull(compareOp, "compareOp");
        }

        /**
         * Normalisiert die Beschreibung: Anisotropie wird auf die nächstkleinere Zweierpotenz in [1, 16] gesetzt, und
         * ohne lineare Minification ist sie wirkungslos (1).
         *
         * @return kanonische Beschreibung
         */
        public Description normalized() {
            float a = Float.isNaN(maxAnisotropy) || maxAnisotropy < 1f ? 1f : Math.min(maxAnisotropy, MAX_ANISOTROPY);
            float pow = 1f;
            while (pow * 2f <= a) {
                pow *= 2f;
            }
            if (minFilter == Filter.NEAREST) {
                pow = 1f;
            }
            return new Description(minFilter, magFilter, mipmapMode, addressU, addressV, addressW, pow, compareOp);
        }
    }

    /** Backend, das echte Sampler-Objekte erzeugt (z. B. {@code vkCreateSampler} oder {@code glGenSamplers}). */
    public interface Backend {

        /**
         * Erzeugt ein Sampler-Objekt.
         *
         * @param description normalisierte Beschreibung
         * @return Handle des Objekts
         */
        long create(Description description);

        /**
         * Zerstört ein Sampler-Objekt.
         *
         * @param handle Handle aus {@link #create}
         */
        void destroy(long handle);
    }

    private final Backend backend;
    private final int limit;
    private final Map<Description, Integer> indexByDescription = new LinkedHashMap<>();
    private final List<Description> descriptions = new ArrayList<>();
    private final List<Long> handles = new ArrayList<>();
    private long requests;
    private long fallbacks;

    /**
     * Erzeugt den Cache.
     *
     * @param backend Sampler-Backend
     * @param maxSamplerAllocationCount Gerätelimit {@code maxSamplerAllocationCount}; wirksames Limit ist
     *                                  {@code min(4000, Wert)}
     * @throws IllegalArgumentException wenn das Gerätelimit kleiner als 1 ist
     */
    public SamplerCache(Backend backend, int maxSamplerAllocationCount) {
        if (maxSamplerAllocationCount < 1) {
            throw new IllegalArgumentException("maxSamplerAllocationCount < 1");
        }
        this.backend = Objects.requireNonNull(backend, "backend");
        this.limit = Math.min(MAX_SAMPLERS, maxSamplerAllocationCount);
    }

    /**
     * Liefert den Index des Samplers für die Beschreibung und legt ihn bei Bedarf an. Ist das Limit erreicht, wird der
     * ähnlichste vorhandene Sampler zurückgegeben.
     *
     * @param description gewünschte Beschreibung
     * @return stabiler Sampler-Index (0 ≤ Index &lt; {@link #uniqueCount()})
     */
    public synchronized int acquire(Description description) {
        requests++;
        Description key = description.normalized();
        Integer existing = indexByDescription.get(key);
        if (existing != null) {
            return existing;
        }
        if (descriptions.size() >= limit) {
            fallbacks++;
            return nearest(key);
        }
        int index = descriptions.size();
        descriptions.add(key);
        handles.add(backend.create(key));
        indexByDescription.put(key, index);
        return index;
    }

    private int nearest(Description key) {
        int best = 0;
        int bestScore = Integer.MAX_VALUE;
        for (int i = 0; i < descriptions.size(); i++) {
            Description d = descriptions.get(i);
            int score = (d.compareOp() == key.compareOp() ? 0 : 1000)
                    + (d.minFilter() == key.minFilter() ? 0 : 20) + (d.magFilter() == key.magFilter() ? 0 : 20)
                    + (d.mipmapMode() == key.mipmapMode() ? 0 : 5)
                    + (d.addressU() == key.addressU() ? 0 : 10) + (d.addressV() == key.addressV() ? 0 : 10)
                    + (d.addressW() == key.addressW() ? 0 : 10)
                    + Math.round(Math.abs(Math.getExponent(d.maxAnisotropy()) - Math.getExponent(key.maxAnisotropy())));
            if (score < bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best;
    }

    /**
     * Liefert das Backend-Handle eines Samplers.
     *
     * @param index Index aus {@link #acquire}
     * @return Objekt-Handle
     */
    public synchronized long handle(int index) {
        return handles.get(index);
    }

    /**
     * Liefert die normalisierte Beschreibung eines Samplers.
     *
     * @param index Index aus {@link #acquire}
     * @return Beschreibung
     */
    public synchronized Description description(int index) {
        return descriptions.get(index);
    }

    /**
     * Liefert die Zahl eindeutiger (lebender) Sampler-Objekte.
     *
     * @return Anzahl
     */
    public synchronized int uniqueCount() {
        return descriptions.size();
    }

    /**
     * Liefert das wirksame Limit lebender Sampler.
     *
     * @return {@code min(4000, maxSamplerAllocationCount)}
     */
    public int limit() {
        return limit;
    }

    /**
     * Liefert die Zahl aller {@link #acquire}-Aufrufe.
     *
     * @return Anzahl der Anfragen
     */
    public synchronized long requestCount() {
        return requests;
    }

    /**
     * Liefert, wie oft wegen des Limits ein ähnlicher statt eines exakten Samplers geliefert wurde.
     *
     * @return Anzahl der Rückfälle
     */
    public synchronized long fallbackCount() {
        return fallbacks;
    }

    /** Zerstört alle Sampler-Objekte. */
    @Override
    public synchronized void close() {
        for (long h : handles) {
            backend.destroy(h);
        }
        handles.clear();
        descriptions.clear();
        indexByDescription.clear();
    }
}
