package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.AboutScreen;
import de.swfdtf.ui.AchievementsScreen;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.ConfirmationDialogScreen;
import de.swfdtf.ui.ControlsScreen;
import de.swfdtf.ui.CreditsScreen;
import de.swfdtf.ui.EndingsTreeScreen;
import de.swfdtf.ui.GalleryScreen;
import de.swfdtf.ui.GamepadHintScreen;
import de.swfdtf.ui.HistoryLogScreen;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.MusicRoomScreen;
import de.swfdtf.ui.NvlDialogueScreen;
import de.swfdtf.ui.PreferencesScreen;
import de.swfdtf.ui.QuickMenuScreen;
import de.swfdtf.ui.SaveLoadScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * CI-Prüfung {@code #2644}: baut alle eingebauten Screens eines Projekts ohne Fenster auf, ersetzt ihre Texte
 * durch Pseudotext und meldet Überläufe und Überlappungen mit Widget-Pfad. Bekannte Befunde stehen in einer
 * Basisliste (eine Zeile {@code CODE<TAB>Pfad}); Exit-Code 1 nur bei neuen.
 */
public final class PseudoLocScreenCheck {

    private static final float WIDTH = 1920f;
    private static final float HEIGHT = 1080f;

    private PseudoLocScreenCheck() {
    }

    /**
     * Kommandozeile.
     *
     * @param args Projektverzeichnis, optional Basisliste
     * @throws IOException wenn Projekt oder Basisliste nicht lesbar sind
     */
    public static void main(String[] args) throws IOException {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Aufruf: PseudoLocScreenCheck <Projektverzeichnis> [Basisliste]");
            System.exit(2);
        }
        Set<String> baseline = args.length == 2 ? Set.copyOf(Files.readAllLines(Path.of(args[1]))) : Set.of();
        System.exit(run(Path.of(args[0]), baseline, System.out));
    }

    static int run(Path projectDir, Set<String> baseline, PrintStream out) throws IOException {
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(projectDir).headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(projectDir), api);
        return check(screens(session), baseline, out);
    }

    static int check(List<Screen> screens, Set<String> baseline, PrintStream out) {
        int fresh = 0;
        int known = 0;
        for (Screen screen : screens) {
            screen.layout(WIDTH, HEIGHT);
            pseudo(screen.getRoot(), 0);
            screen.layout(WIDTH, HEIGHT);
            for (PseudoLocLayoutAuditor.Finding finding : PseudoLocLayoutAuditor.audit(screen.getRoot())) {
                String key = finding.code() + "\t" + screen.getName() + "/" + finding.path();
                if (baseline.contains(key)) {
                    known++;
                } else {
                    out.println(key + "\t" + finding.message());
                    fresh++;
                }
            }
        }
        out.println(screens.size() + " Screens geprüft, neue Befunde: " + fresh + ", bekannte: " + known);
        return fresh == 0 ? 0 : 1;
    }

    private static List<Screen> screens(ScriptSession session) {
        ScreenManager manager = new ScreenManager();
        return new ArrayList<>(List.of(new MainMenuScreen(session, manager), new PreferencesScreen(session, manager),
                new SaveLoadScreen(session, manager), new HistoryLogScreen(session, manager),
                new QuickMenuScreen(session, manager), new AboutScreen(session, manager),
                new AchievementsScreen(session, manager), new GalleryScreen(session, manager),
                new MusicRoomScreen(session, manager), new EndingsTreeScreen(session, manager),
                new AdvDialogueScreen(session, manager), new NvlDialogueScreen(session),
                new ChoiceMenuScreen(session), new ControlsScreen(manager), new ConfirmationDialogScreen(manager),
                new CreditsScreen(), new GamepadHintScreen()));
    }

    private static void pseudo(UiNode node, int index) {
        if (node instanceof TextButton button && button.getText() != null && !button.getText().isEmpty()) {
            button.setText(PseudoLocEngine.transform(button.getText(), PseudoLocEngine.Profile.DE_EXPANSION,
                    "S" + index));
        } else if (node instanceof TextWidget text && text.getText() != null && !text.getText().isEmpty()) {
            text.setText(PseudoLocEngine.transform(text.getText(), PseudoLocEngine.Profile.DE_EXPANSION,
                    "S" + index));
        }
        List<UiNode> children = node.getChildren();
        for (int i = 0; i < children.size(); i++) {
            pseudo(children.get(i), i);
        }
    }
}
