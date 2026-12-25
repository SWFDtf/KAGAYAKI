# Ereignisse und Hooks

Diese Seite nennt alles, worauf dein Code reagieren kann: Annotationen in eigenen Java-Klassen, Auslöser im Skript, Ereignisse der Engine und Nachrichten von Plugins. Ein Hook ist eine Methode, die die Engine zu einem festen Zeitpunkt selbst aufruft.

| Gruppe | Beispiele | Für wen |
| :--- | :--- | :--- |
| [Annotationen](#übersicht-der-annotationen) | `@EveryFrame`, `@OnLabel`, `@Draw` | eigene `.java`-Klassen |
| [Skript-Auslöser](#skript-auslöser) | `on_overlap`, `trigger_zone`, `after` | `.vjava`-Dateien |
| [Engine-Ereignisse](#engine-ereignisse) | `ScriptNamedEvent`, `TimelineCues.Cue` | Java-Blöcke, Bibliothek, Plugins |
| [Quest-Ereignisse](#quest-ereignisse) | `QuestStatusChanged` | Java mit eigenem `QuestJournal` |
| [Zuhörer der Laufzeit](#zuhörer-der-laufzeit) | `setLabelListener` | Bibliothek, Werkzeuge |
| [Plugin-Ereignisse](#plugin-ereignisse) | `onEnable`, `@PluginEventListener` | Plugins |

Kein Ereignis auf dieser Seite lässt sich abbrechen. Ein Hook kann den Ablauf nur danach ändern, zum Beispiel mit `game.jump`. Eine Ausnahme sind Eingaben: Ein Zeichner kann sie für sich behalten, siehe [`@Draw`](#draw).

## Reihenfolge im Frame

Das Spiel rechnet in festen Schritten von 1/60 Sekunde. Ein Schritt heißt hier Takt. Ein gezeichnetes Bild kann null, einen oder mehrere Takte enthalten.

```mermaid
flowchart TD
    A[Eingaben lesen] --> B[Neuladen, falls angefordert]
    B --> C[Bild-Animationen]
    C --> D["@EveryFrame"]
    D --> E[fällige game.after-Aufgaben]
    E --> F{game.jump oder game.call offen?}
    F -- ja --> G[Label betreten: @OnLabel]
    F -- nein --> H["3D-Klicks: @OnClick"]
    H --> I["3D-Zonen: @OnZone"]
    I --> J[Labels von 3D-Zonen und 3D-Klicks]
    J --> K[after-Timer des Skripts]
    K --> L[Hintergrundabläufe, await, move, pause, Zeitgrenzen]
    L --> M[Autosave]
    G --> M
    M --> N[Audio, Übergänge]
    N --> O[Bewegung und Berührung: on_overlap, on_collide, trigger_zone]
    O --> P["@Draw"]
    P --> Q[Tasten, Gamepad, Screens]
    Q --> R["2D-Klicks: @OnClick"]
    R --> S[Bild zeichnen]
```

Regeln dazu:

- Hat `@EveryFrame` oder `game.after` einen Sprung bestellt, entfällt der Rest der Skript-Rechnung in diesem Takt.
- `@EveryFrame` läuft auch, während ein Dialog, ein Menü oder `await` wartet.
- Ist die Simulation im Studio angehalten, läuft kein Hook.
- Haben mehrere Klassen denselben Hook, laufen alle. Verlasse dich nicht auf eine Reihenfolge zwischen Klassen oder zwischen Methoden derselben Klasse.

## Übersicht der Annotationen

Alle Annotationen liegen in `de.swfdtf.game`. Sie wirken nur in `.java`-Klassen des Projekts, nicht in Java-Blöcken.

| Annotation | An | Parameter der Methode | Wann |
| :--- | :--- | :--- | :--- |
| [`@VJava`](#vjava) | Methode | beliebig | wenn das Skript sie aufruft |
| [`@EveryFrame`](#everyframe) | Methode | keiner oder `double` | jeder Takt |
| [`@OnLabel`](#onlabel) | Methode | keiner oder `String` | beim Betreten eines Labels |
| [`@OnClick`](#onclick) | Methode | keiner | Klick auf ein Objekt |
| [`@OnZone`](#onzone) | Methode | keiner | Betreten einer 3D-Zone |
| [`@OnSave`](#onsave) | Methode | keiner | vor dem Speichern |
| [`@OnLoad`](#onload) | Methode | keiner | nach dem Laden |
| [`@Draw`](#draw) | Methode | `GameCanvas` | jeder Takt, zum Zeichnen |
| [`@Save`](#save) | Feld | | Feld gehört zum Spielstand |
| [`@Keep`](#keep) | Typ, Methode, Feld | | Name bleibt beim Verschleiern |

Gemeinsame Regeln für Ereignis-Methoden:

- Sichtbarkeit ist egal. Nur `@VJava` verlangt `public`.
- Sie laufen auf dem gemeinsamen Objekt der Klasse. Die Klasse braucht dafür einen Konstruktor ohne Parameter.
- Rückgabewerte werden nicht beachtet.
- Hooks aus Oberklassen werden geerbt.
- Eine Exception wird gemeldet und das Spiel läuft weiter.
- Falsche Parameter melden beim Start `Methode 'x' darf keine Parameter haben` oder `Methode 'x' darf nur den Parameter double haben` (entsprechend `String` oder `GameCanvas`).

## `@VJava`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Macht eine öffentliche Methode aus dem Skript aufrufbar.

### Zeitpunkt

Wenn das Skript den Aufruf erreicht. Der Aufruf läuft sofort und hält das Skript so lange an.

### Argumente und Parameter

Die Annotation hat keine Werte. Die Methode darf beliebige Parameter haben, siehe [Erlaubte Typen](embedded-java-scope.md#erlaubte-typen).

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Kampf {
    @Save int hp = 100;

    @VJava public int angriff(int schaden) {
        hp -= schaden;
        return hp;
    }
}
```

### Hinweise

- Aufruf im Skript: `$ rest = Kampf.angriff(5)`, als eigene Zeile `Kampf.angriff(5)` oder im Text `[Kampf.angriff(5)]`.
- Gibt die Methode ein `Await<T>` zurück, wartet das Skript mit `await`.
- Ist die Methode nicht `public`, startet das Spiel nicht: `@VJava-Methode 'x' muss public sein`.
- Überladungen sind erlaubt.

## `@EveryFrame`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Läuft in jedem Takt der Simulation.

### Zeitpunkt

60-mal je Sekunde Spielzeit, vor allen Skript-Timern. Auch während das Skript wartet und nach dem Ende der Geschichte. Nicht vor dem ersten Start eines Spiels und nicht, solange die Simulation im Studio angehalten ist.

### Argumente und Parameter

Die Annotation hat keine Werte. Die Methode hat keinen Parameter oder einen `double`: die vergangenen Sekunden, mit `time_scale` verrechnet.

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Uhr {
    @Save double sekunden;

    @EveryFrame void tick(double dt) {
        sekunden += dt;
    }

    @VJava public int minuten() {
        return (int) (sekunden / 60);
    }
}
```

### Hinweise

Halte die Methode kurz. Dauert ein Aufruf über 100 ms, erscheint einmal eine Warnung.

## `@OnLabel`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Läuft, wenn das Skript ein Label betritt.

### Zeitpunkt

Direkt beim Betreten, vor der ersten Anweisung des Labels. Das gilt für den Start, `jump`, `call`, Auswahlen, Zonen und `game.jump`. Beim Laden eines Spielstands läuft es nicht für das wiederhergestellte Label.

### Argumente und Parameter

| Name | Typ | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- |
| `value` | `String` | Nein | `""` | Name des Labels. Leer bedeutet jedes Label. |

Die Methode hat keinen Parameter oder einen `String`: den Namen des Labels.

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Tagebuch {
    Game game;

    @OnLabel("finale") void finale() {
        game.audio().music("assets/audio/finale.ogg");
    }

    @OnLabel void jedes(String label) {
        game.log().info("Label: " + label);
    }
}
```

## `@OnClick`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Läuft, wenn der Spieler ein 3D-Objekt oder ein 2D-Bild anklickt oder benutzt.

### Zeitpunkt

3D: im Rechenschritt der 3D-Bühne, vor `@OnZone`. 2D: am Ende des Takts, nach den Screens.

### Argumente und Parameter

| Name | Typ | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- |
| `value` | `String` | Ja | keiner | Id des 3D-Objekts oder Tag des 2D-Bilds. |

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Truhe {
    Game game;
    @Save boolean offen;

    @OnClick("truhe") void auf() {
        if (!offen) {
            offen = true;
            game.jump("truhe_offen");
        }
    }
}
```

### Hinweise

- **2D:** Es zählt das umschließende Rechteck, auch bei Drehung. Liegen mehrere anklickbare Bilder übereinander, gewinnt das oberste. Unsichtbare Bilder zählen nicht.
- **2D** reagiert nur, wenn kein Bedienelement und kein Zeichner den Klick genommen hat, kein Dialogfenster offen ist und keine 3D-Bühne aktiv ist. Der Dialog schaltet dabei nicht weiter.
- **3D:** Klick und Aktionstaste zählen beide.

## `@OnZone`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Läuft, wenn die Spielfigur eine 3D-Zone betritt.

### Zeitpunkt

Einmal beim Betreten, in der Rechnung der 3D-Bühne, vor dem Label der Zone. Erst nach dem Verlassen kann es wieder laufen.

### Argumente und Parameter

| Name | Typ | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- |
| `value` | `String` | Ja | keiner | Id aus `zone3d`. |

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Waechter {
    @Save int besuche;

    @OnZone("tor") void amTor() {
        besuche++;
    }

    @VJava public int besuche() {
        return besuche;
    }
}
```

### Hinweise

- Die Zone legst du im Skript an, siehe [`zone3d`](../statements/buehne-3d.md#zone3d).
- Für `trigger_zone` der 2D-Bühne gilt die Annotation nicht.
- Ein Ereignis für das Verlassen gibt es nicht.

## `@OnSave`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Läuft unmittelbar vor dem Speichern. Hier bringst du deine Felder in Ordnung.

### Zeitpunkt

Vor jedem Speichern: Speicherbildschirm, Schnellspeichern und Autosave. Nicht beim Neuladen im Studio und nicht bei den Punkten zum Zurückrollen.

### Argumente und Parameter

Keine Werte, keine Parameter.

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Karte {
    @Save String stand = "";
    final StringBuilder puffer = new StringBuilder();

    @VJava public void gehe(String ort) {
        puffer.append(ort).append(';');
    }

    @OnSave void sichern() {
        stand += puffer;
        puffer.setLength(0);
    }
}
```

### Hinweise

Beim Zurückrollen zählt nur, was in `@Save`-Feldern steht. Halte Werte deshalb möglichst immer dort.

## `@OnLoad`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Läuft, nachdem ein Zustand wiederhergestellt wurde.

### Zeitpunkt

Nach dem Laden eines Spielstands, nach dem Zurückrollen, nach dem Vorrollen und nach dem Neuladen im Studio. Die `@Save`-Felder und Skriptvariablen sind dann schon gesetzt.

### Argumente und Parameter

Keine Werte, keine Parameter.

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Hud {
    @Save int hp = 100;
    double angezeigt = 100;

    @OnLoad void geladen() {
        angezeigt = hp;
    }

    @EveryFrame void gleiten(double dt) {
        angezeigt += (hp - angezeigt) * Math.min(1, dt * 5);
    }
}
```

### Hinweise

Bei einem neuen Spiel läuft `@OnLoad` nicht. Starte neue Aufgaben mit `game.after` hier neu, denn offene Aufgaben sind nach dem Laden weg.

## `@Draw`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Methode | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Zeichnet eigene Grafik über das Spiel oder in ein Widget eines Screens.

### Zeitpunkt

In jedem Takt nach Skript und Bewegung. Nicht im Hauptmenü und nicht nach dem Ende der Geschichte. Zeichner ohne Namen pausieren, solange ein Dialogfenster offen ist.

### Argumente und Parameter

| Name | Typ | Pflicht | Standardwert | Beschreibung |
| :--- | :--- | :--- | :--- | :--- |
| `value` | `String` | Nein | `""` | Name für das Widget. Leer bedeutet über dem ganzen Spiel. |

Die Methode hat einen Parameter: [`GameCanvas`](engine-api.md#typ-gamecanvas).

### Abbrechbar

Nein. Eingaben kann der Zeichner aber für sich behalten, siehe unten.

### Beispiel

```java
import de.swfdtf.game.*;

public class Leiste {
    @Save int hp = 80;

    @Draw void ueberAllem(GameCanvas canvas) {
        canvas.rect(40, 40, 300, 20, "#00000099");
        canvas.rect(40, 40, 3 * hp, 20, "#e04040");
    }

    @Draw("karte") void karte(GameCanvas canvas) {
        canvas.rect(0, 0, canvas.width(), canvas.height(), "#203040");
        canvas.text("Karte", 10, 40, "#ffffff");
    }
}
```

### Hinweise

Ein Zeichner mit Namen erscheint nur dort, wo ein Screen ihn einbaut:

```text
draw "karte" xpos 100 ypos 100 xsize 400 ysize 300
```

Maße und Zeiger gelten dann für diese Fläche. Mehr dazu unter [`draw`](../ui/elements.md#draw).

**Eingaben behalten.** Fragt ein Zeichner `pressed("confirm")` ab und bekommt `true`, reagiert der Dialog nicht auf diese Taste. Ein Klick gehört dem Zeichner, wenn `clicked()` `true` lieferte und unter dem Zeiger etwas liegt, das er gezeichnet hat.

| Aktion | Tastatur | Gamepad |
| :--- | :--- | :--- |
| `left` | Pfeil links, `A` | Steuerkreuz links, linker Stick |
| `right` | Pfeil rechts, Taste der Aktion `Right` (ab Werk `D`) | Steuerkreuz rechts, linker Stick |
| `up` | Pfeil hoch, Taste der Aktion `Up` (ab Werk `W`) | Steuerkreuz hoch, linker Stick |
| `down` | Pfeil runter, `S` | Steuerkreuz runter, linker Stick |
| `confirm` | Taste der Aktion `Advance` (ab Werk Leertaste), Eingabe, Eingabe im Ziffernblock | `A` |
| `cancel` | `Esc` | `B` |

## `@Save`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Feld | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Nimmt ein Feld in den Spielstand auf.

### Zeitpunkt

Der Wert wird beim Speichern und an jedem Punkt zum Zurückrollen festgehalten. Beim Laden und Zurückrollen wird er gesetzt, bevor `@OnLoad` läuft.

### Argumente und Parameter

Keine Werte. Erlaubte Feldtypen stehen unter [Erlaubte Typen](embedded-java-scope.md#erlaubte-typen).

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Beutel {
    @Save java.util.Map<String, Integer> dinge = new java.util.TreeMap<>();
    int nichtGespeichert;

    @VJava public void nimm(String ding) {
        dinge.merge(ding, 1, Integer::sum);
    }
}
```

### Hinweise

- Gilt für das gemeinsame Objekt einer Klasse. Objekte in Skriptvariablen speichern alle Felder, auch ohne `@Save`.
- Benennst du ein Feld um, geht der gespeicherte Wert verloren.
- `static` ist verboten. `transient` nicht mit `@Save` kombinieren.

## `@Keep`

**Kategorie:** Annotation | **Kontext:** eigene `.java`-Klasse, Typ, Methode oder Feld | **Visual-Graph-Support:** Nein

### Kurzbeschreibung

Behält den Namen beim Verschleiern. Verschleiern heißt: Der Export ersetzt Namen durch kurze Zeichen.

### Zeitpunkt

Beim Export als JAR mit `-Pobfuscate`. Zur Laufzeit hat die Annotation keine Wirkung.

### Argumente und Parameter

Keine Werte.

### Abbrechbar

Nein.

### Beispiel

```java
import de.swfdtf.game.*;

public class Werkzeug {
    @Keep void perReflexionGesucht() {
    }
}
```

### Hinweise

Klassen, Felder und Methoden mit `@VJava` oder einer Ereignis-Annotation behalten ihren Namen auch ohne `@Keep`. Du brauchst es nur, wenn Code mit `fullAccess` Methoden über ihren Namen sucht.

## Skript-Auslöser

Diese Anweisungen verbinden ein Geschehen mit einem Label. Jede hat einen eigenen Eintrag in der Anweisungsreferenz.

| Anweisung | Feuert | Aktion | Bleibt aktiv? | Im Spielstand? |
| :--- | :--- | :--- | :--- | :--- |
| [`on_event`](../statements/kontrollfluss.md#on_event) | Ereignis auf einem angeschlossenen Bus | `call`, `jump` | ja | nein |
| [`after`](../statements/kontrollfluss.md#after) | nach einer Zeit | `call`, `jump` | nein, einmal | nein |
| [`on_tween_end`](../statements/bewegung-und-physik.md#on_tween_end) | der letzte Tween eines Bilds endet | siehe Eintrag | nein, einmal | nein |
| [`on_collide`](../statements/bewegung-und-physik.md#on_collide) | zwei Bilder beginnen sich zu berühren | `jump` | ja | ja |
| [`on_overlap`](../statements/bewegung-und-physik.md#on_overlap) | `enter`, `stay` oder `exit` einer Berührung | `call` | ja | ja |
| [`trigger_zone`](../statements/bewegung-und-physik.md#trigger_zone) | ein Bild betritt eine 2D-Zone | `call`, `jump` | ja | ja |
| [`on_interact`](../statements/bewegung-und-physik.md#on_interact) | Aktionstaste in der Nähe eines Bilds | `call`, `jump` | ja | nein |
| [`zone3d`](../statements/buehne-3d.md#zone3d) | die Figur betritt eine 3D-Zone | `jump` | ja | ja |
| [`menu`](../statements/dialog-und-text.md#menu) mit `timeout` | die Zeit für eine Auswahl läuft ab | siehe Eintrag | nein | ja |

### Namen für `on_event`

Es gibt **keine feste Liste** von Namen, und das ausgelieferte Spiel sendet keine. Der Grund: Niemand legt im Spiel einen `EngineEventBus` an und verbindet ihn mit der Laufzeit. `on_event` meldet sich zwar an, feuert aber erst, wenn dein Java-Code einen Bus anschließt.

Ein Name passt in diesen Fällen:

| Schreibweise | Passt auf | Groß- und Kleinschreibung |
| :--- | :--- | :--- |
| `"tor_offen"` | `ScriptNamedEvent` mit `name` gleich `tor_offen` | egal |
| `"Cue"` | jede Ereignisklasse mit dem einfachen Namen `Cue` | egal |
| `"mein.paket.TorOffen"` | die Klasse mit diesem vollen Namen | muss stimmen |

So schließt du einen Bus an und sendest ein Ereignis:

```vjava
@->{
    engine.registerService(EngineEventBus.class, new EngineEventBus(engine.getLogger()));
    engine.requireService(de.swfdtf.parser.ScriptRuntime.class)
            .bindEventBus(engine.requireService(EngineEventBus.class));
}<<

label start:
    on_event "tor_offen" jump reaktion
    @->{
        engine.requireService(EngineEventBus.class).publish(
                new de.swfdtf.parser.ScriptRuntime.ScriptNamedEvent("tor_offen", Map.of()));
    }<<
    "Diese Zeile kommt nicht."
    return

label reaktion:
    "Das Tor geht auf."
```

Drei Fallen:

- Sende ein Ereignis für `call` nicht aus einem Block im Ablauf des Skripts. Nach der Rückkehr läuft der Block noch einmal und sendet erneut. Mit `jump` oder von außerhalb des Skripts passiert das nicht.
- Die Nutzdaten (`payload`) kommen nicht im Skript an. Lege Werte vorher mit `state.set` ab.
- Blöcke auf Dateiebene laufen beim Laden eines Spielstands nicht. Schließe den Bus dann in anderer Weise an, zum Beispiel in einem Plugin.

Einfacher ist meist eine eigene Klasse mit `game.jump` oder `game.call`.

## Engine-Ereignisse

Ein Engine-Ereignis ist ein Objekt mit dem Interface `EngineEvent`. Es läuft über einen `EngineEventBus`. Die Engine enthält genau zwei Ereignistypen.

### `EngineEvent`

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `timestampNanos()` | `long` | Zeitpunkt; Vorgabe ist `System.nanoTime()` im Moment des Aufrufs |

### `ScriptRuntime.ScriptNamedEvent`

- **Zeitpunkt:** wenn dein Code es mit `publish` sendet. Die Engine sendet es nie selbst.
- **Abbrechbar:** nein.

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `name` | `String` | Name für `on_event` |
| `payload` | `Map<String, Object>` | freie Zusatzdaten für Java-Zuhörer |

### `TimelineCues.Cue`

- **Zeitpunkt:** `TimelineCues.fire(from, to, sink)` übergibt alle Marken mit `from < time <= to` an `sink`. Das nutzt die Zeitleiste der Oberfläche. Auf einen Bus gelangt die Marke nur, wenn `sink` sie dort veröffentlicht.
- **Abbrechbar:** nein.

| Feld | Typ | Bedeutung |
| :--- | :--- | :--- |
| `name` | `String` | Name der Marke |
| `time` | `double` | Zeit in Sekunden, mindestens 0, sonst `IllegalArgumentException` |
| `action` | `TimelineCues.Action` | `PLAY_SFX` (Klang), `SCREEN` (Screen), `EVENT` (freies Ereignis) |
| `argument` | `String` | Zusatz zur Aktion, zum Beispiel ein Dateiname |

### `EngineEventBus`

| Eigenschaft | Verhalten |
| :--- | :--- |
| Thread | `publish` ruft die Zuhörer sofort im Thread des Senders auf. Anmelden und Senden sind aus jedem Thread erlaubt. |
| Reihenfolge | höhere `priority` zuerst, bei Gleichstand in der Reihenfolge der Anmeldung; Vorgabe ist 0 |
| Typen | ein Zuhörer für `EngineEvent` bekommt alle Ereignisse, einer für eine Klasse nur diese und ihre Untertypen |
| Fehler | eine `RuntimeException` im Zuhörer wird protokolliert, die übrigen laufen weiter |
| Abmelden | `EventSubscription.unsubscribe()` oder `close()` |
| Abbrechbar | nein |

Eigenes Ereignis und Zuhörer:

```java
import de.swfdtf.core.EngineEvent;
import de.swfdtf.core.EngineEventBus;
import de.swfdtf.core.EventSubscription;

public class BusBeispiel {
    public record TorOffen(String tor) implements EngineEvent {
    }

    public static void main(String[] args) {
        EngineEventBus bus = new EngineEventBus();
        try (EventSubscription abo = bus.subscribe(TorOffen.class, e -> System.out.println(e.tor()), 10)) {
            bus.publish(new TorOffen("Nordtor"));
        }
    }
}
```

## Quest-Ereignisse

`QuestEventBus` und `QuestJournal` sind fertige Bausteine in `de.swfdtf.state`. Das Spiel legt sie nicht selbst an. Du brauchst eigenen Java-Code, der beide erzeugt. Zuhörer laufen sofort, im Thread des Senders und in der Reihenfolge der Anmeldung. Ein Zuhörer bekommt genau den Typ, den er angemeldet hat. Eine Exception im Zuhörer geht an den Sender. Kein Quest-Ereignis ist abbrechbar.

**Eingang:** Diese Ereignisse sendest du. Sie treiben Ziele voran.

| Ereignis | Zeitpunkt | Felder |
| :--- | :--- | :--- |
| `QuestEvent.EntityKilled` | ein Gegner ist besiegt | `String entityType`, `String entityId` |
| `QuestEvent.ItemAcquired` | Gegenstände erhalten | `String itemId`, `int count` (mindestens 1) |
| `QuestEvent.LocationEntered` | ein Ort ist betreten | `String locationId` |
| `QuestEvent.DialogueFlagSet` | ein Merker im Dialog ändert sich | `String flag`, `boolean value` |

**Ausgang:** Diese Ereignisse sendet `QuestJournal`.

| Ereignis | Zeitpunkt | Felder |
| :--- | :--- | :--- |
| `QuestEvent.ObjectiveProgressed` | ein zählendes Ziel kommt voran | `String questId`, `String objectiveId`, `int progress`, `int target` |
| `QuestEvent.ObjectiveCompleted` | ein Ziel ist erreicht | `String questId`, `String objectiveId`, `boolean optional` |
| `QuestEvent.ObjectiveFailed` | ein Ziel ist gescheitert | `String questId`, `String objectiveId` |
| `QuestEvent.QuestStatusChanged` | der Status einer Quest wechselt | `String questId`, `QuestJournal.Status from`, `QuestJournal.Status to` |
| `QuestEvent.PhaseChanged` | die Quest geht in eine neue Phase | `String questId`, `String from`, `String to` |
| `QuestEvent.RewardGranted` | eine Belohnung wird vergeben | `String questId`, `String rewardId`, `boolean bonus` |

```java
import de.swfdtf.state.QuestEvent;
import de.swfdtf.state.QuestEventBus;

public class QuestZuhoerer {
    public static void main(String[] args) {
        QuestEventBus bus = new QuestEventBus();
        Runnable abmelden = bus.subscribe(QuestEvent.ItemAcquired.class,
                e -> System.out.println(e.itemId() + " x" + e.count()));
        bus.publish(new QuestEvent.ItemAcquired("pilz", 2));
        abmelden.run();
    }
}
```

## Zuhörer der Laufzeit

Diese Methoden sind für Programme gedacht, die KAGAYAKI einbetten, und für Werkzeuge. Jede `set`-Methode hält genau **einen** Zuhörer. Ein zweiter Aufruf ersetzt den ersten. Belegt ein Teil des Spiels den Platz schon, geht dessen Funktion verloren.

| Methode | Zeitpunkt | Daten | Im Spiel belegt? |
| :--- | :--- | :--- | :--- |
| `ScriptRuntime.setLabelListener` | beim Betreten eines Labels | `String`: Name des Labels | nein |
| `ScriptRuntime.setCheckpointListener` | an jedem Punkt zum Zurückrollen: Dialog, Menü, Eingabe | keine | ja, von `ScriptSession` für das Zurückrollen |
| `ScriptRuntime.setGameErrorListener` | bei einem Fehler in eigenen Java-Klassen, je Stelle einmal | `String`: Meldung | ja, für den Hinweis im Spiel |
| `SceneController.setTransitionListener` | wenn `scene`, `show` oder `hide` einen Übergang verlangt | zwei `String`: Anlass, Übergang | ja, für Übergänge |
| `AchievementManager.setOnUnlockListener` | wenn ein Erfolg neu freigeschaltet wird | `AchievementToast` mit `achievement` und `unlockedAt` | nein |
| `InputManager.setGamepadConnectionListener` | ein Gamepad kommt oder geht | `int` Nummer, `boolean` verbunden, `String` Name | nein |
| `InputManager.setRawPointerListener` | jede rohe Zeigerbewegung | siehe [Paketreferenz](pakete/de.swfdtf.core-3.md) | ja, am Desktop |
| `ScreenManager.setSoundCueListener` | die Oberfläche will einen Klang spielen | `UiPolishAndServices.UiCue` | nein |
| `EngineLogger.addListener` | jeder Eintrag im Protokoll | `LogEntry` mit `timestamp`, `level`, `category`, `message` | mehrere erlaubt |

```java
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;

public class ProtokollZuhoerer {
    public static void main(String[] args) {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().headless(true).build());
        engine.getLogger().addListener(eintrag -> System.out.println("Neu: " + eintrag.message()));
        engine.logInfo("Hallo");
    }
}
```

## Plugin-Ereignisse

Es gibt zwei Arten von Plugins.

### `EnginePlugin`

Das Spiel lädt beim Start alle `plugins/*.jar` im Projektordner, sortiert nach Dateinamen. Gefunden werden Klassen, die in `META-INF/services/de.swfdtf.core.EnginePlugin` stehen. Solche Plugins haben vollen Zugriff auf die Engine. Es gibt keine Sperre.

| Hook | Zeitpunkt | Argument | Abbrechbar |
| :--- | :--- | :--- | :--- |
| `onEnable(EngineAPI api)` | beim Start, nachdem Spiel und Studio bereit sind | [`EngineAPI`](engine-api.md#typ-engineapi) | nein; eine Exception wird als Warnung protokolliert |
| `onDisable(EngineAPI api)` | beim Beenden, beim Abmelden und bei `PluginRegistry.disable` | [`EngineAPI`](engine-api.md#typ-engineapi) | nein |

Die Methoden `id()`, `displayName()` und `version()` sind Pflicht und liefern je einen `String`.

```java
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EnginePlugin;

public class WetterPlugin implements EnginePlugin {
    @Override
    public String id() {
        return "wetter";
    }

    @Override
    public String displayName() {
        return "Wetter";
    }

    @Override
    public String version() {
        return "1.0.0";
    }

    @Override
    public void onEnable(EngineAPI api) {
        api.logInfo("Wetter bereit");
    }
}
```

### Isolierte Plugins

Isolierte Plugins sehen nur `de.swfdtf.core.api`, siehe [Engine-API](engine-api.md#paket-deswfdtfcoreapi). Das Spiel lädt sie heute nicht von selbst.

| Hook | Zeitpunkt | Daten | Abbrechbar |
| :--- | :--- | :--- | :--- |
| `IsolatedPlugin.start` | nach dem Laden | `PluginContext` | nein |
| `IsolatedPlugin.invoke` | wenn der Host einen Befehl schickt | `String` | nein |
| `IsolatedPlugin.stop` | beim Schließen des Loaders, das letzte Plugin zuerst | keine | nein |
| Methode mit `@PluginEventListener` | sofort bei `PluginEventBus.publish`, im Thread des Senders | ein `record` | nein |

Eine Empfängermethode ist öffentlich, nicht statisch und hat genau einen Record-Parameter. Eine öffentliche Methode mit anderer Form meldet beim Anmelden `IllegalArgumentException`. Eine nicht öffentliche Methode wird ohne Meldung übergangen. Der einfache Name des Records ist das Thema. Sender und Empfänger dürfen eigene Records mit gleichem Namen und passenden Feldern haben.

```java
import de.swfdtf.core.api.PluginEventBus;
import de.swfdtf.core.api.PluginEventListener;

public class QuestEmpfaenger {
    public record QuestFertig(String id, int gold) {
    }

    @PluginEventListener
    public void fertig(QuestFertig nachricht) {
        System.out.println(nachricht.id() + ": " + nachricht.gold());
    }

    int anmelden(PluginEventBus bus) {
        return bus.subscribe(this);
    }
}
```

## Siehe auch

- [Engine-API für Java](engine-api.md)
- [Eingebettetes Java: Regeln und Umfang](embedded-java-scope.md)
- [Java einbetten](../../how-to/embed-java.md)
- [Packen und Modding](../../how-to/packaging-and-modding.md)
