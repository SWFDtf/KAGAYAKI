package de.swfdtf.platform;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Öffnet externe Links nach Whitelist-Prüfung im Standardbrowser ({@code #5505}).
 *
 * <p>Ohne {@code java.awt.Desktop}: gestartet wird {@code open}, {@code xdg-open} bzw.
 * {@code rundll32 url.dll,FileProtocolHandler} mit Argumentliste (keine Shell).</p>
 */
public final class UrlLauncher {

    /** Startet ein Kommando. */
    @FunctionalInterface
    public interface CommandStarter {

        /**
         * Startet den Prozess.
         *
         * @param command Programm und Argumente
         * @throws IOException wenn der Start misslingt
         */
        void start(List<String> command) throws IOException;
    }

    /** Standard-Whitelist. */
    public static final Set<String> DEFAULT_SCHEMES = Set.of("https");

    private final HostOs os;
    private final Set<String> allowedSchemes;
    private final CommandStarter starter;

    /**
     * Erzeugt einen Öffner.
     *
     * @param os             Betriebssystemfamilie
     * @param allowedSchemes erlaubte Schemata in Kleinbuchstaben
     * @param starter        Prozessstarter
     */
    public UrlLauncher(HostOs os, Set<String> allowedSchemes, CommandStarter starter) {
        this.os = os;
        this.allowedSchemes = Set.copyOf(allowedSchemes);
        this.starter = starter;
    }

    /**
     * Öffner des laufenden Systems mit {@link #DEFAULT_SCHEMES}.
     *
     * @return Öffner
     */
    public static UrlLauncher system() {
        return new UrlLauncher(HostOs.current(), DEFAULT_SCHEMES,
                command -> new ProcessBuilder(command)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start());
    }

    /**
     * Öffnet eine freigegebene URL.
     *
     * @param url absolute URL mit Host
     * @return {@code false}, wenn das System keinen Öffner hat oder dessen Start misslingt
     * @throws SecurityException wenn die URL ungültig ist, keinen Host hat oder ihr Schema nicht freigegeben ist
     */
    public boolean open(String url) {
        URI uri = validate(url);
        List<String> command = switch (os) {
            case MACOS -> List.of("/usr/bin/open", uri.toASCIIString());
            case LINUX -> List.of("xdg-open", uri.toASCIIString());
            case WINDOWS -> List.of("rundll32", "url.dll,FileProtocolHandler", uri.toASCIIString());
            case OTHER -> List.of();
        };
        if (command.isEmpty()) {
            return false;
        }
        try {
            starter.start(command);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * Prüft eine URL gegen die Whitelist, ohne sie zu öffnen ({@code #5505}; nutzt auch der Web-Build).
     *
     * @param url absolute URL mit Host
     * @return geprüfte URI
     * @throws SecurityException wenn die URL leer, ungültig, ohne Host oder ihr Schema nicht freigegeben ist
     */
    public URI validate(String url) {
        if (url == null || url.isBlank()) {
            throw new SecurityException("Leere URL");
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException ex) {
            throw new SecurityException("Ungültige URL", ex);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!allowedSchemes.contains(scheme)) {
            throw new SecurityException("Schema nicht freigegeben: " + scheme);
        }
        if (uri.getHost() == null) {
            throw new SecurityException("URL ohne Host");
        }
        return uri;
    }
}
