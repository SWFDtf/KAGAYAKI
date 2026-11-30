package de.swfdtf.xr;

/**
 * Ergebnis von {@code xrWaitFrame} ({@code #6023}).
 *
 * @param predictedDisplayTimeNanos vorhergesagter Anzeigezeitpunkt
 * @param shouldRender ob die Laufzeit einen gerenderten Frame erwartet
 */
public record XrFrameState(long predictedDisplayTimeNanos, boolean shouldRender) {
}
