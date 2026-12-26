# Tutorial 2: Erste Hybrid-Szene

In diesem Tutorial baust du eine kleine, vollständige Szene, in der vJava und Java zusammenarbeiten. Du schreibst Dialog, eine Anzeige, einen Java-Block und eine eigene Java-Klasse und änderst alles bei laufendem Spiel im Studio.

## Zielbild

Lena bewacht eine Bibliothek. Oben links zeigt ein Balken ihr Vertrauen. Deine Antwort verändert es, Java rechnet daraus ihre Stimmung aus, und danach stellt Lena ein Rätsel. Eine Java-Klasse prüft die Lösung und zählt die Versuche.

```mermaid
flowchart LR
    A["Dialog und Auswahl"] --> B["Variable vertrauen"]
    B --> C["HUD-Balken"]
    B --> D["Java-Block: Stimmung"]
    D --> E["Rätsel mit Klasse Raetsel"]
    E --> F["Bibliothek"]
```

## Voraussetzungen

- Du hast [Tutorial 1](01-getting-started.md) abgeschlossen und arbeitest im selben Ordner `mein-spiel`.
- Du kennst einfache Java-Klassen und Methoden.

## Schritt 1: Zweites Projekt anlegen

```bash
./gradlew createProject -Pdir=bibliothek -Ptemplate=STARTER
```

Die Vorlage `STARTER` bringt die Bilder der Figur Lena und zwei Hintergründe mit. Lösche den Ordner `bibliothek/tl`. Er enthält Übersetzungen für den Beispieltext der Vorlage, den du gleich ersetzt.

## Schritt 2: Dialog und Figur

Ersetze den Inhalt von `bibliothek/main.vjava`:

<!-- verify: skip braucht Dateien des Projekts -->
```vjava
define lena = Character("Lena", color="#58a6ff")

default vertrauen = 20
default stimmung = "vorsichtig"

image bg_akademie_nacht = "assets/images/bg/bg_akademie_nacht.png"
image bg_bibliothek = "assets/images/bg/bg_bibliothek.png"

layeredimage lena:
    always:
        "assets/images/char/lena_base.png"
    group outfit:
        attribute uniform default:
            "assets/images/char/lena_uniform.png"
    group face:
        attribute neutral default:
            "assets/images/char/lena_face_neutral.png"
        attribute happy:
            "assets/images/char/lena_face_happy.png"
    group mouth:
        attribute closed default:
            "assets/images/char/lena_mouth_closed.png"
        attribute half:
            "assets/images/char/lena_mouth_half.png"
        attribute open:
            "assets/images/char/lena_mouth_open.png"

label start:
    scene bg_akademie_nacht with fade(0.5)
    show lena neutral at center
    lena "Die Bibliothek öffnet nur für Leute, denen ich traue."
    menu:
        "Ich habe dir das Buch mitgebracht.":
            $ vertrauen += 40
            show lena happy at center
            lena "Das hast du dir gemerkt?"
        "Mach einfach auf.":
            $ vertrauen -= 10
            lena "So nicht."
    lena "Ich bin jetzt [stimmung]."
    return
```

`layeredimage` setzt Lena aus Ebenen zusammen: Grundkörper, Kleidung, Gesicht und Mund. `show lena happy` tauscht nur das Gesicht aus. Die Hintergründe der Vorlage sind klein und stehen deshalb links oben.

## Schritt 3: Studio starten

```bash
./gradlew runStudio -Pdir=bibliothek
```

Klicke im Werkzeugfenster auf **Workspace öffnen**. Klicke dann in der Vorschau auf **Starten** und spiele die Szene einmal durch. Lass das Studio für alle nächsten Schritte offen.

## Schritt 4: Anzeige mit Datenbindung

Eine Anzeige, die während des Spiels sichtbar bleibt, heißt HUD (Head-up-Display). Ersetze den Inhalt von `bibliothek/ui/screens.vjava`:

<!-- verify: skip Ausschnitt ohne Label start -->
```vjava
screen status():
    zorder 50
    frame:
        xalign 0.02
        yalign 0.02
        background "#161822d9"
        padding 14
        vbox:
            spacing 6
            text "bind(\"Vertrauen: \" + $vertrauen)" size 20 color "#f0f6fc"
            bar value "bind($vertrauen)" range 100
            text "bind(\"Lena ist \" + $stimmung)" size 16 color "#58a6ff"
```

`bind(...)` verbindet Text und Balken mit einer Variablen. Ändert sich `$vertrauen`, ändert sich die Anzeige von selbst.

Damit der Screen beim Spielen erscheint, füge ganz oben in `main.vjava` ein:

<!-- verify: skip Ausschnitt ohne Label start -->
```vjava
config:
    overlay_screen = "status"
```

Speichere beide Dateien und drücke im Vorschaufenster `Shift+R`. Der Balken steht jetzt oben links. Wähle „Ich habe dir das Buch mitgebracht.“, und er steigt von 20 auf 60.

## Schritt 5: Java-Block

Lenas Stimmung soll vom Vertrauen abhängen. Das rechnet ein Java-Block aus. Ergänze am Ende von `main.vjava` ein neues Label:

<!-- verify: skip Ausschnitt ohne Label start -->
```vjava
label werte_aus:
    @->{
        int wert = state.getInt("vertrauen", 0);
        int begrenzt = Math.max(0, Math.min(100, wert));
        state.set("vertrauen", begrenzt);
        state.set("stimmung", begrenzt >= 50 ? "freundlich" : "misstrauisch");
        engine.logInfo("Vertrauen: " + begrenzt);
    }<<
    return
```

Zwischen `@->{` und `}<<` steht normales Java. `state` liest und schreibt die Spielvariablen, `engine` ist der Zugang zur Engine.

Rufe das Label im Label `start` direkt vor Lenas letzter Zeile auf:

<!-- verify: skip Ausschnitt aus dem Label start -->
```vjava
    call werte_aus
    lena "Ich bin jetzt [stimmung]."
    return
```

`call` springt hin und kommt mit `return` zurück. Speichere, drücke `Shift+R` und beginne ein neues Spiel. Nach der freundlichen Antwort sagt Lena: „Ich bin jetzt freundlich.“ In der Konsole unten im Studio steht „Vertrauen: 60“.

## Schritt 6: Eigene Java-Klasse

Lege `bibliothek/Raetsel.java` an:

```java
import de.swfdtf.game.*;

public class Raetsel {
    @Save int versuche;

    @VJava public boolean pruefe(String antwort) {
        versuche++;
        return antwort.trim().equalsIgnoreCase("echo");
    }

    @VJava public int versuche() {
        return versuche;
    }
}
```

- `@VJava` gibt eine Methode für das Skript frei.
- `@Save` speichert das Feld im Spielstand mit.

Melde die Klasse in der ersten Zeile von `main.vjava` an:

<!-- verify: skip braucht Raetsel.java -->
```vjava
@Java import {Raetsel}
```

## Schritt 7: Rätsel einbauen

Ergänze bei den Variablen `default antwort = ""` und ersetze im Label `start` das letzte `return` durch `jump raetsel`. Füge dann am Dateiende zwei Labels an. Die vollständige Datei sieht so aus:

<!-- verify: skip braucht Dateien des Projekts -->
```vjava
@Java import {Raetsel}

config:
    overlay_screen = "status"

define lena = Character("Lena", color="#58a6ff")

default vertrauen = 20
default stimmung = "vorsichtig"
default antwort = ""

image bg_akademie_nacht = "assets/images/bg/bg_akademie_nacht.png"
image bg_bibliothek = "assets/images/bg/bg_bibliothek.png"

layeredimage lena:
    always:
        "assets/images/char/lena_base.png"
    group outfit:
        attribute uniform default:
            "assets/images/char/lena_uniform.png"
    group face:
        attribute neutral default:
            "assets/images/char/lena_face_neutral.png"
        attribute happy:
            "assets/images/char/lena_face_happy.png"
    group mouth:
        attribute closed default:
            "assets/images/char/lena_mouth_closed.png"
        attribute half:
            "assets/images/char/lena_mouth_half.png"
        attribute open:
            "assets/images/char/lena_mouth_open.png"

label start:
    scene bg_akademie_nacht with fade(0.5)
    show lena neutral at center
    lena "Die Bibliothek öffnet nur für Leute, denen ich traue."
    menu:
        "Ich habe dir das Buch mitgebracht.":
            $ vertrauen += 40
            show lena happy at center
            lena "Das hast du dir gemerkt?"
        "Mach einfach auf.":
            $ vertrauen -= 10
            lena "So nicht."
    call werte_aus
    lena "Ich bin jetzt [stimmung]."
    jump raetsel

label werte_aus:
    @->{
        int wert = state.getInt("vertrauen", 0);
        int begrenzt = Math.max(0, Math.min(100, wert));
        state.set("vertrauen", begrenzt);
        state.set("stimmung", begrenzt >= 50 ? "freundlich" : "misstrauisch");
        engine.logInfo("Vertrauen: " + begrenzt);
    }<<
    return

label raetsel:
    input antwort "Ich antworte, ohne zu reden. Was bin ich?" default "" length 20
    if Raetsel.pruefe(antwort):
        jump bibliothek
    lena "Nein. Das war Versuch [Raetsel.versuche()]."
    jump raetsel

label bibliothek:
    scene bg_bibliothek with dissolve(0.6)
    show lena happy at left
    lena "Richtig, ein Echo. Du hast [Raetsel.versuche()] Versuche gebraucht."
    return
```

`Raetsel.pruefe(antwort)` ruft deine Java-Methode auf. In Texten geht das genauso: `[Raetsel.versuche()]`.

## Schritt 8: Prüfen und spielen

1. Klicke im Werkzeugfenster auf **Run Lint**. Erwartet werden 0 Fehler und 0 Warnungen. Auch die Java-Teile werden dabei übersetzt.
2. Drücke im Vorschaufenster `Shift+R` und starte ein neues Spiel.
3. Gib beim Rätsel erst „Wind“ ein. Lena meldet Versuch 1.
4. Speichere im Spiel über das Menü einen Spielstand.
5. Gib „Echo“ ein. Lena sagt, dass du 2 Versuche gebraucht hast.
6. Lade den Spielstand und gib wieder „Echo“ ein. Es bleibt bei 2 Versuchen, weil `@Save` den Zähler mitgesichert hat.

## Geschafft

Du hast eine Szene, in der das Skript die Geschichte führt, Java rechnet und die Anzeige von selbst folgt.

- Weiter mit [Tutorial 3: 2D- und 3D-Grundlagen](03-2d-and-3d-basics.md)
- Java im Detail: [Java einbetten](../how-to/embed-java.md) und [Gültigkeitsbereich eingebetteter Blöcke](../reference/api/embedded-java-scope.md)
- Anzeigen im Detail: [UI und Themes bauen](../how-to/build-ui-and-themes.md) und [UI-Elemente](../reference/ui/elements.md)
- Studio im Detail: [Mit dem Studio arbeiten](../how-to/work-with-studio.md)
