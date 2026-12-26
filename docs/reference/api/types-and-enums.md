# Typen und Enums

Diese Seite nennt alle Werttypen, die im Skript vorkommen, und zeigt, was in Java und im Spielstand daraus wird. Danach folgen die Enums, die du beim Bauen von Spielen und Mods brauchst, mit jedem Wert.

Alle Enums der Engine stehen unter [Alle Enums](pakete/enums.md), alle Exceptions unter [Alle Exceptions](pakete/exceptions.md).

## Werttypen der Skriptsprache

Variablen in vJava haben keinen festen Typ. Der Wert bestimmt den Typ. Diese Regeln gelten für Ausdrücke in `$`, `if`, Dialogtexten und Argumenten. Die [Kernsprache](../statements/kernsprache.md) hat ein eigenes, statisches Typsystem.

| Schreibweise | Beispiel | Java-Typ | Hinweis |
| :--- | :--- | :--- | :--- |
| ganze Zahl | `5`, `1_000` | `Integer` | Passt die Zahl nicht in 32 Bit, wird sie `Long`. |
| lange Zahl | `5L` | `Long` | |
| Hex-Zahl | `0xFF` | `Integer` oder `Long` | Binärzahlen wie `0b11` gibt es nicht. |
| Kommazahl | `1.5`, `.5`, `1e3`, `2d` | `Double` | |
| kurze Kommazahl | `1.5f` | `Float` | |
| Text | `"Hallo"`, `'Hallo'` | `String` | Beide Anführungszeichen bedeuten dasselbe. Es gibt keinen Zeichentyp. |
| Wahrheitswert | `true`, `false` | `Boolean` | Nur klein geschrieben. `True` ist ein unbekannter Name und ergibt `null`. |
| kein Wert | `null` | `null` | Eine Zuweisung von `null` löscht die Variable. Unbekannte Namen ergeben ebenfalls `null`. |
| Liste | `[1, 2, "a"]` | `List`, unveränderlich | Nach dem Laden ist sie eine veränderbare `ArrayList`. |
| Map | `{"a": 1}` | `Map`, unveränderlich | Schlüssel dürfen beliebige Werte sein. |
| Bereich | `1..4`, `1..=4` | `List` aus `Integer` oder `Long` | `1..4` ist 1, 2, 3. `1..=4` nimmt die 4 dazu. Höchstens 1.000.000 Werte. |
| sicherer Zugriff | `liste.get?(4)` | `VJavaOption` | Hat `present` und `value`. |
| eigenes Objekt | `Gegner("Wolf", 30)` | deine Klasse | Braucht `@Java import`. |

### Rechnen

| Operator | Ergebnis |
| :--- | :--- |
| `+`, `-`, `*`, `/`, `%` mit `Double` oder `Float` auf einer Seite | `Double` |
| mit `Long` auf einer Seite, ohne Kommazahl | `Long` |
| sonst | `Integer` |
| `+` mit einem Text auf einer Seite | `String` |
| `==`, `!=`, `<`, `<=`, `>`, `>=`, `in`, `between`, `and`, `or`, `not` | `Boolean` |

- `7 / 2` ist `3`. Für Nachkommastellen schreibst du `7 / 2.0`.
- Ganze Zahlen laufen über. `2147483647 + 1` ergibt `-2147483648`. Nimm für große Werte `5L`.
- `1 / 0` und `1 % 0` sind Fehler. `1.0 / 0` ergibt `Infinity`.
- `1 == 1.0` ist wahr. `"5" == 5` ist falsch.
- Rechnen mit `null`, Listen oder Wahrheitswerten ist ein Fehler.
- `wert in 1..3` prüft beide Grenzen mit. Hier zählt die 3 also dazu, anders als bei der Liste `1..3`.

### Wahrheit in Bedingungen

| Wert | gilt als |
| :--- | :--- |
| `null` | falsch |
| `false` | falsch |
| `0`, `0.0`, `NaN` | falsch |
| leerer Text | falsch |
| `VJavaOption` ohne Wert | falsch |
| alles andere, auch leere Listen und Maps | wahr |

### Zugriff auf Werte

| Schreibweise | Bedeutung |
| :--- | :--- |
| `liste[0]` | Element; ein Index außerhalb ist ein Fehler |
| `liste[1:3]`, `text[1:]` | Ausschnitt; negative Zahlen zählen vom Ende |
| `map["a"]` | Wert oder `null` |
| `text[0]` | ein Zeichen als Text |
| `objekt.feld` | Feld, sonst `feld()`, `getFeld()` oder `isFeld()`, bei Maps der Schlüssel |
| `liste.size()` | öffentliche Methode des Java-Objekts |
| `Math.sqrt(4)` | jede öffentliche statische Methode von `java.lang.Math` |

Ausdrücke dürfen nicht an die Innereien von Java. Gesperrt sind zum Beispiel `getClass`, Reflexion, `Thread`, `File` und `Runtime`. Der Fehler ist eine `SecurityException`.

## Werttypen im Spielstand

Die Spalte „Nach dem Laden“ zeigt den Typ, den du zurückbekommst. Der genaue Aufbau steht unter [Aufbau des Spielstands](../save-schema.md#variablen).

| Wert im Skript | Java-Typ | Im Spielstand | Nach dem Laden |
| :--- | :--- | :--- | :--- |
| `5` | `Integer` | `5` | `Integer` |
| `5L` | `Long` | `{"__ktype":"long","value":"5"}` | `Long` |
| `1.5` | `Double` | `1.5` | `Double` |
| `1.0 / 0` | `Double`, nicht endlich | `{"__ktype":"double","value":"Infinity"}` | `Double` |
| `1.5f` | `Float` | `{"__ktype":"float","value":"1.5"}` | `Float` |
| `"a"` | `String` | `"a"` | `String` |
| `true` | `Boolean` | `true` | `Boolean` |
| `null` | fehlt | fehlt | fehlt |
| `[1, 2]` | unveränderliche `List` | `[1,2]` | `ArrayList` |
| `{"a": 1}` | unveränderliche `Map` | `{"a":1}` | `LinkedHashMap` |
| `{1: "a"}` | unveränderliche `Map` | `{"__ktype":"map","pairs":[[1,"a"]]}` | `LinkedHashMap` |
| `liste.get?(0)` | `VJavaOption` | `{"__vjavaClass":"de.swfdtf.parser.VJavaOption","fields":{"present":true,"value":1}}` | `VJavaOption` |
| | `Set` | `{"__ktype":"set","items":[1]}` | `LinkedHashSet` |
| | `Short`, `Byte`, `Character` | `__ktype` `short`, `byte`, `char` | gleicher Typ |
| | `BigInteger`, `BigDecimal` | `__ktype` `bigint`, `bigdec` | gleicher Typ |
| | `Instant`, `UUID` | `__ktype` `instant`, `uuid` | gleicher Typ |
| | Enum der Engine | `__ktype` `enum` | gleicher Typ |
| | Enum aus deinem Projekt | `__ktype` `projectenum` | gleicher Typ |
| `Gegner("Wolf", 30)` | Klasse aus deinem Projekt | `__ktype` `project` | gleicher Typ |
| | Klasse aus einem Java-Block | `__vjavaClass` und `fields` | gleicher Typ |
| | Arrays | `__ktype` `int[]`, `long[]`, `float[]`, `double[]`, `boolean[]`, `short[]`, `char[]`, `byte[]`, `array` | gleicher Typ |

Leere Felder in der ersten Spalte heißen: Der Wert entsteht nur in Java.

## Übergabe an Java-Methoden

So passt die Engine Argumente aus dem Skript an die Parameter einer `@VJava`-Methode oder eines Konstruktors an:

| Wert | Parameter | Ergebnis |
| :--- | :--- | :--- |
| Zahl | anderer Zahlentyp, primitiv oder Wrapper | wird umgewandelt, Nachkommastellen fallen bei Ganzzahlen weg |
| `null` | Objekttyp | `null` |
| `null` | primitiver Typ | passt nicht |
| Text | `Runnable` | ein Sprung zum Label mit diesem Namen |
| Liste, Map, Objekt | Typ oder Obertyp | unverändert |
| mehrere Werte | variable Argumentliste | Array |

Passen mehrere Überladungen, gewinnt die mit den wenigsten Umwandlungen.

```vjava
label start:
    $ ganz = 7 / 2
    $ komma = 7 / 2.0
    $ zahlen = 1..=3
    $ letzte = zahlen[-2:]
    if zahlen.get?(9):
        "Das kommt nicht."
    "[ganz], [komma], [letzte.size()] Werte."
```

## Enums für Spiele und Mods

Jede Tabelle nennt alle Werte. Die Spalte „Im Skript“ sagt, wie du den Wert in `.vjava` schreibst, sofern es diese Schreibweise gibt.

### `ScriptRuntime.Status`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.parser` | **Visual-Graph-Support:** Nein

Zustand der Skriptlaufzeit. `ScriptRuntime.getStatus()` liefert ihn, der Spielstand speichert ihn als `statusName`.

| Wert | Bedeutung |
| :--- | :--- |
| `READY` | bereit für die nächste Anweisung |
| `WAITING_DIALOGUE` | wartet auf das Weiterschalten einer Dialogzeile |
| `WAITING_MENU` | wartet auf eine Auswahl oder die Zeitgrenze |
| `WAITING_INPUT` | wartet auf eine Texteingabe |
| `PAUSING` | wartet auf `pause`, `wait_move` oder `await` |
| `ENDED` | die Geschichte ist zu Ende |
| `EXPLORING` | die Figur läuft in der 3D-Bühne (`explore3d`) |

Wartet das Skript auf `await`, steht im Spielstand der Text `AWAITING`. Einen Enum-Wert dafür gibt es nicht.

### `Transition.Kind`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.graphics` | **Visual-Graph-Support:** Nein

Art eines Übergangs nach `with`. Groß- und Kleinschreibung und `_` spielen im Skript keine Rolle.

| Wert | Im Skript | Bedeutung |
| :--- | :--- | :--- |
| `NONE` | `none` | kein Übergang |
| `DISSOLVE` | `dissolve` | Überblenden |
| `FADE` | `fade` | über eine Farbe ab- und aufblenden |
| `PIXELLATE` | `pixellate`, `pixelate` | in Blöcke auflösen |
| `MOVE` | `move` | Figuren gleiten an ihren Platz |
| `EASE` | `ease`, `easein`, `easeout`, `easeinout` | wie `move`, mit Tempokurve |
| `WIPE_LEFT` | `wipeleft` | nach links aufdecken |
| `WIPE_RIGHT` | `wiperight` | nach rechts aufdecken |
| `WIPE_UP` | `wipeup` | nach oben aufdecken |
| `WIPE_DOWN` | `wipedown` | nach unten aufdecken |
| `SLIDE_LEFT` | `slideleft` | neues Bild schiebt sich nach links darüber |
| `SLIDE_RIGHT` | `slideright` | neues Bild schiebt sich nach rechts darüber |
| `PUSH_LEFT` | `pushleft` | neues Bild drückt das alte nach links weg |
| `PUSH_RIGHT` | `pushright` | neues Bild drückt das alte nach rechts weg |
| `PUSH_UP` | `pushup` | neues Bild drückt das alte nach oben weg |
| `IRIS_IN` | `irisin` | Kreisblende auf |
| `IRIS_OUT` | `irisout` | Kreisblende zu |
| `BLINDS` | `blinds` | Jalousie |
| `SQUARES` | `squares` | Quadrate |
| `IMAGE_DISSOLVE` | `imagedissolve` | Auflösen nach einem Musterbild |
| `MULTIPLE` | `multiple`, `multipletransition` | mehrere Übergänge nacheinander |
| `FLASH_WHITE` | `flashwhite` | Überblenden mit weißem Blitz |
| `SHATTER` | `shatter` | in Scherben zerfallen |
| `DISSOLVE_CURVE` | `dissolvecurve` | Überblenden ohne dunkle Mitte |

Argumente und Dauer stehen unter [2D-Bühne](../statements/buehne-2d.md).

### `Easing.EaseType`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.math` | **Visual-Graph-Support:** Nein

Tempokurve in `transform`-Schritten. Unbekannte Namen gelten als `linear`.

| Wert | Im Skript | Bedeutung |
| :--- | :--- | :--- |
| `LINEAR` | `linear` | gleichmäßig |
| `EASE` | `ease` | sanfter Anfang und sanftes Ende, Bézier `0.25, 0.1, 0.25, 1.0` |
| `EASE_IN` | `easein`, `ease_in`, `ease-in` | langsamer Anfang, Bézier `0.42, 0, 1, 1` |
| `EASE_OUT` | `easeout`, `ease_out`, `ease-out` | langsames Ende, Bézier `0, 0, 0.58, 1` |
| `EASE_IN_OUT` | `easeinout`, `ease_in_out`, `ease-in-out` | langsamer Anfang und langsames Ende, Bézier `0.42, 0, 0.58, 1` |
| `SMOOTHSTEP` | `smoothstep` | weiche Kurve `t² · (3 - 2t)` |

`move` und `SceneController.moveSprite` benutzen diesen Enum nicht. Sie kennen `linear`, `ease_in`, `ease_out`, `ease_in_out` und `spring`.

### `SceneNode.BlendMode`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.graphics` | **Visual-Graph-Support:** Nein

Wie sich ein Bild mit dem Hintergrund mischt.

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | gewöhnliche Deckkraft |
| `ADDITIVE` | Farben addieren, für Leuchten |
| `MULTIPLY` | Farben malnehmen, für Schatten |
| `SCREEN` | aufhellen |

### `Object3D.Shape`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.graphics.stage3d` | **Visual-Graph-Support:** Nein

Grundform einer `object3d`-Vorlage, siehe [`object3d`](../statements/buehne-3d.md#object3d).

| Wert | Bedeutung |
| :--- | :--- |
| `MESH` | glTF-Modell |
| `BOX` | Quader |
| `SPHERE` | Kugel |
| `CYLINDER` | Zylinder |
| `PLANE` | waagerechte Fläche |
| `BILLBOARD` | aufrechtes Bild, das sich zur Kamera dreht |

### `TextTagParser.CueKind`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.graphics` | **Visual-Graph-Support:** Nein

Steuerzeichen im Dialogtext, siehe [Text-Tags](../statements/dialog-und-text.md#text-tags).

| Wert | Im Skript | Bedeutung |
| :--- | :--- | :--- |
| `WAIT_CLICK` | `{w}` | auf Klick warten |
| `WAIT_TIMED` | `{w=1.5}` | Sekunden warten |
| `PARAGRAPH` | `{p}`, `{p=0.5}` | neue Zeile, dann warten |
| `NO_WAIT` | `{nw}` | ohne Klick weiter |
| `FAST` | `{fast}` | Text davor sofort zeigen |

### `ColorBlindnessFilter.AccessibilityMode`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.graphics` | **Visual-Graph-Support:** Nein

Farbfilter für bessere Lesbarkeit. Die Einstellung `colorVision` nennt den Wert klein geschrieben.

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | kein Filter |
| `PROTANOPIA` | Rotschwäche |
| `DEUTERANOPIA` | Grünschwäche |
| `TRITANOPIA` | Blauschwäche |
| `HIGH_CONTRAST` | mehr Kontrast |
| `GRAYSCALE` | Graustufen |

### `MotionSensitivityMatrix.Effect`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.ui` | **Visual-Graph-Support:** Nein

Bewegungen, die der Spieler einzeln abschalten kann.

| Wert | Einstellung | Bedeutung |
| :--- | :--- | :--- |
| `STAGE_SHAKE` | `motionStageShake` | Erschütterung der Bühne |
| `UI_PARALLAX` | `motionUiParallax` | Tiefenwirkung der Oberfläche |
| `AUTO_SCROLL` | `motionAutoScroll` | selbsttätiges Scrollen |
| `SPRING_OVERSHOOT` | `motionSpringOvershoot` | Überschwingen von Bedienelementen |

Im Spiel fragt die Oberfläche heute nur `SPRING_OVERSHOOT` ab.

### `ClosedCaptionQueue.CaptionCategory`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.audio` | **Visual-Graph-Support:** Nein

Art eines Untertitels.

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE` | gesprochener Text |
| `SFX` | Geräusch |
| `MUSIC` | Musik |

### `EngineMode`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.core` | **Visual-Graph-Support:** Nein

Startart, aus `EngineConfig.engineMode()`.

| Wert | Bedeutung |
| :--- | :--- |
| `STUDIO_DUAL_WINDOW` | Studio mit Werkzeugfenster und Spielfenster |
| `STANDALONE_GAME` | nur das Spiel |

### `EngineLogger.Level`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.core` | **Visual-Graph-Support:** Nein

Stufe einer Meldung im Protokoll.

| Wert | Bedeutung |
| :--- | :--- |
| `DEBUG` | Fehlersuche |
| `INFO` | Hinweis |
| `WARN` | Warnung |
| `ERROR` | Fehler |

### `QuestJournal.Status`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.state` | **Visual-Graph-Support:** Nein

Status einer Quest, siehe [Quest-Ereignisse](events-and-hooks.md#quest-ereignisse).

| Wert | Bedeutung |
| :--- | :--- |
| `LOCKED` | gesperrt |
| `INACTIVE` | bekannt, nicht begonnen |
| `ACTIVE` | läuft |
| `COMPLETED` | abgeschlossen |
| `FAILED` | gescheitert |

### `TimelineCues.Action`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.ui` | **Visual-Graph-Support:** Nein

Aktion einer Marke auf der Zeitleiste.

| Wert | Bedeutung |
| :--- | :--- |
| `PLAY_SFX` | Klang spielen |
| `SCREEN` | Screen zeigen |
| `EVENT` | freies Ereignis |

### `GameClass.Kind`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.parser` | **Visual-Graph-Support:** Nein

Art eines Hooks in einer eigenen Klasse.

| Wert | Annotation |
| :--- | :--- |
| `FRAME` | `@EveryFrame` |
| `LABEL` | `@OnLabel` |
| `CLICK` | `@OnClick` |
| `ZONE` | `@OnZone` |
| `SAVE` | `@OnSave` |
| `LOAD` | `@OnLoad` |
| `DRAW` | `@Draw` |

### `PluginCapability`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.core.api` | **Visual-Graph-Support:** Nein

Recht eines isolierten Plugins.

| Wert | Kennung | Bedeutung |
| :--- | :--- | :--- |
| `FS_READ` | `fs.read` | Dateien lesen |
| `FS_WRITE` | `fs.write` | Dateien schreiben |
| `NET_HTTP` | `net.http` | Netz und HTTP |
| `AUDIO_CAPTURE` | `audio.capture` | Mikrofon |
| `FFI_NATIVE` | `ffi.native` | native Bibliotheken, Programme starten |
| `NET_RAW` | `net.raw` | rohe Sockets |

### `PluginTrustPolicy.TrustLevel`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.core` | **Visual-Graph-Support:** Nein

Vertrauensstufe eines isolierten Plugins.

| Wert | Bedeutung |
| :--- | :--- |
| `UNSIGNED` | keine gültige Signatur |
| `COMMUNITY_SIGNED` | Signatur eines Community-Herausgebers |
| `OFFICIAL_SIGNED` | Signatur eines offiziellen Herausgebers |

### `ModCapability`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.liveops` | **Visual-Graph-Support:** Nein

Recht, das ein Mod im Manifest nennt. Ohne Angabe ist alles gesperrt. Mehr unter [Packen und Modding](../../how-to/packaging-and-modding.md).

| Wert | Bedeutung |
| :--- | :--- |
| `NET` | Netz |
| `FS_READ` | im Datenordner des Mods lesen |
| `FS_WRITE` | im Datenordner des Mods schreiben |

### `ScriptDebugger.BreakKind`

**Kategorie:** Enum | **Kontext:** `de.swfdtf.parser` | **Visual-Graph-Support:** Nein

Grund, warum der Debugger ohne gewöhnlichen Haltepunkt anhält.

| Wert | Bedeutung |
| :--- | :--- |
| `DATA_WATCH` | eine beobachtete Variable wurde geschrieben oder gelöscht |
| `SCRIPT_ERROR` | die Anweisung würde einen Fehler auslösen |
| `MISSING_ASSET` | eine Datei fehlt |

## Einstellungen, die wie Enums wirken

Diese Werte sind im Code Texte. Andere Werte wirken wie `ADV` beziehungsweise `2D`.

| Einstellung | Werte | Ort |
| :--- | :--- | :--- |
| `dialogueMode` | `ADV`, `NVL`, `BUBBLE` | `project.vjava.json`, `preferences.json` |
| `renderMode` | `2D`, `3D` | `project.vjava.json`, `preferences.json` |

Weitere Felder der Einstellungen stehen unter [Aufbau des Spielstands](../save-schema.md#preferencesjson).

## Exceptions, die du oft siehst

| Exception | Paket | Wann |
| :--- | :--- | :--- |
| `VJavaParseException` | `de.swfdtf.parser` | die Syntax einer `.vjava`-Datei stimmt nicht |
| `VJavaCompileException` | `de.swfdtf.parser` | Java in einem Block oder einer eigenen Klasse lässt sich nicht übersetzen, oder die Sperre greift |
| `IllegalStateException` | `java.lang` | ein Java-Block hat einen Fehler geworfen; die Ursache steht in `getCause()` |
| `IllegalArgumentException` | `java.lang` | ein Ausdruck ist falsch oder eine Methode passt nicht |
| `ArithmeticException` | `java.lang` | Teilen durch 0 mit ganzen Zahlen |
| `SecurityException` | `java.lang` | ein Ausdruck greift auf Gesperrtes zu, oder ein Spielstand nennt eine verbotene Klasse |
| `IOException` | `java.io` | ein Spielstand lässt sich nicht lesen oder schreiben |

## Siehe auch

- [Alle Enums](pakete/enums.md)
- [Alle Exceptions](pakete/exceptions.md)
- [Aufbau des Spielstands](../save-schema.md)
- [Engine-API für Java](engine-api.md)
