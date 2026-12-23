package de.swfdtf.web.studio;

import de.swfdtf.core.ResourceProvider;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Prototyp der Studio-Laufzeit im Browser ({@code #5621}): Tab 1 öffnet einen Projektordner und bearbeitet die
 * Skripte, Tab 2 ({@code ?role=game}) führt sie mit der Engine-{@link ScriptRuntime} aus. Beide Tabs sprechen über
 * einen {@code BroadcastChannel}. Zur Laufzeit gibt es kein javac: {@code @->{ … }<<}-Blöcke laufen nicht.
 */
public final class WebStudioPage {

    private static final Map<String, byte[]> FILES = new HashMap<>();
    private static ScriptRuntime runtime;

    private WebStudioPage() {
    }

    /**
     * Startet je nach Adresse Studio oder Live-Game.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        if (isGame()) {
            startGame(WebStudioPage::putFile, WebStudioPage::restart, WebStudioPage::advance,
                    WebStudioPage::choose);
        } else {
            startStudio();
        }
    }

    private static void putFile(String name, String text) {
        FILES.put(name, text.getBytes(StandardCharsets.UTF_8));
    }

    private static void restart() {
        try {
            runtime = new ScriptRuntime(ProjectScanner.scan(Path.of("/studio"), provider()));
            runtime.start();
            show();
        } catch (RuntimeException ex) {
            runtime = null;
            line("", "Fehler: " + ex.getMessage(), "ERROR");
        }
        FILES.clear();
    }

    private static void advance() {
        if (runtime != null) {
            runtime.advance();
            show();
        }
    }

    private static void choose(int index) {
        if (runtime != null) {
            runtime.choose(index);
            show();
        }
    }

    private static void show() {
        ScriptRuntime.Status status = runtime.getStatus();
        ScriptRuntime.DialoguePrompt say = runtime.getActiveDialogue();
        ScriptRuntime.MenuPrompt menu = runtime.getActiveMenu();
        if (status == ScriptRuntime.Status.WAITING_DIALOGUE && say != null) {
            line(say.speakerName() == null ? "" : say.speakerName(), say.interpolatedText(), status.name());
        } else if (status == ScriptRuntime.Status.WAITING_MENU && menu != null) {
            line("", menu.caption() == null ? "" : menu.caption(), status.name());
            for (ScriptRuntime.ChoiceOption option : menu.options()) {
                if (option.visible()) {
                    addChoice(option.index(), option.text());
                }
            }
        } else {
            line("", "", status.name());
        }
    }

    private static ResourceProvider provider() {
        Map<String, byte[]> files = new HashMap<>(FILES);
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
                return "studio";
            }
        };
    }

    @JSFunctor
    private interface FileSink extends JSObject {
        void accept(String name, String text);
    }

    @JSFunctor
    private interface Action extends JSObject {
        void run();
    }

    @JSFunctor
    private interface Choice extends JSObject {
        void choose(int index);
    }

    @JSBody(script = "return new URLSearchParams(location.search).get('role') === 'game';")
    private static native boolean isGame();

    @JSBody(script = """
            document.head.insertAdjacentHTML('beforeend', '<style>#app{max-width:960px;justify-content:flex-start}'
              + 'textarea{width:100%;min-height:50vh;box-sizing:border-box;background:#1c1c1e;color:#f5f5f7;border:0;'
              + 'border-radius:12px;padding:12px;font:14px/1.5 ui-monospace,Menlo,monospace}'
              + 'select,input{font:inherit;color:inherit;background:#2c2c2e;border:0;border-radius:8px;padding:8px}'
              + '</style>');
            const app = document.getElementById('app');
            app.innerHTML = '<h1>KAGAYAKI Studio</h1>'
              + '<label>Projekt öffnen <input type="file" id="open" webkitdirectory></label>'
              + '<div id="project" role="status">Kein Projekt geöffnet</div>'
              + '<select id="files" aria-label="Skript"></select>'
              + '<textarea id="editor" aria-label="Skript bearbeiten" spellcheck="false"></textarea>'
              + '<button id="live" disabled>Live-Game in neuem Tab öffnen</button>'
              + '<button id="apply" disabled>Änderungen übernehmen</button>'
              + '<div id="game" role="status"></div>';
            const files = new Map();
            const select = document.getElementById('files');
            const editor = document.getElementById('editor');
            const channel = new BroadcastChannel('kagayaki-studio');
            const publish = () => channel.postMessage({ type: 'project', files: [...files] });
            document.getElementById('open').onchange = async e => {
              files.clear();
              select.replaceChildren();
              let name = '';
              for (const file of e.target.files) {
                const path = file.webkitRelativePath.split('/').slice(1).join('/');
                name = file.webkitRelativePath.split('/')[0];
                if (!path.endsWith('.vjava') && path !== 'project.vjava.json') { continue; }
                files.set(path, await file.text());
              }
              [...files.keys()].sort().forEach(path => select.add(new Option(path, path)));
              editor.value = files.get(select.value) || '';
              document.getElementById('project').textContent = name + ' · ' + files.size + ' Dateien';
              document.getElementById('live').disabled = files.size === 0;
              document.getElementById('apply').disabled = files.size === 0;
              publish();
            };
            select.onchange = () => { editor.value = files.get(select.value); };
            editor.oninput = () => files.set(select.value, editor.value);
            document.getElementById('apply').onclick = publish;
            document.getElementById('live').onclick = () => window.open('?role=game', 'kagayaki-game');
            channel.onmessage = e => {
              if (e.data.type === 'ready') { publish(); }
              if (e.data.type === 'status') {
                document.getElementById('game').textContent = 'Live-Game: ' + e.data.text;
              }
            };""")
    private static native void startStudio();

    @JSBody(params = {"file", "restart", "advance", "choose"}, script = """
            document.title = 'KAGAYAKI Live-Game';
            const channel = new BroadcastChannel('kagayaki-studio');
            window.kagayakiStudio = { channel, choose };
            channel.onmessage = e => {
              if (e.data.type !== 'project') { return; }
              for (const [name, text] of e.data.files) { file(name, text); }
              restart();
            };
            const app = document.getElementById('app');
            app.innerHTML = '<div class="who"></div><p id="text">Warte auf das Studio</p><div id="choices"></div>'
              + '<button id="next">Weiter</button>';
            document.getElementById('next').onclick = () => advance();
            channel.postMessage({ type: 'ready' });""")
    private static native void startGame(FileSink file, Action restart, Action advance, Choice choose);

    @JSBody(params = {"who", "text", "status"}, script = """
            const clean = text.replace(/\\{[^{}]*\\}/g, '');
            document.querySelector('.who').textContent = who;
            document.getElementById('text').textContent = clean;
            document.getElementById('choices').replaceChildren();
            document.getElementById('next').hidden = status !== 'WAITING_DIALOGUE';
            document.body.dataset.status = status;
            window.kagayakiStudio.channel.postMessage({ type: 'status', text: (who ? who + ': ' : '') + clean });""")
    private static native void line(String who, String text, String status);

    @JSBody(params = {"index", "text"}, script = """
            const button = document.createElement('button');
            button.textContent = text;
            button.onclick = () => window.kagayakiStudio.choose(index);
            document.getElementById('choices').appendChild(button);""")
    private static native void addChoice(int index, String text);
}
