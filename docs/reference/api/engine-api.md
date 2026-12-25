# Engine-API für Java

Diese Seite beschreibt jede Methode, die du in eigenem Java-Code brauchst: das Paket `de.swfdtf.game` für eigene Klassen, die vier Variablen der Java-Blöcke und das Paket `de.swfdtf.core.api` für Plugins. Alle übrigen öffentlichen Typen stehen in der [erzeugten Paketreferenz](pakete/index.md).

| Du schreibst | Du benutzt | Abschnitt |
| :--- | :--- | :--- |
| eine eigene `.java`-Klasse | `Game` und die Annotationen | [Paket `de.swfdtf.game`](#paket-deswfdtfgame) |
| einen Java-Block `@->{ }<<` | `state`, `persistent`, `engine`, `scene` | [Kontext der Java-Blöcke](#kontext-der-java-blöcke) |
| ein isoliertes Plugin | `IsolatedPlugin`, `PluginContext` | [Paket `de.swfdtf.core.api`](#paket-deswfdtfcoreapi) |
| ein Werkzeug oder eine Einbettung | alle Pakete | [Wegweiser](#wegweiser-zu-den-paketen) |

Der Haupt-Thread ist der Ablauf, in dem das Spiel rechnet und zeichnet. „Nein, nur Haupt-Thread“ heißt: Rufe die Methode nicht aus einem eigenen Thread auf. Die Regeln zu Sperren, Übersetzung und Spielstand stehen unter [Eingebettetes Java](embedded-java-scope.md).

## Paket `de.swfdtf.game`

Das Paket ist die stabile Schnittstelle für eigene Klassen. Es enthält 19 Typen:

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| [`Game`](#typ-game) | Interface | Einstieg in die Engine |
| [`GameVars`](#typ-gamevars) | Interface | Skriptvariablen |
| [`GameScene`](#typ-gamescene) | Interface | 2D-Bühne |
| [`GameAudio`](#typ-gameaudio) | Interface | Musik und Klänge |
| [`GameStage`](#typ-gamestage) | Interface | 3D-Bühne |
| [`GameLog`](#typ-gamelog) | Interface | Protokoll |
| [`GameCanvas`](#typ-gamecanvas) | Interface | Zeichnen und Eingaben in `@Draw` |
| [`Await`](#typ-await) | Klasse | Ergebnis, auf das ein Skript wartet |
| [`FakeGame`](#typ-fakegame) | Klasse | `Game` für Tests |
| [`VJava`](events-and-hooks.md#vjava) | Annotation | Methode im Skript aufrufbar machen |
| [`Save`](events-and-hooks.md#save) | Annotation | Feld speichern |
| [`Keep`](events-and-hooks.md#keep) | Annotation | Name beim Verschleiern behalten |
| [`EveryFrame`](events-and-hooks.md#everyframe) | Annotation | jeder Spiel-Takt |
| [`OnLabel`](events-and-hooks.md#onlabel) | Annotation | Betreten eines Labels |
| [`OnClick`](events-and-hooks.md#onclick) | Annotation | Klick auf ein Objekt |
| [`OnZone`](events-and-hooks.md#onzone) | Annotation | Betreten einer 3D-Zone |
| [`OnSave`](events-and-hooks.md#onsave) | Annotation | vor dem Speichern |
| [`OnLoad`](events-and-hooks.md#onload) | Annotation | nach dem Laden |
| [`Draw`](events-and-hooks.md#draw) | Annotation | Zeichnen |

Die zehn Annotationen haben keine Methoden außer `value()`. Sie sind mit Zeitpunkt und Reihenfolge unter [Ereignisse und Hooks](events-and-hooks.md) beschrieben.

## Typ `Game`

Du bekommst `Game` über ein Feld. Die Engine setzt jedes Feld vom Typ `Game`, bevor sie eine Methode oder ein Ereignis der Klasse aufruft. Im Konstruktor ist das Feld noch `null`. Sichtbarkeit und Name sind egal, auch geerbte und statische Felder werden gesetzt.

## `Game.vars`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liefert den Zugriff auf die Skriptvariablen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
GameVars vars();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`GameVars`](#typ-gamevars), nie `null`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Konto {
    Game game;

    @VJava public void einzahlen(int menge) {
        game.vars().set("gold", game.vars().getInt("gold", 0) + menge);
    }
}
```

## `Game.scene`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liefert den Zugriff auf Hintergrund und Figuren der 2D-Bühne.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
GameScene scene();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`GameScene`](#typ-gamescene), nie `null`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Kulisse {
    Game game;

    @VJava public void nacht() {
        game.scene().background("wald_nacht");
    }
}
```

## `Game.audio`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liefert den Zugriff auf Musik und Klänge.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
GameAudio audio();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`GameAudio`](#typ-gameaudio), nie `null`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Klang {
    Game game;

    @VJava public void alarm() {
        game.audio().sound("assets/audio/alarm.ogg");
    }
}
```

## `Game.stage3d`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liefert den Zugriff auf Objekte der 3D-Bühne.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
GameStage stage3d();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`GameStage`](#typ-gamestage), nie `null`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Lager {
    Game game;

    @VJava public void kiste() {
        game.stage3d().spawn("kiste", "kiste1", 0, 0, 2);
    }
}
```

## `Game.log`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liefert den Zugriff auf das Protokoll der Engine.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
GameLog log();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`GameLog`](#typ-gamelog), nie `null`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Pruefer {
    Game game;

    @OnLoad void geladen() {
        game.log().info("Spielstand geladen");
    }
}
```

## `Game.jump`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Springt ohne Rückkehr in ein Label. Der Sprung passiert nicht sofort, sondern sobald der laufende Aufruf beendet ist. Der Aufrufstapel des Skripts wird geleert. Mehrere Aufrufe: Der letzte gilt. Kommen `jump` und `call` im selben Aufruf vor, gewinnt `jump`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void jump(String label);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `label` | `String` | Name eines Labels im Projekt | Ja | keiner | Ziel. Gibt es das Label nicht, schreibt die Engine eine Warnung und springt nicht. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `label` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Falle {
    Game game;
    @Save int hp = 3;

    @VJava public void treffer() {
        hp--;
        if (hp <= 0) {
            game.jump("ende");
        }
    }
}
```

## `Game.call`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Ruft ein Label als Unterprogramm auf. Beendet das Label sich mit `return wert`, läuft `onReturn` mit diesem Wert, und das Skript geht an der alten Stelle weiter. Der offene Aufruf wird nicht gespeichert: Nach dem Laden läuft `onReturn` nicht mehr.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void call(String label, Consumer<Object> onReturn);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `label` | `String` | Name eines Labels im Projekt | Ja | keiner | Ziel. Gibt es das Label nicht, schreibt die Engine eine Warnung. |
| `onReturn` | `Consumer<Object>` | nicht `null` | Ja | keiner | Erhält den Wert von `return`, auch `null`. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `label` oder `onReturn` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Frage {
    Game game;

    @VJava public void stellen() {
        game.call("frage", antwort -> game.vars().set("antwort", antwort));
    }
}
```

## `Game.after`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Game` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Führt eine Aufgabe nach einer Spielzeit im Spiel-Takt aus. Die Zeit folgt `time_scale`. Sie läuft auch weiter, während ein Dialog wartet. Laden, Zurückrollen, ein neues Spiel und das Neuladen der Klassen löschen offene Aufgaben.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void after(double seconds, Runnable task);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `seconds` | `double` | Werte kleiner oder gleich 0: im nächsten Takt | Ja | keiner | Wartezeit in Spielsekunden. |
| `task` | `Runnable` | nicht `null` | Ja | keiner | Aufgabe. Eine Exception darin wird gemeldet, das Spiel läuft weiter. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `task` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Bombe {
    Game game;

    @VJava public void zuenden() {
        game.after(5.0, () -> game.jump("explosion"));
    }
}
```

## Typ `GameVars`

Zugriff auf dieselben Variablen, die das Skript mit `$ name = wert` setzt. Änderungen gehören zum Spielstand und zum Zurückrollen.

## `GameVars.get`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameVars` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liest eine Variable.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object get(String name);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |

### Rückgabewert

Der Wert als `Object` oder `null`, wenn die Variable fehlt. Welche Java-Typen vorkommen, steht unter [Typen](types-and-enums.md#werttypen-der-skriptsprache).

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `name` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Leser {
    Game game;

    @VJava public String wer() {
        Object name = game.vars().get("name");
        return name == null ? "Unbekannt" : name.toString();
    }
}
```

## `GameVars.set`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameVars` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Schreibt eine Variable. `null` löscht sie.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void set(String name, Object value);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `value` | `Object` | speicherbarer Wert oder `null` | Ja | keiner | Neuer Wert. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `name` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Schreiber {
    Game game;

    @VJava public void merke(String was) {
        game.vars().set("notiz", was);
        game.vars().set("alte_notiz", null);
    }
}
```

## `GameVars.getInt`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameVars` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liest eine Zahl als `int`. Nachkommastellen werden abgeschnitten. Texte wie `"5"` gelten hier nicht als Zahl.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
int getInt(String name, int fallback);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `fallback` | `int` | beliebig | Ja | keiner | Ersatzwert, wenn die Variable fehlt oder keine Zahl ist. |

### Rückgabewert

`int`: Wert oder Ersatzwert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `name` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Laden {
    Game game;

    @VJava public boolean kannKaufen(int preis) {
        return game.vars().getInt("gold", 0) >= preis;
    }
}
```

## Typ `GameScene`

Einfache Befehle für die 2D-Bühne. Übergänge und Animationen steuerst du im Skript, siehe [2D-Bühne](../statements/buehne-2d.md).

## `GameScene.background`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameScene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Setzt den Hintergrund. Wie `scene` im Skript entfernt der Aufruf alle Figuren und alle Bewegungen. Es gibt keinen Übergang.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void background(String image);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `image` | `String` | Bildname oder Dateipfad | Ja | keiner | Bild wie bei `scene`. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `image` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Reise {
    Game game;

    @VJava public void ankommen(String ort) {
        game.scene().background(ort);
    }
}
```

## `GameScene.show`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameScene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Stellt ein Bild an eine Position. Das erste Wort von `image` ist der Tag. Ein Bild mit demselben Tag wird ersetzt.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void show(String image, double x, double y);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `image` | `String` | Bildname oder Dateipfad | Ja | keiner | Bild wie bei `show`, zum Beispiel `lena froh`. |
| `x` | `double` | logische Pixel | Ja | keiner | Waagerechte Position. |
| `y` | `double` | logische Pixel | Ja | keiner | Senkrechte Position. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `image` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Auftritt {
    Game game;

    @VJava public void lena() {
        game.scene().show("lena froh", 960, 1080);
    }
}
```

## `GameScene.hide`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameScene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Entfernt eine Figur. Ist der Tag unbekannt, passiert nichts.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void hide(String tag);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `tag` | `String` | Tag eines Bildes | Ja | keiner | Erstes Wort des Bildnamens. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Abgang {
    Game game;

    @VJava public void lena() {
        game.scene().hide("lena");
    }
}
```

## Typ `GameAudio`

Einfache Befehle für Musik und Klänge. Lautstärke, Ein- und Ausblenden steuerst du im Skript, siehe [Audio](../statements/audio.md).

## `GameAudio.music`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameAudio` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Spielt eine Datei auf dem Kanal `music` in einer Schleife.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void music(String file);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `file` | `String` | Pfad im Projekt | Ja | keiner | Audiodatei. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Kampfmusik {
    Game game;

    @OnLabel("kampf") void start() {
        game.audio().music("assets/audio/kampf.ogg");
    }
}
```

## `GameAudio.stopMusic`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameAudio` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Hält die Musik sofort an.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void stopMusic();
```

### Argumente

Keine Argumente.

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Stille {
    Game game;

    @OnLabel("ruhe") void aus() {
        game.audio().stopMusic();
    }
}
```

## `GameAudio.sound`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameAudio` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Spielt eine Datei einmal auf dem Kanal `sound`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void sound(String file);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `file` | `String` | Pfad im Projekt | Ja | keiner | Audiodatei. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Tuer {
    Game game;

    @OnClick("tuer") void auf() {
        game.audio().sound("assets/audio/tuer.ogg");
    }
}
```

## Typ `GameStage`

Objekte der 3D-Bühne. Modelle sind Namen von `object3d` aus dem Skript, siehe [3D-Bühne](../statements/buehne-3d.md). Koordinaten sind Einheiten der 3D-Welt, `y` zeigt nach oben.

## `GameStage.spawn`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameStage` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Stellt ein Objekt in die Welt. Gibt es die Id schon, wird das alte Objekt ersetzt. Der Aufruf schaltet die 3D-Bühne ein, falls sie aus war. Gibt es die Vorlage nicht, entsteht ein Objekt ohne sichtbares Modell.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void spawn(String model, String id, double x, double y, double z);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `model` | `String` | Name einer `object3d`-Vorlage | Ja | keiner | Vorlage. |
| `id` | `String` | frei wählbar | Ja | keiner | Id der neuen Instanz. |
| `x` | `double` | beliebig | Ja | keiner | Position nach rechts. |
| `y` | `double` | beliebig | Ja | keiner | Position nach oben. |
| `z` | `double` | beliebig | Ja | keiner | Position in die Tiefe. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Schatz {
    Game game;

    @VJava public void verstecken() {
        game.stage3d().spawn("truhe", "schatz", 3, 0, -4);
    }
}
```

## `GameStage.despawn`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameStage` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Entfernt ein Objekt. Ist die Id unbekannt, passiert nichts.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void despawn(String id);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | Id einer Instanz | Ja | keiner | Objekt. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Sammler {
    Game game;

    @OnClick("muenze") void nehmen() {
        game.stage3d().despawn("muenze");
    }
}
```

## `GameStage.move`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameStage` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Setzt ein Objekt sofort an eine neue Position. Ist die Id unbekannt, passiert nichts. `player` und `camera` sind hier keine Sondernamen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void move(String id, double x, double y, double z);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | Id einer Instanz | Ja | keiner | Objekt. |
| `x` | `double` | beliebig | Ja | keiner | Neue Position nach rechts. |
| `y` | `double` | beliebig | Ja | keiner | Neue Position nach oben. |
| `z` | `double` | beliebig | Ja | keiner | Neue Position in die Tiefe. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Plattform {
    Game game;
    double zeit;

    @EveryFrame void schweben(double dt) {
        zeit += dt;
        game.stage3d().move("plattform", 0, 1 + Math.sin(zeit), 0);
    }
}
```

## `GameStage.position`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameStage` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liest die Position eines Objekts.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
double[] position(String id);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | Id, `"player"` oder `"camera"` | Ja | keiner | `"player"` ist die Spielfigur, `"camera"` die Kamera. |

### Rückgabewert

`double[]` mit drei Werten `x`, `y`, `z` oder `null`, wenn die Id unbekannt ist. Das Array ist eine Kopie.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Sensor {
    Game game;

    @VJava public boolean nah() {
        double[] p = game.stage3d().position("player");
        return p != null && Math.hypot(p[0], p[2]) < 2.0;
    }
}
```

## Typ `GameLog`

Meldungen im Protokoll der Engine und des Studios.

## `GameLog.info`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameLog` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt einen Hinweis.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void info(String message);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `message` | `String` | beliebig | Ja | keiner | Text. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Bericht {
    Game game;

    @OnSave void sichern() {
        game.log().info("Es wird gespeichert");
    }
}
```

## `GameLog.warn`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameLog` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt eine Warnung.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void warn(String message);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `message` | `String` | beliebig | Ja | keiner | Text. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Wache {
    Game game;

    @VJava public void pruefen(int wert) {
        if (wert < 0) {
            game.log().warn("Negativer Wert: " + wert);
        }
    }
}
```

## Typ `GameCanvas`

Zeichenfläche für `@Draw`. Der Ursprung ist oben links, Maße sind logische Pixel. Die Fläche gilt nur während des Aufrufs. Hebe sie nicht auf. Welche Eingaben ein Zeichner für sich behält, steht bei [`@Draw`](events-and-hooks.md#draw).

Farben schreibst du als `#rgb`, `#rgba`, `#rrggbb` oder `#rrggbbaa`. Eine falsche Farbe meldet einen Fehler in der Zeile deines Aufrufs.

## `GameCanvas.width`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Breite der Fläche.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
double width();
```

### Argumente

Keine Argumente.

### Rückgabewert

`double`: logische Pixel. Ohne Namen die Breite des Spiels, bei `@Draw("name")` die Breite des Widgets.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Balken {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.rect(0, 0, canvas.width(), 8, "#ffffff");
    }
}
```

## `GameCanvas.height`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Höhe der Fläche.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
double height();
```

### Argumente

Keine Argumente.

### Rückgabewert

`double`: logische Pixel. Ohne Namen die Höhe des Spiels, bei `@Draw("name")` die Höhe des Widgets.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Boden {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.rect(0, canvas.height() - 8, canvas.width(), 8, "#333333");
    }
}
```

## `GameCanvas.rect`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Zeichnet ein gefülltes Rechteck.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void rect(double x, double y, double w, double h, String color);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `x` | `double` | logische Pixel | Ja | keiner | Linke Kante. |
| `y` | `double` | logische Pixel | Ja | keiner | Obere Kante. |
| `w` | `double` | logische Pixel | Ja | keiner | Breite. |
| `h` | `double` | logische Pixel | Ja | keiner | Höhe. |
| `color` | `String` | `#rgb`, `#rgba`, `#rrggbb`, `#rrggbbaa` | Ja | keiner | Farbe. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalArgumentException` | `color` ist `null` oder kein gültiger Farbwert |

### Beispiel

```java
import de.swfdtf.game.*;

public class Leben {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.rect(40, 40, 300, 24, "#00000080");
        canvas.rect(40, 40, 180, 24, "#e33");
    }
}
```

## `GameCanvas.line`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Zeichnet eine Strecke.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void line(double x1, double y1, double x2, double y2, double width, String color);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `x1` | `double` | logische Pixel | Ja | keiner | Anfang waagerecht. |
| `y1` | `double` | logische Pixel | Ja | keiner | Anfang senkrecht. |
| `x2` | `double` | logische Pixel | Ja | keiner | Ende waagerecht. |
| `y2` | `double` | logische Pixel | Ja | keiner | Ende senkrecht. |
| `width` | `double` | logische Pixel | Ja | keiner | Strichbreite. |
| `color` | `String` | `#rgb`, `#rgba`, `#rrggbb`, `#rrggbbaa` | Ja | keiner | Farbe. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalArgumentException` | `color` ist `null` oder kein gültiger Farbwert |

### Beispiel

```java
import de.swfdtf.game.*;

public class Kreuz {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.line(900, 540, 1020, 540, 3, "#fff");
        canvas.line(960, 480, 960, 600, 3, "#fff");
    }
}
```

## `GameCanvas.image`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Zeichnet ein Bild und zieht es auf die angegebene Größe.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void image(String image, double x, double y, double w, double h);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `image` | `String` | Bildname oder Dateipfad, nicht `null` | Ja | keiner | Bild wie bei `show`. |
| `x` | `double` | logische Pixel | Ja | keiner | Linke Kante. |
| `y` | `double` | logische Pixel | Ja | keiner | Obere Kante. |
| `w` | `double` | logische Pixel | Ja | keiner | Breite. |
| `h` | `double` | logische Pixel | Ja | keiner | Höhe. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `image` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Symbol {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.image("assets/images/herz.png", 40, 40, 64, 64);
    }
}
```

## `GameCanvas.text`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Zeichnet eine Textzeile in 28 logischen Pixeln Höhe. Text-Tags wie `{b}` und Ausdrücke in eckigen Klammern werden nicht ausgewertet.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void text(String text, double x, double y, String color);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `text` | `String` | beliebig; `null` wird als `null` geschrieben | Ja | keiner | Text. |
| `x` | `double` | logische Pixel | Ja | keiner | Linke Kante. |
| `y` | `double` | logische Pixel | Ja | keiner | Grundlinie, nicht die Oberkante. |
| `color` | `String` | `#rgb`, `#rgba`, `#rrggbb`, `#rrggbbaa` | Ja | keiner | Farbe. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalArgumentException` | `color` ist `null` oder kein gültiger Farbwert |

### Beispiel

```java
import de.swfdtf.game.*;

public class Punkte {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.text("Punkte: 12", 40, 80, "#ffd700");
    }
}
```

## `GameCanvas.mouseX`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Waagerechte Position des Zeigers, bezogen auf die Fläche.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
double mouseX();
```

### Argumente

Keine Argumente.

### Rückgabewert

`double`: logische Pixel. `-1`, wenn der Zeichner gerade keine Eingaben bekommt.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Zeiger {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.rect(canvas.mouseX() - 4, canvas.mouseY() - 4, 8, 8, "#ff0000");
    }
}
```

## `GameCanvas.mouseY`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Senkrechte Position des Zeigers, bezogen auf die Fläche.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
double mouseY();
```

### Argumente

Keine Argumente.

### Rückgabewert

`double`: logische Pixel. `-1`, wenn der Zeichner gerade keine Eingaben bekommt.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Linie {
    @Draw void zeichne(GameCanvas canvas) {
        canvas.line(0, canvas.mouseY(), canvas.width(), canvas.mouseY(), 1, "#888");
    }
}
```

## `GameCanvas.clicked`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Fragt, ob in diesem Takt geklickt oder getippt wurde. Liegt unter dem Zeiger etwas, das dieser Zeichner gezeichnet hat, gehört ihm der Klick. Der Dialog schaltet dann nicht weiter.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean clicked();
```

### Argumente

Keine Argumente.

### Rückgabewert

`boolean`: `true` nur im Takt des Klicks.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Knopf {
    @Save int klicks;

    @Draw void zeichne(GameCanvas canvas) {
        canvas.rect(40, 40, 200, 60, "#2255aa");
        boolean drauf = canvas.mouseX() >= 40 && canvas.mouseX() < 240
                && canvas.mouseY() >= 40 && canvas.mouseY() < 100;
        if (drauf && canvas.clicked()) {
            klicks++;
        }
    }
}
```

## `GameCanvas.pressed`

**Kategorie:** Java-API | **Kontext:** Methode mit `@Draw` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `GameCanvas` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Fragt, ob eine Aktion in diesem Takt neu gedrückt wurde. Liefert die Methode `true`, gehört die Aktion diesem Zeichner. Der Dialog reagiert dann nicht darauf.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean pressed(String action);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `action` | `String` | `left`, `right`, `up`, `down`, `confirm`, `cancel` | Ja | keiner | Aktion, siehe Tabelle bei [`@Draw`](events-and-hooks.md#draw). Unbekannte Namen liefern `false`. |

### Rückgabewert

`boolean`: `true` nur im Takt des Drückens.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `action` ist `null` |

### Beispiel

```java
import de.swfdtf.game.*;

public class Auswahl {
    int zeile;

    @Draw void zeichne(GameCanvas canvas) {
        if (canvas.pressed("down")) {
            zeile++;
        }
        if (canvas.pressed("up")) {
            zeile = Math.max(0, zeile - 1);
        }
        canvas.text("Zeile " + zeile, 40, 80, "#fff");
    }
}
```

## Typ `Await`

Ein Ergebnis, das später kommt. Eine `@VJava`-Methode gibt es zurück, das Skript wartet mit `$ x = await Klasse.methode()`. Deine Klasse erfüllt es, zum Beispiel in `@Draw` oder `@OnClick`. Nach dem Laden ruft die Engine die Methode erneut auf.

## `new Await`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Await` | **Thread-Safety:** Ja

### Kurzbeschreibung

Erzeugt ein offenes Ergebnis. `T` ist der Typ des Werts.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
public Await()
```

### Argumente

Keine Argumente.

### Rückgabewert

Ein neues `Await<T>`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Tor {
    Await<Integer> offen;

    @VJava public Await<Integer> warten() {
        offen = new Await<>();
        return offen;
    }

    @OnClick("tor") void auf() {
        if (offen != null) {
            offen.complete(1);
        }
    }
}
```

## `Await.complete`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Await` | **Thread-Safety:** Ja

### Kurzbeschreibung

Erfüllt das Ergebnis. Nur der erste Aufruf zählt, weitere bleiben ohne Wirkung. Das Skript läuft im nächsten Takt weiter.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void complete(T result);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `result` | `T` | beliebig, auch `null` | Ja | keiner | Wert, den das Skript erhält. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Pforte {
    Await<Integer> offen;

    @VJava public Await<Integer> warten() {
        offen = new Await<>();
        return offen;
    }

    @OnClick("pforte") void auf() {
        if (offen != null) {
            offen.complete(1);
        }
    }
}
```

## `Await.isDone`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Await` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob das Ergebnis da ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isDone();
```

### Argumente

Keine Argumente.

### Rückgabewert

`boolean`: `true` nach dem ersten `complete`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Quiz {
    Await<String> offen = new Await<>();

    @Draw void zeichne(GameCanvas canvas) {
        if (!offen.isDone()) {
            canvas.text("Warte auf Antwort", 40, 80, "#fff");
        }
    }
}
```

## `Await.value`

**Kategorie:** Java-API | **Kontext:** eigene `.java`-Klasse | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `Await` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest das Ergebnis.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
T value();
```

### Argumente

Keine Argumente.

### Rückgabewert

`T`: der Wert oder `null`, solange nichts da ist.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Ergebnis {
    Await<Integer> offen = new Await<>();

    @VJava public int punkte() {
        return offen.isDone() ? offen.value() : 0;
    }
}
```

## Typ `FakeGame`

Ein `Game` ohne Fenster und ohne Skript. Damit testest du eigene Klassen, siehe [Testen mit FakeGame](../../how-to/embed-java.md#testen-mit-fakegame). `FakeGame` erfüllt alle Methoden von `Game`. Sie schreiben mit, statt etwas zu zeigen. `vars()` hält echte Werte.

| Aufruf an `Game` | Eintrag in `events()` |
| :--- | :--- |
| `scene().background("raum")` | `background raum` |
| `scene().show("lena froh", 0, 0)` | `show lena froh` |
| `scene().hide("lena")` | `hide lena` |
| `audio().music("a.ogg")` | `music a.ogg` |
| `audio().stopMusic()` | `stopMusic` |
| `audio().sound("b.ogg")` | `sound b.ogg` |
| `stage3d().spawn("kiste", "k1", 0, 0, 0)` | `spawn kiste k1` |
| `stage3d().despawn("k1")` | `despawn k1` |
| `log().info("Text")` | `info Text` |
| `log().warn("Text")` | `warn Text` |
| `call("frage", r -> { })` | `call frage` |

`jump` steht in `jumps()`. `after` und `stage3d().move` erzeugen keinen Eintrag.

## `new FakeGame`

**Kategorie:** Java-API | **Kontext:** Test | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `FakeGame` | **Thread-Safety:** Nein

### Kurzbeschreibung

Erzeugt eine leere Umgebung ohne Variablen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
public FakeGame()
```

### Argumente

Keine Argumente.

### Rückgabewert

Ein neues `FakeGame`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class Probe {
    public static void main(String[] args) {
        FakeGame game = new FakeGame();
        game.vars().set("gold", 5);
        System.out.println(game.vars().getInt("gold", 0));
    }
}
```

## `FakeGame.inject`

**Kategorie:** Java-API | **Kontext:** Test | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `FakeGame` | **Thread-Safety:** Nein

### Kurzbeschreibung

Setzt alle Felder vom Typ `Game` in einem Objekt auf dieses `FakeGame`. Geerbte, private und statische Felder zählen mit.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
<T> T inject(T target);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `target` | `T` | nicht `null` | Ja | keiner | Objekt deiner Klasse. |

### Rückgabewert

`T`: dasselbe Objekt, damit du weiter aufrufen kannst.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `target` ist `null` |
| `IllegalStateException` | ein Feld lässt sich nicht setzen, zum Beispiel ein `static final`-Feld |

### Beispiel

```java
import de.swfdtf.game.*;

public class InjectProbe {
    static class Held {
        Game game;

        void los() {
            game.jump("start");
        }
    }

    public static void main(String[] args) {
        FakeGame game = new FakeGame();
        game.inject(new Held()).los();
        System.out.println(game.jumps());
    }
}
```

## `FakeGame.events`

**Kategorie:** Java-API | **Kontext:** Test | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `FakeGame` | **Thread-Safety:** Nein

### Kurzbeschreibung

Liefert das Protokoll aller Aufrufe in Reihenfolge.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
List<String> events();
```

### Argumente

Keine Argumente.

### Rückgabewert

`List<String>`: die echte, veränderliche Liste. `events().clear()` leert sie zwischen zwei Prüfungen.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class EventsProbe {
    public static void main(String[] args) {
        FakeGame game = new FakeGame();
        game.audio().sound("klick.ogg");
        System.out.println(game.events());
    }
}
```

## `FakeGame.jumps`

**Kategorie:** Java-API | **Kontext:** Test | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `FakeGame` | **Thread-Safety:** Nein

### Kurzbeschreibung

Liefert die Ziele aller `jump`-Aufrufe.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
List<String> jumps();
```

### Argumente

Keine Argumente.

### Rückgabewert

`List<String>`: die echte, veränderliche Liste.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class JumpsProbe {
    public static void main(String[] args) {
        FakeGame game = new FakeGame();
        game.jump("ende");
        System.out.println(game.jumps());
    }
}
```

## `FakeGame.advance`

**Kategorie:** Java-API | **Kontext:** Test | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `FakeGame` | **Thread-Safety:** Nein

### Kurzbeschreibung

Lässt Spielzeit vergehen und führt fällige `after`-Aufgaben aus. `@EveryFrame`-Methoden ruft es nicht auf. Aufgaben, die dabei neu entstehen, laufen erst beim nächsten `advance`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void advance(double seconds);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `seconds` | `double` | ab 0 | Ja | keiner | Vergangene Sekunden. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.game.*;

public class AdvanceProbe {
    public static void main(String[] args) {
        FakeGame game = new FakeGame();
        game.after(2.0, () -> game.jump("ende"));
        game.advance(2.0);
        System.out.println(game.jumps());
    }
}
```

## `FakeGame.returnFrom`

**Kategorie:** Java-API | **Kontext:** Test | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.game`, Typ `FakeGame` | **Thread-Safety:** Nein

### Kurzbeschreibung

Beendet einen offenen `call` und ruft dessen `onReturn` auf.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void returnFrom(String label, Object value);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `label` | `String` | Ziel eines früheren `call` | Ja | keiner | Label. |
| `value` | `Object` | beliebig, auch `null` | Ja | keiner | Rückgabewert. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalStateException` | es gibt keinen offenen Aufruf dieses Labels |

### Beispiel

```java
import de.swfdtf.game.*;

public class ReturnProbe {
    public static void main(String[] args) {
        FakeGame game = new FakeGame();
        game.call("frage", r -> game.vars().set("antwort", r));
        game.returnFrom("frage", 3);
        System.out.println(game.vars().get("antwort"));
    }
}
```

## Kontext der Java-Blöcke

In einem Java-Block `@->{ }<<` gibt es kein `Game`. Stattdessen stehen vier Variablen bereit. Eine Klasse namens „EngineBlock“ gibt es nicht. Der Kontext ist die Methode `VJavaExecutable.execute(state, persistent, engine, scene)`.

Alle vier Objekte bekommt auch eine Bibliothek oder ein Werkzeug über `ScriptSession`, siehe [KAGAYAKI als Bibliothek](../../how-to/use-as-library.md).

## Typ `StateStore`

Die Skriptvariablen, in Blöcken `state`. Paket `de.swfdtf.state`. Alle Methoden sind gegen gleichzeitige Zugriffe gesichert. Einzelne Aufrufe hintereinander sind es nicht, nimm dafür `transaction`.

## `state.set`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt eine Variable. `null` löscht sie.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void set(String key, Object value);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `value` | `Object` | speicherbarer Wert oder `null` | Ja | keiner | Neuer Wert. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("gold", 10);
    }<<
    "Fertig."
```

## `state.get`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest eine Variable.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object get(String key);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |

### Rückgabewert

`Object` oder `null`, wenn sie fehlt.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        Object gold = state.get("gold");
        state.set("da", gold != null);
    }<<
    "Fertig."
```

## `state.getOrDefault`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest eine Variable mit Ersatzwert.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object getOrDefault(String key, Object defaultValue);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `defaultValue` | `Object` | beliebig | Ja | keiner | Gilt, wenn die Variable fehlt. |

### Rückgabewert

`Object`: Wert oder Ersatzwert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("ort", state.getOrDefault("ort", "Wald"));
    }<<
    "Fertig."
```

## `state.getString`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest eine Variable als Text. Andere Typen werden mit `String.valueOf` umgewandelt.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String getString(String key, String defaultValue);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `defaultValue` | `String` | beliebig | Ja | keiner | Gilt, wenn die Variable fehlt. |

### Rückgabewert

`String`: Text oder Ersatzwert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("gruss", "Hallo " + state.getString("name", "du"));
    }<<
    "Fertig."
```

## `state.getInt`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest eine Variable als `int`. Kommazahlen werden abgeschnitten, Texte wie `"12"` umgewandelt.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
int getInt(String key, int defaultValue);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `defaultValue` | `int` | beliebig | Ja | keiner | Gilt, wenn die Variable fehlt oder keine Zahl ist. |

### Rückgabewert

`int`: Wert oder Ersatzwert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("gold", state.getInt("gold", 0) + 1);
    }<<
    "Fertig."
```

## `state.getDouble`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest eine Variable als `double`. Texte wie `"1.5"` werden umgewandelt.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
double getDouble(String key, double defaultValue);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `defaultValue` | `double` | beliebig | Ja | keiner | Gilt, wenn die Variable fehlt oder keine Zahl ist. |

### Rückgabewert

`double`: Wert oder Ersatzwert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("tempo", state.getDouble("tempo", 1.0) * 1.5);
    }<<
    "Fertig."
```

## `state.getBoolean`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest eine Variable als Wahrheitswert. Zahlen sind wahr, wenn sie nicht 0 sind. Die Texte `true` und `false` gelten wörtlich, andere Texte sind wahr, wenn sie nicht leer sind. Jeder andere Wert ist wahr.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean getBoolean(String key, boolean defaultValue);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `defaultValue` | `boolean` | `true`, `false` | Ja | keiner | Gilt, wenn die Variable fehlt. |

### Rückgabewert

`boolean`: Wert oder Ersatzwert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        if (!state.getBoolean("begruesst", false)) {
            state.set("begruesst", true);
        }
    }<<
    "Fertig."
```

## `state.has`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob eine Variable gesetzt ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean has(String key);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |

### Rückgabewert

`boolean`: `true`, wenn sie existiert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("neu", !state.has("gold"));
    }<<
    "Fertig."
```

## `state.remove`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Löscht eine Variable.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object remove(String key);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |

### Rückgabewert

`Object`: alter Wert oder `null`.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        Object alt = state.remove("schluessel");
        engine.logInfo("Entfernt: " + alt);
    }<<
    "Fertig."
```

## `state.keys`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Namen aller Variablen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Set<String> keys();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Set<String>`: unveränderliche Kopie. Die Reihenfolge ist nicht festgelegt.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("anzahl", state.keys().size());
    }<<
    "Fertig."
```

## `state.snapshotMap`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Kopiert alle Variablen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Map<String, Object> snapshotMap();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Map<String, Object>`: tiefe Kopie zum Aufheben.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        Map<String, Object> vorher = state.snapshotMap();
        state.set("gold", 99);
        state.restoreMap(vorher);
    }<<
    "Fertig."
```

## `state.restoreMap`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Ersetzt alle Variablen durch den Inhalt einer Map. Variablen, die nicht darin stehen, verschwinden.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void restoreMap(Map<String, Object> snapshot);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `snapshot` | `Map<String, Object>` | nicht `null` | Ja | keiner | Meist aus `snapshotMap()`. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `snapshot` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        Map<String, Object> vorher = state.snapshotMap();
        state.remove("gold");
        state.restoreMap(vorher);
    }<<
    "Fertig."
```

## `state.blockRollback`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Setzt eine Grenze: Der Spieler kann nicht mehr hinter diese Stelle zurückrollen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void blockRollback();
```

### Argumente

Keine Argumente.

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("wurf", new Random().nextInt(6) + 1);
        state.blockRollback();
    }<<
    "Fertig."
```

## `state.isRollbackBlocked`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob an der jetzigen Stelle eine Grenze gilt.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isRollbackBlocked();
```

### Argumente

Keine Argumente.

### Rückgabewert

`boolean`: `true`, wenn Zurückrollen gesperrt ist.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("fest", state.isRollbackBlocked());
    }<<
    "Fertig."
```

## `state.transaction`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Führt mehrere Änderungen zusammen aus. Wirft der Code eine `RuntimeException`, werden alle Änderungen zurückgenommen und die Exception weitergegeben.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void transaction(Consumer<StateStore> block);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `block` | `Consumer<StateStore>` | nicht `null` | Ja | keiner | Code mit den Änderungen. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `block` ist `null` |
| `RuntimeException` | die Exception aus deinem Code |

### Beispiel

```vjava
label start:
    @->{
        state.transaction(s -> {
            s.set("gold", s.getInt("gold", 0) - 5);
            s.set("schwert", true);
        });
    }<<
    "Fertig."
```

## `state.clear`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.StateStore`, Variable `state` | **Thread-Safety:** Ja

### Kurzbeschreibung

Löscht alle Variablen und alle Punkte zum Zurückrollen. Im laufenden Spiel brauchst du das fast nie.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void clear();
```

### Argumente

Keine Argumente.

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        if (state.getBoolean("alles_vergessen", false)) {
            state.clear();
        }
    }<<
    "Fertig."
```

## Typ `PersistentAccess`

Daten, die für alle Spielstände gelten, in Blöcken `persistent`. Paket `de.swfdtf.state`. Sie liegen in `saves/persistent.dat` und werden nicht zurückgerollt. Jedes `set` und jede neue Freischaltung schreibt die Datei sofort. Vermeide solche Aufrufe in jedem Takt.

## `persistent.set`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt einen dauerhaften Wert. `null` löscht ihn. Lege keine Objekte von Block-Klassen ab, siehe [Savegame](embedded-java-scope.md#savegame).

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void set(String key, Object value);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `value` | `Object` | speicherbarer Wert oder `null` | Ja | keiner | Neuer Wert. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |
| `UncheckedIOException` | die Datei lässt sich nicht schreiben |

### Beispiel

```vjava
label start:
    @->{
        persistent.set("durchlauf", 2);
    }<<
    "Fertig."
```

## `persistent.get`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest einen dauerhaften Wert.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object get(String key);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |

### Rückgabewert

`Object` oder `null`, wenn er fehlt.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        Object durchlauf = persistent.get("durchlauf");
        state.set("neuling", durchlauf == null);
    }<<
    "Fertig."
```

## `persistent.getOrDefault`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest einen dauerhaften Wert mit Ersatzwert.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object getOrDefault(String key, Object defaultValue);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |
| `defaultValue` | `Object` | beliebig | Ja | keiner | Gilt, wenn der Wert fehlt. |

### Rückgabewert

`Object`: Wert oder Ersatzwert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        Number n = (Number) persistent.getOrDefault("starts", 0);
        persistent.set("starts", n.intValue() + 1);
    }<<
    "Fertig."
```

## `persistent.has`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob ein dauerhafter Wert gesetzt ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean has(String key);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name ohne `$`. |

### Rückgabewert

`boolean`: `true`, wenn er existiert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("schon_gespielt", persistent.has("starts"));
    }<<
    "Fertig."
```

## `persistent.markLineRead`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Merkt eine Dialogzeile als gelesen. Die Engine tut das selbst. Die Datei wird erst beim nächsten Speichern geschrieben. `null` und leere Texte werden übergangen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void markLineRead(String lineId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `lineId` | `String` | Zeilen-Id | Ja | keiner | Id der Dialogzeile. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        persistent.markLineRead("intro_1");
    }<<
    "Fertig."
```

## `persistent.isLineRead`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob eine Dialogzeile gelesen wurde.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isLineRead(String lineId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `lineId` | `String` | Zeilen-Id | Ja | keiner | Id der Dialogzeile. |

### Rückgabewert

`boolean`: `true`, wenn sie gelesen ist. `null` ergibt `false`.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("bekannt", persistent.isLineRead("intro_1"));
    }<<
    "Fertig."
```

## `persistent.unlockCg`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schaltet ein Galeriebild frei. Ist die Id neu, wird die Datei sofort geschrieben.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void unlockCg(String cgId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `cgId` | `String` | Id | Ja | keiner | Frei gewählte Id. `null` und leere Texte werden übergangen. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `UncheckedIOException` | die Datei lässt sich nicht schreiben |

### Beispiel

```vjava
label start:
    @->{
        persistent.unlockCg("cg_1");
    }<<
    "Fertig."
```

## `persistent.isCgUnlocked`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob ein Galeriebild freigeschaltet ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isCgUnlocked(String cgId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `cgId` | `String` | Id | Ja | keiner | Id. `null` ergibt `false`. |

### Rückgabewert

`boolean`: `true`, wenn freigeschaltet.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("frei", persistent.isCgUnlocked("cg_1"));
    }<<
    "Fertig."
```

## `persistent.getUnlockedCgs`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Ids aller freigeschalteten Galeriebilder.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Set<String> getUnlockedCgs();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Set<String>`: unveränderliche Kopie.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("anzahl", persistent.getUnlockedCgs().size());
    }<<
    "Fertig."
```

## `persistent.unlockTrack`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schaltet ein Musikstück frei. Ist die Id neu, wird die Datei sofort geschrieben.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void unlockTrack(String trackId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `trackId` | `String` | Id | Ja | keiner | Frei gewählte Id. `null` und leere Texte werden übergangen. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `UncheckedIOException` | die Datei lässt sich nicht schreiben |

### Beispiel

```vjava
label start:
    @->{
        persistent.unlockTrack("track_1");
    }<<
    "Fertig."
```

## `persistent.isTrackUnlocked`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob ein Musikstück freigeschaltet ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isTrackUnlocked(String trackId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `trackId` | `String` | Id | Ja | keiner | Id. `null` ergibt `false`. |

### Rückgabewert

`boolean`: `true`, wenn freigeschaltet.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("frei", persistent.isTrackUnlocked("track_1"));
    }<<
    "Fertig."
```

## `persistent.getUnlockedTracks`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Ids aller freigeschalteten Musikstücke.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Set<String> getUnlockedTracks();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Set<String>`: unveränderliche Kopie.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("anzahl", persistent.getUnlockedTracks().size());
    }<<
    "Fertig."
```

## `persistent.unlockEnding`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schaltet ein Ende frei. Ist die Id neu, wird die Datei sofort geschrieben.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void unlockEnding(String endingId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `endingId` | `String` | Id | Ja | keiner | Frei gewählte Id. `null` und leere Texte werden übergangen. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `UncheckedIOException` | die Datei lässt sich nicht schreiben |

### Beispiel

```vjava
label start:
    @->{
        persistent.unlockEnding("ending_1");
    }<<
    "Fertig."
```

## `persistent.isEndingUnlocked`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob ein Ende freigeschaltet ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isEndingUnlocked(String endingId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `endingId` | `String` | Id | Ja | keiner | Id. `null` ergibt `false`. |

### Rückgabewert

`boolean`: `true`, wenn freigeschaltet.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("frei", persistent.isEndingUnlocked("ending_1"));
    }<<
    "Fertig."
```

## `persistent.getUnlockedEndings`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Ids aller freigeschalteten Enden.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Set<String> getUnlockedEndings();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Set<String>`: unveränderliche Kopie.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("anzahl", persistent.getUnlockedEndings().size());
    }<<
    "Fertig."
```

## `persistent.unlockAchievement`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schaltet einen Erfolg frei. Ist die Id neu, wird die Datei sofort geschrieben.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void unlockAchievement(String achievementId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `achievementId` | `String` | Id | Ja | keiner | Frei gewählte Id. `null` und leere Texte werden übergangen. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `UncheckedIOException` | die Datei lässt sich nicht schreiben |

### Beispiel

```vjava
label start:
    @->{
        persistent.unlockAchievement("achievement_1");
    }<<
    "Fertig."
```

## `persistent.isAchievementUnlocked`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob ein Erfolg freigeschaltet ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isAchievementUnlocked(String achievementId);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `achievementId` | `String` | Id | Ja | keiner | Id. `null` ergibt `false`. |

### Rückgabewert

`boolean`: `true`, wenn freigeschaltet.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("frei", persistent.isAchievementUnlocked("achievement_1"));
    }<<
    "Fertig."
```

## `persistent.getUnlockedAchievements`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.state.PersistentAccess`, Variable `persistent` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Ids aller freigeschalteten Erfolge.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Set<String> getUnlockedAchievements();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Set<String>`: unveränderliche Kopie.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("anzahl", persistent.getUnlockedAchievements().size());
    }<<
    "Fertig."
```

## Typ `EngineAPI`

Der Zugang zur Engine, in Blöcken `engine`. Paket `de.swfdtf.core`.

| Konstante | Wert | Bedeutung |
| :--- | :--- | :--- |
| `ENGINE_VERSION` | `KAGAYAKI <Version>` | Name und Version der Engine |
| `RENDER_BACKEND_NAME` | `LWJGL 3 / OpenGL 3.3 Core` | Name der Grafikausgabe am Desktop |
| `RENDER_BACKEND_PROPERTY` | `render.backend` | Eigenschaft, mit der andere Plattformen ihre Grafikausgabe nennen |

## `new EngineAPI`

**Kategorie:** Java-API | **Kontext:** Bibliothek, Test, Werkzeug | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI` | **Thread-Safety:** Ja

### Kurzbeschreibung

Erzeugt eine Engine-Fassade. Im Spiel macht das die Anwendung. Du brauchst es für Tests und eingebettete Sitzungen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
public EngineAPI(EngineConfig config)
public EngineAPI(EngineConfig config, ProjectDescriptor projectDescriptor,
                 EngineLogger logger, GameClock clock, InputManager input)
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `config` | `EngineConfig` | nicht `null` | Ja | keiner | Einstellungen des Laufs. |
| `projectDescriptor` | `ProjectDescriptor` | beliebig | nur zweite Form | Standard | Projektangaben. `null` ergibt einen Standard mit dem Titel `KAGAYAKI`. |
| `logger` | `EngineLogger` | nicht `null` | nur zweite Form | neu | Protokoll. |
| `clock` | `GameClock` | nicht `null` | nur zweite Form | neu | Uhr. |
| `input` | `InputManager` | nicht `null` | nur zweite Form | neu | Eingaben. |

### Rückgabewert

Ein neues `EngineAPI`.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | ein Pflichtwert ist `null` |

### Beispiel

```java
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;

public class Umgebung {
    static EngineAPI headless() {
        return new EngineAPI(EngineConfig.builder().headless(true).build());
    }
}
```

## `engine.logInfo`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt einen Hinweis ins Protokoll. Die Kategorie ist `Script`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void logInfo(String message);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `message` | `String` | beliebig | Ja | keiner | Text. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        engine.logInfo("Kapitel 1 beginnt");
    }<<
    "Fertig."
```

## `engine.logWarn`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt eine Warnung ins Protokoll.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void logWarn(String message);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `message` | `String` | beliebig | Ja | keiner | Text. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        engine.logWarn("Kein Gold gesetzt");
    }<<
    "Fertig."
```

## `engine.logError`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt einen Fehler ins Protokoll, auf Wunsch mit Exception.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void logError(String message);
void logError(String message, Throwable throwable);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `message` | `String` | beliebig | Ja | keiner | Text. |
| `throwable` | `Throwable` | beliebig | nur zweite Form | keiner | Ursache mit Stapelspur. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        try {
            Integer.parseInt("x");
        } catch (NumberFormatException ex) {
            engine.logError("Zahl falsch", ex);
        }
    }<<
    "Fertig."
```

## `engine.logDebug`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt eine Meldung für die Fehlersuche.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void logDebug(String message);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `message` | `String` | beliebig | Ja | keiner | Text. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        engine.logDebug("Variablen: " + state.keys());
    }<<
    "Fertig."
```

## `engine.getConfig`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Einstellungen dieses Laufs.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
EngineConfig getConfig();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`EngineConfig`](pakete/de.swfdtf.core-1.md), unveränderlich. Enthält unter anderem `logicalWidth()`, `logicalHeight()`, `projectDir()` und `headless()`.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("breite", engine.getConfig().logicalWidth());
    }<<
    "Fertig."
```

## `engine.getProjectDescriptor`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Angaben aus `project.vjava.json`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
ProjectDescriptor getProjectDescriptor();
```

### Argumente

Keine Argumente.

### Rückgabewert

`ProjectDescriptor` des geladenen Projekts.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("titel", engine.getProjectDescriptor().getTitle());
    }<<
    "Fertig."
```

## `engine.setProjectDescriptor`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Ersetzt die Projektangaben im Speicher. Die Datei bleibt unverändert.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void setProjectDescriptor(ProjectDescriptor descriptor);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `descriptor` | `ProjectDescriptor` | nicht `null` | Ja | keiner | Neue Angaben. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `descriptor` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        ProjectDescriptor projekt = engine.getProjectDescriptor();
        engine.setProjectDescriptor(projekt);
    }<<
    "Fertig."
```

## `engine.getClock`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Der Aufruf ja, das gelieferte Objekt nur auf dem Haupt-Thread

### Kurzbeschreibung

Liefert die Uhr der Simulation. Ein Takt dauert 1/60 Sekunde.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
GameClock getClock();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`GameClock`](pakete/de.swfdtf.core-2.md) mit `getTotalTimeSeconds()`, `getTickCount()`, `isPaused()`, `setPaused(boolean)`, `getTimeScale()` und `setTimeScale(double)`.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("spielzeit", engine.getClock().getTotalTimeSeconds());
    }<<
    "Fertig."
```

## `engine.getInput`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Der Aufruf ja, das gelieferte Objekt nur auf dem Haupt-Thread

### Kurzbeschreibung

Liefert den Zustand von Tastatur, Maus und Gamepad.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
InputManager getInput();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`InputManager`](#typ-inputmanager). Tastencodes sind die von GLFW.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("umschalt", engine.getInput().isShiftDown());
    }<<
    "Fertig."
```

## `engine.getLogger`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert das Protokoll mit eigenen Kategorien und Zuhörern.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
EngineLogger getLogger();
```

### Argumente

Keine Argumente.

### Rückgabewert

[`EngineLogger`](pakete/de.swfdtf.core-2.md). Stufen stehen unter [`EngineLogger.Level`](types-and-enums.md#engineloggerlevel).

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        engine.getLogger().info("Kampf", "Runde beginnt");
    }<<
    "Fertig."
```

## `engine.requestQuit`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Bittet die Anwendung, am Ende des Bildes zu beenden.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void requestQuit();
```

### Argumente

Keine Argumente.

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        if (state.getBoolean("schluss", false)) {
            engine.requestQuit();
        }
    }<<
    "Fertig."
```

## `engine.isQuitRequested`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob das Beenden angefordert wurde.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean isQuitRequested();
```

### Argumente

Keine Argumente.

### Rückgabewert

`boolean`: `true` nach `requestQuit()`.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("endet", engine.isQuitRequested());
    }<<
    "Fertig."
```

## `engine.requestLiveReload`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Bittet die Engine, Skripte und Dateien im nächsten Bild neu zu laden. Bei Fehlern läuft die alte Fassung weiter.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void requestLiveReload();
```

### Argumente

Keine Argumente.

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        if (state.getBoolean("neu_laden", false)) {
            engine.requestLiveReload();
        }
    }<<
    "Fertig."
```

## `engine.consumeLiveReloadRequested`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest die Bitte um Neuladen und löscht sie. Das ist für die Hauptschleife gedacht. Rufst du es selbst auf, geht die Bitte verloren.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean consumeLiveReloadRequested();
```

### Argumente

Keine Argumente.

### Rückgabewert

`boolean`: `true`, wenn eine Bitte offen war.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        boolean offen = engine.consumeLiveReloadRequested();
        engine.logDebug("Neuladen offen: " + offen);
    }<<
    "Fertig."
```

## `engine.getEngineVersion`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert Name und Version der Engine.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String getEngineVersion();
```

### Argumente

Keine Argumente.

### Rückgabewert

`String`: Wert von `ENGINE_VERSION`.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("engine", engine.getEngineVersion());
    }<<
    "Fertig."
```

## `engine.getRenderBackendName`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert den Namen der Grafikausgabe.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String getRenderBackendName();
```

### Argumente

Keine Argumente.

### Rückgabewert

`String`: Eigenschaft `render.backend` oder `RENDER_BACKEND_NAME`.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        engine.logInfo(engine.getRenderBackendName());
    }<<
    "Fertig."
```

## `engine.getProperty`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liest eine freie Eigenschaft. Eigenschaften gelten nur für diesen Lauf und werden nicht gespeichert.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object getProperty(String key);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name der Eigenschaft. |

### Rückgabewert

`Object` oder `null`.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        Object tempo = engine.getProperty("mein.tempo");
        state.set("tempo_da", tempo != null);
    }<<
    "Fertig."
```

## `engine.setProperty`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt eine freie Eigenschaft. `null` löscht sie.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void setProperty(String key, Object value);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name der Eigenschaft. |
| `value` | `Object` | beliebig oder `null` | Ja | keiner | Neuer Wert. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        engine.setProperty("mein.tempo", 2.0);
    }<<
    "Fertig."
```

## `engine.removeProperty`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Löscht eine freie Eigenschaft.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Object removeProperty(String key);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | nicht `null` | Ja | keiner | Name der Eigenschaft. |

### Rückgabewert

`Object`: alter Wert oder `null`.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `key` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        engine.removeProperty("mein.tempo");
    }<<
    "Fertig."
```

## `engine.getPropertiesSnapshot`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Kopiert alle freien Eigenschaften.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Map<String, Object> getPropertiesSnapshot();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Map<String, Object>`: unveränderliche Kopie.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("anzahl", engine.getPropertiesSnapshot().size());
    }<<
    "Fertig."
```

## `engine.registerService`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Legt ein Objekt unter einem Typ ab, damit anderer Code es findet. Ein vorhandener Dienst wird ersetzt.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
<T> void registerService(Class<T> serviceType, T instance);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `serviceType` | `Class<T>` | nicht `null` | Ja | keiner | Klasse oder Interface, unter dem der Dienst liegt. |
| `instance` | `T` | nicht `null` | Ja | keiner | Das Objekt. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | ein Argument ist `null` |
| `IllegalArgumentException` | `instance` passt nicht zum Typ |

### Beispiel

```vjava
label start:
    @->{
        engine.registerService(Random.class, new Random(42));
    }<<
    "Fertig."
```

## `engine.getService`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Sucht einen Dienst. Welche es gibt, zeigt die [Liste der Dienste](#dienste-im-spiel).

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
<T> T getService(Class<T> serviceType);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `serviceType` | `Class<T>` | nicht `null` | Ja | keiner | Klasse oder Interface, unter dem der Dienst liegt. |

### Rückgabewert

`T` oder `null`, wenn es ihn nicht gibt.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `serviceType` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        SaveManager saves = engine.getService(SaveManager.class);
        state.set("speicherbar", saves != null);
    }<<
    "Fertig."
```

## `engine.requireService`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Sucht einen Dienst, der da sein muss.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
<T> T requireService(Class<T> serviceType);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `serviceType` | `Class<T>` | nicht `null` | Ja | keiner | Klasse oder Interface, unter dem der Dienst liegt. |

### Rückgabewert

`T`, nie `null`.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `serviceType` ist `null` |
| `IllegalStateException` | der Dienst fehlt |

### Beispiel

```vjava
label start:
    @->{
        engine.requireService(HistoryLog.class).getEntries();
    }<<
    "Fertig."
```

## `engine.hasService`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Fragt, ob ein Dienst angemeldet ist.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean hasService(Class<?> serviceType);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `serviceType` | `Class<?>` | nicht `null` | Ja | keiner | Typ des Dienstes. |

### Rückgabewert

`boolean`.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `serviceType` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        state.set("galerie", engine.hasService(GalleryManager.class));
    }<<
    "Fertig."
```

## `engine.unregisterService`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.EngineAPI`, Variable `engine` | **Thread-Safety:** Ja

### Kurzbeschreibung

Meldet einen Dienst ab. Entferne nur Dienste, die du selbst angemeldet hast.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void unregisterService(Class<?> serviceType);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `serviceType` | `Class<?>` | nicht `null` | Ja | keiner | Typ des Dienstes. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `serviceType` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        engine.registerService(Random.class, new Random());
        engine.unregisterService(Random.class);
    }<<
    "Fertig."
```

## Dienste im Spiel

Diese Typen findest du mit `engine.getService(Typ.class)`. Die Spalte „Import“ sagt, ob der Typ in Java-Blöcken ohne eigenen Import da ist.

| Angemeldet von | Dienste | Import |
| :--- | :--- | :--- |
| Skriptlaufzeit | `StateStore`, `PersistentAccess`, `SceneController` | vorhanden |
| Skriptlaufzeit | `ScriptRuntime` | `de.swfdtf.parser` |
| Sitzung | `RevertableStateStore`, `PersistentState`, `PreferencesState`, `SessionState`, `HistoryLog`, `SaveManager`, `SaveMigrationService`, `LocalizationManager`, `AchievementManager`, `GalleryManager`, `EndingsManager` | siehe [Paketreferenz](pakete/index.md) |
| Sitzung | `ScriptSession` | `de.swfdtf.parser` |
| Spiel mit Fenster | `Stage3DMeshes`, `TextureManager`, `FontManager`, `AudioEngine`, `AudioDuckingController`, `AmbientCrossfadeMixer`, `AudioCueRegistry`, `ClosedCaptionQueue`, `VoicePlaybackBookmark`, `LipSyncAnalyzer`, `TextToSpeechService`, `AnimationEngine`, `TransitionManager`, `ScreenManager`, `AutoSaveScheduler`, `KeybindingRemapper`, `GamepadNavigationRouter`, `ColorBlindnessFilter`, `ColorVisionSupport`, `CodexGlossaryManager`, `ChapterRegistry`, `RelationshipAffinityTracker`, `QuoteBook`, `Screen` | siehe [Paketreferenz](pakete/index.md) |
| Anwendung | `SceneGraph`, `EngineApplication`, `PluginRegistry`, `ResourceProvider`, `InputLatencyTracker`, `IRenderPipeline`, `GameHost` | siehe [Paketreferenz](pakete/index.md) |
| Plattform | `GlfwPointerBridge`, `PointerFrameStream`, `DeviceTextScale` | siehe [Paketreferenz](pakete/index.md) |
| Studio | `VariableWatchpointManager`, `ScriptDebugger`, `StudioCommandPalette`, `StudioWindowController`, `SafeAreaProvider` | siehe [Paketreferenz](pakete/index.md) |

Ohne Fenster, etwa in Tests, gibt es nur die Dienste der Skriptlaufzeit und der Sitzung. `EngineEventBus` meldet niemand an.

Mit `ScriptRuntime` kannst du aus einem Block in ein Label springen. Der Sprung gilt, sobald der Block fertig ist:

```vjava
label start:
    @->{
        engine.requireService(de.swfdtf.parser.ScriptRuntime.class).jumpToLabel("ende");
    }<<
    "Diese Zeile kommt nicht."
    return

label ende:
    "Ende."
```

## Typ `SceneController`

Die 2D-Bühne, in Blöcken `scene`. Paket `de.swfdtf.graphics`. Die Tabelle nennt nur das, was du in Spielen brauchst. Alle Methoden stehen in der [Paketreferenz](pakete/de.swfdtf.graphics-11.md).

## `scene.setScene`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Setzt den Hintergrund und entfernt alle Figuren und Bewegungen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void setScene(String sceneName, String transitionExpr);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `sceneName` | `String` | Bildname oder Dateipfad | Ja | keiner | Bild wie bei `scene`. |
| `transitionExpr` | `String` | Übergang wie nach `with` oder `null` | Ja | keiner | Übergang. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `sceneName` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        scene.setScene("wald", "dissolve");
    }<<
    "Fertig."
```

## `scene.showSprite`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Zeigt eine Figur. Ist der Tag schon da und fehlt die Position, bleibt die alte Position.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
SpriteNode showSprite(String tag, List<String> attributes,
        String positionOrTransform, String transitionExpr);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `tag` | `String` | Tag eines Bildes | Ja | keiner | Name der Figur. |
| `attributes` | `List<String>` | Wörter nach dem Tag oder `null` | Ja | keiner | Zustand der Figur. |
| `positionOrTransform` | `String` | Name wie nach `at` oder `null` | Ja | keiner | Position. Ohne Angabe `center`. |
| `transitionExpr` | `String` | Übergang wie nach `with` oder `null` | Ja | keiner | Übergang. |

### Rückgabewert

`SpriteNode`: die Figur auf der Bühne.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `tag` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        scene.showSprite("lena", List.of("froh"), "left", null);
    }<<
    "Fertig."
```

## `scene.hideSprite`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Entfernt eine Figur.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean hideSprite(String tag, String transitionExpr);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `tag` | `String` | Tag eines Bildes | Ja | keiner | Name der Figur. |
| `transitionExpr` | `String` | Übergang wie nach `with` oder `null` | Ja | keiner | Übergang. |

### Rückgabewert

`boolean`: `true`, wenn es die Figur gab.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        scene.hideSprite("lena", null);
    }<<
    "Fertig."
```

## `scene.spawnSprite`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Stellt ein Bild an eine Pixelposition. Ein Bild mit demselben Tag wird ersetzt.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
SpriteNode spawnSprite(String tag, String imageOrPath, Float x, Float y);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `tag` | `String` | Tag eines Bildes | Ja | keiner | Name der Figur. |
| `imageOrPath` | `String` | Bildname, Dateipfad oder `null` | Ja | keiner | Bild. Ohne Angabe der Tag. |
| `x` | `Float` | logische Pixel oder `null` | Ja | keiner | Waagerecht. |
| `y` | `Float` | logische Pixel oder `null` | Ja | keiner | Senkrecht. Fehlt `x` oder `y`, steht das Bild unten in der Mitte. |

### Rückgabewert

`SpriteNode`: das neue Bild.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `tag` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        scene.spawnSprite("stern", "assets/images/stern.png", 400f, 200f);
    }<<
    "Fertig."
```

## `scene.despawnSprite`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Entfernt ein Bild samt Bewegungen und Bindungen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
boolean despawnSprite(String tag);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `tag` | `String` | Tag eines Bildes | Ja | keiner | Name der Figur. |

### Rückgabewert

`boolean`: `true`, wenn es das Bild gab.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        scene.despawnSprite("stern");
    }<<
    "Fertig."
```

## `scene.moveSprite`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Bewegt eine Figur. Ist der Tag unbekannt, passiert nichts.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void moveSprite(String tag, float x, float y);
void moveSprite(String tag, float x, float y, double durationSeconds, String easing);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `tag` | `String` | Tag eines Bildes | Ja | keiner | Name der Figur. |
| `x` | `float` | logische Pixel | Ja | keiner | Ziel waagerecht. |
| `y` | `float` | logische Pixel | Ja | keiner | Ziel senkrecht. |
| `durationSeconds` | `double` | ab 0 | Nein | `0.0` | Dauer. |
| `easing` | `String` | `linear`, `ease_in`, `ease_out`, `ease_in_out`, `spring` | Nein | `"linear"` | Verlauf. Unbekannte Namen gelten als `linear`. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        scene.moveSprite("lena", 600f, 1080f, 0.5, "ease_in_out");
    }<<
    "Fertig."
```

## `scene.registerImageDefinition`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Meldet einen Bildnamen an, wie `image` im Skript. `null` wird übergangen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void registerImageDefinition(String key, String assetPath);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `key` | `String` | Bildname | Ja | keiner | Name mit Zuständen. |
| `assetPath` | `String` | Pfad im Projekt | Ja | keiner | Datei. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        scene.registerImageDefinition("lena froh", "assets/images/lena_froh.png");
    }<<
    "Fertig."
```

## `scene.registerTransform`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Meldet eine Position unter einem Namen an, wie `transform` im Skript. `null` wird übergangen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void registerTransform(String name, Transform2D transform);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `name` | `String` | frei wählbar | Ja | keiner | Name für `at`. |
| `transform` | `Transform2D` | beliebig | Ja | keiner | Position. Sie wird kopiert. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        scene.registerTransform("oben", new Transform2D().setXalign(0.5f).setYalign(0.0f));
    }<<
    "Fertig."
```

## `scene.setYSortEnabled`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Schaltet die Sortierung nach der Höhe ein: Figuren weiter unten liegen vorn.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void setYSortEnabled(boolean enabled);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `enabled` | `boolean` | `true`, `false` | Ja | keiner | An oder aus. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        scene.setYSortEnabled(true);
    }<<
    "Fertig."
```

## `scene.setTimeScale`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Setzt das Tempo von Bewegungen und Animationen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void setTimeScale(float timeScale);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `timeScale` | `float` | ab 0 | Ja | keiner | `1.0` ist normal. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        scene.setTimeScale(0.5f);
    }<<
    "Fertig."
```

## `scene.getActiveSprite`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Sucht eine Figur auf der Bühne.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
SpriteNode getActiveSprite(String tag);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `tag` | `String` | Tag eines Bildes | Ja | keiner | Name der Figur. |

### Rückgabewert

`SpriteNode` oder `null`.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("lena_da", scene.getActiveSprite("lena") != null);
    }<<
    "Fertig."
```

## `scene.getActiveSprites`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liefert alle Figuren auf der Bühne.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Map<String, SpriteNode> getActiveSprites();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Map<String, SpriteNode>`: unveränderliche Kopie, Schlüssel ist der Tag.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("figuren", scene.getActiveSprites().size());
    }<<
    "Fertig."
```

## `scene.getBackgroundTag`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Liefert den Namen des Hintergrunds.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String getBackgroundTag();
```

### Argumente

Keine Argumente.

### Rückgabewert

`String` oder `null`, solange keiner gesetzt ist.

### Fehler / Exceptions

Keine.

### Beispiel

```vjava
label start:
    @->{
        state.set("ort", String.valueOf(scene.getBackgroundTag()));
    }<<
    "Fertig."
```

## `scene.imagePath`

**Kategorie:** Java-API | **Kontext:** Java-Block `@->{ }<<` | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.graphics.SceneController`, Variable `scene` | **Thread-Safety:** Nein, nur Haupt-Thread

### Kurzbeschreibung

Löst einen Bildnamen in einen Pfad auf.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String imagePath(String nameOrPath);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `nameOrPath` | `String` | nicht `null` | Ja | keiner | Bildname oder Pfad. |

### Rückgabewert

`String`: Pfad relativ zum Projekt.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `NullPointerException` | `nameOrPath` ist `null` |

### Beispiel

```vjava
label start:
    @->{
        engine.logInfo(scene.imagePath("lena"));
    }<<
    "Fertig."
```

## Typ `InputManager`

Eingaben des laufenden Bildes, zu bekommen mit `engine.getInput()`. Paket `de.swfdtf.core`. Nur auf dem Haupt-Thread benutzen. Tasten, Maustasten, Gamepad-Knöpfe und Achsen sind Nummern von GLFW, zum Beispiel `32` für die Leertaste. Die folgenden Methoden lesen den Zustand. Alle Methoden stehen in der [Paketreferenz](pakete/de.swfdtf.core-3.md).

| Methode | Rückgabe | Bedeutung |
| :--- | :--- | :--- |
| `isKeyDown(int key)` | `boolean` | Taste ist gehalten |
| `wasKeyJustPressed(int key)` | `boolean` | Taste wurde in diesem Bild gedrückt |
| `wasKeyJustReleased(int key)` | `boolean` | Taste wurde in diesem Bild losgelassen |
| `isShiftDown()` | `boolean` | eine Umschalttaste ist gehalten |
| `isCtrlDown()` | `boolean` | eine Strg-Taste ist gehalten |
| `isAltDown()` | `boolean` | eine Alt-Taste ist gehalten |
| `isSuperDown()` | `boolean` | eine Windows- oder Befehlstaste ist gehalten |
| `drainTypedChars()` | `String` | getippte Zeichen seit dem letzten Aufruf; leert den Speicher |
| `getLogicalMouseX()`, `getLogicalMouseY()` | `double` | Zeiger in logischen Pixeln |
| `getClampedLogicalMouseX()`, `getClampedLogicalMouseY()` | `double` | wie oben, auf die Spielfläche begrenzt |
| `getWindowMouseX()`, `getWindowMouseY()` | `double` | Zeiger in Fensterpixeln |
| `getMouseDeltaX()`, `getMouseDeltaY()` | `double` | Bewegung seit dem letzten Bild |
| `isMouseInsideViewport()` | `boolean` | Zeiger liegt auf der Spielfläche |
| `isMouseButtonDown(int button)` | `boolean` | Maustaste 0 bis 7 ist gehalten |
| `wasMouseButtonJustPressed(int button)` | `boolean` | Maustaste wurde in diesem Bild gedrückt |
| `wasMouseButtonJustReleased(int button)` | `boolean` | Maustaste wurde in diesem Bild losgelassen |
| `isMouseDoubleClicked(int button)` | `boolean` | Doppelklick in diesem Bild |
| `getScrollX()`, `getScrollY()` | `double` | Mausrad, ohne den Wert zu leeren |
| `consumeScrollX()`, `consumeScrollY()` | `double` | Mausrad; leert den Wert |
| `consumeLookDelta()` | `double[]` | Bewegung des gefangenen Zeigers als `{dx, dy}`; leert den Wert |
| `isCursorCaptured()` | `boolean` | Zeiger ist gefangen, etwa in der 3D-Bühne |
| `isGamepadConnected()`, `isGamepadConnected(int joystickId)` | `boolean` | irgendein Gamepad oder dieses Gamepad ist da |
| `getActiveGamepadId()` | `int` | Nummer des ersten Gamepads oder `-1` |
| `isGamepadButtonDown(int button)`, `isGamepadButtonDown(int joystickId, int button)` | `boolean` | Knopf ist gehalten |
| `wasGamepadButtonJustPressed(int button)` | `boolean` | Knopf wurde in diesem Bild gedrückt |
| `wasGamepadButtonJustReleased(int button)` | `boolean` | Knopf wurde in diesem Bild losgelassen |
| `getGamepadAxis(int axis)`, `getGamepadAxis(int joystickId, int axis)` | `float` | Achse von `-1.0` bis `1.0`, in der Totzone `0.0` |
| `getRawGamepadAxis(int joystickId, int axis)` | `float` | Achse ohne Totzone |
| `getGamepadDeadzone()` | `float` | Totzone |

Ungültige Nummern ergeben `false`, `0.0` oder `-1`, keine Exception.

```vjava
label start:
    @->{
        InputManager input = engine.getInput();
        state.set("maus_x", input.getLogicalMouseX());
        state.set("gamepad", input.isGamepadConnected());
    }<<
    "Zeiger bei [maus_x]."
```

## Paket `de.swfdtf.core.api`

Das ist die einzige Oberfläche, die ein isoliertes Plugin sieht. Ein isoliertes Plugin läuft in einer eigenen Modulschicht. Es darf nur, was sein Manifest nennt. Diese Rechte heißen Capabilities.

> [!IMPORTANT]
> Das Spiel lädt isolierte Plugins heute nicht von selbst. `PluginModuleLayerLoader` ist fertig, aber keine Stelle im Programm ruft ihn auf. Ein eigenes Programm kann ihn benutzen, siehe [Paketreferenz](pakete/de.swfdtf.core-4.md). Was das Spiel aus `plugins/*.jar` lädt, sind [`EnginePlugin`-Klassen mit vollem Zugriff](events-and-hooks.md#plugin-ereignisse).

| Typ | Art | Zweck |
| :--- | :--- | :--- |
| [`IsolatedPlugin`](#typ-isolatedplugin) | Interface | Einstieg des Plugins |
| [`PluginContext`](#typ-plugincontext) | Interface | was der Host dem Plugin gibt |
| [`PluginCapability`](#typ-plugincapability) | Enum | Rechte |
| [`PluginEventBus`](#typ-plugineventbus) | Interface | Nachrichten zwischen Plugins |
| [`PluginEventListener`](#typ-plugineventlistener) | Annotation | Empfänger einer Nachricht |
| [`PluginFileService`](#typ-pluginfileservice) | Interface | Dateien im Datenordner des Plugins |
| [`RequiresCapability`](#typ-requirescapability) | Annotation | Recht, das ein Dienst verlangt |
| [`PluginSecurityException`](#typ-pluginsecurityexception) | Exception | Recht fehlt |

Ein Plugin-Ordner enthält `kagayaki-plugin.properties` und `modules/*.jar`:

```text
id=mein.plugin
version=1.0.0
module=mein.plugin
entry=mein.plugin.Start
capabilities=fs.read,fs.write
```

`id`, `version`, `module` und `entry` sind Pflicht. `capabilities` ist eine Liste mit Komma und darf fehlen.

## Typ `IsolatedPlugin`

Die Einstiegsklasse. Sie braucht einen öffentlichen Konstruktor ohne Parameter und liegt im Hauptmodul des Plugins.

## `IsolatedPlugin.start`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `IsolatedPlugin` | **Thread-Safety:** Vom Plugin zu sichern; der Host ruft im Thread des Aufrufers auf

### Kurzbeschreibung

Startet das Plugin. Der Loader ruft die Methode einmal nach dem Laden auf.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void start(PluginContext context);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `context` | `PluginContext` | nicht `null` | Ja | keiner | Zugang zu Diensten und Protokoll. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `RuntimeException` | jede Exception aus dem Plugin bricht das Laden ab |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class Gruss implements IsolatedPlugin {
    private PluginContext context;

    @Override
    public void start(PluginContext context) {
        this.context = context;
        context.log("Bereit");
    }

    @Override
    public String invoke(String command) {
        return "hallo".equals(command) ? "Guten Tag" : "Unbekannt: " + command;
    }

    @Override
    public void stop() {
        context.log("Ende");
    }
}
```

## `IsolatedPlugin.invoke`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `IsolatedPlugin` | **Thread-Safety:** Vom Plugin zu sichern; der Host ruft im Thread des Aufrufers auf

### Kurzbeschreibung

Führt einen Befehl aus. Befehle legt das Plugin selbst fest.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String invoke(String command);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `command` | `String` | vom Plugin festgelegt | Ja | keiner | Befehl. |

### Rückgabewert

`String`: Ergebnis als Text.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `RuntimeException` | jede Exception aus dem Plugin geht an den Aufrufer |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class Antwort implements IsolatedPlugin {
    private PluginContext context;

    @Override
    public void start(PluginContext context) {
        this.context = context;
        context.log("Bereit");
    }

    @Override
    public String invoke(String command) {
        return "hallo".equals(command) ? "Guten Tag" : "Unbekannt: " + command;
    }

    @Override
    public void stop() {
        context.log("Ende");
    }
}
```

## `IsolatedPlugin.stop`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `IsolatedPlugin` | **Thread-Safety:** Vom Plugin zu sichern; der Host ruft im Thread des Aufrufers auf

### Kurzbeschreibung

Beendet das Plugin. Der Loader ruft die Methode beim Schließen auf, das zuletzt geladene Plugin zuerst. Ohne eigene Fassung passiert nichts.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
default void stop();
```

### Argumente

Keine Argumente.

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `RuntimeException` | wird als Warnung protokolliert, die übrigen Plugins werden trotzdem beendet |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class Abschied implements IsolatedPlugin {
    private PluginContext context;

    @Override
    public void start(PluginContext context) {
        this.context = context;
        context.log("Bereit");
    }

    @Override
    public String invoke(String command) {
        return "hallo".equals(command) ? "Guten Tag" : "Unbekannt: " + command;
    }

    @Override
    public void stop() {
        context.log("Ende");
    }
}
```

## Typ `PluginContext`

Das Objekt, das `start` erhält. Alle Dienste kommen als Stellvertreter, die bei jedem Aufruf die Rechte prüfen.

## `PluginContext.pluginId`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginContext` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Id aus dem Manifest.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String pluginId();
```

### Argumente

Keine Argumente.

### Rückgabewert

`String`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class IdPlugin implements IsolatedPlugin {
    @Override
    public void start(PluginContext context) {
        context.log("Ich bin " + context.pluginId());
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## `PluginContext.grantedCapabilities`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginContext` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Rechte aus dem Manifest.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
Set<PluginCapability> grantedCapabilities();
```

### Argumente

Keine Argumente.

### Rückgabewert

`Set<PluginCapability>`, unveränderlich.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class RechtePlugin implements IsolatedPlugin {
    @Override
    public void start(PluginContext context) {
        boolean lesen = context.grantedCapabilities().contains(PluginCapability.FS_READ);
        context.log("Darf lesen: " + lesen);
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## `PluginContext.service`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginContext` | **Thread-Safety:** Ja, der Dienst selbst je nach Host

### Kurzbeschreibung

Liefert einen Dienst des Hosts. Verlangt ein Aufruf darauf ein Recht, das fehlt, kommt eine `PluginSecurityException`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
<T> T service(Class<T> serviceType);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `serviceType` | `Class<T>` | Interface, das der Host anbietet | Ja | keiner | Dienst. |

### Rückgabewert

`T`: Stellvertreter mit Rechteprüfung.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalArgumentException` | der Host bietet den Dienst nicht an |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class DienstPlugin implements IsolatedPlugin {
    @Override
    public void start(PluginContext context) {
        PluginFileService dateien = context.service(PluginFileService.class);
        context.log(dateien.root());
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## `PluginContext.log`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginContext` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schreibt einen Hinweis ins Protokoll der Engine. Die Kategorie ist `PluginLayer`, die Plugin-Id steht davor.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void log(String message);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `message` | `String` | beliebig | Ja | keiner | Text. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class LogPlugin implements IsolatedPlugin {
    @Override
    public void start(PluginContext context) {
        context.log("Gestartet");
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## Typ `PluginCapability`

Ein Recht im Manifest.

| Wert | Kennung im Manifest | Erlaubt |
| :--- | :--- | :--- |
| `FS_READ` | `fs.read` | Dateien lesen |
| `FS_WRITE` | `fs.write` | Dateien anlegen, schreiben, löschen, verschieben |
| `NET_HTTP` | `net.http` | Netz, HTTP und URL-Verbindungen |
| `AUDIO_CAPTURE` | `audio.capture` | Mikrofon |
| `FFI_NATIVE` | `ffi.native` | native Bibliotheken, `Unsafe`, Programme starten |
| `NET_RAW` | `net.raw` | rohe Sockets, nur für vertrauenswürdige Signaturen |

## `PluginCapability.id`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginCapability` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Kennung für das Manifest.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String id();
```

### Argumente

Keine Argumente.

### Rückgabewert

`String`, zum Beispiel `fs.read`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class Kennung {
    static String lesen() {
        return PluginCapability.FS_READ.id();
    }
}
```

## `PluginCapability.fromId`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginCapability` | **Thread-Safety:** Ja

### Kurzbeschreibung

Sucht ein Recht nach seiner Kennung.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
static PluginCapability fromId(String id);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `String` | eine Kennung aus der Tabelle | Ja | keiner | Kennung. |

### Rückgabewert

`PluginCapability`.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalArgumentException` | die Kennung ist unbekannt |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class Suche {
    static PluginCapability netz() {
        return PluginCapability.fromId("net.http");
    }
}
```

## Typ `PluginEventBus`

Verschickt Nachrichten zwischen Plugins. Eine Nachricht ist ein `record` aus primitiven Werten, Wrappern, `String`, Enums, `List` und weiteren Records. Der Bus zerlegt sie und baut sie beim Empfänger neu auf. Die Plugins teilen deshalb keine Klassen. Der Name des Records ist das Thema.

## `PluginEventBus.publish`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginEventBus` | **Thread-Safety:** Ja

### Kurzbeschreibung

Schickt eine Nachricht sofort an alle passenden Empfänger, im Thread des Senders. Wirft ein Empfänger eine Exception, wird sie protokolliert, und die übrigen Empfänger bekommen die Nachricht trotzdem.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
int publish(Record event);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `event` | `Record` | nur erlaubte Feldtypen | Ja | keiner | Nachricht. |

### Rückgabewert

`int`: Zahl der erfolgreichen Zustellungen.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalArgumentException` | ein Feld hat einen nicht erlaubten Typ |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class Quest implements IsolatedPlugin {
    public record QuestFertig(String id, int gold) {
    }

    @Override
    public void start(PluginContext context) {
        PluginEventBus bus = context.service(PluginEventBus.class);
        bus.subscribe(this);
        bus.publish(new QuestFertig("wald", 20));
        bus.unsubscribe(this);
    }

    @PluginEventListener
    public void fertig(QuestFertig nachricht) {
        System.out.println(nachricht.id());
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## `PluginEventBus.subscribe`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginEventBus` | **Thread-Safety:** Ja

### Kurzbeschreibung

Meldet alle öffentlichen Methoden mit `@PluginEventListener` eines Objekts an. Nicht öffentliche Methoden werden ohne Meldung übergangen.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
int subscribe(Object listener);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `listener` | `Object` | nicht `null` | Ja | keiner | Objekt mit öffentlichen Empfängermethoden. |

### Rückgabewert

`int`: Zahl der angemeldeten Methoden.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `IllegalArgumentException` | eine markierte öffentliche Methode ist statisch oder hat nicht genau einen Record-Parameter |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class QuestAn implements IsolatedPlugin {
    public record QuestFertig(String id, int gold) {
    }

    @Override
    public void start(PluginContext context) {
        PluginEventBus bus = context.service(PluginEventBus.class);
        bus.subscribe(this);
        bus.publish(new QuestFertig("wald", 20));
        bus.unsubscribe(this);
    }

    @PluginEventListener
    public void fertig(QuestFertig nachricht) {
        System.out.println(nachricht.id());
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## `PluginEventBus.unsubscribe`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginEventBus` | **Thread-Safety:** Ja

### Kurzbeschreibung

Meldet alle Methoden eines Objekts ab.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
int unsubscribe(Object listener);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `listener` | `Object` | früher angemeldetes Objekt | Ja | keiner | Empfänger. |

### Rückgabewert

`int`: Zahl der abgemeldeten Methoden.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class QuestAb implements IsolatedPlugin {
    public record QuestFertig(String id, int gold) {
    }

    @Override
    public void start(PluginContext context) {
        PluginEventBus bus = context.service(PluginEventBus.class);
        bus.subscribe(this);
        bus.publish(new QuestFertig("wald", 20));
        bus.unsubscribe(this);
    }

    @PluginEventListener
    public void fertig(QuestFertig nachricht) {
        System.out.println(nachricht.id());
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## Typ `PluginEventListener`

Annotation ohne Werte für eine öffentliche Methode mit genau einem Record-Parameter. Der einfache Name des Records bestimmt das Thema. Beispiel und Regeln stehen unter [Plugin-Ereignisse](events-and-hooks.md#plugin-ereignisse).

## Typ `PluginFileService`

Dateien im Datenordner des Plugins. Den Dienst gibt es nur, wenn der Host ihn anmeldet. Ohne `fs.read` und `fs.write` lehnt schon die Prüfung beim Laden direkte Zugriffe über `java.nio.file.Files` ab.

## `PluginFileService.read`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginFileService` | **Thread-Safety:** Je nach Host

### Kurzbeschreibung

Liest eine Datei. Braucht `FS_READ`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
byte[] read(String path);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `path` | `String` | Pfad relativ zum Datenordner | Ja | keiner | Datei. |

### Rückgabewert

`byte[]`: Inhalt.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `PluginSecurityException` | das nötige Recht fehlt im Manifest |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class LesePlugin implements IsolatedPlugin {
    @Override
    public void start(PluginContext context) {
        byte[] daten = context.service(PluginFileService.class).read("stand.txt");
        context.log("Bytes: " + daten.length);
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## `PluginFileService.write`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginFileService` | **Thread-Safety:** Je nach Host

### Kurzbeschreibung

Schreibt eine Datei. Braucht `FS_WRITE`.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
void write(String path, byte[] data);
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `path` | `String` | Pfad relativ zum Datenordner | Ja | keiner | Datei. |
| `data` | `byte[]` | nicht `null` | Ja | keiner | Inhalt. |

### Rückgabewert

`void`, kein Rückgabewert.

### Fehler / Exceptions

| Exception | Wann |
| :--- | :--- |
| `PluginSecurityException` | das nötige Recht fehlt im Manifest |

### Beispiel

```java
import de.swfdtf.core.api.*;

public class SchreibPlugin implements IsolatedPlugin {
    @Override
    public void start(PluginContext context) {
        context.service(PluginFileService.class).write("stand.txt", new byte[] {1, 2});
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## `PluginFileService.root`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginFileService` | **Thread-Safety:** Je nach Host

### Kurzbeschreibung

Liefert den Namen des Datenordners. Braucht kein Recht.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String root();
```

### Argumente

Keine Argumente.

### Rückgabewert

`String`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class OrdnerPlugin implements IsolatedPlugin {
    @Override
    public void start(PluginContext context) {
        context.log(context.service(PluginFileService.class).root());
    }

    @Override
    public String invoke(String command) {
        return "";
    }
}
```

## Typ `RequiresCapability`

Annotation für Dienst-Interfaces des Hosts, an einer Methode oder am ganzen Typ. `value()` nennt ein oder mehrere Rechte. Eine Angabe an der Methode geht vor.

```java
import de.swfdtf.core.api.*;

public interface NotizDienst {
    @RequiresCapability(PluginCapability.FS_WRITE)
    void notiere(String text);
}
```

## Typ `PluginSecurityException`

`RuntimeException`, wenn ein Recht fehlt. Sie kommt beim Laden, wenn der Bytecode etwas Verbotenes benutzt, oder beim Aufruf eines Dienstes.

## `new PluginSecurityException`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginSecurityException` | **Thread-Safety:** Ja

### Kurzbeschreibung

Erzeugt die Exception.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
public PluginSecurityException(String pluginId, PluginCapability missingCapability, String message)
```

### Argumente

| Name | Typ | Wertebereich | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `pluginId` | `String` | Id aus dem Manifest | Ja | keiner | Betroffenes Plugin. |
| `missingCapability` | `PluginCapability` | Wert oder `null` | Ja | keiner | Fehlendes Recht. `null`: Der Zugriff ist grundsätzlich verboten. |
| `message` | `String` | beliebig | Ja | keiner | Beschreibung. |

### Rückgabewert

Eine neue Exception.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class Verbot {
    static PluginSecurityException ohneNetz(String id) {
        return new PluginSecurityException(id, PluginCapability.NET_HTTP, "Netz fehlt");
    }
}
```

## `PluginSecurityException.pluginId`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginSecurityException` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert die Id des Plugins.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
String pluginId();
```

### Argumente

Keine Argumente.

### Rückgabewert

`String`.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class WerWar {
    static String pruefe(Runnable aufruf) {
        try {
            aufruf.run();
            return "erlaubt";
        } catch (PluginSecurityException e) {
            return String.valueOf(e.pluginId());
        }
    }
}
```

## `PluginSecurityException.missingCapability`

**Kategorie:** Plugin-API | **Kontext:** isoliertes Plugin | **Visual-Graph-Support:** Nein

**Herkunft:** `de.swfdtf.core.api`, Typ `PluginSecurityException` | **Thread-Safety:** Ja

### Kurzbeschreibung

Liefert das fehlende Recht.

### Signaturen & Überladungen

<!-- verify: skip Signatur ohne Rumpf -->
```java
PluginCapability missingCapability();
```

### Argumente

Keine Argumente.

### Rückgabewert

`PluginCapability` oder `null`, wenn der Zugriff grundsätzlich verboten ist.

### Fehler / Exceptions

Keine.

### Beispiel

```java
import de.swfdtf.core.api.*;

public class WasFehlt {
    static String pruefe(Runnable aufruf) {
        try {
            aufruf.run();
            return "erlaubt";
        } catch (PluginSecurityException e) {
            return String.valueOf(e.missingCapability());
        }
    }
}
```

## Wegweiser zu den Paketen

Alle öffentlichen Typen der Engine stehen in der erzeugten Referenz. Fange beim [Paketverzeichnis](pakete/index.md) an. Diese Pakete sind Bausteine der Engine. Nur `de.swfdtf.game` ist als stabile Schnittstelle für Spiele gedacht.

| Du suchst | Paket |
| :--- | :--- |
| Schnittstelle für Spiele | [`de.swfdtf.game`](pakete/de.swfdtf.game.md) |
| Schnittstelle für isolierte Plugins | [`de.swfdtf.core.api`](pakete/de.swfdtf.core.api.md) |
| Sitzung starten, Projekt einlesen | [`de.swfdtf.parser`](pakete/de.swfdtf.parser-2.md) |
| Variablen, Spielstände, Einstellungen | [`de.swfdtf.state`](pakete/de.swfdtf.state-3.md) |
| Konfiguration, Uhr, Eingabe, Dienste | [`de.swfdtf.core`](pakete/de.swfdtf.core-1.md) |
| 2D-Bühne und Zeichnen | [`de.swfdtf.graphics`](pakete/de.swfdtf.graphics-11.md) |
| 3D-Bühne | [`de.swfdtf.graphics.stage3d`](pakete/de.swfdtf.graphics.stage3d.md) |
| Oberflächen und Screens | [`de.swfdtf.ui`](pakete/de.swfdtf.ui-4.md) |
| Musik und Klänge | [`de.swfdtf.audio`](pakete/de.swfdtf.audio-1.md) |
| Farben, Kurven, Transformationen | [`de.swfdtf.math`](pakete/de.swfdtf.math-2.md) |
| Enums aller Pakete | [Alle Enums](pakete/enums.md) |
| Exceptions aller Pakete | [Alle Exceptions](pakete/exceptions.md) |

## Siehe auch

- [Eingebettetes Java: Regeln und Umfang](embedded-java-scope.md)
- [Ereignisse und Hooks](events-and-hooks.md)
- [Typen und Enums](types-and-enums.md)
- [Java einbetten](../../how-to/embed-java.md)
- [KAGAYAKI als Bibliothek](../../how-to/use-as-library.md)
