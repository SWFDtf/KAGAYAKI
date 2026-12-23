package de.swfdtf.web.online;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;

/**
 * Browser-Client von {@link de.swfdtf.ui.WasmRemoteUiCompanion} ({@code #2015}): zeigt Inventar, Weltkarte und
 * Dialoglog und sendet Touch-Aktionen. Die Antwortzeit bis zur Bestätigung durch das Spiel steht in
 * {@code window.kagayakiLatency}.
 */
public final class CompanionClientMain {

    @JSFunctor
    private interface Message extends JSObject {
        void accept(String text);
    }

    private static JSObject socket;
    private static int sequence;

    private CompanionClientMain() {
    }

    /**
     * Verbindet sich mit dem Host der Seite; das Kopplungs-Token steht im Fragment der Adresse.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        socket = connect(CompanionClientMain::receive);
    }

    private static void receive(String text) {
        String[] lines = text.split("\n");
        if (!lines[0].equals("state")) {
            return;
        }
        HTMLDocument document = Window.current().getDocument();
        HTMLElement app = document.getElementById("app");
        app.clear();
        HTMLElement log = section(document, app, "Dialog");
        HTMLElement inventory = section(document, app, "Inventar");
        HTMLElement map = section(document, app, "Karte");
        for (int i = 1; i < lines.length; i++) {
            String[] fields = lines[i].split("\t", -1);
            if (fields[0].equals("L")) {
                element(document, log, "p", fields[1]);
            } else if (fields[0].equals("I")) {
                action(document, inventory, fields[1], "use_item", fields[1]);
            } else if (fields[0].equals("M")) {
                action(document, map, fields[3].equals("1") ? fields[2] + " (besucht)" : fields[2], "travel",
                        fields[1]);
            }
        }
        action(document, app, "Weiter", "advance", "");
    }

    private static HTMLElement section(HTMLDocument document, HTMLElement app, String title) {
        HTMLElement section = document.createElement("section");
        app.appendChild(section);
        element(document, section, "div", title).setClassName("who");
        return section;
    }

    private static HTMLElement element(HTMLDocument document, HTMLElement parent, String tag, String content) {
        HTMLElement element = document.createElement(tag);
        element.setTextContent(content);
        parent.appendChild(element);
        return element;
    }

    private static void action(HTMLDocument document, HTMLElement parent, String label, String action,
                               String target) {
        HTMLElement button = element(document, parent, "button", label);
        button.setAttribute("data-action", action);
        button.addEventListener("click", event -> send(socket, ++sequence, action, target));
    }

    @JSBody(params = "receive", script = """
            const socket = new WebSocket('ws://' + location.host + '/socket');
            const sent = {};
            window.kagayakiLatency = [];
            window.kagayakiSent = [];
            socket.sent = sent;
            socket.onopen = () => socket.send('auth ' + location.hash.slice(1));
            socket.onmessage = e => {
              if (e.data.startsWith('ack ')) {
                window.kagayakiLatency.push(performance.now() - sent[e.data.slice(4)]);
              } else {
                receive(e.data);
              }
            };
            return socket;""")
    private static native JSObject connect(Message receive);

    @JSBody(params = {"socket", "number", "action", "target"}, script = """
            socket.sent[number] = performance.now();
            window.kagayakiSent.push(Date.now());
            socket.send('event ' + number + ' ' + action + ' ' + target);""")
    private static native void send(JSObject socket, int number, String action, String target);
}
