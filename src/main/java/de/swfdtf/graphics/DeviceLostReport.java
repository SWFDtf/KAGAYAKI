package de.swfdtf.graphics;

import java.time.Instant;
import java.util.List;

/**
 * Crash-Report nach {@code VK_ERROR_DEVICE_LOST} ({@code #4648}).
 *
 * @param time Zeitpunkt der Erkennung
 * @param message Fehlermeldung des Treibers
 * @param lastPass Pass, der beim Verlust lief (letzter Start-Marker ohne End-Marker), sonst der zuletzt beendete
 * @param lastCompletedPass zuletzt abgeschlossener Pass oder {@code null}
 * @param markerBackend verwendete Marker-Quelle
 * @param recentMarkers letzte Marker, älteste zuerst
 * @param recovery gewählte Wiederherstellung ({@code RESTART}, {@code GL_FALLBACK}, {@code NONE})
 * @param restartAttempts Zahl der Neuinitialisierungsversuche
 */
public record DeviceLostReport(Instant time, String message, String lastPass, String lastCompletedPass,
                               BreadcrumbTrail.Backend markerBackend, List<String> recentMarkers, String recovery,
                               int restartAttempts) {

    /**
     * Rendert den Report als Text.
     *
     * @return mehrzeiliger Text
     */
    public String toText() {
        StringBuilder sb = new StringBuilder();
        sb.append("KAGAYAKI Device-Lost-Report\n");
        sb.append("time: ").append(time).append('\n');
        sb.append("message: ").append(message).append('\n');
        sb.append("last-pass: ").append(lastPass).append('\n');
        sb.append("last-completed-pass: ").append(lastCompletedPass).append('\n');
        sb.append("marker-backend: ").append(markerBackend).append('\n');
        sb.append("recovery: ").append(recovery).append(" (attempts=").append(restartAttempts).append(")\n");
        sb.append("breadcrumbs:\n");
        for (String m : recentMarkers) {
            sb.append("  ").append(m).append('\n');
        }
        return sb.toString();
    }
}
