package de.swfdtf.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Deterministischer Tap-, Hold- und Double-Tap-Multiplexer pro Input-Kontext ({@code #2443}).
 *
 * <p>Erlaubt es, einer Taste innerhalb eines benannten Input-Kontexts bis zu drei getrennte Aktionen
 * ({@code ShortTap}, {@code Hold > 220 ms}, {@code DoubleTap < 260 ms}) zuzuordnen. Bei Loslassen vor der
 * Hold-Schwelle wird der Hold-Pfad sauber abgebrochen.</p>
 */
@Deterministic
public final class MultiTriggerInputNode {

    /** Standard-Hold-Schwelle: 220 ms ({@code elapsed > 220 ms}). */
    public static final long DEFAULT_HOLD_THRESHOLD_NANOS = 220_000_000L;

    /** Standard-Double-Tap-Fenster: 260 ms ({@code secondPress - firstPress < 260 ms}). */
    public static final long DEFAULT_DOUBLE_TAP_WINDOW_NANOS = 260_000_000L;

    /** Standard-Kontextname für einfache Einzelkonfigurationen. */
    public static final String DEFAULT_CONTEXT = "default";

    /** Standard-Steuer-ID für Einzel-Tasten-Überladungen. */
    public static final String DEFAULT_CONTROL = "default";

    /**
     * Ausgelöster Aktionspfad.
     */
    public enum TriggerKind {
        /** Kurzes Tippen nach Ablauf/ohne Double-Tap-Fenster. */
        SHORT_TAP,
        /** Gehaltene Eingabe über die Hold-Schwelle hinaus. */
        HOLD,
        /** Zweiter Druck innerhalb des Double-Tap-Fensters. */
        DOUBLE_TAP
    }

    /**
     * Zustand des deterministischen Zustandsautomaten pro Taste.
     */
    public enum State {
        /** Ruhezustand, Taste unbetätigt. */
        IDLE,
        /** Erster Druck aktiv, Warten auf Hold-Schwelle oder Loslassen. */
        PRESSED_FIRST,
        /** Hold wurde ausgelöst, Taste wird noch gehalten. */
        HOLDING,
        /** Erster Tap wurde losgelassen; warte auf zweiten Druck bis Fensterende. */
        AWAITING_SECOND_TAP,
        /** Zweiter Druck aktiv nach bereits ausgelöstem Double-Tap. */
        PRESSED_SECOND
    }

    /**
     * Aktionsbelegung für bis zu drei Auslösepfade einer Taste.
     *
     * @param shortTapAction      Aktion für kurzes Tippen (oder {@code null})
     * @param holdAction          Aktion für langes Halten (oder {@code null})
     * @param doubleTapAction     Aktion für Doppeltipp (oder {@code null})
     * @param holdThresholdNanos  Hold-Schwelle in Nanosekunden ({@code > 0})
     * @param doubleTapWindowNanos Double-Tap-Fenster in Nanosekunden ({@code > 0})
     */
    public record Binding(String shortTapAction, String holdAction, String doubleTapAction,
                          long holdThresholdNanos, long doubleTapWindowNanos) {

        /**
         * Validiert Schwellwerte und Aktionen.
         *
         * @param shortTapAction       ShortTap-Aktion
         * @param holdAction           Hold-Aktion
         * @param doubleTapAction      DoubleTap-Aktion
         * @param holdThresholdNanos   Hold-Schwelle in ns
         * @param doubleTapWindowNanos DoubleTap-Fenster in ns
         */
        public Binding {
            if (shortTapAction == null && holdAction == null && doubleTapAction == null) {
                throw new IllegalArgumentException("Mindestens eine Aktion muss belegt sein");
            }
            if (holdThresholdNanos <= 0L || doubleTapWindowNanos <= 0L) {
                throw new IllegalArgumentException("Schwellenwerte müssen > 0 sein");
            }
        }

        /**
         * Erzeugt eine Belegung mit Standard-Schwellen (220 ms Hold / 260 ms Double-Tap).
         *
         * @param shortTapAction  ShortTap-Aktion (oder {@code null})
         * @param holdAction      Hold-Aktion (oder {@code null})
         * @param doubleTapAction DoubleTap-Aktion (oder {@code null})
         * @return Belegung
         */
        public static Binding of(String shortTapAction, String holdAction, String doubleTapAction) {
            return new Binding(shortTapAction, holdAction, doubleTapAction,
                    DEFAULT_HOLD_THRESHOLD_NANOS, DEFAULT_DOUBLE_TAP_WINDOW_NANOS);
        }
    }

    /**
     * Ausgelöstes Multiplexer-Ereignis.
     *
     * @param context        aktiver Input-Kontext
     * @param controlId      Steuer-ID
     * @param kind           ausgelöster Pfad
     * @param action         Aktionsname aus dem {@link Binding}
     * @param timestampNanos Zeitstempel der Auslösung in Nanosekunden
     */
    public record TriggerEvent(String context, String controlId, TriggerKind kind, String action,
                               long timestampNanos) {
    }

    private static final class Channel {
        State state = State.IDLE;
        long firstPressNanos;
    }

    private final Map<String, Map<String, Binding>> bindingsByContext = new LinkedHashMap<>();
    private final Map<String, Channel> channels = new LinkedHashMap<>();
    private String activeContext = DEFAULT_CONTEXT;
    private long lastTimestampNanos = Long.MIN_VALUE;

    /**
     * Erzeugt einen leeren Multiplexer mit aktivem Standard-Kontext {@code "default"}.
     */
    public MultiTriggerInputNode() {
    }

    /**
     * Erzeugt einen Multiplexer mit einer Standardbelegung für {@code "default"} / {@code "default"}.
     *
     * @param defaultBinding Standardbelegung
     */
    public MultiTriggerInputNode(Binding defaultBinding) {
        bind(DEFAULT_CONTEXT, DEFAULT_CONTROL, defaultBinding);
    }

    /**
     * Registriert eine Tastenbelegung für einen bestimmten Input-Kontext.
     *
     * @param context   Kontextname
     * @param controlId Steuer-ID
     * @param binding   Aktionsbelegung
     * @return dieser Multiplexer
     */
    public MultiTriggerInputNode bind(String context, String controlId, Binding binding) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(controlId, "controlId");
        Objects.requireNonNull(binding, "binding");
        bindingsByContext.computeIfAbsent(context, ignored -> new LinkedHashMap<>()).put(controlId, binding);
        return this;
    }

    /**
     * Wechselt den aktiven Input-Kontext und setzt laufende Zustandsautomaten sauber auf {@link State#IDLE} zurück.
     *
     * @param context neuer Kontextname
     */
    public void setActiveContext(String context) {
        Objects.requireNonNull(context, "context");
        if (!this.activeContext.equals(context)) {
            this.activeContext = context;
            reset();
        }
    }

    /**
     * Aktiver Input-Kontext.
     *
     * @return Kontextname
     */
    public String activeContext() {
        return activeContext;
    }

    /**
     * Setzt die Zustände aller Steuer-Kanäle auf {@link State#IDLE} zurück.
     */
    public void reset() {
        for (Channel ch : channels.values()) {
            ch.state = State.IDLE;
            ch.firstPressNanos = 0L;
        }
    }

    /**
     * Verarbeitet einen Tastendruck auf {@link #DEFAULT_CONTROL}.
     *
     * @param timestampNanos monotoner Zeitstempel in Nanosekunden
     * @return ausgelöste Ereignisse
     */
    public List<TriggerEvent> press(long timestampNanos) {
        return press(DEFAULT_CONTROL, timestampNanos);
    }

    /**
     * Verarbeitet einen Tastendruck auf einer bestimmten Steuer-ID.
     *
     * @param controlId      Steuer-ID
     * @param timestampNanos monotoner Zeitstempel in Nanosekunden
     * @return ausgelöste Ereignisse
     */
    public List<TriggerEvent> press(String controlId, long timestampNanos) {
        Objects.requireNonNull(controlId, "controlId");
        validateMonotonic(timestampNanos);
        List<TriggerEvent> out = new ArrayList<>();
        Binding binding = bindingFor(controlId);
        if (binding == null) {
            return out;
        }
        Channel ch = channelFor(controlId);
        pollChannel(controlId, binding, ch, timestampNanos, out);

        if (ch.state == State.IDLE) {
            ch.firstPressNanos = timestampNanos;
            ch.state = State.PRESSED_FIRST;
        } else if (ch.state == State.AWAITING_SECOND_TAP) {
            ch.state = State.PRESSED_SECOND;
            if (binding.doubleTapAction() != null) {
                out.add(new TriggerEvent(activeContext, controlId, TriggerKind.DOUBLE_TAP,
                        binding.doubleTapAction(), timestampNanos));
            }
        }
        return out;
    }

    /**
     * Verarbeitet das Loslassen auf {@link #DEFAULT_CONTROL}.
     *
     * @param timestampNanos monotoner Zeitstempel in Nanosekunden
     * @return ausgelöste Ereignisse
     */
    public List<TriggerEvent> release(long timestampNanos) {
        return release(DEFAULT_CONTROL, timestampNanos);
    }

    /**
     * Verarbeitet das Loslassen auf einer bestimmten Steuer-ID.
     *
     * @param controlId      Steuer-ID
     * @param timestampNanos monotoner Zeitstempel in Nanosekunden
     * @return ausgelöste Ereignisse
     */
    public List<TriggerEvent> release(String controlId, long timestampNanos) {
        Objects.requireNonNull(controlId, "controlId");
        validateMonotonic(timestampNanos);
        List<TriggerEvent> out = new ArrayList<>();
        Binding binding = bindingFor(controlId);
        if (binding == null) {
            return out;
        }
        Channel ch = channelFor(controlId);
        pollChannel(controlId, binding, ch, timestampNanos, out);

        if (ch.state == State.PRESSED_FIRST) {
            // Loslassen vor/auf der Hold-Schwelle bricht den Hold-Pfad sauber ab.
            if (binding.doubleTapAction() != null) {
                ch.state = State.AWAITING_SECOND_TAP;
            } else {
                ch.state = State.IDLE;
                if (binding.shortTapAction() != null) {
                    out.add(new TriggerEvent(activeContext, controlId, TriggerKind.SHORT_TAP,
                            binding.shortTapAction(), timestampNanos));
                }
            }
        } else if (ch.state == State.HOLDING || ch.state == State.PRESSED_SECOND) {
            ch.state = State.IDLE;
        }
        return out;
    }

    /**
     * Wertet zeitabhängige Übergänge (Hold-Schwelle und Double-Tap-Ablauf) für alle Kanäle aus.
     *
     * @param timestampNanos aktueller monotoner Zeitstempel in Nanosekunden
     * @return ausgelöste Ereignisse in Kanalreihenfolge
     */
    public List<TriggerEvent> poll(long timestampNanos) {
        validateMonotonic(timestampNanos);
        List<TriggerEvent> out = new ArrayList<>();
        Map<String, Binding> contextBindings = bindingsByContext.get(activeContext);
        if (contextBindings == null || contextBindings.isEmpty()) {
            return out;
        }
        for (Map.Entry<String, Channel> entry : channels.entrySet()) {
            String controlId = entry.getKey();
            Binding binding = contextBindings.get(controlId);
            if (binding != null) {
                pollChannel(controlId, binding, entry.getValue(), timestampNanos, out);
            }
        }
        return out;
    }

    /**
     * Zustand von {@link #DEFAULT_CONTROL}.
     *
     * @return Zustand
     */
    public State state() {
        return state(DEFAULT_CONTROL);
    }

    /**
     * Zustand einer bestimmten Steuer-ID.
     *
     * @param controlId Steuer-ID
     * @return Zustand
     */
    public State state(String controlId) {
        Channel ch = channels.get(controlId);
        return ch == null ? State.IDLE : ch.state;
    }

    /**
     * Ob sich {@link #DEFAULT_CONTROL} im {@link State#HOLDING} befindet.
     *
     * @return {@code true} bei aktivem Hold
     */
    public boolean isHolding() {
        return isHolding(DEFAULT_CONTROL);
    }

    /**
     * Ob sich eine Steuer-ID im {@link State#HOLDING} befindet.
     *
     * @param controlId Steuer-ID
     * @return {@code true} bei aktivem Hold
     */
    public boolean isHolding(String controlId) {
        return state(controlId) == State.HOLDING;
    }

    private void pollChannel(String controlId, Binding binding, Channel ch, long timestampNanos,
                             List<TriggerEvent> out) {
        if (ch.state == State.PRESSED_FIRST) {
            if (binding.holdAction() != null && (timestampNanos - ch.firstPressNanos) > binding.holdThresholdNanos()) {
                ch.state = State.HOLDING;
                out.add(new TriggerEvent(activeContext, controlId, TriggerKind.HOLD,
                        binding.holdAction(), timestampNanos));
            }
        } else if (ch.state == State.AWAITING_SECOND_TAP) {
            if ((timestampNanos - ch.firstPressNanos) >= binding.doubleTapWindowNanos()) {
                ch.state = State.IDLE;
                if (binding.shortTapAction() != null) {
                    out.add(new TriggerEvent(activeContext, controlId, TriggerKind.SHORT_TAP,
                            binding.shortTapAction(), timestampNanos));
                }
            }
        }
    }

    private Binding bindingFor(String controlId) {
        Map<String, Binding> contextBindings = bindingsByContext.get(activeContext);
        return contextBindings == null ? null : contextBindings.get(controlId);
    }

    private Channel channelFor(String controlId) {
        return channels.computeIfAbsent(controlId, ignored -> new Channel());
    }

    private void validateMonotonic(long timestampNanos) {
        if (lastTimestampNanos != Long.MIN_VALUE && timestampNanos < lastTimestampNanos) {
            throw new IllegalArgumentException("Zeitstempel nicht monoton: " + timestampNanos);
        }
        lastTimestampNanos = timestampNanos;
    }
}
