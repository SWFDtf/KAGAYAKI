package de.swfdtf.liveops;

/**
 * Marker für typisierte, versionierte Telemetrie-Ereignisse ({@code #5823}).
 *
 * <p>Implementierungen müssen {@code record}s mit {@link TelemetrySchema}-Annotation sein, deren Komponenten
 * ausschließlich Whitelist-Namen und strukturierte Typen (Zahlen, Wahrheitswerte, Enums) verwenden; das prüft
 * {@link TelemetrySchemaValidator}. Freitext ({@code String}, {@code char[]} …) ist strukturell ausgeschlossen.
 */
public interface TelemetryEvent {
}
