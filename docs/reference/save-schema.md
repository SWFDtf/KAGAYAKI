# Aufbau des Spielstands

Diese Seite beschreibt alle Dateien, die ein Spiel im Ordner `saves/` anlegt: Spielstände, dauerhafte Daten und Einstellungen. Sie ist für Werkzeuge gedacht, die Spielstände lesen oder umwandeln, und für die Fehlersuche. Warum der Aufbau so gewählt ist, steht unter [Persistenz und Sicherheit](../explanation/persistence-and-security.md).

## Dateien und Orte

| Datei | Inhalt | Format | Sicherung |
| :--- | :--- | :--- | :--- |
| `<projekt>/saves/<slotId>.ksav` | ein Spielstand | JSON in UTF-8, mit GZIP gepackt | `<slotId>.ksav.bak` |
| `<projekt>/saves/persistent.dat` | Daten für alle Spielstände | JSON in UTF-8, mit GZIP gepackt | keine |
| `<projekt>/saves/preferences.json` | Einstellungen des Spielers | lesbares JSON | keine |
| `<projekt>/saves/bubble_layouts.json` | verschobene Sprechblasen im Modus `BUBBLE` | lesbares JSON | keine |

Ein Slot ist ein Speicherplatz. Seine Id besteht aus 1 bis 128 Zeichen aus `A` bis `Z`, `a` bis `z`, `0` bis `9`, `.`, `_` und `-`. Sie beginnt mit einem Buchstaben oder einer Ziffer und enthält kein `..`.

| Slot-Id | Benutzt von |
| :--- | :--- |
| `quick` | Schnellspeichern |
| `auto_1`, `auto_2`, `auto_3` | Autosave, reihum |
| `slot_<n>` | Seiten im Speicherbildschirm |

Autosave speichert nach 300 Sekunden, nach 25 Dialogschritten oder beim Öffnen eines Menüs.

### Schreiben und Lesen

1. Die Engine schreibt in eine Datei `save-*.tmp` im selben Ordner und zwingt sie auf die Platte (`fsync`).
2. Der alte Stand wird nach `<slotId>.ksav.bak` kopiert.
3. Die neue Datei ersetzt die alte in einem Schritt.

Beim Laden nimmt die Engine die Hauptdatei. Fehlt sie oder ist sie beschädigt, nimmt sie die Sicherung. Eine verbotene Klasse im Spielstand löst eine `SecurityException` aus. Dann wird die Sicherung nicht versucht. Wird ein Slot gelöscht, verschwindet auch seine Sicherung. Unverpacktes JSON wird nicht gelesen.

So schaust du in einen Spielstand:

```text
gunzip -c saves/slot_1.ksav
```

## Spielstand

Felder ohne Wert fehlen im JSON. Zeiten sind ISO-8601 in UTC, zum Beispiel `2026-01-31T18:20:00Z`.

| Feld | Typ | Wann vorhanden | Bedeutung |
| :--- | :--- | :--- | :--- |
| `formatVersion` | Zahl | immer | Version des Dateiformats, heute `1`. Beim Laden wird sie nicht geprüft. |
| `metadata` | Objekt | immer | Kopf für die Slot-Anzeige |
| `variables` | Objekt | immer | Skriptvariablen, siehe [Variablen](#variablen) |
| `scriptPosition` | Objekt | immer | Stelle im Skript und Bühne |
| `historyEntries` | Liste | immer | Verlauf der Dialoge, höchstens 500 Einträge |
| `voiceBookmark` | Objekt | wenn eine Sprachaufnahme lief | Stelle in der Aufnahme |
| `activeMods` | Liste | wenn nicht leer | Mods beim Speichern. Die Engine füllt das Feld heute nicht. |

Gekürztes Beispiel:

```json
{
  "formatVersion": 1,
  "metadata": {
    "slotId": "slot_1", "customName": "Vor dem Tor", "savedAt": "2026-01-31T18:20:00Z",
    "currentLabel": "start", "dialoguePreview": "Hallo Welt.", "playtimeSeconds": 12.5,
    "gameVersion": "1.0.0", "thumbnailWidth": 0, "thumbnailHeight": 0, "thumbnailPng": ""
  },
  "variables": { "hp": 5, "liste": [1, 2], "__java.save": "{\"Kampf\":{\"hp\":95}}" },
  "scriptPosition": {
    "currentLabel": "start", "statementIndex": 3, "callStack": [],
    "statusName": "WAITING_DIALOGUE", "activeDialogueText": "Hallo Welt.",
    "nvlMode": false, "nvlLines": []
  },
  "historyEntries": [
    { "entryId": 1, "checkpointId": 1, "lineId": "main.vjava:6:fb6c384f",
      "text": "Hallo Welt.", "timestamp": "2026-01-31T18:19:58Z" }
  ]
}
```

### `metadata`

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `slotId` | Text | Slot-Id |
| `customName` | Text | Notiz des Spielers |
| `savedAt` | Text | Zeitpunkt des Speicherns |
| `currentLabel` | Text | Label |
| `dialoguePreview` | Text | Vorschau, höchstens 64 Zeichen, danach drei Punkte |
| `playtimeSeconds` | Zahl | Spielzeit in Sekunden |
| `gameVersion` | Text | `version` aus `project.vjava.json` |
| `thumbnailWidth`, `thumbnailHeight` | Zahl | Größe des Vorschaubilds in Pixeln |
| `thumbnailPng` | Text | Vorschaubild als PNG in Base64, leer ohne Bild |

### `scriptPosition`

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `currentLabel` | Text | Label |
| `statementIndex` | Zahl | Nummer der nächsten Anweisung im Label oder Block |
| `callStack` | Liste | offene Aufrufe und Blöcke, siehe unten |
| `statusName` | Text | ein Wert von [`ScriptRuntime.Status`](api/types-and-enums.md#scriptruntimestatus) oder `AWAITING` für ein offenes `await` |
| `activeSpeakerId` | Text | Kürzel der sprechenden Figur |
| `activeSpeakerName` | Text | angezeigter Name |
| `activeDialogueText` | Text | Text der laufenden Zeile |
| `nvlMode` | Wahrheitswert | ganzseitiger Text aktiv |
| `nvlLines` | Liste aus Text | Zeilen der NVL-Seite |
| `activeVoicePath` | Text | laufende Sprachaufnahme |
| `stageSnapshot` | Objekt | 2D-Bühne |
| `stage3d` | Objekt | 3D-Bühne |

Ein Eintrag in `callStack`:

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `labelName` | Text | Label des Aufrufers |
| `statementIndex` | Zahl | Anweisung, an der es weitergeht |
| `isCallBoundary` | Wahrheitswert | `true` bei `call`, `false` bei einem Block wie `if` oder `while` |
| `block` | Zahl | Nummer des Blocks im Label |
| `loopRemaining` | Zahl | übrige Durchläufe bei `repeat` |
| `loopIterations` | Zahl | bisherige Durchläufe einer Schleife |

> [!WARNING]
> **Achtung bei Änderungen am Skript:** Die Stelle wird über Label und Nummer gefunden. Fügst du in einem Label Anweisungen ein, kann ein alter Spielstand an einer anderen Zeile weitergehen. Lass Labels mit offenen Spielständen unverändert oder lege neue an.

### `stageSnapshot`

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `backgroundTag` | Text | Name des Hintergrunds |
| `backgroundAssetPath` | Text | Bilddatei |
| `backgroundTransform` | Transform | Lage des Hintergrunds |
| `activeSprites` | Objekt | je Tag ein Bild |
| `motionSnapshot` | Objekt | Bewegung und Auslöser |

Ein Bild in `activeSprites` hat `tag` (Text), `attributes` (Liste aus Text), `positionName` (Text), `assetPath` (Text) und `transform` (Transform).

Ein **Transform** beschreibt die Lage:

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `xpos`, `ypos` | Zahl | Position |
| `xanchor`, `yanchor` | Zahl | Ankerpunkt |
| `xalign`, `yalign` | Zahl oder `null` | Ausrichtung von 0 bis 1 |
| `zoom`, `xzoom`, `yzoom` | Zahl | Vergrößerung gesamt, waagerecht, senkrecht |
| `rotate` | Zahl | Drehung in Grad |
| `alpha` | Zahl | Deckkraft |
| `blur` | Zahl | Unschärfe |
| `colorMatrix` | Liste aus 16 Zahlen | Farbmatrix |
| `crop` | Objekt oder `null` | Ausschnitt mit `x`, `y`, `width`, `height` |
| `parallaxX`, `parallaxY` | Zahl | Tiefenversatz |

### `motionSnapshot`

| Feld | Einträge |
| :--- | :--- |
| `wasdBindings` | `tag`, `speedPxPerSec`, `minX`, `minY`, `maxX`, `maxY`, `hasBounds`, `normalizeDiagonal`, `friction`, `acceleration`, `velX`, `velY` |
| `physicsBodies` | `tag`, `gravityPxPerSec2`, `jumpForcePxPerSec`, `groundY`, `velocityY`, `grounded`, `coyoteTimer`, `jumpBufferTimer` |
| `collisionTriggers` | `tagA`, `tagB`, `targetLabel`, `wasOverlapping` |
| `overlapTriggers` | `tagA`, `tagB`, `phase`, `targetLabel`, `wasOverlapping` |
| `solidPlatforms` | `tag`, `oneWay` |
| `triggerZones` | `zoneId`, `x`, `y`, `width`, `height`, `callAction`, `targetLabel`, `wasInside` |
| `collisionMasks` | `tag`, `layer`, `collidesWith` (Liste aus Text) |
| `hitboxes` | `tag`, `shape`, `param1`, `param2` |
| `follows` | `tag`, `targetTag`, `speedPxPerSec`, `stopRadius`, `resumeRadius`, `moving` |
| `cameraFollowTag` | Text: Bild, dem die Kamera folgt |
| `cameraSmooth` | Zahl: Trägheit der Kamera |
| `cameraOffsetX`, `cameraOffsetY` | Zahl: Versatz der Kamera |

Tags, Labels, `phase`, `layer`, `shape` und `zoneId` sind Texte. `hasBounds`, `normalizeDiagonal`, `grounded`, `wasOverlapping`, `oneWay`, `callAction`, `wasInside` und `moving` sind Wahrheitswerte. Alle übrigen Einträge sind Zahlen.

### `stage3d`

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `nodes` | Liste | Objekte: `id`, `object` (Vorlage), `x`, `y`, `z`, `rx`, `ry`, `rz`, `scale`, `visible`, `colorHex`, `animation`, `animationSeconds` |
| `lights` | Liste | Lichter: `id`, `x`, `y`, `z`, `colorHex`, `strength`, `range` |
| `camera` | Objekt | `x`, `y`, `z`, `yaw`, `pitch`, `fov` |
| `sun` | Objekt | `dirX`, `dirY`, `dirZ`, `colorHex`, `strength`, `shadows` |
| `ambientHex` | Text | Umgebungslicht |
| `skyHex` | Text | Himmelsfarbe |
| `skyTexture` | Text | Himmelsbild, leer ohne Bild |
| `fogHex` | Text | Nebelfarbe |
| `fogDensity` | Zahl | Nebeldichte |
| `bloom` | Wahrheitswert | Leuchten |
| `active` | Wahrheitswert | 3D-Bühne sichtbar |
| `transitions` | Liste | laufende Änderungen: `target`, `property`, `from` und `to` (Listen aus Zahlen), `duration`, `elapsed` |
| `world` | Objekt | Begehen, siehe unten |

| Feld in `world` | Typ | Bedeutung |
| :--- | :--- | :--- |
| `exploring` | Wahrheitswert | `explore3d` läuft |
| `camera` | Text | Kamera-Art |
| `yaw`, `pitch` | Zahl | Blickrichtung |
| `verticalSpeed` | Zahl | Fallgeschwindigkeit |
| `accumulator` | Zahl | Rest des letzten Rechenschritts |
| `zones` | Liste | `id`, `x`, `y`, `z`, `width`, `height`, `depth`, `label` |
| `inside` | Liste aus Text | Zonen, in denen die Figur steht |
| `path` | Liste aus Zahlen | Weg beim Laufen per Klick |
| `stuck` | Zahl | Schritte ohne Fortschritt |
| `home` | Liste aus Zahlen | Startpunkt |
| `bodies` | Liste | bewegte Körper: `id`, `vx`, `vy`, `vz`, `x`, `y`, `z` |
| `room` | Text | geladener Raum |

### `historyEntries`

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `entryId` | Zahl | laufende Nummer |
| `checkpointId` | Zahl | Punkt zum Zurückrollen; nach dem Laden ohne Wirkung |
| `lineId` | Text | Id der Zeile, auch für „gelesen“ |
| `speakerName` | Text | Name der Figur |
| `speakerColorHex` | Text | Farbe der Figur |
| `text` | Text | Dialogtext |
| `voicePath` | Text | Sprachaufnahme |
| `timestamp` | Text | Zeitpunkt |

### `voiceBookmark` und `activeMods`

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `voiceBookmark.assetPath` | Text | Aufnahme |
| `voiceBookmark.offsetSeconds` | Zahl ab 0 | Stelle in Sekunden |
| `activeMods[].id` | Text | Id des Mods |
| `activeMods[].version` | Text | Version |
| `activeMods[].name` | Text | Name |

## Variablen

`variables` enthält jede Skriptvariable unter ihrem Namen. Einfache Werte stehen direkt im JSON:

| JSON | Java-Typ nach dem Laden |
| :--- | :--- |
| Text | `String` |
| `true`, `false` | `Boolean` |
| ganze Zahl bis 32 Bit | `Integer` |
| größere ganze Zahl | `Long` |
| Kommazahl | `Double` |
| Liste | `ArrayList` |
| Objekt ohne Kennung | `LinkedHashMap` mit Texten als Schlüssel |

Wo der Typ sonst verloren ginge, steht ein Objekt mit der Kennung `__ktype`:

| `__ktype` | Weitere Felder | Java-Typ |
| :--- | :--- | :--- |
| `double` | `value`: `NaN`, `Infinity` oder `-Infinity` als Text | `Double` |
| `long` | `value` als Text | `Long` |
| `float` | `value` als Text | `Float` |
| `short` | `value` | `Short` |
| `byte` | `value` | `Byte` |
| `char` | `value` als Text | `Character` |
| `bigint` | `value` als Text | `BigInteger` |
| `bigdec` | `value` als Text | `BigDecimal` |
| `instant` | `value` als Text | `Instant` |
| `uuid` | `value` als Text | `UUID` |
| `enum` | `class`, `name` | Enum der Engine oder aus einem Java-Block |
| `transform2d` | `value`: Transform | `Transform2D` |
| `colormatrix4f` | `value`: 16 Zahlen | `ColorMatrix4f` |
| `rect2f` | `x`, `y`, `width`, `height` | `Rect2f` |
| `rlist` | `items` | `RevertableList` |
| `set` | `items` | `LinkedHashSet` |
| `rmap` | `pairs`: Liste aus Schlüssel und Wert | `RevertableMap` |
| `map` | `pairs`: Liste aus Schlüssel und Wert | `LinkedHashMap` mit beliebigen Schlüsseln |
| `byte[]` | `base64` | `byte[]` |
| `int[]`, `long[]`, `float[]`, `double[]`, `boolean[]`, `short[]` | `items` | gleichnamiges Array |
| `char[]` | `value` als Text | `char[]` |
| `array` | `componentType`, `items` | Array aus Objekten |
| `project` | `class`, `fields` | Objekt einer eigenen `.java`-Klasse |
| `projectenum` | `class`, `name` | Enum aus einer eigenen `.java`-Datei |

Objekte von Klassen aus Java-Blöcken tragen statt `__ktype` die Kennung `__vjavaClass` mit dem Klassennamen und `fields` mit allen Feldern außer `static` und `transient`.

Beim Laden prüft die Engine Klassennamen. Erlaubt sind Klassen aus Java-Blöcken, Klassen unter `de.swfdtf` und Namen ohne Paket. Alles andere löst eine `SecurityException` aus. Als `componentType` sind `Object`, `String`, die Wrapper-Typen und die eben genannten Klassen erlaubt.

### Besondere Schlüssel

Diese Namen legt die Engine selbst an. Benutze sie nicht für eigene Variablen.

| Schlüssel | Typ | Bedeutung |
| :--- | :--- | :--- |
| `__java.save` | Text | `@Save`-Felder eigener Klassen, selbst wieder als JSON |
| `__saveVersion` | Zahl | Version der Daten für die Migration |
| `__migrationTrail` | Liste aus Text | durchlaufene Schritte, zum Beispiel `1->2` |
| `_return` | beliebig | Wert des letzten `return` |
| `_menu_timeout_remaining` | Zahl | übrige Zeit eines Menüs |
| `_menu_timeout_progress` | Zahl | Anteil der übrigen Zeit |
| `world3d_target` | Text | anvisiertes 3D-Objekt |

### Was nicht gespeichert wird

| Nicht im Spielstand | Folge nach dem Laden |
| :--- | :--- |
| Punkte zum Zurückrollen | Zurückrollen beginnt neu |
| `after`-Timer und `spawn_cutscene` | laufen nicht weiter |
| `on_event`, `on_interact`, `on_tween_end` | müssen neu gesetzt werden |
| offene `game.after`- und `game.call`-Aufrufe | gehen verloren |
| Rest einer laufenden `pause` | das Spiel wartet, bis der Spieler weiterklickt |
| laufende 2D-Bewegungen (`move`) | enden an der gespeicherten Position |
| lokale Variablen aus Java-Blöcken | fehlen |

Zyklen, also Objekte, die sich im Kreis verweisen, lassen das Speichern scheitern. Teilen sich zwei Variablen ein Objekt, sind es nach dem Laden zwei.

## Versionen und Migration

Es gibt zwei Versionen: `formatVersion` für die Datei und `__saveVersion` für deine Daten. Die Engine migriert nur nach `__saveVersion`, und nur mit Schritten, die du anmeldest. Ohne Schritte bleibt alles unverändert.

Die Version eines Spielstands findet die Engine in dieser Reihenfolge:

1. `__saveVersion` in den Variablen
2. `gameVersion`, falls sie nur aus einer ganzen Zahl besteht, zum Beispiel `2`
3. sonst `1`

**Falle:** Setze `version` in `project.vjava.json` nicht auf eine bloße Zahl ab `2`, solange du keine passenden Migrationsschritte hast. Spielstände gelten dann als zu neu und lassen sich nicht laden. `2.0.0` ist unproblematisch.

| Lage beim Laden | Ergebnis |
| :--- | :--- |
| Version gleich der Zielversion | wird unverändert geladen |
| Version kleiner | alle Schritte laufen nacheinander, `__saveVersion` und `__migrationTrail` werden gesetzt |
| Version größer | `IllegalStateException`: `Save version 3 is newer than target version 2` |
| ein Schritt fehlt | `IllegalStateException` |

Neue Spielstände bekommen `__saveVersion` nicht von selbst. Setze die Variable zum Start, sobald du Schritte benutzt, zum Beispiel mit `default __saveVersion = 2`. Sonst gelten auch neue Spielstände als Version 1 und durchlaufen die Schritte beim Laden.

Ein Schritt benennt hier die Variable `geld` in `gold` um:

```java
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.SaveMigrationStep;
import de.swfdtf.state.SaveSlotData;
import java.util.LinkedHashMap;
import java.util.Map;

public class GeldZuGold implements SaveMigrationStep {
    @Override
    public int fromVersion() {
        return 1;
    }

    @Override
    public int toVersion() {
        return 2;
    }

    @Override
    public SaveSlotData migrate(SaveSlotData alt) {
        Map<String, Object> werte = new LinkedHashMap<>(alt.variables());
        Object geld = werte.remove("geld");
        if (geld != null) {
            werte.put("gold", geld);
        }
        return new SaveSlotData(alt.metadata(), werte, alt.scriptPosition(), alt.historyEntries(),
                alt.voiceBookmark(), alt.activeMods());
    }

    void anmelden(ScriptSession session) {
        session.getSaveMigrationService().registerStep(this);
    }
}
```

Melde Schritte an, bevor der Spieler laden kann. Dafür eignet sich `onEnable` eines [Plugins](api/events-and-hooks.md#plugin-ereignisse) oder dein eigenes Startprogramm. Ein Java-Block auf Dateiebene reicht nicht: Er läuft nur bei einem neuen Spiel. Bei einer Migration geht `activeMods` heute verloren.

Eigene Klassen brauchen meist keine Migration. Neue Felder behalten ihren Startwert. Gelöschte Felder werden übergangen. Passt ein Typ nicht mehr, meldet die Engine das Feld.

`@Migrate`, `@SaveRecord`, `@FieldId` und `@DeprecatedField` in `de.swfdtf.state` gehören zu eigenen Datenformaten. Auf `.ksav`-Dateien wirken sie nicht.

## Prüfsummen und Signaturen

Eine `.ksav`-Datei enthält keine eigene Prüfsumme und keine Signatur. GZIP bringt eine CRC32-Prüfsumme mit. Sie erkennt beschädigte Dateien, aber keine absichtlichen Änderungen. Wer die Datei entpackt, kann alles ändern.

In `de.swfdtf.state` liegen weitere Bausteine, die das Spiel **nicht** benutzt. Eigener Java-Code kann sie einsetzen:

| Baustein | Zweck |
| :--- | :--- |
| `SaveWorkflowServices.SaveIntegrityAndCodec` | JSON mit HMAC-SHA256 umhüllen (`kagayaki-signed-save-v1`), Slots als `.vsave` ausgeben und einlesen |
| `Ed25519SaveManifestSigner` | Spielstände signieren |
| `KeyedSaveContainer`, `CrossSaveCipher`, `SegmentedAeadStream` | verschlüsseln |
| `KStateV2Codec` | kompaktes Binärformat |
| `WriteAheadSaveLog`, `SaveRepository` | Änderungen mitschreiben, Versionen verwalten |

Eine `.vsave`-Datei ist ein ZIP mit `manifest.json` (`format` ist `kagayaki-vsave-v1`, dazu `projectId` und `exportedAt`), `slot.json` und auf Wunsch `thumbnail.png`.

## Zurückrollen

Zurückrollen (Rollback) springt an eine frühere Stelle zurück. Die Punkte dafür liegen nur im Arbeitsspeicher.

| Eigenschaft | Wert |
| :--- | :--- |
| Wann entsteht ein Punkt? | bei jeder Dialogzeile, jedem Menü, jeder Eingabe und bei Sprüngen durch 3D-Klicks |
| Wie viele Punkte gibt es höchstens? | 200, der älteste fällt weg |
| Was wird wiederhergestellt? | Variablen, `@Save`-Felder, Stelle im Skript, Aufrufe, Schleifen, 2D- und 3D-Bühne, NVL-Text, Audio |
| Was bleibt, wie es ist? | dauerhafte Daten, Einstellungen, offene Dateien und alles, was Java außerhalb der Variablen ändert |
| Vorrollen | möglich, bis der Spieler anders entscheidet |
| Grenze | [`block_rollback`](statements/dialog-und-text.md#block_rollback) oder `state.blockRollback()` |
| Nach dem Laden | nur ein Punkt: die geladene Stelle |

## `persistent.dat`

Dauerhafte Daten gelten für alle Spielstände. In Java heißen sie [`persistent`](api/engine-api.md#typ-persistentaccess).

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `formatVersion` | Zahl | heute `1` |
| `data` | Objekt | freie Werte, kodiert wie [Variablen](#variablen) |
| `readLines` | Liste aus Text | gelesene Zeilen |
| `unlockedCgs` | Liste aus Text | freigeschaltete Galeriebilder |
| `unlockedTracks` | Liste aus Text | freigeschaltete Musikstücke |
| `unlockedEndings` | Liste aus Text | erreichte Enden |
| `unlockedAchievements` | Liste aus Text | erreichte Erfolge |

| Vorgang | Wann die Datei geschrieben wird |
| :--- | :--- |
| `persistent.set`, neue Freischaltung | sofort |
| gelesene Zeilen | beim nächsten Speichern, Schnellspeichern, Autosave oder beim Beenden |

Ist die Datei beschädigt, startet das Spiel mit einer `IOException` nicht. Es gibt keine Sicherung. Dasselbe passiert, wenn dort ein Objekt einer Klasse aus einem Java-Block liegt. Lösche dann `persistent.dat`. Damit sind auch alle Freischaltungen weg.

## `preferences.json`

Einstellungen des Spielers als lesbares JSON. Beim Laden setzt die Engine Zahlen außerhalb des Bereichs auf den Standard oder an die nächste Grenze. Ein unbekannter Text in `colorVision` wird nicht abgefangen und löst eine `IllegalArgumentException` aus.

### Felder mit Wirkung

| Feld | Typ | Wertebereich | Standard | Bedeutung |
| :--- | :--- | :--- | :--- | :--- |
| `masterVolume` | Zahl | `0.0` bis `1.0` | `1.0` | Gesamtlautstärke |
| `musicVolume` | Zahl | `0.0` bis `1.0` | `0.8` | Musik |
| `soundVolume` | Zahl | `0.0` bis `1.0` | `0.9` | Geräusche |
| `voiceVolume` | Zahl | `0.0` bis `1.0` | `1.0` | Stimmen |
| `ambientVolume` | Zahl | `0.0` bis `1.0` | `0.7` | Umgebung |
| `textSpeedCps` | Zahl | ab `0.0` | `40.0` | Zeichen je Sekunde; `0` zeigt sofort alles |
| `autoForwardDelaySeconds` | Zahl | ab `0.0` | `2.5` | Wartezeit im Auto-Modus |
| `skipUnread` | Wahrheitswert | | `false` | auch Ungelesenes überspringen |
| `skipAfterChoices` | Wahrheitswert | | `false` | nach einer Auswahl weiter überspringen |
| `renderMode` | Text | `2D`, `3D` | `2D` | Darstellung |
| `language` | Text | Name einer Sprache | `deutsch` | Sprache |
| `dialogueMode` | Text | `ADV`, `NVL`, `BUBBLE` | `ADV` | Dialogart |
| `selfVoicing` | Wahrheitswert | | `false` | Vorlesen |
| `highContrastDyslexiaFont` | Wahrheitswert | | `false` | leichter lesbare Darstellung |
| `colorVision` | Text | `none`, `protanopia`, `deuteranopia`, `tritanopia`, `high_contrast`, `grayscale` | `none` | Farbfilter der Oberfläche |
| `uiTextScale` | Zahl | über `0.0` | `1.0` | Textgröße |
| `gamepadDeadzone` | Zahl | `0.0` bis `0.95` | `0.15` | Totzone der Sticks |
| `choiceStatHints` | Wahrheitswert | | `true` | Vorschau auf Folgen an Auswahlen |
| `reduceMotion` | Wahrheitswert | | `false` | weniger Bewegung in der Oberfläche |
| `motionSpringOvershoot` | Wahrheitswert | | `true` | Überschwingen von Bedienelementen |

### Felder ohne Wirkung im Spiel

Diese Felder werden gelesen, begrenzt und geschrieben. Das Spiel wertet sie heute nicht aus.

| Feld | Typ | Wertebereich | Standard |
| :--- | :--- | :--- | :--- |
| `fullscreen` | Wahrheitswert | | `false` |
| `uiVolume` | Zahl | `0.0` bis `1.0` | `0.9` |
| `textboxOpacity` | Zahl | `0.0` bis `1.0` | `0.88` |
| `lineSpacing` | Zahl | `1.0` bis `2.2` | `1.25` |
| `letterSpacing` | Zahl | `0.0` bis `8.0` | `0.0` |
| `displayGamma` | Zahl | nicht begrenzt | `1.0` |
| `safezoneMarginPx` | Zahl | `0` bis `64` | `0` |
| `cameraSensitivity` | Zahl | `0.2` bis `3.0` | `1.0` |
| `invertCameraY` | Wahrheitswert | | `false` |
| `autoReadVoiceWaitSeconds` | Zahl | `0.0` bis `10.0` | `0.75` |
| `minClickIntervalMs` | Zahl | `0` bis `80` | `0` |
| `accessibilityCursorStyle` | Text | `DEFAULT`, `LARGE_YELLOW`, `INVERTED` | `DEFAULT` |
| `textBackdropMode` | Text | `BOX`, `DARK_STRIP`, `NONE` | `BOX` |
| `saveSlotSortMode` | Text | `LAST_SAVED`, `SLOT_NUMBER` | `LAST_SAVED` |
| `rightClickBehavior` | Text | `MENU`, `ROLLBACK` | `MENU` |
| `autosaveOnQuit` | Wahrheitswert | | `true` |
| `stopVoiceOnAdvance` | Wahrheitswert | | `true` |
| `choiceNumberHotkeysEnabled` | Wahrheitswert | | `true` |
| `scrollWheelRollbackEnabled` | Wahrheitswert | | `true` |
| `hideCursorOnGamepad` | Wahrheitswert | | `true` |
| `textCharFadeInEnabled` | Wahrheitswert | | `true` |
| `sharedReadLinesAcrossLanguages` | Wahrheitswert | | `true` |
| `monoAudio` | Wahrheitswert | | `false` |
| `muteOnFocusLoss` | Wahrheitswert | | `false` |
| `accessibilityAudioCues` | Wahrheitswert | | `false` |
| `safeLetterboxUltrawide` | Wahrheitswert | | `false` |
| `touchControlsEnabled` | Wahrheitswert | | `false` |
| `simplifyHoldInputs` | Wahrheitswert | | `false` |
| `toggleSkipSprintMode` | Wahrheitswert | | `false` |
| `disableBackspaceTrigger` | Wahrheitswert | | `false` |
| `motionStageShake` | Wahrheitswert | | `true` |
| `motionUiParallax` | Wahrheitswert | | `true` |
| `motionAutoScroll` | Wahrheitswert | | `true` |

`fullscreen` lässt sich im Einstellungsbildschirm umschalten, ändert das Fenster aber nicht.

## Beispieldatei

Ein unverpackter Spielstand für Vergleiche liegt im Quellbaum unter `src/test/resources/saves/save_v1_0_0_fixture.json`.

## Siehe auch

- [Typen und Enums](api/types-and-enums.md)
- [Eingebettetes Java: Savegame](api/embedded-java-scope.md#savegame)
- [Dateiformate und Konfiguration](config-and-file-formats.md)
- [Persistenz und Sicherheit](../explanation/persistence-and-security.md)
