package de.swfdtf.platform;

/**
 * Vertriebsplattform, unter der das Spiel läuft ({@code #2826}).
 */
public enum StorefrontKind {

    /** Valve Steam (Steamworks-SDK). */
    STEAM,

    /** GOG Galaxy (GOG-Galaxy-SDK). */
    GOG,

    /** Epic Games Store (Epic Online Services). */
    EPIC,

    /** DRM-freie Standalone-Version ohne Store-SDK (lokaler Offline-Dienst). */
    STANDALONE
}
