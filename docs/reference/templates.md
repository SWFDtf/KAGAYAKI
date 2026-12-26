# Projektvorlagen

Eine Vorlage ist ein fertiges, spielbares Startprojekt, das der Generator in einen Ordner schreibt. Diese Seite hilft dir bei der Auswahl und zeigt, was jede Vorlage enthält. Sie trennt klar zwischen Vorlagen, die du per Name wählen kannst, und Bausteinen, die nur über Java erreichbar sind.

## Entscheidungsmatrix

Diese zehn Vorlagen sind die Werte von `ProjectTemplateGenerator.TemplateType`. Nur sie sind über `-Ptemplate` und `--template` wählbar.

| Vorlage | Name | Wähle sie, wenn du | Darstellung | Dialog | Zeilen in `main.vjava` | Mit `-Ptemplate` wählbar |
| :--- | :--- | :--- | :--- | :--- | ---: | :---: |
| [`STARTER`](#starter) | Starter-Visual-Novel | eine Visual Novel beginnst und Figuren mit Mimik brauchst | 2D | ADV | 90 | ja (Default) |
| [`MINIMAL`](#minimal) | Minimales Projekt | fast leer anfangen willst | 2D | ADV | 11 | ja |
| [`FULL_DEMO`](#full_demo) | Vollständige Demo | Dialog, eigene Klassen und Physik in einem Projekt sehen willst | 2D | ADV | 115 | ja |
| [`TUTORIAL_5_MIN`](#tutorial_5_min) | Fünf-Minuten-Tutorial | die wichtigsten Befehle ausprobieren willst | 2D | ADV | 34 | ja |
| [`NVL_LITERARY`](#nvl_literary) | Literarischer NVL-Roman | viel Fließtext auf dem ganzen Bildschirm zeigst | 2D | NVL | 11 | ja |
| [`SANDBOX_2D_LAB`](#sandbox_2d_lab) | 2D-Sandbox-Labor | Bewegung und Physik testen willst | 2D | ADV | 27 | ja |
| [`ACTION_ADVENTURE_2D`](#action_adventure_2d) | 2D-Action-Adventure | Laufen, Springen und ein Schlüsselrätsel brauchst | 2D | ADV | 72 | ja |
| [`TOP_DOWN_RPG`](#top_down_rpg) | Top-Down-RPG | eine Karte von oben mit Figuren, Quest und Inventar brauchst | 2D | ADV | 138 | ja |
| [`HYBRID_3D_EXPLORATION`](#hybrid_3d_exploration) | 3D-Erkundung | einen begehbaren 3D-Raum brauchst | 3D | ADV | 33 | ja |
| [`HYBRID_3D_MYSTERY`](#hybrid_3d_mystery) | 3D-Mystery-Verhör | Hinweise in einem 3D-Raum suchen lässt | 3D | ADV | 27 | ja |

ADV heißt: Der Text steht in einem Kasten am unteren Rand. NVL heißt: Der Text füllt den Bildschirm Absatz für Absatz.

Diese Bausteine tragen ähnliche Namen, sind aber **nicht** über `-Ptemplate` wählbar:

| Baustein | Was er ist | Wie du ihn erreichst |
| :--- | :--- | :--- |
| `ProjectTemplateWizard` | zwei Voreinstellungen auf Basis der Vorlagen oben | [Java](#projecttemplatewizard) |
| `OfficialTemplateCatalog` | die zehn Vorlagen samt Manifest | [Java](#officialtemplatecatalog) |
| `UserTemplateRepository` | Ablage für deine eigenen Vorlagen | [Java](#usertemplaterepository) |
| `ActionPlatformerStarter` | Spielkern Plattformspiel | [Java](#spielkerne-ohne-projekt) |
| `CardDeckbuilderStarter` | Spielkern Kartenspiel | [Java](#spielkerne-ohne-projekt) |
| `CoopGateStarter` | Spielkern für zwei Personen | [Java](#spielkerne-ohne-projekt) |
| `DetectiveBoardStarter` | Spielkern Detektivfall | [Java](#spielkerne-ohne-projekt) |
| `FarmLifeSimStarter` | Spielkern Bauernhof | [Java](#spielkerne-ohne-projekt) |
| `TurnTacticsStarter` | Spielkern Rundentaktik | [Java](#spielkerne-ohne-projekt) |
| `demo/project`, `demo/akt2`, `demo/java-beispiel`, `2d-dem`, `3d-dem` | fertige Beispielspiele | [Ordner kopieren](#beispielprojekte) |

## Projekt anlegen

| Weg | Wählbar | Default | Nicht leerer Zielordner |
| :--- | :--- | :--- | :--- |
| Gradle-Plugin: Task `createProject` mit `-Ptemplate` | alle zehn | `STARTER` | wird abgelehnt |
| `CreateProjectCli` mit `--template` | alle zehn | `STARTER` | wird abgelehnt |
| Studio, Dialog „Neues Projekt“ | alle zehn, ein Knopf schaltet weiter | `FULL_DEMO`, danach die zuletzt benutzte | gleichnamige Dateien werden überschrieben |
| `de.swfdtf.Main` mit `--create-template` | keine Auswahl | `STARTER` | gleichnamige Dateien werden überschrieben |
| Java: `ProjectTemplateGenerator.generate` | alle zehn | `STARTER` | gleichnamige Dateien werden überschrieben |

`createProject` gibt es nur in Projekten, die das Gradle-Plugin benutzen. Der Haupt-Build der Engine hat diesen Task nicht.

Mit dem Plugin:

```bash
./gradlew createProject -Ptemplate=TOP_DOWN_RPG -Pdir=meinspiel
```

Ohne Gradle:

```bash
java -cp kagayaki-all.jar de.swfdtf.tools.CreateProjectCli --template TOP_DOWN_RPG --dir meinspiel
```

Groß- und Kleinschreibung ist egal, und `-` gilt wie `_`. `top-down-rpg` ist also auch richtig. Alle Schalter stehen unter [`CreateProjectCli`](cli-and-build-tasks.md#createprojectcli).

Aus Java kannst du auch Titel, Autor und Sprache setzen. Die Sprache `english` wirkt nur bei `MINIMAL`. Alle anderen Vorlagen bleiben deutsch.

```java
import de.swfdtf.tools.ProjectTemplateGenerator;
import java.nio.file.Path;

public class NeuesProjekt {
    public static void main(String[] args) throws Exception {
        ProjectTemplateGenerator.generate(Path.of("meinspiel"), "Mein Spiel", "Mira", "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL, "english");
    }
}
```

## Projekt starten

Jede Vorlage startet auf dieselbe Weise. In einem Projekt mit Gradle-Plugin:

```bash
./gradlew run -Pdir=meinspiel
```

Im Repository der Engine:

```bash
./gradlew runStandalone -PkagayakiProject=meinspiel
```

Alle zehn Vorlagen laufen ohne Lint-Fehler und ohne Lint-Warnung. `validateAllTemplates` prüft sie zusätzlich in sechs Stufen, siehe [Kommandozeile und Build-Tasks](cli-and-build-tasks.md).

## Gemeinsamer Inhalt

Jede Vorlage schreibt diese Dateien:

| Datei | Inhalt |
| :--- | :--- |
| `project.vjava.json` | Titel, Autor `KAGAYAKI Studio`, Version `1.0.0`, Einstieg `start`, eine Akzentfarbe, die aus dem Titel berechnet wird |
| `main.vjava` | das Skript mit dem Label `start` |
| `ui/screens.vjava` | eigene Anzeigen und Menüs |
| `assets/icon.png` | Symbol mit 32 × 32 Pixeln |
| `README.md` | kurze Beschreibung der Ordner |
| `.gitignore` | schließt `saves/`, `dist/`, `build/` und `.kagayaki-cache/` aus |

Bilder und Töne sind erzeugte Platzhalter. Ersetze sie durch eigene Dateien mit demselben Namen, dann bleibt das Skript unverändert. Ein Projekt ist zwischen 44 und 225 KB groß.

Die Tabellen unten nennen nur, was eine Vorlage zusätzlich enthält. Alle Felder der Projektdatei erklärt [`project.vjava.json`](config-and-file-formats.md#projectvjavajson).

## `STARTER`

Der beste Anfang für eine Visual Novel. Zwei Figuren führen durch zwei Szenen mit einer Entscheidung.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start`, `umgebung_pruefen`, `dialog_zwei` |
| Zusätzliche Dateien | `tl/english/translations.vjava`<br>`assets/audio/nachtwind.wav`, `assets/audio/voice/lena_01.wav`<br>`assets/images/bg/bg_akademie_nacht.png`, `assets/images/bg/bg_bibliothek.png`<br>`assets/images/char/` mit den Ebenen der Figur Lena<br>`assets/images/ui/dialog_frame.png` |
| Features | Figur aus Ebenen (`layeredimage`) mit Kleidung, Gesicht und Mund, eigene Java-Klassen im Skript, Menüpunkt mit Bedingung, Musik, Stimme, Übergänge, englische Übersetzung |

```bash
./gradlew createProject -Ptemplate=STARTER -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `MINIMAL`

Ein Label und eine Dialogzeile. Gut, wenn du alles selbst schreiben willst.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start` |
| Zusätzliche Dateien | `assets/audio/nachtwind.wav`<br>`assets/images/bg/bg_akademie_nacht.png`<br>`assets/images/ui/dialog_frame.png` |
| Features | Hintergrund mit Übergang, Musik mit Ein- und Ausblenden |

Nur diese Vorlage gibt es auch mit englischem Text, und zwar über `ProjectTemplateGenerator.generate` mit der Sprache `english`.

```bash
./gradlew createProject -Ptemplate=MINIMAL -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `FULL_DEMO`

Enthält alles aus `STARTER` und dazu eine kleine Arena mit Laufen, Springen und einem Ziel.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start`, `umgebung_pruefen`, `dialog_zwei`, `wasd_arena`, `arena_victory` |
| Zusätzliche Dateien | alle Dateien aus `STARTER`<br>`assets/audio/chime.wav`<br>`assets/images/sprites/player.png`, `assets/images/sprites/goal_star.png` |
| Features | zusätzlich `wasd_init`, `physics_init`, `on_collide`, `move`, `move_by`, eigene Screens für Hauptmenü, Speichern, Laden und Einstellungen |

Der Screen `template_main_menu` erscheint nicht von selbst. Er ersetzt das eingebaute Hauptmenü erst, wenn `useCustomMainMenuScreen` in `project.vjava.json` auf `true` steht. Der Default ist `false`.

```bash
./gradlew createProject -Ptemplate=FULL_DEMO -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `TUTORIAL_5_MIN`

Zeigt in wenigen Minuten die wichtigsten Befehle nacheinander.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start`, `tutorial_done` |
| Zusätzliche Dateien | `assets/audio/nachtwind.wav`<br>`assets/images/bg/bg_akademie_nacht.png`<br>`assets/images/sprites/player.png`, `assets/images/sprites/goal_star.png`<br>`assets/images/ui/dialog_frame.png` |
| Features | Dialog, `show`, `move`, ein Java-Block mit `state.set`, Menü, `wasd_init`, `on_collide`, Variable im Text |

```bash
./gradlew createProject -Ptemplate=TUTORIAL_5_MIN -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `NVL_LITERARY`

Für Geschichten, die sich wie ein Buch lesen. Zwei Absätze zeigen die Darstellung.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start` |
| Zusätzliche Dateien | `assets/audio/nachtwind.wav`<br>`assets/images/bg/bg_akademie_nacht.png`<br>`assets/images/ui/dialog_frame.png` |
| Features | `dialogueMode` steht in `project.vjava.json` auf `NVL`, Musik in Schleife |

Ein Glossar ist nicht enthalten.

```bash
./gradlew createProject -Ptemplate=NVL_LITERARY -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `SANDBOX_2D_LAB`

Eine leere Fläche mit Spielfigur und Ziel. Gut, um Werte für Tempo, Schwerkraft und Sprungkraft zu testen.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start`, `lab_goal` |
| Zusätzliche Dateien | `assets/audio/nachtwind.wav`<br>`assets/images/bg/bg_akademie_nacht.png`<br>`assets/images/sprites/player.png`, `assets/images/sprites/goal_star.png`<br>`assets/images/ui/dialog_frame.png` |
| Features | `wasd_init`, `physics_init`, `on_collide`, `wasd_stop`, `physics_stop` |

Bewegung und Physik enden, sobald du die erste Dialogzeile weiterklickst. Lass die Zeile stehen, solange du testest.

```bash
./gradlew createProject -Ptemplate=SANDBOX_2D_LAB -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `ACTION_ADVENTURE_2D`

Ein kleines Rätsel: Finde den Schlüssel auf der Plattform, sprich mit dem Wächter und öffne das Tor.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start`, `hall_room`, `key_collected`, `npc_talk`, `vault_door`, `quest_complete` |
| Zusätzliche Dateien | `tl/english/translations.vjava`<br>`assets/audio/key_chime.wav`, `assets/audio/quest_theme.wav`<br>`assets/images/bg/bg_ruins.png`, `assets/images/bg/bg_vault.png`<br>`assets/images/sprites/` mit `golden_key.png`, `npc_guardian.png`, `platform_stone.png`, `player.png`, `vault_gate.png`<br>`assets/images/ui/dialog_frame.png` |
| Features | `wasd_init`, `physics_init`, `on_collide` mit drei Zielen, Variablen mit `default`, Verzweigung mit `if`, Screen `action_hud`, englische Übersetzung |

```bash
./gradlew createProject -Ptemplate=ACTION_ADVENTURE_2D -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `TOP_DOWN_RPG`

Ein Dorf und ein Gewölbe von oben. Du sprichst mit drei Figuren, holst ein Relikt und bringst es zurück.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start`, `village`, `village_idle`, `talk_elder`, `talk_smith`, `talk_healer`, `enter_dungeon`, `dungeon_idle`, `take_relic` |
| Zusätzliche Dateien | `template.vjava.json`<br>`tl/english/translations.vjava`<br>`assets/audio/` mit `chime.wav`, `dungeon_theme.wav`, `village_theme.wav`<br>`assets/images/bg/bg_village.png`, `assets/images/bg/bg_dungeon.png`<br>`assets/images/sprites/` mit `dialog_frame.png`, `npc_elder.png`, `npc_healer.png`, `npc_smith.png`, `player.png`, `portal.png`, `relic.png`<br>`assets/images/tiles/rpg_atlas.png`<br>`assets/maps/village.tmj`, `assets/maps/dungeon.tmj` |
| Features | `wasd_init`, `collider wall`, `hitbox`, `scale`, `on_collide`, Quest-Fortschritt, Inventar mit Taste I, Quest-Log mit Taste J, Screen `persistent_hud`, `@tilemap` und `@layer`, englische Übersetzung |

Die Karten sind im Skript mit `@tilemap` beschrieben, das Spiel zeichnet sie aber nicht daraus. Zu sehen sind die fertigen Hintergrundbilder. Änderst du nur die `.tmj`-Datei, bleibt das Bild gleich. Die Wände stehen als eigene `collider wall`-Zeilen im Skript.

Nur bei dieser Vorlage schreibt `CreateProjectCli` auch das Manifest [`template.vjava.json`](config-and-file-formats.md#templatevjavajson).

```bash
./gradlew createProject -Ptemplate=TOP_DOWN_RPG -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `HYBRID_3D_EXPLORATION`

Eine begehbare 3D-Halle mit Dialog. Ein Menü wechselt in eine 2D-Ansicht.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start`, `hall_3d`, `hall_2d_fallback` |
| Zusätzliche Dateien | `tl/english/translations.vjava`<br>`assets/audio/chime.wav`<br>`assets/images/bg/bg_hall_2d.png`<br>`assets/images/ui/dialog_frame.png`<br>`assets/models/hall.obj`, `assets/models/hall.mtl`, `assets/models/pillar.obj` |
| Features | `scene3d`, `spawn3d`, `material3d`, `fog3d`, `camera3d`, `wasd3d_init`, Wechsel mit `hide3d` zu `scene`, englische Übersetzung |

Der Generator setzt `renderMode` immer auf `3D`, auch wenn du beim Anlegen `2D` angibst.

```bash
./gradlew createProject -Ptemplate=HYBRID_3D_EXPLORATION -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## `HYBRID_3D_MYSTERY`

Ein Tatort in 3D. Du untersuchst einen Hinweis oder wechselst in die 2D-Ansicht.

| Punkt | Inhalt |
| :--- | :--- |
| Labels | `start` |
| Zusätzliche Dateien | `tl/english/translations.vjava`<br>`assets/audio/chime.wav`<br>`assets/images/bg/bg_hall_2d.png`<br>`assets/images/ui/dialog_frame.png`<br>`assets/models/hall.obj`, `assets/models/hall.mtl`, `assets/models/pillar.obj` |
| Features | dieselben 3D-Befehle wie `HYBRID_3D_EXPLORATION`, Menü und die Variable `clue_found` |

`renderMode` ist auch hier immer `3D`. Die Datei `tl/english/translations.vjava` stammt aus `HYBRID_3D_EXPLORATION` und passt nicht zu den Texten dieser Vorlage. Übersetze sie neu, bevor du Englisch anbietest.

```bash
./gradlew createProject -Ptemplate=HYBRID_3D_MYSTERY -Pdir=meinspiel
./gradlew run -Pdir=meinspiel
```

## Nur über Java erreichbar

Diese Klassen haben keinen Task und keinen Schalter. Du rufst sie aus eigenem Java-Code auf. Alle liegen im Paket `de.swfdtf.tools`.

### `ProjectTemplateWizard`

Bietet in `PRESETS` zwei Voreinstellungen und legt sie mit `create(preset, targetDir)` an.

| Voreinstellung | Verwendet |
| :--- | :--- |
| `Kinetic-Novel` | `STARTER` |
| `Hybrid-Spiel` | `HYBRID_3D_EXPLORATION` |

Die Liste `UNAVAILABLE` nennt `Dating-Sim`. Dafür gibt es keine Vorlage.

### `OfficialTemplateCatalog`

Kennt zu jeder der zehn Vorlagen ein Manifest. `all()` liefert alle Manifeste, `manifestFor(type)` eines davon. `materialize(type, targetDir)` legt das Projekt an und schreibt `template.vjava.json` dazu.

| Vorlage | Genre | Module |
| :--- | :--- | :--- |
| `FULL_DEMO` | `visual_novel` | `dialogue`, `physics` |
| `STARTER` | `visual_novel` | `dialogue` |
| `MINIMAL` | `visual_novel` | `dialogue` |
| `ACTION_ADVENTURE_2D` | `action_adventure` | `dialogue`, `physics` |
| `HYBRID_3D_EXPLORATION` | `exploration_3d` | `dialogue`, `render3d` |
| `HYBRID_3D_MYSTERY` | `mystery` | `dialogue`, `evidence`, `render3d` |
| `NVL_LITERARY` | `visual_novel` | `dialogue` |
| `TUTORIAL_5_MIN` | `tutorial` | `dialogue`, `physics` |
| `SANDBOX_2D_LAB` | `sandbox` | `dialogue`, `physics`, `grid` |
| `TOP_DOWN_RPG` | `rpg` | `dialogue`, `party` |

Die Grenzen sind für alle gleich: 4 MiB insgesamt, 3 MiB Bilder, 3 MiB Ton und 256 Dateien.

### `UserTemplateRepository`

Verwaltet eigene Vorlagen in einem Ordner deiner Wahl. Studio benutzt diese Klasse nicht.

| Methode | Wirkung |
| :--- | :--- |
| `saveAsTemplate(sourceProjectDir, templateName)` | kopiert ein Projekt in die Ablage. Zeichen außer Buchstaben, Ziffern, `.`, `_` und `-` werden im Namen zu `_`. |
| `createProjectFromTemplate(templateDir, destinationDir)` | kopiert eine Vorlage in einen neuen Ordner und liefert die Zahl der Dateien |
| `listAllPreviewCards()` | listet die zehn eingebauten und deine eigenen Vorlagen |
| `builtInPreview(type)` | liefert Name und Beschreibung einer eingebauten Vorlage |

### Spielkerne ohne Projekt

Diese Klassen rechnen nur Spielregeln durch. Sie schreiben kein Projekt, bringen keine Bilder mit und zeigen nichts an. Der Name in der zweiten Spalte steht nur in der Beschreibung der Klasse. Als Wert für `-Ptemplate` wird er abgelehnt.

| Klasse | Name in der Beschreibung | Inhalt | Einstieg |
| :--- | :--- | :--- | :--- |
| `ActionPlatformerStarter` | `ACTION_PLATFORMER_2D` | Plattformlauf, der sich exakt wiederholen lässt | `recordBotRun()`, `replay(jumps)` |
| `CardDeckbuilderStarter` | `CARD_DECKBUILDER` | 18 Karten, drei Kämpfe, Laden, Endgegner | `starterDeck()`, `playRun(seed)` |
| `CoopGateStarter` | `COOP_LOCAL_ONLINE` | zwei Figuren öffnen gemeinsam ein Tor mit Druckplatten | `run()` |
| `DetectiveBoardStarter` | `DETECTIVE_BOARD` | zehn Beweise, drei Verhöre, eine Anklage | `evidenceIds()`, `solve()` |
| `FarmLifeSimStarter` | `FARMING_LIFE_SIM` | 24 Felder, drei Saaten, Tagesablauf, Verkauf | `plant(plot, seed)`, `water(plot)`, `endDay()`, `harvestRipe()`, `shipBox()` |
| `TurnTacticsStarter` | `TURN_TACTICS` | Feld mit 12 × 12 Kacheln, drei Heldenklassen, Höhenstufen | `playTutorial()` |

`TopDownRpgStarter` ist kein eigener Einstieg. Die Klasse ist nicht öffentlich und liefert nur den Inhalt für `TOP_DOWN_RPG`.

## Beispielprojekte

Das Repository enthält fünf Spiele, die du ansehen oder kopieren kannst. Sie sind keine Vorlagen und haben keinen Namen für `-Ptemplate`.

| Ordner | Inhalt |
| :--- | :--- |
| `demo/project` | Visual Novel „Schneewittchen“ in vier Kapiteln |
| `demo/akt2` | Fortsetzung mit dem Einstieg `akt2_start`, ohne Bilder |
| `demo/java-beispiel` | bindet eigene `.java`-Dateien mit `@Java import` ein |
| `2d-dem` | 2D-Abenteuer mit Sprechblasen und einer Karte aus drei mal zwei Räumen |
| `3d-dem` | dieselbe Idee in 3D mit `.glb`-Modellen |

So startest du eines im Repository der Engine:

```bash
./gradlew runStandalone -PkagayakiProject=2d-dem
```

Einen Einstieg für Anfänger findest du unter [Erste Schritte](../tutorials/01-getting-started.md). Wie du ein fertiges Spiel verteilst, steht unter [Bauen und verteilen](../how-to/build-and-distribute.md).
