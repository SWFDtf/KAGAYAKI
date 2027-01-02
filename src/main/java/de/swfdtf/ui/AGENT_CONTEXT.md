# Package `de.swfdtf.ui` — AGENT_CONTEXT

## Zweck des Pakets
Vollständiges Dark-Slate-UI-, Screen-Management-, Widget-, `screen`-AST-Builder-, `LayeredImage`-Widget-, Spiel-Laufzeitkoordinations- (`GameRuntimeCoordinator`) sowie eingebautes VN-Menü- und 3-Modi-Dialog-Subsystem von KAGAYAKI (Meilensteine M6–M7): `ThemePalette` definiert das kanonische Dark-Slate-Farbschema (`#0d0e15` bis `#f85149`); `UiNode`, `Screen` und `ScreenManager` bilden den Z-sortierten Screen-Stack mit Modal-Blockierung, Tastatur-Shortcuts, Timern und Focus-Traversal; 8 Layout-Container (`VBox`, `HBox`, `Grid`, `Fixed`, `Frame`, `WindowBox`, `Viewport`, `VpGrid`) und 13 interaktive Widgets (`TextWidget`, `TextButton`, `ImageButton`, `Hotspot`, `Hotbar`, `Imagemap`, `Bar`, `VBar`, `Slider`, `TextInput`, `DragItem`, `DragGroup`, `CustomDisplayableWidget`) unterstützen `ScreenAstBuilder` zur direkten Instanziierung geparster `.vjava`-`screen`-Definitionen; zudem enthält das Paket die 3 umschaltbaren Dialogmodi (`AdvDialogueScreen`, `NvlDialogueScreen`, `BubbleDialogueScreen` inkl. `Shift+B`-Editor), Quick-Menu/Choice/Input-Overlays (`QuickMenuScreen`, `ChoiceMenuScreen`, `InputOverlayScreen`), sämtliche eingebauten Meta-/System-Screens (`MainMenuScreen`, `SaveLoadScreen`, `PreferencesScreen`, `ControlsScreen`, `AboutScreen`, `HistoryLogScreen`, `GalleryScreen`, `MusicRoomScreen`, `EndingsTreeScreen`, `AchievementsScreen`), `NotificationToastOverlay` sowie `GameRuntimeCoordinator` (`implements GameHost`) zur Verdrahtung aller Laufzeit-Subsysteme mit `EngineApplication`.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`InputManager` in `ScreenManager`, `GameRuntimeCoordinator`; `ProjectDescriptor` in `MainMenuScreen`, `AboutScreen`; `EngineAPI`, `EngineApplication`, `GameHost` in `AboutScreen`, `GameRuntimeCoordinator`; `AccessibilityInputBus` in `PlatformAccessibilityBridge`)
- `de.swfdtf.graphics` (`SceneNode` in `ThemePalette`; `FontManager`, `RenderPipeline2D`, `TextureManager`, `Texture`, `NineSliceDrawable`, `SceneLayer`, `SceneController`, `SpriteNode`, `StyledTextLayout`, `TextTagParser`, `CustomDisplayable`, `RenderMode`, `AnimationEngine`, `TransitionManager`, `IRenderPipeline`, `SceneGraph` in Widgets, `Screen`, `ScreenAstBuilder`, `UiRenderSupport`, `UiMediaSupport`, Dialogue-/Meta-Screens, `GameRuntimeCoordinator`)
- `de.swfdtf.graphics.stage3d` (`LwjglGl3` in `GameRuntimeCoordinator`)
- `de.swfdtf.graphics.stage3d.render` (`Stage3DBackdrop`, `ProjectStage3DAssets` in `GameRuntimeCoordinator`)
- `de.swfdtf.math` (`Rect2f`, `Vec2f`, `ColorMatrix4f`)
- `de.swfdtf.parser` (`VJavaAst`, `ConditionEvaluator`, `JavaBlockCompiler`, `ProjectScanner`, `ScriptRuntime`, `ScriptSession`)
- `de.swfdtf.state` (`StateStore`, `PersistentAccess`, `PreferencesState`, `LocalizationManager`, `SaveManager`, `SaveSlotData`, `HistoryLog`, `GalleryManager`, `EndingsManager`, `AchievementManager`; `SignalNode`, `SignalBinding` in `UiSignalBindings`)
- `de.swfdtf.audio` (`AudioEngine`, `LipSyncAnalyzer`, `TextToSpeechService`)
- `de.swfdtf.liveops` (`InstalledMod`, `ModConflicts`, `ModLibrary`, `ModOverlay` in `ModMenuScreen`)
- `de.swfdtf.ai` (`AiCreditsSection` in `CreditsScreen` für `#6043`)
- Externe Bibliotheken: `org.lwjgl.glfw.GLFW`, `org.lwjgl.opengl.GL11`, `org.lwjgl.stb.STBImage`, `org.lwjgl.system.*`, `com.google.gson.*`.

## Enthaltene Typen

### Kern, Theme & Screen-Management
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `ComfortOverlays` | `final class` (paketintern) | Verdrahtet die Komfort-Overlays in `GameRuntimeCoordinator` (`#1989`-`#2001`). |
| `SpoilerMaskSpanNode` | `class` | `{spoiler}…{/spoiler}`, `{spoiler_image=…}`; Aufdecken in zwei Schritten; `masked(text)`. |
| `GamepadChordHintBar` | `class` | LB/LT-Chords; LB-Schnellladen erst beim Loslassen (`tapped()`). |
| `ChoiceStatsDonutWidget` | `class` | Donut mit Prozenten, die 100 ergeben. |
| `ChoiceStatsScreen` | `class` | Entscheidungs-Statistik nach Kapitelende. |
| `LoadingLoreScreen` | `class` | Lädt im Thread `kagayaki-loading`. |
| `LoadingLoreCarouselWidget` | `class` | Tipps von Hand blättern, Fortschrittsbalken. |
| `TextPerfOverlay` | `final class` | `#2757`: `Shift+P` im Studio, Zeiten der Text-Pipeline. |
| `UiAtlasProfilerOverlay` | `class` | `Shift+F11`: Belegung, Fragmentierung, Verdrängungs-Zähler. |
| `ModalElevationShadowPass` | `final class` | Schatten für `UiNode.setElevation(1..5)`. |
| `StatusVignetteOverlay` | `class` | Variablen `status_health`, `status_poison`, `status_frost`. |
| `InputTimingAccessibilityPanel` | `class` | Regler für `core.InputTiming`. |
| `DialogueBranchGraphOverlay` | `class` | `Shift+G` (Studio): das Studio meldet `GraphSource` und `SourceOpener` an; `ui` hängt nicht von `narrative` ab. |
| `InlineStickerPickerPopup` | `class` | Screen-Aktion `StickerPicker("variable")`. |
| `FocusLossPauseOverlay` | `class` | Hält den Frame an, solange das Fenster keinen Fokus hat. |
| `CodexMarkdownExporter` | `final class` | CommonMark aus Codex, Notizen, Zitaten, Quests, Verlauf. |
| `Stage3DControls` | `final class` | Paketintern: Eingaben, Lauf-/Menuemodus (L3), Mausfang, Fadenkreuz, Stick und Debug-Anzeige der 3D-Buehne. Nativ-Plattformen ohne Maus sprechen ueber `GameRuntimeCoordinator`: `stageWalking`, `stageTakesTouch`, `stageTouch`, `releaseStageTouches`, `stageInteract`, `setStageQuality`. |
| `IdleAttractDemoOverlay` | `final class` | Attract-Modus nach Ruhezeit; Maus, Taste oder Gamepad führen im selben Frame zurück (`#1962`). |
| `PhotoModeHudScreen` | `final class` | Foto-Modus mit Gitter, Filter, Rahmen, Stickern; PNG entsteht vor dem Zeichnen der Oberfläche (`#1963`). |
| `QuakeStyleDevConsole` | `final class` | Konsole mit Vervollständigung, Verlauf, Log-Filter, `ui.dump`, `state.get` (`#1964`). |
| `TelemetryCornerHud` | `final class` | Eck-HUD ohne Speicheranforderung beim Zeichnen; 0,05-ms-Ziel unbelegt (`#1965`, offen). |
| `StreamerPrivacyMaskMode` | `final class` | Maskiert Pfade und Benutzernamen, angewandt im `SaveLoadScreen` (`#1966`). |
| `PlayerHudCustomizerScreen` | `final class` | HUD per Raster ziehen, skalieren, ausblenden; relative Anker in `PreferencesState.hudLayout` (`#1967`). |
| `ChronoWeatherDialWidget` | `final class` | Medaillon zu `WorldClock` und Wetter, dreht ohne Sprung (`#1968`). |
| `DiceRollCheckOverlay` | `final class` | Würfelprobe aus Startwert; Eingabe überspringt die Animation (`#1969`). |
| `ReadableDocumentOverlay` | `final class` | Brief mit Pan/Zoom und Klartext in eingestellter Sprache und Schriftgröße (`#1970`). |
| `DialogueToneWheelWidget` | `final class` | Tonfall-Rad auf `RadialMenuWidget`, Ziffern und Stick (`#1971`). |
| `GazeEdgeScroller` / `InputHistoryOverlay` | `final class` / `class` | Kapitel 8: Blick-Scrollen am Listenrand (`#2475`), Eingabeverlauf (`#2454`). |
| `AccessibilityFocusEvent` / `ScanHighlightStyle` / `KeyRolloverTestWidget` | `record` / `final class` | Kapitel 8: Fokus-Ereignis (`#2526`), Scan-Rahmen (`#2505`), Rollover-Test (`#2586`). |
| `PlayerJournalScratchpad` | `final class` | Notizen und Skizze, gespeichert in `SaveSlotData.journal` (`#1972`). |
| `StudioThemePipetteTool` | `final class` | Pixel wählen, WCAG-AA/AAA gegen Textfarbe (`#1973`). |
| `HapticUiBoundaryFeedback` | `final class` | Einziges Tor für UI-Rumble; `ScreenManager.setHaptics` (`#1975`). |
| `BreadcrumbBarWidget` | `final class` | Pfad-Leiste mit `...`-Menü; erstes und letztes Segment bleiben bis `minimumWidth()` ungekürzt (`#1897`). |
| `ColorPickerPopover` | `final class` | OKLCH-Farbwähler mit SV-Feld, Farbton, Pipette, Hex/RGBA/OKLCH-Eingabe und WCAG-Plakette (`#1898`). |
| `NineSliceEdgeEditorWidget` | `final class` | Ziehbare NineSlice-Ränder mit zwei Vorschauen; schreibt und liest `config: nineslice.<slot>` (`#1899`). |
| `ChoiceStatPreviewBadge` | `final class` | Konsequenz-Hinweis in der Menü-Schaltfläche, live über `PreferencesState.choiceStatHints` abschaltbar (`#1900`). |
| `DynamicReticleWidget` | `final class` | Vier-Linien-Fadenkreuz mit bildratenunabhängiger Spreizung (`#1901`). |
| `BrailleOutputAdapter` | `final class` | `AccessibilityBackend`-Aufsatz mit `[x]`- und `(n/m)`-Token, gekürzt auf die Zeilenlänge (`#1902`). |
| `SkipNavigationLink` | `final class` | Nur bei Fokus sichtbarer Skip-Link vor der Tab-Reihenfolge; dazu `UiNode.tabIndex` (`#1903`). |
| `AriaLiveRegionManager` | `final class` | `polite`/`assertive`-Ansagewarteschlange; Toasts über `NotificationToastOverlay.setLiveRegions` (`#1904`). |
| `ThemeContrastChecker` | `final class` | WCAG-2.2-Prüfung der `theme`-Token-Paare, Warnung `THEME_CONTRAST` im `VJavaLinter` (`#1905`). |
| `ReadingRulerOverlay` | `final class` | Leselineal mit Abdunklung, zentriert auf der Grundlinie der aktiven Zeile (`#1906`). |
| `OneHandedAccessibilityMode` | `final class` | Einrastende Modifier (`ScreenManager.setOneHandedMode`) und seitliche Aktionsleiste (`#1907`). |
| `MusicMoodCaptionBadge` | `final class` | Musik-Untertitel mit Noten-Icon, 3-s-Entprellung (`#1908`). |
| `GroupedVirtualListView` | `final class` | Gruppierte virtuelle Liste mit Sticky-Köpfen; Einklappen ist ein Fenwick-Update (`#1909`). |
| `BaselineRowAligner` | `final class` | Flexbox-Zeile mit Grundlinien-Ausrichtung (`#1910`). |
| `MotionSensitivityMatrix` | `final class` | Einzeln abwählbare Bewegungseffekte; `springOvershoot` klemmt UI-Federn auf `zeta >= 1` (`#1911`). |
| `CompoundClip` | `final class` | Verschachtelbare `sequence`-Clips mit Zeit-Kurve (`#1336`) |
| `PoseLibraryPanel` | `final class` | Pose-Bibliothek mit Drag-and-Drop (`#1315`) |
| `ErrorLineCodeArea` | `final class` | Code-Editor mit unterstrichener Fehlerzeile (`#1323`) |
| `ThemePalette` | `final class` | Kanonische Dark-Slate-Farbkonstanten (`CANVAS_BG`..`ERROR`), kuratierte `ThemeVariant`-Varianten (`DARK_SLATE`, `MIDNIGHT_HIGH_CONTRAST`, `DAYLIGHT`), Straight-/Premultiplied-RGBA-Konverter sowie WCAG-2.1-Kontrastberechnung (`contrastRatio`, `meetsWcagAA`). |
| `UiNode` | `abstract class` | Abstrakte Basisklasse aller UI-Container und -Widgets mit `z-index`-Stapelkontexten (`isolation: isolate` gilt immer, #1852), `measure`/`layout`/`update`/`render`, Padding, Box-Styling, Z-order-Input-Dispatching und Fokus-Flags. |
| `Screen` | `class` | Deklarativer Screen-Container mit Wurzel-`UiNode`, `zOrder`, `modal`-Flag, `onShow`/`onHide`-Lebenszyklus, `KeyBinding`-Shortcuts und `ScreenTimer`-Timern. |
| `Screen.KeyBinding` & `ScreenTimer` | `record` / `final class` | Screen-lokale GLFW-Tastenkürzel-Bindung (`glfwKey`, `requiredModsMask`, `action`) sowie einmaliger/wiederholender Screen-Timer. |
| `ScreenManager` | `final class` | Z-sortierter Screen-Stack-Verwalter mit Modal-Input-Sperrung, Mouse-/Scroll-/Char-/Key-Routing, `Tab`/`Shift+Tab`-Focus-Traversal und Rendering. |
| `UiEvent` | `record` | Bedienereignis (Aktion, Ziel), unabhängig vom Eingabegerät. |
| `WasmRemoteUiCompanion` / `Snapshot` / `Location` | `final class` / `record` | Spiegelt Inventar, Karte und Dialoglog per WebSocket; `pump` liefert `UiEvent`s auf dem Spiel-Thread. Kopplung per Token. |

### Audio, Eingabe und Widgets aus Kapitel 5 (#1938 bis #1953)

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `SpatialUiAudioCueEngine` / `Kind` / `CueSink` | `final class` / `enum` / `interface` | UI-Klänge mit Panning ±0,65 und Tonhöhe nach Position; `ScreenManager.setUiAudio` (`#1938`). |
| `UiAudioThemeSheet` / `Token` | `final class` / `record` | Rolle (`UiNode.setAudioRole`) zu Cue, Pitch-Jitter, Ducking; wird beim Abspielen aufgelöst (`#1946`). |
| `ControllerGlyphAtlas` | `final class` | MSDF-Tastensymbole je Gerätefamilie; Tag `{btn:aktion}` im `ActionGlyphResolver` (`#1941`). |
| `ShortcutCollisionAuditor` / `Layer` / `Binding` / `Conflict` | `final class` / `record` | Mehrdeutige Kürzel über aktive Ebenen (`#1950`). |
| `DualStickInventoryMode` | `class` | Links Gitterwahl, rechts Infokasten scrollen; Slot bleibt dabei gesperrt (`#1953`). |
| `AdaptiveHudVisibilityController` | `final class` | HUD-Abblenden; `attach(manager, screen)` (`#1939`). |
| `AccessibleTableNavigator` | `final class` | Zellen mit Header-Pfad für `DataTableWidget` und Accessibility-Tree (`#1940`). |
| `SplitScreenHudLayout` | `final class` | 2–4 Viewports mit je eigenem `ScreenManager` (`#1942`). |
| `DragPayloadMimeRegistry` | `final class` | Drag-Typprüfung; `DragGroup.setMimeRegistry`, `DragItem.setPayloadType` (`#1943`). |
| `KanbanBoardWidget` / `Card` | `class` / `record` | Virtualisierte Spalten mit Limits und Drag-Transfer (`#1944`). |
| `SmartFocusMarqueeLabel` | `class` | Ellipsis, Scrollen bei Fokus/Hover, Tooltip bei reduzierter Bewegung (`#1945`). |
| `SafeMenuHoverTriangle` | `record` | Schutzkorridor für Untermenüs in `ContextMenuOverlay` (`MenuEntry.children`, `#1948`). |
| `PseudoLocaleStressMode` / `Clip` | `final class` / `record` | Pseudo-Lokalisierung und Clip-Meldung im Testlauf (`#1951`). |
| `RadialLoadoutCustomizer` | `final class` | 4–12 Sektoren, Drag-and-Drop, je Profil persistent (`#1952`). |

### Menüs, Mods, Audio (Kapitel 5, `#1976`–`#1988`)
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `VoiceCommandUiRouter` | `final class` | Freigegebene Schlüsselwörter drücken Knöpfe; still während der Texteingabe (`#1976`). |
| `ControlsCheatSheetOverlay` | `final class` | Tastatur- und Controller-Diagramm der aktuellen Belegung, `F2` (`#1977`). |
| `HandheldPowerBadgeWidget` | `final class` | Akkustand und Lade-Symbol; einmaliger Speicher-Hinweis unter 15 % (`#1978`). |
| `CursorClickRippleEffect` | `final class` | Klick-Ringe und Zeigerspur ohne Hit-Test (`#1979`). |
| `LocaleOpticalScaleTable` | `final class` | Schriftfaktor je Sprache (`#1980`, offen: ohne mitgelieferte CJK-Schrift nicht belegbar). |
| `AccessibilitySimulatorToolbar` / `Mode` | `final class` / `enum` | Studio-Vorschaufilter ohne Zugriff auf Einstellungen (`#1981`). |
| `UiSnippetHistoryDrawer` | `final class` | 25 kopierte Widget-Blöcke und Flexbox-/Grid-Muster, Einfügen am Cursor (`#1982`). |
| `MinigameOverlayContainer` / `Minigame` | `final class` / `interface` | Modale Sandbox, pausiert den Dialog, räumt Empfänger ab (`#1983`). |
| `ModLoadOrderScreen` | `final class` | Mod-Umschalter, Ziehreihenfolge, Abhängigkeits- und Konfliktanzeige (`#1984`). |
| `CrashRecoveryPromptScreen` | `final class` | Laufmarke und Wiederherstellung mit eingebauter Schrift (`#1985`). |
| `InGameBugReportModal` | `final class` | Bildschirmfoto schwärzen und mit Zustand als ZIP speichern, `F12` (`#1986`). |
| `QuickTypoReport` | `final class` | `#2772`: Tippfehler zur aktuellen Zeile melden (Shift+F10). |
| `PseudoLocPreview` | `final class` | `#2752`: Pseudo-Lokalisierung der Vorschau (Shift+F9). |
| `GlyphPickerPopup` | `final class` | `#2775`: durchsuchbare Palette für Sonder- und IPA-Zeichen. |
| `CaptionStylePresetsBar` / `Preset` / `Check` | `final class` / `enum` / `record` | Untertitel-Vorgaben mit gemessener Vorschau (`#1987`). |
| `AudioBusQuickMixerHud` | `final class` | Fader mit Solo/Stumm je Bus, `F5` (`#1988`). |
| `MenusModsAudio` | `final class` | Paketintern: Verdrahtung dieses Abschnitts in die Spiel-Laufzeit. |

### HUD- und Bewegungs-Bausteine (Kapitel 5, `#1865`–`#1879`)
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `HeroTransitionCoordinator` / `HeroPainter` | `final class` / `interface` | Shared-Element-Flug über `heroId` in einem Overlay-Knoten (`#1865`). |
| `FlipLayoutAnimator` | `final class` | FLIP-Reflow; Versatz nur beim Rendern (`#1866`). |
| `StaggeredChoreography` / `Timing` | `final class` / `record` | Gestaffelte Blende mit 280-ms-Deckel; `.vjava`-Eigenschaft `stagger` (`#1867`). |
| `AnimationTrack` / `Player` | `final class` | Keyframes mit `cubic-bezier`, Loop, Spiel-/Realzeit; `.vjava`-Block `keyframes` (`#1868`). |
| `InterruptibleGestureTracker` | `final class` | Schubladen-Geste mit Geschwindigkeitsübergabe an die Feder (`#1869`). |
| `QuestTrackerHud` | `final class` | Zusammenklappbarer Quest-Tracker (`#1870`). |
| `DelayedTrailResourceBar` | `final class` | Balken mit Schadens-Spur und Heilvorschau (`#1871`). |
| `BossVitalBarWidget` | `final class` | Boss-Leiste mit Phasenkerben und Schild (`#1872`). |
| `WorldProjectedFloatingText` | `final class` | Projizierte Schwebetexte (`#1873`). |
| `StatusEffectBarWidget` | `final class` | Statuseffekte mit radialem Sweep (`#1874`). |
| `WorldMapCanvasWidget` | `final class` | Weltkarte mit zeigerfestem Zoom (`#1875`). |
| `EquipmentDollWidget` | `final class` | Paperdoll mit Slot-Prüfung und Stat-Vergleich (`#1876`). |
| `StealthAwarenessArcWidget` | `final class` | Entdeckungsbogen (`#1877`). |
| `HoldConfirmButton` | `final class` | Halten zum Bestätigen (`#1878`). |
| `CalibrationWizardScreen` | `final class` | Stick-Kalibrierung in drei Schritten mit Polarplot (`#2458`). |
| `ActionPillScreen` | `final class` | Verschiebbare Aktionsleiste mit Einhand-Layout (`#2489`). |
| `HoldDeleteButton` | `final class` | Löschknopf, der gehalten werden muss (`#2592`). |
| `DirectionalAudioRadarHud` | `final class` | Richtungs-Radar aus OpenAL-Quellen (`#1879`). |
| `UiMotion` / `HudPaint` | paketintern | Federhilfe; Sektor-, Linien- und Texthilfen. |

`Screen.addAnimator(DoubleConsumer)` und `Screen.getKeyframePlayer(name)` bedienen die `.vjava`-Animationen;
`SpringTransitionEngine.Spring.reset(position, velocity)` dient Gesten.

### Layout-Container
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `VBox` | `class` | Vertikaler Stapel-Container (`extends UiNode`) mit `spacing`, `fillWidth` und `alignCenterX`. |
| `HBox` | `class` | Horizontaler Stapel-Container (`extends UiNode`) mit `spacing`, `alignCenterY` und `fillHeight`. |
| `Grid` | `class` | Gleichmäßiger Zeilen-/Spalten-Rastercontainer (`extends UiNode`) mit konfigurierbarem horizontalem und vertikalem Zellabstand. |
| `GridBox` | `class` | Automatischer Spaltenraster-Container (`extends UiNode`) für dynamisch verteilte Kinder in `cols` Spalten. |
| `TabPanel` | `class` | Mehrseitiger Tab-Container (`extends UiNode`) mit Reiterleiste und `Ctrl+Tab`-Zykluswechsel. |
| `Fixed` | `class` | Koordinaten- und ausrichtungsbasierter Container (`extends UiNode`) mit expliziten Pixel-Rechtecken (`addChildAt`) und `AlignmentSpec` (`xpos`/`ypos`/`xalign`/`yalign`). |
| `Frame` | `class` | Gerundeter Dark-Slate-Panel-Container (`extends UiNode`) mit optionalem `NineSliceDrawable`-Rahmen. |
| `WindowBox` | `class` | Erhabener Dark-Slate-Fenster-Container (`extends UiNode`) mit Titelkopfzeile (`DEFAULT_HEADER_HEIGHT = 40.0f`) über dem Inhaltsbereich. |
| `Viewport` | `class` | Scrollbarer Scissor-Clipping-Container (`extends UiNode`) mit Mausrad-Unterstützung und interaktiver Scrollbar-Ziehfunktion. |
| `VpGrid` | `class` | Virtualisierter scrollbarer Rastercontainer (`extends UiNode`), der ausschließlich den sichtbaren Zeilenbereich `[firstVisibleRow..lastVisibleRow]` layoutet, rendert und hit-testet. |

### Widgets & AST-Builder
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `CssExpression` / `UiCssSizes` | `final class` | Vorkompilierte `calc()`/`clamp()`/`min()`/`max()`-Maße und `aspect-ratio`-Layoutpass (#1855, #1856). |
| `UiStateStyles` / `InputModality` | `final class` | Pseudo-Klassen `:hover`, `:focus`, `:focus-visible`, `:checked`, `:invalid`; Eingabeart (#1861). |
| `StickyScrollContainer` | `class` | Klebende Sektionsköpfe und erste Tabellenspalte (#1853). |
| `MasonryLayoutContainer` | `class` | Karten in die kürzeste Spalte (#1854). |
| `VirtualTreeView` / `TreeNode` | `final class` | Virtualisierter Baum mit Scroll-Anker (#1862). |
| `SnapCarouselWidget` | `final class` | Einrastendes, virtualisiertes Karussell (#1863). |
| `ReorderableVirtualList` | `final class` | Umsortieren per Maus/Gamepad, schreibt in den `StateStore` (#1864). |
| `GameDrawWidget` | `final class` | Paketintern: Fläche für `@Draw` (`draw "name"` im Screen, unbenannte über dem Spiel); spielt die `GameDrawList` ab und nimmt die Klicks des Zeichners. |
| `GameDrawing` | `final class` | Paketintern: lässt die Zeichner im Spiel-Takt vor Kurzbefehlen und Oberfläche laufen; genommene Tasten schalten den Dialog nicht weiter. |
| `GamepadNavigationCapture` | `interface` | Fokussiertes Widget verbraucht Gamepad-Navigation (#1864). |
| `ColorVisionSupport` | `final class` (paketintern) | Schaltet die Daltonisierungs-Korrektur zur Laufzeit (#1834). |
| `TextWidget` | `class` | Rich-Text-UI-Widget (`extends UiNode`) auf Basis von `TextTagParser` und `StyledTextLayout` mit Wortumbruch, Drop-Shadow und optionalem `TypewriterController`. |
| `TextButton` | `class` | Interaktiver Dark-Slate-Button (`extends UiNode`) mit Hover-/Focus-/Selected-/Disabled-Styling sowie Mausklick- und `Enter`/`Space`-Aktivierung. |
| `InlineGlossaryLink` (+ `Term`) | `final class` / `record` | `#2754`: Begriffe im Dialog als Codex-Links. |
| `CurvedTextWidget` | `final class` | `#2716`: Text entlang einer Bézier-Kurve (`text "…" path "…"`). |
| `FontPairingTester` (+ `Level`) | `final class` / `enum` | `#2774`: `Shift+K` im Studio, Schriften und WCAG-Kontrast. |
| `VerticalHistoryView` | `final class` | `#2700`: Verlauf in Tategaki, spaltenweises Rollen. |
| `LqaInspectorOverlay` (+ `Hit`) | `class` | `#2698`: Übersetzungs-Prüfung (`Shift+F8`). |
| `LocaleSplitCurtain` | `class` | `#2801`: Vorhang Quell-/Zielsprache (`Shift+F7`). |
| `ImageButton` | `class` | Bildbasierter interaktiver Button (`extends UiNode`) mit eigenen Asset-Pfaden für Idle, Hover, Selected und Disabled. |
| `Hotspot` | `class` | Klickbarer Rechteckbereich (`extends UiNode`) innerhalb von `Imagemap` oder `Fixed` mit optionalem Hover-Overlay-Farbton. |
| `Hotbar` | `class` | Regionsbasierte Fortschrittsanzeige (`extends UiNode`) innerhalb von `Imagemap`/`Fixed` mit dynamischem `Supplier<Float>`. |
| `Imagemap` | `class` | Bildkarten-Container (`extends UiNode`) aus `ground`-Basisbild, `hover`-Overlay-Textur und positionierten `Hotspot`/`Hotbar`-Kindern. |
| `Bar` | `class` | Horizontaler Fortschritts-/Pegelbalken (`extends UiNode`) mit Dark-Slate-Track und Füllfarbe. |
| `VBar` | `class` | Vertikaler Bottom-to-Top-Fortschritts-/Pegelbalken (`extends UiNode`), u. a. für den Musikraum-Spektrumanalyzer. |
| `Slider` | `class` | Interaktiver horizontaler Schieberegler (`extends UiNode`) mit Klick-Sprung, Dragging, `step`-Einrasten und Links/Rechts-Tastensteuerung. |
| `TextInput` | `class` | Einzeiliges oder mehrzeiliges (`setMultiline(true)`) Texteingabefeld (`extends UiNode`) mit `allowChars`-Whitelist, `maxLength`-Begrenzung, Cursor-Navigation (`LEFT`/`RIGHT`/`HOME`/`END`), `Delete`/`Backspace` und Enter-Submit. |
| `SelectBox` | `class` | Aufklappbares Auswahlfeld (`extends UiNode`) für Listen-Optionen per Klick, Tastatur und `Escape`-Abbruch. |
| `Checkbox` | `class` | Fokusierbare Checkbox (`extends UiNode`) für boolesche Zustände via Klick oder `Space`/`Enter`. |
| `ToggleSwitch` | `class` | Fokusierbarer Kippschalter (`extends UiNode`) mit Pill-Track und Zustandswechsel-Callback. |
| `DragItem` | `class` | Ziehbares Element und/oder Drop-Target-Widget (`extends UiNode`) zur Koordination durch `DragGroup`. |
| `DragGroup` | `class` | Drag-and-Drop-Container (`extends UiNode`) für Pointer-Tracking, Drop-Target-Schnittsuche, zentriertes Einrasten (`snappedTo`) und `onDrop`-Callbacks. |
| `CustomDisplayableWidget` | `class` | UI-Wrapper (`extends UiNode`), der beliebige `CustomDisplayable`-Instanzen (z. B. `LayeredImage`, `ParticleSystem`) in deklarative UI-Layouts einbettet. |
| `ScreenAstBuilder` | `final class` | Instanziiert aus einem geparsten `VJavaAst.ScreenDef` einen lauffähigen `Screen` samt `UiNode`-Baum, `if`/`elif`/`else`-Zweigen, `key`/`timer`-Bindungen, `VariableValue`/`VariableInputValue` und Action-Dispatching. |

### Dialog-Modi & In-Game-Overlays
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `AdvDialogueScreen` | `class` | Klassischer unterer ADV-Dialogkasten (`Z = 200`, `(140, 790, 1640, 250)`) mit Sprecher-Badge, `PreferencesState`-Typewriter, gedrosselten Voice-Bleeps, Auto-Forward, Skip, TTS und QuickMenu-Leiste. |
| `NvlDialogueScreen` | `class` | Vollbild-NVL-Dialogmodus (`Z = 200`) mit lichtdurchlässigem Backdrop und scrollbarer `Viewport`-Absatzliste aus `ScriptRuntime.getNvlLines()`. |
| `BubbleDialogueScreen` | `class` | Comic-/Manga-Sprechblasen-Dialogmodus (`Z = 200`) mit dynamischem Sprite-Anker-Pointer-Tail, Multi-Bubble-Retain-Modus und integriertem `Shift+B`-Layout-Editor (`saves/bubble_layouts.json`). |
| `BubbleDialogueScreen.BubbleLayoutConfig` & `BubbleEntry` | `record` | Serialisierbare Sprechblasen-/Tail-Geometrie und aktiver/beibehaltener Sprechblaseneintrag. |
| `QuickMenuScreen` | `class` | Schwebende QuickMenu-HUD-Leiste (`Z = 210`) mit Buttons für `Back`, `History`, `Skip`, `Auto`, `Save`, `Q.Save`, `Q.Load` und `Prefs`. |
| `ChoiceMenuScreen` | `class` | Auswahlmenü-Overlay (`Z = 300`) für `ScriptRuntime.MenuPrompt` mit Sichtbarkeits-/Disabled-Logik und Live-Timeout-`Bar`. |
| `InputOverlayScreen` | `class` | Modales Texteingabe-Overlay (`Z = 300`) für `ScriptRuntime.InputPrompt` mit `TextInput` (Whitelist/MaxLength) und Confirm-Button. |

### Eingebaute System-, Meta- & Toast-Screens
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `MainMenuScreen` | `class` | Dark-Slate-Hauptmenü (`Z = 400`, modal) mit Projekt-Banner, `Start`, automatisch ermitteltem `Continue`, `Load`, `Gallery`, `Music Room`, `Endings`, `Achievements`, `Preferences`, `Controls`, `About` und `Quit`. |
| `ModMenuScreen` | `final class` | Mod-Menü mit Umschaltern und Konfliktwarnungen über `de.swfdtf.liveops` (`#5845`). |
| `ModBrowserScreen` | `final class` | Mod-Browser mit Name, Bewertung, Größe, Vorschautext und Installationsknopf; Fehler als Text (`#5849`). Noch nicht über einen Menüpunkt erreichbar. |
| `SaveModMismatchPanel` | `final class` | Aktive Mods in Spielstand-Form (`activeMods`) und Warn-Panel beim Laden; im Lade-Fluss von `SaveLoadScreen` verdrahtet (`#5850`). |
| `NewsFeedPanel` | `final class` | Textelemente für Ankündigungen aus dem signierten Feed, ID `news-item` (`#5851`). Noch nicht im `MainMenuScreen` eingebunden. |
| `PrivacyMenuScreen` | `final class` | Datenschutzmenü für Auskunft (Art. 15), Löschung (Art. 17) und ID-Reset über `PrivacyRequests`; aus `PreferencesScreen` erreichbar (`#5829`). |
| `CrashReportDialogScreen` | `final class` | Absturzdialog mit exakter Datenvorschau, optionalem Kommentarfeld und Wahl „Senden“/„Verwerfen“ über `CrashDialogModel` (`#5833`). |
| `FirstRunConsentDialogScreen` | `final class` | Gleichwertiger Erststart-Einwilligungsdialog mit gleich großen, gleich prominenten Schaltflächen und ohne vorausgewählte Optionen (`#5852`). |
| `SaveLoadScreen` | `class` | Dual-Mode Save/Load-Screen (`Z = 400`, modal) mit 5×6-Slot-Raster (`MANUAL`/`QUICK`/`AUTO`-Tabs), Custom-Namen, STB-PNG-Thumbnail-Vorschau, Metadaten und Slot-Löschung. |
| `SaveLoadScreen.Mode`, `FilterTab` & `SlotCardView` | `enum` / `static final class` | Interaktionsmodus (`SAVE`/`LOAD`), Filter-Tab (`MANUAL`/`QUICK`/`AUTO`) und Slot-Karten-View-Model. |
| `PreferencesScreen` | `class` | Einstellungs-Screen (`Z = 400`, modal) mit 5 Audio-Pegel-, Textgeschwindigkeits-, Auto-Delay- und UI-Scale-Slidern, Skip-/Fullscreen-Toggles, `ADV`/`NVL`/`BUBBLE`-, Sprach- (`LocalizationManager`), `2D`/`3D`- sowie TTS-/Dyslexie-Umschaltern. |
| `ControlsScreen` | `class` | Tabellen-Referenzscreen (`Z = 400`, modal) aller Keyboard-, Mouse- und Gamepad-Bindungen mit Kategorie-Filtertabs. |
| `ControlsScreen.Category` & `BindingEntry` | `enum` / `record` | Kategorie-Filter (`ALL`, `KEYBOARD`, `MOUSE`, `GAMEPAD`) und unveränderlicher Bindungseintrag. |
| `AboutScreen` | `class` | Info-Screen (`Z = 400`, modal) für Projekttitel, Version, Autor, `EngineAPI.ENGINE_VERSION`, Render-Backend (`getRenderBackendName()`), Grafik 2D/3D (aus dem Projekt: `ProjectAst.usesStage3d()`) und Open-Source-Lizenzen. |
| `HistoryLogScreen` | `class` | Scrollbares Dialog-Backlog (`Z = 400`, modal) mit Sprecherfarbe, Text, `Replay Voice` (`AudioEngine`) und `Jump Back` (`ScriptSession.jumpToHistoryEntry`). |
| `HistoryLogScreen.HistoryRowView` | `static final class` | View-Model einer einzelnen History-Eintragskarte. |
| `GalleryScreen` | `class` | CG-Galerie (`Z = 400`, modal) auf Basis von `GalleryManager` mit `VpGrid`, gesperrten/freigeschalteten Karten, Variations-Blättern (`Prev`/`Next`) und Vollbild-Zoom. |
| `GalleryScreen.GalleryCardView` | `static final class` | View-Model einer Galerie-Kachel. |
| `MusicRoomScreen` | `class` | Musikraum (`Z = 400`, modal) für freigeschaltete Tracks (`PersistentState.getUnlockedTracks()`) mit `AudioEngine`-Steuerung und 16-Band-`VBar`-Echtzeitspektrum. |
| `EndingsTreeScreen` | `class` | Endings-Routenbaum (`Z = 400`, modal) auf Basis von `EndingsManager` mit Eltern-Kind-Hierarchie, Freischaltstatus und Gesamt-Completion-`Bar`. |
| `EndingsTreeScreen.TreeNodeView` | `record` | Flacher Knoten-Schnappschuss eines Endings im Routenbaum. |
| `AchievementsScreen` | `class` | Erfolgsübersicht (`Z = 400`, modal) auf Basis von `AchievementManager` mit Fortschrittsbalken und Maskierung versteckter gesperrter Achievements (`"???"`). |
| `AchievementsScreen.AchievementRowView` | `record` | View-Model einer einzelnen Achievement-Zeile. |
| `NotificationToastOverlay` | `class` | Nicht-modales Toast-Overlay (`Z = 500`), das `AchievementManager.pollToast()` animiert ein-/ausblendet (`4.0s`) und eine `SKIPPING >>`/`AUTO >`-Status-Pill anzeigt. |
| `NotificationToastOverlay.ToastPayload` | `record` | Toast-Nachrichten-Nutzlast `(title, subtitle)`. |
| `WrapBox` | `class` | Responsiver Flexbox-ähnlicher Wrap-Container (`#0376`) für automatische Zeilenumbrüche über `horizontalSpacing`/`verticalSpacing`. |
| `SegmentedControl` | `class` | Animiertes Segmented Control (`#0407`) für mehrstufige Optionen (`Windowed/Fullscreen`, `2D/3D`) mit `reduceMotion`-Support. |
| `ContextMenuOverlay` | `class` | Rechtsklick-Kontextmenü-Overlay (`#0421`) innerhalb von `1920x1080` mit sofortiger Schließung bei Klick außerhalb oder `Escape`. |
| `CreditsScreen` | `class` | Vertikal scrollender Credits-Screen (`#0374`) mit 4x-Fast-Forward, automatischem Rückkehr-Callback und automatischem `AiCreditsSection`-Abschnitt aus `.vmeta`-Herkunftsdaten (`#6043`, in `GameRuntimeCoordinator` registriert). |
| `SplashScreen` | `class` | Kaltstart-Lade- und Splash-Overlay (`#0382`) mit KAGAYAKI-Banner, `EngineVersion`, Fortschrittsbalken und Skip-Option. |
| `ChapterBannerOverlay` | `class` | Transiente Kapitel-Titel-Einblendung (`#0366`) mit automatischem Fade-Out und Skip-Abbruch. |
| `ProgressSpinnerModal` | `class` | Modales Asynchron-Fortschritts-Overlay (`#0404`) für lange Export-/Scan-Aufgaben ohne Loop-Blockierung. |
| `UiPolishAndServices` | `final class` | Gebündelte Wave-P2-5-UI-/Barrierefreiheits-Services (`UiSoundCueRouter`, `HudVisibilityController`, `SpeakerDimmingDirector`, `HotbarInventoryBinder`, `PromptGlyphMapper`, `UiSkinRegistry`, `DialoguePunctuationPacer`, `ChoiceHistoryTracker`, `WasdArenaHudGuide`, `UiWidgetTreeDumper`, `UiLayoutOverlapAuditor`, `SaveSlotMetaManager`, `GameplayStatsPresenter`, `AdaptiveDialogueBoxCalculator`, `BubbleCollisionResolver`, `HoverGlossaryPreview`, `GalleryViewerController`, `MusicRoomSeekController`). |
| `UiTranslations` | `final class` | Fünfsprachiges UI-Übersetzungsbündel (`deutsch`, `english`, `french`, `spanish`, `japanese`) mit Projekt-Override und sicherem Fallback. |
| `ClosedCaptionOverlayScreen` | `class` | Bodenverankertes Closed-Caption-Overlay (`Z = Z_TOAST - 10`) für bis zu 3 gleichzeitige Untertitel aus `ClosedCaptionQueue`. |
| `CaptionContrastCheck` | `final class` | WCAG-Kontrastwarnung für Untertitelboxen über hellen, dunklen und blinkenden Hintergründen (`#2108`). |
| `LoudnessHistoryPanel` | `final class` | EBU-R128-Verlauf mit anklickbaren True-Peak-Übersteuerungen (`#2092`). |
| `LipSyncTimelineEditor` | `final class` | Wellenform, Phoneme und von Hand setzbare Mundformen, speichert `.lipsync.json` (`#2093`). |
| `AudioMemoryPanel` | `final class` | Audio-Puffer, Streams und Stimmen mit Sprung zur Skriptzeile (`#2095`). |
| `KaraokeCaption` | `final class` | `#2129`: Untertitel mit Wort-Wischer |
| `LatencyCalibrationPanel` | `final class` | `#2109`: A/V-Versatz per Takt-Tippen messen |
| `MixerConsolePanel` | `final class` | `#2146`: Mischpult mit Solo/Mute/Peak (ohne VCA) |
| `SubtitleNudger` | `final class` | `#2194`: Untertitel-Zeiten verschieben |
| `HeadRotationKnob` | `final class` | `#2177`: Azimut-Regler am Ambisonics-Decoder |
| `MusicStateCanvas` | `final class` | `#2091`: Musik-Zustände mit Countdown |
| `LoudnessAuditPanel` | `final class` | `#2130`: Lautheit und True Peak aller Audiodateien |
| `BodePlotPanel` | `final class` | `#2131`: Amplituden-/Phasengang, EQ-Knoten ziehbar |
| `OcclusionHeatmapOverlay` | `final class` | `#2133`: Okklusionskarte um eine Quelle |
| `LipSyncPreviewPuppet` | `final class` | `#2158`: Mund-Vorschau zur Zeitleiste |
| `ActionPromptOverlayScreen` | `class` | Kontextsensitives Interaktions-Badge (`[Key] Aktion`) neben interaktiven WASD-Objekten mit `KeybindingRemapper`-Synchronisation. |
| `ConfirmationDialogScreen` | `class` | Wiederverwendbarer modaler Bestätigungsdialog (`Z = 950`) mit `Bestätigen`/`Abbrechen` und `Escape`-Schließung. |
| `CodexScreen` | `class` | In-Game-Codex/Glossar-Screen (`Z = 460`, modal) mit `"Neu"`-Badges, Lesefortschritt und Sperrschutz. |
| `ChapterSelectScreen` | `class` | Kapitelauswahl-Screen (`Z = 460`, modal) mit Aktivierung freigeschalteter `ChapterRegistry`-Einträge. |
| `RelationshipOverviewScreen` | `class` | Beziehungsübersicht (`Z = 460`, modal) mit Affinitäts-Punkten, Tiers und Fortschritts-`Bar`s. |
| `QuoteBookScreen` | `class` | Zitatebuch-Screen (`Z = 460`, modal) für über Taste `B` gespeicherte Dialogzitate aus `QuoteBook`. |
| `GameRuntimeCoordinator` | `final class` | Vollständiger Spiel-Laufzeitkoordinator (`implements GameHost`) für `EngineApplication`, der `ScriptSession`, `AudioEngine`, `LipSyncAnalyzer`, `TextToSpeechService`, `AnimationEngine`, `TransitionManager`, `ScreenManager`, alle Dialog-/System-Screens, globale Shortcuts und (im Studio-Modus) `LiveDirectorOverlay`/`DeveloperInspectors` integriert. |

### Paketinterne Render- & Medienhelfer
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `UiRenderSupport` | `final class` *(package-private)* | Paketinterne Render-, Scissor-Stack-(`ScissorState` via `GL11.glScissor`), Scrollbar-Zeichen- und Headless-`FontManager`-Fallback-Hilfen. |
| `UiShaderEffectNode` | `class` | `#1922`: Post-Effekt auf einen UI-Teilbaum; bei reduzierten Effekten direkt gezeichnet, gleiches Layout. |
| `ShaderMaskUiNode` | `final class` | `#1949`: weiche Alpha-Maske aus einer Graustufentextur über einen UI-Teilbaum. |
| `DiegeticSurfaceUiProjector` | `final class` | `#1918`: `UiNode`-Screen als Textur auf einer 3D-Fläche, Maus per Sehstrahl. |
| `UiCanvasParticleSystem` | `class` | `#1947` (Framezeit offen): UI-Partikel zwischen den Knoten, ein Draw-Call, Pause bei `reduceMotion`. |
| `LottieUiNode` | `class` | `#1936` (Framezeit offen): spielt eine Teilmenge von Lottie-JSON als Vektorpfade ab. |
| `UiMediaSupport` | `final class` *(package-private)* | Paketinterne Dark-Slate-Karten-/Button-Helfer, Zeitstempel-/Spielzeit-Formatierung, `AudioEngine`/`TextToSpeechService`-Lookup und `PreviewImageNode` (STB-PNG-Dekodierung & lazy GL-Upload). |

### P0-Welle 9: Layout-Engines, Signals, Virtualisierung, Transitions & Accessibility (#1822–#1827)
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `FlexLayoutSolver` | `final class` | CSS-Flexbox-Engine (`#1822`) im Zwei-Pass-Algorithmus: `flex-direction`, `flex-wrap`, `justify-content`, `align-items`/`align-self`, `align-content`, `flex-grow`/`-shrink`/`-basis`, Gaps, Min/Max inkl. `min-width: auto`, intrinsische Containergröße, Quergröße aus aufgelöster Hauptgröße. |
| `FlexLayoutSolver.ContainerStyle`, `ItemStyle`, `Result`, `Direction`, `Wrap`, `Justify`, `Align`, `AlignContent` | `static final class` / `record` / `enum` | Container-/Element-Stile, Ergebnis (Containergröße, Rechtecke, Zeilenzahl) und CSS-Schlüsselwörter. |
| `FlexBox` | `class` | Flex-Container (`extends UiNode`, `.vjava`-Schlüsselwort `flexbox`) auf Basis von `FlexLayoutSolver`; Element-Stile je Kind über `itemStyle(child)`. |
| `GridLayoutSolver` | `final class` | CSS-Grid-Engine (`#1823`): `px`/`%`/`fr`/`auto`/`minmax()`/`repeat(n)`/`repeat(auto-fill)`, implizite Tracks, `grid-template-areas`, `grid-column`/`grid-row` mit `span`, Auto-Platzierung, Spalten vor Zeilen (Höhe-für-Breite). |
| `GridLayoutSolver.Track`, `TrackList`, `Area`, `Template`, `Item`, `Result`, `Kind` | `record` / `static final class` / `enum` | Track-Größenfunktion, Track-Liste mit Auto-Fill, benannter Bereich, Vorlage, Element-Platzierung, Ergebnis und Grenzart. |
| `CssGridBox` | `class` | Grid-Container (`extends UiNode`, `.vjava`-Schlüsselwort `cssgrid` mit `columns`/`rows`/`areas`/`gap`, Kind-Properties `grid_area`/`grid_column`/`grid_row`). |
| `UiSignalBindings` | `final class` | Bindet `SignalNode`s (`#1824`) allokationsfrei an `alpha`, `visible`, `enabled`, bevorzugte Breite, `Bar`-Wert sowie an `TextWidget`-Text. |
| `FenwickTree` | `final class` | Binary Indexed Tree über `double` (`O(log n)` Update/Präfixsumme/Offset → Index, `O(n)` Aufbau) für Zeilenhöhen (`#1825`). |
| `VirtualScrollView` | `class` | Virtualisierte Liste/Datentabelle (`#1825`, `extends UiNode`) für 100.000+ Zeilen mit festem Widget-Pool, Fenstercache und Fenwick-Zeilenhöhen. |
| `VirtualScrollView.RowAdapter` | `interface` | Datenquelle: Zeilenanzahl, Zeilenhöhe, Widget-Fabrik, Bindung. |
| `CompassBarWidget` | `class` | 360°-Kompassband (`#1837`) mit JOML-Azimuten, Wrap-Around-Glättung und Entfernungs-Badges; Nested: `MarkerKind`, `Projection`. |
| `RadialMenuWidget` | `class` | Sektor-Radialmenü (`#1838`) mit Maus/Stick, Totzone, 4°-Hysterese, Zeitlupenfaktor und Untermenü-Ringen; Nested: `Item`. |
| `InventoryMatrixWidget` | `class` | Matrix-Inventar (`#1839`) mit Zellenraster, Stapel/Split, `Shift+Klick`-Transfer, Auto-Sort, Filter; Nested: `Item`, `Placement`. |
| `DataTableWidget` | `class` | Virtualisierte Datentabelle (`#1840`) mit Sticky-Header, Drag-Resize, Multi-Spalten-TimSort, Bereichs-Selektion; Nested: `Model`, `Column`, `ColumnType`, `SortKey`. |
| `FocusTrapContainer` | `class` | Fokus-Käfig (`#1841`); `ScreenManager` beschränkt Tab/Pfeil/Gamepad-Fokus auf den aktiven Teilbaum. |
| `UiThemeTokenSheet` | `final class` | Design-Token/Themes (`#1842`): `theme <name> [extends <p>]:` in `.vjava`, `var(--token, ersatz)` in Screens, lokale `--token`-Überschreibung, Live-Wechsel (`activate`, Aktion `SetTheme("x")`). Themebar: `background`, `border_color`, `color`, `corner_radius`, `border_thickness`, `alpha`, `padding`/`xpadding`/`ypadding`, `spacing`, `size`, `width`/`xsize`, `height`/`ysize`. |
| `SpringTransitionEngine` | `final class` | Deklarative UI-State-Machine mit gedämpften Federn (`#1826`), RK4 in festen 1/720-s-Teilschritten + unverbindlichem Rest-Teilschritt (bildratenunabhängig); `.vjava`-Block `transition:`. |
| `SpringTransitionEngine.VisualState`, `SpringParams`, `Spring`, `TransitionSpec` | `enum` / `record` / `static final class` | Zustände `normal`/`hover`/`pressed`/`focused`/`disabled`, Federparameter, Einzel-Feder und Transition-Definition. |
| `AccessibilityRole` | `enum` | Plattformneutrale Rolle (`WINDOW`, `BUTTON`, `SLIDER`, …) (`#1827`). |
| `AccessibilityNode` | `record` | Schnappschuss eines Accessibility-Tree-Knotens (ID, Eltern, Rolle, Name, Wert, Fokus, Live-Region, Kinder). |
| `AccessibilityBackend` | `interface` | SPI für NSAccessibility/UI Automation/AT-SPI2 (Knoten neu/geändert/entfernt, Fokus, Ansage). |
| `NativeAccessibilityBackends` | `final class` | Headless Referenz-Backends `MacOsBackend`, `WindowsUiaBackend`, `LinuxAtSpiBackend` (Basis `MappedBackend`) mit Plattform-Vokabular, gespiegeltem Plattform-Baum und austauschbarem `NativeSink` (`RecordingSink`, `PlatformEvent`). |
| `NativeAccessibilityBackends.MappedBackend`, `MacOsBackend`, `WindowsUiaBackend`, `LinuxAtSpiBackend`, `NativeSink`, `RecordingSink`, `PlatformEvent` | `abstract static class` / `static final class` / `interface` / `record` | Siehe oben. |
| `PlatformAccessibilityBridge` | `final class` | Synchronisiert den `UiNode`-Baum der sichtbaren Screens per Diff mit einem `AccessibilityBackend` (Rollen, Werte, Fokus, Live-Regionen) und bildet Plattform-Aktionen auf den `AccessibilityInputBus` ab (`#1827`). |
| `PlatformAccessibilityBridge.Politeness`, `PlatformAction` | `enum` | Live-Region-Dringlichkeit und Aktionen von Hilfstechnologien. |

### P0-Welle 23: Docking-Tree & Multi-Monitor-Fenster (#1222, #1223)
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `DockNode` | `abstract sealed class` | Knoten des binären BSP-Docking-Baums (`#1222`) mit ID, Mindestgrößen und Tiefe; erlaubt nur `SplitNode` und `TabWellNode`. |
| `SplitNode` (+ `Orientation`) | `final class` / `enum` | Binäre Teilung mit stufenlosem `double`-Verhältnis (`HORIZONTAL` = nebeneinander, `VERTICAL` = übereinander). |
| `TabWellNode` | `final class` | Blatt: Tab-Container mit geordneten Panel-IDs und aktivem Reiter (`MIN_WIDTH = 64`, `MIN_HEIGHT = 48`). |
| `DockLayoutEngine` (+ `DockSide`, `PixelRect`, `Layout`) | `final class` / `enum` / `record`s | Rekursive BSP-Layout-Engine: ganzzahlige, überlappungsfreie und lückenlose Pixelaufteilung inkl. Splitter-Griffen, `hitTestSplitter`/`dragSplitter` (stufenlos, auf Mindestgrößen geklemmt), `dock`/`removePanel` (Einklappen leerer Container), verlustfreie JSON-Serialisierung (`toJson`/`fromJson`). Beleg: `DockLayoutEngineTest`. |
| `NativeWindowBackend` (+ `MonitorDescriptor`) | `interface` / `record` | SPI für native Fenster mit OpenGL-Share-Group (`#1223`): Monitore mit DPI-Faktor, Fenster mit `shareWith`, geteilte Texturen/Puffer, kontextlokale VAOs, `getError`. |
| `GlfwNativeWindowBackend` | `final class` | GLFW/OpenGL-3.3-Core-Implementierung (`glfwCreateWindow(..., share)`, `GLCapabilities` je Kontext, geteiltes Shader-Programm); headless nicht getestet. |
| `SimulatedGlWindowBackend` | `final class` | Headless Referenz-Backend mit GL-Fehlersemantik (Share-Group vs. kontextlokale VAOs, `GL_INVALID_OPERATION`/`GL_INVALID_VALUE`) und DPI-abhängiger Framebuffer-Größe. |
| `MultiMonitorWindowManager` (+ `SharedKind`, `FrameReport`, `PanelWindow`, `PanelPainter`, `PanelFrame`) | `final class` / `enum` / `record`s / `interface`s | Löst Panels aus dem `DockLayoutEngine`-Baum in eigene Fenster auf beliebigen Monitoren, teilt Texturen/VBOs/Font-Atlanten des Primärkontexts, baut VAOs je Kontext neu auf, rendert Frames mit DPI-gerechtem Viewport und meldet den ersten GL-Fehler; `redock` fügt das Panel wieder als Reiter ein. Beleg: `MultiMonitorWindowManagerTest`. |
| `SkillTreeCanvasWidget` | `final class` | Pan/Zoom-Skill-Tree mit Bezierkanten, Voraussetzungspfad, Suchsprung, Minikarte, Culling (`#1915`). |
| `TimelineScrubberWidget` | `final class` | Spuren, Keyframe-Rauten, Loop, Abspielkopf mit Einrasten über `SceneTimeline` (`#1916`). |
| `EasingCurveEditorWidget` | `final class` | Bezier-/Feder-Editor mit Vorschaukugel und `cubic-bezier`-Export (`#1917`). |
| `DetachedWindowManager` | `final class` | Panels herausziehen (auch per Titelleiste) in eigene Fenster, zeichnen und bedienen; Schließen dockt an dieselbe Stelle zurück. Im Studio für Inspektor und Konsole (`#1920`). |
| `OnScreenVirtualKeyboard` | `class` | QWERTZ/QWERTY/Kana, Raster und Daisywheel für `TextInput`; `gamepad()` wird vom `ScreenManager` bei Fokus aufgerufen, geöffnet über „Tastatur“ im `SaveLoadScreen` (`#1921`). |
| `HudMarkerOcclusionSolver` | `final class` | Entzerrt Weltmarker mit Sperrzonen und Federdämpfung (`#1923`). |
| `StructuredQuery` | `final class` | Parser und Filter für Abfrage-Tokens (`#1926`). |
| `StructuredQueryFilterBar` | `final class` | Suchleiste mit Einfärbung und Autocomplete (`#1926`). |
| `SparklineAndRadarChartWidget` | `final class` | LTTB-Verlauf und Spinnennetz-Diagramm (`#1927`). |
| `AudioSpectrumHudWidget` | `final class` | FFT-Balken/Wellenform aus `AudioEngine`-Bändern (`#1928`). |
| `UiGestureRecognizer` | `final class` | Gesten-Arena Zoom/Scroll, Randwischen, Maus über `TouchGestureRecognizer` (`#1929`). |
| `MapMarkerClusterSolver` | `final class` | Quadtree-Clustering von Kartenpins (`#1930`). |
| `MapClusterLayer` | `final class` | Kartenebene mit Badges und Klick-Zoom (`#1930`). |
| `ComponentSlotCompiler` | `final class` | `@component`-Vorlagen mit `slot`/`fill`, Scopes, Stilen, Ereignis-Bubbling (`#1931`). |
| `RecordSchemaFormBuilder` | `final class` | Formular aus Records, neue Kopie je Änderung (`#1932`). |
| `UiRange` | `@interface` | Zahlenbereich einer Record-Komponente (`#1932`). |
| `UiLabel` | `@interface` | Beschriftung einer Record-Komponente (`#1932`). |
| `SignLanguagePipWidget` | `final class` | Gebärdensprach-Overlay mit Zeitmarken je Zeile und Sprache (`#1933`). |
| `UiStyleHotPatchBridge` | `final class` | Loopback-Brücke für Live-Style-Patches ohne Neubau; im Studio-Modus vom `GameRuntimeCoordinator` gestartet, Gegenseite `tools.StudioUiStylePanel` (`#1937`). |
| `UiMeshBatch` | `final class (paketintern)` | Farbige Dreiecke in einem Draw-Call für Diagramme und Canvas. |

### Kapitel 5, A9: Eingabe und Bedienung
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `GazeDwellInputAdapter` | `final class` | Glättet Blick- bzw. Mauskoordinaten und klickt nach 0,3–2,0 s im 24-px-Radius (auf `core.DwellClickController`); Einstellung „Dwell Click“ (`#1954`). |
| `TutorialSpotlightOverlay` | `final class` | Abdunklung mit Ausschnitt und Erklärung, Klicks nur ins Ziel; noch von keinem Spielablauf benutzt (`#1955`). |
| `WireframeAccessibilitySkin` | `final class` | Kontur-Skin für Hintergründe und `NineSliceDrawable`; Einstellung „Wireframe Skin“ (`#1956`). |
| `UiEventReplayHarness` | `final class` | Zeichnet über `record` zugestellte Ereignisse als JSON auf, spielt sie ab, SHA-256 des Widgetbaums (`#1957`). |
| `DeviceSafeAreaProfiles` | `final class` | Geräteprofile (Skalierung, Ränder, Mindestschrift); Einstellung „Device Profile“, `auto` nach Auflösung (`#1958`). |
| `MathExpressionSpinBox` | `final class` | Zahlenfeld, das Rechenausdrücke per `CssExpression` auswertet (`#1959`). |
| `GlobalUiScaleSlider` | `final class` | Regler 75–175 %; wirkt über `ScreenManager.setUiScale` (`#1960`). Screens mit `Screen.keepUnscaled()` (`.vjava`, Sprechblasen, `@Draw`, 3D-Debug) bleiben unskaliert. |
| `TooltipLockManager` | `final class` | Verzögerung 0–1,5 s, Sofortöffnung in derselben Gruppe, Anzeige bei Tastaturfokus (`#1961`). |

### Kapitel 2: Editor-Komfort, Timeline-Werkzeuge, Monitor-Abstecken (#1252–#1261, #1268, #1269)
Eigenständige Widgets, noch **nicht** in `tools.StudioWindowController` eingebaut.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `SmartCodeTextArea` | `class` | `RichCodeTextArea` mit Multi-Cursor, Klammern, Snippets, Inlay-Hints, Code-Lens, Sticky-Kopf, Hover (`setCodeLenses`, `setInlayHints`, `setHoverPreview`, `revealLine`). |
| `MultiCursorModel` (+ `Cursor`) | `final class` | Beliebig viele Carets: `Ctrl+D`, Blockauswahl, Clipboard-Stack je Caret, zeilenweises Einfügen (`#1254`). |
| `BracketPairs` (+ `Pair`, `AutoEdit`) | `final class` / `record`s | Regenbogen-Paare und automatisches Schließen inkl. `@->{ }<<` (`#1259`). |
| `SnippetSession` | `final class` | Vorlagen mit Tab-Stopps und gespiegelten Platzhaltern (`#1261`). |
| `ScriptOutline` (+ `Block`) | `final class` / `record` | Einrückungsbasierte Blockstruktur für Sticky-Scroll und Breadcrumb. |
| `StickyScrollHeader` | `final class` | Fixierte, anklickbare Block-Kopfzeilen (`#1255`). |
| `BreadcrumbBar` | `final class` | `Datei > Label > Block > Statement` mit Label-Dropdown (`#1256`). |
| `EditorInlayHints` (+ `Hint`, `AssetProbe`) | `final class` / `record` / `interface` | Virtuelle Hinweise: Bildmaße, Audiodauer, Variablentyp (`#1257`). |
| `HoverPreviewPopover` (+ `Waveform`), `HoverPreviewResolver` (+ `Kind`, `Target`) | `final class`es | Vorschau für Bild (Cache des `AsyncImageStreamer`), Audio, Charakter, Label (`#1258`). |
| `EditorCodeLens` (+ `Lens`) | `final class` / `record` | `Referenzen \| Ab hier testen \| Wörter`; Testaktion z. B. an `StudioWindowController#jumpToLabelInPreview` (`#1260`). |
| `LockScrollLink` (+ `Mode`, `Anchor`) | `final class` | Gekoppeltes Scrollen zweier `SplitEditorPane` über Zeilenabstand oder `label`-/Say-/`translate`-Anker (`#1253`). |
| `KeyframeEditing` | `final class` | Einrasten, Strecken (`Alt+Drag`), Ripple im `DopeSheetView`; `SceneTimeline.Track` hat Mute/Solo/Lock, `SceneTimeline` Marker (`#1268`, `#1269`). |

`MultiMonitorWindowManager.reattachOrphanedWindows()` holt beim Monitor-Disconnect (`NativeWindowBackend.setMonitorListener`) Fenster auf den Primärbildschirm (`#1252`).

### P1-Welle 35: Split-Editor, Docking-Overlay, Perspektiven, Dope-Sheet, Kurven-Editor (#1228–#1231, #1233, #1234)
Alle Widgets sind eigenständig nutzbar, aber noch **nicht** in `tools.StudioWindowController` eingebaut.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `SplitEditorDocument` | `final class` | Geteiltes Dokument (`PieceTableEditor`) mit Dirty-Zustand, Undo/Redo und synchronen Beobachtern. |
| `SplitEditorPane` | `final class` | Editor-Ansicht (`extends UiNode`) mit eigenem Cursor und Scroll; Scroll-Anker folgt Änderungen oberhalb. |
| `SplitEditorManager` (+ `Tab`) | `final class` | Verschachtelte Editor-Gruppen auf `DockLayoutEngine` mit Tab-Leisten: Vorschau, Pinning, Mittelklick, Überlauf-Liste, Drag zum Umsortieren/Gruppenwechsel (Cursor/Scroll bleiben). |
| `DockWorkspace` | `final class` | Docking-Fläche mit ziehbaren Headern, Kompass-Drop-Zonen und exakter Vorschau; seitlich 30 % bzw. gespeicherte Mindestgröße. |
| `StudioPerspectiveManager` (+ `Perspective`, `WindowGeometry`) | `final class` / `enum` / `record` | Toolbar und `Ctrl/Cmd+1..4`; je Perspektive Docking-Baum, Seitenleisten, Werkzeuge, Fenstergeometrie; JSON. |
| `SceneTimeline` (+ `Track`, `Keyframe`, `TrackKind`) | `final class` / `enum` | Zeitspuren mit Keyframes und Bezier-Kontrollpunkten je Segment. |
| `SceneTimelineEvaluator` | `final class` | Cachefreie Auswertung (`xpos`, `ypos`, `zoom`, `alpha`, `rotate`) und Export als ATL `warp cubic_bezier(...)`. |
| `DopeSheetView` | `final class` | Dope-Sheet (`extends UiNode`) mit Box-Selektion, Verschieben und Scrub-Vorschau. |
| `BezierCurveEditor` | `final class` | Kurven-Editor (`extends UiNode`) mit Bezier-/Hermite-Griffen auf gemeinsamer Wert-Zeit-Achse. |
| `StudioWidgetPaint` | `final class` (paketintern) | Klartext-Zeichnen ohne Text-Tag-Auswertung. |

### P1-Welle 35: Frame-Graph, Command-Palette, Folding, Go-to-Definition, Minimap, HiDPI (#1244, #1247–#1250, #1828)
Noch **nicht** in `tools.StudioWindowController` eingebaut (der Studio-Editor ist weiterhin ein `TextInput`).

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `FrameBudgetGraph` (+ `Zone`, `FrameSample`) | `final class` / `record`s | Letzte 240 Frames gegen zwei Budgetlinien; Klick auf Ausreißer friert den Call-Tree ein und nennt die Zone mit größter Eigenzeit. |
| `MultiModeCommandPalette` (+ `Mode`, `Entry`, `Navigator`) | `final class` | Palette mit `>`, `@name[:n]` (n-te Zeile des Symbols, Definitionszeile = 1), `:n`, `#` und Frecency-Ranking. |
| `CodeFoldRange` | `record` | Faltbereiche (`label`, `menu`, `screen`, `transform`, Java-Block) aus dem CST. |
| `FoldingCodeView` | `class` | Nur-Lese-Code-Ansicht mit Gutter-Falten, Cursor, `F12`/`Ctrl+Klick`, `Shift+F12`. |
| `ProjectSymbolIndex` (+ `Kind`, `Occurrence`) | `final class` | Projektweite Definitionen/Verweise (Labels, Charaktere, Screens, Transforms, Assets). |
| `ReferenceListPanel` | `final class` | Verweise gruppiert nach Datei, klickbar. |
| `CodeMinimap` (+ `Marker`, `MarkerKind`) | `final class` | Minimap als eine gebackene Textur; Klick/Ziehen scrollt; Fehler-, Breakpoint-, Git-Marker. |
| `DisplayScaleContext` (+ `Activation`) | `final class` | `glfwGetWindowContentScale`, Pixel-Snapping; aktiv zeichnet `UiNode` eckige Rahmen hart. |
| `CodeTextPainter` | `final class` (paketintern) | Quelltext wörtlich zeichnen (Text-Tags maskiert); `drawOnBaseline` legt die Grundlinie auf `RichCodeTextArea.BASELINE` wie `imeRect()` (`#1844`). |

### P1-Welle 36 A: Bindungen, Anker, Fokus, Barrierefreiheit, Minimap (#1829, #1830, #1833–#1836)
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `UiBindingExpression` | `final class` | Kompilierter, typprüfbarer Ausdruck der Direktiven `bind(…)`, `twoWay($p)`, `expr(…)` (`#1829`) ohne Reflection; Nested: `Type`, `Kind`. |
| `UiDirectiveBinder` | `final class` | Direktiven-Regeln für `VJavaLinter` (`check`, Code `VJ-UI-101`) und Verdrahtung im `ScreenAstBuilder`; `bind`/`twoWay` folgen dem State je `Screen.update`, `expr` einmalig. |
| `ScreenAstBuilder`: Formulare und Drosselung | `.vjava` | `input`: `required true`, `pattern`, `min`, `max`, `validate true`, `required_message`/`pattern_message`/`range_message`, `error <statePfad>` setzen `:invalid` (`#1858`); Java-Regeln über `Screen.getValidator(id)`. `textbutton submit true` und Enter in validierten Feldern laufen über `Screen.trySubmit()`. `input`/`slider`: `debounce 250ms`, `throttle 16ms` verzögern das Zurückschreiben (`#1859`). |
| `AnchorConstraints` | `final class` | Kanten-/Mitten-/Geschwister-Anker mit Prozent+DP-Offsets (`#1830`); Nested: `Edge`, `Offset`, `Anchor`. |
| `AnchorLayout` | `final class` | Container, der Kinder nach `AnchorConstraints` in einer Safe-Zone platziert (`#1830`); noch kein `.vjava`-Schlüsselwort. |
| `SpatialFocusNavigator` | `final class` | Fokusgraph aus Strahlkegel + Überlappung mit Umlauf und Lesereihenfolge-Fallback (`#1833`); `ScreenManager` nutzt ihn für Pfeiltasten und D-Pad; Nested: `Direction`. |
| `StatusPalette` | `final class` | Ersatzpaletten je Dichromasie (`#1834`); Nested: `Status` mit Symbolraster. |
| `StatusBadge` | `final class` | Statusanzeige aus Palettenfarbe und redundanter Form (`#1834`). |
| `DyslexiaTypographyProfile` | `record` | Zentrales Lesbarkeitsprofil (`#1835`): Schrift, Zeichen-/Wortabstand, Zeilenhöhe >= 1,5, Leselineal; `activate`/`deactivate` erzwingen Reflow. |
| `ReadingRulerScreen` | `class` | Nicht-modales Leselineal-Overlay am Mauszeiger (`#1835`). |
| `FogOfWarMask` | `final class` | Inkrementelle Fog-of-War-Maske mit Dirty-Region (`#1836`). |
| `MinimapWidget` | `final class` | Minimap mit Kachel-/Vektorkarte, Blickkegel, Quest-Markern, Zoom und R8-Teil-Upload (`#1836`); Nested: `QuestMarker`. |

### P1-Welle 37 B: Audit, ASS/TTML, Touch-Overlay, Prompt-Glyphen, RTL, BiDi (#1851, #2046, #2437, #2442, #2634, #2635)
Noch **nicht** in `tools.StudioWindowController` eingebaut (`StudioTextField`, `UiAccessibilityAuditRunner`, `StyledSubtitleRenderer`).

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `UiAccessibilityAuditRunner` (+ `Options`, `Finding`, `Report`, `Severity`) | `final class` | WCAG-/Touch-Target-Audit (`#1851`) nach Headless-Layout: `MIN_TOUCH_TARGET` (44 dp), `TEXT_CONTRAST` (4,5:1, großer Text 3:1), `SCREEN_READER_NAME`; JSON mit Widget-Pfaden; CLI `main` (Exit 0/1/2). |
| `SubtitleTrack` (+ `Style`, `Span`, `Cue`, `Move`, `Transform`, `KaraokeKind`) | `record` / `enum` | Format-neutrales Untertitelmodell (`#2046`). |
| `AssSubtitleParser` | `final class` | ASS/SSA: Script Info, Styles, Events, Override-Tags (`\pos`, `\move`, `\an`, `\fad`, Farben, `\k/\kf/\ko`, `\t`, `\1vc`). |
| `TtmlSubtitleParser` | `final class` | TTML: Regionen, Stile, `p`/`span`/`br`, Zeitangaben; DOCTYPE abgewiesen. |
| `StyledSubtitleRenderer` (+ `TextMetrics`, `MonospaceMetrics`, `EngineTextMetrics`, `Frame`, `LineItem`, `RunItem`) | `final class` | Pixel-Layout mit Kollisionsvermeidung, Karaoke, Verläufen, Fade; `rasterize` (Ganzzahl-ARGB) und `draw`. |
| `VirtualTouchOverlay` (+ `StickMode`) | `class` | Schwebender/fester Stick, Totzone, Ursprungs-Tracking, JOML-`Vector2f`-Achsen, Radial-Aktionsbuttons (`#2437`). |
| `ActionGlyphResolver` (+ `DeviceFamily`, `Glyph`) | `final class` | Prompt-Symbole je zuletzt benutztem Gerät und aktivem `InputActionStack` (`#2442`); `{action:name}`-Tags; von `ScreenManager`/`TextWidget` genutzt. |
| `GamepadHintScreen` | `final class` | Tastensymbol-Leiste fürs Gamepad-Spielen (A weiter, Y Verlauf, RB/LB Schnellspeicher, Start Menü). |
| `UiLayoutDirection` | `enum` | `LTR`/`RTL`, `forLanguage("ar_SA")` (`#2634`). |
| `RtlLayoutMirror` | `final class` | Spiegelt fertiges Layout am Elternmittelpunkt (`AnchorLayout`: Safe-Zone); `Screen.layout` wendet es an; `Bar` füllt von rechts, `Viewport`-Scrollbar links, Pfeil-Beschriftungen gespiegelt. |
| `BidiTextModel` | `final class` | Anzeigereihenfolge (`java.text.Bidi`), visuelle Caret-Plätze, Split-Caret-Plätze (`#2635`). |
| `StudioTextField` (+ `CaretView`) | `class` | Textfeld mit visueller Links/Rechts-Navigation, geteiltem Caret und lückenloser visueller Auswahl (`#2635`). |

### P1-Welle 37 (A): `SplitPaneWidget`, `RichCodeTextArea`, `UiResponsive`, `AsyncImageWidget`, `SpeakerCaptionStyler`, `GamepadVirtualCursor` (#1843, #1844, #1846, #1848, #1849, #1850)

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `SplitPaneWidget` | `class` | Zwei-Panel-Split mit Divider-Ziehen, `minSize`-Klemmen (auch verschachtelt, `minimumSize()`), Doppelklick-Reset (#1843). |
| `TimelineCues` (+ `Cue`, `Action`) | `final class` | `#1271`: benannte Zeitachsen-Marker, feuern beim Playback genau einmal |
| `TimelineWaveform` | `final class` | `#1267`: Stereo-Min/Max-Hüllkurve für den Dope-Sheet-Hintergrund |
| `RichCodeTextArea` | `class` | Mehrzeiliges Codefeld: Zeilennummern, Wortumbruch (Zellenraster, CJK = 2 Zellen), Selektion, Undo/Redo, Spans, `imeRect()` (#1844), `EditListener` für jede Textänderung (#1232). |
| `GlfwImeBridge` | `final class` | GLFW-Preedit-Callback und `glfwSetPreeditCursorRectangle`; `toWindowRect` rechnet logisch in Fensterkoordinaten (#1844). |
| `UiResponsive` | `final class` | `@media`/`@container`-Regeln (`Rule`, `Size`), `apply` je Layout-Durchlauf in `Screen.layout`; `.vjava`-Schlüssel `@media (...)|prop` (#1846). |
| `AsyncImageStreamer` | `final class` | Worker-Dekodierung (STB), Downscale, zeitbudgetierter Upload über `GpuUploadQueue`, LRU-VRAM-Budget, Abbruch (#1848). |
| `AsyncImageWidget` | `class` | Bildwidget mit BlurHash-Platzhalter und Alpha-Fade, fordert nur beim Zeichnen an (#1848). |
| `BlurHash` | `final class` | BlurHash `encode`/`decode`/`isValid`/`averageColorHex` (#1848). |
| `SpeakerCaptionStyler` | `final class` | Sprecher-Badge-Farben mit Kontrast >= 7:1 je wählbarer `CaptionBox`, Präfix, Richtungspfeile (#1849). |
| `GamepadVirtualCursor` | `final class` | Stick-Zeiger mit Gravitationsdämpfung über Zielen, `collectTargets`, `poll`/`click` (#1850). |

### P1-Welle 38 (A): Quest-Journal (#4044)
| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `QuestJournalViewModel` | `final class` | Reaktives Journal über `QuestJournal`-Ereignisse: `quests(Category)`, `togglePin`, `addChangeListener`; Log pro Phase (neueste zuerst), Ziel-Häkchen. Vor `start` erzeugen. |
| `QuestJournalViewModel.Category` / `QuestView` / `PhaseView` / `ObjectiveView` | `enum` / `record` | Kategorie und Momentaufnahmen. |
| `QuestJournalPanel` | `final class` | `VBox`-Widget zum ViewModel (Pin-Knöpfe, Log, Checkboxen); noch nicht in Studio/Spiel eingebunden. |
| `AdaptiveToolSuggester` | `final class` | `#1417`: lokales Zählmodell für Aktionsübergänge mit deterministischer Gleichstandsauflösung; ohne Telemetrie, nicht in der Studio-Oberfläche verdrahtet. |
| `ContextRadialMenu` | `final class` | `#1370`: 8-Sektoren-Radialmenü per Rechtsklick-Geste (Öffnen am Zeiger, Richtung bewegen, Loslassen feuert die Aktion). |
| `RadialPinLayout` | `final class` | `#1370`: speichert Toolbar-Pins und Sektor-Profile je Kontext, nur für bekannte Befehle; keine Studio-Toolbar-Verdrahtung. |
| `ProjectScratchpad` | `final class` | `#1389`: `.kagayaki/scratch.md` laden/speichern und `@label`/`#asset` an einer Klickposition gegen den `ProjectSymbolIndex` auflösen. |
| `ReadingModeController` (+ `Typeface`) | `final class` / `enum` | `#1372`: reiner Ansichtsmodus (Umbruch, gedämpfte Kontrollfluss-Wörter); Text, Caret und Zeilen bleiben unverändert. Schriftprofil nur gewählt, nicht gerendert. |
| `ReferenceOverlayNode` | `class` | `#1376`: schwebendes Referenz-Overlay mit Click-Through-Schalter und Deckkraft; ohne Bildanzeige. |

### Kapitel 2: Studio-Werkzeuge (#1270–#1317)
Eigenständig nutzbar, noch **nicht** in `tools.StudioWindowController` bzw. `GameRuntimeCoordinator` eingebaut.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `OnionSkin` (+ `Ghost`, `Silhouette`) | `final class` / `record` / `interface` | Geisterposen (±n Keys, Schrittweite, Tönung) in eigener Framebuffer-Ebene, Komposit ins Fensterbild (`#1270`). |
| `ThemeTokenEditor` (+ `Contrast`) | `final class` / `record` | Token-Editor mit Live-Refresh, Kontrastprüfung, JSON unter `~/.kagayaki/themes/` (`#1289`). |
| `StudioKeymap` (+ `Stroke`, `Conflict`) | `final class` / `record`s | Chords, Konflikterkennung, `keybindings.json` (`#1290`). |
| `WorkspaceSessionManager` (+ `Session`, `TabState`, `BreakpointState`) | `final class` / `record`s | Benannte Kontexte aus Tabs, Breakpoints, Watches, Zoom (`#1291`). |
| `TransformGizmo` (+ `Handle`) | `final class` / `enum` | Verschieben/Drehen/Skalieren/Pivot; schreibt ATL-Werte in den Knoten (`#1294`). |
| `FloatingActionToolbar` | `final class` | `Wrap in if`, `Extract label`, `Align center` (`#1295`). |
| `ScriptOutlinePanel` (+ `Symbol`) | `final class` / `record` | Filterbarer Symbolbaum, folgt dem Cursor je Frame (`#1298`). |
| `QuickSwitchOverlay` | `final class` | `Ctrl+Tab`-MRU-Umschalter (`#1299`). |
| `WidgetInspector` (+ `Boxes`) | `final class` / `record` | Box-Overlay und Live-Padding (`#1301`). |
| `StatusTelemetryBar` (+ `Badge`, `Problem`, `ProblemPanel`) | `final class` / `enum` / `record` | Telemetrie-Badges mit Popups und Problem-Panel (`#1306`). |
| `ZenMode` (+ `TypewriterView`) | `final class` | `F11`-Zen-Mode, Typewriter-Scroll, Dimmen (`#1308`). |
| `AssetBulkInspector` (+ `AssetSettings`) | `final class` / `record` | Bulk-Bearbeitung als ein Undo-Schritt (`#1311`). |
| `CollaborationPresence` (+ `Presence`, `Relay`) | `final class` / `record` | Live-Cursor und Follow-Modus über TCP mit Token, unverschlüsselt (`#1317`). |

### Kapitel 2 (A3)

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| `AssetDropInserter` | `final class` | Asset-Drop zu `.vjava`-Befehl (`#1361`) |
| `CsvTableModel` | `final class` | typisierte CSV-Tabelle (`#1350`) |
| `CsvTableEditor` | `class` | Tabellen-Editor (`#1350`) |
| `WindowSnapGrid` | `final class` | Fenster einrasten und kacheln (`#1339`) |
| `GlfwWindowSnapper` | `final class` | Raster auf GLFW-Fenstern (`#1339`) |
| `SafeAreaMaskScreen` | `class` | 90-/80-%-Rahmen, Shift+F7 (`#1347`) |
| `CameraRail` | `final class` | Kamerafahrt (`#1324`) |
| `CameraRailEditor` | `class` | Editor mit Geschwindigkeits-Graph (`#1324`) |
| `OklchColor` | `record` | OKLCH-Farbe (`#1330`) |
| `ColorPickerDock` | `class` | Farb- und Gradient-Dock (`#1330`) |
| `AccessibilityInspectorScreen` | `class` | A11y-Overlay, F8 im Studio (`#1342`) |
| `StudioCueService` | `final class` | Ton- und Randblitz-Signale (`#1363`) |
| `FocusSpeechNarrator` | `final class` | Vorlesetexte (`#1366`) |
| `SpeechPreviewPanel` | `class` | Vorschau-Spalte (`#1366`) |
| `StudioRoleProfile` | `enum` | Rollenprofile (`#1333`) |
| `EditorKeymap` | `final class` | Vim-/Emacs-Belegung (`#1362`) |
| `MiniInspectorScreen` | `class` | Leiste in Fenster B (`#1354`) |
| `VectorIcon` | `enum` | Vektor-Icons (`#1357`) |
| `IconThemeManager` | `final class` | Icon-/Cursor-Theme (`#1357`) |
| `IconToolbar` | `class` | Icon-Werkzeugleiste (`#1357`) |

### Kapitel 5 (A3): Barrierefreiheit, RTL, Debug-Overlay, Widgets (#1880–#1896)
Eigenständig nutzbar, noch **nicht** in `GameRuntimeCoordinator` bzw. `tools.StudioWindowController` eingebaut.

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `ScreenMagnifierOverlay` | `class` | Lupe 2x–4x (`Strg+M`), Framebuffer-Kopie ohne Selbstrekursion (`#1880`). |
| `SwitchScanningNavigator` | `final class` | Ein-Tasten-Scanning über `core.SwitchScanEngine`; `ScreenManager.setReservedKey`; Anzeige `switch_scan_hint`. Im Spiel über `PreferencesState.switchScanSeconds` (Einstellung „Switch Scanning“), Taste = Aktion `Advance` (`#1881`). |
| `PhotosensitiveSafetyPass` | `final class` | GPU-Limiter gegen Blitze über 3 Hz, je Pixel (`#1882`). Im Spiel als letzter Schritt von `GameRuntimeCoordinator.renderUi` (Bühne und Oberfläche), solange `PreferencesState.flashProtection` an ist (Einstellung „Flash Protection“, Voreinstellung an). Die ersten rund 0,2 s bleiben ungedämpft. |
| `RubyAnnotationRenderer` | `class` | Furigana-Widget, Markup `{ruby:漢\|かん}` (`#1884`). |
| `LiveLayoutBoxInspector` (+ `Measurement`) | `class` / `record` | Box-Model-, Gap-, Grid- und Flex-Overlay (`#1886`). |
| `ClosableTabBarWidget` | `class` | Ziehbare, schließbare Reiter mit Überlauf-Menü (`#1888`). |
| `DockLayoutManager` (+ `Zone`) | `final class` / `enum` | Fassade über `DockLayoutEngine` mit JSON-Datei (`#1889`). |
| `MultiSelectChipField` | `class` | Suchbare Chip-Auswahl (`#1890`). |
| `MaskedTextField` | `class` | Eingabemasken (`#1891`). |
| `AnchoredPopoverOverlay` (+ `Placement`, `Side`) | `class` | Popover mit Kantenflip (`#1892`). |
| `NestedInspectTooltip` | `class` | Bis zu vier gestapelte Tooltips (`#1893`). |
| `ActionableSnackbarQueue` (+ `Snackbar`) | `class` / `record` | Snackbar mit Aktion, Hover-Pause, Wegwischen (`#1894`). |
| `SkeletonShimmerNode` | `class` | Lade-Platzhalter ohne Layout-Sprung (`#1895`). |
| `AccordionGroupWidget` | `class` | Gefederte Klappsektionen (`#1896`). |
| `OverlayPaint`, `UiSpring` | `final class` (paketintern) | Zeichenhilfen und Feder dieser Widgets. |
| `Stage3DScriptWatch` | `final class` (paketintern) | Meldet im Studio gespeicherte `.vjava` mit 3D-Definitionen. |

## Öffentliche API-Signaturen

### `ThemePalette`
```java
public final class ThemePalette {
    public static final String CANVAS_BG = "#0d0e15";
    public static final String PANEL_SURFACE = "#161822";
    public static final String PANEL_GLASS = "#161822d9";
    public static final String ELEVATED = "#1f2232";
    public static final String BORDER = "#2e334a";
    public static final String ACCENT_IDLE = "#388bfd";
    public static final String ACCENT_HOVER = "#58a6ff";
    public static final String ACTIVE_SELECTED = "#f0883e";
    public static final String DISABLED = "#8b949e7f";
    public static final String TEXT_PRIMARY = "#f0f6fc";
    public static final String TEXT_MUTED = "#8b949e";
    public static final String SUCCESS = "#3fb950";
    public static final String WARNING = "#d29922";
    public static final String ERROR = "#f85149";

    public static float[] straightRgba(String hex)
    public static float[] premultipliedRgba(String hex, float alphaMultiplier)
}
```

### `UiNode`
```java
public abstract class UiNode {
    public Vec2f measure(float availableWidth, float availableHeight)
    public void layout(Rect2f resolvedBounds)
    public void update(double dt)
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)

    public UiNode dispatchMouseMove(float lx, float ly)
    public boolean dispatchMouseDown(float lx, float ly, int button)
    public boolean dispatchMouseUp(float lx, float ly, int button)
    public boolean dispatchMouseScroll(float lx, float ly, double scrollY)
    public boolean dispatchKeyPressed(int key, int mods)
    public boolean dispatchCharTyped(char ch)
    public void setHoveredDeep(boolean hovered)

    public UiNode addChild(UiNode child)
    public boolean removeChild(UiNode child)
    public void clearChildren()
    public List<UiNode> getChildren()
    public UiNode getParent()
    public Rect2f getContentBounds()
    public UiNode setPadding(float all) / setPadding(float horizontal, float vertical) / setPadding(float left, float top, float right, float bottom)
    public String getId() / setId(String id)
    public Rect2f getBounds() / setBounds(Rect2f bounds)
    public float getPreferredWidth() / setPreferredWidth(float w)
    public float getPreferredHeight() / setPreferredHeight(float h)
    public UiNode setPreferredSize(float w, float h)
    public boolean isVisible() / setVisible(boolean visible)
    public boolean isEnabled() / setEnabled(boolean enabled)
    public boolean isFocusable() / setFocusable(boolean focusable)
    public boolean isHovered() / isFocused() / setFocused(boolean focused) / isPressed()
    public float getAlpha() / setAlpha(float alpha)
    public String getBackgroundColorHex() / setBackgroundColorHex(String hex)
    public String getBorderColorHex() / setBorderColorHex(String hex)
    public float getBorderThickness() / setBorderThickness(float t)
    public float getCornerRadius() / setCornerRadius(float r)
}
```

### `Screen` & `ScreenManager`
```java
public class Screen {
    public record KeyBinding(int glfwKey, int requiredModsMask, Runnable action) {}
    public static final class ScreenTimer {
        public ScreenTimer(double intervalSeconds, boolean repeat, Runnable action)
        public void update(double dt)
        public boolean isFinished()
    }

    public Screen(String name)
    public Screen(String name, int zOrder, boolean modal)
    public void onShow()
    public void onHide()
    public void layout(float logicalWidth, float logicalHeight)
    public void update(double dt)
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)
    public Screen addKeyBinding(int glfwKey, Runnable action)
    public Screen addKeyBinding(int glfwKey, int requiredModsMask, Runnable action)
    public Screen addTimer(double intervalSeconds, boolean repeat, Runnable action)
    public boolean triggerKeyBindings(int key, int mods)
    public List<KeyBinding> getKeyBindings()
    public String getName()
    public int getZOrder() / setZOrder(int zOrder)
    public boolean isModal() / setModal(boolean modal)
    public boolean isVisible() / setVisible(boolean visible)
    public UiNode getRoot() / setRoot(UiNode root)
}

public final class ScreenManager {
    public void setLogicalSize(float width, float height)
    public void registerScreen(Screen screen)
    public void showScreen(Screen screen) / public boolean showScreen(String name)
    public boolean hideScreen(String name)
    public boolean toggleScreen(String name)
    public Screen getScreen(String name)
    public List<Screen> getVisibleScreensSorted()
    public Screen getTopModalScreen()
    public boolean isModalActive()
    public List<Screen> getInputEligibleScreensTopDown()
    public void update(double dt, InputManager input)
    public void routeInput(InputManager input)
    public boolean dispatchMouseDown(float lx, float ly, int button)
    public boolean dispatchMouseUp(float lx, float ly, int button)
    public boolean dispatchMouseScroll(float lx, float ly, double scrollY)
    public boolean dispatchKeyPressed(int key, int mods)
    public boolean dispatchCharTyped(char ch)
    public void cycleFocus(Screen screen, boolean reverse)
    public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)
    public UiNode getFocusedNode()
    public float getLogicalWidth() / public float getLogicalHeight()
}
```

### Layout-Container (`VBox`, `HBox`, `Grid`, `Fixed`, `Frame`, `WindowBox`, `Viewport`, `VpGrid`)
```java
public class VBox extends UiNode {
    public VBox()
    public VBox setSpacing(float spacing) / getSpacing()
    public VBox setFillWidth(boolean fillWidth) / isFillWidth()
    public VBox setAlignCenterX(boolean alignCenterX) / isAlignCenterX()
}

public class HBox extends UiNode {
    public HBox()
    public HBox setSpacing(float spacing) / getSpacing()
    public HBox setAlignCenterY(boolean alignCenterY) / isAlignCenterY()
    public HBox setFillHeight(boolean fillHeight) / isFillHeight()
}

public class Grid extends UiNode {
    public Grid(int columns, int rows)
    public Grid setSpacing(float h, float v)
    public int getColumns() / getRows() / float getHorizontalSpacing() / float getVerticalSpacing()
}

public class Fixed extends UiNode {
    public record AlignmentSpec(float xPos, float yPos, float xAlign, float yAlign, boolean hasXPos, boolean hasYPos, boolean hasXAlign, boolean hasYAlign) {}
    public Fixed()
    public Fixed addChildAt(UiNode child, float x, float y, float width, float height)
    public Fixed setChildAlignment(UiNode child, AlignmentSpec spec)
}

public class Frame extends UiNode {
    public static final float DEFAULT_CORNER_RADIUS = 8.0f;
    public static final float DEFAULT_BORDER_THICKNESS = 1.0f;
    public Frame()
    public Frame setNineSlice(NineSliceDrawable nineSlice) / public NineSliceDrawable getNineSlice()
}

public class WindowBox extends UiNode {
    public static final float DEFAULT_HEADER_HEIGHT = 40.0f;
    public static final float DEFAULT_TITLE_FONT_SIZE = 20.0f;
    public WindowBox() / public WindowBox(String title)
    public WindowBox setTitle(String title) / getTitle()
    public WindowBox setHeaderHeight(float headerHeight) / getHeaderHeight()
    public WindowBox setTitleFontSize(float titleFontSize) / getTitleFontSize()
    public Rect2f getWindowContentBounds()
}

public class Viewport extends UiNode {
    public static final float DEFAULT_SCROLL_STEP = 48.0f;
    public static final float SCROLLBAR_WIDTH = 8.0f;
    public Viewport()
    public Viewport setScrollY(float scrollY) / getScrollY() / float getMaxScrollY() / float getContentHeight()
    public Viewport setScrollbarVisible(boolean scrollbarVisible) / isScrollbarVisible()
    public Viewport setScrollStep(float scrollStep) / getScrollStep()
    public boolean isDraggingScrollbar()
}

public class VpGrid extends UiNode {
    public static final float DEFAULT_SCROLL_STEP = 64.0f;
    public VpGrid(int columns, float cellWidth, float cellHeight)
    public VpGrid setSpacing(float h, float v)
    public int getColumns() / float getCellWidth() / float getCellHeight() / float getHorizontalSpacing() / float getVerticalSpacing()
    public VpGrid setScrollY(float scrollY) / getScrollY() / float getMaxScrollY() / float getTotalContentHeight()
    public int getTotalRows() / int getFirstVisibleRow() / int getLastVisibleRow()
    public VpGrid setScrollbarVisible(boolean scrollbarVisible) / isScrollbarVisible()
    public VpGrid setScrollStep(float scrollStep) / getScrollStep()
}
```

### Widgets & `ScreenAstBuilder`
```java
public class TextWidget extends UiNode {
    public static final float DEFAULT_FONT_SIZE = 24.0f;
    public static final float DEFAULT_LINE_SPACING = 1.15f;
    public TextWidget(String text)
    public TextWidget setText(String text) / getText()
    public TextWidget setFontSize(float fontSize) / getFontSize()
    public TextWidget setLineSpacing(float lineSpacing) / getLineSpacing()
    public TextWidget setColorHex(String colorHex) / getColorHex()
    public TextWidget setDropShadow(boolean dropShadow) / isDropShadow()
    public TextWidget setTypewriterCps(float cps) / getTypewriterCps()
    public TextWidget setFontManager(FontManager fontManager)
    public StyledTextLayout.TypewriterController getTypewriter()
    public StyledTextLayout getLayout()
}

public class TextButton extends UiNode {
    public static final float DEFAULT_FONT_SIZE = 22.0f;
    public static final float DEFAULT_CORNER_RADIUS = 6.0f;
    public TextButton(String label, Runnable onClick)
    public TextButton setText(String text) / getText()
    public TextButton setOnClick(Runnable onClick) / getOnClick()
    public TextButton setSelected(boolean selected) / isSelected()
    public TextButton setFontSize(float fontSize) / getFontSize()
    public String getCurrentSurfaceColorHex() / getCurrentBorderColorHex() / getCurrentTextColorHex()
    public void click()
}

public class ImageButton extends UiNode {
    public ImageButton(String idlePath, String hoverPath, Runnable onClick)
    public ImageButton setDisabledPath(String disabledPath) / getDisabledPath()
    public ImageButton setIdlePath(String idlePath) / getIdlePath()
    public ImageButton setHoverPath(String hoverPath) / getHoverPath()
    public ImageButton setSelectedPath(String selectedPath) / getSelectedPath()
    public ImageButton setSelected(boolean selected) / isSelected()
    public ImageButton setOnClick(Runnable onClick) / getOnClick()
    public String getCurrentImagePath()
    public void click()
}

public class Hotspot extends UiNode {
    public Hotspot(Rect2f area, Runnable onClick)
    public Rect2f getArea() / Hotspot setArea(Rect2f area)
    public Hotspot setOnClick(Runnable onClick) / getOnClick()
    public Hotspot setHoveredColorHex(String hoveredColorHex) / getHoveredColorHex()
    public boolean isInside(float lx, float ly)
}

public class Hotbar extends UiNode {
    public Hotbar(Rect2f area, Supplier<Float> valueSupplier, float maxValue)
    public Rect2f getArea() / Hotbar setArea(Rect2f area)
    public float getMaxValue() / Hotbar setMaxValue(float maxValue)
    public float getCurrentValue() / float getNormalizedRatio()
    public Hotbar setFillColorHex(String fillColorHex) / getFillColorHex()
    public Hotbar setTrackColorHex(String trackColorHex) / getTrackColorHex()
}

public class Imagemap extends UiNode {
    public Imagemap(String groundPath, String hoverPath)
    public String getGroundPath() / Imagemap setGroundPath(String groundPath)
    public String getHoverPath() / Imagemap setHoverPath(String hoverPath)
    public Hotspot addHotspot(Rect2f area, Runnable onClick)
    public Hotbar addHotbar(Rect2f area, Supplier<Float> valueSupplier, float maxValue)
    public List<Hotspot> getHotspots() / List<Hotbar> getHotbars()
}

public class Bar extends UiNode {
    public static final float DEFAULT_WIDTH = 300.0f;
    public static final float DEFAULT_HEIGHT = 24.0f;
    public Bar(float value, float max)
    public Bar setValue(float value) / float getValue()
    public Bar setRange(float max) / float getMax() / float getNormalizedValue()
    public Bar setFillColorHex(String fillColorHex) / getFillColorHex()
    public Bar setTrackColorHex(String trackColorHex) / getTrackColorHex()
}

public class VBar extends UiNode {
    public static final float DEFAULT_WIDTH = 24.0f;
    public static final float DEFAULT_HEIGHT = 200.0f;
    public VBar(float value, float max)
    public VBar setValue(float value) / float getValue()
    public VBar setRange(float max) / float getMax() / float getNormalizedValue()
    public VBar setFillColorHex(String fillColorHex) / getFillColorHex()
    public VBar setTrackColorHex(String trackColorHex) / getTrackColorHex()
}

public class Slider extends UiNode {
    public static final float DEFAULT_WIDTH = 300.0f;
    public static final float DEFAULT_HEIGHT = 28.0f;
    public Slider(float value, float min, float max, Consumer<Float> onChanged)
    public Slider setValue(float value) / float getValue() / float getMin() / float getMax()
    public Slider setStep(float step) / float getStep()
    public boolean isDragging()
    public Slider setOnChanged(Consumer<Float> onChanged)
    public float getNormalizedValue()
}

public class TextInput extends UiNode {
    public static final float DEFAULT_WIDTH = 340.0f;
    public static final float DEFAULT_HEIGHT = 44.0f;
    public static final float DEFAULT_FONT_SIZE = 20.0f;
    public TextInput(String initialText, Consumer<String> onSubmit)
    public TextInput setText(String text) / getText()
    public TextInput setPlaceholder(String placeholder) / getPlaceholder()
    public TextInput setAllowChars(String allowChars) / getAllowChars()
    public TextInput setMaxLength(int maxLength) / int getMaxLength()
    public TextInput setOnSubmit(Consumer<String> onSubmit)
    public TextInput setOnChanged(Consumer<String> onChanged)
    public TextInput setFontSize(float fontSize) / float getFontSize()
}

public class DragItem extends UiNode {
    public static final float DEFAULT_SIZE = 96.0f;
    public DragItem(String id, Object payload)
    public Object getPayload() / DragItem setPayload(Object payload)
    public DragItem setDropTarget(boolean dropTarget) / isDropTarget()
    public DragItem setDraggable(boolean draggable) / isDraggable()
    public DragItem setSnappable(boolean snappable) / isSnappable()
    public DragItem setOnDrop(BiConsumer<DragItem, DragItem> onDrop) / getOnDrop()
    public DragItem getSnappedTo() / boolean isDragging()
}

public class DragGroup extends UiNode {
    public DragGroup()
    public DragGroup addDragItem(DragItem item)
    public List<DragItem> getItems()
    public DragItem getActiveDraggedItem()
    public DragItem findDropTargetAt(float lx, float ly, DragItem dragged)
    public DragItem findIntersectingDropTarget(DragItem dragged)
}

public class CustomDisplayableWidget extends UiNode {
    public CustomDisplayableWidget(CustomDisplayable displayable)
    public CustomDisplayable getDisplayable()
    public CustomDisplayableWidget setDisplayable(CustomDisplayable displayable)
}

public final class ScreenAstBuilder {
    public static Screen build(VJavaAst.ScreenDef def, ScriptRuntime runtimeOrNull, Consumer<String> actionDispatcher)
}
```

### Dialog-Modi, Overlays & System-Screens
```java
public class AdvDialogueScreen extends Screen {
    public static final String SCREEN_NAME = "adv_dialogue";
    public static final float PANEL_X = 140.0f, PANEL_Y = 790.0f, PANEL_W = 1640.0f, PANEL_H = 250.0f;
    public static final double BLEEP_THROTTLE_SECONDS = 0.055;
    public static final double SKIP_STEP_SECONDS = 0.05;

    public AdvDialogueScreen(ScriptSession session, ScreenManager screenManager)
    public AdvDialogueScreen(ScriptSession session, ScreenManager screenManager, AudioEngine audioEngine, TextToSpeechService ttsService)
    public void handlePrimaryAdvance()
    public boolean toggleSkip() / void setSkipActive(boolean active) / boolean isSkipActive()
    public boolean toggleAuto() / void setAutoActive(boolean active) / boolean isAutoActive()
    public void setAutoSuspended(boolean suspended)  // Plattform-Overlay (#5497)
    public int getBleepCount() / int getVisibleCharCount() / boolean isTypewriterFinished()
    public Rect2f getDialogueBoxBounds() /* aktuelle Bounds, ggf. Safe-Area-verschoben */ / TextWidget getSpeakerNameWidget() / TextWidget getDialogueTextWidget() / HBox getQuickMenuRow()
    public void setAudioEngine(AudioEngine audioEngine) / void setTtsService(TextToSpeechService ttsService)
    public void syncFromRuntime(boolean force)
    public void applySafeArea(SafeAreaProvider provider)   // #5444; automatisch in onShow(), wenn als Service registriert
    public Rect2f getSpeakerBadgeBounds()
}

public class NvlDialogueScreen extends Screen {
    public static final String SCREEN_NAME = "nvl_dialogue";
    public NvlDialogueScreen(ScriptSession session)
    public void handlePrimaryAdvance()
    public void syncFromRuntime(boolean force)
    public List<String> getEntries() / int getEntryCount() / boolean isLatestTypewriterFinished()
    public Viewport getViewport() / VBox getParagraphContainer() / List<TextWidget> getParagraphWidgets()
}

public class BubbleDialogueScreen extends Screen {
    public static final String SCREEN_NAME = "bubble_dialogue";
    public static final String PRESETS_FILE_NAME = "bubble_layouts.json";
    public static final float DEFAULT_BOX_W = 540.0f, DEFAULT_BOX_H = 160.0f;

    public record BubbleLayoutConfig(float boxX, float boxY, float boxW, float boxH, float tailX, float tailY) {
        public boolean containsBox(float lx, float ly)
        public boolean isNearTailTip(float lx, float ly, float radius)
    }
    public record BubbleEntry(String lineId, String speakerId, String speakerName, String speakerColorHex, String text, BubbleLayoutConfig layout) {}

    public BubbleDialogueScreen(ScriptSession session)
    public boolean toggleEditorMode() / void setEditorMode(boolean active) / boolean isEditorActive()
    public void setRetainPreviousBubbles(boolean retainPreviousBubbles) / boolean isRetainPreviousBubbles() / void clearRetainedBubbles()
    public void setLayoutPreset(String key, BubbleLayoutConfig config) / BubbleLayoutConfig getLayoutPreset(String key) / Map<String, BubbleLayoutConfig> getLayoutPresets()
    public BubbleEntry getActiveBubble() / List<BubbleEntry> getRetainedBubbles() / int getVisibleBubbleCount()
    public void handlePrimaryAdvance() / void syncFromRuntime(boolean force)
    public BubbleLayoutConfig resolveLayoutForPrompt(ScriptRuntime.DialoguePrompt prompt)
    public Vec2f resolveSpeakerAnchor(String speakerId)
    public void savePresetsToDisk()
}

public class QuickMenuScreen extends Screen {
    public static final String SCREEN_NAME = "quick_menu";
    public static final int Z_ORDER = SceneLayer.Z_SCREENS + 10;
    public QuickMenuScreen(ScriptSession session, ScreenManager screenManager)
    public HBox getBarBox() / TextButton getBackButton() / getHistoryButton() / getSkipButton() / getAutoButton() / getSaveButton() / getQuickSaveButton() / getQuickLoadButton() / getPrefsButton()
}

public class ChoiceMenuScreen extends Screen {
    public static final String SCREEN_NAME = "choice_menu";
    public ChoiceMenuScreen(ScriptSession session)
    public void syncFromRuntime(boolean forceRebuild)
    public List<TextButton> getOptionButtons() / Bar getTimeoutBar() / TextWidget getCaptionLabel()
}

public class InputOverlayScreen extends Screen {
    public static final String SCREEN_NAME = "input_overlay";
    public InputOverlayScreen(ScriptSession session)
    public void syncFromRuntime(boolean force)
    public void submitCurrentText(String text)
    public TextWidget getPromptLabel() / TextInput getTextInput() / TextButton getConfirmButton()
}

public class MainMenuScreen extends Screen {
    public static final String SCREEN_NAME = "main_menu";
    public MainMenuScreen(ScriptSession session, ScreenManager screenManager)
    public void refreshContinueState()
    public String getNewestSaveSlotId() / TextWidget getTitleBanner()
    public TextButton getStartButton() / getContinueButton() / getLoadButton() / getGalleryButton() / getMusicRoomButton() / getEndingsButton() / getAchievementsButton() / getPreferencesButton() / getControlsButton() / getAboutButton() / getQuitButton()
}

public class SaveLoadScreen extends Screen {
    public static final String SCREEN_NAME = "save_load";
    public static final int SLOTS_PER_PAGE = 6;
    public static final int TOTAL_PAGES = 5;
    public enum Mode { SAVE, LOAD }
    public enum FilterTab { MANUAL, QUICK, AUTO }
    public static final class SlotCardView {
        public String getSlotId() / Frame getCardNode() / TextWidget getTitleLabel() / getMetaLabel() / getPreviewTextLabel() / TextButton getActionButton() / getDeleteButton() / boolean isOccupied() / boolean hasThumbnail() / int getThumbnailWidth() / int getThumbnailHeight()
    }

    public SaveLoadScreen(ScriptSession session, ScreenManager screenManager)
    public void setMode(Mode mode) / Mode getMode()
    public void setFilterTab(FilterTab tab) / FilterTab getFilterTab()
    public void setPage(int pageIndex) / int getCurrentPage()
    public void refreshSlots()
    public void handleSlotAction(String slotId) / void handleSlotDelete(String slotId)
    public List<SlotCardView> getVisibleCards() / TextInput getCustomNameInput() / List<TextButton> getPageButtons()
}

public class PreferencesScreen extends Screen {
    public static final String SCREEN_NAME = "preferences";
    public PreferencesScreen(ScriptSession session, ScreenManager screenManager)
    public void refreshFromPreferences()
    public void cycleDialogueMode() / void cycleLanguage() / void selectLanguage(String language) / void toggleRenderMode() / void savePreferences()
    public void setFontManager(FontManager fontManager)
    public Slider getMasterSlider() / getMusicSlider() / getSfxSlider() / getVoiceSlider() / getAmbientSlider() / getTextSpeedSlider() / getAutoDelaySlider() / getUiScaleSlider()
    public TextButton getFullscreenToggle() / getSkipUnreadToggle() / getSkipAfterChoicesToggle() / getDialogueModeButton() / getLanguageButton() / getRenderModeButton() / getSelfVoicingToggle() / getDyslexiaFontToggle()
}

public class ControlsScreen extends Screen {
    public static final String SCREEN_NAME = "controls";
    public enum Category { ALL, KEYBOARD, MOUSE, GAMEPAD }
    public record BindingEntry(Category category, String input, String action) {}

    public ControlsScreen(ScreenManager screenManager)
    public void setCategory(Category category) / Category getActiveCategory()
    public List<BindingEntry> getVisibleBindings()
}

public class AboutScreen extends Screen {
    public static final String SCREEN_NAME = "about";
    public AboutScreen(ScriptSession session, ScreenManager screenManager)
    public void refreshInfo()
    public TextWidget getProjectTitleValue() / getProjectVersionValue() / getAuthorValue() / getEngineVersionValue() / getBackendValue() / getRenderModeValue() / getLicenseSummary()
}

public class HistoryLogScreen extends Screen {
    public static final String SCREEN_NAME = "history_log";
    public static final class HistoryRowView {
        public HistoryLog.HistoryEntry getEntry() / TextWidget getSpeakerLabel() / getTextLabel() / TextButton getReplayVoiceButton() / getJumpBackButton()
    }

    public HistoryLogScreen(ScriptSession session, ScreenManager screenManager)
    public HistoryLogScreen(ScriptSession session, ScreenManager screenManager, AudioEngine audioEngine)
    public void refreshEntries() / void replayVoice(String voicePath) / boolean jumpBackTo(HistoryLog.HistoryEntry entry)
    public void setAudioEngine(AudioEngine audioEngine)
    public List<HistoryRowView> getRowViews() / Viewport getViewport()
}

public class GalleryScreen extends Screen {
    public static final String SCREEN_NAME = "gallery";
    public static final class GalleryCardView {
        public GalleryManager.GalleryEntry getEntry() / boolean isUnlocked() / TextButton getSelectButton() / String getDisplayedAssetPath()
    }

    public GalleryScreen(ScriptSession session, ScreenManager screenManager)
    public void refreshGallery() / void selectEntry(GalleryManager.GalleryEntry entry) / void stepVariation(int delta)
    public void toggleZoom() / void setZoomed(boolean zoomed) / boolean isZoomed()
    public List<GalleryCardView> getCardViews() / GalleryManager.GalleryEntry getSelectedEntry() / int getVariationIndex() / String getActiveVariationPath()
}

public class MusicRoomScreen extends Screen {
    public static final String SCREEN_NAME = "music_room";
    public static final int SPECTRUM_BAND_COUNT = 16;

    public MusicRoomScreen(ScriptSession session, ScreenManager screenManager)
    public MusicRoomScreen(ScriptSession session, ScreenManager screenManager, AudioEngine audioEngine)
    public void registerTrackTitle(String trackId, String displayName)
    public void refreshTracks() / void playTrack(String trackId) / void stopPlayback()
    public void setAudioEngine(AudioEngine audioEngine)
    public float[] getSpectrumBands() / String getCurrentTrackId() / TextWidget getNowPlayingLabel() / TextButton getStopButton() / List<TextButton> getTrackButtons() / List<VBar> getSpectrumBars()
}

public class EndingsTreeScreen extends Screen {
    public static final String SCREEN_NAME = "endings_tree";
    public record TreeNodeView(EndingsManager.EndingDef ending, int depth, boolean unlocked, TextWidget titleLabel, TextWidget statusLabel) {}

    public EndingsTreeScreen(ScriptSession session, ScreenManager screenManager)
    public void refreshTree()
    public List<TreeNodeView> getNodeViews() / Bar getCompletionBar() / TextWidget getCompletionLabel()
}

public class AchievementsScreen extends Screen {
    public static final String SCREEN_NAME = "achievements";
    public record AchievementRowView(AchievementManager.AchievementDef definition, boolean unlocked, TextWidget titleLabel, TextWidget descriptionLabel, TextWidget statusLabel) {}

    public AchievementsScreen(ScriptSession session, ScreenManager screenManager)
    public void refreshAchievements()
    public List<AchievementRowView> getRows() / TextWidget getSummaryLabel() / Bar getProgressBar()
}

public class NotificationToastOverlay extends Screen {
    public static final String SCREEN_NAME = "notification_toast";
    public static final double DEFAULT_TOAST_DURATION = 4.0;
    public record ToastPayload(String title, String subtitle) {}

    public NotificationToastOverlay(ScriptSession session, ScreenManager screenManager)
    public void pushToast(String title, String subtitle)
    public void setSkipPillActive(boolean active) / void setAutoPillActive(boolean active)
    public boolean isToastVisible() / ToastPayload getActiveToast() / int getPendingToastCount() / Frame getToastCard() / Frame getStatusPill() / TextWidget getStatusPillText()
}

public final class GameRuntimeCoordinator implements GameHost {
    public GameRuntimeCoordinator()
    public GameRuntimeCoordinator(boolean autoStartMainMenu)
    @Override public void init(EngineApplication app, boolean glEnabled)
    @Override public void update(double dt, InputManager input)
    @Override public void renderUi(double elapsedSeconds)
    @Override public void onReload()
    @Override public void dispose()

    public String resolvePrimaryMainMenuScreenName()
    public void showPrimaryMainMenu()
    public void setUseCustomMainMenuScreen(boolean useCustom)
    public ScriptSession getSession()
    public ScreenManager getScreenManager()
    public AudioEngine getAudioEngine()
    public FontManager getFontManager()
    public TextureManager getTextureManager()
    public AnimationEngine getAnimationEngine()
    public TransitionManager getTransitionManager()
    public LipSyncAnalyzer getLipSyncAnalyzer()
    public TextToSpeechService getTtsService()
    public MainMenuScreen getMainMenuScreen()
    public AdvDialogueScreen getAdvScreen()
    public NvlDialogueScreen getNvlScreen()
    public BubbleDialogueScreen getBubbleScreen()
    public ChoiceMenuScreen getChoiceMenuScreen()
    public PreferencesScreen getPreferencesScreen()
    public NotificationToastOverlay getToastOverlay()
}
```

### Erweiterte Wave P2-5 UI-APIs
- `ScreenManager`: `pushSubScreen`, `popSubScreen`, `getBreadcrumbDepth`, `replaceScreen`, `resetFocusForReload`, `setFocusNarrator`, `setSoundCueListener` sowie automatisches Modal-Focus-Save/Restore.
- `ChoiceMenuScreen`: `setNumericHotkeysEnabled`, `handleNumericHotkey`, `setDisabledReason`, `setChoiceBadge`, `bindChoiceHistory`, roter `<25%`-Timeout-Indikator.
- `HistoryLogScreen`: `formatCopyableEntry(HistoryLog.HistoryEntry)`.
- `DragGroup`: `cancelActiveDrag()` bei Rechtsklick/Outside-Drop.
- `TextButton`: `setReduceMotion`, `isReduceMotion`, `getHoverScale`, `updateHoverAnimation`.
- `ThemePalette`: `resolveProjectAccentHex(ProjectDescriptor)`.
- `NotificationToastOverlay`: `StackedToast`, `pushStackedToast`, `getVisibleStackedToasts`.

### P0-Welle 9: `FlexLayoutSolver`, `FlexBox`, `GridLayoutSolver`, `CssGridBox`
```java
public final class FlexLayoutSolver {
    public static final float AUTO = Float.NaN;
    public enum Direction { ROW, ROW_REVERSE, COLUMN, COLUMN_REVERSE }
    public enum Wrap { NOWRAP, WRAP, WRAP_REVERSE }
    public enum Justify { FLEX_START, FLEX_END, CENTER, SPACE_BETWEEN, SPACE_AROUND, SPACE_EVENLY }
    public enum Align { AUTO, FLEX_START, FLEX_END, CENTER, STRETCH }
    public enum AlignContent { FLEX_START, FLEX_END, CENTER, SPACE_BETWEEN, SPACE_AROUND, SPACE_EVENLY, STRETCH }
    public static final class ContainerStyle {
        public ContainerStyle direction(Direction value) / wrap(Wrap value) / justifyContent(Justify value)
        public ContainerStyle alignItems(Align value) / alignContent(AlignContent value)
        public ContainerStyle size(float w, float h) / gap(float row, float column)
    }
    public static final class ItemStyle {
        public ItemStyle flex(float grow, float shrink, float basis) / grow(float) / shrink(float) / basis(float)
        public ItemStyle size(float w, float h) / minSize(float w, float h) / maxSize(float w, float h)
        public ItemStyle contentSize(float w, float h) / margin(float l, float t, float r, float b)
        public ItemStyle alignSelf(Align value) / crossSizeForMain(DoubleUnaryOperator function)
    }
    public record Result(float width, float height, List<Rect2f> items, int lines) {}
    public Result solve(ContainerStyle container, List<ItemStyle> items)
}

public class FlexBox extends UiNode {
    public FlexLayoutSolver.ContainerStyle getStyle()
    public FlexLayoutSolver.ItemStyle itemStyle(UiNode child)
    public FlexLayoutSolver.Result getLastResult()
}

public final class GridLayoutSolver {
    public enum Kind { FIXED, PERCENT, AUTO, FLEX }
    public record Track(Kind minKind, float minValue, Kind maxKind, float maxValue) {
        public static Track px(float px) / fr(float fr) / auto() / minmax(Track min, Track max)
    }
    public record TrackList(List<Track> before, List<Track> autoFill, List<Track> after) {
        public List<Track> expand(float available, float gap)
    }
    public record Area(int rowStart, int colStart, int rowEnd, int colEnd) {}
    public static final class Template {
        public Template columns(String css) / rows(String css) / areas(String... rowStrings)
        public Template autoTracks(String autoCols, String autoRowsCss) / gap(float row, float column)
        public Map<String, Area> namedAreas()
    }
    public static final class Item {
        public Item area(String name) / column(String css) / row(String css)
        public Item content(float w, float h) / heightForWidth(DoubleUnaryOperator function)
    }
    public record Result(float width, float height, float[] columnSizes, float[] rowSizes, List<Rect2f> items) {}
    public Result solve(Template template, float width, float height, List<Item> items)
    public static TrackList parseTrackList(String css)
    public static Track parseSingleTrack(String css)
    public static int[] parsePlacement(String css)
}

public class CssGridBox extends UiNode {
    public GridLayoutSolver.Template getTemplate()
    public GridLayoutSolver.Item placement(UiNode child)
    public GridLayoutSolver.Result getLastResult()
}
```
- `ScreenAstBuilder`: neue Schlüsselwörter `flexbox` (`direction`, `wrap`, `justify`, `align_items`, `align_content`, `gap`/`row_gap`/`column_gap`; Kinder: `flex`, `flex_grow`, `flex_shrink`, `flex_basis`, `align_self`) und `cssgrid` (`columns`, `rows`, `areas "a a | b c"`, `auto_columns`, `auto_rows`, Gaps; Kinder: `grid_area`, `grid_column`, `grid_row`) sowie Kind-Block `transition:` (siehe unten).

### P0-Welle 9: `UiSignalBindings`, `FenwickTree`, `VirtualScrollView`
```java
public final class UiSignalBindings {
    public static SignalBinding bindAlpha(UiNode node, SignalNode signal)
    public static SignalBinding bindVisible(UiNode node, SignalNode signal)
    public static SignalBinding bindEnabled(UiNode node, SignalNode signal)
    public static SignalBinding bindPreferredWidth(UiNode node, SignalNode signal)
    public static SignalBinding bindBarValue(Bar bar, SignalNode signal)
    public static SignalBinding bindText(TextWidget text, SignalNode signal)
}

public final class FenwickTree {
    public FenwickTree(double[] initialValues)
    public int size() / double get(int index) / void set(int index, double value)
    public double prefixSum(int count) / double total() / int indexOf(double offset)
}

public class VirtualScrollView extends UiNode {
    public interface RowAdapter {
        int rowCount(); float rowHeight(int row); UiNode createRowWidget(); void bindRow(UiNode widget, int row);
    }
    public VirtualScrollView(RowAdapter adapter)
    public void notifyDataChanged() / setRowHeight(int row, float height)
    public double getContentHeight() / rowTop(int row) / getMaxScrollY() / getScrollY()
    public void setScrollY(double value) / scrollBy(double delta) / scrollToRow(int row) / setScrollStep(float step)
    public int getFirstVisibleRow() / getLastVisibleRow() / getPoolSize() / getLastRowsVisited()
    public long getBindCount()
    public UiNode widgetForRow(int row)
}
```

### P0-Welle 9: `SpringTransitionEngine`
```java
public final class SpringTransitionEngine {
    public static final double SUBSTEP_SECONDS = 1.0 / 720.0;
    public enum VisualState { NORMAL, HOVER, PRESSED, FOCUSED, DISABLED; static VisualState of(UiNode); static VisualState parse(String) }
    public record SpringParams(double stiffness, double damping, double mass) { public static final SpringParams DEFAULT; }
    public static final class Spring {
        public Spring(SpringParams params, double start)
        public void setTarget(double value) / step(double h) / preview(double remainder)
        public double target() / value() / velocity()
        public boolean isAtRest()
    }
    public static final class TransitionSpec {
        public TransitionSpec(SpringParams params)
        public TransitionSpec set(VisualState state, String property, double value)
        public SpringParams params() / List<String> properties() / double targetFor(VisualState state, String property)
    }
    public void bind(UiNode node, TransitionSpec spec)
    public TransitionSpec specOf(UiNode node)
    public VisualState stateOf(UiNode node)
    public double value(UiNode node, String property)
    public long substeps()
    public void update(double dt)
}
```
- `Screen.getSpringTransitions()` legt die Engine eines Screens lazy an; `Screen.update(dt)` schreibt sie fort. `.vjava`: `transition:` mit `stiffness`/`damping`/`mass` und Unterblöcken `normal:`/`hover:`/`pressed:`/`focused:`/`disabled:` (Properties `alpha`, `scale`, `offset_x`, `offset_y`, frei benannt).

### P0-Welle 9: `PlatformAccessibilityBridge` & `NativeAccessibilityBackends`
```java
public enum AccessibilityRole { WINDOW, GROUP, BUTTON, CHECKBOX, SLIDER, TEXT_FIELD, STATIC_TEXT, PROGRESS, LIST, LIST_ITEM, COMBO_BOX, TAB_LIST, IMAGE }

public record AccessibilityNode(int id, int parentId, AccessibilityRole role, String name, String value,
        boolean focused, boolean enabled, Rect2f bounds, PlatformAccessibilityBridge.Politeness liveRegion,
        List<Integer> childIds) {}

public interface AccessibilityBackend {
    String platform();
    void nodeCreated(AccessibilityNode node);
    void nodeUpdated(AccessibilityNode before, AccessibilityNode after);
    void nodeRemoved(int id);
    void focusChanged(AccessibilityNode node);
    void announce(int sourceId, String text, PlatformAccessibilityBridge.Politeness politeness);
}

public final class PlatformAccessibilityBridge {
    public enum Politeness { POLITE, ASSERTIVE }
    public enum PlatformAction { FOCUS, PRESS, INCREMENT, DECREMENT }
    public PlatformAccessibilityBridge(ScreenManager screenManager, AccessibilityBackend backend)
    public void setInputBus(AccessibilityInputBus bus)
    public void setLiveRegion(UiNode node, Politeness politeness)
    public void announce(String text, Politeness politeness)
    public AccessibilityBackend getBackend()
    public Map<Integer, AccessibilityNode> tree()
    public int idOf(UiNode node) / focusedId()
    public long syncCount()
    public void sync()
    public boolean performAction(int nodeId, PlatformAction action)
}

public final class NativeAccessibilityBackends {
    public record PlatformEvent(String platform, String event, int nodeId, Map<String, String> attributes) {}
    public interface NativeSink { void post(PlatformEvent event); }
    public static final class RecordingSink implements NativeSink {
        public List<PlatformEvent> events() / events(String event)
        public void clear()
    }
    public abstract static class MappedBackend implements AccessibilityBackend {
        public String platformRole(AccessibilityRole role)
        public String attribute(int nodeId, String attribute)
        public int nodeCount()
        public String roleAttribute() / nameAttribute() / valueAttribute()
        public String focusEvent() / valueChangedEvent() / liveRegionEvent() / announcementEvent()
        public abstract String politenessAttribute()
        public abstract String politenessValue(PlatformAccessibilityBridge.Politeness politeness)
    }
    public static final class MacOsBackend extends MappedBackend { public MacOsBackend(NativeSink sink) }
    public static final class WindowsUiaBackend extends MappedBackend { public WindowsUiaBackend(NativeSink sink) }
    public static final class LinuxAtSpiBackend extends MappedBackend { public LinuxAtSpiBackend(NativeSink sink) }
    public static MappedBackend forCurrentOs(NativeSink sink)
}
```

### P0-Welle 9b: Interaktion, Eingabe-Eindeutigkeit, WPT-Port (#2427, #1822)
```java
public final class ScreenManager {
    public void suppressWidgetKeyPress(int key)   // Flanke in diesem Frame nicht an den Widget-Baum, Bindings bleiben
}
```
- `GameRuntimeCoordinator` reicht die Flanke der Aktion `Interact` (Standard `E`, über `KeybindingRemapper`
  umbelegbar) als `MotionInput.interact` an die Bewegungs-Engine weiter → `on_interact`.
- Schiebt die Weiter-Taste (Standard Leertaste, bei Leertaste auch Enter) im Spiel den Dialog vor, nimmt der
  Koordinator dieselbe Flanke aus dem Widget-Dispatch (`suppressWidgetKeyPress`; Screen-Tastenbelegungen wie die des
  ADV-Screens bleiben aktiv); fokussierte Buttons werden dann über Gamepad-`A`/Bus-`CONFIRM` (oder Maus) ausgelöst. Hintergrund: Copilot-`ADVANCE` bei fokussiertem „Q.Save“ hatte
  den Quick-Slot ein zweites Mal überschrieben.
- `FlexLayoutSolver`: `WptFlexboxAlignContentPortTest` portiert 120 `checkLayout`-Erwartungen wörtlich aus WPT
  (`align-content-horiz-001a`, `align-content-vert-001a`, Teil von `align-content-horiz-002`); weiterhin ohne
  `order`, `baseline`, `auto`-Margins und Writing-Modes.
- Bus-Abdeckung: `P0W9bAccessibilityFullCoverageE2eTest` (alle Standard-Menüs inkl. „Beenden“, alle Arena-Szenen
  der E2E-Fixtures, Projektvorlagen und der Demo). Headless haben Sprites die Platzhaltergröße 600×960.

### P0-Welle 23: `DockLayoutEngine`, `DockNode`, `SplitNode`, `TabWellNode` (#1222)
```java
public abstract sealed class DockNode permits SplitNode, TabWellNode {
    public final String id(); abstract int minWidth(int splitterThickness); abstract int minHeight(int t); abstract int depth()
}
public final class SplitNode extends DockNode {
    public enum Orientation { HORIZONTAL, VERTICAL }
    public SplitNode(String id, Orientation orientation, double ratio, DockNode first, DockNode second)
    public Orientation orientation(); double ratio(); void setRatio(double ratio); DockNode first(); DockNode second()
}
public final class TabWellNode extends DockNode {                // MIN_WIDTH = 64, MIN_HEIGHT = 48
    public TabWellNode(String id, List<String> tabs, int activeIndex)
    public List<String> tabs(); int activeIndex(); String activeTab(); void activate(int index)
    public void addTab(String panelId); boolean removeTab(String panelId); void moveTab(String panelId, int index)
}
public final class DockLayoutEngine {                            // DEFAULT_SPLITTER_THICKNESS = 4, FORMAT_VERSION = 1
    public enum DockSide { CENTER, LEFT, RIGHT, TOP, BOTTOM }
    public record PixelRect(int x, int y, int width, int height) { boolean overlaps(PixelRect o); boolean contains(int px, int py); long area() }
    public record Layout(int width, int height, Map<String, PixelRect> wells, Map<String, PixelRect> splitters,
                         Map<String, PixelRect> splits)
    public DockLayoutEngine(DockNode root); DockLayoutEngine(DockNode root, int splitterThickness)
    public DockNode root(); int splitterThickness(); Optional<Layout> lastLayout(); Layout layout(int width, int height)
    public Optional<String> hitTestSplitter(int x, int y); double dragSplitter(String splitId, double deltaPx)
    public Optional<DockNode> find(String id); Optional<TabWellNode> wellOf(String panelId)
    public String dock(String panelId, String targetWellId, DockSide side); boolean removePanel(String panelId)
    public String dock(String panelId, String targetWellId, DockSide side, double ratio)
    public String toJson(); static DockLayoutEngine fromJson(String json)
}
```

### P0-Welle 23: `MultiMonitorWindowManager`, `NativeWindowBackend`, `GlfwNativeWindowBackend`, `SimulatedGlWindowBackend` (#1223)
```java
public interface NativeWindowBackend {                           // GL_NO_ERROR, GL_INVALID_VALUE, GL_INVALID_OPERATION
    record MonitorDescriptor(int index, String name, int x, int y, int width, int height, float contentScaleX,
                             float contentScaleY)
    List<MonitorDescriptor> monitors()
    long createWindow(String title, int x, int y, int width, int height, long shareWith); void destroyWindow(long w)
    void setWindowPosition(long window, int x, int y); int[] framebufferSize(long window)
    void makeContextCurrent(long window); void swapBuffers(long window)
    int createTexture(int width, int height); int createBuffer(float[] data); int createVertexArray(int buffer)
    void viewport(int x, int y, int width, int height); void drawTextured(int vao, int texture, int vertexCount)
    int getError()
}
public final class GlfwNativeWindowBackend implements NativeWindowBackend { public GlfwNativeWindowBackend() }
public final class SimulatedGlWindowBackend implements NativeWindowBackend {
    public SimulatedGlWindowBackend(List<MonitorDescriptor> monitors)
    public int drawCalls(long window); int swapCount(long window); int[] viewportOf(long window); List<Long> openWindows()
}
public final class MultiMonitorWindowManager {
    public enum SharedKind { TEXTURE, VERTEX_BUFFER, FONT_ATLAS }
    public record FrameReport(String panelId, long frameIndex, int framebufferWidth, int framebufferHeight, int glError,
                              int vaosCreated)
    public record PanelWindow(String panelId, long window, int monitorIndex, int x, int y, int width, int height)
    public interface PanelPainter { void paint(PanelFrame frame) }
    public interface PanelFrame { void draw(String vertexBufferKey, String textureKey, int vertexCount);
                                  int framebufferWidth(); int framebufferHeight() }
    public MultiMonitorWindowManager(NativeWindowBackend backend, String title, int width, int height)
    public long primaryWindow()
    public int registerSharedTexture(String key, SharedKind kind, int width, int height)
    public int registerSharedBuffer(String key, float[] data)
    public PanelWindow undock(DockLayoutEngine dock, String panelId, int monitorIndex, int width, int height)
    public PanelWindow moveToMonitor(String panelId, int monitorIndex)
    public FrameReport renderFrame(String panelId, PanelPainter painter)
    public Optional<String> redock(DockLayoutEngine dock, String panelId)
    public List<PanelWindow> undockedWindows(); void dispose()
}
```
- Echtes Multi-Monitor-/GL-Kontext-Sharing ist headless nicht prüfbar; der Akzeptanztest läuft gegen
  `SimulatedGlWindowBackend`. `GlfwNativeWindowBackend` ist noch nicht in `StudioWindowController` verdrahtet
  (dort weiterhin `tools.StudioUndockedWindowManager`).

### P1-Welle 35: `FrameBudgetGraph`, `MultiModeCommandPalette`, `FoldingCodeView`, `ProjectSymbolIndex`, `CodeMinimap`, `DisplayScaleContext`
```java
public final class FrameBudgetGraph extends UiNode {             // HISTORY = 240
    public FrameBudgetGraph setBudgetsMillis(double budget, double strict)
    public void addFrame(long durationNanos, List<Zone> zones); void addFrame(FrameProfiler profiler, long durationNanos)
    public List<FrameSample> frames(); Optional<FrameSample> frozenFrame(); List<String> culpritPath()
}
public final class MultiModeCommandPalette extends UiNode {
    public MultiModeCommandPalette(Navigator navigator, LongSupplier clock)
    public void addEntry(Entry entry); void addSymbols(ProjectSymbolIndex index); void setCurrentFile(Path file)
    public void open(String initialQuery); List<Entry> results(); boolean accept()
}
public record CodeFoldRange(int startLine, int endLine, int statements) { static List<CodeFoldRange> compute(String source) }
public class FoldingCodeView extends UiNode {
    public void setDocument(Path path, String text); void jumpTo(int line, int column); void centerOn(int line)
    public boolean toggleFold(int startLine); void collapseAll(); void expandAll(); int[] visibleLines()
    public void setNavigation(ProjectSymbolIndex symbols, Navigator target, BooleanSupplier controlKeys)
    public boolean goToDefinition(); Map<Path, List<Occurrence>> findReferences()
}
public final class ProjectSymbolIndex {
    public static ProjectSymbolIndex scan(Path root); void putFile(Path file, String text)
    public Optional<Occurrence> definition(Kind kind, String name); List<Occurrence> references(Kind kind, String name)
}
public final class ReferenceListPanel extends UiNode { public void show(Map<Path, List<Occurrence>> references) }
public final class CodeMinimap extends UiNode {
    public CodeMinimap(FoldingCodeView editor); void setMarkers(Collection<Marker> markers); void dispose()
}
public final class DisplayScaleContext {
    public static DisplayScaleContext of(float scale); static DisplayScaleContext fromWindow(long window)
    public Rect2f snap(Rect2f rect); float strokeWidth(float logical)
    public void configure(RenderPipeline2D pipeline); Activation activate()
}
```

### Welle P1-36 (B): API-Auszug (Typ-Tabelle siehe oben)

```java
public static Screen ScreenAstBuilder.build(ScreenDef def, ScriptRuntime rt, Consumer<String> actions, UiThemeTokenSheet themes)
public UiThemeTokenSheet GameRuntimeCoordinator.getThemeSheet()
public static int UiNode.activeModifiers()   // vom ScreenManager vor dem Maus-Dispatch gesetzt
public UiNode UiNode.setThemeStyle(Map<String, String> style)
public final class UiThemeTokenSheet {
    public void defineTheme(String name, String parent, Map<String, String> tokens); void load(Map<String, String> config)
    public boolean activate(String name); void attach(UiNode root); void refresh(); String resolve(String expression)
}
```

### P1-Welle 37 (A): API-Auszug (Typ-Tabelle siehe oben)

```java
public class SplitPaneWidget extends UiNode {
    public SplitPaneWidget(Orientation o, double ratio); SplitPaneWidget setPanes(UiNode a, UiNode b)
    public SplitPaneWidget setMinSizes(float first, float second); Vec2f minimumSize(); Rect2f dividerBounds()
}
public class RichCodeTextArea extends UiNode {
    public void setText(String t); void insert(String t); boolean undo(); boolean redo(); Rect2f imeRect()
    public void setPreedit(String text, int caret); void attachIme(ImeBridge b); void setHighlighter(Function<String, List<Span>> f)
}
public static boolean UiResponsive.apply(UiNode root, float viewportW, float viewportH)
public UiNode UiNode.setResponsiveRules(List<UiResponsive.Rule> rules)   // Rule.media("(orientation: portrait)", Map.of("direction","column"))
public static AsyncImageStreamer AsyncImageStreamer.forGpu(GpuUploadQueue q, int workers, long vramBudget, int maxEdge)
public void ClosedCaptionOverlayScreen.setStyler(SpeakerCaptionStyler s)
public FlexBox QuickMenuScreen.getBarBox()   // war HBox; Hochformat: einspaltig
```

### Dauerhaftes Projekt-HUD (Ziel 3028)

Ein `.vjava`-Screen namens `persistent_hud` wird von `GameRuntimeCoordinator` beim Registrieren direkt eingeblendet; alle anderen eigenen Screens bleiben verborgen, bis eine Aktion sie öffnet.
