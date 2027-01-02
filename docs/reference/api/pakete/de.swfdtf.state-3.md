# `de.swfdtf.state`: PersistentStateTrie bis SaveSlotData.SavedMod

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PersistentStateTrie`

```text
final class PersistentStateTrie
```

Persistenter, unveränderlicher State-Graph als 32-Wege-Hash-Array-Mapped-Trie (HAMT) mit Copy-on-Write und Structural-Sharing (`#2223`). Jeder innere Knoten trägt eine 32-Bit-Bitmap und ein dicht gepacktes Kind-Array (Popcount-Indizierung). Eine Mutation kopiert nur den Pfad von der Wurzel zum geänderten Blatt (≤ 7 Knoten); alle übrigen Knoten werden geteilt. `fork()` ist O(1) und kopiert nichts. Instanzen sind unveränderlich und damit thread-sicher. Schlüssel dürfen nicht `null` sein, Werte schon.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PersistentStateTrie empty()` | Leerer Trie. | – | leerer Trie | – |
| `static PersistentStateTrie of(Map<String, ?> values)` | Baut einen Trie aus einer Map. | `values`: Ausgangswerte | Trie mit allen Einträgen | – |
| `PersistentStateTrie put(String key, Object value)` | Liefert eine neue Version mit gesetztem Wert (Pfad-Kopie, Rest geteilt). | `key`: Schlüssel<br>`value`: Wert (darf `null` sein) | neue Version, oder `this`, falls der Wert bereits identisch gesetzt ist | – |
| `PersistentStateTrie remove(String key)` | Liefert eine neue Version ohne den Schlüssel. | `key`: Schlüssel | neue Version, oder `this`, falls der Schlüssel fehlt | – |
| `Object get(String key)` | Liest einen Wert. | `key`: Schlüssel | Wert oder `null` | – |
| `boolean containsKey(String key)` | Prüft, ob ein Schlüssel vorhanden ist. | `key`: Schlüssel | `true`, falls vorhanden | – |
| `int size()` | Anzahl der Einträge. | – | Eintragszahl | – |
| `PersistentStateTrie fork()` | O(1)-Snapshot-Fork: eine neue Handle-Instanz, die dieselbe Wurzel teilt (keine Tiefenkopie). | – | Fork mit identischer Wurzel | – |
| `boolean sharesRootWith(PersistentStateTrie other)` | Prüft, ob zwei Versionen exakt dieselbe Wurzel teilen. | `other`: andere Version | `true` bei identischer Wurzel | – |
| `void forEach(BiConsumer<String, Object> action)` | Iteriert alle Einträge (Reihenfolge durch die Hash-Struktur bestimmt, aber deterministisch). | `action`: Callback | – | – |
| `int nodeCount()` | Anzahl aller Knoten (innere Knoten und Blätter) dieser Version. | – | Knotenzahl | – |
| `static double sharedNodeRatio(PersistentStateTrie previous, PersistentStateTrie next)` | Anteil der Knoten von `next`, die identisch (per Referenz) aus `previous` übernommen wurden. | `previous`: ältere Version<br>`next`: neuere Version | geteilter Anteil in `[0, 1]` | – |

## `PerSlotNonceGenerator`

```text
final class PerSlotNonceGenerator
```

192-bit XChaCha nonces for repeated saves of one slot (`#2288`): 128 random bits fixed per generator plus a 64-bit counter, so one generator never repeats and two generators collide only if their random parts do.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LENGTH` | `int` | `24` | Nonce length in bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PerSlotNonceGenerator(SecureRandom random)` | Creates a generator. | `random`: entropy source | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] next()` | Next nonce. | – | fresh 24-byte array | – |

## `PnCounterStateValue`

```text
final class PnCounterStateValue
```

Counter for statistics across devices (`#2274`): each device only grows its own increase and decrease totals, and a merge keeps the larger ones. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PnCounterStateValue()` | Creates a counter at zero. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(String device, long delta)` | Changes the counter on one device. | `device`: device id<br>`delta`: positive or negative change | – | – |
| `void merge(PnCounterStateValue other)` | Takes over the state of another replica. | `other`: replica | – | – |
| `long value()` | Current value. | – | sum of increases minus sum of decreases | – |

## `PredictionReconciler`

```text
final class PredictionReconciler<S, I>
```

Client-seitige Vorhersage mit Server-Reconciliation (`#5037`): Der Client simuliert eigene Eingaben sofort (`predict`), puffert sie mit fortlaufender Sequenznummer und spielt nach einer Server-Korrektur (`reconcile`) alle noch unbestätigten Eingaben auf dem autoritativen Zustand neu ab. Der `Simulator` muss deterministisch und derselbe wie auf dem Server sein; die Korrektur ist der mit `distance` gemessene Abstand zwischen dem bisher angezeigten und dem neu berechneten Zustand. Nicht thread-sicher (gehört dem Simulations-Thread).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PredictionReconciler(S initial, PredictionReconciler.Simulator<S, I> simulator, ToDoubleBiFunction<S, S> distance)` | Erzeugt den Reconciler. | `initial`: Anfangszustand<br>`simulator`: deterministischer Simulationsschritt<br>`distance`: Abstandsmaß zwischen zwei Zuständen (z. B. Meter) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int predict(I input)` | Wendet eine Eingabe sofort lokal an und puffert sie bis zur Bestätigung. | `input`: Eingabe | Sequenznummer (ab 1), die zusammen mit der Eingabe an den Server gesendet wird | – |
| `double reconcile(int acknowledgedSequence, S authoritative)` | Verarbeitet einen autoritativen Zustand: Bestätigte Eingaben werden verworfen, die unbestätigten auf dem Serverzustand neu abgespielt. | `acknowledgedSequence`: höchste vom Server verarbeitete Sequenznummer<br>`authoritative`: Serverzustand nach dieser Eingabe | Korrekturdistanz zwischen bisherigem und neuem vorhergesagtem Zustand (0 = keine Abweichung) | – |
| `S state()` | Aktuell angezeigter (vorhergesagter) Zustand. | – | vorhergesagter Zustand | – |
| `int pendingInputs()` | Anzahl der noch unbestätigten Eingaben. | – | Länge des Eingabepuffers | – |
| `double maxCorrection()` | Größte bisher aufgetretene Korrektur. | – | maximale Korrekturdistanz | – |
| `long replayedInputs()` | Gesamtzahl der bei Korrekturen neu abgespielten Eingaben. | – | Anzahl Wiederholungen | – |

## `PredictionReconciler.Simulator`

```text
static interface PredictionReconciler.Simulator<S, I>
```

Ein deterministischer Simulationsschritt (feste Schrittweite).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `S step(S state, I input)` | Berechnet den Folgezustand. | `state`: Zustand vor dem Schritt<br>`input`: Eingabe dieses Schritts | Zustand nach dem Schritt | – |

## `PreferencesState`

```text
final class PreferencesState
```

Tier 4 cross-save user preferences persisted as human-readable JSON in `saves/preferences.json`. Stores audio channel volumes, typewriter and auto-forward timing, skip behavior, display/render mode, language, dialogue presentation mode, and accessibility options.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"preferences.json"` | Standard preferences file name inside the saves directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreferencesState()` | Creates a `PreferencesState` initialized with engine defaults. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PreferencesState load(Path savesDir)` | Loads user preferences from `savesDir/preferences.json`, returning a fresh instance with default values if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`) | loaded and normalized `PreferencesState` | `IOException`: if the file exists but cannot be read or parsed |
| `void save(Path savesDir)` | Saves user preferences atomically (temp write + move) to `savesDir/preferences.json`. | `savesDir`: saves directory path (must not be `null`) | – | `IOException`: if creating directories or writing the file fails |
| `void normalizeDefaults()` | Normalizes out-of-range or missing configuration fields to safe defaults. | – | – | – |
| `void resetToDefaults()` | Resets all user preferences back to clean engine factory defaults (`#0552`). | – | – | – |
| `void resetToDefaults(Path savesDir)` | Resets all user preferences to defaults and atomically persists them to `savesDir`. | `savesDir`: saves directory where `preferences.json` is written | – | `IOException`: if writing the reset file fails |
| `float getMasterVolume()` | Returns the master volume. | – | master volume in `[0, 1]` | – |
| `void setMasterVolume(float masterVolume)` | Sets the master volume. | `masterVolume`: master volume in `[0, 1]` | – | – |
| `float getMusicVolume()` | Returns the music volume. | – | music volume in `[0, 1]` | – |
| `void setMusicVolume(float musicVolume)` | Sets the music volume. | `musicVolume`: music volume in `[0, 1]` | – | – |
| `float getSoundVolume()` | Returns the sound effect volume. | – | sound effect volume in `[0, 1]` | – |
| `void setSoundVolume(float soundVolume)` | Sets the sound effect volume. | `soundVolume`: sound effect volume in `[0, 1]` | – | – |
| `float getVoiceVolume()` | Returns the voice volume. | – | voice volume in `[0, 1]` | – |
| `void setVoiceVolume(float voiceVolume)` | Sets the voice volume. | `voiceVolume`: voice volume in `[0, 1]` | – | – |
| `float getAmbientVolume()` | Returns the ambient audio volume. | – | ambient audio volume in `[0, 1]` | – |
| `void setAmbientVolume(float ambientVolume)` | Sets the ambient audio volume. | `ambientVolume`: ambient audio volume in `[0, 1]` | – | – |
| `float getTextSpeedCps()` | Returns the typewriter text speed. | – | typewriter speed in characters per second (`0` for instant) | – |
| `void setTextSpeedCps(float textSpeedCps)` | Sets the typewriter text speed. | `textSpeedCps`: typewriter speed in characters per second | – | – |
| `float getAutoForwardDelaySeconds()` | Returns the auto-forward delay in seconds. | – | auto-forward delay in seconds | – |
| `void setAutoForwardDelaySeconds(float autoForwardDelaySeconds)` | Sets the auto-forward delay in seconds. | `autoForwardDelaySeconds`: auto-forward delay in seconds | – | – |
| `boolean isSkipUnread()` | Returns whether unread lines may be skipped. | – | whether unread lines may be skipped | – |
| `void setSkipUnread(boolean skipUnread)` | Sets whether unread lines may be skipped. | `skipUnread`: whether unread lines may be skipped | – | – |
| `boolean isSkipAfterChoices()` | Returns whether skip continues after menu choices. | – | whether skip continues automatically after player menu choices | – |
| `void setSkipAfterChoices(boolean skipAfterChoices)` | Sets whether skip continues after menu choices. | `skipAfterChoices`: whether skip continues after choices | – | – |
| `boolean isFullscreen()` | Returns whether fullscreen display is enabled. | – | whether fullscreen display is enabled | – |
| `void setFullscreen(boolean fullscreen)` | Sets whether fullscreen display is enabled. | `fullscreen`: fullscreen display flag | – | – |
| `String getRenderMode()` | Returns the render backend mode. | – | render backend mode (`"2D"` or `"3D"`) | – |
| `void setRenderMode(String renderMode)` | Sets the render backend mode. | `renderMode`: render backend mode (`"2D"` or `"3D"`) | – | – |
| `String getLanguage()` | Returns the active translation language identifier. | – | active translation language identifier | – |
| `void setLanguage(String language)` | Sets the active translation language identifier. | `language`: translation language identifier | – | – |
| `String getDialogueMode()` | Returns the preferred dialogue presentation mode. | – | preferred dialogue presentation mode (`"ADV"`, `"NVL"`, `"BUBBLE"`) | – |
| `void setDialogueMode(String dialogueMode)` | Sets the preferred dialogue presentation mode. | `dialogueMode`: preferred dialogue presentation mode | – | – |
| `boolean isSelfVoicing()` | Returns whether self-voicing TTS mode is enabled. | – | whether TTS / self-voicing accessibility mode is enabled | – |
| `void setSelfVoicing(boolean selfVoicing)` | Sets whether self-voicing TTS mode is enabled. | `selfVoicing`: self-voicing accessibility flag | – | – |
| `String getColorVision()` | Farbfehlsichtigkeit für die Korrektur (`#1834`). | – | `none`, `protanopia`, `deuteranopia` oder `tritanopia` | – |
| `void setColorVision(String value)` | Setzt die Farbfehlsichtigkeit; Unbekanntes wird zu `none`. | `value`: Wert | – | – |
| `boolean isHighContrastDyslexiaFont()` | Returns whether high-contrast and dyslexia-friendly font mode is enabled. | – | whether high-contrast &amp; dyslexia-friendly font mode is enabled | – |
| `void setHighContrastDyslexiaFont(boolean highContrastDyslexiaFont)` | Sets whether high-contrast and dyslexia-friendly font mode is enabled. | `highContrastDyslexiaFont`: dyslexia/high-contrast accessibility flag | – | – |
| `float getUiTextScale()` | Returns the UI accessibility text scale multiplier. | – | UI accessibility text scale multiplier | – |
| `void setUiTextScale(float uiTextScale)` | Sets the UI accessibility text scale multiplier. | `uiTextScale`: UI accessibility text scale multiplier (`> 0`) | – | – |
| `float getGamepadDeadzone()` | Returns the configured analog gamepad deadzone threshold. | – | deadzone threshold in `[0.0, 0.95]` | – |
| `void setGamepadDeadzone(float gamepadDeadzone)` | Sets the analog gamepad deadzone threshold. | `gamepadDeadzone`: deadzone threshold in `[0.0, 0.95]` | – | – |
| `String getActionBar()` | Aktionsleiste (`#2489`). | – | `off`, `pill` oder `one_hand` | – |
| `void setActionBar(String value)` | Wählt die Aktionsleiste; Unbekanntes schaltet sie ab. | `value`: `off`, `pill` oder `one_hand` | – | – |
| `float getAxialDeadzone()` | Innere Totzone je Stick-Achse (`#2458`); derselbe Wert wie `getGamepadDeadzone()`. | – | Schwelle | – |
| `void setAxialDeadzone(float value)` | Setzt die innere Totzone je Stick-Achse. | `value`: Schwelle in `[0.0, 0.95]` | – | – |
| `float getStickOuterThreshold()` | Ausschlag, ab dem ein Stick als voll ausgelenkt gilt (`#2458`). | – | `[0.7, 1.0]` | – |
| `void setStickOuterThreshold(float value)` | Setzt den äußeren Anschlag der Sticks. | `value`: Ausschlag, wird auf `[0.7, 1.0]` begrenzt | – | – |
| `float getTextboxOpacity()` | Returns dialogue textbox background opacity in `[0.0, 1.0]`. | – | textbox opacity | – |
| `void setTextboxOpacity(float textboxOpacity)` | Sets dialogue textbox background opacity in `[0.0, 1.0]`. | `textboxOpacity`: opacity in `[0.0, 1.0]` | – | – |
| `int getDoubleClickMs()` | Liefert: Doppelklick-Fenster in ms (150 bis 800, 0 = Standard, #1996). | – | Wert | – |
| `void setDoubleClickMs(int value)` | Setzt: Doppelklick-Fenster in ms (150 bis 800, 0 = Standard, #1996). | `value`: Wert | – | – |
| `int getKeyRepeatDelayMs()` | Liefert: Verzögerung der Tastenwiederholung in ms (0 = System, #1996). | – | Wert | – |
| `void setKeyRepeatDelayMs(int value)` | Setzt: Verzögerung der Tastenwiederholung in ms (0 = System, #1996). | `value`: Wert | – | – |
| `int getKeyRepeatRate()` | Liefert: Tastenwiederholungen je Sekunde (0 = System, #1996). | – | Wert | – |
| `void setKeyRepeatRate(int value)` | Setzt: Tastenwiederholungen je Sekunde (0 = System, #1996). | `value`: Wert | – | – |
| `int getLongPressMs()` | Liefert: Long-Press-Dauer in ms (0 = Standard, #1996). | – | Wert | – |
| `void setLongPressMs(int value)` | Setzt: Long-Press-Dauer in ms (0 = Standard, #1996). | `value`: Wert | – | – |
| `boolean isStaticStatusVignette()` | Liefert: Status-Randfärbung steht still statt zu pulsieren (#1995). | – | Wert | – |
| `void setStaticStatusVignette(boolean value)` | Setzt: Status-Randfärbung steht still statt zu pulsieren (#1995). | `value`: Wert | – | – |
| `boolean isPauseOnFocusLoss()` | Liefert: Spiel hält bei Fokusverlust an (#2000). | – | Wert | – |
| `void setPauseOnFocusLoss(boolean value)` | Setzt: Spiel hält bei Fokusverlust an (#2000). | `value`: Wert | – | – |
| `boolean isResumeOnClick()` | Liefert: nach Fokusverlust erst auf Klick fortsetzen (#2000). | – | Wert | – |
| `void setResumeOnClick(boolean value)` | Setzt: nach Fokusverlust erst auf Klick fortsetzen (#2000). | `value`: Wert | – | – |
| `boolean isReduceMotion()` | Returns whether reduced-motion accessibility mode is enabled. | – | `true` when reduced motion is active | – |
| `void setReduceMotion(boolean reduceMotion)` | Sets reduced-motion accessibility mode. | `reduceMotion`: `true` to suppress flashes/shakes and snap UI hovers | – | – |
| `int getSafezoneMarginPx()` | Returns edge HUD safezone margin in pixels `[0..64]`. | – | safezone margin in pixels | – |
| `void setSafezoneMarginPx(int safezoneMarginPx)` | Sets edge HUD safezone margin in pixels clamped to `[0..64]`. | `safezoneMarginPx`: safezone margin in pixels | – | – |
| `String getAccessibilityCursorStyle()` | Returns accessibility cursor style (`DEFAULT`, `LARGE_YELLOW`, `INVERTED`). | – | cursor style identifier | – |
| `void setAccessibilityCursorStyle(String accessibilityCursorStyle)` | Sets accessibility cursor style (`DEFAULT`, `LARGE_YELLOW`, `INVERTED`). | `accessibilityCursorStyle`: cursor style identifier | – | – |
| `String getTextBackdropMode()` | Returns dialogue text backdrop mode (`BOX`, `DARK_STRIP`, `NONE`). | – | text backdrop mode | – |
| `void setTextBackdropMode(String textBackdropMode)` | Sets dialogue text backdrop mode (`BOX`, `DARK_STRIP`, `NONE`). | `textBackdropMode`: backdrop mode name | – | – |
| `boolean isSafeLetterboxUltrawide()` | Returns whether ultrawide safe-letterbox expansion is enabled. | – | `true` when 21:9 expansion is permitted | – |
| `void setSafeLetterboxUltrawide(boolean safeLetterboxUltrawide)` | Sets ultrawide safe-letterbox expansion toggle. | `safeLetterboxUltrawide`: expansion flag | – | – |
| `boolean isChoiceNumberHotkeysEnabled()` | Returns whether 1..9 numeric hotkeys are enabled in choice menus. | – | `true` when numeric choice hotkeys are enabled | – |
| `void setChoiceNumberHotkeysEnabled(boolean choiceNumberHotkeysEnabled)` | Sets whether 1..9 numeric hotkeys are enabled in choice menus. | `choiceNumberHotkeysEnabled`: numeric hotkeys toggle | – | – |
| `static float toPerceptualGain(float linear)` | Converts a normalized linear volume slider value `[0, 1]` to a perceptual gain curve (`v^2`) for smooth low-volume control (`#0442`). | `linear`: linear slider value in `[0, 1]` | perceptual gain multiplier in `[0, 1]` | – |
| `float getUiVolume()` | Returns UI sound effect volume in `[0, 1]`. | – | UI SFX volume | – |
| `void setUiVolume(float uiVolume)` | Sets UI sound effect volume in `[0, 1]`. | `uiVolume`: UI SFX volume | – | – |
| `boolean isMuteOnFocusLoss()` | Returns whether audio mutes smoothly when the window loses focus. | – | `true` if focus-loss mute is enabled | – |
| `void setMuteOnFocusLoss(boolean muteOnFocusLoss)` | Enables or disables smooth muting when the window loses focus. | `muteOnFocusLoss`: focus-loss mute flag | – | – |
| `boolean isStopVoiceOnAdvance()` | Returns whether active voice clips stop when advancing dialogue. | – | `true` to interrupt active voice on advance | – |
| `void setStopVoiceOnAdvance(boolean stopVoiceOnAdvance)` | Configures whether active voice clips stop when advancing dialogue. | `stopVoiceOnAdvance`: interrupt flag | – | – |
| `boolean isMonoAudio()` | Returns whether stereo audio is folded down to mono for accessibility. | – | `true` when mono downmix is active | – |
| `void setMonoAudio(boolean monoAudio)` | Enables or disables accessibility mono audio downmix. | `monoAudio`: mono downmix flag | – | – |
| `boolean isAccessibilityAudioCues()` | Returns whether accessibility screen-reader navigation sound cues are enabled. | – | `true` when accessibility audio cues are enabled | – |
| `void setAccessibilityAudioCues(boolean accessibilityAudioCues)` | Enables or disables accessibility screen-reader navigation sound cues. | `accessibilityAudioCues`: accessibility audio cue flag | – | – |
| `boolean isAutosaveOnQuit()` | Returns whether automatic saving on quit / close is enabled (`#0526`). | – | `true` if autosave-on-quit is enabled | – |
| `void setAutosaveOnQuit(boolean autosaveOnQuit)` | Enables or disables automatic saving on normal game exit. | `autosaveOnQuit`: autosave-on-quit toggle | – | – |
| `double getAutoReadVoiceWaitSeconds()` | Returns extra auto-read wait time in seconds after a voice clip finishes (`#0553`). | – | post-voice wait seconds in `[0, 10]` | – |
| `void setAutoReadVoiceWaitSeconds(double autoReadVoiceWaitSeconds)` | Sets extra auto-read wait time in seconds after a voice clip finishes. | `autoReadVoiceWaitSeconds`: wait duration clamped to `[0, 10]` | – | – |
| `String getSaveSlotSortMode()` | Returns save-slot sorting mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`) (`#0580`). | – | save-slot sort mode | – |
| `void setSaveSlotSortMode(String saveSlotSortMode)` | Sets save-slot sorting mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`). | `saveSlotSortMode`: sort mode identifier | – | – |
| `boolean isInvertCameraY()` | Returns whether camera Y axis is inverted for 3D / pan controls (`#0622`). | – | `true` if Y axis is inverted | – |
| `void setInvertCameraY(boolean invertCameraY)` | Sets whether camera Y axis is inverted for 3D / pan controls. | `invertCameraY`: invert Y flag | – | – |
| `float getCameraSensitivity()` | Returns camera mouse/stick sensitivity multiplier in `[0.2, 3.0]` (`#0623`). | – | sensitivity multiplier | – |
| `void setCameraSensitivity(float cameraSensitivity)` | Sets camera mouse/stick sensitivity multiplier clamped to `[0.2, 3.0]`. | `cameraSensitivity`: sensitivity multiplier | – | – |
| `boolean isScrollWheelRollbackEnabled()` | Returns whether scroll-wheel up triggers rollback (`#0602`). | – | `true` when mouse wheel rollback is enabled | – |
| `void setScrollWheelRollbackEnabled(boolean scrollWheelRollbackEnabled)` | Enables or disables scroll-wheel rollback/roll-forward. | `scrollWheelRollbackEnabled`: toggle flag | – | – |
| `String getRightClickBehavior()` | Returns right-click behavior (`"MENU"` or `"ROLLBACK"`) (`#0638`). | – | right-click mode | – |
| `void setRightClickBehavior(String rightClickBehavior)` | Sets right-click behavior (`"MENU"` or `"ROLLBACK"`). | `rightClickBehavior`: mode string | – | – |
| `boolean isTouchControlsEnabled()` | Returns whether optional on-screen touch controls overlay is enabled (`#0607`). | – | `true` if enabled | – |
| `void setTouchControlsEnabled(boolean touchControlsEnabled)` | Enables or disables optional on-screen touch controls overlay. | `touchControlsEnabled`: touch controls flag | – | – |
| `boolean isSimplifyHoldInputs()` | Returns whether mash inputs are replaced with accessibility hold actions (`#0609`). | – | `true` if simplified hold mode is enabled | – |
| `void setSimplifyHoldInputs(boolean simplifyHoldInputs)` | Enables or disables simplified accessibility hold mode for timed mash prompts. | `simplifyHoldInputs`: hold accessibility flag | – | – |
| `boolean isToggleSkipSprintMode()` | Returns whether skip/sprint uses toggle mode instead of holding keys (`#0627`). | – | `true` for toggle mode | – |
| `void setToggleSkipSprintMode(boolean toggleSkipSprintMode)` | Sets toggle vs hold mode for skip and sprint inputs. | `toggleSkipSprintMode`: toggle flag | – | – |
| `boolean isHideCursorOnGamepad()` | Returns whether the cursor hides automatically when using gamepad navigation (`#0614`). | – | `true` to hide cursor on gamepad inactivity | – |
| `void setHideCursorOnGamepad(boolean hideCursorOnGamepad)` | Enables or disables cursor hiding after mouse inactivity on gamepad input. | `hideCursorOnGamepad`: hide flag | – | – |
| `int getMinClickIntervalMs()` | Returns mouse switch debounce interval in milliseconds `[0, 80]` (`#0628`). | – | minimum interval between clicks in milliseconds | – |
| `void setMinClickIntervalMs(int minClickIntervalMs)` | Sets mouse switch debounce interval clamped to `[0, 80]` ms. | `minClickIntervalMs`: minimum click interval ms | – | – |
| `boolean isDisableBackspaceTrigger()` | Returns whether Backspace rollback trigger is disabled to prevent accidental triggers (`#0676`). | – | `true` if Backspace trigger is disabled | – |
| `void setDisableBackspaceTrigger(boolean disableBackspaceTrigger)` | Enables or disables disabling Backspace rollback trigger. | `disableBackspaceTrigger`: disable flag | – | – |
| `float getLineSpacing()` | Returns typography line-height multiplier in `[1.0, 2.2]` (`#0693`). | – | line spacing factor | – |
| `void setLineSpacing(float lineSpacing)` | Sets typography line-height multiplier clamped to `[1.0, 2.2]`. | `lineSpacing`: line spacing factor | – | – |
| `float getLetterSpacing()` | Returns extra per-character horizontal tracking in pixels `[0.0, 8.0]` (`#0693`). | – | letter spacing in px | – |
| `void setLetterSpacing(float letterSpacing)` | Sets extra per-character horizontal tracking clamped to `[0.0, 8.0]` pixels. | `letterSpacing`: letter spacing in px | – | – |
| `boolean isTextCharFadeInEnabled()` | Returns whether smooth 80 ms per-character typewriter fade-in is enabled (`#0744`). | – | `true` if character fade-in is enabled | – |
| `void setTextCharFadeInEnabled(boolean textCharFadeInEnabled)` | Enables or disables smooth per-character typewriter fade-in. | `textCharFadeInEnabled`: fade-in toggle | – | – |
| `boolean isSharedReadLinesAcrossLanguages()` | Returns whether seen dialogue line history is shared across language switches (`#0760`). | – | `true` when shared via stable `lineId` | – |
| `void setSharedReadLinesAcrossLanguages(boolean sharedReadLinesAcrossLanguages)` | Sets whether seen dialogue history is shared across languages or separated per language. | `sharedReadLinesAcrossLanguages`: share toggle | – | – |
| `float getDisplayGamma()` | Returns calibrated display gamma in `[0.5, 2.2]` (`#1007`). | – | calibrated display gamma | – |
| `void setDisplayGamma(float displayGamma)` | Sets calibrated display gamma clamped to `[0.5, 2.2]` (`#1007`). | `displayGamma`: display gamma value | – | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `boolean isChoiceStatHints()` | Stat-Hinweise an Entscheidungen (#1900). | – | `true`, wenn aktiv | – |
| `void setChoiceStatHints(boolean choiceStatHints)` | Schaltet: Stat-Hinweise an Entscheidungen (#1900). | `choiceStatHints`: aktiv | – | – |
| `double getSwitchScanSeconds()` | Taktintervall der Ein-Tasten-Bedienung (`#1881`). | – | Sekunden; `0` = ausgeschaltet | – |
| `void setSwitchScanSeconds(double seconds)` | Schaltet die Ein-Tasten-Bedienung (`#1881`). | `seconds`: Taktintervall, höchstens `10`; `0` oder ungültig schaltet aus | – | – |
| `boolean isFlashProtection()` | Blitzschutz (`#1882`): dämpft schnelle Helligkeitswechsel in Bühne und Oberfläche. | – | `true`, wenn aktiv (Voreinstellung) | – |
| `void setFlashProtection(boolean flashProtection)` | Schaltet den Blitzschutz (`#1882`). | `flashProtection`: aktiv | – | – |
| `float getUiScale()` | UI-Skalierung des Layouts (`#1960`). | – | Faktor von 0,75 bis 1,75 | – |
| `void setUiScale(float uiScale)` | Setzt die UI-Skalierung (`#1960`). | `uiScale`: Faktor, wird auf 0,75 bis 1,75 geklemmt | – | – |
| `double getDwellClickSeconds()` | Verweildauer des Verweil-Klicks (`#1954`). | – | Sekunden, `0` bedeutet aus | – |
| `void setDwellClickSeconds(double seconds)` | Setzt die Verweildauer (`#1954`). | `seconds`: Sekunden von 0,3 bis 2,0; `0` schaltet ab | – | – |
| `boolean isWireframeSkin()` | Kontur-Skin ohne Texturen (`#1956`). | – | `true`, wenn aktiv | – |
| `void setWireframeSkin(boolean wireframeSkin)` | Schaltet den Kontur-Skin (`#1956`). | `wireframeSkin`: aktiv | – | – |
| `String getDeviceProfile()` | Gerätevoreinstellung für Ränder und Skalierung (`#1958`). | – | Profilname, `auto` erkennt nach Auflösung | – |
| `void setDeviceProfile(String deviceProfile)` | Wählt die Gerätevoreinstellung (`#1958`). | `deviceProfile`: Profilname | – | – |
| `boolean isMotionStageShake()` | Bühnen-Erschütterung (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionStageShake(boolean motionStageShake)` | Schaltet: Bühnen-Erschütterung (#1911). | `motionStageShake`: aktiv | – | – |
| `boolean isMotionUiParallax()` | UI-Parallaxe (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionUiParallax(boolean motionUiParallax)` | Schaltet: UI-Parallaxe (#1911). | `motionUiParallax`: aktiv | – | – |
| `boolean isMotionAutoScroll()` | Auto-Scrollen (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionAutoScroll(boolean motionAutoScroll)` | Schaltet: Auto-Scrollen (#1911). | `motionAutoScroll`: aktiv | – | – |
| `boolean isMotionSpringOvershoot()` | Feder-Überschwingen (#1911). | – | `true`, wenn aktiv | – |
| `void setMotionSpringOvershoot(boolean motionSpringOvershoot)` | Schaltet: Feder-Überschwingen (#1911). | `motionSpringOvershoot`: aktiv | – | – |
| `String getCaptionPreset()` | Untertitel-Vorgabe (`#1987`). | – | Name aus `CaptionStylePresetsBar.Preset`; leer ohne Wahl | – |
| `void setCaptionPreset(String value)` | Setzt die Untertitel-Vorgabe. | `value`: Name oder leer | – | – |
| `float getCaptionScale()` | Untertitelgröße (`#2753`). | – | Faktor | – |
| `void setCaptionScale(float value)` | Setzt die Untertitelgröße. | `value`: Faktor von 0,75 bis 2 | – | – |
| `float getCaptionOpacity()` | Deckkraft der Untertitel-Box (`#2753`). | – | 0 bis 1; negativ folgt der Vorgabe | – |
| `void setCaptionOpacity(float value)` | Setzt die Deckkraft der Untertitel-Box. | `value`: 0 bis 1; negativ folgt der Vorgabe | – | – |
| `boolean isCaptionSpeakerPrefix()` | Sprechername vor dem Untertitel (`#2753`). | – | an oder aus | – |
| `void setCaptionSpeakerPrefix(boolean value)` | Schaltet den Sprechernamen vor Untertiteln. | `value`: an oder aus | – | – |
| `boolean isVerticalReading()` | Lesemodus Tategaki statt Yokogaki (`#2750`). | – | Vorgabe des Spielers | – |
| `void setVerticalReading(boolean value)` | Wählt Tategaki oder Yokogaki. | `value`: senkrecht | – | – |
| `boolean isVerticalTextActive()` | Ob jetzt senkrecht gesetzt wird: gewählt und Japanisch oder Chinesisch aktiv. | – | senkrecht | – |
| `static boolean supportsVerticalText(String language)` | Ob die Sprache senkrecht geschrieben werden kann. | `language`: Sprachname oder Kürzel | Japanisch oder Chinesisch | – |
| `boolean isVoiceSubtitles()` | Ob vertonte Zeilen auch als Text erscheinen (`#2691`). | – | Vorgabe des Spielers | – |
| `void setVoiceSubtitles(boolean value)` | Schaltet den Text vertonter Zeilen. | `value`: anzeigen | – | – |
| `boolean isClickRipples()` | Ringe um Mausklicks (`#1979`). | – | an oder aus | – |
| `void setClickRipples(boolean value)` | Schaltet die Klick-Ringe. | `value`: an oder aus | – | – |
| `boolean isBionicReading()` | Lesehilfe: Wortanfänge fett (`#2773`). | – | `true`, wenn eingeschaltet | – |
| `void setBionicReading(boolean value)` | Schaltet die Lesehilfe. | `value`: `true` für fette Wortanfänge | – | – |
| `boolean isStreamerMode()` | Maskiert Pfade und Namen für Aufnahmen (`#1966`). | – | ob der Streamer-Modus läuft | – |
| `void setStreamerMode(boolean value)` | Schaltet den Streamer-Modus. | `value`: an oder aus | – | – |
| `boolean isUiRumble()` | Barrierefreiheit: Rumble-Impulse der Oberfläche (`#1975`). | – | ob sie erlaubt sind | – |
| `void setUiRumble(boolean value)` | Erlaubt oder sperrt Rumble-Impulse der Oberfläche. | `value`: an oder aus | – | – |
| `Map<String, String> getHudLayout()` | Vom Spieler angeordnete HUD-Elemente (`#1967`): Kennung auf `"ankerX,ankerY,größe,sichtbar"`. | – | Kopie | – |
| `void setHudLayout(Map<String, String> value)` | Ersetzt die HUD-Anordnung. | `value`: Einträge | – | – |
| `String getSecondSubtitleLanguage()` | Language of the second subtitle line (`#2080`). | – | language name, `original` for the script text, or empty when off | – |
| `void setSecondSubtitleLanguage(String value)` | Sets the language of the second subtitle line. | `value`: language name, `original`, or empty to switch it off | – | – |
| `float getSecondSubtitleSize()` | Font size of the second line. | – | size in logical pixels, `14..48` | – |
| `void setSecondSubtitleSize(float value)` | Sets the font size of the second line. | `value`: size in logical pixels | – | – |
| `String getSecondSubtitleColor()` | Color of the second line. | – | `#rrggbb` | – |
| `void setSecondSubtitleColor(String value)` | Sets the color of the second line. | `value`: `#rrggbb` | – | – |
| `boolean isSecondSubtitleAbove()` | Position of the second line. | – | `true` above the primary line, otherwise below | – |
| `void setSecondSubtitleAbove(boolean value)` | Sets the position of the second line. | `value`: `true` above the primary line | – | – |
| `int getAvOffsetMillis()` | Audio/video offset from the calibration assistant (`#2109`). | – | milliseconds in `[-300, 300]`; positive means the audio is heard late | – |
| `void setAvOffsetMillis(int millis)` | Stores the audio/video offset. | `millis`: milliseconds, clamped to `[-300, 300]` | – | – |
| `boolean isAudioDescription()` | Whether the audio description track plays (`#2199`). | – | `true` when switched on | – |
| `void setAudioDescription(boolean value)` | Switches the audio description track. | `value`: `true` to play it | – | – |
| `boolean isAccessibilitySdhCaptions()` | Returns whether sound and music cues are captioned for deaf and hard-of-hearing players (`#2692`). | – | `true` when switched on | – |
| `void setAccessibilitySdhCaptions(boolean value)` | Switches the SDH cues. | `value`: `true` to caption them as `[cue]` | – | – |

## `PrimitiveTypedArrayCodec`

```text
final class PrimitiveTypedArrayCodec
```

Writes primitive arrays directly into bytes, without boxing a single element (`#2255`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(int[] values)` | Encodes an `int[]`. | `values`: array | big-endian bytes | – |
| `static byte[] encode(double[] values)` | Encodes a `double[]`. | `values`: array | big-endian bytes | – |
| `static int[] decodeInts(byte[] data)` | Decodes an `int[]`. | `data`: encoded bytes | array | – |
| `static double[] decodeDoubles(byte[] data)` | Decodes a `double[]`. | `data`: encoded bytes | array | – |

## `PrngStreamIsolator`

```text
final class PrngStreamIsolator
```

Separate deterministic random streams per subsystem (`#2293`): drawing more particles never moves the story stream. Each stream is seeded from the run seed and its name only. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrngStreamIsolator(long seed)` | Creates the isolator. | `seed`: seed of the run | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Xoroshiro128PlusPlus stream(String name)` | Stream of a subsystem. | `name`: for example `story` or `particles` | the same generator on every call | – |

## `QuestCondition`

```text
sealed interface QuestCondition
```

Kombinierte Ziel-Bedingung einer `QuestDefinition.Transition` (`#4041`): `Done` (ein Ziel abgeschlossen), `AllOf` (UND), `AnyOf` (ODER) und `AtLeastN` (mindestens `n` Terme).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | Wertet die Bedingung aus. | `done`: liefert, ob ein Ziel abgeschlossen ist | `true`, wenn erfüllt | – |
| `void collectObjectives(Set<String> out)` | Sammelt alle referenzierten Ziel-IDs. | `out`: Zielmenge | – | – |
| `static QuestCondition done(String objectiveId)` | Kurzform für `Done`. | `objectiveId`: Ziel | Bedingung | – |
| `static QuestCondition allOf(String... objectiveIds)` | Kurzform für `AllOf` über abgeschlossene Ziele. | `objectiveIds`: Ziele | Bedingung | – |
| `static QuestCondition anyOf(String... objectiveIds)` | Kurzform für `AnyOf` über abgeschlossene Ziele. | `objectiveIds`: Ziele | Bedingung | – |
| `static QuestCondition atLeast(int n, String... objectiveIds)` | Kurzform für `AtLeastN` über abgeschlossene Ziele. | `n`: Mindestanzahl<br>`objectiveIds`: Ziele | Bedingung | – |

## `QuestCondition.AllOf`

```text
static final record QuestCondition.AllOf implements QuestCondition
```

Alle Terme erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AllOf(List<QuestCondition> terms)` | Kopiert die Terme. | `terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.AnyOf`

```text
static final record QuestCondition.AnyOf implements QuestCondition
```

Mindestens ein Term erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnyOf(List<QuestCondition> terms)` | Kopiert die Terme. | `terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.AtLeastN`

```text
static final record QuestCondition.AtLeastN implements QuestCondition
```

Mindestens `n` Terme erfüllt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `n` | `int` | Mindestanzahl (`0..terms.size()`) |
| `terms` | `List<QuestCondition>` | Terme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtLeastN(int n, List<QuestCondition> terms)` | Prüft und kopiert die Komponenten. | `n`<br>`terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int n()` | – | – | – | – |
| `List<QuestCondition> terms()` | – | – | – | – |

## `QuestCondition.Done`

```text
static final record QuestCondition.Done implements QuestCondition
```

Ein einzelnes Ziel ist abgeschlossen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Done(String objectiveId)` | Prüft die Komponenten. | `objectiveId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(Predicate<String> done)` | – | `done` | – | – |
| `void collectObjectives(Set<String> out)` | – | `out` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |

## `QuestDefinition`

```text
final class QuestDefinition
```

Unveränderliche Definition einer phasenbasierten Quest (`#4041`, `#4042`): Phasen bilden einen zyklenfreien Graphen, verbunden über `Transition`s mit kombinierten `QuestCondition`s (`AllOf`/`AnyOf`/`AtLeastN`); `FailTransition`s schalten beim Scheitern eines Ziels alternative Folge-Quests frei. Ziele sind `ObjectiveKind#REQUIRED` oder nicht-blockierend `ObjectiveKind#OPTIONAL` (mit eigener Bonus-Belohnung) und können verborgen sein. Laufzeit: `QuestJournal`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.Builder builder(String questId)` | Erzeugt einen Builder. | `questId`: Quest-ID | Builder | – |
| `String id()` | Liefert die Quest-ID. | – | ID | – |
| `String startPhase()` | Liefert die Startphase. | – | Phasen-ID | – |
| `List<String> phaseIds()` | Liefert alle Phasen-IDs in Deklarationsreihenfolge (die erste ist die Startphase). | – | Phasen-IDs | – |
| `QuestDefinition.Phase phase(String phaseId)` | Liefert eine Phase. | `phaseId`: Phasen-ID | Phase | – |
| `QuestDefinition.Objective objective(String objectiveId)` | Liefert ein Ziel. | `objectiveId`: Ziel-ID | Ziel | – |
| `List<QuestDefinition.FailTransition> failTransitions()` | Liefert die Fehlschlag-Kanten. | – | Kanten | – |
| `List<String> unlockOnSuccess()` | Liefert die bei Erfolg freigeschalteten Folge-Quests. | – | Quest-IDs | – |
| `String reward()` | Liefert die Haupt-Belohnung. | – | Belohnung oder `null` | – |
| `List<QuestDefinition.Transition> transitions(String phaseId)` | Liefert die effektiven Übergänge einer Phase (leer definiert = alle Pflichtziele schließen die Quest ab). | `phaseId`: Phase | Übergänge | – |

## `QuestDefinition.Builder`

```text
static final class QuestDefinition.Builder
```

Builder mit Validierung beim `build()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestDefinition.Builder objective(QuestDefinition.Objective objective)` | Fügt ein Ziel hinzu. | `objective`: Ziel | dieser Builder | – |
| `QuestDefinition.Builder phase(QuestDefinition.Phase phase)` | Fügt eine Phase hinzu (die erste ist die Startphase). | `phase`: Phase | dieser Builder | – |
| `QuestDefinition.Builder onFail(String objectiveId, String... unlockQuests)` | Fügt eine Fehlschlag-Kante hinzu. | `objectiveId`: Ziel<br>`unlockQuests`: Folge-Quests | dieser Builder | – |
| `QuestDefinition.Builder onSuccess(String... questIds)` | Setzt die bei Erfolg freigeschalteten Folge-Quests. | `questIds`: Quest-IDs | dieser Builder | – |
| `QuestDefinition.Builder reward(String rewardId)` | Setzt die Haupt-Belohnung. | `rewardId`: Belohnung | dieser Builder | – |
| `QuestDefinition build()` | Validiert und baut: mindestens eine Phase, bekannte Ziele/Phasen in Phasen, Bedingungen und Fehlschlag-Kanten, jedes Ziel in genau einer Phase, zyklenfreier Phasengraph. | – | Definition | `IllegalArgumentException`: bei Strukturfehlern<br>`IllegalStateException`: bei Zyklen |

## `QuestDefinition.FailTransition`

```text
static final record QuestDefinition.FailTransition
```

Fehlschlag-Kante: scheitert `objectiveId`, wechselt die Quest nach `QuestJournal.Status#FAILED` und die Folge-Quests werden aktiviert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |
| `unlockQuests` | `List<String>` | Folge-Quests |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FailTransition(String objectiveId, List<String> unlockQuests)` | Prüft und kopiert die Komponenten. | `objectiveId`<br>`unlockQuests` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |
| `List<String> unlockQuests()` | – | – | – | – |

## `QuestDefinition.Objective`

```text
static final record QuestDefinition.Objective
```

Quest-Ziel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `title` | `String` | Journal-Titel |
| `kind` | `QuestDefinition.ObjectiveKind` | Pflicht oder optional |
| `hidden` | `boolean` | erst bei Fortschritt im Journal sichtbar |
| `trigger` | `ObjectiveTrigger` | Fortschritts-Trigger |
| `target` | `int` | Zielwert (`>= 1`) |
| `failTrigger` | `ObjectiveTrigger` | Fehlschlag-Trigger oder `null` |
| `bonusReward` | `String` | Bonus-Belohnung (nur optionale Ziele) oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Objective(String id, String title, QuestDefinition.ObjectiveKind kind, boolean hidden, ObjectiveTrigger trigger, int target, ObjectiveTrigger failTrigger, String bonusReward)` | Prüft die Komponenten. | `id`<br>`title`<br>`kind`<br>`hidden`<br>`trigger`<br>`target`<br>`failTrigger`<br>`bonusReward` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.Objective required(String id, ObjectiveTrigger trigger, int target)` | Pflichtziel. | `id`: ID<br>`trigger`: Trigger<br>`target`: Zielwert | Ziel | – |
| `static QuestDefinition.Objective optional(String id, ObjectiveTrigger trigger, int target, String bonusReward)` | Optionales Ziel mit Bonus-Belohnung. | `id`: ID<br>`trigger`: Trigger<br>`target`: Zielwert<br>`bonusReward`: Bonus-Belohnung | Ziel | – |
| `QuestDefinition.Objective asHidden()` | Liefert eine verborgene Kopie. | – | Ziel | – |
| `QuestDefinition.Objective failingOn(ObjectiveTrigger fail)` | Liefert eine Kopie mit Fehlschlag-Trigger. | `fail`: Trigger | Ziel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `QuestDefinition.ObjectiveKind kind()` | – | – | – | – |
| `boolean hidden()` | – | – | – | – |
| `ObjectiveTrigger trigger()` | – | – | – | – |
| `int target()` | – | – | – | – |
| `ObjectiveTrigger failTrigger()` | – | – | – | – |
| `String bonusReward()` | – | – | – | – |

## `QuestDefinition.ObjectiveKind`

```text
static final enum QuestDefinition.ObjectiveKind
```

Art eines Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REQUIRED` | Pflichtziel; sein Scheitern lässt die Quest scheitern. |
| `OPTIONAL` | Nicht-blockierendes optionales Ziel (`OptionalObjective`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestDefinition.ObjectiveKind[] values()` | – | – | – | – |
| `static QuestDefinition.ObjectiveKind valueOf(String name)` | – | `name` | – | – |

## `QuestDefinition.Phase`

```text
static final record QuestDefinition.Phase
```

Phase.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `objectives` | `List<String>` | Ziele der Phase |
| `transitions` | `List<QuestDefinition.Transition>` | Übergänge; leer = `AllOf(Pflichtziele)` schließt die Quest ab |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Phase(String id, List<String> objectives, List<QuestDefinition.Transition> transitions)` | Prüft und kopiert die Komponenten. | `id`<br>`objectives`<br>`transitions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<String> objectives()` | – | – | – | – |
| `List<QuestDefinition.Transition> transitions()` | – | – | – | – |

## `QuestDefinition.Transition`

```text
static final record QuestDefinition.Transition
```

Phasenübergang; die erste erfüllte Transition der aktiven Phase gewinnt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `when` | `QuestCondition` | Bedingung |
| `toPhase` | `String` | Zielphase oder `null` = Quest abgeschlossen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transition(QuestCondition when, String toPhase)` | Prüft die Komponenten. | `when`<br>`toPhase` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `QuestCondition when()` | – | – | – | – |
| `String toPhase()` | – | – | – | – |

## `QuestEvent`

```text
sealed interface QuestEvent
```

Spiel- und Quest-Ereignisse des `QuestEventBus` (`#4043`). Eingangsereignisse (`EntityKilled`, `ItemAcquired`, `LocationEntered`, `DialogueFlagSet`) treiben Quest-Ziele reaktiv an; Ausgangsereignisse (`ObjectiveProgressed`, `ObjectiveCompleted`, `ObjectiveFailed`, `QuestStatusChanged`, `PhaseChanged`, `RewardGranted`) meldet das `QuestJournal`.

## `QuestEvent.DialogueFlagSet`

```text
static final record QuestEvent.DialogueFlagSet implements QuestEvent
```

Ein Dialog-Flag wurde gesetzt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `String` | Flag-Name |
| `value` | `boolean` | neuer Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueFlagSet(String flag, boolean value)` | Prüft die Komponenten. | `flag`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String flag()` | – | – | – | – |
| `boolean value()` | – | – | – | – |

## `QuestEvent.EntityKilled`

```text
static final record QuestEvent.EntityKilled implements QuestEvent
```

Eine Entität wurde besiegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entityType` | `String` | Gegnertyp (z. B. `wolf`) |
| `entityId` | `String` | Instanz-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntityKilled(String entityType, String entityId)` | Prüft die Komponenten. | `entityType`<br>`entityId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entityType()` | – | – | – | – |
| `String entityId()` | – | – | – | – |

## `QuestEvent.ItemAcquired`

```text
static final record QuestEvent.ItemAcquired implements QuestEvent
```

Gegenstände wurden erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemId` | `String` | Gegenstands-ID |
| `count` | `int` | Anzahl (`>= 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemAcquired(String itemId, int count)` | Prüft die Komponenten. | `itemId`<br>`count` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String itemId()` | – | – | – | – |
| `int count()` | – | – | – | – |

## `QuestEvent.LocationEntered`

```text
static final record QuestEvent.LocationEntered implements QuestEvent
```

Ein Ort wurde betreten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locationId` | `String` | Orts-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocationEntered(String locationId)` | Prüft die Komponenten. | `locationId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locationId()` | – | – | – | – |

## `QuestEvent.ObjectiveCompleted`

```text
static final record QuestEvent.ObjectiveCompleted implements QuestEvent
```

Ein Quest-Ziel wurde abgeschlossen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |
| `optional` | `boolean` | `true` bei optionalem Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveCompleted(String questId, String objectiveId, boolean optional)` | – | `questId`<br>`objectiveId`<br>`optional` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |
| `boolean optional()` | – | – | – | – |

## `QuestEvent.ObjectiveFailed`

```text
static final record QuestEvent.ObjectiveFailed implements QuestEvent
```

Ein Quest-Ziel ist gescheitert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveFailed(String questId, String objectiveId)` | – | `questId`<br>`objectiveId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |

## `QuestEvent.ObjectiveProgressed`

```text
static final record QuestEvent.ObjectiveProgressed implements QuestEvent
```

Fortschritt eines zählenden Quest-Ziels (ein Ereignis je Inkrement).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `objectiveId` | `String` | Ziel |
| `progress` | `int` | neuer Zählerstand |
| `target` | `int` | Zielwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectiveProgressed(String questId, String objectiveId, int progress, int target)` | – | `questId`<br>`objectiveId`<br>`progress`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String objectiveId()` | – | – | – | – |
| `int progress()` | – | – | – | – |
| `int target()` | – | – | – | – |

## `QuestEvent.PhaseChanged`

```text
static final record QuestEvent.PhaseChanged implements QuestEvent
```

Eine aktive Quest ist in eine neue Phase gewechselt (`#4044`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `from` | `String` | alte Phase |
| `to` | `String` | neue Phase |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhaseChanged(String questId, String from, String to)` | – | `questId`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |

## `QuestEvent.QuestStatusChanged`

```text
static final record QuestEvent.QuestStatusChanged implements QuestEvent
```

Statuswechsel einer Quest.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `from` | `QuestJournal.Status` | alter Status |
| `to` | `QuestJournal.Status` | neuer Status |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestStatusChanged(String questId, QuestJournal.Status from, QuestJournal.Status to)` | – | `questId`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `QuestJournal.Status from()` | – | – | – | – |
| `QuestJournal.Status to()` | – | – | – | – |

## `QuestEvent.RewardGranted`

```text
static final record QuestEvent.RewardGranted implements QuestEvent
```

Eine Belohnung wurde ausgeschüttet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `questId` | `String` | Quest |
| `rewardId` | `String` | Belohnung |
| `bonus` | `boolean` | `true` bei Bonus-Belohnung eines optionalen Ziels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RewardGranted(String questId, String rewardId, boolean bonus)` | – | `questId`<br>`rewardId`<br>`bonus` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String questId()` | – | – | – | – |
| `String rewardId()` | – | – | – | – |
| `boolean bonus()` | – | – | – | – |

## `QuestEventBus`

```text
final class QuestEventBus
```

Synchroner, typisierter Ereignis-Bus für `QuestEvent`s (`#4043`). Abonnenten werden exakt nach Ereignistyp indiziert; `publish(QuestEvent)` ruft nur die passenden Abonnenten in Registrierungsreihenfolge auf. Verschachteltes Veröffentlichen aus einem Abonnenten heraus wird sofort zugestellt. Lebt bewusst in `state`, da das Paket nicht von `core` abhängen darf; ein Adapter kann Engine-Ereignisse hierher weiterreichen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestEventBus()` | Erzeugt einen Bus ohne Abonnenten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T extends QuestEvent> Runnable subscribe(Class<T> type, Consumer<? super T> listener)` | Abonniert einen Ereignistyp. | `type`: exakter Ereignistyp<br>`listener`: Abonnent | Handle, dessen `Runnable#run()` das Abonnement beendet | – |
| `void publish(QuestEvent event)` | Stellt ein Ereignis synchron allen Abonnenten seines Typs zu. | `event`: Ereignis | – | – |
| `int listenerCount(Class<? extends QuestEvent> type)` | Liefert die Zahl der Abonnenten eines Typs. | `type`: Ereignistyp | Anzahl | – |

## `QuestGraph`

```text
final class QuestGraph
```

Unveränderlicher, validierter Quest-/Missions-DAG (`#4026`): ein `NodeKind#START`-Knoten, verzweigende `NodeKind#OBJECTIVE`-Knoten und ein oder mehrere `NodeKind#ENDING`s, verbunden über `Edge`s mit `QuestPrecondition`-Gates. Der Validator (`Builder#build()`) läuft beim Laden und lehnt Zyklen mit `IllegalStateException` (inklusive Zykluspfad) ab. Textformat (`parse(String)`), eine Anweisung je Zeile, `#` leitet Kommentare ein: quest rescue start intro Die Prinzessin ist verschwunden objective find\_map Karte finden ending good Gerettet intro -&gt; find\_map find\_map -&gt; good when has\_map &amp;&amp; !alarm

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestGraph.Builder builder(String questId)` | Erzeugt einen Builder. | `questId`: Quest-ID | Builder | – |
| `static QuestGraph parse(String text)` | Lädt und validiert einen Graphen aus dem Textformat. | `text`: Quelltext | validierter Graph | `IllegalArgumentException`: bei Syntax- oder Strukturfehlern<br>`IllegalStateException`: bei Zyklen |
| `String id()` | Liefert die Quest-ID. | – | ID | – |
| `String startId()` | Liefert den Startknoten. | – | Knoten-ID | – |
| `QuestGraph.Node node(String nodeId)` | Liefert einen Knoten. | `nodeId`: Knoten-ID | Knoten | `IllegalArgumentException`: wenn unbekannt |
| `List<QuestGraph.Node> nodes()` | Liefert alle Knoten in Deklarationsreihenfolge. | – | Knoten | – |
| `List<QuestGraph.Edge> edges()` | Liefert alle Kanten in Deklarationsreihenfolge. | – | Kanten | – |
| `List<QuestGraph.Edge> outgoing(String nodeId)` | Liefert die ausgehenden Kanten eines Knotens in Deklarationsreihenfolge (Priorität). | `nodeId`: Knoten-ID | Kanten | – |
| `List<String> endings()` | Liefert alle Enden. | – | Knoten-IDs | – |

## `QuestGraph.Builder`

```text
static final class QuestGraph.Builder
```

Builder mit Validierung beim `build()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestGraph.Builder node(String nodeId, QuestGraph.NodeKind kind, String title)` | Fügt einen Knoten hinzu. | `nodeId`: Knoten-ID<br>`kind`: Art<br>`title`: Titel | dieser Builder | – |
| `QuestGraph.Builder edge(String from, String to, QuestPrecondition gate)` | Fügt eine Kante hinzu. | `from`: Quelle<br>`to`: Ziel<br>`gate`: Bedingung (`null` = immer) | dieser Builder | – |
| `QuestGraph build()` | Validiert und baut den Graphen: bekannte Kantenenden, genau ein Start, mindestens ein Ende, Enden ohne ausgehende Kanten, keine Kanten in den Start, alle Knoten vom Start erreichbar, zyklenfrei. | – | Graph | `IllegalArgumentException`: bei Strukturfehlern<br>`IllegalStateException`: bei Zyklen (Meldung enthält den Zykluspfad) |

## `QuestGraph.Edge`

```text
static final record QuestGraph.Edge
```

Gerichtete Kante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quellknoten |
| `to` | `String` | Zielknoten |
| `gate` | `QuestPrecondition` | Bedingung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Edge(String from, String to, QuestPrecondition gate)` | Prüft die Komponenten. | `from`<br>`to`<br>`gate` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `QuestPrecondition gate()` | – | – | – | – |

## `QuestGraph.Node`

```text
static final record QuestGraph.Node
```

Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | ID |
| `kind` | `QuestGraph.NodeKind` | Art |
| `title` | `String` | Anzeigetitel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String id, QuestGraph.NodeKind kind, String title)` | Prüft die Komponenten. | `id`<br>`kind`<br>`title` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `QuestGraph.NodeKind kind()` | – | – | – | – |
| `String title()` | – | – | – | – |

## `QuestGraph.NodeKind`

```text
static final enum QuestGraph.NodeKind
```

Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `START` | Einstiegsphase (genau einer). |
| `OBJECTIVE` | Ziel, das abgeschlossen werden muss, bevor Kanten weiterführen. |
| `ENDING` | Quest-Ende (keine ausgehenden Kanten). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestGraph.NodeKind[] values()` | – | – | – | – |
| `static QuestGraph.NodeKind valueOf(String name)` | – | `name` | – | – |

## `QuestJournal`

```text
final class QuestJournal
```

Ereignisgetriebene Laufzeit für `QuestDefinition`s (`#4041`, `#4042`, `#4043`). Das Journal abonniert die Eingangsereignisse des `QuestEventBus` genau einmal je Typ; ein Ereignis erreicht nur die Ziele der aktiven Phasen, deren `ObjectiveTrigger` auf diesen Typ gebunden ist — es gibt kein Polling pro Frame. Fortschritt meldet `QuestEvent.ObjectiveProgressed` (je Inkrement), Abschluss sofort `QuestEvent.ObjectiveCompleted`. Danach werden die Übergänge der Phase geprüft (die erste erfüllte gewinnt). Scheitert ein Pflichtziel, wechselt die Quest nach `Status#FAILED` und die Folge-Quests der `QuestDefinition.FailTransition`s werden aktiviert. Beim Abschluss wird die Haupt-Belohnung und für jedes abgeschlossene optionale Ziel dessen Bonus-Belohnung (`QuestEvent.RewardGranted`) ausgeschüttet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestJournal(QuestEventBus bus)` | Erzeugt ein Journal am Bus. | `bus`: Ereignis-Bus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(QuestDefinition def, boolean locked)` | Registriert eine Quest. | `def`: Definition<br>`locked`: `true` = `Status#LOCKED` (nur über Kanten aktivierbar), sonst `Status#INACTIVE` | – | – |
| `void start(String questId)` | Startet eine nicht begonnene Quest. | `questId`: Quest | – | `IllegalStateException`: wenn die Quest nicht `Status#INACTIVE` ist |
| `List<String> questIds()` | Alle angemeldeten Quests in Anmeldereihenfolge (`#2001`). | – | Quest-IDs | – |
| `QuestJournal.Status status(String questId)` | Liefert den Status. | `questId`: Quest | Status | – |
| `String phase(String questId)` | Liefert die aktive bzw. letzte Phase. | `questId`: Quest | Phasen-ID oder `null`, wenn nie aktiv | – |
| `int progress(String questId, String objectiveId)` | Liefert den Zählerstand eines Ziels. | `questId`: Quest<br>`objectiveId`: Ziel | Zählerstand | – |
| `List<QuestJournal.JournalEntry> journal(String questId)` | Liefert die im Journal sichtbaren Ziele der aktiven bzw. letzten Phase; verborgene Ziele erst ab Fortschritt. | `questId`: Quest | Einträge in Deklarationsreihenfolge | – |

## `QuestJournal.JournalEntry`

```text
static final record QuestJournal.JournalEntry
```

Sichtbarer Journal-Eintrag eines Ziels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectiveId` | `String` | Ziel |
| `title` | `String` | Titel |
| `optional` | `boolean` | optional |
| `progress` | `int` | Zählerstand |
| `target` | `int` | Zielwert |
| `done` | `boolean` | abgeschlossen |
| `failed` | `boolean` | gescheitert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JournalEntry(String objectiveId, String title, boolean optional, int progress, int target, boolean done, boolean failed)` | – | `objectiveId`<br>`title`<br>`optional`<br>`progress`<br>`target`<br>`done`<br>`failed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String objectiveId()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `boolean optional()` | – | – | – | – |
| `int progress()` | – | – | – | – |
| `int target()` | – | – | – | – |
| `boolean done()` | – | – | – | – |
| `boolean failed()` | – | – | – | – |

## `QuestJournal.Status`

```text
static final enum QuestJournal.Status
```

Quest-Status.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCKED` | Gesperrt, bis eine Kante sie freischaltet. |
| `INACTIVE` | Registriert, nicht begonnen. |
| `ACTIVE` | Läuft. |
| `COMPLETED` | Regulär abgeschlossen. |
| `FAILED` | Gescheitert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestJournal.Status[] values()` | – | – | – | – |
| `static QuestJournal.Status valueOf(String name)` | – | `name` | – | – |

## `QuestPrecondition`

```text
interface QuestPrecondition
```

Bedingungs-Gate einer `QuestGraph`-Kante (`#4026`), ausgewertet gegen den `StateStore`. Textform (`parse(String)`): durch `&&` verknüpfte Terme `key`, `!key`, `key >= n`, `key > n`, `key <= n`, `key < n`, `key == wert`, `key != wert`; leer oder `true` = immer.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean test(StateStore state)` | Wertet die Bedingung aus. | `state`: Spielzustand | `true`, wenn erfüllt | – |
| `String describe()` | Liefert die kanonische Textform. | – | Text | – |
| `static QuestPrecondition always()` | Immer erfüllte Bedingung. | – | Bedingung | – |
| `static QuestPrecondition flag(String key)` | Erfüllt, wenn `key` wahr ist. | `key`: Variablenname | Bedingung | – |
| `static QuestPrecondition notFlag(String key)` | Erfüllt, wenn `key` nicht wahr ist. | `key`: Variablenname | Bedingung | – |
| `static QuestPrecondition compare(String key, String operator, double value)` | Numerischer Vergleich. | `key`: Variablenname<br>`operator`: `>=`, `>`, `<=` oder `<`<br>`value`: Vergleichswert | Bedingung | – |
| `static QuestPrecondition equalsValue(String key, String value, boolean negate)` | Gleichheit über die Textform des Werts. | `key`: Variablenname<br>`value`: erwarteter Wert<br>`negate`: `true` für Ungleichheit | Bedingung | – |
| `static QuestPrecondition all(List<QuestPrecondition> terms)` | Konjunktion. | `terms`: Teilbedingungen | Bedingung | – |
| `static QuestPrecondition parse(String text)` | Parst die Textform. | `text`: Bedingungstext | Bedingung | `IllegalArgumentException`: bei Syntaxfehlern |
| `static QuestPrecondition parseTerm(String term)` | – | `term` | – | – |
| `static String requireKey(String key, String term)` | – | `key`<br>`term` | – | – |
| `static String formatNumber(double value)` | – | `value` | – | – |
| `static QuestPrecondition of(String text, Predicate<StateStore> predicate)` | – | `text`<br>`predicate` | – | – |

## `QuestTracker`

```text
final class QuestTracker
```

Laufzeit eines `QuestGraph` (`#4026`). Der Tracker hält selbst keinen Zustand: aktive Phase, Status, Ende, Pfad und abgeschlossene Ziele stehen ausschließlich unter `quest.<id>.*` im `StateStore` und werden bei jeder Änderung sofort dorthin geschrieben. Dadurch wirken Save/Load (`.ksav`, `KST2`) und Rollback (`RevertableStateStore`) ohne Zusatzcode auch auf Quests; bestehende Spielstände ohne `quest.*`-Schlüssel gelten als „nicht begonnen“. Schlüssel: `quest.<id>.status` (`active`/`completed`), `.phase` (aktiver Knoten), `.ending`, `.path` (kommagetrennte besuchte Knoten), `.done.<ziel>` (`true`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuestTracker(QuestGraph graph, StateStore state)` | Bindet einen Graphen an einen Spielzustand. | `graph`: Quest-Graph<br>`state`: Spielzustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `QuestGraph graph()` | Liefert den Graphen. | – | Graph | – |
| `QuestTracker.Status status()` | Liefert den Status (aus dem Spielzustand). | – | Status | – |
| `String activePhase()` | Liefert die aktive Phase. | – | Knoten-ID oder `null`, wenn nicht begonnen | `IllegalStateException`: wenn der Spielstand einen unbekannten Knoten enthält |
| `String ending()` | Liefert das erreichte Ende. | – | Knoten-ID oder `null` | – |
| `List<String> path()` | Liefert den bisher besuchten Pfad. | – | Knoten-IDs in Besuchsreihenfolge | – |
| `boolean isDone(String objectiveId)` | Liefert, ob ein Ziel abgeschlossen ist. | `objectiveId`: Ziel | `true`, wenn abgeschlossen | – |
| `String start()` | Startet die Quest (idempotent) und rückt so weit wie möglich vor. | – | aktive Phase | – |
| `String completeObjective(String objectiveId)` | Schließt das aktive Ziel ab und rückt vor. | `objectiveId`: Ziel (muss die aktive Phase sein) | aktive Phase danach | `IllegalStateException`: wenn das Ziel nicht aktiv ist |
| `boolean advance()` | Rückt vor, solange eine Kante der aktiven Phase passierbar ist: der Start immer, ein Ziel erst nach seinem Abschluss; die erste erfüllte Kante in Deklarationsreihenfolge gewinnt. Wird ein Ende erreicht, ist die Quest abgeschlossen. Terminiert, da der Graph zyklenfrei ist. | – | `true`, wenn mindestens ein Schritt erfolgte | – |

## `QuestTracker.Status`

```text
static final enum QuestTracker.Status
```

Status einer Quest.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INACTIVE` | Nicht begonnen. |
| `ACTIVE` | Läuft. |
| `COMPLETED` | Ein Ende wurde erreicht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuestTracker.Status[] values()` | – | – | – | – |
| `static QuestTracker.Status valueOf(String name)` | – | `name` | – | – |

## `QuoteBook`

```text
class QuoteBook
```

Persistent player quote-book store recording favorite dialogue lines across saves.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuoteBook(PersistentAccess persistentAccess)` | Creates a `QuoteBook` backed by `persistentAccess` and loads any stored entries. | `persistentAccess`: cross-save persistent storage (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<QuoteBook.QuoteEntry> addQuote(String speaker, String text, String label)` | Bookmarks a dialogue line and persists it immediately. | `speaker`: speaker display name (nullable)<br>`text`: dialogue text (must not be `null` or blank)<br>`label`: script label (nullable) | newly created `QuoteEntry`, or `Optional#empty()` if `text` is blank | – |
| `List<QuoteBook.QuoteEntry> listQuotes()` | Returns an unmodifiable snapshot of bookmarked quotes in insertion order. | – | immutable list of quotes | – |
| `boolean removeQuote(String quoteId)` | Removes a quote entry matching `quoteId`. | `quoteId`: unique entry identifier | `true` if an entry was removed | – |
| `void clear()` | Clears all bookmarked quotes and updates persistent storage. | – | – | – |
| `int size()` | Returns the number of stored quotes. | – | quote count | – |

## `QuoteBook.QuoteEntry`

```text
static final record QuoteBook.QuoteEntry
```

Immutable quote-book entry record.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique entry identifier |
| `speaker` | `String` | speaker display name (may be empty for narrator) |
| `text` | `String` | bookmarked dialogue text |
| `label` | `String` | script label active when bookmarked |
| `timestampEpochMs` | `long` | creation timestamp in epoch milliseconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuoteEntry(String id, String speaker, String text, String label, long timestampEpochMs)` | Normalizes nullable string fields on construction. | `id`<br>`speaker`<br>`text`<br>`label`<br>`timestampEpochMs` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `long timestampEpochMs()` | – | – | – | – |

## `RandomStreams`

```text
final class RandomStreams
```

Deterministische, voneinander isolierte Zufallsströme pro System (`#1161`). Jeder benannte Strom (Coroutine, Steering-Agent, Partikeleffekt …) wird aus dem Hauptseed und dem FNV-1a-Hash seines Namens abgeleitet. Zusätzliche Ziehungen in einem Strom verändern damit keine anderen Ströme.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RandomStreams(long masterSeed)` | Erstellt die Stromverwaltung. | `masterSeed`: Hauptseed des Spielstands | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Xoroshiro128PlusPlus stream(String name)` | Liefert den Strom eines Systems; wiederholte Aufrufe mit demselben Namen liefern denselben Generator. | `name`: eindeutiger Systemname | Zufallsgenerator des Systems | – |

## `ReadOnlySaveMount`

```text
final class ReadOnlySaveMount implements SaveRepository
```

Saves on write protected media: reading only, no lock, log or temp files (`#2336`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadOnlySaveMount(Path directory)` | Mounts a directory without touching it. | `directory`: save directory | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(String slotId, byte[] bytes)` | – | `slotId`<br>`bytes` | – | `IOException` |
| `Optional<byte[]> read(String slotId)` | – | `slotId` | – | `IOException` |
| `Optional<byte[]> readBackup(String slotId)` | – | `slotId` | – | `IOException` |
| `boolean exists(String slotId)` | – | `slotId` | – | `IOException` |
| `boolean delete(String slotId)` | – | `slotId` | – | `IOException` |
| `List<String> listSlotIds()` | – | – | – | `IOException` |

## `RecoveryKeyCode`

```text
final class RecoveryKeyCode
```

Readable Base32 transfer code for a 32 byte save key, with checksum (`#2282`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String encode(byte[] key)` | Encodes a key. | `key`: 32 bytes | groups of four characters separated by dashes | – |
| `static byte[] decode(String code)` | Decodes a code; case, spaces and dashes are ignored. | `code`: code | key | `IllegalArgumentException`: if the code is mistyped |

## `ReflectionAccess`

```text
final class ReflectionAccess
```

Reflexionszugriff auf JDK und Android (ART). ART kennt weder Module noch `trySetAccessible`; dort ersetzt eine eigene Regel die Modulkapselung: nicht öffentliche Mitglieder von Plattformklassen bleiben gesperrt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isAndroidRuntime()` | `{@return {@code true} auf der Android-Laufzeit}` | – | – | – |
| `static <T extends AccessibleObject & Member> boolean tryOpen(T member)` | Versucht, ein Mitglied für Reflexion zu öffnen. Auf dem JDK ist das `trySetAccessible()`. | `member`: zu öffnendes Mitglied | `true`, wenn der Zugriff erlaubt ist | – |
| `static boolean isRecord(Class<?> type)` | Record-Prüfung. D8 ersetzt `java.lang.Record` durch eine eigene Basisklasse, und `Class.isRecord()` fehlt vor Android 14. | `type`: Klasse | `true` für Records | – |

## `RelationshipAffinityTracker`

```text
class RelationshipAffinityTracker
```

Tracks character affinity / trust scores, resolves qualitative `RelationshipTier` levels from point thresholds, and notifies listeners upon score changes. Can operate standalone with an internal in-memory map or synchronized directly against a `StateStore` under keys `"affinity.<characterId>"` so affinity values participate seamlessly in checkpoints, rollback, and save slots. Thread-safe across script execution, rollback, and UI HUD threads.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_PREFIX` | `String` | `"affinity."` | Key prefix used when storing affinity scores inside a `StateStore`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RelationshipAffinityTracker()` | Creates a standalone in-memory `RelationshipAffinityTracker`. | – | – |
| `RelationshipAffinityTracker(StateStore backingStore)` | Creates a `RelationshipAffinityTracker` synchronized with `backingStore` using keys `"affinity.<characterId>"`. | `backingStore`: state store used for persistence and rollback (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addPoints(String characterId, int delta)` | Adds `delta` (positive or negative) to the character's current affinity score, clamping on 32-bit overflow, and notifies listeners if the score changed. | `characterId`: character identifier (must not be `null` or blank)<br>`delta`: points to add or subtract | updated affinity score | – |
| `void setPoints(String characterId, int points)` | Sets a character's affinity score to `points` (clamped to active bounds) and notifies listeners if the score changed. | `characterId`: character identifier (must not be `null` or blank)<br>`points`: target affinity score | – | – |
| `void setBounds(int minPoints, int maxPoints)` | Configures inclusive min/max affinity point bounds (e.g. `[-100, 100]`) (`#0566`). | `minPoints`: minimum allowed points<br>`maxPoints`: maximum allowed points (`>= minPoints`) | – | – |
| `void addTierThresholdListener(Consumer<RelationshipAffinityTracker.AffinityChangeEvent> listener)` | Registers a listener fired at most once per reached `RelationshipTier` rank per character (`#0566`). | `listener`: tier threshold event consumer | – | – |
| `int getPoints(String characterId)` | Returns the current affinity points for `characterId`, defaulting to `0`. | `characterId`: character identifier (must not be `null` or blank) | current affinity points | – |
| `RelationshipAffinityTracker.RelationshipTier getTier(String characterId)` | Returns the current `RelationshipTier` for `characterId`. | `characterId`: character identifier (must not be `null` or blank) | current `RelationshipTier` | – |
| `Map<String, Integer> getAllAffinities()` | Returns an unmodifiable snapshot map of all tracked character IDs to their affinity points. | – | unmodifiable map of character IDs to affinity points | – |
| `void addListener(Consumer<RelationshipAffinityTracker.AffinityChangeEvent> listener)` | Registers a listener notified whenever a character's affinity points change. | `listener`: change event consumer (must not be `null`) | – | – |
| `void removeListener(Consumer<RelationshipAffinityTracker.AffinityChangeEvent> listener)` | Unregisters a previously added affinity change listener. | `listener`: listener to remove (must not be `null`) | – | – |

## `RelationshipAffinityTracker.AffinityChangeEvent`

```text
static final record RelationshipAffinityTracker.AffinityChangeEvent
```

Immutable event emitted when a character's affinity score changes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `characterId` | `String` | character identifier (non-null, non-blank) |
| `previousPoints` | `int` | affinity score before the update |
| `newPoints` | `int` | affinity score after the update |
| `previousTier` | `RelationshipAffinityTracker.RelationshipTier` | tier before the update |
| `newTier` | `RelationshipAffinityTracker.RelationshipTier` | tier after the update |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AffinityChangeEvent(String characterId, int previousPoints, int newPoints, RelationshipAffinityTracker.RelationshipTier previousTier, RelationshipAffinityTracker.RelationshipTier newTier)` | Validates event payload fields. | `characterId`<br>`previousPoints`<br>`newPoints`<br>`previousTier`<br>`newTier` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String characterId()` | – | – | – | – |
| `int previousPoints()` | – | – | – | – |
| `int newPoints()` | – | – | – | – |
| `RelationshipAffinityTracker.RelationshipTier previousTier()` | – | – | – | – |
| `RelationshipAffinityTracker.RelationshipTier newTier()` | – | – | – | – |

## `RelationshipAffinityTracker.RelationshipTier`

```text
static final enum RelationshipAffinityTracker.RelationshipTier
```

Qualitative relationship tiers derived from numeric affinity points. • `HOSTILE`: `points < 0` • `STRANGER`: `0 <= points < 10` • `ACQUAINTANCE`: `10 <= points < 25` • `FRIEND`: `25 <= points < 50` • `TRUSTED`: `50 <= points < 80` • `DEVOTED`: `points >= 80`

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOSTILE` | Negative affinity (`points < 0`). |
| `STRANGER` | Initial neutral tier (`0 <= points < 10`). |
| `ACQUAINTANCE` | Casual acquaintance tier (`10 <= points < 25`). |
| `FRIEND` | Friendly tier (`25 <= points < 50`). |
| `TRUSTED` | Trusted ally tier (`50 <= points < 80`). |
| `DEVOTED` | Highest devotion tier (`points >= 80`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RelationshipAffinityTracker.RelationshipTier[] values()` | – | – | – | – |
| `static RelationshipAffinityTracker.RelationshipTier valueOf(String name)` | – | `name` | – | – |
| `int getMinPoints()` | Returns the inclusive minimum point threshold for this tier. | – | inclusive minimum affinity points | – |
| `static RelationshipAffinityTracker.RelationshipTier fromPoints(int points)` | Resolves the `RelationshipTier` corresponding to the given point total. | `points`: numeric affinity score | matching `RelationshipTier` | – |

## `RenpySaveMetadataImporter`

```text
final class RenpySaveMetadataImporter
```

Takes story flags that a Ren'Py port exported as a flat JSON table into a `KStateV2` image (`#2381`). The mapping is flat YAML, one line per flag: `old_name: new.name, int`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] importTable(String json, String mapping)` | Converts the mapped flags; unmapped entries are left out. | `json`: exported table<br>`mapping`: mapping YAML; types are boolean, int, long, double and string | `KStateV2` bytes | `IllegalArgumentException`: if a line or a value cannot be converted |

## `ReplayBundle`

```text
final record ReplayBundle
```

Portable replay container: build and content identity, initial snapshot, input stream and checksums, closed by SHA-256 (`#2298`). The bytes of `toBytes` can be signed with `Ed25519`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectHash` | `String` | hash of the project |
| `scriptHash` | `String` | hash of the scripts |
| `engineBuild` | `String` | engine build id |
| `initialState` | `byte[]` | initial state snapshot |
| `inputs` | `byte[]` | compressed input stream |
| `checksums` | `SortedMap<Long, Long>` | state checksum per tick |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayBundle(String projectHash, String scriptHash, String engineBuild, byte[] initialState, byte[] inputs, SortedMap<Long, Long> checksums)` | – | `projectHash`<br>`scriptHash`<br>`engineBuild`<br>`initialState`<br>`inputs`<br>`checksums` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Serializes the bundle. | – | `.vreplay` bytes | – |
| `static ReplayBundle read(byte[] data)` | Reads and verifies a bundle. | `data`: `.vreplay` bytes | bundle | `IOException`: if damaged or not a replay |
| `List<String> mismatches(String project, String script, String build)` | Compares with the running game before playback. | `project`: current project hash<br>`script`: current script hash<br>`build`: current engine build | warnings, empty if everything matches | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String projectHash()` | – | – | – | – |
| `String scriptHash()` | – | – | – | – |
| `String engineBuild()` | – | – | – | – |
| `byte[] initialState()` | – | – | – | – |
| `byte[] inputs()` | – | – | – | – |
| `SortedMap<Long, Long> checksums()` | – | – | – | – |

## `ReplayChecksumDiffReportHtml`

```text
final class ReplayChecksumDiffReportHtml
```

Self-contained HTML page for a replay desync: tick graph, state diff and events (`#2386`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String render(SortedMap<Long, Long> expected, Map<Long, Long> actual, Map<?, ?> stateExpected, Map<?, ?> stateActual, List<String> events)` | Builds the page. | `expected`: recorded checksum per tick<br>`actual`: checksum per tick of this run<br>`stateExpected`: state at the first differing tick, recorded<br>`stateActual`: state at that tick now<br>`events`: event history, oldest first | HTML without any external reference | – |

## `ReplayCompressor`

```text
final class ReplayCompressor
```

Verlustfreier Kompressor für Speedrun-Eingaben (`#1198`): gleiche aufeinanderfolgende Eingabemasken werden als Lauf `(Länge, Maske)` gespeichert (Run-Length-Encoding). Die Maske wird auf die tatsächlich benutzte Bitbreite gepackt, also nur so viele Bytes wie die höchste gesetzte Bitstelle aller Frames verlangt. Format (Big-Endian Header): `int frames`, `byte maskBytes`, danach je Lauf ein LEB128-Längenwert und `maskBytes` Bytes der Maske in Little-Endian-Reihenfolge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(long[] masks)` | Komprimiert die Eingabemasken aller Frames. | `masks`: Eingabemaske je Frame (bis zu 64 Bit) | komprimierte Bytes | – |
| `static long[] decode(byte[] data)` | Entpackt einen mit `encode(long[])` erzeugten Strom verlustfrei. | `data`: komprimierte Bytes | Eingabemasken in Frame-Reihenfolge | `IllegalArgumentException`: wenn ein Lauf die Frame-Anzahl überschreitet |

## `ReplayCoverageHeatmap`

```text
final class ReplayCoverageHeatmap
```

Counts how often replay runs reached each label and choice and exports `coverage.json` (`#2300`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayCoverageHeatmap(Set<String> allLabels, Set<String> allChoices)` | Starts with everything the script offers. | `allLabels`: labels of the project<br>`allChoices`: choice edges of the project | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addRun(Collection<String> visitedLabels, Collection<String> visitedChoices)` | Adds one run; unknown names are ignored. | `visitedLabels`: labels reached<br>`visitedChoices`: choices taken | – | – |
| `String toJson()` | Machine readable report. | – | JSON with percentages, hit counts and untested names | – |

## `ReplayKeyframeSeekIndex`

```text
final class ReplayKeyframeSeekIndex
```

Full state keyframes inside a `.vreplay` file, so that seeking starts at the last keyframe instead of tick 0 (`#2292`). The keyframes sit behind the regular content; `ReplayBundle#read` ignores them.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] embed(ReplayBundle bundle, Map<Long, byte[]> keyframes)` | Writes a replay with keyframes. | `bundle`: replay<br>`keyframes`: encoded `KStateV2Codec` state by tick; tick 0 is the start state | `.vreplay` bytes | `IOException`: on encoding errors |
| `static ReplayKeyframeSeekIndex read(byte[] replay)` | Reads the keyframes of a replay. | `replay`: `.vreplay` bytes | index, empty for a replay without keyframes | `IOException`: if the replay is damaged |
| `Map<String, Object> seek(long tick, ObjLongConsumer<Map<String, Object>> step)` | State at a tick. | `tick`: target<br>`step`: simulation: advances the state to the given tick | state after `tick` | `IllegalStateException`: if there is no keyframe at or before the target |

## `ReplaySpeedController`

```text
final class ReplaySpeedController
```

Replay speed from 0.25x to 16x (`#2297`): the speed only changes how many fixed logic ticks run per rendered frame, never the tick length, so the state at a given tick is the same at every speed. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplaySpeedController()` | Creates a controller at normal speed and tick zero. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSpeed(double value)` | Sets the speed. | `value`: ticks per frame, clamped to `[0.25, 16]` | – | – |
| `int frame(long lastTick, LongConsumer step)` | Runs the ticks due for one rendered frame. | `lastTick`: tick to stop at<br>`step`: advances the simulation by one tick; receives the tick index | ticks run | – |
| `long tick()` | Next tick to run. | – | tick index | – |

## `ReplicaAdapter`

```text
interface ReplicaAdapter<T>
```

Vom `ReplicatedFieldCompiler` erzeugter, reflektionsfreier Zugriff auf die `Replicated`-Felder einer Klasse (`#5035`). Feldwerte werden als vorzeichenlose Rohbits in `long` abgebildet (Breite siehe `FieldType#width()`), die Felder sind in Deklarationsreihenfolge indiziert (maximal 64).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int fieldCount()` | Anzahl der replizierten Felder. | – | Feldanzahl (0–64) | – |
| `String fieldName(int index)` | Name des Feldes. | `index`: Feldindex | Feldname | – |
| `ReplicaAdapter.FieldType fieldType(int index)` | Typ des Feldes. | `index`: Feldindex | Feldtyp | – |
| `boolean ownerOnly(int index)` | Gibt an, ob das Feld nur an den Besitzer repliziert wird. | `index`: Feldindex | `true` bei `ownerOnly` | – |
| `void extract(T source, long[] out)` | Liest alle replizierten Felder als Rohbits. | `source`: Quellobjekt<br>`out`: Zielarray der Länge `fieldCount()` | – | – |
| `void apply(long[] values, T target)` | Schreibt Rohbits zurück in die Felder des Zielobjekts. | `values`: Rohbits (Länge `fieldCount()`)<br>`target`: Zielobjekt | – | – |
| `long dirtyMask(T previous, T current)` | Bitmaske der Felder, die sich zwischen zwei Objekten unterscheiden (Bit `i` = Feld `i`). | `previous`: bisheriger Zustand<br>`current`: neuer Zustand | Dirty-Maske | – |

## `ReplicaAdapter.FieldType`

```text
static final enum ReplicaAdapter.FieldType
```

Primitive Feldtypen mit ihrer Breite auf dem Draht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOLEAN` | `boolean`, 1 Byte. |
| `BYTE` | `byte`, 1 Byte. |
| `SHORT` | `short`, 2 Byte. |
| `CHAR` | `char`, 2 Byte. |
| `INT` | `int`, 4 Byte. |
| `FLOAT` | `float`, 4 Byte. |
| `LONG` | `long`, 8 Byte. |
| `DOUBLE` | `double`, 8 Byte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReplicaAdapter.FieldType[] values()` | – | – | – | – |
| `static ReplicaAdapter.FieldType valueOf(String name)` | – | `name` | – | – |
| `int width()` | Breite im Binärformat. | – | Anzahl Bytes | – |

## `Replicated`

```text
@interface Replicated
```

Markiert ein Feld als repliziert (`#5035`). `ReplicatedFieldCompiler` erzeugt zur Compile-Zeit für jede Klasse mit solchen Feldern einen reflektionsfreien `ReplicaAdapter` `<Name>ReplicaAdapter` (Wert-Extraktion, Anwendung und Dirty-Maske). Das Feld muss nicht-privat, nicht-statisch und nicht-final sein und einen primitiven Typ haben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean ownerOnly() default false` | Wenn `true`, wird das Feld ausschließlich an den besitzenden Client repliziert. | – | `true` für Besitzer-exklusive Felder | – |

## `ReplicatedFieldCompiler`

```text
final class ReplicatedFieldCompiler extends AbstractProcessor
```

Annotation-Prozessor (`#5035`): erzeugt für jede Klasse mit `Replicated`-Feldern einen `ReplicaAdapter` `<Name>ReplicaAdapter` (Singleton `INSTANCE`) im selben Paket. Der Adapter greift direkt auf die Felder zu (kein `java.lang.reflect`) und liefert Rohbit-Extraktion, Anwendung und Dirty-Maske; die Besitzer-Bedingung (`ownerOnly`) wird als Metadatum eingetragen und vom `SnapshotReplicator` durchgesetzt. Aktivierung: `javac -processor de.swfdtf.state.ReplicatedFieldCompiler`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REPLICATED_ANNOTATION` | `String` | `"de.swfdtf.state.Replicated"` | Voll qualifizierter Name von `Replicated`. |
| `ADAPTER_SUFFIX` | `String` | `"ReplicaAdapter"` | Suffix der erzeugten Adapter-Klassen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplicatedFieldCompiler()` | Erzeugt den Prozessor (Aufruf durch `javac`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SourceVersion getSupportedSourceVersion()` | – | – | – | – |
| `boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)` | – | `annotations`<br>`roundEnv` | – | – |
| `static String adapterSimpleName(String qualifiedName, String packageName)` | Name der Adapter-Klasse ohne Paket (verschachtelte Klassen: `Outer_InnerReplicaAdapter`). | `qualifiedName`: voll qualifizierter Klassenname<br>`packageName`: Paketname (`""` für das Standardpaket) | einfacher Klassenname des Adapters | – |

## `Revertable`

```text
interface Revertable<S>
```

Contract for mutable state containers and domain objects that support deterministic checkpoint capture and rollback restoration.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `S captureState()` | Captures an isolated snapshot of this object's current state so subsequent mutations do not affect the returned snapshot. | – | captured state snapshot | – |
| `void restoreState(S snapshot)` | Restores this object's internal state from a previously captured `snapshot` without mutating the snapshot itself. | `snapshot`: previously captured state snapshot (must not be `null`) | – | – |

## `RevertableList`

```text
class RevertableList<E> extends AbstractList<E> implements Revertable<List<E>>
```

`ArrayList`-backed `List` implementing `Revertable` with deep-safe snapshot cloning and restoration.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RevertableList()` | Creates an empty `RevertableList`. | – | – |
| `RevertableList(int initialCapacity)` | Creates an empty `RevertableList` with the specified initial capacity. | `initialCapacity`: initial list capacity (`>= 0`) | – |
| `RevertableList(Collection<? extends E> initial)` | Creates a `RevertableList` containing all elements from `initial` in iteration order. | `initial`: initial elements (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `E get(int index)` | – | `index` | – | – |
| `int size()` | – | – | – | – |
| `E set(int index, E element)` | – | `index`<br>`element` | – | – |
| `void add(int index, E element)` | – | `index`<br>`element` | – | – |
| `E remove(int index)` | – | `index` | – | – |
| `void clear()` | – | – | – | – |
| `List<E> captureState()` | Captures an unmodifiable deep-safe snapshot of all elements in this list. | – | unmodifiable cloned snapshot list | – |
| `void restoreState(List<E> snapshot)` | Replaces all elements in this list with deep-cloned copies from `snapshot`. | `snapshot`: previously captured snapshot list (must not be `null`) | – | – |

## `RevertableMap`

```text
class RevertableMap<K, V> extends AbstractMap<K, V> implements Revertable<Map<K, V>>
```

`LinkedHashMap`-backed `Map` implementing `Revertable` with deep-safe snapshot cloning and restoration. Provides `cloneValue(Object)` to safely isolate `Revertable` containers, `List`, `Map`, `Set`, primitive and object arrays, `Transform2D`, and `Serializable` values while safely preserving references to custom non-`Serializable` `@->{ ... }<<` POJOs without throwing.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RevertableMap()` | Creates an empty `RevertableMap`. | – | – |
| `RevertableMap(Map<? extends K, ? extends V> initial)` | Creates a `RevertableMap` initialized with all entries from `initial`. | `initial`: initial map entries (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | – | – | – | – |
| `boolean isEmpty()` | – | – | – | – |
| `boolean containsKey(Object key)` | – | `key` | – | – |
| `boolean containsValue(Object value)` | – | `value` | – | – |
| `V get(Object key)` | – | `key` | – | – |
| `V put(K key, V value)` | – | `key`<br>`value` | – | – |
| `V remove(Object key)` | – | `key` | – | – |
| `void putAll(Map<? extends K, ? extends V> m)` | – | `m` | – | – |
| `void clear()` | – | – | – | – |
| `Set<K> keySet()` | – | – | – | – |
| `Collection<V> values()` | – | – | – | – |
| `Set<Map.Entry<K, V>> entrySet()` | – | – | – | – |
| `Map<K, V> captureState()` | Captures an unmodifiable deep-safe snapshot of all keys and values currently in this map. | – | unmodifiable snapshot map preserving insertion order | – |
| `void restoreState(Map<K, V> snapshot)` | Replaces all entries in this map with deep-cloned copies from `snapshot`. | `snapshot`: previously captured snapshot map (must not be `null`) | – | – |
| `static Object cloneValue(Object value)` | Deep-clones an arbitrary state value safely. Handles `null`, immutable primitives/JDK value objects, `Revertable` containers and custom `Revertable` objects, `List`, `Map`, `Set`, primitive and object arrays, `Transform2D`, and `Serializable` objects. Non-`Serializable` custom POJOs (including `@->{ ... }<<` classes) and objects whose serialization fails are preserved by reference without throwing. | `value`: source value (may be `null`) | deep-cloned value, or original reference for immutable / non-serializable POJOs | – |
| `static boolean deepEquals(Object a, Object b)` | Deep-compares two arbitrary state values, including array contents and nested collections. | `a`: first value (may be `null`)<br>`b`: second value (may be `null`) | `true` if both values are structurally equal | – |

## `RevertableStateStore`

```text
class RevertableStateStore implements StateStore
```

Deterministic transactional `StateStore` backed by `RevertableMap` with full rollback, roll-forward trail preservation, diverging-branch trimming, `HistoryLog` checkpoint jump-back, and `blockRollback()` point-of-no-return barriers. Runtime execution snapshots are handled as opaque `Object` values via optional `setRuntimeHooks(Supplier, Consumer)` callbacks so `de.swfdtf.state` stays decoupled from `de.swfdtf.parser`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_ROLLBACK_DEPTH` | `int` | `200` | Default maximum number of retained rollback checkpoints. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RevertableStateStore()` | Creates an empty `RevertableStateStore` with no recorded checkpoints. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setRuntimeHooks(Supplier<Object> snapshotter, Consumer<Object> restorer)` | Attaches optional runtime snapshot capture and restore hooks (typically wired to `ScriptRuntime::snapshotExecution` and `ScriptRuntime::restoreExecution`). | `snapshotter`: supplier producing a runtime execution snapshot (may be `null`)<br>`restorer`: consumer restoring a previously captured runtime snapshot (may be `null`) | – | – |
| `long recordCheckpoint(String summary)` | Captures a checkpoint using the registered runtime snapshot hook (if any) and the given summary. | `summary`: descriptive label for this checkpoint (nullable) | unique checkpoint ID | – |
| `long recordCheckpoint(Object runtimeSnapshot, String summary)` | Captures a checkpoint with an explicit runtime snapshot and summary. If the store was previously rolled back and future checkpoints exist ahead of the cursor: advancing cleanly with an identical variable state, runtime snapshot, summary, and barrier flag preserves the existing roll-forward trail; any diverging state or branch trims invalidated future checkpoints before appending the new checkpoint. | `runtimeSnapshot`: explicit runtime execution snapshot (nullable)<br>`summary`: descriptive label for this checkpoint (nullable) | unique checkpoint ID | – |
| `int getMaxRollbackDepth()` | Returns the configured maximum number of retained rollback checkpoints. | – | maximum retained checkpoint depth (`>= 1`) | – |
| `void setMaxRollbackDepth(int maxRollbackDepth)` | Sets the maximum number of retained rollback checkpoints, immediately evicting the oldest checkpoints if the current buffer exceeds `maxRollbackDepth`. | `maxRollbackDepth`: maximum checkpoint depth (`>= 1`) | – | – |
| `boolean canRollback()` | Returns whether stepping back one checkpoint is permitted without crossing a `blockRollback()` barrier. | – | `true` if `rollback()` will succeed | – |
| `boolean rollback()` | Rolls back variables and runtime state to the immediately preceding checkpoint, unless blocked by a `blockRollback()` barrier or already at the earliest checkpoint. | – | `true` if rollback succeeded, `false` if blocked or unavailable | – |
| `boolean canRollForward()` | Returns whether stepping forward along an intact roll-forward trail is available. | – | `true` if `rollForward()` will succeed | – |
| `boolean rollForward()` | Steps forward one checkpoint along the preserved roll-forward trail and restores its state. | – | `true` if roll-forward succeeded, `false` if at the latest checkpoint | – |
| `boolean jumpToCheckpoint(long checkpointId)` | Jumps directly to the checkpoint identified by `checkpointId` (for example, from a `HistoryLog` jump-back action), refusing if the path backward would cross any `blockRollback()` barrier. | `checkpointId`: target checkpoint ID | `true` if the checkpoint was found and restored, `false` if not found or blocked | – |
| `RevertableStateStore.Checkpoint getCurrentCheckpoint()` | Returns the checkpoint at the current cursor position, or `null` if no checkpoints exist. | – | active `Checkpoint` or `null` | – |
| `List<RevertableStateStore.Checkpoint> getCheckpoints()` | Returns an immutable copy of all checkpoints currently stored on the timeline. | – | ordered list of checkpoints | – |
| `int getCursorIndex()` | Returns the 0-based index of the current checkpoint, or `-1` when empty. | – | cursor index | – |
| `void clearCheckpoints()` | Clears the recorded checkpoint history without clearing current variable values. | – | – | – |
| `void set(String key, Object value)` | – | `key`<br>`value` | – | – |
| `Object get(String key)` | – | `key` | – | – |
| `Object getOrDefault(String key, Object defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `String getString(String key, String defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `int getInt(String key, int defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `double getDouble(String key, double defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean getBoolean(String key, boolean defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean has(String key)` | – | `key` | – | – |
| `Object remove(String key)` | – | `key` | – | – |
| `Set<String> keys()` | – | – | – | – |
| `Map<String, Object> snapshotMap()` | – | – | – | – |
| `void restoreMap(Map<String, Object> snapshot)` | – | `snapshot` | – | – |
| `void blockRollback()` | – | – | – | – |
| `boolean isRollbackBlocked()` | – | – | – | – |
| `void clear()` | – | – | – | – |

## `RevertableStateStore.Checkpoint`

```text
static final record RevertableStateStore.Checkpoint
```

Immutable snapshot checkpoint capturing variable state and optional runtime execution state.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | monotonically increasing unique checkpoint ID |
| `variablesSnapshot` | `Map<String, Object>` | deep-isolated snapshot of all `StateStore` variables |
| `runtimeSnapshot` | `Object` | optional deep-isolated runtime execution snapshot (nullable) |
| `summary` | `String` | human-readable checkpoint summary (e.g., dialogue preview or label) |
| `rollbackBarrierBefore` | `boolean` | `true` if `blockRollback()` was triggered prior to recording this checkpoint, blocking rollback past it |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Checkpoint(long id, Map<String, Object> variablesSnapshot, Object runtimeSnapshot, String summary, boolean rollbackBarrierBefore)` | Creates a defensive immutable copy of the variable snapshot map. | `id`<br>`variablesSnapshot`<br>`runtimeSnapshot`<br>`summary`<br>`rollbackBarrierBefore` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `Map<String, Object> variablesSnapshot()` | – | – | – | – |
| `Object runtimeSnapshot()` | – | – | – | – |
| `String summary()` | – | – | – | – |
| `boolean rollbackBarrierBefore()` | – | – | – | – |

## `RgaSequence`

```text
final class RgaSequence<T>
```

Replicated Growable Array für geordnete Listen wie Wegpunkte und Splines (`#1221`). Elemente werden relativ zu ihrem Vorgänger eingefügt; gleichzeitige Einfügungen am selben Ort sortieren sich nach Stempel, sodass alle Repliken dieselbe Reihenfolge erhalten. Gelöschte Elemente bleiben als Grabsteine erhalten. Operationen, deren Abhängigkeit (Vorgänger oder Ziel) noch fehlt, werden zwischengespeichert und nachgeholt; das Ergebnis hängt damit nicht von der Reihenfolge der Lieferung ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RgaSequence(String replica)` | Erstellt eine leere Sequenz für eine Replik. | `replica`: eindeutige Replik-Kennung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RgaSequence.Op<T> insertAfter(RgaSequence.Id after, T value)` | Fügt lokal hinter einem Element ein; `head()` bezeichnet den Anfang. | `after`: Kennung des Vorgängers<br>`value`: Wert (nicht `null`) | erzeugte Operation zum Versand an andere Repliken | – |
| `RgaSequence.Op<T> delete(RgaSequence.Id id)` | Löscht lokal ein Element. | `id`: Kennung des Elements | erzeugte Operation zum Versand an andere Repliken | – |
| `static RgaSequence.Id head()` | Liefert die Kennung des Sequenzanfangs für Einfügungen am Anfang. | – | Anfangs-Kennung | – |
| `void apply(RgaSequence.Op<T> op)` | Spielt eine Operation einer anderen Replik ein. Fehlt eine Abhängigkeit, wird sie zurückgehalten. | `op`: Operation | – | – |
| `List<T> values()` | Liefert die sichtbaren Werte in Reihenfolge (ohne Grabsteine). | – | Werte | – |
| `List<RgaSequence.Id> ids()` | Liefert die Kennungen der sichtbaren Elemente in Reihenfolge. | – | Kennungen | – |
| `int pendingCount()` | Liefert die Anzahl noch nicht anwendbarer Operationen. | – | Anzahl wartender Operationen | – |

## `RgaSequence.Id`

```text
static final record RgaSequence.Id implements Comparable<RgaSequence.Id>
```

Eindeutige Element-Kennung: Lamport-Zähler und Replik-Kennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `counter` | `long` | Lamport-Zähler |
| `replica` | `String` | Replik-Kennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Id(long counter, String replica)` | – | `counter`<br>`replica` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(RgaSequence.Id other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long counter()` | – | – | – | – |
| `String replica()` | – | – | – | – |

## `RgaSequence.Op`

```text
static final record RgaSequence.Op<T>
```

Operation für den Austausch zwischen Repliken. Bei einer Einfügung ist `after` der Vorgänger, bei einer Löschung ist `id` das gelöschte Element.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `RgaSequence.Id` | Kennung des eingefügten bzw. gelöschten Elements |
| `after` | `RgaSequence.Id` | Kennung des Vorgängers (bei Einfügung) |
| `value` | `T` | eingefügter Wert (bei Einfügung) |
| `delete` | `boolean` | `true` für eine Löschung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Op(RgaSequence.Id id, RgaSequence.Id after, T value, boolean delete)` | – | `id`<br>`after`<br>`value`<br>`delete` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `RgaSequence.Id id()` | – | – | – | – |
| `RgaSequence.Id after()` | – | – | – | – |
| `T value()` | – | – | – | – |
| `boolean delete()` | – | – | – | – |

## `RollbackAudioCrossfader`

```text
final class RollbackAudioCrossfader
```

Crossfades voice or music when the timeline jumps, with a Hann window shorter than 25 ms (`#2316`). Every output sample is a weighted mean of two earlier samples, so no jump can push it above the source peaks.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackAudioCrossfader(int sampleRate, int millis)` | Creates a crossfader. | `sampleRate`: samples per second<br>`millis`: fade length, 1 to 24 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long sampleOffset(long tick, int ticksPerSecond, int sampleRate)` | Sample position that belongs to a logic tick. | `tick`: tick since the start of the voice or track<br>`ticksPerSecond`: logic rate<br>`sampleRate`: samples per second | sample index | – |
| `void jump(float[] samples, int offset)` | Continues at another place, also while an earlier fade still runs. | `samples`: mono samples of the target<br>`offset`: start index in them | – | – |
| `void render(float[] out)` | Produces the next samples; silence behind the end of the source. | `out`: receives the samples | – | – |

## `RollbackStateRing`

```text
final class RollbackStateRing
```

Rollback-Snapshot-Ringpuffer (`#5024`): hält die serialisierten Spielzustände der letzten `N` Ticks in einem einzigen Off-Heap-Puffer (`ByteBuffer#allocateDirect(int)`). Jeder Zustand wird in Seiten fester Größe („Komponenten“) zerlegt; Seiten, die sich gegenüber dem vorherigen Snapshot nicht geändert haben, werden per Referenzzähler geteilt (Copy-on-Write) statt kopiert. Speichern und Laden arbeiten mit absoluten Bulk-Kopien und allokieren nach der Konstruktion nichts mehr. Wird ein Tick gespeichert, der kleiner oder gleich dem neuesten gespeicherten Tick ist (Resimulation nach einem Rollback), verwirft der Ring zuvor alle Snapshots ab diesem Tick. Ist der Ring voll, wird der älteste verdrängt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PAGE_SIZE` | `int` | `4096` | Standard-Seitengröße in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackStateRing(int capacity, int maxStateBytes)` | Erzeugt einen Ring mit Standard-Seitengröße. | `capacity`: Anzahl gehaltener Ticks<br>`maxStateBytes`: maximale Zustandsgröße in Bytes | – |
| `RollbackStateRing(int capacity, int maxStateBytes, int pageSize)` | Erzeugt einen Ring. | `capacity`: Anzahl gehaltener Ticks (mindestens 1)<br>`maxStateBytes`: maximale Zustandsgröße in Bytes (mindestens 1)<br>`pageSize`: Seitengröße in Bytes (Vielfaches von 8) | `IllegalArgumentException`: bei ungültigen Parametern oder zu großem Pool |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void save(long tick, ByteBuffer state)` | Speichert den Zustand eines Ticks aus `[position, limit)` von `state`; die Position bleibt unverändert. | `tick`: Tick<br>`state`: Quellpuffer (heap oder direct) | – | `IllegalArgumentException`: wenn der Zustand größer als `maxStateBytes` ist |
| `int load(long tick, ByteBuffer dst)` | Lädt den Zustand eines Ticks an die aktuelle Position von `dst` und rückt diese um die Länge vor. | `tick`: Tick<br>`dst`: Zielpuffer mit ausreichend freiem Platz | Länge in Bytes oder `-1`, wenn der Tick nicht (mehr) gespeichert ist | – |
| `boolean contains(long tick)` | Prüft, ob ein Tick gespeichert ist. | `tick`: Tick | `true`, wenn vorhanden | – |
| `int length(long tick)` | Länge des gespeicherten Zustands eines Ticks. | `tick`: Tick | Länge oder `-1` | – |
| `long oldestTick()` | Ältester gespeicherter Tick. | – | Tick oder `Long#MIN_VALUE`, wenn leer | – |
| `long newestTick()` | Neuester gespeicherter Tick. | – | Tick oder `Long#MIN_VALUE`, wenn leer | – |
| `void clear()` | Verwirft alle Snapshots. | – | – | – |
| `int size()` | Anzahl gespeicherter Ticks. | – | Anzahl | – |
| `int capacity()` | Maximale Anzahl gespeicherter Ticks. | – | Kapazität | – |
| `int pageSize()` | Seitengröße in Bytes. | – | Seitengröße | – |
| `int freePages()` | Anzahl freier Seiten im Off-Heap-Pool. | – | freie Seiten | – |
| `int poolBytes()` | Gesamtgröße des Off-Heap-Pools in Bytes. | – | Bytes | – |
| `int lastSaveCopiedPages()` | Seiten, die beim letzten `save(long, ByteBuffer)` kopiert wurden. | – | kopierte Seiten | – |
| `long pagesCopied()` | Insgesamt kopierte Seiten. | – | Anzahl | – |
| `long pagesShared()` | Insgesamt per Copy-on-Write geteilte Seiten. | – | Anzahl | – |

## `Romanizer`

```text
final class Romanizer
```

Lesespur in lateinischer Schrift für Lernende (`#2767`): Kana nach Hepburn, Hangul Silbe für Silbe nach der Revidierten Romanisierung (ohne Lautangleichung). Wortgrenzen kommen aus den Leerzeichen des Skripts und der Interpunktion; Kanji bleiben stehen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean applies(String text)` | Ob der Text Kana oder Hangul enthält. | `text`: Text | `true`, wenn es etwas zu umschreiben gibt | – |
| `static String romanize(String text)` | Umschreibt Kana und Hangul. | `text`: Dialogzeile | Lesespur; leer, wenn nichts umzuschreiben ist | – |

## `RouteCompletionCalculator`

```text
final class RouteCompletionCalculator
```

Completion of a story as the share of reachable choice edges that were taken (`#2269`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double percent(Set<TimelineNode.ChoiceEdge> reachable, Set<TimelineNode.ChoiceEdge> visited)` | Discovery percentage with one decimal, rounded down, so 100.0 means nothing is missing. | `reachable`: every reachable choice edge of the project<br>`visited`: edges taken at least once; unknown edges are ignored | 0.0 to 100.0; 100.0 for a project without choices | – |

## `SaveBundleIntegrityScrubber`

```text
final class SaveBundleIntegrityScrubber
```

Checks stored chunk files against their BLAKE3 hashes and restores damaged ones (`#2352`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SaveBundleIntegrityScrubber.Restorer backupFiles()` | The default source: the file next to it with the suffix `.bak`. | – | restorer | – |
| `static SaveBundleIntegrityScrubber.Report scrub(Map<Path, ContentHash> expected, SaveBundleIntegrityScrubber.Restorer restorer)` | Verifies all files. Run from an idle thread. | `expected`: hash per file<br>`restorer`: source of good copies | report | `IOException`: on write errors |

## `SaveBundleIntegrityScrubber.Report`

```text
static final record SaveBundleIntegrityScrubber.Report
```

Result of one pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `restored` | `List<Path>` | files repaired |
| `lost` | `List<Path>` | damaged or missing files without a good copy |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<Path> restored, List<Path> lost)` | – | `restored`<br>`lost` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Path> restored()` | – | – | – | – |
| `List<Path> lost()` | – | – | – | – |

## `SaveBundleIntegrityScrubber.Restorer`

```text
static interface SaveBundleIntegrityScrubber.Restorer
```

Source of a good copy, for example the `.bak` file or the cloud.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] fetch(Path file)` | Fetches a copy. | `file`: damaged file | content, or `null` if none is available | `IOException`: on read errors |

## `SaveInspectorDecryptionCli`

```text
final class SaveInspectorDecryptionCli
```

Decrypts a `SealedSaveEnvelope` for bug analysis (`#2287`). Usage: `decrypt --key-file <file> [--format json] <save>`. The key file holds a `RecoveryKeyCode`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `USAGE` | `int` | `64` | Wrong arguments (`EX_USAGE`). |
| `DATA_ERROR` | `int` | `65` | Manipulated or unreadable data (`EX_DATAERR`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Command line without `System.exit`. | `args`: arguments<br>`out`: JSON output<br>`err`: error output | exit code | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `SaveManager`

```text
final class SaveManager
```

Tier 2 save/load manager persisting `SaveSlotData` as atomic GZIP-compressed JSON files (`saves/<slotId>.ksav`) with embedded LWJGL-STB PNG thumbnails and reflective custom `@->{ ... }<<` class serialization via `SaveValueCodec`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAVE_EXTENSION` | `String` | `".ksav"` | File extension for KAGAYAKI save slot files. |
| `BACKUP_EXTENSION` | `String` | `".bak"` | Backup suffix appended to save slot files when creating safety backups on overwrite. |
| `QUICK_SAVE_SLOT` | `String` | `"quick"` | Reserved slot ID for Quick-Save / Quick-Load. |
| `AUTO_SAVE_PREFIX` | `String` | `"auto_"` | Prefix for rotating Auto-Save slots (`auto_1`..`auto_3`). |
| `DEFAULT_AUTO_SAVE_SLOTS` | `int` | `3` | Number of rotating Auto-Save slots maintained by `autoSave(SaveSlotData)`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveManager(Path savesDir)` | Creates a `SaveManager` targeting `savesDir` with `{@value #DEFAULT_AUTO_SAVE_SLOTS}` rotating auto-save slots. | `savesDir`: directory storing `.ksav` files (must not be `null`) | – |
| `SaveManager(Path savesDir, int autoSaveSlotCount)` | Creates a `SaveManager` targeting `savesDir` with a configurable number of rotating auto-save slots. | `savesDir`: directory storing `.ksav` files (must not be `null`)<br>`autoSaveSlotCount`: number of rotating auto-save slots (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encodeRgbaToPng(int width, int height, byte[] rgbaBytes)` | Encodes tightly packed top-to-bottom straight RGBA8 pixel bytes into an in-memory PNG byte array using LWJGL `STBImageWrite#stbi_write_png_to_func` (without temporary files or `java.awt`). | `width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`rgbaBytes`: tightly packed RGBA8 pixels (`4 * width * height` bytes) | encoded PNG bytes | – |
| `static byte[] encodeRgbaToPng(int width, int height, byte[] rgbaBytes, boolean flipVertically)` | Encodes tightly packed RGBA8 pixel bytes into an in-memory PNG byte array using LWJGL `STBImageWrite#stbi_write_png_to_func`, optionally flipping rows vertically (useful for bottom-up OpenGL pixel buffers). | `width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`rgbaBytes`: tightly packed RGBA8 pixels (`4 * width * height` bytes)<br>`flipVertically`: `true` to flip image vertically during encoding | encoded PNG bytes | – |
| `static String slotIdForPage(int pageIndex, int slotIndexInPage, int slotsPerPage)` | Computes the canonical 1-based slot identifier for a paginated slot grid (e.g., page `0`, index `0` with `6` slots/page returns `"slot_1"`). | `pageIndex`: 0-based page index (`>= 0`)<br>`slotIndexInPage`: 0-based index within the page (`0 <= idx < slotsPerPage`)<br>`slotsPerPage`: number of slots per page (`> 0`) | canonical slot ID (`"slot_<n>"`) | – |
| `void saveSlot(String slotId, String customName, SaveSlotData data)` | Saves `data` to `savesDir/<slotId>.ksav` atomically, updating slot ID and custom name in the persisted `SaveMetadata`. | `slotId`: target slot identifier (must not be `null` or contain path separators)<br>`customName`: optional custom save name overriding metadata name (may be `null`)<br>`data`: save slot payload (must not be `null`) | – | `IOException`: if serialization or atomic file writing fails |
| `void saveSlot(String slotId, SaveSlotData data)` | Saves `data` to `savesDir/<slotId>.ksav`, preserving any existing custom name in `data.metadata()`. | `slotId`: target slot identifier<br>`data`: save slot payload | – | `IOException`: if writing fails |
| `SaveSlotData loadSlot(String slotId)` | Loads a full `SaveSlotData` snapshot from `savesDir/<slotId>.ksav` using the default context/application classloader. | `slotId`: slot identifier | loaded `SaveSlotData` | `IOException`: if the slot does not exist, is corrupt, or custom class reconstruction fails |
| `SaveSlotData loadSlot(String slotId, ClassLoader optionalUserClassLoader)` | Loads a full `SaveSlotData` snapshot from `savesDir/<slotId>.ksav`, resolving custom `@->{ ... }<<` `VJavaUserTypes` classes via `optionalUserClassLoader`. | `slotId`: slot identifier<br>`optionalUserClassLoader`: optional classloader containing compiled user types (nullable) | loaded `SaveSlotData` | `IOException`: if the slot does not exist, is corrupt, or custom class reconstruction fails |
| `Optional<SaveSlotData.SaveMetadata> readSlotMetadata(String slotId)` | Reads only the `SaveMetadata` header (including PNG thumbnail bytes) for `slotId`, avoiding deserialization of custom variable classes. | `slotId`: slot identifier | metadata if the slot exists, or `Optional#empty()` if missing | `IOException`: if the slot file exists but is corrupt or unreadable |
| `List<SaveSlotData.SaveMetadata> listPageSlots(int pageIndex, int slotsPerPage)` | Lists metadata for existing 1-based slots on `pageIndex` (e.g., page `0` with `6` slots checks `slot_1`..`slot_6` in ascending order). | `pageIndex`: 0-based page index (`>= 0`)<br>`slotsPerPage`: number of slots per page (`> 0`) | immutable list of metadata for existing slots on that page | `IOException`: if an existing slot file on that page is corrupt or unreadable |
| `void quickSave(SaveSlotData data)` | Saves to the dedicated Quick-Save slot (`"quick"`). | `data`: save slot payload | – | `IOException`: if saving fails |
| `SaveSlotData quickLoad(ClassLoader optionalUserClassLoader)` | Loads the Quick-Save slot (`"quick"`) using `optionalUserClassLoader`. | `optionalUserClassLoader`: optional classloader for custom user types (nullable) | loaded `SaveSlotData` | `IOException`: if the quick-save does not exist or cannot be loaded |
| `SaveSlotData quickLoad()` | Loads the Quick-Save slot (`"quick"`) using the default classloader. | – | loaded `SaveSlotData` | `IOException`: if the quick-save does not exist or cannot be loaded |
| `String autoSave(SaveSlotData data)` | Saves to rotating Auto-Save slots (`"auto_1"`..`"auto_<count>"`) and returns the chosen slot identifier. | `data`: save slot payload | slot identifier written (e.g., `"auto_1"`) | `IOException`: if saving fails |
| `boolean deleteSlot(String slotId)` | Deletes a save slot file if it exists. | `slotId`: slot identifier | `true` if the slot existed and was deleted, `false` if it did not exist | `IOException`: if deletion fails |
| `boolean slotExists(String slotId)` | Checks whether a save slot file currently exists on disk. | `slotId`: slot identifier | `true` if `savesDir/<slotId>.ksav` exists as a regular file | – |
| `Path getSavesDir()` | Returns the normalized saves directory path. | – | normalized saves directory path | – |
| `int getAutoSaveSlotCount()` | Returns the configured rotating auto-save slot count. | – | configured rotating auto-save slot count | – |

## `SaveMigrationDryRunCli`

```text
final class SaveMigrationDryRunCli
```

Tries the schema migration on a folder of player saves without changing any of them (`#2346`). Command line: `migrate --dry-run <dir>`; the game's `SaveMigrationStep`s are found with `ServiceLoader`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(String[] args, SaveMigrationService migration, PrintStream out)` | Command line without `System.exit`. | `args`: see class description<br>`migration`: registered migration steps<br>`out`: report: one line per broken save, then PASS and FAIL counts per schema version | 0 all pass, 1 at least one fails, 2 wrong usage | – |
| `static void main(String[] args)` | Process entry. | `args`: see class description | – | – |

## `SaveMigrationService`

```text
final class SaveMigrationService
```

Orchestrates ordered, validated schema migrations across `SaveMigrationStep`s for `SaveSlotData` snapshots, tracking version and migration trail metadata cleanly.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BASE_VERSION` | `int` | `1` | Default base version assumed for unversioned `SaveSlotData` snapshots. |
| `VERSION_VARIABLE_KEY` | `String` | `"__saveVersion"` | Variable key storing the integer save schema version inside `SaveSlotData#variables()`. |
| `MIGRATION_TRAIL_KEY` | `String` | `"__migrationTrail"` | Variable key storing the ordered list of executed migration transitions (e.g., `"1->2"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveMigrationService()` | Creates a `SaveMigrationService` with `DEFAULT_BASE_VERSION`. | – | – |
| `SaveMigrationService(int baseVersion)` | Creates a `SaveMigrationService` with a custom base version for unversioned saves. | `baseVersion`: default schema version when none is explicitly embedded (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SaveMigrationService registerStep(SaveMigrationStep step)` | Registers a `SaveMigrationStep` into the migration pipeline. | `step`: migration step to register (must not be `null`) | this service for fluent registration | – |
| `SaveMigrationService registerSteps(Collection<? extends SaveMigrationStep> steps)` | Registers all provided `SaveMigrationStep` instances. | `steps`: collection of steps to register (must not be `null`) | this service for fluent registration | – |
| `void validateChain()` | Validates that all registered migration steps form a gap-free contiguous chain. | – | – | `IllegalStateException`: if a gap or discontinuity exists between registered steps |
| `boolean isChainValid()` | Returns whether the currently registered steps form a valid contiguous chain. | – | `true` if valid, `false` if broken | – |
| `int getTargetVersion()` | Returns the latest target version reachable by this migration pipeline. | – | highest `toVersion()` among registered steps, or base version if none are registered | – |
| `List<SaveMigrationStep> getSteps()` | Returns an unmodifiable list of registered steps sorted by `fromVersion()` ascending. | – | immutable sorted list of migration steps | – |
| `int detectVersion(SaveSlotData input)` | Detects the schema version of `input` from `VERSION_VARIABLE_KEY`, numeric `SaveMetadata#gameVersion()`, or falls back to this service's base version. | `input`: save slot snapshot (must not be `null`) | detected save schema version | – |
| `static SaveSlotData withVersion(SaveSlotData input, int version)` | Returns a copy of `input` tagged with `VERSION_VARIABLE_KEY` set to `version`. | `input`: source save slot snapshot (must not be `null`)<br>`version`: schema version (`>= 0`) | updated copy of `SaveSlotData` | – |
| `SaveSlotData migrateToLatest(SaveSlotData input)` | Migrates `input` sequentially through all applicable `SaveMigrationStep`s up to `getTargetVersion()`, recording the updated version and migration trail cleanly without mutating `input`. | `input`: source save slot snapshot (must not be `null`) | migrated `SaveSlotData` at `getTargetVersion()` | `IllegalStateException`: if the migration chain is invalid, `input` has a newer version than `getTargetVersion()`, or no path exists from `input`'s version |

## `SaveMigrationStep`

```text
interface SaveMigrationStep
```

Single deterministic version-to-version migration step transforming a `SaveSlotData` snapshot from `fromVersion()` to `toVersion()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int fromVersion()` | Returns the source save schema version accepted by this migration step. | – | source version (`>= 0`) | – |
| `int toVersion()` | Returns the target save schema version produced by this migration step. | – | target version (`> fromVersion()`) | – |
| `SaveSlotData migrate(SaveSlotData input)` | Migrates `input` from `fromVersion()` to `toVersion()` without mutating the caller's original state unexpectedly. | `input`: source save slot snapshot | migrated `SaveSlotData` | – |

## `SaveModCompatibility`

```text
final class SaveModCompatibility
```

Vergleicht die im Spielstand gespeicherte Mod-Liste mit den aktuell aktiven Mods (`#5850`). Liefert verständliche Warnungen mit Anzeigenamen; der Spielstand selbst wird nicht verändert. Ohne gespeicherte Mod-Liste (ältere Spielstände) wird nichts geprüft.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> warnings(List<SaveSlotData.SavedMod> saved, List<SaveSlotData.SavedMod> active)` | Prüft fehlende, abweichende und zusätzlich aktive Mods. | `saved`: Mod-Liste aus dem Spielstand<br>`active`: aktuell aktive Mods mit Version und Anzeigename | Warnungen in stabiler Reihenfolge (leer = kompatibel oder keine Liste gespeichert) | – |

## `SaveRecord`

```text
@interface SaveRecord
```

Markiert einen Java-Record als Save-Datentyp (`#2249`). `SchemaRegistryCompiler` erzeugt dafür zur Compile-Zeit einen reflektionsfreien `BinaryCodec`-Adapter `<Name>BinaryCodec` im selben Paket; jede Komponente braucht eine `FieldId`.

## `SaveRepository`

```text
interface SaveRepository
```

Storage SPI interface (without `I`-prefix) encapsulating raw save-slot byte persistence for filesystem, in-memory test, and sandboxed web/portable deployments (`#0571`, `#0587`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VALID_SLOT_ID` | `Pattern` | – | Validation regex preventing path traversal outside the save root. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String validateSlotId(String slotId)` | Validates a slot identifier, rejecting `null`, blanks, path separators, and `..` traversal sequences (`#0571`). | `slotId`: candidate slot identifier | validated slot identifier | – |
| `void write(String slotId, byte[] bytes)` | Persists encoded save bytes atomically for `slotId`, rotating previous bytes into backup storage when supported. | `slotId`: validated slot identifier<br>`bytes`: encoded payload bytes | – | `IOException`: if persistence fails |
| `Optional<byte[]> read(String slotId)` | Reads primary payload bytes for `slotId`. | `slotId`: validated slot identifier | payload bytes if present | `IOException`: if reading fails |
| `Optional<byte[]> readBackup(String slotId)` | Reads backup (`.bak`) bytes for `slotId` when primary recovery is required. | `slotId`: validated slot identifier | backup payload bytes if present | `IOException`: if reading fails |
| `boolean exists(String slotId)` | Returns whether a primary save payload exists for `slotId`. | `slotId`: validated slot identifier | `true` if the slot exists | `IOException`: if probing storage fails |
| `boolean delete(String slotId)` | Deletes primary (and optionally backup) payload for `slotId`. | `slotId`: validated slot identifier | `true` if an entry was removed | `IOException`: if deletion fails |
| `List<String> listSlotIds()` | Lists all valid stored slot identifiers. | – | list of slot identifiers | `IOException`: if listing storage fails |

## `SaveRepository.FileSaveRepository`

```text
static final class SaveRepository.FileSaveRepository implements SaveRepository
```

Atomic local-disk `SaveRepository` using temp+fsync+atomic move, per-slot write locks (`#0588`), `.bak` rotation, and orphaned `.tmp` cleanup (`#0535`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileSaveRepository(Path rootDir)` | Creates a `FileSaveRepository` rooted at `rootDir`. | `rootDir`: directory storing `.ksav` and `.bak` files | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int cleanupOrphanedTempFiles(Path savesDir)` | Deletes orphaned `.tmp` fragments in `savesDir` while keeping valid save, JSON, and `.bak` files untouched (`#0535`). | `savesDir`: saves directory to sweep | count of removed orphaned `.tmp` files | `IOException`: if directory iteration fails |
| `void write(String slotId, byte[] bytes)` | – | `slotId`<br>`bytes` | – | `IOException` |
| `Optional<byte[]> read(String slotId)` | – | `slotId` | – | `IOException` |
| `Optional<byte[]> readBackup(String slotId)` | – | `slotId` | – | `IOException` |
| `boolean exists(String slotId)` | – | `slotId` | – | – |
| `boolean delete(String slotId)` | – | `slotId` | – | `IOException` |
| `List<String> listSlotIds()` | – | – | – | `IOException` |

## `SaveRepository.InMemorySaveRepository`

```text
static final class SaveRepository.InMemorySaveRepository implements SaveRepository
```

Pure RAM `SaveRepository` implementation for fast zero-I/O unit tests and sandboxes (`#0587`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemorySaveRepository()` | Creates an empty `InMemorySaveRepository`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(String slotId, byte[] bytes)` | – | `slotId`<br>`bytes` | – | – |
| `Optional<byte[]> read(String slotId)` | – | `slotId` | – | – |
| `Optional<byte[]> readBackup(String slotId)` | – | `slotId` | – | – |
| `boolean exists(String slotId)` | – | `slotId` | – | – |
| `boolean delete(String slotId)` | – | `slotId` | – | – |
| `List<String> listSlotIds()` | – | – | – | – |

## `SaveRunArchiver`

```text
final class SaveRunArchiver
```

Moves a finished run into a compressed `.varchive` and brings it back on demand (`#2387`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void archive(Path run, Path archive)` | Packs the files of a run and removes the originals once the archive is complete. | `run`: directory with the files of one run, no subdirectories<br>`archive`: target file | – | `IOException`: on file errors |
| `static void restore(Path archive, Path run)` | Unpacks an archive; it stays in place. | `archive`: `.varchive`<br>`run`: target directory | – | `IOException`: on file errors or an entry that is not a plain file name |

## `SaveSizeAnomalyGuard`

```text
final class SaveSizeAnomalyGuard
```

Warns about runaway state growth while there is still memory left (`#2340`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE` | `String` | `"KSTATE042"` | Diagnostic code of the warnings. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSizeAnomalyGuard(int maxKeys, int maxElements, long maxBytes)` | Creates a guard. | `maxKeys`: allowed number of keys<br>`maxElements`: allowed entries per list or map<br>`maxBytes`: allowed encoded size | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> check(Map<String, ?> state, long encodedBytes)` | Checks the state of one save tick. Costs one look per key. | `state`: live state<br>`encodedBytes`: size of the last encoded payload | warnings, empty if within limits | – |

## `SaveSlotBadges`

```text
final class SaveSlotBadges
```

Player badges such as stickers, route icons or a favourite star, stored in the authenticated metadata of a `SealedSaveEnvelope`, so that they travel with the file (`#2391`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(Set<String> badges)` | Encodes badges. | `badges`: badge ids without line breaks | metadata bytes | – |
| `static Set<String> peek(byte[] file)` | Reads the badges of a sealed file without the key. Only `SealedSaveEnvelope#open` proves them unchanged. | `file`: sealed save | badge ids | `SealedSaveEnvelope.OpenException`: if the file is damaged |

## `SaveSlotData`

```text
final record SaveSlotData
```

Immutable save-slot model persisted as GZIP-compressed JSON (`.ksav`) by `SaveManager`. Stores slot metadata (including PNG thumbnail bytes), deep variable state, decoupled script execution coordinates/stage snapshot, dialogue history entries, and optional voice playback bookmark offset without importing `de.swfdtf.parser`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `metadata` | `SaveSlotData.SaveMetadata` | save-slot header metadata and optional PNG thumbnail |
| `variables` | `Map<String, Object>` | saved `StateStore` variable map |
| `scriptPosition` | `SaveSlotData.SavedScriptPosition` | saved script execution coordinates and `SceneController.StageSnapshot` |
| `historyEntries` | `List<HistoryLog.HistoryEntry>` | saved dialogue backlog entries |
| `voiceBookmark` | `SaveSlotData.SavedVoiceBookmark` | optional active voice bookmark state (nullable) |
| `activeMods` | `List<SaveSlotData.SavedMod>` | Mods, die beim Speichern aktiv waren (nullable, `#5850`) |
| `journal` | `String` | Notizblock des Spielers als JSON, leer wenn keiner (`#1972`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries, SaveSlotData.SavedVoiceBookmark voiceBookmark)` | Konstruktor ohne Mod-Liste (vor `#5850` gespeicherte Daten). | `metadata`: save-slot header metadata<br>`variables`: saved variable map<br>`scriptPosition`: saved script execution coordinates<br>`historyEntries`: saved dialogue history entries<br>`voiceBookmark`: optional active voice bookmark state (nullable) | – |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries, SaveSlotData.SavedVoiceBookmark voiceBookmark, List<SaveSlotData.SavedMod> activeMods)` | Snapshot ohne Notizblock. | `metadata`: Kopfdaten<br>`variables`: Spielvariablen<br>`scriptPosition`: Skriptstand<br>`historyEntries`: Verlauf<br>`voiceBookmark`: Sprachaufnahme<br>`activeMods`: aktive Mods | – |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries)` | Backwards-compatible 4-argument constructor without a voice bookmark. | `metadata`: save-slot header metadata<br>`variables`: saved variable map<br>`scriptPosition`: saved script execution coordinates<br>`historyEntries`: saved dialogue history entries | – |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries, SaveSlotData.SavedVoiceBookmark voiceBookmark, List<SaveSlotData.SavedMod> activeMods, String journal)` | Defensively normalizes variable, history and mod collections. | `metadata`<br>`variables`<br>`scriptPosition`<br>`historyEntries`<br>`voiceBookmark`<br>`activeMods`<br>`journal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SaveSlotData withMetadata(SaveSlotData.SaveMetadata updatedMetadata)` | Returns a copy of this save slot with replaced `SaveMetadata`. | `updatedMetadata`: replacement metadata | updated `SaveSlotData` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SaveSlotData.SaveMetadata metadata()` | – | – | – | – |
| `Map<String, Object> variables()` | – | – | – | – |
| `SaveSlotData.SavedScriptPosition scriptPosition()` | – | – | – | – |
| `List<HistoryLog.HistoryEntry> historyEntries()` | – | – | – | – |
| `SaveSlotData.SavedVoiceBookmark voiceBookmark()` | – | – | – | – |
| `List<SaveSlotData.SavedMod> activeMods()` | – | – | – | – |
| `String journal()` | – | – | – | – |

## `SaveSlotData.SavedMod`

```text
static final record SaveSlotData.SavedMod
```

Mod, der beim Speichern aktiv war (`#5850`). Der Anzeigename steht im Spielstand, damit eine Warnung auch dann einen lesbaren Namen nennen kann, wenn der Mod nicht mehr installiert ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Mod-ID |
| `version` | `String` | Version, z. B. `1.2.0` |
| `name` | `String` | Anzeigename aus dem Manifest |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedMod(String id, String version, String name)` | – | `id`<br>`version`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String name()` | – | – | – | – |
