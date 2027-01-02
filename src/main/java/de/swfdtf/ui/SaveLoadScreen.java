package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.LocalizationManager;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveModCompatibility;
import de.swfdtf.state.SaveSlotData;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Dual-mode Save/Load screen ({@code Z = 400}, modal) supporting paginated 6-slot grids
 * across 5 pages, Quick Save / Auto Save filter tabs, custom save naming, PNG thumbnail
 * previews, metadata display, and slot deletion.
 */
public class SaveLoadScreen extends Screen {

    /** Canonical screen registry name. */
    public static final String SCREEN_NAME = "save_load";

    /** Number of save cards rendered per page. */
    public static final int SLOTS_PER_PAGE = 6;

    /** Number of manual save pages ({@code 1..5}). */
    public static final int TOTAL_PAGES = 5;

    /** Active interaction mode. */
    public enum Mode {
        /** Save option. */
        SAVE,
        /** Load option. */
        LOAD
    }

    /** Slot filter category tab. */
    public enum FilterTab {
        /** Manual option. */
        MANUAL,
        /** Quick option. */
        QUICK,
        /** Auto option. */
        AUTO
    }

    /**
     * Interactive slot card model exposed for UI binding and verification.
     */
    public static final class SlotCardView {
        private final String slotId;
        private final Frame cardNode;
        private final UiMediaSupport.PreviewImageNode previewNode;
        private final TextWidget titleLabel;
        private final TextWidget metaLabel;
        private final TextWidget previewTextLabel;
        private final TextButton actionButton;
        private final TextButton deleteButton;
        private final boolean occupied;

        private SlotCardView(
                String slotId,
                Frame cardNode,
                UiMediaSupport.PreviewImageNode previewNode,
                TextWidget titleLabel,
                TextWidget metaLabel,
                TextWidget previewTextLabel,
                TextButton actionButton,
                TextButton deleteButton,
                boolean occupied
        ) {
            this.slotId = slotId;
            this.cardNode = cardNode;
            this.previewNode = previewNode;
            this.titleLabel = titleLabel;
            this.metaLabel = metaLabel;
            this.previewTextLabel = previewTextLabel;
            this.actionButton = actionButton;
            this.deleteButton = deleteButton;
            this.occupied = occupied;
        }

        /**
         * Returns the slotId value.
         *
         * @return the resulting value
         */
        public String getSlotId() {
            return slotId;
        }

        /**
         * Returns the cardNode value.
         *
         * @return the resulting value
         */
        public Frame getCardNode() {
            return cardNode;
        }

        /**
         * Returns the titleLabel value.
         *
         * @return the resulting value
         */
        public TextWidget getTitleLabel() {
            return titleLabel;
        }

        /**
         * Returns the metaLabel value.
         *
         * @return the resulting value
         */
        public TextWidget getMetaLabel() {
            return metaLabel;
        }

        /**
         * Returns the previewTextLabel value.
         *
         * @return the resulting value
         */
        public TextWidget getPreviewTextLabel() {
            return previewTextLabel;
        }

        /**
         * Returns the actionButton value.
         *
         * @return the resulting value
         */
        public TextButton getActionButton() {
            return actionButton;
        }

        /**
         * Returns the deleteButton value.
         *
         * @return the resulting value
         */
        public TextButton getDeleteButton() {
            return deleteButton;
        }

        /**
         * Returns whether occupied is active.
         *
         * @return the resulting value
         */
        public boolean isOccupied() {
            return occupied;
        }

        /**
         * Executes {@code hasThumbnail}.
         *
         * @return the resulting value
         */
        public boolean hasThumbnail() {
            return previewNode.hasImageSource();
        }

        /**
         * Returns the thumbnailWidth value.
         *
         * @return the resulting value
         */
        public int getThumbnailWidth() {
            return previewNode.getDecodedWidth();
        }

        /**
         * Returns the thumbnailHeight value.
         *
         * @return the resulting value
         */
        public int getThumbnailHeight() {
            return previewNode.getDecodedHeight();
        }
    }

    private final ScriptSession session;
    private final ScreenManager screenManager;
    private final TextWidget headerTitle;
    private final TextWidget saveNameLabel;
    private final TextInput customNameInput;
    private final TextButton keyboardButton;
    private final VBox keyboardHolder = new VBox();
    private OnScreenVirtualKeyboard keyboard;
    private final TextButton manualTabButton;
    private final TextButton quickTabButton;
    private final TextButton autoTabButton;
    private final TextButton closeButton;
    private final HBox pageBar;
    private final List<TextButton> pageButtons = new ArrayList<>();
    private final Frame modWarningBox = new Frame();
    private final VBox modWarningContent = new VBox();
    private final Grid slotGrid;
    private final List<SlotCardView> visibleCards = new ArrayList<>();

    private Mode mode = Mode.LOAD;
    private FilterTab filterTab = FilterTab.MANUAL;
    private int currentPage = 0;
    private boolean masked;
    private List<String> activeModWarnings = List.of();
    private String pendingModMismatchSlotId;

    /**
     * Creates a {@code SaveLoadScreen} bound to {@code session} and {@code screenManager}.
     *
     * @param session       active script session
     * @param screenManager UI screen manager
     */
    public SaveLoadScreen(ScriptSession session, ScreenManager screenManager) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.screenManager = screenManager;

        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(90.0f, 60.0f);

        Frame panel = new Frame();
        UiMediaSupport.styleModalCard(panel);

        VBox mainLayout = new VBox();
        mainLayout.setSpacing(18.0f);
        mainLayout.setFillWidth(true);

        HBox topBar = new HBox();
        topBar.setSpacing(18.0f);
        topBar.setAlignCenterY(true);

        this.headerTitle = UiMediaSupport.createTitleText("Load Game", 34.0f);
        this.manualTabButton = UiMediaSupport.createActionButton("Save Slots", 150.0f, 40.0f,
                () -> setFilterTab(FilterTab.MANUAL));
        this.quickTabButton = UiMediaSupport.createActionButton("Quick Save", 150.0f, 40.0f,
                () -> setFilterTab(FilterTab.QUICK));
        this.autoTabButton = UiMediaSupport.createActionButton("Auto Save", 150.0f, 40.0f,
                () -> setFilterTab(FilterTab.AUTO));
        this.closeButton = UiMediaSupport.createActionButton("Back", 120.0f, 40.0f, this::closeScreen);

        topBar.addChild(headerTitle);
        topBar.addChild(manualTabButton);
        topBar.addChild(quickTabButton);
        topBar.addChild(autoTabButton);
        topBar.addChild(closeButton);

        HBox saveNameRow = new HBox();
        saveNameRow.setSpacing(12.0f);
        saveNameRow.setAlignCenterY(true);
        this.saveNameLabel = UiMediaSupport.createMutedText("Save Label:", 20.0f);
        saveNameRow.addChild(saveNameLabel);
        this.customNameInput = new TextInput("", text -> {});
        this.customNameInput.setPreferredSize(480.0f, 40.0f);
        this.customNameInput.setPlaceholder("Optional custom save title...");
        saveNameRow.addChild(this.customNameInput);
        this.keyboardButton = UiMediaSupport.createActionButton("Tastatur", 150.0f, 40.0f, this::toggleKeyboard);
        saveNameRow.addChild(this.keyboardButton);

        this.slotGrid = new Grid(3, 2);
        this.slotGrid.setSpacing(18.0f, 18.0f);

        this.pageBar = new HBox();
        this.pageBar.setSpacing(10.0f);
        this.pageBar.setAlignCenterY(true);
        for (int p = 0; p < TOTAL_PAGES; p++) {
            final int pageIdx = p;
            TextButton pageBtn = UiMediaSupport.createActionButton(String.valueOf(p + 1), 54.0f, 38.0f,
                    () -> setPage(pageIdx));
            pageButtons.add(pageBtn);
            pageBar.addChild(pageBtn);
        }

        mainLayout.addChild(topBar);
        mainLayout.addChild(saveNameRow);
        mainLayout.addChild(keyboardHolder);
        keyboardHolder.setVisible(false);
        UiMediaSupport.styleElevatedCard(modWarningBox);
        modWarningBox.setBorderColorHex(ThemePalette.WARNING);
        modWarningContent.setSpacing(8.0f).setFillWidth(true);
        modWarningBox.addChild(modWarningContent);
        modWarningBox.setVisible(false);
        mainLayout.addChild(slotGrid);
        mainLayout.addChild(pageBar);
        panel.addChild(mainLayout);
        // Als Überlagerung, damit die ausgeblendete Warnung den Speicherkarten keine Höhe nimmt.
        panel.addChild(modWarningBox);
        backdrop.addChild(panel);
        setRoot(backdrop);

        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::closeScreen);
        applyLocalizedLabels();
        session.getLocalizationManager().addLanguageChangeListener(ignored -> applyLocalizedLabels());
        refreshSlots();
    }

    /**
     * Updates header, filter tabs, and action labels from {@link LocalizationManager}.
     */
    public void applyLocalizedLabels() {
        LocalizationManager loc = session.getLocalizationManager();
        headerTitle.setText(mode == Mode.SAVE
                ? UiTranslations.resolve(loc, "ui.save_game", "Save Game")
                : UiTranslations.resolve(loc, "ui.load_game", "Load Game"));
        manualTabButton.setText(UiTranslations.resolve(loc, "ui.save_slots", "Save Slots"));
        quickTabButton.setText(UiTranslations.resolve(loc, "ui.quick_save", "Quick Save"));
        autoTabButton.setText(UiTranslations.resolve(loc, "ui.auto_save", "Auto Save"));
        closeButton.setText(UiTranslations.resolve(loc, "ui.back", "Back"));
        saveNameLabel.setText(UiTranslations.resolve(loc, "ui.save_label", "Save Label:"));
        String actionText = mode == Mode.SAVE
                ? UiTranslations.resolve(loc, "ui.save", "Save")
                : UiTranslations.resolve(loc, "ui.load", "Load");
        String deleteText = UiTranslations.resolve(loc, "ui.delete", "Delete");
        for (SlotCardView card : visibleCards) {
            card.getActionButton().setText(actionText);
            card.getDeleteButton().setText(deleteText);
        }
    }

    /**
     * Öffnet oder schließt die Bildschirmtastatur für den Spielstandnamen ({@code #1921}). Solange sie offen ist,
     * ersetzt sie die Slot-Liste und hat den Fokus.
     */
    public void toggleKeyboard() {
        boolean open = !keyboardHolder.isVisible();
        if (open) {
            if (keyboard == null) {
                LocalizationManager loc = session.getLocalizationManager();
                String language = loc.getCurrentLanguage();
                keyboard = new OnScreenVirtualKeyboard(customNameInput, OnScreenVirtualKeyboard.layoutFor(
                        "deutsch".equalsIgnoreCase(language) ? "de" : language));
                keyboard.setLocalization(loc);
                keyboard.setOnDone(this::toggleKeyboard);
                keyboardHolder.addChild(keyboard);
            }
            keyboard.rearm();
        }
        keyboardHolder.setVisible(open);
        slotGrid.setVisible(!open);
        pageBar.setVisible(!open && filterTab == FilterTab.MANUAL);
        if (screenManager != null) {
            screenManager.requestFocus(open ? keyboard : keyboardButton);
        }
    }

    /**
     * Die offene Bildschirmtastatur.
     *
     * @return Tastatur oder {@code null}
     */
    public OnScreenVirtualKeyboard getVirtualKeyboard() {
        return keyboardHolder.isVisible() ? keyboard : null;
    }

    @Override
    public void onHide() {
        if (keyboardHolder.isVisible()) {
            toggleKeyboard();
        }
    }

    private String shown(String text) {
        return masked ? StreamerPrivacyMaskMode.mask(text) : text;
    }

    @Override
    public void update(double dt) {
        // Streamer-Modus (#1966) wirkt auch, während der Screen offen ist.
        if (masked != session.getPreferencesState().isStreamerMode()) {
            refreshSlots();
        }
        super.update(dt);
    }

    @Override
    public void onShow() {
        applyLocalizedLabels();
        refreshSlots();
    }

    /**
     * Switches between {@link Mode#SAVE} and {@link Mode#LOAD} and refreshes slots.
     *
     * @param mode target mode
     */
    public void setMode(Mode mode) {
        this.mode = Objects.requireNonNull(mode, "mode must not be null");
        LocalizationManager loc = session.getLocalizationManager();
        headerTitle.setText(mode == Mode.SAVE
                ? UiTranslations.resolve(loc, "ui.save_game", "Save Game")
                : UiTranslations.resolve(loc, "ui.load_game", "Load Game"));
        customNameInput.setVisible(mode == Mode.SAVE);
        keyboardButton.setVisible(mode == Mode.SAVE);
        if (mode != Mode.SAVE && keyboardHolder.isVisible()) {
            toggleKeyboard();
        }
        refreshSlots();
    }

    /**
     * Returns the mode value.
     *
     * @return the resulting value
     */
    public Mode getMode() {
        return mode;
    }

    /**
     * Selects the active slot filter tab ({@code MANUAL}, {@code QUICK}, or {@code AUTO}).
     *
     * @param tab target slot category tab
     */
    public void setFilterTab(FilterTab tab) {
        this.filterTab = Objects.requireNonNull(tab, "tab must not be null");
        refreshSlots();
    }

    /**
     * Returns the active slot filter tab.
     *
     * @return active {@link FilterTab}
     */
    public FilterTab getFilterTab() {
        return filterTab;
    }

    /**
     * Navigates to a 0-based page index in {@code [0, TOTAL_PAGES - 1]}.
     *
     * @param pageIndex target 0-based page index
     */
    public void setPage(int pageIndex) {
        this.currentPage = Math.max(0, Math.min(TOTAL_PAGES - 1, pageIndex));
        refreshSlots();
    }

    /**
     * Returns the 0-based current save page index.
     *
     * @return current page index
     */
    public int getCurrentPage() {
        return currentPage;
    }

    /**
     * Reloads slot metadata from {@link SaveManager} and rebuilds the slot grid.
     */
    public void refreshSlots() {
        masked = session.getPreferencesState().isStreamerMode();
        if (masked) {
            customNameInput.setText(StreamerPrivacyMaskMode.mask(customNameInput.getText()));
        }
        manualTabButton.setSelected(filterTab == FilterTab.MANUAL);
        quickTabButton.setSelected(filterTab == FilterTab.QUICK);
        autoTabButton.setSelected(filterTab == FilterTab.AUTO);
        pageBar.setVisible(filterTab == FilterTab.MANUAL);
        for (int i = 0; i < pageButtons.size(); i++) {
            pageButtons.get(i).setSelected(i == currentPage);
        }

        slotGrid.clearChildren();
        visibleCards.clear();

        SaveManager saveManager = session.getSaveManager();
        if (saveManager == null) {
            return;
        }

        try {
            if (filterTab == FilterTab.MANUAL) {
                for (int i = 0; i < SLOTS_PER_PAGE; i++) {
                    String slotId = SaveManager.slotIdForPage(currentPage, i, SLOTS_PER_PAGE);
                    addSlotCard(slotId, saveManager.readSlotMetadata(slotId).orElse(null));
                }
            } else if (filterTab == FilterTab.QUICK) {
                Optional<SaveSlotData.SaveMetadata> quickMeta = saveManager
                        .readSlotMetadata(SaveManager.QUICK_SAVE_SLOT);
                addSlotCard(SaveManager.QUICK_SAVE_SLOT, quickMeta.orElse(null));
            } else {
                for (int i = 1; i <= saveManager.getAutoSaveSlotCount(); i++) {
                    String autoId = SaveManager.AUTO_SAVE_PREFIX + i;
                    Optional<SaveSlotData.SaveMetadata> meta = saveManager.readSlotMetadata(autoId);
                    addSlotCard(autoId, meta.orElse(null));
                }
            }
        } catch (IOException ex) {
            session.getEngineApi().logError("Failed to list save slots: " + ex.getMessage(), ex);
        }
    }

    private void addSlotCard(String slotId, SaveSlotData.SaveMetadata meta) {
        boolean occupied = meta != null;
        Frame card = new Frame();
        UiMediaSupport.styleElevatedCard(card);
        card.setPreferredSize(510.0f, 250.0f);

        HBox cardRow = new HBox();
        cardRow.setSpacing(14.0f);
        cardRow.setFillHeight(true);

        UiMediaSupport.PreviewImageNode thumb = new UiMediaSupport.PreviewImageNode();
        thumb.setPreferredSize(180.0f, 110.0f);
        if (occupied && meta.thumbnailPng().length > 0) {
            thumb.setPngBytes(meta.thumbnailPng());
        } else {
            thumb.setPlaceholderLabel(occupied ? "SAVED" : "EMPTY");
        }

        VBox infoCol = new VBox();
        infoCol.setSpacing(8.0f);
        infoCol.setFillWidth(true);

        String title = occupied
                ? (meta.customName() != null && !meta.customName().isBlank() ? meta.customName() : slotId)
                : slotId + " (Empty)";
        TextWidget titleLbl = UiMediaSupport.createTitleText(shown(title), 22.0f);

        String metaStr = occupied
                ? UiMediaSupport.formatTimestamp(meta.savedAt()) + " | "
                        + UiMediaSupport.formatPlaytime(meta.playtimeSeconds())
                : "No save data";
        TextWidget metaLbl = UiMediaSupport.createMutedText(metaStr, 16.0f);

        String previewStr = occupied && meta.dialoguePreview() != null ? meta.dialoguePreview() : "";
        TextWidget previewLbl = UiMediaSupport.createMutedText(shown(previewStr), 17.0f);

        HBox actionRow = new HBox();
        actionRow.setSpacing(10.0f);

        LocalizationManager loc = session.getLocalizationManager();
        String actionText = mode == Mode.SAVE
                ? UiTranslations.resolve(loc, "ui.save", "Save")
                : UiTranslations.resolve(loc, "ui.load", "Load");
        TextButton actionBtn = UiMediaSupport.createActionButton(actionText, 110.0f, 34.0f,
                () -> handleSlotAction(slotId));
        actionBtn.setEnabled(mode == Mode.SAVE || occupied);
        if (!actionBtn.isEnabled()) {
            actionBtn.setAlpha(0.45f);
        }

        String deleteText = UiTranslations.resolve(loc, "ui.delete", "Delete");
        TextButton deleteBtn = UiMediaSupport.styleActionButton(
                new HoldDeleteButton(deleteText, () -> handleSlotDelete(slotId)), 100.0f, 34.0f);
        deleteBtn.setEnabled(occupied);
        deleteBtn.setBorderColorHex(occupied ? ThemePalette.ERROR : ThemePalette.BORDER);
        if (!occupied) {
            deleteBtn.setAlpha(0.45f);
        }

        actionRow.addChild(actionBtn);
        actionRow.addChild(deleteBtn);

        infoCol.addChild(titleLbl);
        infoCol.addChild(metaLbl);
        infoCol.addChild(previewLbl);
        infoCol.addChild(actionRow);

        cardRow.addChild(thumb);
        cardRow.addChild(infoCol);
        card.addChild(cardRow);

        slotGrid.addChild(card);
        visibleCards.add(new SlotCardView(
                slotId, card, thumb, titleLbl, metaLbl, previewLbl, actionBtn, deleteBtn, occupied
        ));
    }

    /**
     * Executes save or load for the given {@code slotId} according to the active {@link Mode}.
     *
     * @param slotId save slot identifier
     */
    public void handleSlotAction(String slotId) {
        try {
            if (mode == Mode.SAVE) {
                if (screenManager != null && session.getSaveManager().slotExists(slotId)) {
                    ConfirmationDialogScreen dialog = getOrCreateConfirmDialog();
                    dialog.configure(
                            "Spielstand überschreiben?",
                            "Slot '" + slotId + "' ist belegt. Überschreiben?",
                            "Überschreiben",
                            "Abbrechen",
                            () -> executeSaveToSlot(slotId),
                            null
                    );
                    screenManager.showScreen(dialog);
                    return;
                }
                executeSaveToSlot(slotId);
            } else if (session.getSaveManager().slotExists(slotId)) {
                List<SaveSlotData.SavedMod> savedMods = session.getSaveManager().readSlotActiveMods(slotId);
                List<String> warnings = SaveModCompatibility.warnings(savedMods, session.getActiveMods());
                if (!warnings.isEmpty()) {
                    showModMismatchWarning(slotId, warnings);
                    return;
                }
                executeLoadFromSlot(slotId);
            }
        } catch (IOException ex) {
            session.getEngineApi().logError("Save/Load failed for slot '" + slotId + "': " + ex.getMessage(), ex);
        }
    }

    private void executeLoadFromSlot(String slotId) throws IOException {
        dismissModMismatchWarning();
        session.loadFromSlot(slotId);
        closeScreen();
        if (screenManager != null) {
            screenManager.hideScreen(MainMenuScreen.SCREEN_NAME);
        }
    }

    private void showModMismatchWarning(String slotId, List<String> warnings) {
        this.pendingModMismatchSlotId = slotId;
        this.activeModWarnings = List.copyOf(warnings);
        modWarningContent.clearChildren();
        modWarningContent.addChild(UiMediaSupport.createTitleText("Abweichende Mod-Liste im Spielstand", 22.0f));
        modWarningContent.addChild(SaveModMismatchPanel.panel(warnings));
        HBox buttons = new HBox().setSpacing(12.0f).setAlignCenterY(true);
        TextButton loadAnyway = UiMediaSupport.createActionButton(
                "Trotzdem laden", 190.0f, 38.0f, this::confirmModMismatchLoad);
        loadAnyway.setId("save-mod-load-anyway");
        TextButton cancel = UiMediaSupport.createActionButton(
                "Abbrechen", 150.0f, 38.0f, this::dismissModMismatchWarning);
        cancel.setId("save-mod-cancel");
        buttons.addChild(loadAnyway);
        buttons.addChild(cancel);
        modWarningContent.addChild(buttons);
        modWarningBox.setVisible(true);
    }

    /**
     * Lädt den zuletzt wegen abweichender Mods angehaltenen Spielstand nach Bestätigung ({@code #5850}).
     */
    public void confirmModMismatchLoad() {
        String slotId = pendingModMismatchSlotId;
        if (slotId == null) {
            return;
        }
        try {
            executeLoadFromSlot(slotId);
        } catch (IOException ex) {
            session.getEngineApi().logError("Load failed for slot '" + slotId + "': " + ex.getMessage(), ex);
        }
    }

    /**
     * Blendet die Mod-Warnung aus und bricht den ausstehenden Ladevorgang ab ({@code #5850}).
     */
    public void dismissModMismatchWarning() {
        this.pendingModMismatchSlotId = null;
        this.activeModWarnings = List.of();
        modWarningContent.clearChildren();
        modWarningBox.setVisible(false);
    }

    /**
     * Liefert die aktuell angezeigten Mod-Warnungen beim Laden ({@code #5850}).
     *
     * @return unveränderliche Warnungsliste (leer ohne Abweichung)
     */
    public List<String> getActiveModWarnings() {
        return activeModWarnings;
    }

    /**
     * Liefert den Container der Mod-Warnung ({@code #5850}).
     *
     * @return Warnungs-Container
     */
    public UiNode getModWarningBox() {
        return modWarningBox;
    }

    private void executeSaveToSlot(String slotId) {
        try {
            String label = customNameInput.getText();
            session.saveToSlot(slotId, label, 0, 0, null);
            refreshSlots();
        } catch (IOException ex) {
            session.getEngineApi().logError("Save failed for slot '" + slotId + "': " + ex.getMessage(), ex);
        }
    }

    private ConfirmationDialogScreen getOrCreateConfirmDialog() {
        Screen existing = screenManager.getScreen(ConfirmationDialogScreen.SCREEN_NAME);
        if (existing instanceof ConfirmationDialogScreen dialog) {
            return dialog;
        }
        ConfirmationDialogScreen dialog = new ConfirmationDialogScreen(screenManager);
        dialog.setVisible(false);
        screenManager.registerScreen(dialog);
        return dialog;
    }

    /**
     * Deletes {@code slotId} from disk and refreshes the grid.
     *
     * @param slotId save slot identifier
     */
    public void handleSlotDelete(String slotId) {
        try {
            if (session.getSaveManager().deleteSlot(slotId)) {
                refreshSlots();
            }
        } catch (IOException ex) {
            session.getEngineApi().logError("Delete failed for slot '" + slotId + "': " + ex.getMessage(), ex);
        }
    }

    private void closeScreen() {
        if (screenManager != null) {
            screenManager.hideScreen(SCREEN_NAME);
        } else {
            setVisible(false);
            onHide();
        }
    }

    /**
     * Returns the visibleCards value.
     *
     * @return the resulting value
     */
    public List<SlotCardView> getVisibleCards() {
        return Collections.unmodifiableList(visibleCards);
    }

    /**
     * Returns the customNameInput value.
     *
     * @return the resulting value
     */
    public TextInput getCustomNameInput() {
        return customNameInput;
    }

    /**
     * Returns the pageButtons value.
     *
     * @return the resulting value
     */
    public List<TextButton> getPageButtons() {
        return Collections.unmodifiableList(pageButtons);
    }
}
