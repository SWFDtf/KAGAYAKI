package de.swfdtf.liveops;

/**
 * Eine Ankündigung aus dem signierten Neuigkeiten-Feed ({@code #5851}). Alle Felder sind bereinigter Klartext ohne
 * Markup und ohne Verweise.
 *
 * @param id eindeutige Kennung innerhalb des Feeds
 * @param title Überschrift
 * @param date Datum als Text, wie vom Feed geliefert
 * @param body Fließtext
 */
public record NewsItem(String id, String title, String date, String body) {
}
