package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Bewegungssequenz- und Fighting-Motion-Recognizer im 64-Tick-Ringpuffer ({@code #2433}).
 *
 * <p>Erkennt klassische Numpad-Bewegungsmuster ({@code 236} Quarter-Circle, {@code 623} Dragon-Punch,
 * {@code 41236} Half-Circle, {@code 4~6} Charge sowie freie Sequenzen) auf Basis der Blickrichtung
 * ({@code facingRight}) und eines konfigurierbaren {@link ToleranceProfile}s.</p>
 *
 * <p>Die Numpad-Notation orientiert sich an einer rechtsblickenden Figur: {@code 2} = Unten, {@code 3} = Unten-Vorne,
 * {@code 6} = Vorne, {@code 4} = Hinten, {@code 1} = Unten-Hinten, {@code 5} = Neutral. Blickt die Figur nach
 * links ({@code facingRight == false}), werden Eingaben automatisch horizontal gespiegelt.</p>
 */
@Deterministic
public final class MotionInputMatcher {

    /** Standardtiefe des Ringpuffers (Ticks). */
    public static final int DEFAULT_BUFFER_CAPACITY = 64;

    /** Standard-Zeitfenster für Sequenzen: 180 ms. */
    public static final long DEFAULT_WINDOW_NANOS = 180_000_000L;

    /** Standard-Ladedauer für Charge-Motions: 500 ms. */
    public static final long DEFAULT_CHARGE_NANOS = 500_000_000L;

    /**
     * Toleranzprofil für die Sequenzauswertung.
     *
     * @param requireDiagonals     ob Diagonalen (z. B. {@code 3} in {@code 236}) zwingend vorhanden sein müssen
     * @param maxIntermediateNoise maximal erlaubte fremde Zwischenrichtungsticks
     * @param defaultWindowNanos   Standard-Zeitfenster in Nanosekunden
     * @param buttonBufferNanos    zulässiger Abstand zwischen letzter Richtung und Auslösetaste
     * @param allowDiagonalCharge  ob angrenzende Diagonalen (z. B. {@code 1}/{@code 7} bei {@code 4}) mitladen
     */
    public record ToleranceProfile(boolean requireDiagonals, int maxIntermediateNoise, long defaultWindowNanos,
                                   long buttonBufferNanos, boolean allowDiagonalCharge) {

        /** Striktes Profil: exakte Diagonalen, kein Rauschen, 180-ms-Fenster. */
        public static final ToleranceProfile STRICT =
                new ToleranceProfile(true, 0, DEFAULT_WINDOW_NANOS, 34_000_000L, true);

        /** Großzügiges Profil: fehlende Diagonalen erlaubt, bis zu 2 Störticks, 220-ms-Fenster. */
        public static final ToleranceProfile LENIENT =
                new ToleranceProfile(false, 2, 220_000_000L, 50_000_000L, true);

        /**
         * Validiert die Profilparameter.
         *
         * @param requireDiagonals     Diagonalpflicht
         * @param maxIntermediateNoise max. Rauschticks ({@code >= 0})
         * @param defaultWindowNanos   Standardfenster in ns ({@code > 0})
         * @param buttonBufferNanos    Tastenpuffer in ns ({@code >= 0})
         * @param allowDiagonalCharge  Diagonal-Charge erlaubt
         */
        public ToleranceProfile {
            if (maxIntermediateNoise < 0 || defaultWindowNanos <= 0 || buttonBufferNanos < 0) {
                throw new IllegalArgumentException("Ungültiges ToleranceProfile");
            }
        }
    }

    /**
     * Beschreibung einer erkennbaren Motion.
     *
     * @param name            Aktionsname (z. B. {@code "FIREBALL"})
     * @param directions      Numpad-Richtungsfolge für Sequenzen (leer bei Charge-Motions)
     * @param chargeDirection Numpad-Laderichtung {@code 1..9} (0 bei Sequenz-Motions)
     * @param releaseDirection Numpad-Auslöserichtung {@code 1..9} (0 bei Sequenz-Motions)
     * @param minChargeNanos  erforderliche Ladedauer in ns (0 bei Sequenz-Motions)
     * @param button          erforderliche Auslösetaste (frisch gedrückt) oder {@code null} für reine Bewegung
     * @param windowNanos     eigenes Zeitfenster in ns ({@code <= 0} nutzt Profilstandard)
     * @param priority        Priorität (höher gewinnt bei gleichzeitigem Treffer)
     * @param releaseTrigger  löst auch beim Loslassen der Taste aus ({@code #2459})
     * @param minHeldTicks    Mindesthaltedauer in Ticks für das Loslassen
     */
    public record MotionSpec(String name, int[] directions, int chargeDirection, int releaseDirection,
                             long minChargeNanos, String button, long windowNanos, int priority,
                             boolean releaseTrigger, int minHeldTicks) {

        /**
         * Validiert und kopiert das Richtungsfeld.
         *
         * @param name             Aktionsname
         * @param directions       Richtungsfolge
         * @param chargeDirection  Laderichtung
         * @param releaseDirection Auslöserichtung
         * @param minChargeNanos   Mindestladedauer
         * @param button           Auslösetaste
         * @param windowNanos      Zeitfenster
         * @param priority         Priorität
         */
        public MotionSpec {
            Objects.requireNonNull(name, "name");
            directions = directions == null ? new int[0] : directions.clone();
            if (name.isBlank()) {
                throw new IllegalArgumentException("name darf nicht leer sein");
            }
            if (chargeDirection == 0) {
                if (directions.length < 2) {
                    throw new IllegalArgumentException("Sequenz benötigt mindestens 2 Richtungen");
                }
                for (int dir : directions) {
                    if (dir < 1 || dir > 9 || dir == 5) {
                        throw new IllegalArgumentException("Ungültige Numpad-Richtung: " + dir);
                    }
                }
            } else {
                if (chargeDirection < 1 || chargeDirection > 9 || chargeDirection == 5
                        || releaseDirection < 1 || releaseDirection > 9 || releaseDirection == 5
                        || minChargeNanos <= 0) {
                    throw new IllegalArgumentException("Ungültige Charge-Spezifikation");
                }
            }
        }

        /**
         * Spezifikation, die nur beim Drücken auslöst.
         *
         * @param name             Name der Bewegung
         * @param directions       Richtungsfolge
         * @param chargeDirection  Ladrichtung oder 0
         * @param releaseDirection Auslöserichtung der Ladebewegung
         * @param minChargeNanos   Mindestladezeit
         * @param button           Taste oder {@code null}
         * @param windowNanos      Zeitfenster
         * @param priority         Rang bei Überschneidung
         */
        public MotionSpec(String name, int[] directions, int chargeDirection, int releaseDirection,
                          long minChargeNanos, String button, long windowNanos, int priority) {
            this(name, directions, chargeDirection, releaseDirection, minChargeNanos, button, windowNanos,
                    priority, false, 0);
        }

        /**
         * Liefert eine Kopie, die zusätzlich beim Loslassen der Taste auslöst (Negative Edge, {@code #2459}).
         *
         * @param minTicks so viele {@code record}-Aufrufe muss die Taste mindestens gehalten worden sein
         * @return Spezifikation mit Release-Trigger
         */
        public MotionSpec withReleaseTrigger(int minTicks) {
            return new MotionSpec(name, directions, chargeDirection, releaseDirection, minChargeNanos, button,
                    windowNanos, priority, true, Math.max(0, minTicks));
        }

        /**
         * Ob es sich um eine Charge-Motion handelt.
         *
         * @return {@code true} bei Charge-Motion
         */
        public boolean isCharge() {
            return chargeDirection != 0;
        }

        /**
         * Quarter-Circle Forward ({@code 236}).
         *
         * @param name   Aktionsname
         * @param button Auslösetaste
         * @return Spezifikation
         */
        public static MotionSpec quarterCircleForward(String name, String button) {
            return quarterCircleForward(name, button, 0L);
        }

        /**
         * Quarter-Circle Forward ({@code 236}) mit explizitem Zeitfenster.
         *
         * @param name        Aktionsname
         * @param button      Auslösetaste
         * @param windowNanos Zeitfenster in ns ({@code <= 0} nutzt Profilstandard)
         * @return Spezifikation
         */
        public static MotionSpec quarterCircleForward(String name, String button, long windowNanos) {
            return sequence(name, new int[]{2, 3, 6}, button, windowNanos, 10);
        }

        /**
         * Quarter-Circle Back ({@code 214}).
         *
         * @param name   Aktionsname
         * @param button Auslösetaste
         * @return Spezifikation
         */
        public static MotionSpec quarterCircleBack(String name, String button) {
            return quarterCircleBack(name, button, 0L);
        }

        /**
         * Quarter-Circle Back ({@code 214}) mit explizitem Zeitfenster.
         *
         * @param name        Aktionsname
         * @param button      Auslösetaste
         * @param windowNanos Zeitfenster in ns
         * @return Spezifikation
         */
        public static MotionSpec quarterCircleBack(String name, String button, long windowNanos) {
            return sequence(name, new int[]{2, 1, 4}, button, windowNanos, 10);
        }

        /**
         * Dragon-Punch ({@code 623}).
         *
         * @param name   Aktionsname
         * @param button Auslösetaste
         * @return Spezifikation
         */
        public static MotionSpec dragonPunch(String name, String button) {
            return dragonPunch(name, button, 0L);
        }

        /**
         * Dragon-Punch ({@code 623}) mit explizitem Zeitfenster.
         *
         * @param name        Aktionsname
         * @param button      Auslösetaste
         * @param windowNanos Zeitfenster in ns
         * @return Spezifikation
         */
        public static MotionSpec dragonPunch(String name, String button, long windowNanos) {
            return sequence(name, new int[]{6, 2, 3}, button, windowNanos, 20);
        }

        /**
         * Half-Circle Forward ({@code 41236}).
         *
         * @param name   Aktionsname
         * @param button Auslösetaste
         * @return Spezifikation
         */
        public static MotionSpec halfCircleForward(String name, String button) {
            return halfCircleForward(name, button, 0L);
        }

        /**
         * Half-Circle Forward ({@code 41236}) mit explizitem Zeitfenster.
         *
         * @param name        Aktionsname
         * @param button      Auslösetaste
         * @param windowNanos Zeitfenster in ns
         * @return Spezifikation
         */
        public static MotionSpec halfCircleForward(String name, String button, long windowNanos) {
            return sequence(name, new int[]{4, 1, 2, 3, 6}, button, windowNanos, 30);
        }

        /**
         * Half-Circle Back ({@code 63214}).
         *
         * @param name   Aktionsname
         * @param button Auslösetaste
         * @return Spezifikation
         */
        public static MotionSpec halfCircleBack(String name, String button) {
            return halfCircleBack(name, button, 0L);
        }

        /**
         * Half-Circle Back ({@code 63214}) mit explizitem Zeitfenster.
         *
         * @param name        Aktionsname
         * @param button      Auslösetaste
         * @param windowNanos Zeitfenster in ns
         * @return Spezifikation
         */
        public static MotionSpec halfCircleBack(String name, String button, long windowNanos) {
            return sequence(name, new int[]{6, 3, 2, 1, 4}, button, windowNanos, 30);
        }

        /**
         * Charge-Motion (z. B. {@code 4~6}).
         *
         * @param name             Aktionsname
         * @param chargeDirection  Laderichtung ({@code 1..9}, nicht {@code 5})
         * @param releaseDirection Auslöserichtung ({@code 1..9}, nicht {@code 5})
         * @param minChargeNanos   Mindestladedauer in ns
         * @param button           Auslösetaste
         * @param windowNanos      Übergangs-Zeitfenster zwischen Laden und Auslösen in ns
         * @return Spezifikation
         */
        public static MotionSpec charge(String name, int chargeDirection, int releaseDirection, long minChargeNanos,
                                        String button, long windowNanos) {
            return new MotionSpec(name, new int[0], chargeDirection, releaseDirection, minChargeNanos, button,
                    windowNanos, 25);
        }

        /**
         * Allgemeine Sequenz-Motion.
         *
         * @param name        Aktionsname
         * @param directions  Numpad-Richtungsfolge
         * @param button      Auslösetaste (oder {@code null})
         * @param windowNanos Zeitfenster in ns ({@code <= 0} nutzt Profilstandard)
         * @param priority    Priorität
         * @return Spezifikation
         */
        public static MotionSpec sequence(String name, int[] directions, String button, long windowNanos,
                                          int priority) {
            return new MotionSpec(name, directions, 0, 0, 0L, button, windowNanos, priority);
        }
    }

    /**
     * Erkannte Motion mit Auslösezeitpunkt und Gesamtdauer der Sequenz.
     *
     * @param motionName       Name der erkannten Motion
     * @param triggerTimeNanos Zeitstempel des Auslöse-Ticks
     * @param elapsedNanos     Dauer vom ersten Sequenzschritt bis zur Auslösung
     */
    public record Match(String motionName, long triggerTimeNanos, long elapsedNanos) {
    }

    private record RegisteredSpec(MotionSpec spec, int order) {
    }

    private static final class TickEntry {
        int dirMask;
        long timestampNanos;
        final Set<String> heldButtons = new LinkedHashSet<>();
        final Set<String> justPressedButtons = new LinkedHashSet<>();
        final Map<String, Integer> releasedAfterTicks = new HashMap<>();
        final long[] chargeNanos = new long[10];
    }

    private final int capacity;
    private final TickEntry[] ring;
    private final List<RegisteredSpec> specs = new ArrayList<>();
    private final Set<String> lockedOut = new LinkedHashSet<>();
    private final Set<String> previousHeldButtons = new LinkedHashSet<>();
    private final Map<String, Integer> heldTicks = new HashMap<>();
    private final long[] activeChargeNanos = new long[10];
    private ToleranceProfile profile;
    private boolean facingRight = true;
    private long lastTimestampNanos = Long.MIN_VALUE;
    private int writeIndex;
    private int count;
    private int registrationCounter;

    /**
     * Erzeugt einen Matcher mit 64-Tick-Puffer und {@link ToleranceProfile#STRICT}.
     */
    public MotionInputMatcher() {
        this(DEFAULT_BUFFER_CAPACITY, ToleranceProfile.STRICT);
    }

    /**
     * Erzeugt einen Matcher mit 64-Tick-Puffer und wählbarem Profil.
     *
     * @param profile Toleranzprofil
     */
    public MotionInputMatcher(ToleranceProfile profile) {
        this(DEFAULT_BUFFER_CAPACITY, profile);
    }

    /**
     * Erzeugt einen Matcher mit wählbarer Puffergröße und Profil.
     *
     * @param capacity Ringpufferkapazität ({@code >= 8})
     * @param profile  Toleranzprofil
     */
    public MotionInputMatcher(int capacity, ToleranceProfile profile) {
        if (capacity < 8) {
            throw new IllegalArgumentException("capacity muss >= 8 sein: " + capacity);
        }
        this.capacity = capacity;
        this.profile = Objects.requireNonNull(profile, "profile");
        this.ring = new TickEntry[capacity];
        for (int i = 0; i < capacity; i++) {
            this.ring[i] = new TickEntry();
        }
    }

    /**
     * Registriert eine Motion-Spezifikation.
     *
     * @param spec Motion-Spezifikation
     * @return dieser Matcher
     */
    public MotionInputMatcher register(MotionSpec spec) {
        Objects.requireNonNull(spec, "spec");
        specs.add(new RegisteredSpec(spec, registrationCounter++));
        specs.sort((a, b) -> {
            int cmp = Integer.compare(b.spec().priority(), a.spec().priority());
            if (cmp != 0) {
                return cmp;
            }
            cmp = Integer.compare(b.spec().directions().length, a.spec().directions().length);
            if (cmp != 0) {
                return cmp;
            }
            return Integer.compare(a.order(), b.order());
        });
        return this;
    }

    /**
     * Sperrt eine Bewegung vorübergehend (z. B. „DP-Lockout“), damit die nächstrangige greift ({@code #2519}).
     *
     * @param motionName Name
     * @param locked     gesperrt
     */
    public void setLockout(String motionName, boolean locked) {
        if (locked) {
            lockedOut.add(motionName);
        } else {
            lockedOut.remove(motionName);
        }
    }

    /**
     * Aktualisiert das Toleranzprofil.
     *
     * @param profile neues Profil
     */
    public void setProfile(ToleranceProfile profile) {
        this.profile = Objects.requireNonNull(profile, "profile");
    }

    /**
     * Aktuelles Toleranzprofil.
     *
     * @return Profil
     */
    public ToleranceProfile profile() {
        return profile;
    }

    /**
     * Legt die Blickrichtung der Figur fest ({@code true} = nach rechts).
     *
     * @param facingRight {@code true} für rechts, {@code false} für links
     */
    public void setFacingRight(boolean facingRight) {
        this.facingRight = facingRight;
    }

    /**
     * Ob die Figur nach rechts blickt.
     *
     * @return {@code true} für rechts
     */
    public boolean isFacingRight() {
        return facingRight;
    }

    /**
     * Pufferkapazität in Ticks.
     *
     * @return Kapazität
     */
    public int bufferCapacity() {
        return capacity;
    }

    /**
     * Aktuell gepufferte Tick-Anzahl ({@code 0..capacity}).
     *
     * @return Anzahl
     */
    public int bufferedTicks() {
        return count;
    }

    /**
     * Leert den Ringpuffer und setzt laufende Charge-Zähler zurück.
     */
    public void reset() {
        writeIndex = 0;
        count = 0;
        lastTimestampNanos = Long.MIN_VALUE;
        previousHeldButtons.clear();
        heldTicks.clear();
        Arrays.fill(activeChargeNanos, 0L);
    }

    /**
     * Wandelt digitale Kardinalrichtungen in Numpad-Notation ({@code 1..9}, neutral {@code 5}) um.
     *
     * @param left  Links
     * @param right Rechts
     * @param down  Unten
     * @param up    Oben
     * @return Numpad-Richtung {@code 1..9}
     */
    public static int numpadFromCardinals(boolean left, boolean right, boolean down, boolean up) {
        int x = (right ? 1 : 0) - (left ? 1 : 0);
        int y = (up ? 1 : 0) - (down ? 1 : 0);
        return (y + 1) * 3 + (x + 2);
    }

    /**
     * Wandelt analoge Stick-Achsen in Numpad-Notation ({@code 1..9}, neutral {@code 5}) um.
     *
     * @param x        horizontale Achse ({@code -1..1})
     * @param y        vertikale Achse ({@code -1..1}, positiv = oben)
     * @param deadzone Schwellwert je Achse
     * @return Numpad-Richtung {@code 1..9}
     */
    public static int numpadFromAxes(float x, float y, float deadzone) {
        return numpadFromCardinals(x < -deadzone, x > deadzone, y < -deadzone, y > deadzone);
    }

    /**
     * Spiegelt eine Numpad-Richtung horizontal ({@code 1↔3, 4↔6, 7↔9}).
     *
     * @param dir Numpad-Richtung {@code 1..9}
     * @return gespiegelte Richtung
     */
    public static int mirrorHorizontal(int dir) {
        return switch (dir) {
            case 1 -> 3;
            case 3 -> 1;
            case 4 -> 6;
            case 6 -> 4;
            case 7 -> 9;
            case 9 -> 7;
            default -> dir;
        };
    }

    /**
     * Zeichnet einen Tick mit einer einzelnen Numpad-Richtung und optional einer gedrückten Taste auf.
     *
     * @param numpadDirection Numpad-Richtung {@code 1..9}
     * @param button          gedrückte Taste oder {@code null}
     * @param timestampNanos  monotoner Zeitstempel in Nanosekunden
     * @return erkannte Motion mit höchster Priorität oder leer
     */
    public Optional<Match> record(int numpadDirection, String button, long timestampNanos) {
        List<String> buttons = button == null ? List.of() : List.of(button);
        return record(numpadDirection, buttons, timestampNanos);
    }

    /**
     * Zeichnet einen Tick mit einer einzelnen Numpad-Richtung und allen gehaltenen Tasten auf.
     *
     * @param numpadDirection Numpad-Richtung {@code 1..9}
     * @param heldButtons     aktuell gehaltene Tasten
     * @param timestampNanos  monotoner Zeitstempel in Nanosekunden
     * @return erkannte Motion mit höchster Priorität oder leer
     */
    public Optional<Match> record(int numpadDirection, Collection<String> heldButtons, long timestampNanos) {
        if (numpadDirection < 1 || numpadDirection > 9) {
            throw new IllegalArgumentException("Ungültige Numpad-Richtung: " + numpadDirection);
        }
        return recordDirectionMask(1 << numpadDirection, heldButtons, timestampNanos);
    }

    /**
     * Zeichnet einen Übergangs-Tick mit zwei aktiven Numpad-Richtungen (z. B. {@code 23} als Übergang
     * {@code (2, 3)}) auf.
     *
     * @param dirA           erste Richtung {@code 1..9}
     * @param dirB           zweite Richtung {@code 1..9}
     * @param heldButtons    aktuell gehaltene Tasten
     * @param timestampNanos monotoner Zeitstempel in Nanosekunden
     * @return erkannte Motion mit höchster Priorität oder leer
     */
    public Optional<Match> recordTransition(int dirA, int dirB, Collection<String> heldButtons, long timestampNanos) {
        if (dirA < 1 || dirA > 9 || dirB < 1 || dirB > 9) {
            throw new IllegalArgumentException("Ungültige Numpad-Richtung: " + dirA + "/" + dirB);
        }
        return recordDirectionMask((1 << dirA) | (1 << dirB), heldButtons, timestampNanos);
    }

    /**
     * Zeichnet einen Tick mit beliebiger Richtungs-Bitmaske ({@code 1 << dir}) und gehaltenen Tasten auf.
     *
     * @param rawDirectionMask Richtungs-Bitmaske ({@code 1 << 1 .. 1 << 9})
     * @param heldButtons      aktuell gehaltene Tasten
     * @param timestampNanos   monotoner Zeitstempel in Nanosekunden
     * @return erkannte Motion mit höchster Priorität oder leer
     */
    public Optional<Match> recordDirectionMask(int rawDirectionMask, Collection<String> heldButtons,
                                               long timestampNanos) {
        Objects.requireNonNull(heldButtons, "heldButtons");
        if (lastTimestampNanos != Long.MIN_VALUE && timestampNanos < lastTimestampNanos) {
            throw new IllegalArgumentException("Zeitstempel nicht monoton: " + timestampNanos);
        }
        long dt = lastTimestampNanos == Long.MIN_VALUE ? 0L : timestampNanos - lastTimestampNanos;
        lastTimestampNanos = timestampNanos;

        int normalizedMask = normalizeMask(rawDirectionMask);
        updateChargeDurations(normalizedMask, dt);

        TickEntry slot = ring[writeIndex];
        slot.dirMask = normalizedMask;
        slot.timestampNanos = timestampNanos;
        slot.heldButtons.clear();
        slot.justPressedButtons.clear();
        for (String b : heldButtons) {
            if (b != null) {
                slot.heldButtons.add(b);
                if (!previousHeldButtons.contains(b)) {
                    slot.justPressedButtons.add(b);
                }
            }
        }
        slot.releasedAfterTicks.clear();
        for (String b : previousHeldButtons) {
            if (!slot.heldButtons.contains(b)) {
                slot.releasedAfterTicks.put(b, heldTicks.remove(b));
            }
        }
        for (String b : slot.heldButtons) {
            heldTicks.merge(b, 1, Integer::sum);
        }
        System.arraycopy(activeChargeNanos, 0, slot.chargeNanos, 0, activeChargeNanos.length);

        previousHeldButtons.clear();
        previousHeldButtons.addAll(slot.heldButtons);

        writeIndex = (writeIndex + 1) % capacity;
        if (count < capacity) {
            count++;
        }

        return evaluateLatest(slot);
    }

    private int normalizeMask(int rawMask) {
        if (facingRight) {
            return rawMask;
        }
        int mirrored = 0;
        for (int dir = 1; dir <= 9; dir++) {
            if ((rawMask & (1 << dir)) != 0) {
                mirrored |= 1 << mirrorHorizontal(dir);
            }
        }
        return mirrored;
    }

    private void updateChargeDurations(int dirMask, long dt) {
        for (int dir = 1; dir <= 9; dir++) {
            if (dir == 5) {
                continue;
            }
            if (matchesChargeDirection(dirMask, dir)) {
                activeChargeNanos[dir] += dt;
            } else {
                activeChargeNanos[dir] = 0L;
            }
        }
    }

    private boolean matchesChargeDirection(int dirMask, int chargeDir) {
        if ((dirMask & (1 << chargeDir)) != 0) {
            return true;
        }
        if (!profile.allowDiagonalCharge()) {
            return false;
        }
        return switch (chargeDir) {
            case 4 -> (dirMask & ((1 << 1) | (1 << 7))) != 0;
            case 6 -> (dirMask & ((1 << 3) | (1 << 9))) != 0;
            case 2 -> (dirMask & ((1 << 1) | (1 << 3))) != 0;
            case 8 -> (dirMask & ((1 << 7) | (1 << 9))) != 0;
            default -> false;
        };
    }

    private Optional<Match> evaluateLatest(TickEntry latest) {
        for (RegisteredSpec registered : specs) {
            MotionSpec spec = registered.spec();
            if (lockedOut.contains(spec.name())) {
                continue;
            }
            if (spec.button() != null && !latest.justPressedButtons.contains(spec.button())
                    && !releasedLongEnough(spec, latest)) {
                continue;
            }
            Optional<Match> match = spec.isCharge()
                    ? matchCharge(spec, latest.timestampNanos)
                    : matchSequence(spec, latest.timestampNanos);
            if (match.isPresent()) {
                return match;
            }
        }
        return Optional.empty();
    }

    private static boolean releasedLongEnough(MotionSpec spec, TickEntry latest) {
        Integer ticks = latest.releasedAfterTicks.get(spec.button());
        return spec.releaseTrigger() && ticks != null && ticks >= spec.minHeldTicks();
    }

    private Optional<Match> matchSequence(MotionSpec spec, long triggerTime) {
        int[] dirs = spec.directions();
        long window = spec.windowNanos() > 0 ? spec.windowNanos() : profile.defaultWindowNanos();
        int lastDir = dirs[dirs.length - 1];

        int startOffset = findLatestDirectionOffset(lastDir, triggerTime, profile.buttonBufferNanos());
        if (startOffset < 0) {
            return Optional.empty();
        }

        int step = dirs.length - 2;
        int lastMatchedDir = lastDir;
        int noise = 0;
        long firstStepTime = entryAtOffset(startOffset).timestampNanos;

        for (int offset = startOffset + 1; offset < count && step >= 0; offset++) {
            TickEntry entry = entryAtOffset(offset);
            if (triggerTime - entry.timestampNanos > window) {
                break;
            }
            int required = dirs[step];
            if ((entry.dirMask & (1 << required)) != 0) {
                lastMatchedDir = required;
                firstStepTime = entry.timestampNanos;
                step--;
                continue;
            }
            if ((entry.dirMask & (1 << lastMatchedDir)) != 0) {
                continue;
            }
            if (!profile.requireDiagonals() && isDiagonal(required) && step > 0) {
                int prior = dirs[step - 1];
                if ((entry.dirMask & (1 << prior)) != 0) {
                    lastMatchedDir = prior;
                    firstStepTime = entry.timestampNanos;
                    step -= 2;
                    continue;
                }
            }
            noise++;
            if (noise > profile.maxIntermediateNoise()) {
                return Optional.empty();
            }
        }

        if (step < 0 && triggerTime - firstStepTime <= window) {
            return Optional.of(new Match(spec.name(), triggerTime, triggerTime - firstStepTime));
        }
        return Optional.empty();
    }

    private Optional<Match> matchCharge(MotionSpec spec, long triggerTime) {
        long window = spec.windowNanos() > 0 ? spec.windowNanos() : profile.defaultWindowNanos();
        int releaseOffset = findLatestDirectionOffset(spec.releaseDirection(), triggerTime,
                profile.buttonBufferNanos());
        if (releaseOffset < 0) {
            return Optional.empty();
        }
        for (int offset = releaseOffset + 1; offset < count; offset++) {
            TickEntry entry = entryAtOffset(offset);
            if (triggerTime - entry.timestampNanos > window) {
                break;
            }
            if (entry.chargeNanos[spec.chargeDirection()] >= spec.minChargeNanos()) {
                return Optional.of(new Match(spec.name(), triggerTime, triggerTime - entry.timestampNanos));
            }
        }
        return Optional.empty();
    }

    private int findLatestDirectionOffset(int direction, long triggerTime, long maxButtonBufferNanos) {
        int bit = 1 << direction;
        for (int offset = 0; offset < count; offset++) {
            TickEntry entry = entryAtOffset(offset);
            if (triggerTime - entry.timestampNanos > maxButtonBufferNanos) {
                break;
            }
            if ((entry.dirMask & bit) != 0) {
                return offset;
            }
        }
        return -1;
    }

    private TickEntry entryAtOffset(int offsetFromLatest) {
        int idx = (writeIndex - 1 - offsetFromLatest + capacity) % capacity;
        return ring[idx];
    }

    private static boolean isDiagonal(int numpadDir) {
        return numpadDir == 1 || numpadDir == 3 || numpadDir == 7 || numpadDir == 9;
    }
}
