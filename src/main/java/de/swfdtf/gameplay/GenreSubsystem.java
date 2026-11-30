package de.swfdtf.gameplay;

import java.util.List;
import java.util.SortedMap;

/**
 * Wiederverwendbare, registrierbare Genre-Zustandsmaschine ({@code #3024}). Ein Modul kapselt die Spielregeln
 * eines Genres (Grid-Taktik, Deckbuilding, Farming …) ohne Abhängigkeit auf Core, Grafik oder LWJGL und wird aus
 * {@code @->{ ... }<<}-Java-Blöcken über {@link GenreSubsystemRegistry#execute(String, String, String...)} bzw.
 * {@link #execute(String, List)} angesprochen.
 *
 * <p>Lebenszyklus: {@link GenreLifecycle#CREATED} → {@link #initialize(long)} → {@link GenreLifecycle#RUNNING}
 * → {@link #dispose()} → {@link GenreLifecycle#DISPOSED}. {@link #tick()} und {@link #execute(String, List)} sind
 * nur im Zustand {@code RUNNING} erlaubt.</p>
 */
public interface GenreSubsystem {

    /**
     * Liefert die stabile Modul-ID (z. B. {@code "grid_tactics"}).
     *
     * @return Modul-ID
     */
    String id();

    /**
     * Liefert den DSL-Modulnamen, unter dem Vorlagen das Modul in {@code template.vjava.json} anfordern
     * (z. B. {@code "grid"}, {@code "cards"}).
     *
     * @return DSL-Modulname
     */
    String dslModule();

    /**
     * Liefert den aktuellen Lebenszyklus-Zustand.
     *
     * @return Lebenszyklus-Zustand
     */
    GenreLifecycle lifecycle();

    /**
     * Initialisiert das Modul deterministisch.
     *
     * @param seed Seed für alle Zufallsentscheidungen des Moduls
     * @throws IllegalStateException wenn das Modul nicht im Zustand {@code CREATED} ist
     */
    void initialize(long seed);

    /**
     * Schreitet die Simulation um einen festen Tick voran.
     *
     * @throws IllegalStateException wenn das Modul nicht läuft
     */
    void tick();

    /**
     * Führt einen Skriptbefehl aus (Einstiegspunkt für {@code @->{ ... }<<}-Blöcke).
     *
     * @param command Befehlsname
     * @param args    Befehlsargumente
     * @return Ergebnis-Text (z. B. {@code "ok"} oder {@code "rejected:<grund>"})
     * @throws IllegalStateException    wenn das Modul nicht läuft
     * @throws IllegalArgumentException bei unbekanntem Befehl oder fehlerhaften Argumenten
     */
    String execute(String command, List<String> args);

    /**
     * Liefert eine Liste der aktuell sinnvollen Befehle (für Bots und Autovervollständigung). Jeder Eintrag ist
     * eine vollständige Befehlszeile, deren erstes Token der Befehl ist.
     *
     * @return gültige Befehlszeilen (deterministisch sortiert, ggf. leer)
     */
    List<List<String>> suggestedCommands();

    /**
     * Liefert einen kanonischen, deterministisch sortierten Zustands-Schnappschuss.
     *
     * @return Schlüssel/Wert-Schnappschuss
     */
    SortedMap<String, String> snapshot();

    /**
     * Gibt alle Ressourcen frei; danach ist das Modul unbenutzbar.
     */
    void dispose();
}
