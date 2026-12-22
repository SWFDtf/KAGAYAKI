package de.swfdtf.web;

import de.swfdtf.core.ResourceProvider;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.teavm.jso.ajax.XMLHttpRequest;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.html.HTMLDocument;
import org.teavm.jso.dom.html.HTMLElement;
import org.teavm.jso.dom.html.HTMLInputElement;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Browser-Start der demo-vn: lädt die Skripte, führt sie mit der Engine-{@link ScriptRuntime} aus und zeigt Dialog,
 * Eingabe und Auswahlmenü als DOM-Elemente ({@code #5435}). Die Bühnengrafik folgt mit {@code #5436}.
 */
public final class DemoVnMain {

    private static final int TICK_MILLIS = 50;

    private static ScriptRuntime runtime;
    private static String shown = "";

    private DemoVnMain() {
    }

    /**
     * Startet das Spiel.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        runtime = new ScriptRuntime(ProjectScanner.scan(Path.of("/game"), loadScripts()));
        runtime.start();
        render();
        Window.setInterval(() -> {
            runtime.update(TICK_MILLIS / 1000.0);
            render();
        }, TICK_MILLIS);
    }

    private static void render() {
        HTMLDocument document = Window.current().getDocument();
        ScriptRuntime.Status status = runtime.getStatus();
        ScriptRuntime.DialoguePrompt say = runtime.getActiveDialogue();
        ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
        ScriptRuntime.InputPrompt input = runtime.getActiveInput();
        String key = status + "|" + say + "|" + menu + "|" + input;
        if (key.equals(shown)) {
            return;
        }
        shown = key;
        document.getBody().setAttribute("data-status", status.name());
        HTMLElement app = document.getElementById("app");
        app.clear();
        if (status == ScriptRuntime.Status.WAITING_MENU && menu != null) {
            text(document, app, "p", plain(menu.caption()));
            for (ScriptRuntime.ChoiceOption option : menu.options()) {
                if (!option.visible()) {
                    continue;
                }
                HTMLElement button = text(document, app, "button", plain(option.text()));
                button.setAttribute("data-choice", String.valueOf(option.index()));
                if (!option.enabled()) {
                    button.setAttribute("disabled", "disabled");
                }
                button.addEventListener("click", event -> {
                    runtime.choose(option.index());
                    render();
                });
            }
        } else if (status == ScriptRuntime.Status.WAITING_INPUT && input != null) {
            text(document, app, "p", plain(input.prompt()));
            HTMLInputElement field = (HTMLInputElement) document.createElement("input");
            field.setValue(input.defaultValue() == null ? "" : input.defaultValue());
            field.setAttribute("aria-label", plain(input.prompt()));
            app.appendChild(field);
            text(document, app, "button", "Weiter").addEventListener("click", event -> {
                runtime.submitInput(field.getValue());
                render();
            });
        } else if (status == ScriptRuntime.Status.WAITING_DIALOGUE && say != null) {
            if (say.speakerName() != null) {
                text(document, app, "div", say.speakerName()).setClassName("who");
            }
            text(document, app, "p", plain(say.interpolatedText()));
            text(document, app, "button", "Weiter").addEventListener("click", event -> {
                runtime.advance();
                render();
            });
        }
    }

    /** Entfernt Text-Tags wie {@code {b}}; {@code {{ }} bleibt als Klammer. */
    private static String plain(String tagged) {
        if (tagged == null) {
            return "";
        }
        return tagged.replace("{{", "\u0001").replaceAll("\\{[^{}]*\\}", "").replace('\u0001', '{').replace("}}", "}");
    }

    private static HTMLElement text(HTMLDocument document, HTMLElement parent, String tag, String content) {
        HTMLElement element = document.createElement(tag);
        element.setTextContent(content == null ? "" : content);
        parent.appendChild(element);
        return element;
    }

    private static String fetch(String url) {
        XMLHttpRequest request = new XMLHttpRequest();
        request.open("GET", url, false);
        request.send();
        if (request.getStatus() != 200) {
            throw new IllegalStateException(url + " -> HTTP " + request.getStatus());
        }
        return request.getResponseText();
    }

    private static ResourceProvider loadScripts() {
        Map<String, byte[]> files = new HashMap<>();
        for (String name : fetch("game/files.txt").split("\n")) {
            if (!name.isBlank()) {
                files.put(name.trim(), fetch("game/" + name.trim()).getBytes(StandardCharsets.UTF_8));
            }
        }
        return new ResourceProvider() {
            @Override
            public boolean contains(String path) {
                return files.containsKey(path);
            }

            @Override
            public byte[] readBytes(String path) throws IOException {
                byte[] data = files.get(path);
                if (data == null) {
                    throw new IOException("Fehlt: " + path);
                }
                return data;
            }

            @Override
            public List<String> listPaths() {
                return List.copyOf(files.keySet());
            }

            @Override
            public String getSourceDescription() {
                return "web";
            }
        };
    }
}
