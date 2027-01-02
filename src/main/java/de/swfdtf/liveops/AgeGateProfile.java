package de.swfdtf.liveops;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.Properties;

/**
 * Altersabfrage mit Jugendschutzprofil ({@code #5854}).
 *
 * <p>Spieler unter dem konfigurierten Mindestalter (Standard {@value #DEFAULT_MINIMUM_AGE} Jahre nach Art. 8 DSGVO)
 * werden in das Jugendschutzprofil versetzt: Sämtliche optionalen Datenübertragungen (Telemetrie, Absturzberichte,
 * Ankündigungen) sowie Community-Funktionen werden dauerhaft deaktiviert und auch gegen nachträgliche
 * Freigabeversuche gesperrt. Gespeichert wird ausschließlich das Prüfergebnis, nicht das genaue Alter.
 */
public final class AgeGateProfile {

    /** Standard-Mindestalter in Jahren. */
    public static final int DEFAULT_MINIMUM_AGE = 16;

    /** Community-Funktionen, die im Jugendschutzprofil gesperrt werden. */
    public enum CommunityFeature {
        /** Mod-Browser und Community-Mods. */
        MODS,
        /** Mod-Bewertungen und Kommentare. */
        RATINGS,
        /** Community-Screenshotgalerie. */
        GALLERY,
        /** Neuigkeiten- und Community-Feeds. */
        ANNOUNCEMENTS
    }

    private final int minimumAge;
    private volatile boolean ageVerified;
    private volatile boolean minorProtected = true;
    private ConsentManager boundConsent;

    /**
     * Erzeugt ein Profil mit dem Standard-Mindestalter ({@value #DEFAULT_MINIMUM_AGE} Jahre).
     */
    public AgeGateProfile() {
        this(DEFAULT_MINIMUM_AGE);
    }

    /**
     * Erzeugt ein Profil mit konfigurierbarem Mindestalter.
     *
     * @param minimumAge Mindestalter in Jahren ({@code >= 1})
     * @throws IllegalArgumentException bei {@code minimumAge < 1}
     */
    public AgeGateProfile(int minimumAge) {
        if (minimumAge < 1) {
            throw new IllegalArgumentException("minimumAge muss >= 1 sein");
        }
        this.minimumAge = minimumAge;
    }

    /**
     * Konfiguriertes Mindestalter in Jahren.
     *
     * @return Mindestalter
     */
    public int minimumAge() {
        return minimumAge;
    }

    /**
     * Wertet das eingegebene Alter aus. Liegt es unter {@link #minimumAge()}, wird das Jugendschutzprofil aktiviert
     * und ein angebundener {@link ConsentManager} sofort vollständig widerrufen.
     *
     * @param ageYears eingegebenes Alter in Jahren ({@code >= 0})
     * @throws IllegalArgumentException bei negativem Alter
     */
    public synchronized void submitAge(int ageYears) {
        if (ageYears < 0) {
            throw new IllegalArgumentException("ageYears darf nicht negativ sein");
        }
        this.ageVerified = true;
        this.minorProtected = ageYears < minimumAge;
        if (this.minorProtected && boundConsent != null) {
            boundConsent.revokeAll();
        }
    }

    /**
     * Erzwingt das Jugendschutzprofil auf einem {@link ConsentManager}: Solange der Jugendschutz aktiv ist
     * (einschließlich vor abgeschlossener Altersabfrage), werden alle Kategorien widerrufen und erneute Freigaben
     * sofort rückgängig gemacht.
     *
     * @param consent Einwilligungsverwaltung
     */
    public synchronized void enforceOn(ConsentManager consent) {
        this.boundConsent = Objects.requireNonNull(consent, "consent");
        if (isMinorProtected()) {
            consent.revokeAll();
        }
        consent.addListener((category, granted) -> {
            if (granted && isMinorProtected()) {
                consent.revoke(category);
            }
        });
    }

    /**
     * Ob eine Altersabfrage bereits durchgeführt wurde.
     *
     * @return {@code true} nach {@link #submitAge(int)}
     */
    public boolean isAgeVerified() {
        return ageVerified;
    }

    /**
     * Ob das Jugendschutzprofil aktiv ist (auch solange noch kein Alter angegeben wurde).
     *
     * @return {@code true}, wenn das Alter unter dem Mindestalter liegt oder nicht geprüft wurde
     */
    public boolean isMinorProtected() {
        return !ageVerified || minorProtected;
    }

    /**
     * Ob optionale Datenübertragungen (Telemetrie, Absturzberichte, Feeds) grundsätzlich erlaubt sind.
     *
     * @return {@code true} nur bei erfülltem Mindestalter
     */
    public boolean isOptionalDataAllowed() {
        return !isMinorProtected();
    }

    /**
     * Ob eine Community-Funktion erlaubt ist.
     *
     * @param feature geprüfte Funktion
     * @return {@code true} nur außerhalb des Jugendschutzprofils
     */
    public boolean isFeatureAllowed(CommunityFeature feature) {
        Objects.requireNonNull(feature, "feature");
        return !isMinorProtected();
    }

    /**
     * Speichert ausschließlich das Ergebnis der Altersprüfung (kein Geburtsdatum, kein genaues Alter).
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public synchronized void save(Path file) throws IOException {
        Objects.requireNonNull(file, "file");
        Properties props = new Properties();
        props.setProperty("minimumAge", Integer.toString(minimumAge));
        props.setProperty("ageVerified", Boolean.toString(ageVerified));
        props.setProperty("minorProtected", Boolean.toString(minorProtected));
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            props.store(w, "KAGAYAKI age gate");
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Lädt das gespeicherte Jugendschutzprofil; bei fehlender Datei oder geändertem Mindestalter gilt sicherheitshalber
     * Jugendschutz aktiv.
     *
     * @param file       Quelldatei
     * @param minimumAge aktuelles Mindestalter
     * @return Profil
     */
    public static AgeGateProfile load(Path file, int minimumAge) {
        AgeGateProfile profile = new AgeGateProfile(minimumAge);
        if (!Files.isRegularFile(file)) {
            return profile;
        }
        Properties props = new Properties();
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            props.load(r);
        } catch (IOException | IllegalArgumentException ex) {
            return profile;
        }
        if (!Integer.toString(minimumAge).equals(props.getProperty("minimumAge"))) {
            return profile;
        }
        profile.ageVerified = Boolean.parseBoolean(props.getProperty("ageVerified", "false"));
        profile.minorProtected = Boolean.parseBoolean(props.getProperty("minorProtected", "true"));
        return profile;
    }
}
