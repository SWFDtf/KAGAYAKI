package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Kompiliertes SoA-Partikel-Attribut-Schema mit automatischer Eliminierung ungenutzter Attribute ({@code #4940}).
 *
 * <p>Emitter deklarieren benutzerdefinierte Attribute mit Typ und Größe. Beim Kompilieren werden alle ungenutzten
 * Attribute vollständig entfernt (belegen exakt {@code 0} Bytes), aktive Attribute werden kompakt nach absteigender
 * Feldgröße in SoA-Arrays gepackt.</p>
 */
public final class ParticleAttributeLayout {

    /**
     * Typ eines benutzerdefinierten Partikel-Attributs.
     */
    public enum AttributeType {
        /** Einzelner 32-Bit-Float (4 Bytes). */
        FLOAT(4),
        /** 2D-Float-Vektor (8 Bytes). */
        VEC2(8),
        /** 3D-Float-Vektor (12 Bytes). */
        VEC3(12),
        /** 4D-Float-Vektor bzw. RGBA-Farbe (16 Bytes). */
        VEC4(16),
        /** Einzelner 32-Bit-Integer (4 Bytes). */
        INT(4);

        private final int byteSize;

        AttributeType(int byteSize) {
            this.byteSize = byteSize;
        }

        /**
         * Liefert die Größe des Attributs je Partikel in Bytes.
         *
         * @return Byte-Größe
         */
        public int byteSize() {
            return byteSize;
        }
    }

    /**
     * Kompiliertes Attribut im SoA-Layout.
     *
     * @param name Attributname
     * @param type Datentyp
     * @param byteSize Bytes je Partikel (0 bei eliminierten Attributen)
     * @param arrayIndex Index des SoA-Arrays ({@code -1} bei eliminierten Attributen)
     * @param active {@code true}, wenn genutzt
     */
    public record AttributeSlot(String name, AttributeType type, int byteSize, int arrayIndex, boolean active) {
    }

    /**
     * Builder zum Deklarieren und Kompilieren eines Attribut-Schemas.
     */
    public static final class Builder {
        private final Map<String, AttributeType> declared = new LinkedHashMap<>();
        private final Map<String, Boolean> used = new LinkedHashMap<>();

        /**
         * Erzeugt einen leeren Schema-Builder.
         */
        public Builder() {
        }

        /**
         * Deklariert ein benutzerdefiniertes Attribut (initial ungenutzt, sofern {@code used == false}).
         *
         * @param name Attributname
         * @param type Attributtyp
         * @param isUsed ob das Attribut vom Emitter gelesen/geschrieben wird
         * @return {@code this}
         */
        public Builder declare(String name, AttributeType type, boolean isUsed) {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(type, "type");
            if (name.isBlank()) {
                throw new IllegalArgumentException("Attributname darf nicht leer sein");
            }
            declared.put(name, type);
            used.put(name, isUsed);
            return this;
        }

        /**
         * Markiert ein bereits deklariertes Attribut als genutzt.
         *
         * @param name Attributname
         * @return {@code this}
         */
        public Builder markUsed(String name) {
            if (!declared.containsKey(name)) {
                throw new IllegalArgumentException("Unbekanntes Attribut: " + name);
            }
            used.put(name, true);
            return this;
        }

        /**
         * Kompiliert das minimale SoA-Layout und eliminiert alle ungenutzten Attribute.
         *
         * @return kompiliertes Schema
         */
        public ParticleAttributeLayout build() {
            List<Map.Entry<String, AttributeType>> live = new ArrayList<>();
            List<String> eliminated = new ArrayList<>();
            for (Map.Entry<String, AttributeType> entry : declared.entrySet()) {
                if (Boolean.TRUE.equals(used.get(entry.getKey()))) {
                    live.add(entry);
                } else {
                    eliminated.add(entry.getKey());
                }
            }
            // Größere Felder zuerst packen für optimale Ausrichtung
            live.sort((a, b) -> Integer.compare(b.getValue().byteSize(), a.getValue().byteSize()));

            Map<String, AttributeSlot> slots = new LinkedHashMap<>();
            List<AttributeSlot> activeList = new ArrayList<>();
            int stride = 0;
            int arrayIdx = 0;
            for (Map.Entry<String, AttributeType> entry : live) {
                int size = entry.getValue().byteSize();
                AttributeSlot slot = new AttributeSlot(entry.getKey(), entry.getValue(), size, arrayIdx++, true);
                slots.put(entry.getKey(), slot);
                activeList.add(slot);
                stride += size;
            }
            for (String dead : eliminated) {
                AttributeType type = declared.get(dead);
                slots.put(dead, new AttributeSlot(dead, type, 0, -1, false));
            }
            return new ParticleAttributeLayout(slots, activeList, eliminated, stride);
        }
    }

    private final Map<String, AttributeSlot> slots;
    private final List<AttributeSlot> activeAttributes;
    private final List<String> eliminatedAttributes;
    private final int bytesPerParticle;

    private ParticleAttributeLayout(Map<String, AttributeSlot> slots,
                                    List<AttributeSlot> activeAttributes,
                                    List<String> eliminatedAttributes,
                                    int bytesPerParticle) {
        this.slots = Collections.unmodifiableMap(slots);
        this.activeAttributes = Collections.unmodifiableList(activeAttributes);
        this.eliminatedAttributes = Collections.unmodifiableList(eliminatedAttributes);
        this.bytesPerParticle = bytesPerParticle;
    }

    /**
     * Liefert die Anzahl der Bytes je Partikel über alle aktiven Attribute.
     *
     * @return Bytes je Partikel
     */
    public int bytesPerParticle() {
        return bytesPerParticle;
    }

    /**
     * Berechnet die benötigte Gesamtgröße der SoA-Puffer für {@code particleCount} Partikel.
     *
     * @param particleCount Partikelanzahl (&ge; 0)
     * @return Gesamtgröße in Bytes
     */
    public long totalBufferBytes(int particleCount) {
        if (particleCount < 0) {
            throw new IllegalArgumentException("particleCount muss >= 0 sein");
        }
        return (long) particleCount * bytesPerParticle;
    }

    /**
     * Liefert die tatsächlich belegten Bytes eines Attributs (exakt {@code 0} bei eliminierten Attributen).
     *
     * @param name Attributname
     * @param particleCount Partikelanzahl
     * @return belegte Bytes
     */
    public long allocatedBytesFor(String name, int particleCount) {
        AttributeSlot slot = slot(name);
        return slot == null || !slot.active() ? 0L : (long) particleCount * slot.byteSize();
    }

    /**
     * Liefert den Slot zu einem Attributnamen.
     *
     * @param name Attributname
     * @return Slot oder {@code null}
     */
    public AttributeSlot slot(String name) {
        return slots.get(name);
    }

    /**
     * Liefert alle aktiven (nicht eliminierten) Attribute in Pack-Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<AttributeSlot> activeAttributes() {
        return activeAttributes;
    }

    /**
     * Liefert die Namen aller eliminierten (ungenutzten) Attribute.
     *
     * @return unveränderliche Liste
     */
    public List<String> eliminatedAttributes() {
        return eliminatedAttributes;
    }
}
