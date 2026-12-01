package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Lokaler Mehrspieler-Slot-Router für bis zu vier Spieler ({@code P1..P4}) ({@code #2441}).
 *
 * <p>Ordnet physische Gamepads, geteilte Tastaturzonen und Touch-Profile dynamisch getrennten
 * {@link InputContext}-Instanzen mit eigenem {@link InputActionStack} zu, unterstützt Hot-Swap-Lobbys
 * und verhindert jegliches Cross-Talk zwischen Spielern.</p>
 */
@Deterministic
public final class PlayerSlotInputRouter {

    /** Maximal unterstützte Spieleranzahl. */
    public static final int MAX_PLAYERS = 4;

    /**
     * Spieler-Slot-Bezeichner ({@code P1..P4}).
     */
    public enum PlayerId {
        /** Spieler 1 ({@code "Player1"}). */
        P1(0, "Player1"),
        /** Spieler 2 ({@code "Player2"}). */
        P2(1, "Player2"),
        /** Spieler 3 ({@code "Player3"}). */
        P3(2, "Player3"),
        /** Spieler 4 ({@code "Player4"}). */
        P4(3, "Player4");

        private final int slotIndex;
        private final String displayName;

        PlayerId(int slotIndex, String displayName) {
            this.slotIndex = slotIndex;
            this.displayName = displayName;
        }

        /**
         * Nullbasierter Slot-Index {@code 0..3}.
         *
         * @return Slot-Index
         */
        public int slotIndex() {
            return slotIndex;
        }

        /**
         * Anzeigename ({@code "Player1"}..{@code "Player4"}).
         *
         * @return Anzeigename
         */
        public String displayName() {
            return displayName;
        }
    }

    /**
     * Physische oder logische Eingabequelle eines Spielers.
     */
    public sealed interface DeviceSource permits GamepadDevice, KeyboardZoneDevice, TouchProfileDevice {

        /**
         * Eindeutige Geräte-Kennung.
         *
         * @return Geräte-ID
         */
        String deviceId();
    }

    /**
     * Physisches Gamepad auf einem GLFW-Joystick-Slot.
     *
     * @param joystickId Joystick-Slot ({@code 0..}{@link InputManager#MAX_JOYSTICKS}{@code - 1})
     */
    public record GamepadDevice(int joystickId) implements DeviceSource {

        /**
         * Validiert den Joystick-Slot.
         *
         * @param joystickId Slot-Index
         */
        public GamepadDevice {
            if (joystickId < 0 || joystickId >= InputManager.MAX_JOYSTICKS) {
                throw new IllegalArgumentException("Ungültige joystickId: " + joystickId);
            }
        }

        @Override
        public String deviceId() {
            return "gamepad:" + joystickId;
        }
    }

    /**
     * Geteilte Tastaturzone mit eigener Join-Taste und isolierten Steuer-ID-Zuordnungen.
     *
     * @param zoneId           eindeutige Zonen-ID (z. B. {@code "wasd"} oder {@code "arrows"})
     * @param joinKey          GLFW-Tastencode zum Beitreten in der Lobby
     * @param controlToGlfwKey Zuordnung Steuer-ID → GLFW-Tastencode
     */
    public record KeyboardZoneDevice(String zoneId, int joinKey, Map<String, Integer> controlToGlfwKey)
            implements DeviceSource {

        /**
         * Validiert und kopiert die Tastenbelegung unveränderlich.
         *
         * @param zoneId           Zonen-ID
         * @param joinKey          Join-Taste
         * @param controlToGlfwKey Steuer-Zuordnung
         */
        public KeyboardZoneDevice {
            Objects.requireNonNull(zoneId, "zoneId");
            if (zoneId.isBlank()) {
                throw new IllegalArgumentException("zoneId darf nicht leer sein");
            }
            Objects.requireNonNull(controlToGlfwKey, "controlToGlfwKey");
            controlToGlfwKey = Collections.unmodifiableMap(new LinkedHashMap<>(controlToGlfwKey));
        }

        @Override
        public String deviceId() {
            return "keyboard:" + zoneId;
        }

        /**
         * Standard-WASD-Zone (Join per {@code Space}, Richtungen {@code W/A/S/D}, Bestätigen {@code F}).
         *
         * @return WASD-Tastaturzone
         */
        public static KeyboardZoneDevice wasdZone() {
            Map<String, Integer> keys = new LinkedHashMap<>();
            keys.put("move_up", GLFW.GLFW_KEY_W);
            keys.put("move_down", GLFW.GLFW_KEY_S);
            keys.put("move_left", GLFW.GLFW_KEY_A);
            keys.put("move_right", GLFW.GLFW_KEY_D);
            keys.put("confirm", GLFW.GLFW_KEY_F);
            keys.put("cancel", GLFW.GLFW_KEY_Q);
            return new KeyboardZoneDevice("wasd", GLFW.GLFW_KEY_SPACE, keys);
        }

        /**
         * Standard-Pfeiltasten-Zone (Join per {@code Enter}, Richtungen Pfeiltasten, Bestätigen {@code Right Shift}).
         *
         * @return Pfeiltasten-Zone
         */
        public static KeyboardZoneDevice arrowZone() {
            Map<String, Integer> keys = new LinkedHashMap<>();
            keys.put("move_up", GLFW.GLFW_KEY_UP);
            keys.put("move_down", GLFW.GLFW_KEY_DOWN);
            keys.put("move_left", GLFW.GLFW_KEY_LEFT);
            keys.put("move_right", GLFW.GLFW_KEY_RIGHT);
            keys.put("confirm", GLFW.GLFW_KEY_RIGHT_SHIFT);
            keys.put("cancel", GLFW.GLFW_KEY_RIGHT_CONTROL);
            return new KeyboardZoneDevice("arrows", GLFW.GLFW_KEY_ENTER, keys);
        }
    }

    /**
     * Virtuelles Touch-Profil (z. B. Splitscreen-Touch-Bereich auf Tablets).
     *
     * @param profileId   eindeutige Profil-ID
     * @param joinControl Steuer-ID, die in diesem Touch-Profil den Lobby-Beitritt auslöst
     */
    public record TouchProfileDevice(String profileId, String joinControl) implements DeviceSource {

        /**
         * Validiert die Profil-Parameter.
         *
         * @param profileId   Profil-ID
         * @param joinControl Join-Steuer-ID
         */
        public TouchProfileDevice {
            Objects.requireNonNull(profileId, "profileId");
            Objects.requireNonNull(joinControl, "joinControl");
            if (profileId.isBlank() || joinControl.isBlank()) {
                throw new IllegalArgumentException("profileId und joinControl dürfen nicht leer sein");
            }
        }

        @Override
        public String deviceId() {
            return "touch:" + profileId;
        }
    }

    /**
     * Art eines Slot-Lebenszyklusereignisses.
     */
    public enum SlotEventKind {
        /** Gerät ist einem freien Slot beigetreten. */
        JOINED,
        /** Slot wurde explizit freigegeben. */
        LEFT,
        /** Verbundenes Gerät wurde getrennt (Slot bleibt für Hot-Swap reserviert). */
        DISCONNECTED,
        /** Getrenntes Gerät hat sich erneut verbunden. */
        RECONNECTED,
        /** Neues Gerät hat per Hot-Swap einen getrennten Slot übernommen. */
        REASSIGNED,
        /** Zwei Spieler-Slots wurden getauscht. */
        SWAPPED
    }

    /**
     * Benachrichtigungsereignis bei Slot-Änderungen.
     *
     * @param kind     Ereignisart
     * @param playerId betroffener Spieler-Slot
     * @param device   beteiligte Eingabequelle
     */
    public record SlotEvent(SlotEventKind kind, PlayerId playerId, DeviceSource device) {
    }

    /**
     * Listener für Slot-Zuweisungen, Trennungen und Hot-Swap-Ereignisse.
     */
    @FunctionalInterface
    public interface SlotChangeListener {

        /**
         * Wird bei jeder Änderung einer Spieler-Zuordnung aufgerufen.
         *
         * @param event Ereignisdetails
         */
        void onSlotChanged(SlotEvent event);
    }

    /**
     * Isolierter Eingabekontext genau eines zugewiesenen Spielers ({@code P1..P4}).
     */
    public static final class InputContext {

        private final PlayerId playerId;
        private final InputActionStack actionStack = new InputActionStack();
        private DeviceSource device;
        private boolean connected = true;
        private InputActionStack.Resolution lastResolution =
                new InputActionStack.Resolution(Map.of(), List.of(), java.util.Set.of());

        private InputContext(PlayerId playerId, DeviceSource device) {
            this.playerId = playerId;
            this.device = device;
        }

        /**
         * Zugehöriger Spieler-Slot.
         *
         * @return Spieler-ID
         */
        public PlayerId playerId() {
            return playerId;
        }

        /**
         * Aktuell gebundene Eingabequelle.
         *
         * @return Gerät
         */
        public DeviceSource device() {
            return device;
        }

        /**
         * Ob das gebundene Gerät derzeit aktiv verbunden ist.
         *
         * @return {@code true}, wenn verbunden
         */
        public boolean isConnected() {
            return connected;
        }

        /**
         * Isolierter {@link InputActionStack} dieses Spielers.
         *
         * @return Action-Stack
         */
        public InputActionStack actionStack() {
            return actionStack;
        }

        /**
         * Fügt diesem Spieler ein {@link InputActionSet} hinzu.
         *
         * @param set Action-Set
         */
        public void pushActionSet(InputActionSet set) {
            actionStack.pushSet(set);
        }

        /**
         * Entfernt das oberste {@link InputActionSet} dieses Spielers.
         *
         * @return entferntes Set
         */
        public InputActionSet popActionSet() {
            return actionStack.popSet();
        }

        /**
         * Aktiviert einen {@link InputActionLayer} ausschließlich für diesen Spieler.
         *
         * @param layer Action-Layer
         */
        public void enableActionLayer(InputActionLayer layer) {
            actionStack.enableLayer(layer);
        }

        /**
         * Deaktiviert einen {@link InputActionLayer} dieses Spielers.
         *
         * @param name Layer-Name
         * @return {@code true}, wenn aktiv war
         */
        public boolean disableActionLayer(String name) {
            return actionStack.disableLayer(name);
        }

        /**
         * Letztes Auflösungsergebnis dieses Spielers.
         *
         * @return letzte {@link InputActionStack.Resolution}
         */
        public InputActionStack.Resolution lastResolution() {
            return lastResolution;
        }

        /**
         * Ob eine Aktion dieses Spielers im letzten Update aktiv war.
         *
         * @param action Aktionsname
         * @return {@code true}, wenn aktiv
         */
        public boolean isActionActive(String action) {
            return lastResolution.isActive(action);
        }

        /**
         * Ob eine Aktion dieses Spielers im letzten Update frisch ausgelöst wurde.
         *
         * @param action Aktionsname
         * @return {@code true}, wenn gerade gedrückt
         */
        public boolean wasActionJustPressed(String action) {
            return lastResolution.justPressed(action);
        }

        /**
         * Aufgelöster Steuerwert einer Aktion dieses Spielers.
         *
         * @param action Aktionsname
         * @return Wert (0, wenn inaktiv/nicht definiert)
         */
        public float actionValue(String action) {
            return lastResolution.value(action);
        }

        private void setDevice(DeviceSource device) {
            this.device = Objects.requireNonNull(device, "device");
        }

        private void setConnected(boolean connected) {
            this.connected = connected;
        }

        private void resolve(InputActionStack.ControlReader reader) {
            this.lastResolution = actionStack.resolve(reader);
        }
    }

    private final Map<PlayerId, InputContext> slots = new EnumMap<>(PlayerId.class);
    private final Map<String, DeviceSource> deviceById = new LinkedHashMap<>();
    private final Map<String, KeyboardZoneDevice> keyboardZones = new LinkedHashMap<>();
    private final Map<String, TouchProfileDevice> touchProfiles = new LinkedHashMap<>();
    private final Map<String, Map<String, Float>> touchValues = new LinkedHashMap<>();
    private final Map<String, Boolean> previousJoinState = new LinkedHashMap<>();
    private final List<SlotChangeListener> listeners = new ArrayList<>();

    private int joinGamepadButton = GLFW.GLFW_GAMEPAD_BUTTON_START;
    private boolean hotSwapReclaimEnabled = true;
    private Supplier<InputActionSet> defaultActionSetSupplier;

    /**
     * Erzeugt einen neuen Router für bis zu vier lokale Spieler.
     */
    public PlayerSlotInputRouter() {
    }

    /**
     * Legt die Gamepad-Join-Taste fest (Standard {@link GLFW#GLFW_GAMEPAD_BUTTON_START}).
     *
     * @param glfwGamepadButton GLFW-Gamepad-Tastencode
     */
    public void setJoinGamepadButton(int glfwGamepadButton) {
        if (glfwGamepadButton < 0 || glfwGamepadButton >= InputManager.GAMEPAD_BUTTON_COUNT) {
            throw new IllegalArgumentException("Ungültiger Gamepad-Button: " + glfwGamepadButton);
        }
        this.joinGamepadButton = glfwGamepadButton;
    }

    /**
     * Aktiviert oder deaktiviert die Hot-Swap-Übernahme getrennter Slots durch neu beitretende Geräte.
     *
     * @param enabled {@code true} für Hot-Swap-Übernahme (Standard)
     */
    public void setHotSwapReclaimEnabled(boolean enabled) {
        this.hotSwapReclaimEnabled = enabled;
    }

    /**
     * Setzt eine optionale Fabrik für das initiale {@link InputActionSet} neu beitretender Spieler.
     *
     * @param supplier Lieferant oder {@code null}
     */
    public void setDefaultActionSetSupplier(Supplier<InputActionSet> supplier) {
        this.defaultActionSetSupplier = supplier;
    }

    /**
     * Registriert eine geteilte Tastaturzone für Lobby-Beitritte und Eingabe-Routing.
     *
     * @param zone Tastaturzone
     * @return dieser Router
     */
    public PlayerSlotInputRouter registerKeyboardZone(KeyboardZoneDevice zone) {
        Objects.requireNonNull(zone, "zone");
        keyboardZones.put(zone.zoneId(), zone);
        return this;
    }

    /**
     * Registriert ein Touch-Profil für Lobby-Beitritte und Eingabe-Routing.
     *
     * @param profile Touch-Profil
     * @return dieser Router
     */
    public PlayerSlotInputRouter registerTouchProfile(TouchProfileDevice profile) {
        Objects.requireNonNull(profile, "profile");
        touchProfiles.put(profile.profileId(), profile);
        touchValues.computeIfAbsent(profile.profileId(), ignored -> new LinkedHashMap<>());
        return this;
    }

    /**
     * Setzt einen virtuellen Touch-Steuerwert innerhalb eines isolierten Touch-Profils.
     *
     * @param profileId Profil-ID
     * @param controlId Steuer-ID
     * @param value     Wert ({@code 0..1} bzw. {@code -1..1})
     */
    public void setTouchControl(String profileId, String controlId, float value) {
        Objects.requireNonNull(profileId, "profileId");
        Objects.requireNonNull(controlId, "controlId");
        touchValues.computeIfAbsent(profileId, ignored -> new LinkedHashMap<>()).put(controlId, value);
    }

    /**
     * Setzt alle Touch-Steuerwerte eines Profils auf Neutral zurück.
     *
     * @param profileId Profil-ID
     */
    public void clearTouchControls(String profileId) {
        Map<String, Float> map = touchValues.get(profileId);
        if (map != null) {
            map.clear();
        }
    }

    /**
     * Registriert einen Listener für Slot-Ereignisse.
     *
     * @param listener Listener
     */
    public void addSlotChangeListener(SlotChangeListener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Prüft alle verbundenen Gamepads, registrierten Tastaturzonen und Touch-Profile auf frische Join-Signale
     * und weist beitretenden Geräten freie (bzw. per Hot-Swap getrennte) Slots {@code P1..P4} zu.
     *
     * @param input aktueller {@link InputManager}
     * @return Liste neu zugewiesener oder übernommener {@link PlayerId}s in Beitrittsreihenfolge
     */
    public List<PlayerId> pollLobbyJoin(InputManager input) {
        Objects.requireNonNull(input, "input");
        List<PlayerId> assigned = new ArrayList<>();

        for (int jid = 0; jid < InputManager.MAX_JOYSTICKS; jid++) {
            GamepadDevice device = new GamepadDevice(jid);
            boolean pressed = input.isGamepadConnected(jid) && input.isGamepadButtonDown(jid, joinGamepadButton);
            if (isJoinEdge(device.deviceId(), pressed)) {
                joinOrReclaim(device).ifPresent(assigned::add);
            }
        }

        for (KeyboardZoneDevice zone : keyboardZones.values()) {
            boolean pressed = input.isKeyDown(zone.joinKey());
            if (isJoinEdge(zone.deviceId(), pressed)) {
                joinOrReclaim(zone).ifPresent(assigned::add);
            }
        }

        for (TouchProfileDevice profile : touchProfiles.values()) {
            Map<String, Float> values = touchValues.get(profile.profileId());
            boolean pressed = values != null && Math.abs(values.getOrDefault(profile.joinControl(), 0.0f)) >= 0.5f;
            if (isJoinEdge(profile.deviceId(), pressed)) {
                joinOrReclaim(profile).ifPresent(assigned::add);
            }
        }

        return assigned;
    }

    /**
     * Ordnet ein Gerät explizit einem Spieler-Slot zu und legt eine neue {@link InputContext}-Instanz an.
     *
     * @param playerId Ziel-Slot
     * @param device   Eingabequelle
     * @return angelegter oder aktualisierter {@link InputContext}
     */
    public InputContext assign(PlayerId playerId, DeviceSource device) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(device, "device");
        PlayerId previousOwner = findPlayerByDeviceId(device.deviceId());
        if (previousOwner != null && previousOwner != playerId) {
            unassign(previousOwner);
        }
        InputContext existing = slots.get(playerId);
        if (existing != null) {
            deviceById.remove(existing.device().deviceId());
        }
        InputContext context = new InputContext(playerId, device);
        applyDefaultActionSet(context);
        slots.put(playerId, context);
        deviceById.put(device.deviceId(), device);
        notifyListeners(new SlotEvent(SlotEventKind.JOINED, playerId, device));
        return context;
    }

    /**
     * Gibt einen belegten Spieler-Slot frei.
     *
     * @param playerId Spieler-Slot
     * @return {@code true}, wenn der Slot belegt war
     */
    public boolean unassign(PlayerId playerId) {
        InputContext removed = slots.remove(playerId);
        if (removed == null) {
            return false;
        }
        deviceById.remove(removed.device().deviceId());
        notifyListeners(new SlotEvent(SlotEventKind.LEFT, playerId, removed.device()));
        return true;
    }

    /**
     * Tauscht die gebundenen Eingabegeräte zweier Spieler-Slots.
     *
     * @param a erster Slot
     * @param b zweiter Slot
     * @return {@code true}, wenn mindestens ein Slot belegt war und getauscht wurde
     */
    public boolean swapPlayers(PlayerId a, PlayerId b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (a == b) {
            return false;
        }
        InputContext ctxA = slots.get(a);
        InputContext ctxB = slots.get(b);
        if (ctxA == null && ctxB == null) {
            return false;
        }
        if (ctxA != null && ctxB != null) {
            DeviceSource devA = ctxA.device();
            DeviceSource devB = ctxB.device();
            ctxA.setDevice(devB);
            ctxB.setDevice(devA);
            boolean connA = ctxA.isConnected();
            ctxA.setConnected(ctxB.isConnected());
            ctxB.setConnected(connA);
            notifyListeners(new SlotEvent(SlotEventKind.SWAPPED, a, devB));
            notifyListeners(new SlotEvent(SlotEventKind.SWAPPED, b, devA));
            return true;
        }
        InputContext active = ctxA != null ? ctxA : ctxB;
        PlayerId from = ctxA != null ? a : b;
        PlayerId to = ctxA != null ? b : a;
        slots.remove(from);
        InputContext moved = new InputContext(to, active.device());
        moved.setConnected(active.isConnected());
        for (InputActionContext iac : active.actionStack().effectiveContexts()) {
            if (iac instanceof InputActionSet set) {
                moved.pushActionSet(set);
            }
        }
        slots.put(to, moved);
        notifyListeners(new SlotEvent(SlotEventKind.SWAPPED, to, moved.device()));
        return true;
    }

    /**
     * Aktualisiert Verbindungszustände und löst den {@link InputActionStack} jedes Spielers strikt isoliert auf.
     *
     * @param input aktueller {@link InputManager}
     */
    public void update(InputManager input) {
        Objects.requireNonNull(input, "input");
        for (PlayerId id : PlayerId.values()) {
            InputContext ctx = slots.get(id);
            if (ctx == null) {
                continue;
            }
            boolean present = isDevicePresent(input, ctx.device());
            if (present != ctx.isConnected()) {
                ctx.setConnected(present);
                notifyListeners(new SlotEvent(
                        present ? SlotEventKind.RECONNECTED : SlotEventKind.DISCONNECTED,
                        id,
                        ctx.device()));
            }
            ctx.resolve(createIsolatedReader(input, ctx));
        }
    }

    /**
     * Liefert den {@link InputContext} eines Spielers.
     *
     * @param playerId Spieler-Slot
     * @return Kontext oder leer
     */
    public Optional<InputContext> context(PlayerId playerId) {
        return Optional.ofNullable(slots.get(playerId));
    }

    /**
     * Sucht den Spieler-Slot eines bestimmten Geräts.
     *
     * @param device Eingabequelle
     * @return zugewiesener Spieler-Slot oder leer
     */
    public Optional<PlayerId> playerForDevice(DeviceSource device) {
        Objects.requireNonNull(device, "device");
        return Optional.ofNullable(findPlayerByDeviceId(device.deviceId()));
    }

    /**
     * Unveränderliche Sicht auf alle belegten Spieler-Slots.
     *
     * @return Zuordnung {@link PlayerId} → {@link InputContext}
     */
    public Map<PlayerId, InputContext> assignedContexts() {
        return Collections.unmodifiableMap(new EnumMap<>(slots));
    }

    /**
     * Anzahl aktuell belegter Spieler-Slots.
     *
     * @return Anzahl {@code 0..4}
     */
    public int assignedCount() {
        return slots.size();
    }

    private Optional<PlayerId> joinOrReclaim(DeviceSource device) {
        if (findPlayerByDeviceId(device.deviceId()) != null) {
            return Optional.empty();
        }
        if (hotSwapReclaimEnabled) {
            for (PlayerId id : PlayerId.values()) {
                InputContext existing = slots.get(id);
                if (existing != null && !existing.isConnected()) {
                    deviceById.remove(existing.device().deviceId());
                    existing.setDevice(device);
                    existing.setConnected(true);
                    deviceById.put(device.deviceId(), device);
                    notifyListeners(new SlotEvent(SlotEventKind.REASSIGNED, id, device));
                    return Optional.of(id);
                }
            }
        }
        for (PlayerId id : PlayerId.values()) {
            if (!slots.containsKey(id)) {
                InputContext created = new InputContext(id, device);
                applyDefaultActionSet(created);
                slots.put(id, created);
                deviceById.put(device.deviceId(), device);
                notifyListeners(new SlotEvent(SlotEventKind.JOINED, id, device));
                return Optional.of(id);
            }
        }
        return Optional.empty();
    }

    private void applyDefaultActionSet(InputContext context) {
        if (defaultActionSetSupplier != null) {
            InputActionSet set = defaultActionSetSupplier.get();
            if (set != null) {
                context.pushActionSet(set);
            }
        }
    }

    private boolean isJoinEdge(String deviceId, boolean pressed) {
        boolean prev = Boolean.TRUE.equals(previousJoinState.get(deviceId));
        previousJoinState.put(deviceId, pressed);
        return pressed && !prev;
    }

    private PlayerId findPlayerByDeviceId(String deviceId) {
        for (PlayerId id : PlayerId.values()) {
            InputContext ctx = slots.get(id);
            if (ctx != null && ctx.device().deviceId().equals(deviceId)) {
                return id;
            }
        }
        return null;
    }

    private static boolean isDevicePresent(InputManager input, DeviceSource device) {
        return switch (device) {
            case GamepadDevice g -> input.isGamepadConnected(g.joystickId());
            case KeyboardZoneDevice k -> true;
            case TouchProfileDevice t -> true;
        };
    }

    private InputActionStack.ControlReader createIsolatedReader(InputManager input, InputContext ctx) {
        if (!ctx.isConnected()) {
            return controlId -> 0.0f;
        }
        return switch (ctx.device()) {
            case GamepadDevice g -> controlId -> readGamepadControl(input, g.joystickId(), controlId);
            case KeyboardZoneDevice k -> controlId -> readKeyboardZoneControl(input, k, controlId);
            case TouchProfileDevice t -> controlId -> readTouchControl(t.profileId(), controlId);
        };
    }

    private static float readGamepadControl(InputManager input, int joystickId, String controlId) {
        int colon = controlId.indexOf(':');
        if (colon < 0) {
            return 0.0f;
        }
        int code;
        try {
            code = Integer.parseInt(controlId.substring(colon + 1));
        } catch (NumberFormatException ex) {
            return 0.0f;
        }
        return switch (controlId.substring(0, colon)) {
            case "pad" -> input.isGamepadButtonDown(joystickId, code) ? 1.0f : 0.0f;
            case "axis" -> input.getGamepadAxis(joystickId, code);
            case "axis+" -> Math.max(0.0f, input.getGamepadAxis(joystickId, code));
            case "axis-" -> Math.max(0.0f, -input.getGamepadAxis(joystickId, code));
            default -> 0.0f;
        };
    }

    private static float readKeyboardZoneControl(InputManager input, KeyboardZoneDevice zone, String controlId) {
        Integer mapped = zone.controlToGlfwKey().get(controlId);
        if (mapped != null) {
            return input.isKeyDown(mapped) ? 1.0f : 0.0f;
        }
        if (controlId.startsWith("key:")) {
            try {
                int code = Integer.parseInt(controlId.substring(4));
                if (zone.controlToGlfwKey().containsValue(code) || zone.joinKey() == code) {
                    return input.isKeyDown(code) ? 1.0f : 0.0f;
                }
            } catch (NumberFormatException ignored) {
                return 0.0f;
            }
        }
        return 0.0f;
    }

    private float readTouchControl(String profileId, String controlId) {
        Map<String, Float> map = touchValues.get(profileId);
        return map == null ? 0.0f : map.getOrDefault(controlId, 0.0f);
    }

    private void notifyListeners(SlotEvent event) {
        for (SlotChangeListener listener : listeners) {
            listener.onSlotChanged(event);
        }
    }
}
