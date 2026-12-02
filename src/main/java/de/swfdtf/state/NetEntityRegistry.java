package de.swfdtf.state;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Netzwerk-Entitäts-Spawning und -IDs ({@code #5048}): Jede Autorität (Peer) vergibt netzwerkweit eindeutige
 * 64-Bit-IDs ({@code peerId << 32 | laufende Nummer}), spawnt Entitäten mit einer Prefab-Referenz und einem
 * initialen Zustand als Bytes und serialisiert Spawn und Despawn als Nachrichten. Empfänger wenden die Nachrichten
 * mit {@link #apply(byte[])} an und erhalten damit identische IDs, Prefabs und Zustände.
 */
public final class NetEntityRegistry {

    private static final int TYPE_SPAWN = 1;
    private static final int TYPE_DESPAWN = 2;

    /**
     * Eine synchronisierte Entität.
     *
     * @param id           netzwerkweit eindeutige ID
     * @param prefab       Prefab-Referenz
     * @param initialState initialer Zustand (defensiv kopiert)
     */
    public record NetEntity(long id, String prefab, byte[] initialState) {

        /**
         * Kopiert den Zustand.
         *
         * @param id           ID
         * @param prefab       Prefab
         * @param initialState Zustand
         */
        public NetEntity {
            initialState = initialState.clone();
        }

        /**
         * Liefert eine Kopie des initialen Zustands.
         *
         * @return Kopie des Zustands
         */
        @Override
        public byte[] initialState() {
            return initialState.clone();
        }
    }

    private final int peerId;
    private final Set<String> knownPrefabs;
    private final Map<Long, NetEntity> entities = new TreeMap<>();
    private long nextSequence = 1;

    /**
     * Erzeugt eine Registry.
     *
     * @param peerId       eindeutige Peer-Kennung dieser Autorität (Teil jeder vergebenen ID)
     * @param knownPrefabs zulässige Prefab-Referenzen (leer = keine Prüfung)
     */
    public NetEntityRegistry(int peerId, Set<String> knownPrefabs) {
        this.peerId = peerId;
        this.knownPrefabs = Set.copyOf(knownPrefabs);
    }

    /**
     * Spawnt lokal eine Entität mit neuer eindeutiger ID.
     *
     * @param prefab       Prefab-Referenz
     * @param initialState initialer Zustand
     * @return die neue Entität
     * @throws IllegalArgumentException bei unbekanntem Prefab
     */
    public synchronized NetEntity spawn(String prefab, byte[] initialState) {
        checkPrefab(prefab);
        long id = ((long) peerId << 32) | nextSequence++;
        NetEntity e = new NetEntity(id, prefab, initialState);
        entities.put(id, e);
        return e;
    }

    /**
     * Entfernt eine Entität lokal.
     *
     * @param id ID
     * @return {@code true}, wenn sie existierte
     */
    public synchronized boolean despawn(long id) {
        return entities.remove(id) != null;
    }

    /**
     * Serialisiert die Spawn-Nachricht einer Entität.
     *
     * @param entity Entität
     * @return Nachricht
     */
    public static byte[] encodeSpawn(NetEntity entity) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(TYPE_SPAWN);
            out.writeLong(entity.id());
            out.writeUTF(entity.prefab());
            byte[] state = entity.initialState();
            out.writeInt(state.length);
            out.write(state);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Serialisiert die Despawn-Nachricht einer Entität.
     *
     * @param id ID
     * @return Nachricht
     */
    public static byte[] encodeDespawn(long id) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeByte(TYPE_DESPAWN);
            out.writeLong(id);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Wendet eine empfangene Spawn- oder Despawn-Nachricht an. Ein wiederholter identischer Spawn ist idempotent.
     *
     * @param message Nachricht
     * @throws IllegalArgumentException bei unbekanntem Nachrichtentyp, Prefab oder widersprüchlicher ID
     */
    public synchronized void apply(byte[] message) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(message))) {
            int type = in.readUnsignedByte();
            long id = in.readLong();
            if (type == TYPE_SPAWN) {
                String prefab = in.readUTF();
                byte[] state = new byte[in.readInt()];
                in.readFully(state);
                checkPrefab(prefab);
                NetEntity existing = entities.get(id);
                NetEntity incoming = new NetEntity(id, prefab, state);
                if (existing != null && (!existing.prefab().equals(prefab)
                        || !Arrays.equals(existing.initialState(), state))) {
                    throw new IllegalArgumentException("ID " + id + " bereits mit anderem Inhalt vergeben");
                }
                entities.put(id, incoming);
            } else if (type == TYPE_DESPAWN) {
                entities.remove(id);
            } else {
                throw new IllegalArgumentException("Unbekannter Nachrichtentyp " + type);
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Nachricht abgeschnitten", e);
        }
    }

    /**
     * Spawn-Nachrichten aller lebenden Entitäten in ID-Reihenfolge (für späte Beitritte).
     *
     * @return Nachrichten
     */
    public synchronized List<byte[]> snapshotMessages() {
        List<byte[]> out = new ArrayList<>();
        for (NetEntity e : entities.values()) {
            out.add(encodeSpawn(e));
        }
        return out;
    }

    /**
     * Eine Entität nachschlagen.
     *
     * @param id ID
     * @return Entität oder {@code null}
     */
    public synchronized NetEntity get(long id) {
        return entities.get(id);
    }

    /**
     * Alle lebenden Entitäten in aufsteigender ID-Reihenfolge.
     *
     * @return Kopie als unveränderliche Map
     */
    public synchronized Map<Long, NetEntity> entities() {
        return Collections.unmodifiableMap(new TreeMap<>(entities));
    }

    /**
     * Anzahl lebender Entitäten.
     *
     * @return Anzahl
     */
    public synchronized int size() {
        return entities.size();
    }

    private void checkPrefab(String prefab) {
        if (!knownPrefabs.isEmpty() && !knownPrefabs.contains(prefab)) {
            throw new IllegalArgumentException("Unbekanntes Prefab: " + prefab);
        }
    }
}
