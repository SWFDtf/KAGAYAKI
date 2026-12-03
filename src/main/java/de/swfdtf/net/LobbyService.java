package de.swfdtf.net;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * Lobby-Dienst mit Raumverwaltung ({@code #5040}): Erstellen, Beitreten, Verlassen und Auflisten von Räumen mit
 * Metadaten, optionalem Passwortschutz und Host-Migration.
 *
 * <p><b>Invarianten</b> (unter einer einzigen Sperre gehalten, daher auch bei parallelen Aufrufen von tausenden
 * Clients konsistent): jeder Client ist in höchstens einem Raum; ein Raum hat 1 bis {@code maxPlayers} Mitglieder und
 * einen Host, der Mitglied ist; ein leerer Raum wird sofort entfernt; {@link #roomCount()} entspricht stets der
 * Zahl existierender Räume ({@link #createdRooms()} − {@link #removedRooms()}), {@link #playerCount()} der Summe
 * aller Mitglieder.</p>
 *
 * <p><b>Host-Migration:</b> verlässt der Host den Raum, wird das am längsten anwesende Mitglied (Beitrittsreihenfolge)
 * neuer Host; {@link #hostMigrations()} zählt das. <b>Passwörter</b> werden nie im Klartext gehalten
 * (Salt + SHA-256, Vergleich in konstanter Zeit). Thread-sicher.</p>
 */
public final class LobbyService {

    /** Ergebnis einer Operation. */
    public enum Result {
        /** Erfolgreich. */
        OK,
        /** Raum existiert nicht. */
        ROOM_NOT_FOUND,
        /** Raum ist voll. */
        ROOM_FULL,
        /** Falsches oder fehlendes Passwort. */
        WRONG_PASSWORD,
        /** Der Client ist bereits in einem Raum. */
        ALREADY_IN_ROOM,
        /** Der Client ist in keinem Raum. */
        NOT_IN_ROOM,
        /** Die Raumgrenze des Dienstes ist erreicht. */
        LIMIT_REACHED,
        /** Ungültige Parameter. */
        INVALID,
        /** Nur der Host darf das. */
        NOT_HOST
    }

    /**
     * Konfiguration.
     *
     * @param maxRooms          maximale Zahl gleichzeitiger Räume
     * @param maxPlayersPerRoom obere Grenze für {@code maxPlayers} eines Raums
     * @param maxMetadataBytes  Obergrenze der Summe aller Schlüssel- und Wertlängen eines Raums
     */
    public record Config(int maxRooms, int maxPlayersPerRoom, int maxMetadataBytes) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei nicht positiven Grenzen
         */
        public Config {
            if (maxRooms <= 0 || maxPlayersPerRoom <= 0 || maxMetadataBytes < 0) {
                throw new IllegalArgumentException("Ungültige Lobby-Konfiguration");
            }
        }

        /**
         * Standard: 10 000 Räume, 64 Spieler je Raum, 1 KiB Metadaten.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(10_000, 64, 1_024);
        }
    }

    /**
     * Momentaufnahme eines Raums.
     *
     * @param id               Raum-ID
     * @param name             Anzeigename
     * @param host             Client-ID des Hosts
     * @param members          Mitglieder in Beitrittsreihenfolge
     * @param maxPlayers       Kapazität
     * @param passwordProtected ob ein Passwort nötig ist
     * @param metadata         Metadaten (sortiert, unveränderlich)
     */
    public record RoomInfo(String id, String name, int host, List<Integer> members, int maxPlayers,
                           boolean passwordProtected, Map<String, String> metadata) {

        /**
         * Aktuelle Mitgliederzahl.
         *
         * @return Anzahl
         */
        public int players() {
            return members.size();
        }
    }

    /**
     * Ergebnis von {@link #createRoom}.
     *
     * @param result Ergebnis
     * @param roomId ID des neuen Raums oder {@code null}
     */
    public record CreateResult(Result result, String roomId) {
    }

    private static final class Room {
        final String id;
        final String name;
        final int maxPlayers;
        final byte[] salt;
        final byte[] passwordHash;
        final LinkedHashSet<Integer> members = new LinkedHashSet<>();
        final Map<String, String> metadata;
        int host;

        Room(String id, String name, int maxPlayers, byte[] salt, byte[] passwordHash, Map<String, String> metadata) {
            this.id = id;
            this.name = name;
            this.maxPlayers = maxPlayers;
            this.salt = salt;
            this.passwordHash = passwordHash;
            this.metadata = metadata;
        }
    }

    private final Config config;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Room> rooms = new HashMap<>();
    private final Map<Integer, String> clientRoom = new HashMap<>();
    private long nextRoomNumber = 1;
    private int roomCounter;
    private long created;
    private long removed;
    private long migrations;

    /**
     * Erzeugt einen leeren Lobby-Dienst.
     *
     * @param config Konfiguration
     */
    public LobbyService(Config config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    /**
     * Erstellt einen Raum; der Ersteller wird Host und erstes Mitglied.
     *
     * @param clientId   Ersteller
     * @param name       Anzeigename (nicht leer)
     * @param maxPlayers Kapazität ({@code 1 …} Konfigurationsgrenze)
     * @param password   Passwort oder {@code null}/leer für einen offenen Raum
     * @param metadata   Metadaten (z. B. Karte, Modus) oder {@code null}
     * @return Ergebnis mit Raum-ID
     */
    public synchronized CreateResult createRoom(int clientId, String name, int maxPlayers, String password,
                                                Map<String, String> metadata) {
        Map<String, String> meta = metadata == null ? new TreeMap<>() : new TreeMap<>(metadata);
        if (name == null || name.isBlank() || maxPlayers < 1 || maxPlayers > config.maxPlayersPerRoom()
                || metadataBytes(meta) > config.maxMetadataBytes()) {
            return new CreateResult(Result.INVALID, null);
        }
        if (clientRoom.containsKey(clientId)) {
            return new CreateResult(Result.ALREADY_IN_ROOM, null);
        }
        if (rooms.size() >= config.maxRooms()) {
            return new CreateResult(Result.LIMIT_REACHED, null);
        }
        byte[] salt = null;
        byte[] hash = null;
        if (password != null && !password.isEmpty()) {
            salt = new byte[16];
            random.nextBytes(salt);
            hash = hash(salt, password);
        }
        String id = "R" + nextRoomNumber++;
        Room room = new Room(id, name, maxPlayers, salt, hash, meta);
        room.members.add(clientId);
        room.host = clientId;
        rooms.put(id, room);
        clientRoom.put(clientId, id);
        roomCounter++;
        created++;
        return new CreateResult(Result.OK, id);
    }

    /**
     * Tritt einem Raum bei.
     *
     * @param clientId Client
     * @param roomId   Raum-ID
     * @param password Passwort (bei offenen Räumen ignoriert)
     * @return Ergebnis
     */
    public synchronized Result join(int clientId, String roomId, String password) {
        if (clientRoom.containsKey(clientId)) {
            return Result.ALREADY_IN_ROOM;
        }
        Room room = rooms.get(roomId);
        if (room == null) {
            return Result.ROOM_NOT_FOUND;
        }
        if (room.passwordHash != null
                && (password == null || !MessageDigest.isEqual(room.passwordHash, hash(room.salt, password)))) {
            return Result.WRONG_PASSWORD;
        }
        if (room.members.size() >= room.maxPlayers) {
            return Result.ROOM_FULL;
        }
        room.members.add(clientId);
        clientRoom.put(clientId, roomId);
        return Result.OK;
    }

    /**
     * Verlässt den aktuellen Raum; verlässt der Host, wird das dienstälteste Mitglied Host, ein leerer Raum entfällt.
     *
     * @param clientId Client
     * @return Ergebnis
     */
    public synchronized Result leave(int clientId) {
        String roomId = clientRoom.remove(clientId);
        if (roomId == null) {
            return Result.NOT_IN_ROOM;
        }
        Room room = rooms.get(roomId);
        room.members.remove(clientId);
        if (room.members.isEmpty()) {
            rooms.remove(roomId);
            roomCounter--;
            removed++;
        } else if (room.host == clientId) {
            room.host = room.members.iterator().next();
            migrations++;
        }
        return Result.OK;
    }

    /**
     * Ersetzt die Metadaten eines Raums (nur der Host).
     *
     * @param clientId Client (muss Host sein)
     * @param metadata neue Metadaten
     * @return Ergebnis
     */
    public synchronized Result updateMetadata(int clientId, Map<String, String> metadata) {
        String roomId = clientRoom.get(clientId);
        if (roomId == null) {
            return Result.NOT_IN_ROOM;
        }
        Room room = rooms.get(roomId);
        if (room.host != clientId) {
            return Result.NOT_HOST;
        }
        Map<String, String> meta = new TreeMap<>(metadata);
        if (metadataBytes(meta) > config.maxMetadataBytes()) {
            return Result.INVALID;
        }
        room.metadata.clear();
        room.metadata.putAll(meta);
        return Result.OK;
    }

    /**
     * Listet alle Räume (nach ID sortiert).
     *
     * @return Momentaufnahmen
     */
    public List<RoomInfo> list() {
        return list(r -> true);
    }

    /**
     * Listet die Räume, die einen Filter erfüllen (z. B. nur freie Plätze oder bestimmter Modus).
     *
     * @param filter Filter
     * @return Momentaufnahmen, nach Erstellungsreihenfolge sortiert
     */
    public synchronized List<RoomInfo> list(Predicate<RoomInfo> filter) {
        List<RoomInfo> out = new ArrayList<>();
        for (Room r : rooms.values()) {
            RoomInfo info = info(r);
            if (filter.test(info)) {
                out.add(info);
            }
        }
        out.sort((a, b) -> Long.compare(Long.parseLong(a.id().substring(1)), Long.parseLong(b.id().substring(1))));
        return out;
    }

    /**
     * Liefert einen Raum.
     *
     * @param roomId Raum-ID
     * @return Momentaufnahme oder {@code null}
     */
    public synchronized RoomInfo room(String roomId) {
        Room r = rooms.get(roomId);
        return r == null ? null : info(r);
    }

    /**
     * Raum-ID eines Clients.
     *
     * @param clientId Client
     * @return Raum-ID oder {@code null}
     */
    public synchronized String roomOf(int clientId) {
        return clientRoom.get(clientId);
    }

    private static RoomInfo info(Room r) {
        return new RoomInfo(r.id, r.name, r.host, List.copyOf(r.members), r.maxPlayers, r.passwordHash != null,
                Map.copyOf(r.metadata));
    }

    private static int metadataBytes(Map<String, String> meta) {
        int n = 0;
        for (Map.Entry<String, String> e : meta.entrySet()) {
            n += e.getKey().getBytes(StandardCharsets.UTF_8).length
                    + e.getValue().getBytes(StandardCharsets.UTF_8).length;
        }
        return n;
    }

    private static byte[] hash(byte[] salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            return md.digest(password.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Raumzähler: aktuelle Zahl existierender Räume.
     *
     * @return Anzahl
     */
    public synchronized int roomCount() {
        return roomCounter;
    }

    /**
     * Zahl aller Spieler in Räumen.
     *
     * @return Anzahl
     */
    public synchronized int playerCount() {
        return clientRoom.size();
    }

    /**
     * Zahl insgesamt erstellter Räume.
     *
     * @return Anzahl
     */
    public synchronized long createdRooms() {
        return created;
    }

    /**
     * Zahl entfernter (leer gewordener) Räume.
     *
     * @return Anzahl
     */
    public synchronized long removedRooms() {
        return removed;
    }

    /**
     * Zahl durchgeführter Host-Migrationen.
     *
     * @return Anzahl
     */
    public synchronized long hostMigrations() {
        return migrations;
    }
}
