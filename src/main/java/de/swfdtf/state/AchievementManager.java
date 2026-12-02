package de.swfdtf.state;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Manages achievement definitions, persistent unlock status via {@link PersistentAccess},
 * toast notification queuing, and optional real-time unlock callbacks.
 *
 * <p>Thread-safe across gameplay, script runtime, and UI rendering threads. Duplicate
 * unlock requests for an already unlocked achievement are ignored so toast notifications
 * are never emitted more than once across sessions.</p>
 *
 * <p>{@code #4051}: zusätzlich inkrementelle Fortschrittszähler ({@link #registerCounter}, {@link #addProgress}),
 * sofortige Trigger-Bedingungen ({@link #registerTrigger}, {@link #evaluateTriggers}), Unlock-Zeitstempel
 * ({@link #unlockTime}) und eine account-weite Profil-Datei ({@link #attachProfile}), die unabhängig von
 * Save-Slots bestehen bleibt.</p>
 */
public class AchievementManager {

    /**
     * Immutable definition of a game achievement.
     *
     * @param id          unique achievement identifier (non-null, non-blank)
     * @param title       display title shown in UI and toast popups
     * @param description achievement description or unlock criteria
     * @param iconPath    relative asset path to the achievement icon
     * @param hidden      whether details should be concealed in UI until unlocked
     */
    public record AchievementDef(
            String id,
            String title,
            String description,
            String iconPath,
            boolean hidden
    ) {
        /**
         * Validates and normalizes achievement metadata fields.
         */
        public AchievementDef {
            Objects.requireNonNull(id, "id must not be null");
            if (id.isBlank()) {
                throw new IllegalArgumentException("achievement id must not be blank");
            }
            title = title != null ? title : id;
            description = description != null ? description : "";
            iconPath = iconPath != null ? iconPath : "";
        }
    }

    /**
     * Queued notification payload emitted when an achievement is newly unlocked.
     *
     * @param achievement metadata of the unlocked achievement
     * @param unlockedAt  UTC timestamp when the unlock occurred
     */
    public record AchievementToast(
            AchievementDef achievement,
            Instant unlockedAt
    ) {
        /**
         * Ensures toast payload integrity.
         */
        public AchievementToast {
            Objects.requireNonNull(achievement, "achievement must not be null");
            unlockedAt = unlockedAt != null ? unlockedAt : Instant.now();
        }
    }

    private final PersistentAccess persistentAccess;
    private final Map<String, AchievementDef> definitions = new LinkedHashMap<>();
    private final Deque<AchievementToast> toastQueue = new ArrayDeque<>();
    private Consumer<AchievementToast> onUnlockListener;
    private AchievementBackend backend = new AchievementBackend.OfflineAchievementBackend();
    private final Map<String, Long> counterTargets = new LinkedHashMap<>();
    private final Map<String, Long> counters = new LinkedHashMap<>();
    private final Map<String, BooleanSupplier> triggers = new LinkedHashMap<>();
    private final Map<String, Instant> unlockTimes = new LinkedHashMap<>();
    private AchievementProfileStore profile;

    /**
     * Creates an {@link AchievementManager} backed by the specified persistent store.
     *
     * @param persistentAccess cross-save persistent storage implementation
     */
    public AchievementManager(PersistentAccess persistentAccess) {
        this.persistentAccess = Objects.requireNonNull(persistentAccess, "persistentAccess must not be null");
    }

    /**
     * Attaches an optional external or offline {@link AchievementBackend} ({@code #0554}).
     *
     * @param backend backend implementation (null resets to offline default)
     */
    public synchronized void setBackend(AchievementBackend backend) {
        this.backend = backend != null ? backend : new AchievementBackend.OfflineAchievementBackend();
    }

    /**
     * Returns the currently configured {@link AchievementBackend}.
     *
     * @return active achievement backend
     */
    public synchronized AchievementBackend getBackend() {
        return backend;
    }

    /**
     * Registers or updates an achievement definition in declaration order.
     *
     * @param achievement achievement definition to register
     */
    public synchronized void register(AchievementDef achievement) {
        Objects.requireNonNull(achievement, "achievement must not be null");
        definitions.put(achievement.id(), achievement);
    }

    /**
     * Unlocks an achievement in {@link PersistentAccess}.
     *
     * <p>If the achievement was not previously unlocked, a new {@link AchievementToast}
     * is pushed onto the notification queue and the configured unlock listener (if any)
     * is invoked. Repeated calls for an already unlocked achievement are no-ops and
     * return {@code false}.</p>
     *
     * @param id achievement identifier
     * @return {@code true} if newly unlocked, {@code false} if already unlocked or invalid
     */
    public boolean unlock(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        AchievementToast toast;
        Consumer<AchievementToast> listenerSnapshot;
        AchievementBackend backendSnapshot;
        synchronized (this) {
            if (isUnlockedLocked(id)) {
                return false;
            }
            Instant now = Instant.now();
            if (profile != null) {
                profile.unlock(id, now);
            }
            persistentAccess.unlockAchievement(id);
            unlockTimes.put(id, now);
            AchievementDef def = definitions.get(id);
            if (def == null) {
                def = new AchievementDef(id, id, "", "", false);
            }
            toast = new AchievementToast(def, now);
            toastQueue.addLast(toast);
            listenerSnapshot = this.onUnlockListener;
            backendSnapshot = this.backend;
        }
        if (backendSnapshot != null && backendSnapshot.isAvailable()) {
            backendSnapshot.syncUnlock(id, toast.unlockedAt());
        }
        if (listenerSnapshot != null) {
            listenerSnapshot.accept(toast);
        }
        return true;
    }

    /**
     * Returns whether the given achievement is marked unlocked in {@link PersistentAccess}.
     *
     * @param id achievement identifier
     * @return {@code true} if unlocked
     */
    public synchronized boolean isUnlocked(String id) {
        return id != null && !id.isBlank() && isUnlockedLocked(id);
    }

    private boolean isUnlockedLocked(String id) {
        return (profile != null && profile.isUnlocked(id)) || persistentAccess.isAchievementUnlocked(id);
    }

    /**
     * Retrieves and removes the oldest pending {@link AchievementToast} from the queue.
     *
     * @return next toast notification, or {@link Optional#empty()} if the queue is empty
     */
    public synchronized Optional<AchievementToast> pollToast() {
        return Optional.ofNullable(toastQueue.pollFirst());
    }

    /**
     * Returns an immutable snapshot list of all registered achievements in registration order.
     *
     * @return list of registered achievement definitions
     */
    public synchronized List<AchievementDef> getAllAchievements() {
        return List.copyOf(definitions.values());
    }

    /**
     * Counts how many registered achievements are currently unlocked.
     *
     * @return unlocked registered achievement count
     */
    public synchronized int getUnlockedCount() {
        int count = 0;
        for (String id : definitions.keySet()) {
            if (isUnlockedLocked(id)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Returns the total number of registered achievements.
     *
     * @return total registered achievement count
     */
    public synchronized int getTotalCount() {
        return definitions.size();
    }

    /**
     * Sets or clears a listener notified immediately whenever an achievement is newly unlocked.
     *
     * @param listener consumer receiving the generated {@link AchievementToast}, or {@code null} to clear
     */
    public synchronized void setOnUnlockListener(Consumer<AchievementToast> listener) {
        this.onUnlockListener = listener;
    }

    /**
     * Bindet die account-weite Profil-Datei ({@code #4051}). Bereits im Profil freigeschaltete Achievements
     * gelten sofort als freigeschaltet (und werden nie erneut gemeldet), Fortschrittszähler werden geladen;
     * bisher nur im {@link PersistentAccess} stehende Unlocks werden ins Profil übernommen.
     *
     * @param store geöffnetes Profil
     */
    public synchronized void attachProfile(AchievementProfileStore store) {
        this.profile = Objects.requireNonNull(store, "store");
        for (String id : persistentAccess.getUnlockedAchievements()) {
            Instant at = unlockTimes.getOrDefault(id, Instant.now());
            profile.unlock(id, at);
        }
        for (String id : counterTargets.keySet()) {
            counters.put(id, profile.progress(id));
        }
    }

    /**
     * Registriert ein Zähler-Achievement, das beim Erreichen von {@code target} automatisch freigeschaltet wird.
     *
     * @param id     Achievement-ID
     * @param target Zielwert (&gt; 0)
     */
    public synchronized void registerCounter(String id, long target) {
        if (id == null || id.isBlank() || target <= 0) {
            throw new IllegalArgumentException("counter needs a non-blank id and a positive target");
        }
        counterTargets.put(id, target);
        counters.put(id, profile != null ? profile.progress(id) : 0L);
    }

    /**
     * Erhöht den Fortschrittszähler eines Achievements (im Profil persistiert) und schaltet es beim Erreichen
     * des Ziels frei. Bei bereits freigeschalteten Achievements ändert sich nichts.
     *
     * @param id    Achievement-ID (muss via {@link #registerCounter} registriert sein)
     * @param delta Zuwachs (&ge; 0)
     * @return Zählerstand nach dem Aufruf
     */
    public long addProgress(String id, long delta) {
        if (delta < 0) {
            throw new IllegalArgumentException("delta must not be negative");
        }
        boolean reached;
        long value;
        synchronized (this) {
            Long target = counterTargets.get(id);
            if (target == null) {
                throw new IllegalArgumentException("no counter registered for " + id);
            }
            value = counters.getOrDefault(id, 0L);
            if (isUnlockedLocked(id)) {
                return value;
            }
            value = Math.min(target, value + delta);
            counters.put(id, value);
            if (profile != null) {
                profile.setProgress(id, value);
            }
            reached = value >= target;
        }
        if (reached) {
            unlock(id);
        }
        return value;
    }

    /**
     * Aktueller Fortschrittszähler eines Achievements.
     *
     * @param id Achievement-ID
     * @return Zählerstand (0, wenn kein Zähler registriert)
     */
    public synchronized long getProgress(String id) {
        return counters.getOrDefault(id, 0L);
    }

    /**
     * Registriert eine sofortige Trigger-Bedingung: sobald sie bei {@link #evaluateTriggers()} {@code true}
     * liefert, wird das Achievement freigeschaltet.
     *
     * @param id        Achievement-ID
     * @param condition Bedingung (muss nebenwirkungsfrei und schnell sein)
     */
    public synchronized void registerTrigger(String id, BooleanSupplier condition) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("achievement id must not be blank");
        }
        triggers.put(id, Objects.requireNonNull(condition, "condition"));
    }

    /**
     * Wertet alle Trigger-Bedingungen noch nicht freigeschalteter Achievements aus.
     *
     * @return Anzahl der dabei neu freigeschalteten Achievements
     */
    public int evaluateTriggers() {
        List<String> candidates = new ArrayList<>();
        List<BooleanSupplier> conditions = new ArrayList<>();
        synchronized (this) {
            for (Map.Entry<String, BooleanSupplier> e : triggers.entrySet()) {
                if (!isUnlockedLocked(e.getKey())) {
                    candidates.add(e.getKey());
                    conditions.add(e.getValue());
                }
            }
        }
        int unlocked = 0;
        for (int i = 0; i < candidates.size(); i++) {
            if (conditions.get(i).getAsBoolean() && unlock(candidates.get(i))) {
                unlocked++;
            }
        }
        return unlocked;
    }

    /**
     * Zeitpunkt der Freischaltung (aus dem Profil, sonst aus dieser Sitzung).
     *
     * @param id Achievement-ID
     * @return Zeitstempel oder leer, wenn nicht (mit bekanntem Zeitpunkt) freigeschaltet
     */
    public synchronized Optional<Instant> unlockTime(String id) {
        if (profile != null) {
            Optional<Instant> fromProfile = profile.unlockTime(id);
            if (fromProfile.isPresent()) {
                return fromProfile;
            }
        }
        return Optional.ofNullable(unlockTimes.get(id));
    }
}
