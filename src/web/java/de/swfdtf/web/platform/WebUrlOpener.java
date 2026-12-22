package de.swfdtf.web.platform;

import de.swfdtf.platform.HostOs;
import de.swfdtf.platform.UrlLauncher;
import org.teavm.jso.JSBody;

import java.net.URI;

/**
 * Öffnet externe Links im Browser über {@code window.open} ({@code #5505}). Die Prüfung der Schemata übernimmt
 * {@link UrlLauncher#validate(String)} aus dem Desktop-Kern, damit beide Plattformen dieselbe Whitelist haben.
 */
public final class WebUrlOpener {

    private final UrlLauncher policy = new UrlLauncher(HostOs.OTHER, UrlLauncher.DEFAULT_SCHEMES, command -> {
    });

    /**
     * Öffnet eine freigegebene URL in einem neuen Browser-Tab. Der neue Tab erhält keinen Verweis auf die Seite.
     *
     * @param url absolute URL mit Host, z. B. {@code https://example.org/hilfe}
     * @return {@code false}, wenn der Browser das Fenster blockiert hat
     * @throws SecurityException wenn die URL ungültig ist oder ihr Schema nicht freigegeben ist
     */
    public boolean open(String url) {
        URI uri = policy.validate(url);
        return openWindow(uri.toString());
    }

    @JSBody(params = "url", script = """
            const w = window.open(url, '_blank');
            if (w) { w.opener = null; }
            return w !== null;""")
    private static native boolean openWindow(String url);
}
