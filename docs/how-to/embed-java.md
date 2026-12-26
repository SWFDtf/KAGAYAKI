# Java einbetten

Du willst etwas bauen, das mit Skriptbefehlen umständlich wird: ein Kampfsystem, ein Inventar oder ein Minispiel. Diese Anleitung zeigt, wie du dafür Java in dein Spiel einbaust, testest und auslieferst. Die genauen Regeln stehen unter [Eingebettetes Java](../reference/api/embedded-java-scope.md).

Java ist freiwillig. Ein neues Projekt enthält nur `.vjava`-Dateien.

## Block oder eigene Klasse?

| Du willst | Nimm |
| :--- | :--- |
| ein paar Zeilen rechnen und eine Variable setzen | einen Java-Block `@->{ }<<` |
| direkt an die Engine, zum Beispiel an `scene` oder `engine` | einen Java-Block |
| Logik an mehreren Stellen aufrufen | eine eigene Klasse |
| auf den Spieler warten, zum Beispiel in einem Minispiel | eine eigene Klasse mit `await` |
| selbst zeichnen oder auf Klicks und Zonen reagieren | eine eigene Klasse |
| Logik mit JUnit testen | eine eigene Klasse |
| fremde Bibliotheken als JAR benutzen | eine eigene Klasse mit `fullAccess` |

Im Zweifel nimm eine eigene Klasse. Ein Fehler darin beendet das Spiel nicht, und deine IDE hilft dir beim Schreiben.

## Einen Java-Block schreiben

Ein Block steht direkt im Skript. Er läuft, sobald das Skript ihn erreicht.

```vjava
default gold = 100

label start:
    :: Rabatt berechnen
    @->{
        int preis = 80;
        int gold = state.getInt("gold", 0);
        if (gold >= preis) {
            state.set("gold", gold - preis);
        }
    }<<
    "Du hast noch [gold] Gold."
```

`state` enthält die Skriptvariablen. Daneben gibt es `persistent` für Daten über alle Spielstände, `engine` und `scene`. Ein Block gibt keinen Wert zurück. Setze stattdessen eine Variable.

Ein Block kann deine eigenen `.java`-Klassen nicht benutzen. Rufe sie aus dem Skript auf.

## Eine eigene Klasse schreiben

### 1. Datei anlegen

Lege im Projektordner `Kampf.java` an:

```java
import de.swfdtf.game.*;

public class Kampf {
    @Save int hp = 100;

    @VJava public int angriff(int schaden) {
        hp -= schaden;
        return schaden;
    }

    @VJava public int hp() {
        return hp;
    }
}
```

`@VJava` macht eine öffentliche Methode im Skript aufrufbar. `@Save` sichert ein Feld im Spielstand.

- Die Datei darf in einem Unterordner liegen. Der Ordner ist dann das Paket: `inventar/Rucksack.java` beginnt mit `package inventar;`.
- Ohne `package`-Zeile liegt die Klasse im Standardpaket, egal in welchem Ordner.
- Jeder einfache Klassenname darf im Projekt nur einmal vorkommen.
- Die Ordner `lib`, `test`, `tests` und Ordner mit `.` am Anfang werden nicht übersetzt.
- Die Pakete `de.swfdtf`, `java` und `javax` sind reserviert.

### 2. Im Skript einbinden

`@Java import` steht ganz am Anfang der Datei:

<!-- verify: skip braucht Kampf.java, Gegner.java und Rucksack.java -->
```vjava
@Java import {Kampf, Gegner, inventar.Rucksack}

label start:
    "Hallo."
```

Schreibe die Zeile in jede `.vjava`-Datei, die eine Klasse benutzt.

### 3. Methoden aufrufen

<!-- verify: skip braucht Kampf.java -->
```vjava
@Java import {Kampf}

label start:
    $ schaden = Kampf.angriff(5)
    "Du machst [schaden] Schaden. Lebenspunkte: [Kampf.hp()]."
    Kampf.angriff(1)
    if Kampf.hp() < 95:
        "Das tat weh."
```

Der Klassenname steht für das **eine** Objekt der Klasse. Die Engine legt es selbst an.

### 4. Mehrere Objekte anlegen

Für mehrere Gegner legst du Objekte an. Sie liegen in Skriptvariablen und werden mit gespeichert.

```java
import de.swfdtf.game.*;

public class Gegner {
    public String name;
    int hp;

    public Gegner(String name, int hp) {
        this.name = name;
        this.hp = hp;
    }

    @VJava public void treffer(int n) {
        hp -= n;
    }

    @VJava public int hp() {
        return hp;
    }
}
```

<!-- verify: skip braucht Gegner.java -->
```vjava
@Java import {Gegner}

label start:
    $ wolf = Gegner("Wolf", 30)
    $ baer = new Gegner("Bär", 50)
    wolf.treffer(5)
    "[wolf.name] hat noch [wolf.hp()] Lebenspunkte."
```

## Zustand teilen und speichern

| Wo liegt der Wert? | Skript | Java-Block | Eigene Klasse | Im Spielstand |
| :--- | :--- | :--- | :--- | :--- |
| Skriptvariable | `gold` | `state.get("gold")` | `game.vars().get("gold")` | ja |
| `@Save`-Feld | über eine `@VJava`-Methode | nein | direkt | ja |
| Feld ohne `@Save` | über eine `@VJava`-Methode | nein | direkt | nein |
| Objekt in einer Skriptvariable | `wolf` | `state.get("wolf")` | `game.vars().get("wolf")` | ja, alle Felder außer `static` und `transient` |
| dauerhafte Daten | | `persistent.get("rekord")` | nein | in `persistent.dat` |

`@Save`-Felder und Skriptvariablen folgen auch dem Zurückrollen. Hebe jeden Wert nur an einer Stelle auf. Doppelte Werte laufen auseinander.

Speicherbar sind Zahlen, Texte, Wahrheitswerte, Listen, Maps, Mengen, Arrays, Enums und Objekte eigener Klassen. Innere Klassen müssen `static` sein. Alle Typen stehen unter [Aufbau des Spielstands](../reference/save-schema.md#variablen).

## Die Engine aus der Klasse steuern

Lege ein Feld vom Typ `Game` an. Die Engine füllt es, bevor die erste Methode läuft.

```java
import de.swfdtf.game.*;

public class Flucht {
    Game game;

    @VJava public void raus() {
        game.audio().sound("tuer.ogg");
        game.jump("ende");
    }

    @VJava public void fragen() {
        game.call("frage", antwort -> game.vars().set("antwort", antwort));
    }

    @VJava public void spaeter() {
        game.after(2.0, () -> game.jump("ende"));
    }
}
```

| Aufruf | Wirkung | Offen im Spielstand? |
| :--- | :--- | :--- |
| `game.jump(label)` | springt, sobald deine Methode fertig ist | nichts offen |
| `game.call(label, rückgabe)` | ruft ein Label auf; dessen `return wert` landet im Callback | nein, geht beim Laden verloren |
| `game.after(sekunden, aufgabe)` | führt eine Aufgabe nach Spielzeit aus | nein, geht beim Laden verloren |

Objekte der 3D-Szene steuerst du über `game.stage3d()`. Das Modell ist der Name eines `object3d` aus dem Skript, und das Skript braucht eine `scene3d`:

```java
import de.swfdtf.game.*;

public class Schatz {
    Game game;

    @VJava public void verstecken() {
        game.stage3d().spawn("kiste", "truhe", 0, 0, 0);
        game.stage3d().move("truhe", 1, 0, 2);
        double[] ort = game.stage3d().position("truhe");
        game.log().info("Truhe bei x=" + ort[0]);
    }

    @VJava public void entfernen() {
        game.stage3d().despawn("truhe");
    }
}
```

Alle Methoden stehen in der [Engine-API](../reference/api/engine-api.md#typ-game).

## Mit `await` auf den Spieler warten

Gib ein `Await` zurück. Das Skript bleibt stehen, bis du `complete` aufrufst. Einen Thread brauchst du dafür nicht.

```java
import de.swfdtf.game.*;

public class Welt {
    Await<Integer> offen;

    @VJava public Await<Integer> warten() {
        offen = new Await<>();
        return offen;
    }

    @OnClick("tuer") void tuer() {
        if (offen != null) {
            offen.complete(3);
        }
    }
}
```

<!-- verify: skip braucht Welt.java -->
```vjava
@Java import {Welt}

label start:
    show tuer at center
    $ ergebnis = await Welt.warten()
    "Ergebnis: [ergebnis]"
```

- Nur der erste Aufruf von `complete` zählt.
- Kommt nie ein Ergebnis, wartet das Skript für immer. Baue einen Abbruch ein, zum Beispiel mit `game.after`.
- Nach dem Laden ruft die Engine die Methode hinter `await` erneut auf. Setze den Zustand dort also sauber neu.

## Auf Ereignisse reagieren

Methoden mit diesen Annotationen ruft die Engine selbst auf:

| Annotation | Wann | Parameter |
| :--- | :--- | :--- |
| `@EveryFrame` | in jedem Spieltakt | keiner oder `double dt` in Sekunden |
| `@OnLabel("ziel")` | beim Betreten des Labels, ohne Namen bei jedem | keiner oder `String label` |
| `@OnClick("id")` | bei Klick auf ein 2D- oder 3D-Objekt | keiner |
| `@OnZone("mitte")` | wenn die Figur eine 3D-Zone betritt | keiner |
| `@OnSave` | kurz vor dem Speichern | keiner |
| `@OnLoad` | nach dem Laden | keiner |
| `@Draw` | bei jedem Bild | `GameCanvas` |

```java
import de.swfdtf.game.*;

public class Uhr {
    @Save double zeit;
    @Save boolean offen;
    String letztesLabel = "";

    @EveryFrame void tick(double dt) {
        zeit += dt;
    }

    @OnLabel void betreten(String label) {
        letztesLabel = label;
    }

    @OnClick("truhe") void auf() {
        offen = true;
    }
}
```

Ein falscher Parameter wird beim Start gemeldet. Details und Reihenfolge stehen unter [Ereignisse und Hooks](../reference/api/events-and-hooks.md).

## Selbst zeichnen

Eine `@Draw`-Methode malt über das Spiel. Zusammen mit `await` wird daraus ein Minispiel:

```java
import de.swfdtf.game.*;

public class Minispiel {
    @Save int treffer;
    Await<Integer> offen;

    @VJava public Await<Integer> starten() {
        treffer = 0;
        offen = new Await<>();
        return offen;
    }

    @Draw void zeichne(GameCanvas canvas) {
        if (offen == null || offen.isDone()) {
            return;
        }
        canvas.rect(0, 0, canvas.width(), canvas.height(), "#000000aa");
        canvas.text("Klicke dreimal: " + treffer, 40, 60, "#ffffff");
        if (canvas.clicked()) {
            treffer++;
        }
        if (treffer >= 3) {
            offen.complete(treffer);
        }
    }
}
```

<!-- verify: skip braucht Minispiel.java -->
```vjava
@Java import {Minispiel}

label start:
    $ treffer = await Minispiel.starten()
    "Du hast [treffer] Treffer."
```

| Aufgabe | Methode |
| :--- | :--- |
| Größe | `width()`, `height()` |
| Fläche | `rect(x, y, w, h, farbe)` |
| Linie | `line(x1, y1, x2, y2, breite, farbe)` |
| Bild | `image(bild, x, y, w, h)` |
| Text | `text(text, x, y, farbe)` |
| Maus | `mouseX()`, `mouseY()`, `clicked()` |
| Tasten und Gamepad | `pressed("left")`, dazu `right`, `up`, `down`, `confirm`, `cancel` |

Der Ursprung liegt oben links. Farben schreibst du als `#rgb`, `#rrggbb` oder `#rrggbbaa`.

Mit einem Namen, zum Beispiel `@Draw("karte")`, bettest du die Zeichnung in einen Screen ein. `overlay_screen` zeigt ihn über dem Spiel:

```vjava
config:
    overlay_screen = "kartenansicht"

screen kartenansicht:
    draw "karte" xpos 100 ypos 100 xsize 400 ysize 300

label start:
    "Hier ist die Karte."
```

## IDE einrichten

```bash
./gradlew setupIde -PkagayakiProject=meinspiel
```

Der Befehl legt `build.gradle` und `settings.gradle` im Spielordner an. Öffne danach diesen Ordner in der IDE. Vorhandene Dateien überschreibt er nicht, auch keine `.kts`-Fassungen. Beim Export werden die beiden Dateien nicht mitgenommen.

Das vJava-Plugin für IntelliJ vervollständigt `@VJava`-Methoden im Skript und springt zur Java-Datei.

Speicherst du im Studio bei laufender Vorschau eine `.java`-Datei, übersetzt die Engine sie neu und tauscht sie aus. `@Save`-Werte bleiben erhalten. Bei einem Fehler läuft die alte Fassung weiter.

## Testen mit FakeGame

`FakeGame` ist eine Engine ohne Fenster. Lege Tests in den Ordner `test/` deines Projekts:

<!-- verify: skip braucht JUnit -->
```java
import de.swfdtf.game.*;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FluchtTest {
    @Test
    void springtNachZweiSekunden() {
        FakeGame game = new FakeGame();
        Flucht flucht = game.inject(new Flucht());

        flucht.spaeter();
        game.advance(1.0);
        assertEquals(List.of(), game.jumps());
        game.advance(1.0);
        assertEquals(List.of("ende"), game.jumps());
    }

    @Test
    void merktSichDieAntwort() {
        FakeGame game = new FakeGame();
        game.inject(new Flucht()).fragen();
        game.returnFrom("frage", 3);
        assertEquals(3, game.vars().getInt("antwort", 0));
    }
}
```

```bash
./gradlew testGame -PkagayakiProject=meinspiel
```

| Methode | Zweck |
| :--- | :--- |
| `inject(objekt)` | setzt alle Felder vom Typ `Game` und gibt das Objekt zurück |
| `advance(sekunden)` | lässt Zeit vergehen und fällige `after`-Aufgaben laufen |
| `returnFrom(label, wert)` | beendet einen offenen `call` |
| `jumps()` | alle Sprungziele |
| `events()` | alles, was passiert ist, zum Beispiel `music kampf.ogg` |

`FakeGame` ruft keine Annotationen auf. Methoden mit `@EveryFrame` oder `@OnClick` rufst du im Test selbst auf.

### Die ganze Geschichte testen

Für Skript und Java zusammen spielst du das Projekt ohne Fenster durch:

```java
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import java.nio.file.Path;

public class Durchlauf {
    public static void main(String[] args) throws Exception {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().headless(true).build());
        ScriptSession spiel = new ScriptSession(ProjectScanner.scan(Path.of("meinspiel")), engine);
        spiel.start();
        System.out.println(spiel.getRuntime().getActiveDialogue().interpolatedText());
        spiel.advance();
        spiel.update(0.02);
    }
}
```

`advance()` klickt weiter, `choose(0)` nimmt die erste Auswahl, und `update(sekunden)` lässt Zeit vergehen. Nutze dafür eine Kopie des Projekts, denn der Durchlauf schreibt nach `saves/`.

## Fremde JARs und volle Rechte

Eigene Klassen dürfen zunächst keine Dateien, Prozesse, Threads, Netzverbindungen und keine Reflexion benutzen. JARs werden nicht geladen. Die ganze Liste steht unter [Sperren](../reference/api/embedded-java-scope.md#sperren).

1. Schalte das Projekt in `project.vjava.json` frei:

   ```json
   {
     "title": "Mein Spiel",
     "java": { "fullAccess": true }
   }
   ```

2. Lege die JARs in den Ordner `lib/` des Projekts.
3. Importiere die Klassen in deinen `.java`-Dateien wie gewohnt.

Die Engine schreibt beim Start eine Warnung, dass das Projekt vollen Zugriff hat.

**Die Sperre ist keine Sandbox.** Sie schützt vor Versehen. Ein fremdes Projekt kann `fullAccess` selbst setzen. Java-Blöcke `@->{ }<<` haben gar keine Sperre. Öffne fremde Projekte nur, wenn du ihnen vertraust.

## Vom Block zur Klasse wechseln

Wird ein Block zu groß, ziehst du ihn in eine Klasse um:

1. Lege die Klasse an und kopiere den Code in eine `@VJava`-Methode.
2. Ersetze `state.getInt` und `state.set` durch `@Save`-Felder. Werte, die das Skript braucht, bleiben mit `game.vars()` Skriptvariablen.
3. Ersetze den Block durch den Aufruf und ergänze `@Java import`.
4. Übernimm Werte aus alten Spielständen in `@OnLoad`.

Vorher:

```vjava
default gold = 0

label start:
    @->{ state.set("gold", state.getInt("gold", 0) + 25); }<<
    "Du hast [gold] Gold."
```

Nachher:

```java
import de.swfdtf.game.*;

public class Beutel {
    Game game;
    @Save int gold;
    @Save boolean umgezogen;

    @OnLoad void alterStand() {
        if (!umgezogen) {
            gold = game.vars().getInt("gold", 0);
            umgezogen = true;
        }
    }

    @VJava public void gib(int menge) {
        umgezogen = true;
        gold += menge;
    }

    @VJava public int gold() {
        return gold;
    }
}
```

<!-- verify: skip braucht Beutel.java -->
```vjava
@Java import {Beutel}

label start:
    Beutel.gib(25)
    "Du hast [Beutel.gold()] Gold."
```

`@OnLoad` läuft, nachdem die geladene Dialogzeile gebaut ist. Diese eine Zeile kann deshalb noch den Startwert zeigen. Ab der nächsten stimmt der Wert.

### Felder umbenennen

Die Engine findet Felder über ihren Namen. Benennst du ein `@Save`-Feld um, geht der alte Wert verloren. Behalte das alte Feld und kopiere den Wert in `@OnLoad`. Für Skriptvariablen nimmst du einen [Migrationsschritt](../reference/save-schema.md#versionen-und-migration). Benenne auch Klassen nicht um, solange Spielstände Objekte davon enthalten.

## Exportieren

```bash
./gradlew exportGame -PkagayakiProject=meinspiel
```

Jeder Export enthält deine Klassen übersetzt, nie als Quelltext. Das fertige Spiel braucht kein JDK. Beim Bauen wird auch die Sperre geprüft. Ein Fehler bricht den Export mit Datei und Zeile ab.

| Ziel | Was mit deinem Java passiert | Geprüft mit |
| :--- | :--- | :--- |
| Studio und Start aus dem Projektordner | wird beim Start übersetzt; braucht ein JDK mit dem Modul `jdk.compiler` | Engine-Tests |
| `exportGame` als `.vpak` | Klassen und Blöcke liegen in `bytecode/kagayaki-java.bin` | Lauf ohne `jdk.compiler` |
| Streaming-Paket | wie `.vpak`; JARs liegen im Startpaket | ausgepackt und gestartet |
| `exportGame -Pexport=jar` | wie `.vpak` | Lauf ohne `jdk.compiler` |
| Android nativ | wird beim Bauen übersetzt und in das Android-Format DEX gewandelt | Emulator |
| iOS nativ | wird beim Bauen in die App gelinkt | Simulator |
| Web | wird nach JavaScript übersetzt | Chromium, Firefox, WebKit |

- **Verschleiern:** Mit `-Pexport=jar -Pobfuscate` bekommen Methoden ohne `@VJava`, ohne Ereignis und ohne `@Keep` neue Namen. Klassen, Felder und Parameter behalten ihre. Suchst du Methoden per Reflexion, markiere sie mit `@Keep`.
- **JARs:** `.vpak` und JAR legen sie in `lib/` neben das Spiel. Android und iOS bauen sie ein. Dort und im Web laufen sie nur, wenn die Plattform alles Nötige mitbringt.
- **Web:** Es gibt keine Dateien, keine gewohnten Threads und keine Reflexion. Einige JDK-Klassen fehlen. `webBuild` bricht dann mit Datei und Zeile ab, auch mit `fullAccess`. Austauschen im Lauf gibt es nicht.
- **Android und iOS:** `clicked()` und `@OnClick` reagieren auf Antippen. `pressed` braucht Tastatur oder Gamepad und wird auf iOS nicht ausgelöst.
- **iOS:** 2D-Bilder werden in einen festen Rahmen von 600 x 960 eingepasst. Dieser Rahmen ist auch die Klickfläche. Sie ist also anders als am Desktop.

Alle Wege stehen unter [Bauen und verteilen](build-and-distribute.md).

## Beispielprojekt

Im Quellbaum liegt ein kleines Spiel unter `demo/java-beispiel/`:

| Datei | Zeigt |
| :--- | :--- |
| `main.vjava` | Kampf, Inventar, Minispiel und Sprung zum Ende |
| `Kampf.java` | `@Save` und `@VJava` |
| `figuren/Gegner.java` | Objekte, die im Skript entstehen |
| `inventar/Rucksack.java` | ein Paket und eine gespeicherte Map |
| `Minispiel.java` | `await` und `@Draw` |

Der Test `JavaBeispielProjektTest` spielt es ohne Fenster durch:

```bash
./gradlew test --tests de.swfdtf.parser.JavaBeispielProjektTest
```

## Bekannte Grenzen und offene Punkte

| Punkt | Stand |
| :--- | :--- |
| Zwei Variablen mit demselben Objekt | nach dem Laden zwei getrennte Objekte |
| Objekte, die sich im Kreis verweisen | lassen sich nicht speichern |
| offene `call`- und `after`-Aufrufe | fehlen nach dem Laden |
| Endlosschleife | hält das Spiel an; es gibt kein Zeitlimit, nur eine Warnung, wenn ein Aufruf nach mehr als 100 ms zurückkehrt |
| Sperre | keine Sicherheitsgrenze; für Blöcke gibt es keine |
| Java-Block-Objekte in `persistent` | verhindern den nächsten Start |
| echte Android- und iOS-Geräte | nicht geprüft, nur Emulator und Simulator |
| echte Bibliotheken aus `lib/` auf Android, iOS und im Web | nicht geprüft |
| `draw "name"` in einem Screen auf iOS | nicht eigens geprüft |
| Bedienung des Plugins in IntelliJ | nicht von Hand geprüft |

## Troubleshooting

| Problem | Ursache und Lösung |
| :--- | :--- |
| `Kaputt.java:2: incompatible types` | Fehler beim Übersetzen. Datei und Zeile stehen vorn. Das Spiel startet erst nach der Korrektur. |
| Die Zeile im Fehler eines Blocks passt nicht | Beginnt der Code in der Zeile nach `@->{`, ist die gemeldete Zeile um eins zu klein. Schau eine Zeile tiefer. |
| `@Java import` wird abgelehnt | Die Zeile steht nicht ganz oben. Verschiebe sie vor alle anderen Deklarationen. |
| `Kampf.angriff(5)` als eigene Zeile wird nicht erkannt | In dieser `.vjava`-Datei fehlt `@Java import {Kampf}`. |
| Eine Methode wird nicht gefunden | `@VJava` oder `public` fehlt. Dieser Fehler beendet den Lauf, anders als eine Exception in der Methode. |
| Eine Variable behält nach einem Aufruf den alten Wert | Die Methode hat eine Exception geworfen. Sieh ins Protokoll. |
| `Sandbox: Boese.java benutzt java.io.File` | Die Sperre greift, auch wenn der Name nur in einem Text steht. Ändere den Code oder setze `fullAccess`. |
| Ein JAR in `lib/` wird nicht gefunden | `"fullAccess": true` fehlt. |
| `Methode 'x' darf nur den Parameter GameCanvas haben` | Die Parameter passen nicht zur Annotation. |
| Das Skript bleibt nach `await` stehen | Niemand ruft `complete` auf. Prüfe die Id in `@OnClick` und baue einen Abbruch ein. |
| Das Spiel friert ein | Eine Schleife endet nicht. Verteile lange Arbeit auf mehrere `@EveryFrame`-Aufrufe. |
| Ein Wert ist nach dem Laden weg | `@Save` fehlt, oder das Feld wurde umbenannt. |
| Speichern meldet ein Feld | Der Typ ist nicht speicherbar. Nimm einen erlaubten Typ oder entferne `@Save`. |
| Das Spiel startet nach `persistent.set` nicht mehr | In `persistent.dat` liegt ein Objekt aus einem Java-Block. Lösche `saves/persistent.dat` und speichere dort einfache Werte. |
| `setupIde requires -PkagayakiProject=<dir>` | Gib den Spielordner an. |

## Siehe auch

- [Eingebettetes Java: Regeln und Umfang](../reference/api/embedded-java-scope.md)
- [Engine-API](../reference/api/engine-api.md)
- [Ereignisse und Hooks](../reference/api/events-and-hooks.md)
- [Aufbau des Spielstands](../reference/save-schema.md)
- [Werkzeuge einrichten](setup-tooling-and-linting.md)
