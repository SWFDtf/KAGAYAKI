package de.swfdtf.ui;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.audio.TextToSpeechService;
import de.swfdtf.graphics.ColorBlindnessFilter;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.LocalizationManager;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Built-in Dark-Slate Preferences screen ({@code Z = 400}, modal) exposing live audio sliders,
 * text speed &amp; auto-advance sliders, display/skip toggles, Dialogue Mode &amp; Render Mode controls,
 * live {@link LocalizationManager} language switching, accessibility controls, and disk persistence.
 */
public class PreferencesScreen extends Screen {

    /** Canonical screen registry name. */
    public static final String SCREEN_NAME = "preferences";

    private static final List<String> DIALOGUE_MODES = List.of("ADV", "NVL", "BUBBLE");

    private final ScriptSession session;
    private final ScreenManager screenManager;
    private FontManager fontManager;

    private final TextWidget headerTitle;
    private final TextButton saveAndCloseButton;
    private final Slider masterSlider;
    private VBox extraColumn;
    private final Slider musicSlider;
    private final Slider sfxSlider;
    private final Slider voiceSlider;
    private final Slider ambientSlider;
    private final Slider textSpeedSlider;
    private final Slider autoDelaySlider;
    private final Slider uiScaleSlider;
    private final Slider gamepadDeadzoneSlider;

    private final TextButton fullscreenToggle;
    private final TextButton skipUnreadToggle;
    private final TextButton skipAfterChoicesToggle;
    private final TextButton dialogueModeButton;
    private final TextButton languageButton;
    private final TextButton secondSubtitleButton;
    private final TextButton secondStyleButton;
    private final TextButton writingButton;
    private final TextButton renderModeButton;
    private final TextButton selfVoicingToggle;
    private final TextButton dyslexiaFontToggle;
    private final TextButton bionicToggle;
    private final TextButton colorVisionToggle;
    private final TextButton switchScanToggle;
    private final TextButton statHintsToggle;
    private final TextButton flashProtectionToggle;
    private final TextButton wireframeToggle;
    private final TextButton uiRumbleToggle;
    private final TextButton streamerToggle;
    private final TextButton dwellClickButton;
    private final TextButton deviceProfileButton;
    private final GlobalUiScaleSlider layoutScaleSlider;
    private final TextButton ripplesToggle;

    /**
     * Creates a {@code PreferencesScreen} bound to {@code session} and {@code screenManager}.
     *
     * @param session       active script session
     * @param screenManager UI screen manager
     */
    public PreferencesScreen(ScriptSession session, ScreenManager screenManager) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        setTransitionDurationSeconds(0.12);
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.screenManager = screenManager;
        this.fontManager = session.getEngineApi().getService(FontManager.class);

        PreferencesState prefs = session.getPreferencesState();

        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(120.0f, 60.0f);

        Frame panel = new Frame();
        UiMediaSupport.styleModalCard(panel);

        VBox mainBox = new VBox();
        mainBox.setSpacing(18.0f);
        mainBox.setFillWidth(true);

        HBox header = new HBox();
        header.setSpacing(20.0f);
        header.setAlignCenterY(true);
        this.headerTitle = UiMediaSupport.createTitleText("Preferences", 34.0f);
        this.saveAndCloseButton = UiMediaSupport.createActionButton("Save & Close", 180.0f, 40.0f, this::saveAndClose);
        header.addChild(headerTitle);
        header.addChild(saveAndCloseButton);
        // In der Kopfzeile: die beiden Spalten sind bei 1080p schon voll.
        header.addChild(UiMediaSupport.createActionButton("Datenschutz …", 200.0f, 40.0f, () -> {
            if (screenManager != null && screenManager.getScreen(PrivacyMenuScreen.SCREEN_NAME) != null) {
                screenManager.showScreen(PrivacyMenuScreen.SCREEN_NAME);
            }
        }));

        Grid columns = new Grid(2, 1);
        columns.setSpacing(32.0f, 16.0f);

        VBox leftCol = new VBox();
        leftCol.setSpacing(12.0f);
        leftCol.setFillWidth(true);

        this.masterSlider = addSliderRow(leftCol, "Master Volume", prefs.getMasterVolume(), 0.0f, 1.0f, val -> {
            prefs.setMasterVolume(val);
            syncAudioVolumes();
        });
        this.musicSlider = addSliderRow(leftCol, "Music Volume", prefs.getMusicVolume(), 0.0f, 1.0f, val -> {
            prefs.setMusicVolume(val);
            syncAudioVolumes();
        });
        this.sfxSlider = addSliderRow(leftCol, "SFX Volume", prefs.getSoundVolume(), 0.0f, 1.0f, val -> {
            prefs.setSoundVolume(val);
            syncAudioVolumes();
        });
        this.voiceSlider = addSliderRow(leftCol, "Voice Volume", prefs.getVoiceVolume(), 0.0f, 1.0f, val -> {
            prefs.setVoiceVolume(val);
            syncAudioVolumes();
        });
        this.ambientSlider = addSliderRow(leftCol, "Ambient Volume", prefs.getAmbientVolume(), 0.0f, 1.0f, val -> {
            prefs.setAmbientVolume(val);
            syncAudioVolumes();
        });
        this.textSpeedSlider = addSliderRow(leftCol, "Text Speed (CPS)", prefs.getTextSpeedCps(), 0.0f, 120.0f,
                prefs::setTextSpeedCps);
        this.autoDelaySlider = addSliderRow(leftCol, "Auto-Advance Delay (s)",
                prefs.getAutoForwardDelaySeconds(), 0.5f, 10.0f, prefs::setAutoForwardDelaySeconds);
        this.wireframeToggle = addToggleRow(leftCol, "Wireframe Skin", prefs.isWireframeSkin(), () -> {
            prefs.setWireframeSkin(!prefs.isWireframeSkin());
            refreshLabels();
        });
        this.dwellClickButton = addSelectorRow(leftCol, "Dwell Click", "OFF", () -> {
            List<Double> seconds = List.of(0.0, 0.3, 0.6, 1.0, 1.5, 2.0);
            prefs.setDwellClickSeconds(
                    seconds.get((seconds.indexOf(prefs.getDwellClickSeconds()) + 1) % seconds.size()));
            refreshLabels();
        });
        this.deviceProfileButton = addSelectorRow(leftCol, "Device Profile", prefs.getDeviceProfile(), () -> {
            List<String> names = new java.util.ArrayList<>(List.of("auto"));
            DeviceSafeAreaProfiles.ALL.forEach(profile -> names.add(profile.name()));
            prefs.setDeviceProfile(names.get((names.indexOf(prefs.getDeviceProfile()) + 1) % names.size()));
            refreshLabels();
        });
        this.layoutScaleSlider = new GlobalUiScaleSlider(prefs.getUiScale(), prefs::setUiScale);
        addRow(leftCol, "UI Scale", layoutScaleSlider);
        this.uiRumbleToggle = addToggleRow(leftCol, "UI Rumble", prefs.isUiRumble(), () -> {
            prefs.setUiRumble(!prefs.isUiRumble());
            refreshLabels();
        });
        this.streamerToggle = addToggleRow(leftCol, "Streamer Mode [F6]", prefs.isStreamerMode(), () -> {
            prefs.setStreamerMode(!prefs.isStreamerMode());
            refreshLabels();
        });

        this.ripplesToggle = addToggleRow(leftCol, "Click Ripples", prefs.isClickRipples(), () -> {
            prefs.setClickRipples(!prefs.isClickRipples());
            refreshLabels();
        });
        addSelectorRow(leftCol, "Captions", "Style …", () -> {
            if (screenManager != null) {
                screenManager.showScreen(MenusModsAudio.CAPTION_SCREEN);
            }
        });

        addSelectorRow(leftCol, "A/V Sync", "Test …", () -> {
            if (screenManager != null) {
                screenManager.showScreen(MenusModsAudio.LATENCY_SCREEN);
            }
        });

        VBox rightCol = new VBox();
        rightCol.setSpacing(12.0f);
        rightCol.setFillWidth(true);

        this.fullscreenToggle = addToggleRow(rightCol, "Fullscreen", prefs.isFullscreen(), () -> {
            prefs.setFullscreen(!prefs.isFullscreen());
            refreshLabels();
        });
        this.skipUnreadToggle = addToggleRow(rightCol, "Skip Unread", prefs.isSkipUnread(), () -> {
            prefs.setSkipUnread(!prefs.isSkipUnread());
            refreshLabels();
        });
        this.skipAfterChoicesToggle = addToggleRow(rightCol, "Skip After Choices", prefs.isSkipAfterChoices(), () -> {
            prefs.setSkipAfterChoices(!prefs.isSkipAfterChoices());
            refreshLabels();
        });
        this.dialogueModeButton = addSelectorRow(
                rightCol, "Dialogue Mode", prefs.getDialogueMode(), this::cycleDialogueMode);
        this.languageButton = addSelectorRow(rightCol, "Language", prefs.getLanguage(), this::cycleLanguage);
        this.secondSubtitleButton = addSelectorRow(rightCol, "2nd Subtitles", "OFF", this::cycleSecondSubtitle);
        this.secondStyleButton = UiMediaSupport.createActionButton("", 160.0f, 38.0f, this::cycleSecondSubtitleStyle);
        secondSubtitleButton.getParent().addChild(secondStyleButton);
        // #2750: nur für Japanisch und Chinesisch sichtbar.
        this.writingButton = UiMediaSupport.createActionButton("", 160.0f, 38.0f, () -> {
            prefs.setVerticalReading(!prefs.isVerticalReading());
            refreshLabels();
        });
        languageButton.getParent().addChild(writingButton);
        this.renderModeButton = addSelectorRow(rightCol, "Render Mode", prefs.getRenderMode(), this::toggleRenderMode);
        this.selfVoicingToggle = addToggleRow(rightCol, "Self-Voicing [V]", prefs.isSelfVoicing(), () -> {
            boolean next = !prefs.isSelfVoicing();
            prefs.setSelfVoicing(next);
            TextToSpeechService tts = UiMediaSupport.findTtsService(session);
            if (tts != null) {
                tts.setEnabled(next);
            }
            refreshLabels();
        });
        this.dyslexiaFontToggle = addToggleRow(
                rightCol, "High-Contrast Dyslexia Font", prefs.isHighContrastDyslexiaFont(), () -> {
                    boolean next = !prefs.isHighContrastDyslexiaFont();
                    prefs.setHighContrastDyslexiaFont(next);
                    if (fontManager != null) {
                        if (next) {
                            DyslexiaTypographyProfile.DEFAULT.activate(fontManager, screenManager);
                        } else {
                            DyslexiaTypographyProfile.deactivate(fontManager, screenManager);
                        }
                    }
                    ColorBlindnessFilter filter = session.getEngineApi().getService(ColorBlindnessFilter.class);
                    if (filter != null) {
                        filter.setMode(next
                                ? ColorBlindnessFilter.AccessibilityMode.HIGH_CONTRAST
                                : ColorBlindnessFilter.AccessibilityMode.NONE);
                    }
                    refreshLabels();
                });
        // Neben dem Schalter statt als eigene Zeile, damit die Spalte in 1080p passt (#2773).
        this.bionicToggle = UiMediaSupport.createActionButton("", 160.0f, 56.0f, () -> {
            prefs.setBionicReading(!prefs.isBionicReading());
            if (fontManager != null) {
                fontManager.setBionicReading(prefs.isBionicReading());
            }
            refreshLabels();
        });
        bionicToggle.setId("prefs-bionic");
        dyslexiaFontToggle.getParent().addChild(bionicToggle);
        this.colorVisionToggle = addToggleRow(rightCol, "Color Vision", false, () -> {
            List<String> modes = List.of("none", "protanopia", "deuteranopia", "tritanopia");
            prefs.setColorVision(modes.get((modes.indexOf(prefs.getColorVision()) + 1) % modes.size()));
            ColorVisionSupport vision = session.getEngineApi().getService(ColorVisionSupport.class);
            if (vision != null) {
                vision.apply(prefs);
            }
            refreshLabels();
        });
        this.statHintsToggle = addToggleRow(rightCol, "Choice Stat Hints", prefs.isChoiceStatHints(), () -> {
            prefs.setChoiceStatHints(!prefs.isChoiceStatHints());
            refreshStatHintsToggle();
        });
        this.switchScanToggle = addToggleRow(rightCol, "Switch Scanning", false, () -> {
            List<Double> intervals = List.of(0.0, 1.0, 1.5, 2.0);
            prefs.setSwitchScanSeconds(
                    intervals.get((intervals.indexOf(prefs.getSwitchScanSeconds()) + 1) % intervals.size()));
            refreshLabels();
        });
        this.flashProtectionToggle = addToggleRow(rightCol, "Flash Protection", prefs.isFlashProtection(), () -> {
            prefs.setFlashProtection(!prefs.isFlashProtection());
            refreshLabels();
        });
        this.uiScaleSlider = addSliderRow(rightCol, "UI Text Scale", prefs.getUiTextScale(), 0.75f, 1.75f, val -> {
            prefs.setUiTextScale(val);
            if (fontManager != null) {
                fontManager.setGlobalTextScale(val);
            }
        });
        this.gamepadDeadzoneSlider = addSliderRow(
                rightCol, "Gamepad Deadzone", prefs.getGamepadDeadzone(), 0.05f, 0.80f, val -> {
                    prefs.setGamepadDeadzone(val);
                    session.getEngineApi().getInput().setGamepadDeadzone(prefs.getGamepadDeadzone());
                    if (screenManager != null) {
                        screenManager.getGamepadRouter().setDeadzone(prefs.getGamepadDeadzone());
                    }
                });

        gamepadDeadzoneSlider.setPreferredSize(160.0f, 34.0f);
        TextButton calibrate = UiMediaSupport.createActionButton("Kalibrieren", 340.0f, 38.0f,
                this::openCalibration);
        gamepadDeadzoneSlider.getParent().addChild(calibrate);

        TextButton[] actionBar = new TextButton[1];
        actionBar[0] = UiMediaSupport.createActionButton(actionBarLabel(prefs.getActionBar()), 240.0f, 38.0f, () -> {
            PreferencesState state = session.getPreferencesState();
            state.setActionBar(switch (state.getActionBar()) {
                case ActionPillScreen.OFF -> ActionPillScreen.PILL;
                case ActionPillScreen.PILL -> ActionPillScreen.ONE_HAND;
                default -> ActionPillScreen.OFF;
            });
            actionBar[0].setText(actionBarLabel(state.getActionBar()));
        });
        dwellClickButton.getParent().addChild(actionBar[0]);

        columns.addChild(leftCol);
        columns.addChild(rightCol);
        this.extraColumn = rightCol;
        mainBox.addChild(header);
        mainBox.addChild(columns);
        panel.addChild(mainBox);
        backdrop.addChild(panel);
        setRoot(backdrop);

        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, this::saveAndClose);
        session.getLocalizationManager().addLanguageChangeListener(ignored -> refreshLabels());
        refreshLabels();
    }

    private void refreshStatHintsToggle() {
        boolean on = session.getPreferencesState().isChoiceStatHints();
        statHintsToggle.setText(on ? "ON" : "OFF");
        statHintsToggle.setSelected(on);
    }

    private Slider addSliderRow(
            VBox container,
            String labelText,
            float initial,
            float min,
            float max,
            java.util.function.Consumer<Float> onChange
    ) {
        Slider slider = new Slider(initial, min, max, onChange);
        addRow(container, labelText, slider);
        return slider;
    }

    private void addRow(VBox container, String labelText, Slider slider) {
        HBox row = new HBox();
        row.setSpacing(14.0f);
        row.setAlignCenterY(true);
        TextWidget label = UiMediaSupport.createTitleText(labelText, 19.0f);
        label.setPreferredSize(240.0f, 34.0f);
        slider.setPreferredSize(420.0f, 34.0f);
        row.addChild(label);
        row.addChild(slider);
        container.addChild(row);
    }

    private TextButton addToggleRow(VBox container, String labelText, boolean initial, Runnable action) {
        HBox row = new HBox();
        row.setSpacing(14.0f);
        row.setAlignCenterY(true);
        TextWidget label = UiMediaSupport.createTitleText(labelText, 19.0f);
        label.setPreferredSize(320.0f, 38.0f);
        TextButton btn = UiMediaSupport.createActionButton(initial ? "ON" : "OFF", 160.0f, 38.0f, action);
        btn.setSelected(initial);
        row.addChild(label);
        row.addChild(btn);
        container.addChild(row);
        return btn;
    }

    /**
     * Weitere Zeile in der rechten Spalte; die Aufschrift folgt jedem Klick.
     *
     * @param labelText Beschriftung
     * @param value     Aufschrift der Schaltfläche
     * @param action    Klick
     * @return Schaltfläche
     */
    TextButton addExtraRow(String labelText, java.util.function.Supplier<String> value, Runnable action) {
        TextButton[] button = new TextButton[1];
        button[0] = addSelectorRow(extraColumn, labelText, value.get(), () -> {
            action.run();
            button[0].setText(value.get());
        });
        return button[0];
    }

    private static String actionBarLabel(String mode) {
        return switch (mode) {
            case ActionPillScreen.PILL -> "Pille";
            case ActionPillScreen.ONE_HAND -> "Einhand";
            default -> "Leiste";
        };
    }

    // Der Assistent wird beim ersten Öffnen angelegt (#2458).
    private void openCalibration() {
        if (screenManager == null) {
            return;
        }
        if (screenManager.getScreen(CalibrationWizardScreen.SCREEN_NAME) == null) {
            screenManager.registerScreen(new CalibrationWizardScreen(session.getEngineApi().getInput(),
                    session.getPreferencesState(), this::applyCalibration,
                    () -> screenManager.hideScreen(CalibrationWizardScreen.SCREEN_NAME)));
        }
        screenManager.showScreen(CalibrationWizardScreen.SCREEN_NAME);
    }

    private void applyCalibration() {
        PreferencesState prefs = session.getPreferencesState();
        gamepadDeadzoneSlider.setValue(prefs.getGamepadDeadzone());
        session.getEngineApi().getInput().setGamepadDeadzone(prefs.getGamepadDeadzone());
        session.getEngineApi().getInput().setStickOuterThreshold(prefs.getStickOuterThreshold());
        screenManager.getGamepadRouter().setDeadzone(prefs.getGamepadDeadzone());
        savePreferences();
    }

    private TextButton addSelectorRow(VBox container, String labelText, String initialValue, Runnable action) {
        HBox row = new HBox();
        row.setSpacing(14.0f);
        row.setAlignCenterY(true);
        TextWidget label = UiMediaSupport.createTitleText(labelText, 19.0f);
        label.setPreferredSize(320.0f, 38.0f);
        TextButton btn = UiMediaSupport.createActionButton(initialValue, 200.0f, 38.0f, action);
        row.addChild(label);
        row.addChild(btn);
        container.addChild(row);
        return btn;
    }

    @Override
    public void onShow() {
        refreshStatHintsToggle();
        refreshFromPreferences();
    }

    /**
     * Synchronizes all sliders and toggle labels from {@link PreferencesState}.
     */
    public void refreshFromPreferences() {
        PreferencesState prefs = session.getPreferencesState();
        masterSlider.setValue(prefs.getMasterVolume());
        musicSlider.setValue(prefs.getMusicVolume());
        sfxSlider.setValue(prefs.getSoundVolume());
        voiceSlider.setValue(prefs.getVoiceVolume());
        ambientSlider.setValue(prefs.getAmbientVolume());
        textSpeedSlider.setValue(prefs.getTextSpeedCps());
        autoDelaySlider.setValue(prefs.getAutoForwardDelaySeconds());
        uiScaleSlider.setValue(prefs.getUiTextScale());
        layoutScaleSlider.setValue(prefs.getUiScale());
        gamepadDeadzoneSlider.setValue(prefs.getGamepadDeadzone());
        refreshLabels();
    }

    private void refreshLabels() {
        LocalizationManager loc = session.getLocalizationManager();
        headerTitle.setText(UiTranslations.resolve(loc, "ui.preferences", "Preferences"));
        saveAndCloseButton.setText(UiTranslations.resolve(loc, "ui.save_close", "Save & Close"));

        PreferencesState prefs = session.getPreferencesState();
        fullscreenToggle.setText(prefs.isFullscreen() ? "ON" : "OFF");
        fullscreenToggle.setSelected(prefs.isFullscreen());

        colorVisionToggle.setText(prefs.getColorVision().toUpperCase(java.util.Locale.ROOT));
        colorVisionToggle.setSelected(!"none".equals(prefs.getColorVision()));

        double scan = prefs.getSwitchScanSeconds();
        switchScanToggle.setText(scan > 0.0 ? scan + " s" : "OFF");
        switchScanToggle.setSelected(scan > 0.0);

        flashProtectionToggle.setText(prefs.isFlashProtection() ? "ON" : "OFF");
        flashProtectionToggle.setSelected(prefs.isFlashProtection());

        wireframeToggle.setText(prefs.isWireframeSkin() ? "ON" : "OFF");
        uiRumbleToggle.setText(prefs.isUiRumble() ? "ON" : "OFF");
        uiRumbleToggle.setSelected(prefs.isUiRumble());
        boolean rippling = session.getPreferencesState().isClickRipples();
        ripplesToggle.setText(rippling ? "ON" : "OFF");
        ripplesToggle.setSelected(rippling);
        streamerToggle.setText(prefs.isStreamerMode() ? "ON" : "OFF");
        streamerToggle.setSelected(prefs.isStreamerMode());
        wireframeToggle.setSelected(prefs.isWireframeSkin());
        double dwell = prefs.getDwellClickSeconds();
        dwellClickButton.setText(dwell > 0.0 ? dwell + " s" : "OFF");
        deviceProfileButton.setText(prefs.getDeviceProfile());

        skipUnreadToggle.setText(prefs.isSkipUnread() ? "ON" : "OFF");
        skipUnreadToggle.setSelected(prefs.isSkipUnread());

        skipAfterChoicesToggle.setText(prefs.isSkipAfterChoices() ? "ON" : "OFF");
        skipAfterChoicesToggle.setSelected(prefs.isSkipAfterChoices());

        dialogueModeButton.setText(prefs.getDialogueMode());
        languageButton.setText(prefs.getLanguage());
        String second = prefs.getSecondSubtitleLanguage();
        secondSubtitleButton.setText(second.isEmpty() ? "OFF" : second);
        secondStyleButton.setText((int) prefs.getSecondSubtitleSize() + (prefs.isSecondSubtitleAbove() ? " above"
                : " below"));
        renderModeButton.setText(prefs.getRenderMode());
        writingButton.setVisible(PreferencesState.supportsVerticalText(prefs.getLanguage()));
        writingButton.setText(prefs.isVerticalReading() ? "Tategaki" : "Yokogaki");

        selfVoicingToggle.setText(prefs.isSelfVoicing() ? "ON" : "OFF");
        selfVoicingToggle.setSelected(prefs.isSelfVoicing());

        dyslexiaFontToggle.setText(prefs.isHighContrastDyslexiaFont() ? "ON" : "OFF");
        dyslexiaFontToggle.setSelected(prefs.isHighContrastDyslexiaFont());
        // Ein Wort ohne Leerzeichen, sonst bricht der längere Pseudotext um.
        bionicToggle.setText(prefs.isBionicReading() ? "Bionic✓" : "Bionic");
        bionicToggle.setSelected(prefs.isBionicReading());
    }

    /**
     * Cycles through {@code ADV}, {@code NVL}, and {@code BUBBLE} dialogue modes.
     */
    public void cycleDialogueMode() {
        PreferencesState prefs = session.getPreferencesState();
        int idx = DIALOGUE_MODES.indexOf(prefs.getDialogueMode());
        String next = DIALOGUE_MODES.get((idx + 1) % DIALOGUE_MODES.size());
        prefs.setDialogueMode(next);
        refreshLabels();
    }

    /** Cycles the second subtitle line: off, script original, then every available language ({@code #2080}). */
    public void cycleSecondSubtitle() {
        PreferencesState prefs = session.getPreferencesState();
        List<String> choices = new ArrayList<>(List.of("", "original"));
        LocalizationManager loc = session.getLocalizationManager();
        if (loc != null) {
            choices.addAll(loc.getAvailableLanguages());
            // Lesespur in Lateinschrift (#2767), nur wenn es japanische oder koreanische Fassungen gibt.
            if (loc.getAvailableLanguages().stream().anyMatch(l -> l.startsWith("ja") || l.startsWith("ko"))) {
                choices.add("romaji");
            }
        }
        int next = (choices.indexOf(prefs.getSecondSubtitleLanguage()) + 1) % choices.size();
        prefs.setSecondSubtitleLanguage(choices.get(next));
        refreshLabels();
    }

    /** Cycles size, position and color of the second subtitle line. */
    public void cycleSecondSubtitleStyle() {
        PreferencesState prefs = session.getPreferencesState();
        float[] sizes = {18.0f, 22.0f, 28.0f};
        String[] colors = {"#a9c7ff", "#ffe08a", "#b8f2b0"};
        float size = prefs.getSecondSubtitleSize();
        int step = size < 20 ? 0 : size < 25 ? 1 : 2;
        boolean above = prefs.isSecondSubtitleAbove();
        if (step == 2) {
            prefs.setSecondSubtitleAbove(!above);
        }
        prefs.setSecondSubtitleSize(sizes[(step + 1) % 3]);
        prefs.setSecondSubtitleColor(colors[(step + 1) % 3]);
        refreshLabels();
    }

    /**
     * Cycles through available languages in {@link LocalizationManager} and updates live.
     */
    public void cycleLanguage() {
        LocalizationManager loc = session.getLocalizationManager();
        PreferencesState prefs = session.getPreferencesState();
        List<String> languages = new ArrayList<>(loc.getAvailableLanguages());
        if (languages.isEmpty()) {
            return;
        }
        int idx = languages.indexOf(loc.getCurrentLanguage());
        String next = languages.get((idx + 1) % languages.size());
        loc.setLanguage(next);
        prefs.setLanguage(next);
        refreshLabels();
    }

    /**
     * Sets a specific translation language live on both {@link LocalizationManager} and {@link PreferencesState}.
     *
     * @param language target language code
     */
    public void selectLanguage(String language) {
        if (language == null || language.isBlank()) {
            return;
        }
        session.getLocalizationManager().setLanguage(language);
        session.getPreferencesState().setLanguage(language);
        refreshLabels();
    }

    /**
     * Toggles the configured render mode between {@code "2D"} and {@code "3D"}.
     */
    public void toggleRenderMode() {
        PreferencesState prefs = session.getPreferencesState();
        prefs.setRenderMode("3D".equals(prefs.getRenderMode()) ? "2D" : "3D");
        refreshLabels();
    }

    /**
     * Persists {@link PreferencesState} to disk in the session's saves directory.
     */
    public void savePreferences() {
        try {
            session.getPreferencesState().save(session.getSaveManager().getSavesDir());
        } catch (IOException ex) {
            session.getEngineApi().logError("Failed to save preferences: " + ex.getMessage(), ex);
        }
    }

    private void saveAndClose() {
        savePreferences();
        if (screenManager != null) {
            screenManager.hideScreen(SCREEN_NAME);
        } else {
            setVisible(false);
            onHide();
        }
    }

    private void syncAudioVolumes() {
        AudioEngine audio = UiMediaSupport.findAudioEngine(session);
        if (audio != null) {
            audio.syncVolumesFromPreferences();
        }
    }

    /**
     * Sets the fontManager value.
     *
     * @param fontManager the fontManager argument
     */
    public void setFontManager(FontManager fontManager) {
        this.fontManager = fontManager;
    }

    /**
     * Returns the masterSlider value.
     *
     * @return the resulting value
     */
    public Slider getMasterSlider() {
        return masterSlider;
    }

    /**
     * Returns the musicSlider value.
     *
     * @return the resulting value
     */
    public Slider getMusicSlider() {
        return musicSlider;
    }

    /**
     * Returns the sfxSlider value.
     *
     * @return the resulting value
     */
    public Slider getSfxSlider() {
        return sfxSlider;
    }

    /**
     * Returns the voiceSlider value.
     *
     * @return the resulting value
     */
    public Slider getVoiceSlider() {
        return voiceSlider;
    }

    /**
     * Returns the ambientSlider value.
     *
     * @return the resulting value
     */
    public Slider getAmbientSlider() {
        return ambientSlider;
    }

    /**
     * Returns the textSpeedSlider value.
     *
     * @return the resulting value
     */
    public Slider getTextSpeedSlider() {
        return textSpeedSlider;
    }

    /**
     * Returns the autoDelaySlider value.
     *
     * @return the resulting value
     */
    public Slider getAutoDelaySlider() {
        return autoDelaySlider;
    }

    /**
     * Returns the uiScaleSlider value.
     *
     * @return the resulting value
     */
    public Slider getUiScaleSlider() {
        return uiScaleSlider;
    }

    /**
     * Returns the gamepadDeadzoneSlider value.
     *
     * @return the resulting value
     */
    public Slider getGamepadDeadzoneSlider() {
        return gamepadDeadzoneSlider;
    }

    /**
     * Returns the fullscreenToggle value.
     *
     * @return the resulting value
     */
    public TextButton getFullscreenToggle() {
        return fullscreenToggle;
    }

    /**
     * Returns the skipUnreadToggle value.
     *
     * @return the resulting value
     */
    public TextButton getSkipUnreadToggle() {
        return skipUnreadToggle;
    }

    /**
     * Returns the skipAfterChoicesToggle value.
     *
     * @return the resulting value
     */
    public TextButton getSkipAfterChoicesToggle() {
        return skipAfterChoicesToggle;
    }

    /**
     * Returns the dialogueModeButton value.
     *
     * @return the resulting value
     */
    public TextButton getDialogueModeButton() {
        return dialogueModeButton;
    }

    /**
     * Returns the languageButton value.
     *
     * @return the resulting value
     */
    public TextButton getLanguageButton() {
        return languageButton;
    }

    /**
     * Returns the renderModeButton value.
     *
     * @return the resulting value
     */
    public TextButton getRenderModeButton() {
        return renderModeButton;
    }

    /**
     * Returns the selfVoicingToggle value.
     *
     * @return the resulting value
     */
    public TextButton getSelfVoicingToggle() {
        return selfVoicingToggle;
    }

    /**
     * Returns the dyslexiaFontToggle value.
     *
     * @return the resulting value
     */
    public TextButton getDyslexiaFontToggle() {
        return dyslexiaFontToggle;
    }
}
