# KAGAYAKI Save & Preferences JSON Schema

Dieses Dokument beschreibt die JSON-Struktur für Spielstände (`.ksav`) und Einstellungen (`preferences.json`) zur Verwendung in Save-Editoren, Migrations-Pipelines und externen Tools.

## 1. Dateiformat der Spielstände

* Eine `.ksav`-Datei ist **GZIP-komprimiertes UTF-8-JSON**. Unkomprimiertes JSON wird nicht gelesen.
* Ablage: `saves/<slotId>.ksav`. Vor dem Überschreiben wird der bisherige Stand nach `<slotId>.ksav.bak` kopiert; ist die Hauptdatei defekt oder fehlt sie, lädt `SaveManager` die Sicherung.
* Geschrieben wird atomar (temporäre Datei, `fsync`, Umbenennen).
* Slot-IDs: `[A-Za-z0-9][A-Za-z0-9._-]{0,127}` ohne `..`. Reserviert sind `quick` und `auto_1` bis `auto_3`; die Seiten des Save/Load-Bildschirms verwenden `slot_<n>`.

## 2. `SaveSlotData` Schema

| Feld | Typ | Pflicht | Beschreibung |
| :--- | :--- | :--- | :--- |
| `formatVersion` | `integer` | Wird geschrieben | Version des Dateiformats, derzeit `1` |
| `metadata` | `SaveMetadata` | Ja | Slot-Header mit ID, Notiz, Zeitstempel, Spielzeit, Version und PNG-Thumbnail |
| `variables` | `object` | Ja | Typerhaltend serialisierte VN-Variablen (siehe Abschnitt 3) |
| `scriptPosition` | `SavedScriptPosition` | Ja | Laufzeitkoordinaten |
| `historyEntries` | `HistoryEntry[]` | Ja | Chronologischer Dialog-Backlog |
| `voiceBookmark` | `SavedVoiceBookmark` | Nein | Position in der laufenden Sprachaufnahme |
| `activeMods` | `SavedMod[]` | Nein | Aktive Mods beim Speichern; wird nur geschrieben, wenn die Liste nicht leer ist. Die Engine füllt das Feld derzeit nicht selbst |

### `SaveMetadata`
- `slotId` (`string`): Slot-ID
- `customName` (`string`): Benutzernotiz / Titel
- `savedAt` (`string`, UTC ISO-8601): Speicherzeitpunkt
- `currentLabel` (`string`): Aktives `.vjava`-Label
- `dialoguePreview` (`string`): Vorschautext des aktuellen Dialogs
- `playtimeSeconds` (`number`): Kumulierte Spielzeit in Sekunden
- `gameVersion` (`string`): Projektversion aus `project.vjava.json` (z. B. `"1.0.0"`)
- `thumbnailWidth` / `thumbnailHeight` (`integer`): Thumbnail-Auflösung in Pixeln
- `thumbnailPng` (`string`, Base64): PNG-Thumbnail (leer, wenn keines vorliegt)

### `SavedScriptPosition`
- `currentLabel` (`string`), `statementIndex` (`integer`)
- `callStack` (`SavedStackFrame[]`): je `labelName`, `statementIndex`, `isCallBoundary`
- `statusName` (`string`): Laufzeitstatus, z. B. `"WAITING_DIALOGUE"`
- `activeSpeakerId`, `activeSpeakerName`, `activeDialogueText` (`string`)
- `nvlMode` (`boolean`), `nvlLines` (`string[]`)
- `activeVoicePath` (`string`)
- `stageSnapshot` (`object`): `backgroundTag`, `backgroundAssetPath`, `backgroundTransform` und `activeSprites` (je Tag: `tag`, `attributes`, `positionName`, `assetPath`, `transform`)

### `HistoryEntry`
`entryId`, `checkpointId` (`integer`), `lineId`, `speakerName`, `speakerColorHex`, `text`, `voicePath` (`string`), `timestamp` (UTC ISO-8601).

### `SavedVoiceBookmark` und `SavedMod`
- `voiceBookmark`: `assetPath` (`string`), `offsetSeconds` (`number`, `>= 0`)
- `activeMods[]`: `id`, `version`, `name` (`string`)

## 3. Variablen

Zahlen, Zeichenketten, Wahrheitswerte, Listen und Maps werden als JSON abgelegt. Wo der Java-Typ sonst verloren ginge, ergänzt `SaveValueCodec` den Diskriminator `__ktype` (unter anderem für Zahltypen, Enums, Mengen, Arrays, `Instant`, `UUID`, `Transform2D`, `ColorMatrix4f` und `Rect2f`). Instanzen eigener Klassen aus `@->{ ... }<<`-Blöcken tragen `__vjavaClass` und `fields`.

### Besondere Schlüssel
- `__saveVersion` (`integer`): Schema-Version der Variablen (Basis `1`)
- `__migrationTrail` (`string[]`): Protokoll durchlaufener Migrationen (z. B. `["1->2"]`)

Beim Laden führt `ScriptSession` die am `SaveMigrationService` registrierten Migrationsschritte aus (`getSaveMigrationService().registerStep(...)`). Ohne registrierte Schritte bleiben die Daten unverändert.

## 4. `PreferencesState` Schema (`preferences.json`)

Klartext-JSON im Speicherordner. Beim Laden korrigiert `normalizeDefaults()` ungültige Werte.

### 4.1 Vom Spiel ausgewertet

| Feld | Typ | Wertebereich / Default | Beschreibung |
| :--- | :--- | :--- | :--- |
| `masterVolume`, `musicVolume`, `soundVolume`, `voiceVolume`, `ambientVolume` | `float` | `[0.0, 1.0]`; Default `1.0` / `0.8` / `0.9` / `1.0` / `0.7` | Lautstärken |
| `textSpeedCps` | `float` | `>= 0.0` (Default `40.0`) | Schreibmaschinen-Geschwindigkeit (`0` = sofort) |
| `autoForwardDelaySeconds` | `float` | `>= 0.0` (Default `2.5`) | Wartezeit im Auto-Modus |
| `skipUnread`, `skipAfterChoices` | `boolean` | Default `false` | Skip-Verhalten |
| `renderMode` | `string` | `"2D"` (Default) / `"3D"` | Render-Modus |
| `language` | `string` | Default `"deutsch"` | Lokalisierungssprache |
| `dialogueMode` | `string` | Default `"ADV"` (auch `"NVL"`, `"BUBBLE"`) | Dialogdarstellung |
| `selfVoicing` | `boolean` | Default `false` | Vorlesefunktion |
| `highContrastDyslexiaFont` | `boolean` | Default `false` | Legasthenie-freundliche Darstellung |
| `uiTextScale` | `float` | `> 0.0` (Default `1.0`) | Textskalierung |
| `gamepadDeadzone` | `float` | `[0.0, 0.95]` (Default `0.15`) | Totzone der Analogsticks |

### 4.2 Gespeichert, aber noch ohne Wirkung im Spiel

Diese Felder werden gelesen, begrenzt und geschrieben, die zugehörigen Funktionen sind jedoch noch nicht in Engine oder Studio eingebaut.

| Feld | Typ | Wertebereich / Default |
| :--- | :--- | :--- |
| `uiVolume` | `float` | `[0.0, 1.0]` (Default `0.9`) |
| `safezoneMarginPx` | `integer` | `[0, 64]` (Default `0`) |
| `textboxOpacity` | `float` | `[0.0, 1.0]` (Default `0.88`) |
| `lineSpacing` | `float` | `[1.0, 2.2]` (Default `1.25`) |
| `letterSpacing` | `float` | `[0.0, 8.0]` (Default `0.0`) |
| `displayGamma` | `float` | Default `1.0` |
| `cameraSensitivity` | `float` | `[0.2, 3.0]` (Default `1.0`) |
| `autoReadVoiceWaitSeconds` | `double` | `[0.0, 10.0]` (Default `0.75`) |
| `minClickIntervalMs` | `integer` | `[0, 80]` (Default `0`) |
| `accessibilityCursorStyle` | `string` | `"DEFAULT"` (Default) / `"LARGE_YELLOW"` / `"INVERTED"` |
| `textBackdropMode` | `string` | `"BOX"` (Default) / `"DARK_STRIP"` / `"NONE"` |
| `saveSlotSortMode` | `string` | `"LAST_SAVED"` (Default) / `"SLOT_NUMBER"` |
| `rightClickBehavior` | `string` | `"MENU"` (Default) / `"ROLLBACK"` |
| `autosaveOnQuit`, `stopVoiceOnAdvance`, `choiceNumberHotkeysEnabled`, `scrollWheelRollbackEnabled`, `hideCursorOnGamepad`, `textCharFadeInEnabled`, `sharedReadLinesAcrossLanguages` | `boolean` | Default `true` |
| `reduceMotion`, `monoAudio`, `muteOnFocusLoss`, `accessibilityAudioCues`, `safeLetterboxUltrawide`, `invertCameraY`, `touchControlsEnabled`, `simplifyHoldInputs`, `toggleSkipSprintMode`, `disableBackspaceTrigger`, `fullscreen` | `boolean` | Default `false` |

## 5. Regression-Fixture
Ein Beispiel-Spielstand (unkomprimiert, zur Ansicht) liegt unter `src/test/resources/saves/save_v1_0_0_fixture.json`.
