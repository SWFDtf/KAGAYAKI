# Eingabe, Körper, Tilemaps und Verhalten

Diese Seite beschreibt die Deklarationen für Eingabe-Aktionen, Physikkörper, Kachelkarten und Verhaltensbäume. Sie stehen im Skript auf oberster Ebene, also neben den `label`-Blöcken. Im laufenden Spiel haben sie heute von sich aus keine Wirkung. Du wertest sie mit eigenem Java-Code aus.

## Was im Spiel wirklich läuft

| Deklaration | Parser und Linter | Im laufenden Spiel | Aus Java nutzbar |
| :--- | :--- | :--- | :--- |
| `input_set`, `action`, `analog`, `digital` | Gelesen und geprüft | Nein | Ja, über `VJavaInputDslParser.compile` |
| `combo` | Gelesen und geprüft | Nein | Nur als Daten. Eine Auswertung der Tastenfolge gibt es nicht. |
| `trigger_profile` | Gelesen und geprüft | Nein | Ja, als `AdaptiveTriggerProfile` |
| `body` mit Annotationen | Gelesen und geprüft | Nein | Ja, über `PhysicsBodyCompiler` |
| `tilemap` mit Annotationen | Gelesen und geprüft | Nein, es wird nichts gezeichnet | Nur als Daten, über `VJavaTilemapDslParser` |
| `behavior` | Nur die geschweiften Klammern | Nein | Ja, über `BehaviorDslCompiler` und `BehaviorTreeRuntime` |
| `goap_action` | Nur die geschweiften Klammern | Nein | Ja, über `GoapDslCompiler` und `GoapPlanner` |

Für Steuerung und Kollision, die im Spiel sofort wirken, nimm die Anweisungen aus [Bewegung und Physik](bewegung-und-physik.md). In 3D-Räumen übernimmt das [`explore3d`](buehne-3d.md#explore3d).

Keine dieser Deklarationen legt etwas im Spielstand ab. Zustände, die dein Java-Code daraus aufbaut, musst du selbst speichern.

## Schreibregeln für die Eingabe-Blöcke

Diese Regeln gelten für `input_set`, `combo` und `trigger_profile`.

- Eine Zeile enthält eine Eigenschaft. Wörter trennst du mit Leerzeichen oder Kommas.
- Texte in `"` sind erlaubt. Namen brauchen keine Anführungszeichen.
- Java-Ausdrücke und Variablen gehen hier nicht. Alle Werte sind feste Werte.
- In `combo` und `trigger_profile` darf zwischen Eigenschaft und Wert ein `=` stehen. In `input_set` geht das `=` nur bei Aktionen.

### Steuer-IDs

Eine Steuer-ID nennt eine Taste, einen Knopf oder eine Achse. Die Zahl ist der Code aus GLFW, der Fensterbibliothek der Engine. Sie muss eine ganze Zahl ab 0 sein.

| Form | Bedeutung | Erlaubt bei |
| :--- | :--- | :--- |
| `key:<n>` | Taste der Tastatur, zum Beispiel `key:32` für die Leertaste | digital |
| `mouse:<n>` | Maustaste, `mouse:0` ist links | digital |
| `pad:<n>` | Knopf am Gamepad | digital |
| `axis:<n>` | ganze Achse am Gamepad, Werte von -1 bis 1 | analog |
| `axis+:<n>` | nur die positive Hälfte der Achse, als Knopf | digital |
| `axis-:<n>` | nur die negative Hälfte der Achse, als Knopf | digital |

### Meldungen des Linters

| Code | Stufe | Bedeutung |
| :--- | :--- | :--- |
| `KGY-INP-101` | Fehler | Wert außerhalb des Bereichs oder Steuer-ID passt nicht zur Art der Aktion |
| `KGY-INP-102` | Fehler | Name doppelt vergeben, bei Deklarationen oder bei Aktionen in einem Set |
| `KGY-INP-103` | Warnung | Dasselbe Steuerelement liegt in einem Set auf zwei Aktionen |
| `KGY-INP-104` | Fehler | Elternset oder Aktion unbekannt, oder Sets erben im Kreis |

## `input_set`

**Kategorie:** Eingabe | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `InputSetDecl`

### Kurzbeschreibung

Fasst Aktionen zu einem Satz zusammen. Eine Aktion ist ein Name wie `jump`, an dem eine oder mehrere Tasten hängen. So fragt dein Code nach `jump` und nicht nach einer bestimmten Taste.

### Syntax

```text
input_set <Name> [extends <Elternset> | parent <Elternset>]:
    [parent <Elternset> | extends <Elternset>]
    [priority <Ganzzahl>]
    [consumes <true|false> | consumes_input <true|false>]
    [blocking <true|false>]
    action <name> = <Steuer-ID> [<Steuer-ID> ...]
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `extends`, `parent` | Name | keiner | Elternset. Geht im Kopf oder als eigene Zeile. Beide Wörter bedeuten dasselbe. |
| `priority` | Ganzzahl | `0` | Sets mit höherem Wert kommen zuerst. Bei Gleichstand gewinnt das zuletzt aufgelegte Set. |
| `consumes`, `consumes_input` | `true` oder `false` | `true` | Verbraucht die benutzten Steuerelemente. Tiefere Sets sehen sie dann nicht mehr. |
| `blocking` | `true` oder `false` | `false` | Sperrt alle Sets darunter, auch für ungenutzte Tasten. Praktisch für Menüs. |
| `action`, `analog`, `digital` | Zeile | keine | Eine Aktion. Siehe [`action`](#action-analog-und-digital). |

### Laufzeit-, Event- und Savegame-Verhalten

- Im Spiel geschieht nichts. Die Engine legt aus diesen Sets keinen Eingabestapel an.
- In Java wird ein Set ohne Elternset zu einem `InputActionSet`. Ein Set mit Elternset wird zu einem `InputActionLayer`, also einer Schicht über dem obersten Elternset. Schichten schaltest du mit `enableLayer` ein und mit `disableLayer` aus.
- `blocking` wirkt nur bei Sets ohne Elternset.
- Ein Set ohne Aktionen wird beim Übersetzen ausgelassen.
- Der Stapel fragt von oben nach unten. Das erste Set, das eine Aktion kennt, bestimmt sie.
- Die Belegung, die Spieler in den Einstellungen ändern, ist ein anderes System. Beide kennen sich nicht.

### Minimalbeispiel

```vjava
input_set Gameplay:
    priority 10
    action jump = key:32 pad:0
    analog move_x = axis:0

input_set Swimming extends Gameplay:
    priority 20
    action dive = key:67

input_set Menu:
    priority 100
    blocking true
    action confirm = key:257 pad:0

label start:
    "Die Sets sind gelesen, aber noch nicht angeschlossen."
```

So benutzt du sie in Java:

```java
import de.swfdtf.core.InputActionStack;
import de.swfdtf.parser.VJavaInputDslParser;

static boolean springt(String quelltext, InputActionStack.ControlReader geraete) {
    VJavaInputDslParser.CompiledInputConfig config =
            VJavaInputDslParser.compile("steuerung.vjava", quelltext);
    if (config.hasErrors()) {
        throw new IllegalArgumentException(config.diagnostics().toString());
    }
    InputActionStack stapel = new InputActionStack();
    stapel.pushSet(config.sets().get("Gameplay"));
    stapel.enableLayer(config.layers().get("Swimming"));
    return stapel.resolve(geraete).justPressed("jump");
}
```

Behalte den Stapel im echten Spiel über die Bilder hinweg. Nur dann erkennt `justPressed` den Moment des Drückens.

### Typische Fehler und Hinweise

- `priority = 3` ist falsch und meldet `Invalid integer for 'priority': =`. Richtig ist `priority 3`.
- Ein unbekanntes Wort meldet `Unknown input_set property '…'`.
- Ein Elternset, das es nicht gibt, meldet `KGY-INP-104`.

### Siehe auch

- [`combo`](#combo), [Fokus und Eingabe in der Oberfläche](../ui/input-and-focus.md)

## `action`, `analog` und `digital`

**Kategorie:** Eingabe | **Kontext:** in `input_set` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ActionBindingDecl`

### Kurzbeschreibung

Bindet eine Aktion an ein oder mehrere Steuerelemente. Digital heißt gedrückt oder nicht gedrückt. Analog heißt ein stufenloser Wert, etwa von einem Stick.

### Syntax

```text
action <name> [: analog | : digital] [=] <Steuer-ID> [<Steuer-ID> ...]
analog <name> [=] <Steuer-ID> [<Steuer-ID> ...]
digital <name> [=] <Steuer-ID> [<Steuer-ID> ...]
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `<name>` | Name | Pflicht | Name der Aktion, im Set nur einmal |
| `analog`, `digital` | Schlüsselwort | `digital` | Art der Aktion. `action` ohne Zusatz ist digital. |
| `<Steuer-ID>` | siehe [Steuer-IDs](#steuer-ids) | mindestens eine | Bei mehreren reicht eine davon |

### Laufzeit-, Event- und Savegame-Verhalten

Im Spiel geschieht nichts. In Java liefert `InputActionStack.resolve` je Aktion den Wert. Ab einem Betrag von 0,25 gilt sie als aktiv. Eine andere Schwelle gibst du dem Konstruktor von `InputActionStack` mit.

### Minimalbeispiel

```vjava
input_set Fahren:
    action hupe = key:72, pad:2
    digital gas = key:87 axis+:5
    analog lenken = axis:0
    action blick : analog = axis:2

label start:
    "Vier Aktionen in drei Schreibweisen."
```

### Typische Fehler und Hinweise

- `analog` nimmt nur `axis:<n>`. Tasten melden dort `KGY-INP-101`.
- `digital` nimmt kein `axis:<n>`. Nimm `axis+:<n>` oder `axis-:<n>`.
- Tastennamen wie `key:space` gehen nicht. Es muss die Zahl sein.
- In einem [`behavior`](#behavior) hat `action` eine andere Bedeutung.

### Siehe auch

- [`input_set`](#input_set)

## `combo`

**Kategorie:** Eingabe | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `ComboDecl`

### Kurzbeschreibung

Beschreibt eine Folge von Aktionen, die schnell nacheinander kommen soll. Am Ende steht eine neue Aktion.

### Syntax

```text
combo <Name>:
    sequence [=] <aktion>, <aktion> [, <aktion> ...]
    [window_ms [=] <Ganzzahl>]
    [triggers [=] <aktion>]
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `sequence`, `steps` | Liste von Aktionen | Pflicht | Mindestens zwei Aktionen. Weitere Zeilen hängen an die Liste an. |
| `window_ms`, `window` | Ganzzahl über 0 | `250` | Zeitfenster in Millisekunden |
| `triggers`, `result` | Name | Name der Combo | Aktion, die ausgelöst werden soll. Sie gilt damit als bekannt. |

### Laufzeit-, Event- und Savegame-Verhalten

Im Spiel geschieht nichts. Auch die Java-API wertet Combos nicht aus. Du bekommst sie mit `CompiledInputConfig.combos()` als Daten und musst die Folge selbst prüfen.

### Minimalbeispiel

```vjava
input_set Kampf:
    action down = key:83
    action forward = key:68
    action punch = key:74

combo Hadouken:
    sequence = down, forward, punch
    window_ms = 300
    triggers = fireball

label start:
    "Die Combo ist beschrieben."
```

### Typische Fehler und Hinweise

- Jede Aktion der Folge muss es in einem `input_set` oder als Ergebnis einer Combo geben. Sonst kommt `KGY-INP-104`.
- Ein unbekanntes Wort meldet `Unknown combo property`.

### Siehe auch

- [`input_set`](#input_set)

## `trigger_profile`

**Kategorie:** Eingabe | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TriggerProfileDecl`

### Kurzbeschreibung

Beschreibt den Widerstand einer adaptiven Schultertaste, wie sie der DualSense-Controller hat.

### Syntax

```text
trigger_profile <Name>:
    [trigger [=] L2 | R2]
    [mode [=] off | feedback | weapon | vibration | slope_feedback]
    [start_zone [=] <Ganzzahl>]
    [end_zone [=] <Ganzzahl>]
    [force [=] <Ganzzahl>]
    [end_force [=] <Ganzzahl>]
    [amplitude [=] <Ganzzahl>]
    [frequency [=] <Ganzzahl>]
    [action [=] <aktion>]
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `trigger` | `L2` oder `R2` | `R2` | Welche Schultertaste gemeint ist. Groß und klein ist egal. |
| `mode` | siehe unten | `off` | Art des Widerstands |
| `start_zone` | Ganzzahl | `0` | Zone, ab der es wirkt. Der Weg der Taste hat die Zonen 0 bis 9. |
| `end_zone` | Ganzzahl | `8` | Zone, in der es endet |
| `force` | Ganzzahl | `4` | Kraft, bei `slope_feedback` die Kraft am Anfang |
| `end_force` | Ganzzahl | `6` | Kraft am Ende |
| `amplitude` | Ganzzahl | `4` | Stärke der Vibration |
| `frequency` | Ganzzahl | `30` | Vibration in Hertz |
| `action` | Name | keiner | Aktion, zu der das Profil gehört |

Jeder Modus liest nur seine eigenen Werte:

| `mode` | Wirkung | Benutzte Werte und Bereiche |
| :--- | :--- | :--- |
| `off` | kein Widerstand | keine |
| `feedback` | gleicher Widerstand ab einer Zone | `start_zone` 0 bis 9, `force` 0 bis 8 |
| `weapon` | Druckpunkt wie bei einem Abzug | `start_zone` 2 bis 7, `end_zone` von `start_zone` + 1 bis 8, `force` 0 bis 8 |
| `vibration` | Vibration ab einer Zone | `start_zone` 0 bis 9, `amplitude` 0 bis 8, `frequency` 0 bis 255 |
| `slope_feedback` | Widerstand steigt oder fällt | `start_zone` 0 bis 8, `end_zone` von `start_zone` + 1 bis 9, `force` 1 bis 8, `end_force` 1 bis 8 |

Der Wert 0 bei `force`, `amplitude` oder `frequency` schaltet den Effekt aus.

### Laufzeit-, Event- und Savegame-Verhalten

Im Spiel geschieht nichts. Kein Controller bekommt das Profil. In Java liefert `CompiledInputConfig.triggerProfiles()` fertige `AdaptiveTriggerProfile`-Objekte. Das Senden an das Gerät ist deine Aufgabe.

### Minimalbeispiel

```vjava
input_set Bogen:
    action spannen = axis+:5

trigger_profile BowTension:
    trigger = R2
    mode = slope_feedback
    start_zone = 1
    end_zone = 8
    force = 2
    end_force = 7
    action = spannen

label start:
    "Das Profil ist beschrieben."
```

### Typische Fehler und Hinweise

- Bei `weapon` ist die Vorgabe `start_zone` 0 zu klein. Setze sie selbst auf 2 bis 7, sonst kommt `KGY-INP-101`.
- Eine unbekannte `action` meldet `KGY-INP-104`.

### Siehe auch

- [`input_set`](#input_set)

## `body`

**Kategorie:** Physik | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CoreDeclaration`, `BodyDecl`, `Annotation`

### Kurzbeschreibung

Beschreibt einen Physikkörper für die 3D-Physik der Engine. Die Eigenschaften stehen als Annotationen darüber. Eine Annotation ist eine Zeile, die mit `@` beginnt.

### Syntax

```text
[@Rigidbody(name=wert, name=wert)]
@BoxCollider(size=[x, y, z]) | @SphereCollider(radius=r) | @CapsuleCollider(radius=r, height=h)
[@Trigger]
body <Name>
```

### Argumente

| Annotation | Anzahl | Bedeutung |
| :--- | :--- | :--- |
| [`@Rigidbody`](#rigidbody) | höchstens eine | Masse und Bewegung |
| [`@BoxCollider`, `@SphereCollider`, `@CapsuleCollider`](#boxcollider-spherecollider-und-capsulecollider) | genau einer von dreien | Form |
| [`@Trigger`](#trigger) | höchstens eine | Meldet Berührung, stößt aber nicht |

Die Annotationen stehen direkt über `body`, jede in einer eigenen Zeile. Die Reihenfolge ist frei. Werte sind Zahlen, `true`, `false`, Texte in `"` oder Zahlenlisten in `[ ]`.

### Laufzeit-, Event- und Savegame-Verhalten

- Im Spiel entsteht kein Körper. Auch `scene3d` und `explore3d` lesen `body` nicht.
- In Java macht `PhysicsBodyCompiler` daraus einen `PhysicsBodyBuilder` je Name. Mit `spawn` setzt du den Körper beliebig oft in eine `PhysicsWorld`.

### Minimalbeispiel

```vjava
@Rigidbody(mass=20, friction=0.8)
@BoxCollider(size=[1, 1, 1])
body Crate

@BoxCollider(size=[20, 1, 20])
body Boden

label start:
    "Kiste und Boden sind beschrieben."
```

So fällt die Kiste in Java:

```java
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import de.swfdtf.physics.PhysicsBodyBuilder;
import de.swfdtf.physics.PhysicsBodyCompiler;
import de.swfdtf.physics.PhysicsWorld;
import de.swfdtf.physics.RigidBody;
import java.util.Map;

static double hoeheNachEinerSekunde(String quelltext) {
    Map<String, PhysicsBodyBuilder> koerper =
            PhysicsBodyCompiler.compileSource("koerper.vjava", quelltext);
    PhysicsWorld welt = new PhysicsWorld();
    koerper.get("Boden").spawn(welt, new Vec3(0, 0, 0), Quat.IDENTITY);
    RigidBody kiste = koerper.get("Crate").spawn(welt, new Vec3(0, 5, 0), Quat.IDENTITY);
    for (int i = 0; i < 60; i++) {
        welt.step(1.0 / 60.0);
    }
    return kiste.position().y();
}
```

### Typische Fehler und Hinweise

- Ohne Form meldet der Parser, dass der Körper einen Collider benötigt. Zwei Formen sind auch ein Fehler.
- Dieselbe Annotation darf nur einmal vorkommen.
- Ein falsch geschriebenes Argument meldet `Unbekanntes Argument '…' für @…`.

### Siehe auch

- [Bewegung und Physik](bewegung-und-physik.md), [Pakete der Java-API](../api/pakete/index.md)

## `@Rigidbody`

**Kategorie:** Physik | **Kontext:** Annotation vor `body` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Annotation`

### Kurzbeschreibung

Macht den Körper beweglich. Ohne `@Rigidbody` hat er die Masse 0 und steht fest.

### Syntax

```text
@Rigidbody[(mass=…, friction=…, restitution=…, linearDamping=…, angularDamping=…, gravityScale=…, ccd=…)]
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `mass` | Zahl über 0 | `1.0` | Masse in Kilogramm |
| `friction` | Zahl ab 0 | `0.6` | Reibung |
| `restitution` | Zahl ab 0 | `0` | Wie stark der Körper abprallt |
| `linearDamping` | Zahl ab 0 | `0` | Bremst die Bewegung |
| `angularDamping` | Zahl ab 0 | `0` | Bremst die Drehung |
| `gravityScale` | Zahl | `1.0` | Faktor für die Schwerkraft. 0 schwebt, negative Werte steigen. |
| `ccd` | `true` oder `false` | `false` | Prüft den ganzen Weg zwischen zwei Schritten. So fliegen schnelle Körper nicht durch dünne Wände. |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`body`](#body).

### Minimalbeispiel

```vjava
@Rigidbody(mass=0.5, restitution=0.7, linearDamping=0.1, angularDamping=0.1, gravityScale=1.0, ccd=true)
@SphereCollider(radius=0.2)
body Ball

label start:
    "Ein schneller Ball."
```

### Typische Fehler und Hinweise

- `mass=0` ist ein Fehler. Lass `@Rigidbody` weg, wenn der Körper fest stehen soll. Reibung und Abprall kannst du dann nicht angeben.

### Siehe auch

- [`body`](#body)

## `@BoxCollider`, `@SphereCollider` und `@CapsuleCollider`

**Kategorie:** Physik | **Kontext:** Annotation vor `body` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Annotation`

### Kurzbeschreibung

Legen die Form des Körpers fest: Quader, Kugel oder Kapsel. Eine Kapsel ist ein Zylinder mit runden Enden und passt gut zu Figuren.

### Syntax

```text
@BoxCollider(size=[x, y, z])
@SphereCollider(radius=r)
@CapsuleCollider(radius=r, height=h)
```

### Argumente

| Annotation | Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- | :--- |
| `@BoxCollider` | `size` | Liste aus drei Zahlen über 0 | Pflicht | Volle Kantenlängen in X, Y und Z |
| `@SphereCollider` | `radius` | Zahl über 0 | Pflicht | Radius |
| `@CapsuleCollider` | `radius` | Zahl über 0 | Pflicht | Radius der runden Enden |
| `@CapsuleCollider` | `height` | Zahl, mindestens zweimal `radius` | Pflicht | Gesamte Höhe entlang der Y-Achse, mit den runden Enden |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`body`](#body).

### Minimalbeispiel

```vjava
@Rigidbody(mass=70)
@CapsuleCollider(radius=0.3, height=1.8)
body Figur

label start:
    "Eine Kapsel für eine Figur."
```

### Typische Fehler und Hinweise

- `size` meint ganze Kanten, nicht halbe.
- Eine Kapsel mit `height` kleiner als zweimal `radius` ist ein Fehler.

### Siehe auch

- [`body`](#body)

## `@Trigger`

**Kategorie:** Physik | **Kontext:** Annotation vor `body` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Annotation`

### Kurzbeschreibung

Macht den Körper zu einer unsichtbaren Zone. Andere Körper gehen hindurch, die Berührung wird aber erkannt.

### Syntax

```text
@Trigger
```

### Argumente

Keine Argumente.

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`body`](#body). Es gibt keine Meldung an das Skript. Für begehbare 3D-Räume nimm [`zone3d`](buehne-3d.md#zone3d).

### Minimalbeispiel

```vjava
@BoxCollider(size=[2, 3, 2])
@Trigger
body Ausgang

label start:
    "Eine Zone am Ausgang."
```

### Typische Fehler und Hinweise

- Auch eine Zone braucht eine Form.

### Siehe auch

- [`body`](#body)

## `tilemap`

**Kategorie:** Kachelkarte | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CoreDeclaration`, `TilemapDecl`, `Layer`, `AutoTile`

### Kurzbeschreibung

Beschreibt den Aufbau einer Karte aus Kacheln: Größe, Ebenen und Regeln für automatische Übergänge. Welche Kachel wo liegt, steht nicht in der Deklaration.

### Syntax

```text
@tilemap(width=<n>, height=<n>, tileSize=<n> [, atlas="<Pfad>"])
@layer(name="<ebene>" [, atlas="<Pfad>"] [, parallax=<Zahl>] [, after="<ebene>,<ebene>"])
[@autotile(layer="<ebene>", rule="<regel>" [, atlas="<Pfad>"])]
tilemap <Name>
```

### Argumente

| Annotation | Anzahl |
| :--- | :--- |
| [`@tilemap`](#tilemap-1) | genau eine |
| [`@layer`](#layer) | mindestens eine |
| [`@autotile`](#autotile) | beliebig viele |

Werte sind nur Zahlen oder Texte in `"`. Die Namen der Annotationen schreibst du klein.

### Laufzeit-, Event- und Savegame-Verhalten

- Im Spiel wird nichts gezeichnet und nichts gegen Wände geprüft.
- In Java liest `VJavaTilemapDslParser.parse` die Deklaration. `drawOrder` sortiert die Ebenen nach `after`. Zeichnen und Laden der Kacheln übernimmt dein Code.
- Der Linter meldet `WLD-104`, wenn eine Ebene keinen Atlas hat, die Bilddatei fehlt oder Ebenen im Kreis voneinander abhängen. Er meldet `WLD-105`, wenn `after` oder `@autotile` eine unbekannte Ebene nennt. Den Atlas sucht er im Projekt und in `assets/`.

### Minimalbeispiel

<!-- verify: skip Atlas-Bild muss im Projekt liegen -->
```vjava
@tilemap(width=32, height=18, tileSize=16, atlas="assets/images/kacheln.png")
@layer(name="ground")
@layer(name="decor", after="ground")
@autotile(layer="ground", rule="blob47")
tilemap Overworld

label start:
    "Die Karte ist beschrieben, aber nicht zu sehen."
```

So liest du die Reihenfolge der Ebenen in Java:

```java
import de.swfdtf.parser.VJavaTilemapAst;
import de.swfdtf.parser.VJavaTilemapDslParser;
import java.util.List;

static List<String> ebenen(String quelltext) {
    VJavaTilemapAst.TilemapDecl karte =
            VJavaTilemapDslParser.parse("karte.vjava", quelltext).get(0);
    return VJavaTilemapDslParser.drawOrder(karte);
}
```

### Typische Fehler und Hinweise

- Die Annotationen müssen direkt vor `tilemap` stehen.
- Für eine Karte, die heute im Spiel zu sehen ist, nimm ein fertiges Hintergrundbild mit [`scene`](buehne-2d.md#scene).

### Siehe auch

- [Vorlagen](../templates.md), [Pakete der Java-API](../api/pakete/index.md)

## `@tilemap`

**Kategorie:** Kachelkarte | **Kontext:** Annotation vor `tilemap` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `TilemapDecl`

### Kurzbeschreibung

Legt Größe und Standard-Atlas der Karte fest. Ein Atlas ist ein Bild mit allen Kacheln.

### Syntax

```text
@tilemap(width=<n>, height=<n>, tileSize=<n> [, atlas="<Pfad>"])
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `width` | Ganzzahl von 1 bis 1048576 | Pflicht | Breite in Kacheln |
| `height` | Ganzzahl von 1 bis 1048576 | Pflicht | Höhe in Kacheln |
| `tileSize` | Ganzzahl von 1 bis 1048576 | Pflicht | Kantenlänge einer Kachel in Pixeln |
| `atlas` | Text | keiner | Bild für alle Ebenen ohne eigenen Atlas. Ohne diesen Wert braucht jede Ebene einen eigenen. |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`tilemap`](#tilemap).

### Minimalbeispiel

<!-- verify: skip Atlas-Bild muss im Projekt liegen -->
```vjava
@tilemap(width=10, height=10, tileSize=32, atlas="assets/images/kacheln.png")
@layer(name="boden")
tilemap Zimmer

label start:
    "Zehn mal zehn Kacheln."
```

### Typische Fehler und Hinweise

- Das `S` in `tileSize` ist groß.

### Siehe auch

- [`tilemap`](#tilemap)

## `@layer`

**Kategorie:** Kachelkarte | **Kontext:** Annotation vor `tilemap` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `Layer`

### Kurzbeschreibung

Fügt der Karte eine Ebene hinzu, zum Beispiel Boden oder Dächer.

### Syntax

```text
@layer(name="<ebene>" [, atlas="<Pfad>"] [, parallax=<Zahl>] [, after="<ebene>,<ebene>"])
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `name` | Text, als Bezeichner gültig | Pflicht | Name der Ebene, in der Karte nur einmal |
| `atlas` | Text | Atlas aus `@tilemap` | Eigenes Bild für diese Ebene |
| `parallax` | Zahl ab 0 | `1.0` | Tempo beim Scrollen im Verhältnis zur Kamera |
| `after` | Text, Namen mit Komma getrennt | leer | Ebenen, die vorher gezeichnet werden sollen |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`tilemap`](#tilemap). `parallax` ist nur ein gespeicherter Wert. Kein Teil der Engine benutzt ihn.

### Minimalbeispiel

<!-- verify: skip Atlas-Bild muss im Projekt liegen -->
```vjava
@tilemap(width=40, height=20, tileSize=16, atlas="assets/images/kacheln.png")
@layer(name="himmel", parallax=0.3)
@layer(name="boden", after="himmel")
@layer(name="dach", after="himmel,boden")
tilemap Dorf

label start:
    "Drei Ebenen."
```

### Typische Fehler und Hinweise

- Mehrere Namen in `after` stehen in einem Text: `after="himmel,boden"`.

### Siehe auch

- [`tilemap`](#tilemap)

## `@autotile`

**Kategorie:** Kachelkarte | **Kontext:** Annotation vor `tilemap` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `AutoTile`

### Kurzbeschreibung

Nennt die Regel, nach der Ränder und Ecken einer Ebene passend zu den Nachbarn gewählt werden sollen.

### Syntax

```text
@autotile(layer="<ebene>", rule="blob47" | "wang-edge" | "wang-corner" [, atlas="<Pfad>"])
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `layer` | Text | Pflicht | Ebene, für die die Regel gilt |
| `rule` | siehe unten | Pflicht | Art der Regel |
| `atlas` | Text | keiner | Bild mit den Übergangskacheln |

| `rule` | Bedeutung |
| :--- | :--- |
| `blob47` | Satz aus 47 Kacheln, schaut auf alle acht Nachbarn |
| `wang-edge` | Wang-Kacheln, die an den Kanten zusammenpassen |
| `wang-corner` | Wang-Kacheln, die an den Ecken zusammenpassen |

### Laufzeit-, Event- und Savegame-Verhalten

Wie bei [`tilemap`](#tilemap). Die Regel wird nicht von selbst angewandt. Für Java gibt es dafür die Klassen `BlobAutoTiler` und `WangTileSolver` im Paket `de.swfdtf.world`.

### Minimalbeispiel

<!-- verify: skip Atlas-Bild muss im Projekt liegen -->
```vjava
@tilemap(width=16, height=16, tileSize=16, atlas="assets/images/kacheln.png")
@layer(name="wasser")
@layer(name="weg", after="wasser")
@autotile(layer="wasser", rule="blob47")
@autotile(layer="weg", rule="wang-edge")
tilemap See

label start:
    "Zwei Regeln für zwei Ebenen."
```

### Typische Fehler und Hinweise

- Eine unbekannte Ebene meldet `WLD-105`.

### Siehe auch

- [`tilemap`](#tilemap)

## `goap_action`

**Kategorie:** Verhalten | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CoreDeclaration`

### Kurzbeschreibung

Beschreibt eine Aktion für den Planer (GOAP). Der Planer sucht aus solchen Aktionen die günstigste Folge, die ein Ziel erreicht.

### Syntax

```text
goap_action <Name>[(cost: <zahl>)] {
    require [not] <fakt>
    check <prüfung>
    cost <kostenfunktion>
    effect [not] <fakt>
}
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `<Name>` | Name | Pflicht | Name der Aktion |
| `cost:` | ganze Zahl ab 1 | `1` | Grundkosten und zugleich Untergrenze der Kostenfunktion |
| `<fakt>` | Name | | Wahr oder falsch; `not` kehrt um |
| `<prüfung>`, `<kostenfunktion>` | Name | | Java-Funktion, die du `GoapDslCompiler` mitgibst |

### Laufzeit-, Event- und Savegame-Verhalten

- Im Spiel plant von selbst nichts. Das Skript wird gelesen, der Block aber nur als Text aufbewahrt.
- In Java übersetzt `GoapDslCompiler` die Blöcke zu `GoapAction`s, `GoapPlanner` plant damit. `check` wird schon während der Suche ausgewertet.
- Nichts davon liegt im Spielstand.

### Minimalbeispiel

```vjava
goap_action Shoot(cost: 2) {
    require armed
    require not targetDead
    check hasLineOfSight
    effect targetDead
}

label start:
    "Die Aktion ist beschrieben, aber noch nicht benutzt."
```

### Typische Fehler und Hinweise

- Eine unbekannte Prüfung oder Anweisung meldet `KAG-AI-002` mit Datei und Zeile.

### Siehe auch

- [`behavior`](#behavior)

## `behavior`

**Kategorie:** Verhalten | **Kontext:** oberste Ebene | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CoreDeclaration`

### Kurzbeschreibung

Beschreibt einen Verhaltensbaum. Er entscheidet Schritt für Schritt, was eine Figur tut. Jeder Knoten meldet Erfolg (`SUCCESS`), Fehlschlag (`FAILURE`) oder „läuft noch“ (`RUNNING`).

### Syntax

```text
behavior <Name>[(<parameter>: <wert>, ...)] {
    <genau ein Wurzelknoten>
}
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `<Name>` | Name | Pflicht | Name des Baums |
| `<parameter>` | fester Wert | Pflicht je Parameter | Einstellung mit Vorgabewert. Im Baum liest du sie mit `$parameter`. |

Regeln im Block:

- Kinder stehen in `{ }`. Zwischen Knoten darf ein `;` stehen. `#` beginnt einen Kommentar.
- Argumente stehen in `( )`, als `name: wert` oder nur als Wert.
- Werte sind Texte in `"`, `true`, `false`, ganze Zahlen, Kommazahlen, Zeiten wie `2s` oder `500ms`, einfache Wörter und `$parameter`.
- Der Baum darf höchstens 64 Ebenen tief sein.

Alle Knotenarten:

| Art | Knoten | Kinder |
| :--- | :--- | :--- |
| [Verzweigung](#sequence-selector-reactive_sequence-reactive_selector-und-parallel) | `sequence`, `selector`, `reactive_sequence`, `reactive_selector`, `parallel` | mindestens eins |
| [Dekorator](#inverter-force_success-repeater-cooldown-timeout-und-blackboard) | `inverter`, `force_success`, `repeater`, `cooldown`, `timeout`, `blackboard` | genau eins |
| [Blatt](#condition-action-und-subtree) | `condition`, `action`, `subtree`, `slot` | keine |

### Laufzeit-, Event- und Savegame-Verhalten

- Im Spiel läuft der Baum nicht. Das Skript wird gelesen, der Block aber nur als Text aufbewahrt.
- In Java übersetzt `BehaviorDslCompiler` den Text. `BehaviorTreeRuntime` führt den Baum für beliebig viele Figuren aus. Deine Klasse `BtLeafHandler` erledigt die Blätter.
- Ein Aufruf von `tick` ist ein Schritt. Laufende Knoten machen beim nächsten Schritt weiter.
- Der Zustand des Baums wird nicht gespeichert. `reset` setzt eine Figur auf Anfang.

### Minimalbeispiel

```vjava
behavior Guard(speed: 1.5) {
    selector {
        sequence {
            condition canSee(range: 8)
            action attack(damage: 5)
        }
        action patrol(speed: $speed)
    }
}

label start:
    "Die Wache ist beschrieben, aber noch nicht wach."
```

So läuft ein Schritt in Java. Die Wache sieht hier nie jemanden und geht deshalb auf Streife:

```java
import de.swfdtf.ai.BehaviorDslCompiler;
import de.swfdtf.ai.BehaviorTreeRuntime;
import de.swfdtf.ai.BlackboardRegistry;
import de.swfdtf.ai.BtCompiledTree;
import de.swfdtf.ai.BtStatus;
import java.util.List;

static BtStatus einSchritt(String behaviorText) {
    BtCompiledTree baum = new BehaviorDslCompiler(new BlackboardRegistry())
            .compile(List.of(new BehaviorDslCompiler.Source(behaviorText, "wache.vjava", 1)))
            .get("Guard");
    BehaviorTreeRuntime laufzeit = new BehaviorTreeRuntime(baum.program(), 1, (figur, blatt, istAktion) -> {
        BtCompiledTree.Leaf b = baum.leaves().get(blatt);
        System.out.println(b.name() + " " + b.parameters());
        return istAktion ? BtStatus.RUNNING : BtStatus.FAILURE;
    });
    return laufzeit.tick(0, System.nanoTime());
}
```

`behaviorText` ist nur der Block `behavior … { … }`, ohne den Rest des Skripts.

### Typische Fehler und Hinweise

- Fehler im Block meldet weder das Spiel noch der Linter. Nur eine fehlende `}` fällt auf, mit `Unclosed 'behavior' block`. Alles andere meldet erst `BehaviorDslCompiler`.
- `KAG-AI-001` heißt: falsche Zahl von Kindern oder Wurzelknoten.
- `KAG-AI-002` steht für alle anderen Fehler, zum Beispiel unbekannte Knoten, Parameter oder Schlüssel.

### Siehe auch

- [Pakete der Java-API](../api/pakete/index.md), [Diagnosen und Lints](../diagnostics-and-lints.md)

## `sequence`, `selector`, `reactive_sequence`, `reactive_selector` und `parallel`

**Kategorie:** Verhalten | **Kontext:** in `behavior` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CoreDeclaration`

### Kurzbeschreibung

Diese Knoten haben mehrere Kinder und bestimmen, welche davon laufen.

### Syntax

```text
sequence { <Knoten> <Knoten> }
selector { <Knoten> <Knoten> }
reactive_sequence { <Knoten> <Knoten> }
reactive_selector { <Knoten> <Knoten> }
parallel(require_one | require_all) { <Knoten> <Knoten> }
```

### Argumente

Nur `parallel` hat ein Argument.

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `policy` | `require_one` oder `require_all` | Pflicht | Wann `parallel` fertig ist. Der Name darf fehlen. |

### Laufzeit-, Event- und Savegame-Verhalten

| Knoten | Verhalten |
| :--- | :--- |
| `sequence` | Führt die Kinder nacheinander aus. Der erste Fehlschlag beendet sie mit Fehlschlag. Ein laufendes Kind macht beim nächsten Schritt dort weiter. |
| `selector` | Probiert die Kinder nacheinander. Der erste Erfolg beendet ihn mit Erfolg. Ein laufendes Kind macht dort weiter. Ein früheres `blackboard` mit `lower_priority` oder `both` kann es unterbrechen. |
| `reactive_sequence` | Wie `sequence`, beginnt aber bei jedem Schritt vorn. So werden Bedingungen immer neu geprüft. |
| `reactive_selector` | Wie `selector`, beginnt aber bei jedem Schritt vorn. Wird ein früheres Kind möglich, bricht das spätere ab. |
| `parallel(require_one)` | Führt alle Kinder in jedem Schritt aus. Erfolg beim ersten Erfolg, Fehlschlag erst, wenn alle scheitern. |
| `parallel(require_all)` | Führt alle Kinder in jedem Schritt aus. Erfolg, wenn alle Erfolg haben, Fehlschlag beim ersten Fehlschlag. |

### Minimalbeispiel

```vjava
behavior Hund {
    reactive_selector {
        reactive_sequence {
            condition hoertPfiff()
            action laufeZumSpieler()
        }
        parallel(require_all) {
            action schnueffeln()
            action wedeln()
        }
    }
}

label start:
    "Ein Hund mit zwei Ideen."
```

### Typische Fehler und Hinweise

- Ein Knoten ohne Kinder meldet `KAG-AI-001`.
- Nimm die Formen mit `reactive_`, wenn eine Gefahr eine laufende Aktion sofort abbrechen soll.

### Siehe auch

- [`behavior`](#behavior)

## `inverter`, `force_success`, `repeater`, `cooldown`, `timeout` und `blackboard`

**Kategorie:** Verhalten | **Kontext:** in `behavior` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CoreDeclaration`

### Kurzbeschreibung

Dekoratoren haben genau ein Kind. Sie ändern sein Ergebnis oder bestimmen, wann es laufen darf.

### Syntax

```text
inverter { <Knoten> }
force_success { <Knoten> }
repeater(<n>) { <Knoten> }
cooldown(<Zeit>) { <Knoten> }
timeout(<Zeit>) { <Knoten> }
blackboard(key: <Schlüssel>, equals: <wert> [, abort: none | self | lower_priority | both]) { <Knoten> }
```

### Argumente

| Knoten | Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- | :--- |
| `inverter` | keine | | | |
| `force_success` | keine | | | |
| `repeater` | `times` | Ganzzahl ab 0 | Pflicht | Zahl der Durchläufe. `0` wiederholt endlos. |
| `cooldown` | `duration` | Zeit über 0 | Pflicht | Wartezeit nach dem Ende des Kinds. Eine Zahl ohne Einheit zählt in Sekunden. |
| `timeout` | `duration` | Zeit über 0 | Pflicht | Längste Laufzeit des Kinds |
| `blackboard` | `key` | Name | Pflicht | Schlüssel aus der `BlackboardRegistry` |
| `blackboard` | `equals` | fester Wert | Pflicht | Wert, den der Schlüssel haben muss. Der Typ muss passen. |
| `blackboard` | `abort` | siehe unten | `none` | Was bei einer Änderung abbricht |

Ein Blackboard ist ein gemeinsamer Merkzettel für Figuren. Schlüssel legst du in Java mit `BlackboardRegistry.define` an.

| `abort` | Wirkung |
| :--- | :--- |
| `none` | Eine Änderung bricht nichts ab |
| `self` | Bricht das eigene Kind ab, wenn der Wert nicht mehr passt |
| `lower_priority` | Bricht spätere Geschwister in einem `selector` ab, wenn der Wert passend wird |
| `both` | Beides |

### Laufzeit-, Event- und Savegame-Verhalten

| Knoten | Verhalten |
| :--- | :--- |
| `inverter` | Tauscht Erfolg und Fehlschlag |
| `force_success` | Macht aus einem Fehlschlag einen Erfolg |
| `repeater` | Startet das Kind nach jedem Erfolg neu, höchstens einmal je Schritt. Ein Fehlschlag beendet ihn mit Fehlschlag. |
| `cooldown` | Meldet während der Wartezeit Fehlschlag, ohne das Kind zu starten |
| `timeout` | Bricht das Kind nach der Zeit ab und meldet Fehlschlag |
| `blackboard` | Lässt das Kind nur laufen, wenn der Wert passt. Sonst Fehlschlag. |

Zeiten zählen nach der Uhr, die du mit `tick(figur, nanos)` oder `setTime(nanos)` vorgibst. Vor dem ersten Schritt eines Baums mit `blackboard` verbindest du die Merkzettel mit `bindBlackboards`.

### Minimalbeispiel

```vjava
behavior Turm {
    selector {
        blackboard(key: alarm, equals: true, abort: lower_priority) {
            cooldown(2s) { timeout(500ms) { action schiessen() } }
        }
        inverter { condition istMuede() }
        force_success { repeater(3) { action drehen(grad: 30) } }
    }
}

label start:
    "Ein Turm mit allen Dekoratoren."
```

### Typische Fehler und Hinweise

- Zwei Kinder in einem Dekorator melden `KAG-AI-001`. Fasse sie mit `sequence` zusammen.
- Ein unbekannter `key` oder ein falscher Typ bei `equals` meldet `KAG-AI-002`.

### Siehe auch

- [`behavior`](#behavior)

## `condition`, `action` und `subtree`

**Kategorie:** Verhalten | **Kontext:** in `behavior` | **Visual-Graph-Support:** Nein | **AST-Knoten:** `CoreDeclaration`

### Kurzbeschreibung

Blätter haben keine Kinder. `condition` fragt etwas ab, `action` tut etwas, `subtree` setzt einen anderen Baum ein.

### Syntax

```text
condition <name>[(<parameter>: <wert>, ...)]
action <name>[(<parameter>: <wert>, ...)]
subtree <Baum>[(<parameter>: <wert>, ...)]
```

### Argumente

| Name | Typ | Vorgabe | Bedeutung |
| :--- | :--- | :--- | :--- |
| `<name>` | Name | Pflicht | Freier Name, den dein `BtLeafHandler` kennt |
| `<Baum>` | Name | Pflicht | Name eines anderen `behavior` |
| `<parameter>` | fester Wert oder `$parameter` | keiner | Nur mit Namen erlaubt. Bei `subtree` muss der Zielbaum den Parameter kennen. |

### Laufzeit-, Event- und Savegame-Verhalten

- `condition`: Alles außer Erfolg zählt als Fehlschlag. Eine Bedingung kann also nicht „läuft noch“ melden.
- `action`: Darf „läuft noch“ melden. Wird sie abgebrochen, ruft die Laufzeit `BtLeafHandler.abort` auf.
- `subtree`: Wird beim Übersetzen eingesetzt. Fehlende Parameter nehmen die Vorgabe des Zielbaums.
- `slot <Name>`: Platz für einen Teilbaum, den dein Java-Code mit `BehaviorTreeRuntime.inject` zur Laufzeit belegt (etwa eine Waffe). Ohne Belegung meldet er `FAILURE`. Der Wechsel gilt ab dem nächsten Schritt.

### Minimalbeispiel

```vjava
behavior Haendler {
    selector {
        sequence {
            condition kundeNah(abstand: 2)
            action gruessen(text: "Willkommen!")
        }
        subtree Warten(pause: 4)
    }
}

behavior Warten(pause: 1) {
    action stehen(sekunden: $pause)
}

label start:
    "Ein Händler, der wartet."
```

### Typische Fehler und Hinweise

- Ein Baum darf sich nicht selbst als `subtree` einsetzen, auch nicht über Umwege.
- Übersetze Baum und Unterbaum im selben Aufruf von `compile`. Sonst ist der Unterbaum unbekannt.
- `action laufen(3)` ist falsch. Schreibe `action laufen(tempo: 3)`.
- In einem [`input_set`](#input_set) hat `action` eine andere Bedeutung.

### Siehe auch

- [`behavior`](#behavior)
