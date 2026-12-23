package de.swfdtf.tools;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Weiche Belegungshinweise für Labels ({@code #1353}): Wer ein Label gerade bearbeitet, wird allen Beobachtern
 * sofort gemeldet, bevor ein zweiter Autor dieselbe Szene umschreibt. Die Hinweise sperren nichts; sie sind nur
 * Badges. Die Übertragung im Team-Netzwerk liegt außerhalb dieser Klasse, der Kern ist synchron und ohne Wartezeit.
 */
public final class LabelEditHints {

    /**
     * Belegungsänderung eines Labels.
     *
     * @param label   Labelname
     * @param user    Autor
     * @param claimed {@code true} bei Übernahme, {@code false} bei Freigabe
     */
    public record Hint(String label, String user, boolean claimed) {
    }

    private final Map<String, String> holders = new ConcurrentHashMap<>();
    private final List<Consumer<Hint>> listeners = new CopyOnWriteArrayList<>();

    /** Erzeugt einen Hinweis-Dienst ohne Belegungen und Beobachter. */
    public LabelEditHints() {
    }

    /**
     * Meldet einen Beobachter an. Er erhält jede Belegungsänderung.
     *
     * @param listener Empfänger
     */
    public void subscribe(Consumer<Hint> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Belegt ein Label. Eine bestehende Belegung durch einen anderen Autor bleibt bestehen; der Hinweis zeigt,
     * dass beide bearbeiten.
     *
     * @param label Labelname
     * @param user  Autor
     * @return bisheriger Halter, wenn ein anderer Autor das Label schon hielt
     */
    public Optional<String> claim(String label, String user) {
        Objects.requireNonNull(user, "user");
        String previous = holders.putIfAbsent(Objects.requireNonNull(label, "label"), user);
        Optional<String> other = Optional.ofNullable(previous).filter(holder -> !holder.equals(user));
        notifyAll(new Hint(label, user, true));
        return other;
    }

    /**
     * Gibt ein Label frei, sofern {@code user} es hält.
     *
     * @param label Labelname
     * @param user  Autor
     */
    public void release(String label, String user) {
        if (holders.remove(Objects.requireNonNull(label, "label"), Objects.requireNonNull(user, "user"))) {
            notifyAll(new Hint(label, user, false));
        }
    }

    /**
     * Liefert den aktuellen Halter eines Labels.
     *
     * @param label Labelname
     * @return Halter oder leer
     */
    public Optional<String> holder(String label) {
        return Optional.ofNullable(holders.get(Objects.requireNonNull(label, "label")));
    }

    private void notifyAll(Hint hint) {
        for (Consumer<Hint> listener : listeners) {
            listener.accept(hint);
        }
    }
}
