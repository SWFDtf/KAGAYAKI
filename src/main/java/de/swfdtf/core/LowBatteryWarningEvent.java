package de.swfdtf.core;

/**
 * Der Controller-Akku ist fast leer ({@code #2487}).
 *
 * @param percent Ladestand in Prozent
 */
public record LowBatteryWarningEvent(int percent) implements EngineEvent {
}
