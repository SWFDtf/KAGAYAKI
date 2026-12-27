package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.state.PersistentAccess;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * Entscheidungs-Statistik ({@code #1991}), im Skript am Kapitelende mit {@code show screen choice_stats}. Je Menü ein
 * Donut: die Wahl dieses Spielstands gegenüber allen Wahlen im Profil.
 */
public final class ChoiceStatsScreen extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "choice_stats";

    private static final String PICK = "__choice_pick:";
    private static final String OPTIONS = "__choice_options:";
    private static final String COUNT = "__choice_count:";

    private final PersistentAccess profile;
    private final Supplier<Map<String, Object>> variables;
    private final VBox list = new VBox();

    /**
     * Erzeugt den Screen.
     *
     * @param profile   Profilspeicher
     * @param variables Skriptvariablen des Spielstands
     * @param screens   Screen-Stack
     */
    public ChoiceStatsScreen(PersistentAccess profile, Supplier<Map<String, Object>> variables,
            ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 40, true);
        this.profile = Objects.requireNonNull(profile, "profile");
        this.variables = Objects.requireNonNull(variables, "variables");
        list.setSpacing(18.0f);
        list.setFillWidth(true);
        Viewport viewport = new Viewport();
        viewport.setPreferredSize(1200.0f, 720.0f);
        viewport.addChild(list);
        VBox box = new VBox();
        box.setSpacing(16.0f);
        box.addChild(UiMediaSupport.createTitleText("Deine Entscheidungen", 32.0f));
        box.addChild(viewport);
        box.addChild(UiMediaSupport.createActionButton("Weiter", 200.0f, 44.0f,
                () -> screens.hideScreen(SCREEN_NAME)));
        Frame card = new Frame();
        UiMediaSupport.styleModalCard(card);
        card.addChild(box);
        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(320.0f, 80.0f);
        backdrop.addChild(card);
        setRoot(backdrop);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setVisible(false);
    }

    /**
     * Zählt eine Entscheidung.
     *
     * @param profile  Profilspeicher
     * @param variable Schreibzugriff auf die Skriptvariablen
     * @param menu     Kennung des Menüs (Label)
     * @param options  Antworten des Menüs
     * @param picked   gewählte Antwort
     */
    public static void record(PersistentAccess profile, BiConsumer<String, Object> variable, String menu,
            List<String> options, String picked) {
        String id = menu + "#" + Integer.toHexString(String.join("\n", options).hashCode());
        variable.accept(PICK + id, picked);
        variable.accept(OPTIONS + id, String.join("\n", options));
        String key = COUNT + id + ":" + picked;
        profile.set(key, count(profile, key) + 1);
    }

    private static int count(PersistentAccess profile, String key) {
        return profile.get(key) instanceof Number n ? n.intValue() : 0;
    }

    /**
     * Diagramme zu den Entscheidungen dieses Spielstands.
     *
     * @return je Menü eines
     */
    public List<ChoiceStatsDonutWidget> donuts() {
        List<ChoiceStatsDonutWidget> result = new ArrayList<>();
        Map<String, Object> vars = variables.get();
        vars.keySet().stream().filter(k -> k.startsWith(PICK)).sorted().forEach(k -> {
            String id = k.substring(PICK.length());
            List<String> options = List.of(String.valueOf(vars.get(OPTIONS + id)).split("\n"));
            List<Integer> counts = options.stream().map(o -> count(profile, COUNT + id + ":" + o)).toList();
            ChoiceStatsDonutWidget donut = new ChoiceStatsDonutWidget(id.substring(0, id.lastIndexOf('#')),
                    options, counts, options.indexOf(String.valueOf(vars.get(k))));
            donut.setPreferredSize(1100.0f, Math.max(180.0f, 40.0f + 26.0f * options.size()));
            result.add(donut);
        });
        return result;
    }

    @Override
    public void onShow() {
        list.clearChildren();
        List<ChoiceStatsDonutWidget> donuts = donuts();
        donuts.forEach(list::addChild);
        if (donuts.isEmpty()) {
            list.addChild(UiMediaSupport.createMutedText("Noch keine Entscheidungen getroffen.", 22.0f));
        }
    }
}
