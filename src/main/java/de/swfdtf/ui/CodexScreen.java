package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.UiViewStateSerializer;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * In-game Codex / Glossary modal screen ({@code Z = 460}) displaying unlocked lore entries,
 * {@code "Neu"} unread badges cleared on selection, and locked placeholders without leaking content.
 */
public class CodexScreen extends Screen {

    /** Canonical screen registry name. */
    public static final String SCREEN_NAME = "codex";

    private final CodexGlossaryManager codexManager;
    private final ScreenManager screenManager;
    private final VBox entriesList;
    private final TextWidget detailTitle;
    private final TextWidget detailSummary;
    private final TextWidget detailBody;
    private final VBox detailExtra = new VBox();
    private final Set<String> revealedSpoilers = new HashSet<>();
    private final HBox header;

    private final Set<String> readIds = new HashSet<>();
    private String selectedEntryId;
    private final HBox filterRow = new HBox();
    private final Viewport listViewport = new Viewport();
    private String categoryFilter = "";
    private UiViewStateSerializer viewState;
    private Function<String, String> pronunciation = id -> null;
    private Consumer<String> player = path -> { };
    private TextButton pronunciationChip;
    private String pronunciationClip;

    /**
     * Creates a {@code CodexScreen} bound to {@code codexManager} and {@code screenManager}.
     *
     * @param codexManager  glossary state manager
     * @param screenManager UI screen manager
     */
    public CodexScreen(CodexGlossaryManager codexManager, ScreenManager screenManager) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 60, true);
        this.codexManager = Objects.requireNonNull(codexManager, "codexManager must not be null");
        this.screenManager = screenManager;

        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(160.0f, 90.0f);

        Frame panel = new Frame();
        UiMediaSupport.styleModalCard(panel);

        VBox layout = new VBox();
        layout.setSpacing(18.0f);
        layout.setFillWidth(true);

        HBox header = new HBox();
        header.setSpacing(20.0f);
        header.setAlignCenterY(true);
        header.addChild(UiMediaSupport.createTitleText("Codex & Glossar", 34.0f));
        header.addChild(UiMediaSupport.createActionButton("Zurück", 140.0f, 40.0f, this::closeScreen));
        this.header = header;

        HBox bodySplit = new HBox();
        bodySplit.setSpacing(24.0f);

        filterRow.setSpacing(10.0f);
        filterRow.setPreferredSize(0.0f, 40.0f);

        listViewport.setPreferredSize(560.0f, 680.0f);
        this.entriesList = new VBox();
        this.entriesList.setSpacing(10.0f);
        this.entriesList.setFillWidth(true);
        listViewport.addChild(this.entriesList);

        Frame detailCard = new Frame();
        detailCard.setPreferredSize(900.0f, 680.0f);
        detailCard.setBackgroundColorHex(ThemePalette.ELEVATED)
                .setBorderColorHex(ThemePalette.BORDER)
                .setBorderThickness(1.0f)
                .setCornerRadius(8.0f)
                .setPadding(24.0f);
        VBox detailBox = new VBox();
        detailBox.setSpacing(14.0f);
        detailBox.setFillWidth(true);
        this.detailTitle = UiMediaSupport.createTitleText("", 28.0f);
        this.detailSummary = new TextWidget("");
        this.detailSummary.setFontSize(22.0f).setColorHex(ThemePalette.ACCENT_HOVER);
        this.detailBody = new TextWidget("");
        this.detailBody.setFontSize(20.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
        detailBox.addChild(this.detailTitle);
        this.pronunciationChip = UiMediaSupport.createActionButton("Aussprache", 180.0f, 36.0f,
                () -> player.accept(pronunciationClip));
        this.pronunciationChip.setVisible(false);
        detailBox.addChild(this.pronunciationChip);
        detailBox.addChild(this.detailSummary);
        detailBox.addChild(this.detailBody);
        this.detailExtra.setSpacing(14.0f);
        this.detailExtra.setFillWidth(true);
        detailBox.addChild(this.detailExtra);
        detailCard.addChild(detailBox);

        bodySplit.addChild(listViewport);
        bodySplit.addChild(detailCard);

        layout.addChild(header);
        layout.addChild(filterRow);
        layout.addChild(bodySplit);
        panel.addChild(layout);
        backdrop.addChild(panel);
        setRoot(backdrop);

        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::closeScreen);
    }

    @Override
    public void onShow() {
        refreshEntries();
        if (viewState != null) {
            listViewport.setScrollY(viewState.getNumber("codex.scroll", 0.0f));
        }
    }

    @Override
    public void onHide() {
        saveViewState();
    }

    /**
     * Stellt Filter und Rollposition aus dem Profil wieder her und merkt sie künftig ({@code #1925}).
     *
     * @param state Ansichtszustand
     */
    public void bindViewState(UiViewStateSerializer state) {
        this.viewState = state;
        this.categoryFilter = state.get("codex.filter", "");
    }

    /**
     * Schreibt Filter und Rollposition ({@code #1925}); ohne gezeigte Liste bleibt die Position erhalten.
     */
    public void saveViewState() {
        if (viewState == null || entriesList.getChildren().isEmpty()) {
            return;
        }
        viewState.put("codex.filter", categoryFilter);
        viewState.putNumber("codex.scroll", listViewport.getScrollY());
        try {
            viewState.flush();
        } catch (IOException ex) {
            // Ansichtszustand ist entbehrlich: beim nächsten Schließen erneut versuchen.
            System.getLogger(SCREEN_NAME).log(System.Logger.Level.WARNING, "ui-viewstate: " + ex.getMessage());
        }
    }

    /**
     * Zeigt nur eine Kategorie und rollt an den Anfang.
     *
     * @param category Kategorie, leer für alle
     */
    public void setCategoryFilter(String category) {
        this.categoryFilter = category == null ? "" : category;
        refreshEntries();
        listViewport.setScrollY(0.0f);
    }

    /**
     * Gewählte Kategorie.
     *
     * @return Kategorie, leer für alle
     */
    public String getCategoryFilter() {
        return categoryFilter;
    }

    /**
     * Liste der Einträge.
     *
     * @return rollbarer Bereich
     */
    public Viewport getListViewport() {
        return listViewport;
    }

    /**
     * Selects an entry by ID if unlocked, marks it read, and refreshes displayed details.
     *
     * @param entryId target codex entry identifier
     */
    public void openEntry(String entryId) {
        if (entryId != null && !entryId.isBlank() && codexManager.isUnlocked(entryId)) {
            this.selectedEntryId = entryId;
            this.readIds.add(entryId);
        }
        refreshEntries();
    }

    /**
     * Rebuilds the entry list and selected detail card from {@link CodexGlossaryManager}.
     */
    public void refreshEntries() {
        entriesList.clearChildren();
        List<CodexGlossaryManager.CodexEntry> all = codexManager.listAll();

        filterRow.clearChildren();
        List<String> categories = codexManager.listCategories();
        if (categories.size() > 1) {
            addFilterButton("Alle", "");
            categories.forEach(category -> addFilterButton(category, category));
        }
        if (!categoryFilter.isEmpty() && !categories.contains(categoryFilter)) {
            categoryFilter = "";
        }

        for (CodexGlossaryManager.CodexEntry entry : all) {
            if (!categoryFilter.isEmpty() && !entry.category().equalsIgnoreCase(categoryFilter)) {
                continue;
            }
            boolean unlocked = codexManager.isUnlocked(entry.id());
            HBox row = new HBox();
            row.setSpacing(10.0f);
            row.setAlignCenterY(true);
            if (unlocked) {
                TextButton btn = UiMediaSupport.createActionButton(
                        entry.title(),
                        380.0f,
                        42.0f,
                        () -> openEntry(entry.id())
                );
                if (entry.id().equals(selectedEntryId)) {
                    btn.setBorderColorHex(ThemePalette.ACTIVE_SELECTED);
                }
                row.addChild(btn);
                if (!readIds.contains(entry.id())) {
                    TextWidget badge = new TextWidget("Neu");
                    badge.setFontSize(18.0f).setColorHex(ThemePalette.ACTIVE_SELECTED);
                    badge.setPreferredSize(70.0f, 32.0f);
                    row.addChild(badge);
                }
            } else {
                TextButton lockedBtn = UiMediaSupport.createActionButton("??? (Gesperrt)", 380.0f, 42.0f, () -> { });
                lockedBtn.setEnabled(false);
                lockedBtn.setAlpha(0.45f);
                row.addChild(lockedBtn);
            }
            entriesList.addChild(row);
        }

        if (selectedEntryId != null && codexManager.isUnlocked(selectedEntryId)) {
            codexManager.findById(selectedEntryId).ifPresentOrElse(entry -> {
                detailTitle.setText(entry.title());
                detailSummary.setText(SpoilerMaskSpanNode.masked(entry.summary()));
                showBody(entry.id(), entry.fullText());
                pronunciationClip = pronunciation.apply(entry.id());
                pronunciationChip.setVisible(pronunciationClip != null);
            }, this::clearDetail);
        } else {
            clearDetail();
        }
        if (screenManager != null) {
            layout(screenManager.getLogicalWidth(), screenManager.getLogicalHeight());
        }
    }

    private void addFilterButton(String label, String category) {
        TextButton button = UiMediaSupport.createActionButton(label, 160.0f, 36.0f, () -> setCategoryFilter(category));
        button.setSelected(categoryFilter.equals(category));
        filterRow.addChild(button);
    }

    /**
     * Liefert den Volltext der Detailkarte (Ziel des Leselineals, {@code #1906}).
     *
     * @return Text-Widget
     */
    public TextWidget getDetailBodyWidget() {
        return detailBody;
    }

    // Text bis zur ersten Passage bleibt im Haupt-Widget, Spoiler und Rest folgen darunter (#1989).
    private void showBody(String entryId, String fullText) {
        detailBody.setText("");
        detailExtra.clearChildren();
        List<SpoilerMaskSpanNode.Segment> segments = SpoilerMaskSpanNode.parse(fullText);
        for (int i = 0; i < segments.size(); i++) {
            SpoilerMaskSpanNode.Segment segment = segments.get(i);
            if (i == 0 && !segment.spoiler()) {
                detailBody.setText(segment.text());
            } else {
                detailExtra.addChild(SpoilerMaskSpanNode.node(segment, 20.0f, ThemePalette.TEXT_PRIMARY,
                        revealedSpoilers.contains(entryId + ':' + i), spoilerRevealed(entryId + ':' + i)));
            }
        }
    }

    private Runnable spoilerRevealed(String key) {
        return () -> {
            revealedSpoilers.add(key);
            if (screenManager != null) {
                layout(screenManager.getLogicalWidth(), screenManager.getLogicalHeight());
            }
        };
    }

    /**
     * Aussprache-Knopf je Eintrag ({@code #2797}). Der Pfad wird bei jedem Anzeigen neu bestimmt, ein
     * Sprachwechsel greift also sofort.
     *
     * @param clip Eintrags-ID auf Asset-Pfad der aktiven Sprache, {@code null} ohne Aufnahme
     * @param play spielt den Pfad ab
     */
    public void setPronunciation(Function<String, String> clip, Consumer<String> play) {
        this.pronunciation = Objects.requireNonNull(clip, "clip");
        this.player = Objects.requireNonNull(play, "play");
    }

    /** Knopf und Clip, für Tests. */
    TextButton pronunciationChip() {
        return pronunciationChip;
    }

    /**
     * Ergänzt die Schaltfläche „Exportieren“ ({@code #2001}).
     *
     * @param action Export
     */
    void setExportAction(Runnable action) {
        header.addChild(UiMediaSupport.createActionButton("Exportieren", 180.0f, 40.0f, action));
    }

    /**
     * Passagen unter dem Haupttext, darunter die Spoiler.
     *
     * @return Behälter
     */
    VBox detailExtra() {
        return detailExtra;
    }

    private void clearDetail() {
        pronunciationChip.setVisible(false);
        detailTitle.setText("");
        detailSummary.setText("");
        detailBody.setText("");
        detailExtra.clearChildren();
    }

    private void closeScreen() {
        if (screenManager != null) {
            screenManager.hideScreen(SCREEN_NAME);
        } else {
            setVisible(false);
            onHide();
        }
    }
}
