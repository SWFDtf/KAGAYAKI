package de.swfdtf.graphics;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Abschnittbasiertes Montage-System für Einmal-Aktionen wie Angriffe, Combos und Emotes ({@code #4872}).
 *
 * <p>Eine Montage gliedert einen {@link PoseSource}-Clip in benannte Abschnitte ({@link Section}) mit einem
 * Slot-Layer, Blend-In-/Blend-Out-Zeiten sowie Eingabefenstern für Verzweigungen. Eine Combo-Eingabe über
 * {@link Playback#triggerBranch(String)} wird nur innerhalb des aktiven Fensters akzeptiert und springt am
 * Abschnittsübergang (oder sofort) deterministisch in den Zielabschnitt.</p>
 */
public final class AnimMontage {

    /**
     * Definition eines Montage-Abschnitts.
     *
     * @param name eindeutiger Abschnittsname
     * @param startTime Startzeit im Quell-Clip in Sekunden (&ge; 0)
     * @param endTime Endzeit im Quell-Clip in Sekunden (&gt; {@code startTime})
     * @param defaultNext Standard-Folgeabschnitt oder {@code null}, falls die Montage hier endet
     * @param windowStart Beginn des Eingabefensters relativ zum Abschnittsstart in Sekunden (&ge; 0)
     * @param windowEnd Ende des Eingabefensters relativ zum Abschnittsstart in Sekunden (&ge; {@code windowStart})
     */
    public record Section(String name, float startTime, float endTime, String defaultNext,
                          float windowStart, float windowEnd) {
        /**
         * Validiert Name und Zeitgrenzen des Abschnitts.
         *
         * @param name Abschnittsname
         * @param startTime Startzeit
         * @param endTime Endzeit
         * @param defaultNext optionaler Folgeabschnitt
         * @param windowStart Beginn des Fensters
         * @param windowEnd Ende des Fensters
         */
        public Section {
            Objects.requireNonNull(name, "name");
            if (name.isBlank() || !(startTime >= 0f) || !(endTime > startTime)
                    || !(windowStart >= 0f) || !(windowEnd >= windowStart)
                    || windowEnd > (endTime - startTime) + 1e-4f) {
                throw new IllegalArgumentException("Ungültige Montage-Sektion: " + name);
            }
        }

        /**
         * Liefert die Dauer dieses Abschnitts in Sekunden.
         *
         * @return Dauer
         */
        public float duration() {
            return endTime - startTime;
        }
    }

    /** Laufzeitzustand einer abgespielten Montage-Instanz. */
    public final class Playback {

        private Section current;
        private float localTime;
        private float totalElapsed;
        private float fadeOutElapsed = -1f;
        private String queuedNext;
        private boolean finished;

        private Playback(Section start) {
            this.current = start;
        }

        /**
         * Liefert den aktuell aktiven Abschnitt.
         *
         * @return Abschnitt oder {@code null}, wenn beendet
         */
        public Section currentSection() {
            return current;
        }

        /**
         * Liefert die lokale Abspielzeit innerhalb des aktuellen Abschnitts.
         *
         * @return Zeit in Sekunden
         */
        public float localTime() {
            return localTime;
        }

        /**
         * Prüft, ob die Montage abgeschlossen ist.
         *
         * @return {@code true}, sobald beendet
         */
        public boolean isFinished() {
            return finished;
        }

        /**
         * Prüft, ob die aktuelle Zeit innerhalb des Eingabe-/Combo-Fensters liegt.
         *
         * @return {@code true} im Fenster
         */
        public boolean isInBranchWindow() {
            return !finished && current != null
                    && localTime >= current.windowStart() && localTime <= current.windowEnd();
        }

        /**
         * Versucht innerhalb des Eingabefensters in den angegebenen Abschnitt zu verzweigen.
         *
         * @param targetSection Name des Zielabschnitts
         * @return {@code true}, falls die Eingabe im Fenster lag und vorgemerkt wurde
         * @throws IllegalArgumentException bei unbekanntem Zielabschnitt
         */
        public boolean triggerBranch(String targetSection) {
            if (!sections.containsKey(targetSection)) {
                throw new IllegalArgumentException("Unbekannter Montage-Abschnitt: " + targetSection);
            }
            if (!isInBranchWindow()) {
                return false;
            }
            queuedNext = targetSection;
            return true;
        }

        /**
         * Springt sofort in einen benannten Abschnitt.
         *
         * @param targetSection Zielabschnitt
         * @throws IllegalArgumentException bei unbekanntem Abschnitt
         */
        public void jumpTo(String targetSection) {
            Section next = sections.get(targetSection);
            if (next == null) {
                throw new IllegalArgumentException("Unbekannter Montage-Abschnitt: " + targetSection);
            }
            current = next;
            localTime = 0f;
            queuedNext = null;
            fadeOutElapsed = -1f;
            finished = false;
        }

        /**
         * Schreitet die Montage-Wiedergabe um {@code dt} Sekunden fort.
         *
         * @param dt Zeitschritt in Sekunden (&ge; 0)
         */
        public void advance(float dt) {
            if (finished || !(dt > 0f)) {
                return;
            }
            totalElapsed += dt;
            if (fadeOutElapsed >= 0f) {
                fadeOutElapsed += dt;
                if (fadeOutElapsed >= blendOutSeconds) {
                    finished = true;
                }
                return;
            }
            localTime += dt;
            while (current != null && localTime >= current.duration()) {
                float overflow = localTime - current.duration();
                String nextName = queuedNext != null ? queuedNext : current.defaultNext();
                queuedNext = null;
                if (nextName == null) {
                    localTime = current.duration();
                    if (blendOutSeconds <= 0f) {
                        finished = true;
                    } else {
                        fadeOutElapsed = overflow;
                        if (fadeOutElapsed >= blendOutSeconds) {
                            finished = true;
                        }
                    }
                    return;
                }
                Section next = sections.get(nextName);
                if (next == null) {
                    finished = true;
                    return;
                }
                current = next;
                localTime = overflow;
            }
        }

        /**
         * Liefert das aktuelle Blend-Gewicht der Montage in {@code [0, 1]}.
         *
         * @return Gewicht
         */
        public float blendWeight() {
            if (finished) {
                return 0f;
            }
            float w = 1f;
            if (blendInSeconds > 0f && totalElapsed < blendInSeconds) {
                w = Math.min(w, totalElapsed / blendInSeconds);
            }
            if (fadeOutElapsed >= 0f && blendOutSeconds > 0f) {
                w = Math.min(w, 1f - fadeOutElapsed / blendOutSeconds);
            }
            return Math.max(0f, Math.min(1f, w));
        }

        /**
         * Tastet die aktuelle Montage-Pose in den übergebenen Puffer ab.
         *
         * @param out Zielpuffer
         * @param poseIndex Pose-Index
         */
        public void sample(PoseBuffer out, int poseIndex) {
            if (current != null) {
                source.sample(current.startTime() + Math.min(localTime, current.duration()), out, poseIndex);
            }
        }
    }

    private final PoseSource source;
    private final String slotName;
    private final float blendInSeconds;
    private final float blendOutSeconds;
    private final Map<String, Section> sections;

    /**
     * Erzeugt eine Montage über einem {@link PoseSource}-Clip.
     *
     * @param source Quell-Clip
     * @param slotName Slot-Layer-Name (z. B. {@code "UpperBody"} oder {@code "FullBody"})
     * @param blendInSeconds Einblenddauer in Sekunden (&ge; 0)
     * @param blendOutSeconds Ausblenddauer in Sekunden (&ge; 0)
     * @param sections geordnete Abschnittsliste (mindestens 1)
     * @throws IllegalArgumentException bei ungültigen Parametern, Duplikaten oder fehlendem Verweisziel
     */
    public AnimMontage(PoseSource source, String slotName, float blendInSeconds, float blendOutSeconds,
                       List<Section> sections) {
        this.source = Objects.requireNonNull(source, "source");
        this.slotName = Objects.requireNonNull(slotName, "slotName");
        Objects.requireNonNull(sections, "sections");
        if (slotName.isBlank() || !(blendInSeconds >= 0f) || !(blendOutSeconds >= 0f) || sections.isEmpty()) {
            throw new IllegalArgumentException("Ungültige Montage-Parameter");
        }
        Map<String, Section> map = new LinkedHashMap<>();
        for (Section s : sections) {
            if (map.put(s.name(), s) != null) {
                throw new IllegalArgumentException("Doppelter Montage-Abschnitt: " + s.name());
            }
        }
        for (Section s : sections) {
            if (s.defaultNext() != null && !map.containsKey(s.defaultNext())) {
                throw new IllegalArgumentException("Unbekanntes defaultNext: " + s.defaultNext());
            }
        }
        this.blendInSeconds = blendInSeconds;
        this.blendOutSeconds = blendOutSeconds;
        this.sections = Collections.unmodifiableMap(map);
    }

    /**
     * Startet die Montage am angegebenen Abschnitt.
     *
     * @param startSection Name des Startabschnitts
     * @return neue Wiedergabe-Instanz
     * @throws IllegalArgumentException bei unbekanntem Abschnitt
     */
    public Playback play(String startSection) {
        Section s = sections.get(startSection);
        if (s == null) {
            throw new IllegalArgumentException("Unbekannter Montage-Abschnitt: " + startSection);
        }
        return new Playback(s);
    }

    /**
     * Liefert den Slot-Layer-Namen.
     *
     * @return Slot-Name
     */
    public String slotName() {
        return slotName;
    }

    /**
     * Liefert alle Abschnitte der Montage.
     *
     * @return unveränderliche Map nach Name
     */
    public Map<String, Section> sections() {
        return sections;
    }
}
