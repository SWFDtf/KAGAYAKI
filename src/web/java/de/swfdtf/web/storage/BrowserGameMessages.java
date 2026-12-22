package de.swfdtf.web.storage;

import org.teavm.jso.JSBody;

import java.util.function.Consumer;

/**
 * Spielmeldung im Browser ({@code #5438}): kurze Einblendung am unteren Rand im Apple-Stil (transluzent,
 * unterbrechbar, ohne Verschieben bei „Bewegung reduzieren“, deckend bei „Transparenz reduzieren“). Sie ist als
 * {@code role="status"} für Screenreader sichtbar und verschwindet nach einigen Sekunden oder beim Antippen.
 */
public final class BrowserGameMessages implements Consumer<String> {

    /** CSS-Klasse der Meldung. */
    public static final String CSS_CLASS = "kgy-message";

    /** Erzeugt die Meldungssenke; das Element entsteht erst bei der ersten Meldung. */
    public BrowserGameMessages() {
    }

    @Override
    public void accept(String message) {
        show(CSS_CLASS, message);
    }

    @JSBody(params = {"cssClass", "message"}, script = """
            if (!document.getElementById('kgy-message-style')) {
              const style = document.createElement('style');
              style.id = 'kgy-message-style';
              style.textContent = '.kgy-message{position:fixed;left:50%;bottom:24px;max-width:min(36rem,90vw);'
                + 'transform:translateX(-50%);padding:.8rem 1.2rem;border-radius:14px;z-index:10;'
                + 'font:1rem/1.4 system-ui,sans-serif;color:#fff;background:rgba(30,30,34,.78);'
                + 'border-top:1px solid rgba(255,255,255,.22);box-shadow:0 8px 30px rgba(0,0,0,.3);'
                + '-webkit-backdrop-filter:blur(20px);backdrop-filter:blur(20px);'
                + 'transition:opacity .3s,transform .3s}'
                + '.kgy-message[data-hidden]{opacity:0;transform:translate(-50%,1rem);pointer-events:none}'
                + '@media (prefers-reduced-motion:reduce){.kgy-message{transition:opacity .2s}'
                + '.kgy-message[data-hidden]{transform:translateX(-50%)}}'
                + '@media (prefers-reduced-transparency:reduce),(prefers-contrast:more){.kgy-message{'
                + 'background:#1e1e22;border:1px solid #fff;-webkit-backdrop-filter:none;backdrop-filter:none}}';
              document.head.appendChild(style);
            }
            let box = document.querySelector('.' + cssClass);
            if (!box) {
              box = document.createElement('div');
              box.className = cssClass;
              box.setAttribute('role', 'status');
              box.onpointerdown = () => box.setAttribute('data-hidden', '');
              document.body.appendChild(box);
            }
            box.textContent = message;
            box.removeAttribute('data-hidden');
            clearTimeout(box.kgyTimer);
            box.kgyTimer = setTimeout(() => box.setAttribute('data-hidden', ''), 8000);""")
    private static native void show(String cssClass, String message);
}
