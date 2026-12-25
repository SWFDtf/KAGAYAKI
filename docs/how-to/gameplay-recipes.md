# Gameplay-Rezepte

Du kennst die Grundlagen und willst eine bestimmte Spielmechanik einbauen. Jedes Rezept ist ein vollständiges Skript, das du in ein Projekt kopieren und starten kannst.

## Vorbereitung

Die Rezepte nutzen Bilder und Töne der Vorlage `ACTION_ADVENTURE_2D`:

```bash
./gradlew createProject -Pdir=rezepte -Ptemplate=ACTION_ADVENTURE_2D
./gradlew run -Pdir=rezepte
```

Ersetze jeweils den Inhalt von `rezepte/main.vjava`. Für 2D gilt:

- Das Bild ist 1920 mal 1080 Punkte groß, `x` wächst nach rechts, `y` nach unten.
- Eine Position meint die linke obere Ecke eines Bildes.
- Hintergründe erscheinen in Originalgröße. Die Bilder der Vorlage sind nur 640 mal 360 Punkte groß und füllen deshalb nur eine Ecke.

## Übersicht

1. [Figur steuern und Wände setzen](#figur-steuern-und-wände-setzen)
2. [Springen und auf Plattformen landen](#springen-und-auf-plattformen-landen)
3. [Gegenstand einsammeln und Tor öffnen](#gegenstand-einsammeln-und-tor-öffnen)
4. [Gegner patrouillieren und verfolgen lassen](#gegner-patrouillieren-und-verfolgen-lassen)
5. [Weg um Hindernisse finden](#weg-um-hindernisse-finden)
6. [Figuren animieren](#figuren-animieren)
7. [Partikel und Bildschirmeffekte](#partikel-und-bildschirmeffekte)
8. [Zufall mit Gewichten](#zufall-mit-gewichten)
9. [Zeitdruck und Timer](#zeitdruck-und-timer)
10. [Kamera folgen lassen](#kamera-folgen-lassen)
11. [Räume wechseln](#räume-wechseln)
12. [Musik überblenden](#musik-überblenden)
13. [Speichern und über Spielstände hinweg merken](#speichern-und-über-spielstände-hinweg-merken)
14. [Mehrere Sprachen](#mehrere-sprachen)
15. [Objekt in 3D anklicken](#objekt-in-3d-anklicken)

## Figur steuern und Wände setzen

**Aufgabe:** Eine Figur läuft mit WASD oder Pfeiltasten durch einen Raum und bleibt an einer Mauer stehen.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
image bg_ruins = "assets/images/bg/bg_ruins.png"
image player = "assets/images/sprites/player.png"
image npc_guardian = "assets/images/sprites/npc_guardian.png"

label start:
    scene bg_ruins
    show player
    move player to 300 700
    show npc_guardian
    move npc_guardian to 1300 700
    hitbox player rect 64 80
    collider wall mauer 900 400 80 500
    ysort true
    wasd_init player speed 320 bounds 100 400 1800 1000 diagonal_norm true
    jump spielrunde

label spielrunde:
    pause 0.1
    jump spielrunde
```

- `bounds` begrenzt den Laufbereich, `collider wall` setzt ein unsichtbares Hindernis (links, oben, Breite, Höhe).
- `hitbox` verkleinert die Trefferfläche. Sie liegt in der Bildmitte.
- `ysort true` zeichnet Figuren weiter unten im Bild über solche weiter oben.
- Das Label `spielrunde` hält das Skript am Leben, ohne dass ein Dialogfenster im Weg ist. Viele Rezepte unten nutzen es genauso.

## Springen und auf Plattformen landen

**Aufgabe:** Die Figur fällt, springt mit der Leertaste und landet auf einer Plattform.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
image bg_ruins = "assets/images/bg/bg_ruins.png"
image player = "assets/images/sprites/player.png"
image platform_stone = "assets/images/sprites/platform_stone.png"

label start:
    scene bg_ruins
    show player
    move player to 300 860
    show platform_stone
    move platform_stone to 560 760
    solid_platform platform_stone one_way
    wasd_init player speed 300 bounds 80 0 1840 1000
    physics_init player gravity 980 jump_force 640 ground_y 860
    jump spielrunde

label spielrunde:
    pause 0.1
    jump spielrunde
```

- `ground_y` ist die Höhe, auf der die Figur steht. `jump_force` ist das Tempo nach oben.
- Die Sprunghöhe in Punkten ist `jump_force * jump_force / (2 * gravity)`, hier rund 209.
- `one_way` lässt die Figur von unten durch die Plattform springen.
- Wände aus `collider wall` halten nur die Laufbewegung auf, nicht den Fall. Zum Stehen brauchst du `solid_platform` oder `ground_y`.

## Gegenstand einsammeln und Tor öffnen

**Aufgabe:** Eine Berührung sammelt den Schlüssel ein. Am Tor drückst du `E`.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
define hero = Character("Aria", color="#58a6ff")

default schluessel = false

image bg_ruins = "assets/images/bg/bg_ruins.png"
image bg_vault = "assets/images/bg/bg_vault.png"
image player = "assets/images/sprites/player.png"
image golden_key = "assets/images/sprites/golden_key.png"
image vault_gate = "assets/images/sprites/vault_gate.png"

label start:
    scene bg_ruins
    show player
    move player to 300 800
    show golden_key
    move golden_key to 700 800
    show vault_gate
    move vault_gate to 1400 800
    wasd_init player speed 320 bounds 80 400 1840 1000
    on_collide player golden_key jump schluessel_nehmen
    on_interact vault_gate 200 call tor_benutzen
    jump spielrunde

label spielrunde:
    pause 0.1
    jump spielrunde

label schluessel_nehmen:
    $ schluessel = true
    despawn golden_key
    play sound "assets/audio/key_chime.wav"
    jump spielrunde

label tor_benutzen:
    if !schluessel:
        hero "Verschlossen. Ich brauche den Schlüssel."
        return
    wasd_stop player
    hide player
    hide vault_gate
    scene bg_vault with fade(0.4)
    hero "Das Tor ist offen."
    jump ende

label ende:
    "Ende."
    return
```

- `on_collide` springt beim ersten Kontakt. Mit `despawn` verschwindet der Gegenstand, und der Auslöser ist erledigt.
- `on_interact` wirkt bis zum angegebenen Abstand. Gemessen wird zwischen den linken oberen Ecken beider Bilder.
- `call` kehrt mit `return` an die alte Stelle zurück, `jump` nicht.

## Gegner patrouillieren und verfolgen lassen

**Aufgabe:** Ein Wächter läuft hin und her. Betrittst du sein Revier, jagt er dich.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
default leben = 3

image bg_ruins = "assets/images/bg/bg_ruins.png"
image player = "assets/images/sprites/player.png"
image npc_guardian = "assets/images/sprites/npc_guardian.png"

label start:
    scene bg_ruins
    show player
    move player to 300 700
    show npc_guardian
    move npc_guardian to 1500 700
    wasd_init player speed 320 bounds 80 400 1840 1000
    patrol npc_guardian between 1500 700 1100 700 speed 120 loop false
    trigger_zone revier rect 700 400 1200 600 call jagd_beginnt
    on_overlap player npc_guardian enter getroffen
    jump spielrunde

label spielrunde:
    pause 0.1
    if leben <= 0:
        jump verloren
    jump spielrunde

label jagd_beginnt:
    follow npc_guardian target player speed 200 stop_radius 20
    return

label getroffen:
    $ leben -= 1
    knockback player vx -400 vy 0 invuln 0.8
    shake master amp 12 dur 0.3
    return

label verloren:
    wasd_stop player
    despawn npc_guardian
    "Der Wächter hat dich erwischt."
    return
```

- `follow` läuft in gerader Linie auf das Ziel zu und weicht keinen Wänden aus. Dafür gibt es das nächste Rezept.
- `on_overlap ... enter` ruft das Label bei jedem neuen Kontakt auf.
- `knockback` stößt die Figur weg und macht sie für `invuln` Sekunden unverwundbar.

## Weg um Hindernisse finden

**Aufgabe:** Der Wächter findet einen Weg um die Mauer herum.

Dafür gibt es keine eigene vJava-Anweisung. Die Engine bringt aber die Java-Klasse `GridPathfinder2D` mit. Sie sucht auf einem Raster den kürzesten Weg.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
image bg_ruins = "assets/images/bg/bg_ruins.png"
image player = "assets/images/sprites/player.png"
image npc_guardian = "assets/images/sprites/npc_guardian.png"

label start:
    scene bg_ruins
    show player
    move player to 360 600
    show npc_guardian
    move npc_guardian to 1440 600
    hitbox npc_guardian rect 60 60
    collider wall mauer 960 240 120 720
    wasd_init player speed 320 bounds 0 0 1800 960
    on_collide player npc_guardian jump erwischt
    jump verfolgung

label verfolgung:
    @->{
        var figuren = scene.getActiveSprites();
        var jaeger = figuren.get("npc_guardian").getTransform();
        var ziel = figuren.get("player").getTransform();
        int zelle = 120;

        // Karte mit 16 x 9 Zellen. Zellen der Mauer sind gesperrt.
        var karte = new de.swfdtf.graphics.GridPathfinder2D.GridMap(16, 9);
        for (int y = 2; y < 8; y++) {
            karte.setBlocked(8, y, true);
        }
        var von = new de.swfdtf.graphics.GridPathfinder2D.GridCell(
                Math.round(jaeger.getXpos() / zelle), Math.round(jaeger.getYpos() / zelle));
        var nach = new de.swfdtf.graphics.GridPathfinder2D.GridCell(
                Math.round(ziel.getXpos() / zelle), Math.round(ziel.getYpos() / zelle));

        var weg = de.swfdtf.graphics.GridPathfinder2D.findPath(karte, von, nach);
        if (weg.isPresent() && weg.get().size() > 1) {
            var schritt = weg.get().get(1);
            scene.getMotionController().startMove("npc_guardian",
                    schritt.x() * zelle, schritt.y() * zelle, false, 0.4, "linear");
        }
    }<<
    pause 0.42
    jump verfolgung

label erwischt:
    wasd_stop player
    "Der Wächter hat einen Weg um die Mauer gefunden."
    return
```

- Das Bild 1920 mal 1080 ist in Zellen zu 120 Punkten geteilt. `setBlocked` sperrt die Zellen der Mauer. Die Werte müssen zu `collider wall` passen.
- `startMove` bewegt die Figur in 0,4 Sekunden zur nächsten Zelle. Danach rechnet das Label neu, damit der Wächter auf dich reagiert.
- `pause 0.42` ist etwas länger als die Bewegung, damit sie fertig wird.

## Figuren animieren

**Aufgabe:** Die Figur zeigt beim Stehen, Laufen und Springen andere Bilder. Ein Schlüssel schwebt, ein Tor fällt gedreht herab.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
image bg_ruins = "assets/images/bg/bg_ruins.png"
image golden_key = "assets/images/sprites/golden_key.png"
image vault_gate = "assets/images/sprites/vault_gate.png"
image held steht = "assets/images/sprites/player.png"
image held laeuft = "assets/images/sprites/npc_guardian.png"
image held springt = "assets/images/sprites/golden_key.png"

transform schweben:
    xpos 900 ypos 300
    ease 0.8 ypos 270
    ease 0.8 ypos 300
    repeat

label start:
    scene bg_ruins
    show held steht
    move held to 300 860
    wasd_init held speed 300 bounds 80 0 1840 1000 auto_flip true
    physics_init held gravity 980 jump_force 480 ground_y 860
    anim_state held idle steht walk laeuft jump springt
    show golden_key at schweben
    show vault_gate
    move vault_gate to 1300 300
    parallel:
        move vault_gate to 1300 760 duration 1.0 ease ease_out
        rotate vault_gate to 90 duration 1.0
        scale vault_gate to 1.4 duration 1.0
    jump spielrunde

label spielrunde:
    pause 0.1
    jump spielrunde
```

- `anim_state` wählt das Bild nach dem Zustand. Die Namen sind die Attribute hinter `held` in den `image`-Zeilen. Im Beispiel stehen fremde Bilder als Platzhalter.
- `walk` gilt bei waagerechter Bewegung. Läuft die Figur nur nach oben oder unten, bleibt `idle` stehen.
- `transform` beschreibt einen Ablauf, der mit `at` an ein Bild kommt. `repeat` wiederholt ihn endlos.
- `parallel:` startet Bewegung, Drehung und Größe zugleich.

## Partikel und Bildschirmeffekte

**Aufgabe:** Beim Aufbrechen des Tors sprühen Funken, und das Bild wackelt.

Für Partikel gibt es keine fertige vJava-Anweisung. Eine kleine Java-Klasse mit `@Draw` zeichnet sie. Lege `Funken.java` neben `main.vjava`:

```java
import de.swfdtf.game.*;
import java.util.ArrayList;
import java.util.List;

public class Funken {
    private static final class Funke {
        double x;
        double y;
        double vx;
        double vy;
        double rest = 0.8;
    }

    private final List<Funke> funken = new ArrayList<>();

    @VJava public void explosion(double x, double y, int anzahl) {
        for (int i = 0; i < anzahl; i++) {
            double winkel = Math.PI * 2 * i / anzahl;
            double tempo = 200 + 120 * (i % 3);
            Funke f = new Funke();
            f.x = x;
            f.y = y;
            f.vx = Math.cos(winkel) * tempo;
            f.vy = Math.sin(winkel) * tempo;
            funken.add(f);
        }
    }

    @VJava public int anzahl() {
        return funken.size();
    }

    @EveryFrame void tick(double dt) {
        for (Funke f : funken) {
            f.vy += 500 * dt;
            f.x += f.vx * dt;
            f.y += f.vy * dt;
            f.rest -= dt;
        }
        funken.removeIf(f -> f.rest <= 0);
    }

    @Draw void zeichne(GameCanvas canvas) {
        for (Funke f : funken) {
            canvas.rect(f.x, f.y, 8, 8, "#ffd166");
        }
    }
}
```

`main.vjava`:

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
@Java import {Funken}

image bg_ruins = "assets/images/bg/bg_ruins.png"
image vault_gate = "assets/images/sprites/vault_gate.png"

label start:
    scene bg_ruins
    show vault_gate
    move vault_gate to 900 600
    "Gleich kracht es."
    Funken.explosion(948, 648, 24)
    play sound "assets/audio/key_chime.wav"
    shake master amp 18 dur 0.4
    hide vault_gate with dissolve(0.3)
    "Das Tor ist weg."
    return
```

- `@EveryFrame` rechnet in jedem Bild, `@Draw` zeichnet danach über das Spiel.
- `shake` bewegt nur das Bild, nicht die Trefferflächen.
- Übergänge wie `with dissolve(0.3)` stehen in der [Bühnen-Referenz](../reference/statements/buehne-2d.md).

## Zufall mit Gewichten

**Aufgabe:** Truhen enthalten meistens wenig und selten viel.

```vjava
default gold = 0
default fund = ""

label start:
    repeat 3:
        call truhe_oeffnen
    "Du hast jetzt [gold] Gold."
    return

label truhe_oeffnen:
    random:
        weight 70:
            $ fund = "ein paar Münzen"
            $ gold += 5
        weight 25:
            $ fund = "einen Beutel Gold"
            $ gold += 25
        weight 5:
            $ fund = "einen Rubin"
            $ gold += 100
    "Du findest [fund]."
    return
```

- Die Zahl hinter `weight` ist ein Anteil. Die Summe muss nicht 100 sein.
- `repeat 3:` ruft das Label dreimal auf. Jeder Aufruf würfelt neu.

## Zeitdruck und Timer

**Aufgabe:** Eine Bombe explodiert nach zehn Sekunden, außer du schneidest rechtzeitig den richtigen Draht durch.

```vjava
default entschaerft = false

label start:
    after 10.0 call zeit_um
    "Unter dem Tisch tickt etwas."
    menu:
        "Roten Draht schneiden":
            $ entschaerft = true
            "Stille. Geschafft."
        "Blauen Draht schneiden":
            jump explosion
        timeout 6.0 -> jump explosion
    pause 2.0
    "Du gehst nach Hause."
    return

label zeit_um:
    if !entschaerft:
        jump explosion
    return

label explosion:
    "Bumm."
    return
```

- `after` startet einen Timer und lässt das Skript weiterlaufen.
- Einen laufenden Timer kannst du nicht abbrechen. Deshalb ruft er ein Label auf, das zuerst die Variable prüft.
- `timeout` im Menü gilt nur, solange die Auswahl offen ist.
- `time_scale 0.5` macht Bewegung und Physik halb so schnell, zum Beispiel für eine Zeitlupe.

## Kamera folgen lassen

**Aufgabe:** Der Hintergrund zieht mit, wenn die Figur läuft.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
image bg_welt = "assets/images/bg/bg_ruins.png"
image player = "assets/images/sprites/player.png"

label start:
    scene bg_welt
    show player
    move player to 300 600
    wasd_init player speed 400 bounds 0 300 1824 900
    camera clamp 0 0 960 0
    camera follow player smooth 5.0
    jump spielrunde

label spielrunde:
    pause 0.1
    jump spielrunde
```

- `camera follow` verschiebt **nur den Hintergrund**. Figuren und Wände behalten ihre Bildposition. Die Figur muss also zwischen 0 und 1920 bleiben.
- `camera clamp` begrenzt die Verschiebung. Die Werte im Beispiel passen zu einem Hintergrund mit 2880 mal 1080 Punkten.
- Für Welten, die größer als ein Bild sind, nimm das Rezept [Räume wechseln](#räume-wechseln).

## Räume wechseln

**Aufgabe:** Am Bildrand geht es in den nächsten Raum und zurück.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
image bg_ruins = "assets/images/bg/bg_ruins.png"
image bg_vault = "assets/images/bg/bg_vault.png"
image player = "assets/images/sprites/player.png"

default von_osten = false

label start:
    call raum_ruine
    jump spielrunde

label spielrunde:
    pause 0.1
    jump spielrunde

label raum_ruine:
    scene bg_ruins with fade(0.2)
    show player
    if von_osten:
        move player to 1650 600
    else:
        move player to 300 600
    call steuerung
    trigger_zone nach_osten rect 1840 0 80 1080 jump gehe_nach_osten
    return

label raum_gewoelbe:
    scene bg_vault with fade(0.2)
    show player
    move player to 150 600
    call steuerung
    trigger_zone nach_westen rect 0 0 80 1080 jump gehe_nach_westen
    return

label steuerung:
    hitbox player rect 64 80
    wasd_init player speed 400 bounds 0 300 1824 900
    return

label gehe_nach_osten:
    call raum_gewoelbe
    jump spielrunde

label gehe_nach_westen:
    $ von_osten = true
    call raum_ruine
    jump spielrunde
```

- `scene` räumt Figuren, Wände, Zonen und Steuerung ab. Jeder Raum baut deshalb alles neu auf.
- Ohne `hitbox` zählt für `trigger_zone` nur die linke obere Ecke der Figur. Mit `hitbox` zählt die ganze Fläche, und der Rand löst zuverlässig aus.
- Die Startposition darf nicht in der Zone des Rückwegs liegen, sonst springt die Figur sofort zurück.

## Musik überblenden

**Aufgabe:** Ein Musikstück geht weich in das nächste über.

<!-- verify: skip braucht Bild- oder Tondateien des Projekts -->
```vjava
label start:
    play music "assets/audio/quest_theme.wav" fadein 1.0 volume 0.8
    "Ruhige Musik."
    play music "assets/audio/key_chime.wav" crossfade 2.0 volume 0.5
    "Zwei Sekunden lang laufen beide Stücke, das alte wird leiser."
    play sound "assets/audio/key_chime.wav"
    stop music fadeout 1.5
    "Stille."
    return
```

- `crossfade` spielt beide Stücke für die angegebene Zeit zugleich.
- `music` läuft von selbst in Schleife, `sound` spielt einmal.
- Kanäle und Lautstärken stehen in der [Audio-Referenz](../reference/statements/audio.md).

## Speichern und über Spielstände hinweg merken

**Aufgabe:** Werte überstehen Speichern und Laden. Ein Zähler merkt sich zusätzlich, wie oft das Spiel begonnen wurde.

`Statistik.java`:

```java
import de.swfdtf.game.*;

public class Statistik {
    @Save int schritte;

    @VJava public void schritt() {
        schritte++;
    }

    @VJava public int schritte() {
        return schritte;
    }

    @OnLoad void geladen() {
        System.out.println("Stand geladen, Schritte: " + schritte);
    }
}
```

`main.vjava`:

<!-- verify: skip braucht Statistik.java -->
```vjava
@Java import {Statistik}

default kapitel = 1

label start:
    @->{
        int starts = ((Number) persistent.getOrDefault("starts", 0)).intValue() + 1;
        persistent.set("starts", starts);
        state.set("starts", starts);
    }<<
    "Du hast dieses Spiel [starts]-mal begonnen."
    Statistik.schritt()
    $ kapitel = 2
    "Kapitel [kapitel]. Speichere jetzt mit S."
    Statistik.schritt()
    "Schritte: [Statistik.schritte()]. Lade jetzt mit L."
    block_rollback
    "Ab hier führt kein Zurückblättern mehr hinter diese Zeile."
    return
```

| Was | Wo es liegt | Zurück beim Laden? |
| :-- | :-- | :-- |
| `default`-Variablen | im Spielstand | ja |
| Felder mit `@Save` | im Spielstand | ja |
| `persistent` | einmal für alle Spielstände | nein, bleibt stehen |
| Java-Felder ohne `@Save` | nirgends | nein |

`S` speichert schnell, `L` lädt schnell. Solange die Figur mit WASD läuft, gehören die Buchstaben der Steuerung. Dateien und Aufbau beschreibt das [Speicherformat](../reference/save-schema.md).

## Mehrere Sprachen

**Aufgabe:** Das Spiel gibt es auf Deutsch und Englisch.

`main.vjava`:

```vjava
define hero = Character("Aria", color="#58a6ff")

default gold = 12

label start:
    hero "Willkommen in der Ruine."
    hero "Ich habe [gold] Gold."
    menu:
        "Weitergehen":
            hero "Los."
        "Umkehren":
            hero "Lieber nicht."
    return
```

`tl/english/translations.vjava`:

<!-- verify: skip gehört in eine eigene Datei -->
```vjava
translate english strings:
    old "Weitergehen"
    new "Move on"
    old "Umkehren"
    new "Turn back"

translate english start_01:
    # hero "Willkommen in der Ruine."
    hero "Welcome to the ruin."

translate english start_02:
    # hero "Ich habe [gold] Gold."
    hero "I have [gold] gold."
```

- `strings` übersetzt Menütexte und andere kurze Texte über den Originaltext.
- Bei Dialogzeilen steht der Originaltext als Kommentar mit `#` über der Übersetzung. Über ihn findet die Engine die Zeile. Er muss Zeichen für Zeichen stimmen.
- Platzhalter wie `[gold]` bleiben in beiden Texten gleich.
- Die Sprache wählt der Spieler in den Einstellungen. Die Ausgangssprache steht als `defaultLanguage` in `project.vjava.json`.
- Texte ohne Übersetzung erscheinen in der Ausgangssprache.

## Objekt in 3D anklicken

**Aufgabe:** In einem begehbaren Raum steht eine Truhe, die auf einen Klick reagiert.

```vjava
config:
    world3d.camera = first

define hero = Character("Aria", color="#58a6ff")

default offen = false

object3d truhe:
    box 1.0 0.7 0.7
    color "#8b5a2b"
    solid true
    on_click jump truhe_angeklickt

room3d keller:
    floor 8 8 color "#555b66"
    light3d lampe at 0 2.5 0 color "#ffcc88" strength 1 range 8
    spawn3d truhe at 0 0.35 -2

label start:
    scene3d keller
    spawn3d player "@figure" at 0 0 2
    explore3d

label truhe_angeklickt:
    if offen:
        hero "Leer."
        explore3d
    $ offen = true
    set3d truhe color "#ffd166"
    set3d truhe position 0 0.8 -2 duration 0.6
    hero "Eine Truhe. Und sie schwebt."
    explore3d
```

- `on_click` steht in der Vorlage `object3d` und gilt für jede Kopie.
- Der Klick wirkt bis 2 m Abstand auf das Objekt unter dem Fadenkreuz, auch mit `E`.
- Jedes Ziel-Label ruft am Ende wieder `explore3d` auf. Sonst bekommt der Spieler die Steuerung nicht zurück.

## Troubleshooting

| Problem | Ursache | Lösung |
| :-- | :-- | :-- |
| `trigger_zone` löst am Rand nicht aus | Ohne `hitbox` zählt nur die linke obere Ecke der Figur | Setze eine `hitbox` |
| Die Figur bewegt sich nicht | Das Skript ist zu Ende, oder ein Menü ist offen | Halte das Spiel mit einer Schleife wie `spielrunde` am Leben |
| Die Steuerung ist nach `scene` weg | `scene` löscht Steuerung, Physik, Wände und Auslöser | Rufe `wasd_init` und die übrigen Anweisungen danach erneut auf |
| Die Figur steht in der Wand fest | Startposition und `collider wall` überlappen sich | Verschiebe eines von beiden, oder verkleinere die `hitbox`. `F9` zeigt die Trefferflächen im Spielfenster |
| `on_collide` löst nur einmal aus | Es meldet nur den Beginn eines Kontakts | Trenne die Bilder erst, oder nutze `on_overlap ... stay` |
| Figuren verschwinden hinter dem Textfenster | Das Dialogfenster liegt unten über der Bühne | Spiele weiter oben, etwa bei `y` unter 650, oder nutze `pause` statt Dialog |
| Nach dem Laden wirken Wände oder `on_interact` nicht mehr | `collider wall`, `on_interact` und `attract` stehen nicht im Spielstand | Setze sie in der Schleife `spielrunde` erneut. Die gleiche Kennung ersetzt den alten Eintrag |
| Nach dem Laden steht die Schleife still | Der Stand lag in einem `pause` mit Zeit. Die Restzeit wird nicht gespeichert, das Skript wartet | Einmal klicken, dann läuft es weiter |
| `Invalid number for move x` | `move` nimmt nur feste Zahlen | Bewege die Figur im Java-Block mit `scene.getMotionController().startMove(...)` |
| `Expected '=' in variable assignment` | Vor dem Aufruf einer Java-Methode steht `$` | Schreibe `Funken.explosion(948, 648, 24)` ohne `$` |
| Eine Bedingung mit `True` oder `False` ist nie erfüllt | vJava kennt nur `true` und `false` in Kleinbuchstaben. Der Linter meldet das nicht | Schreibe die Werte klein |
| Die 3D-Bühne bleibt schwarz | In `project.vjava.json` steht `"renderMode": "3D"` | Setze `"renderMode": "2D"`. Die 3D-Bühne läuft im 2D-Modus, `3D` ist ein Platzhalter ohne Bild |
| Zeilen nach `explore3d` laufen nicht | Bei `world3d.flow = exclusive` übernimmt der Spieler | Führe die Geschichte in den Labels von `on_click` und `zone3d` weiter |

Alle Anweisungen mit Optionen: [Bewegung und Physik](../reference/statements/bewegung-und-physik.md), [2D-Bühne](../reference/statements/buehne-2d.md), [3D-Bühne](../reference/statements/buehne-3d.md), [Kontrollfluss](../reference/statements/kontrollfluss.md).
