package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;

/**
 * Die 3D-Verdrahtung aus {@code GameRuntimeCoordinator} fuer den iOS-Host: Begeh-Eingaben, Verteilung der Finger,
 * {@code overlay_screen} und {@code {action:...}}-Symbole. Liegt in diesem Paket, weil {@code Stage3DControls}
 * paketintern ist.
 */
public final class UiStage {

    private final Stage3DControls controls = new Stage3DControls();
    private final ScriptSession session;
    private final ScreenManager screens;
    private final AdvDialogueScreen adv;
    private final InputManager input;
    private final KeybindingRemapper keys;
    private final ActionGlyphResolver glyphs;
    private final int width;
    private final int height;

    /**
     * @param session Sitzung
     * @param screens Screens des Hosts
     * @param adv     ADV-Screen (seine Textbox nimmt Finger an)
     * @param input   Eingaben ohne Fenster
     * @param keys    Tastenbelegung wie im Screen "Steuerung"
     * @param width   logische Breite
     * @param height  logische Hoehe
     */
    public UiStage(ScriptSession session, ScreenManager screens, AdvDialogueScreen adv, InputManager input,
            KeybindingRemapper keys, int width, int height) {
        this.session = session;
        this.screens = screens;
        this.adv = adv;
        this.input = input;
        this.keys = keys;
        this.width = width;
        this.height = height;
        glyphs = new ActionGlyphResolver(GamepadHintScreen.padActions()).setKeybindings(keys);
    }

    /**
     * Vor dem Spielschritt.
     *
     * @param menuOpen ein modaler Screen oder das Hauptmenue ist offen
     * @param mainMenu das Hauptmenue ist offen
     */
    public void apply(boolean menuOpen, boolean mainMenu) {
        controls.apply(session.getRuntime(), input, screens, menuOpen, mainMenu);
    }

    /**
     * Nach dem Layout: Eingaben des Bildes lesen.
     *
     * @param dt       Sekunden
     * @param menuOpen ein modaler Screen oder das Hauptmenue ist offen
     */
    public void read(double dt, boolean menuOpen) {
        controls.read(session.getRuntime(), input, keys, dt, menuOpen, screens.lastPressHandled(), width, height);
    }

    /**
     * Wie {@code GameRuntimeCoordinator#syncProjectOverlay}.
     *
     * @param mainMenu das Hauptmenue ist offen
     */
    public void syncOverlay(boolean mainMenu) {
        Object name = session.getRuntime().getProjectAst().configValues().get("overlay_screen");
        Screen overlay = name != null ? screens.getScreen(name.toString()) : null;
        if (overlay == null) {
            return;
        }
        boolean playing = !mainMenu && session.getRuntime().getStatus() != ScriptRuntime.Status.ENDED;
        if (playing && !overlay.isVisible()) {
            screens.showScreen(overlay);
        } else if (!playing && overlay.isVisible()) {
            screens.hideScreenImmediate(overlay.getName());
        }
    }

    /** Loest {@code {action:...}} in den sichtbaren Screens auf; {@code ScreenManager} tut das nur mit Fenster. */
    public void bindGlyphs() {
        for (Screen screen : screens.getVisibleScreensSorted()) {
            bind(screen.getRoot());
        }
    }

    private void bind(UiNode node) {
        if (node == null) {
            return;
        }
        if (node instanceof TextWidget text && text.getActionGlyphResolver() != glyphs) {
            text.setActionGlyphResolver(glyphs);
        }
        node.getChildren().forEach(this::bind);
    }

    /** {@return ob gerade mit Figur und Kamera in der 3D-Welt gespielt wird} */
    public boolean walking() {
        return controls.walking() && controls.capturesKeys(session.getRuntime())
                && session.getRuntime().getStage3dSimulation().exploring() && !screens.isModalActive();
    }

    /**
     * @param x logische Koordinate, in schwarzen Balken auch ausserhalb
     * @param y logische Koordinate
     * @return ob ein dort aufgesetzter Finger die Buehne steuert statt die Oberflaeche
     */
    public boolean takesTouch(float x, float y) {
        return walking() && !screens.takesPointer(x, y) && !adv.panelContains(x, y);
    }

    /**
     * @param id    Finger, ab 1
     * @param phase Art
     * @param x     logische Koordinate
     * @param y     logische Koordinate
     */
    public void touch(long id, Stage3DInput.Phase phase, float x, float y) {
        controls.touch(new Stage3DInput.Pointer(id, phase, x, y));
    }

    /** Bricht alle Finger auf der Buehne ab, ohne dass das als Antippen zaehlt. */
    public void release() {
        controls.releaseTouches(session.getRuntime());
    }

    /** Interagieren ueber einen Bildschirmknopf, wirkt wie {@code E}. */
    public void interact() {
        controls.requestInteract();
    }
}
