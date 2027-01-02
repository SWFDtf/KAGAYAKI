# vJava auf einen Blick

Jede Zeile zeigt eine Anweisung mit ihrer kürzesten Form. Der Name führt zum ausführlichen Eintrag. `<so>` steht für etwas, das du ersetzt, `[so]` darfst du weglassen, `a|b` heißt: eines davon.

## Deklarationen am linken Rand

| Eintrag | Syntax |
| :--- | :--- |
| [`define`](statements/deklarationen.md#define) | `define <id> = Character("<name>", color="<#rrggbb>")` |
| [`default`](statements/deklarationen.md#default) | `default <variable> = <ausdruck>` |
| [`$`](statements/deklarationen.md#-am-linken-rand) | `$ <variable> = <ausdruck>` |
| [`image`](statements/deklarationen.md#image) | `image <tag> [<attribut>] = "<pfad>"` |
| [`layeredimage`](statements/deklarationen.md#layeredimage) | `layeredimage <tag>:` |
| [`transform`](statements/deklarationen.md#transform) | `transform <name>:` |
| [`screen`](statements/deklarationen.md#screen) | `screen <name>[(<parameter>)]:` |
| [`translate`](statements/deklarationen.md#translate) | `translate <sprache> <id>:` |
| [`label`](statements/deklarationen.md#label) | `label <name>:` |
| [`config`](statements/deklarationen.md#config) | `config:` |
| [`startup`](statements/deklarationen.md#startup) | `startup:` |
| [`include`](statements/deklarationen.md#include) | `include "<pfad>"` |
| [`textstyle`](statements/deklarationen.md#textstyle) | `textstyle <name>:` |
| [`theme`](statements/deklarationen.md#theme) | `theme <name> [extends <eltern>]:` |
| [`macro`](statements/deklarationen.md#macro) | `macro <name>(<parameter>):` |
| [`@Java import`](statements/deklarationen.md#java-import) | `@Java import {<Klasse>, <paket>.<Klasse>}` |
| [`@->{ }<<`](statements/deklarationen.md#java-block-am-linken-rand) | `@->{ <java> }<<` |
| [`///`](statements/deklarationen.md#doc-kommentare) | `/// <Beschreibung>` |
| [`@platform`](statements/deklarationen.md#platform) | `@platform(<ziel>) {` |

## Dialog und Text

| Eintrag | Syntax |
| :--- | :--- |
| [`say`](statements/dialog-und-text.md#say) | `[<sprecher>] "<text>" [with <übergang>]` |
| [`nvl`](statements/dialog-und-text.md#nvl) | `nvl show\|hide\|clear` |
| [`window`](statements/dialog-und-text.md#window) | `window show\|hide\|auto` |
| [`input`](statements/dialog-und-text.md#input) | `input <variable> "<frage>" [default "<text>"] [allow "<zeichen>"] [length <zahl>]` |
| [`menu`](statements/dialog-und-text.md#menu) | `menu ["<frage>"]:` |
| [`block_rollback`](statements/dialog-und-text.md#block_rollback) | `block_rollback` |
| [`[variable]`](statements/dialog-und-text.md#interpolation) | `[<name>:<format>]` |
| [`{tag}`](statements/dialog-und-text.md#text-tags) | `{b}<text>{/b}` |
| [`{n, plural}`](statements/dialog-und-text.md#mehrzahl-und-auswahl) | `{<variable>, plural, one {<text>} other {<text>}}` |

## Ablauf und Variablen

| Eintrag | Syntax |
| :--- | :--- |
| [`if`](statements/kontrollfluss.md#if) | `if <bedingung>:` |
| [`elif`](statements/kontrollfluss.md#if) | `elif <bedingung>:` |
| [`else`](statements/kontrollfluss.md#if) | `else:` |
| [`match`](statements/kontrollfluss.md#match) | `match <ausdruck>:` |
| [`case`](statements/kontrollfluss.md#match) | `case <ausdruck>:` |
| [`repeat`](statements/kontrollfluss.md#repeat) | `repeat <anzahl>:` |
| [`while`](statements/kontrollfluss.md#while) | `while <bedingung>:` |
| [`random`](statements/kontrollfluss.md#random) | `random:` |
| [`weight`](statements/kontrollfluss.md#random) | `weight <zahl>:` |
| [`jump`](statements/kontrollfluss.md#jump) | `jump <label>` |
| [`call`](statements/kontrollfluss.md#call) | `call <label>[(<wert>)]` |
| [`return`](statements/kontrollfluss.md#return) | `return [<ausdruck>]` |
| [`pass`](statements/kontrollfluss.md#pass) | `pass` |
| [`$`](statements/kontrollfluss.md#-zuweisung) | `$ <variable> = <ausdruck>` |
| [`set`](statements/kontrollfluss.md#set) | `set:` |
| [`local`](statements/kontrollfluss.md#local) | `local <variable> = <ausdruck>` |
| [`parallel`](statements/kontrollfluss.md#parallel) | `parallel:` |
| [`after`](statements/kontrollfluss.md#after) | `after <sekunden> jump\|call <label>` |
| [`on_event`](statements/kontrollfluss.md#on_event) | `on_event "<name>" call\|jump <label>` |
| [`spawn_cutscene`](statements/kontrollfluss.md#spawn_cutscene) | `spawn_cutscene <label>` |
| [`preload`](statements/kontrollfluss.md#preload) | `preload chapter\|asset "<name>"` |
| [`await`](statements/kontrollfluss.md#await) | `$ <variable> = await <ausdruck>` |
| [`Klassenaufruf`](statements/kontrollfluss.md#klassenaufruf) | `<Klasse>.<methode>(<wert>)` |
| [`@->{ }<<`](statements/kontrollfluss.md#java-block) | `@->{ <java> }<<` |

## Bühne 2D

| Eintrag | Syntax |
| :--- | :--- |
| [`scene`](statements/buehne-2d.md#scene) | `scene <hintergrund> [with <übergang>]` |
| [`show`](statements/buehne-2d.md#show) | `show <tag> [<attribut>] [at <position>] [with <übergang>]` |
| [`hide`](statements/buehne-2d.md#hide) | `hide <tag> [with <übergang>]` |
| [`with`](statements/buehne-2d.md#with) | `with <übergang>` |
| [`pause`](statements/buehne-2d.md#pause) | `pause [hard\|<sekunden>]` |
| [`camera follow`](statements/buehne-2d.md#camera) | `camera follow <tag> [smooth <faktor>]` |
| [`camera clamp`](statements/buehne-2d.md#camera) | `camera clamp <x1> <y1> <x2> <y2>` |
| [`camera stop`](statements/buehne-2d.md#camera) | `camera stop` |
| [`shake`](statements/buehne-2d.md#shake) | `shake <ebene> [amp <pixel>] [dur <sekunden>]` |
| [`time_scale`](statements/buehne-2d.md#time_scale) | `time_scale <faktor>` |
| [`attach`](statements/buehne-2d.md#attach) | `attach <kind> to <eltern> [offset <x> <y>]` |
| [`ysort`](statements/buehne-2d.md#ysort) | `ysort true\|false` |
| [`anim_state`](statements/buehne-2d.md#anim_state) | `anim_state <tag> [idle <attribut>] [walk <attribut>] [jump <attribut>]` |
| [`spawn`](statements/buehne-2d.md#spawn) | `spawn <tag> <bild> [at <x> <y>]` |
| [`despawn`](statements/buehne-2d.md#despawn) | `despawn <tag>` |
| [`vfx`](statements/kontrollfluss.md#host-befehle) | `vfx.play("<effekt>")` |

## Bewegung

| Eintrag | Syntax |
| :--- | :--- |
| [`move`](statements/bewegung-und-physik.md#move) | `move <tag> [to\|rel] <x> <y> [duration <sekunden>] [ease <kurve>]` |
| [`move_by`](statements/bewegung-und-physik.md#move_by) | `move_by <tag> <dx> <dy> [duration <sekunden>] [ease <kurve>]` |
| [`move_path`](statements/bewegung-und-physik.md#move_path) | `move_path <tag> <x1> <y1> <x2> <y2> <x3> <y3> [duration <sekunden>] [ease <kurve>]` |
| [`rotate`](statements/bewegung-und-physik.md#rotate) | `rotate <tag> [to] <grad> [duration <sekunden>] [ease <kurve>]` |
| [`scale`](statements/bewegung-und-physik.md#scale) | `scale <tag> [to] <zoom> [duration <sekunden>] [ease <kurve>]` |
| [`wait_move`](statements/bewegung-und-physik.md#wait_move) | `wait_move <tag>` |
| [`on_tween_end`](statements/bewegung-und-physik.md#on_tween_end) | `on_tween_end <tag> jump\|call <label>` |
| [`wasd_init`](statements/bewegung-und-physik.md#wasd_init) | `wasd_init <tag> [speed <px/s>] [bounds <x1> <y1> <x2> <y2>]` |
| [`wasd_stop`](statements/bewegung-und-physik.md#wasd_stop) | `wasd_stop [<tag>]` |
| [`point_click_init`](statements/bewegung-und-physik.md#point_click_init) | `point_click_init <tag> [speed <px/s>] [bounds <x1> <y1> <x2> <y2>]` |
| [`patrol`](statements/bewegung-und-physik.md#patrol) | `patrol <tag> between <x1> <y1> <x2> <y2> [speed <px/s>] [loop true\|false]` |
| [`follow`](statements/bewegung-und-physik.md#follow) | `follow <tag> target <ziel> [speed <px/s>] [stop_radius <pixel>] [resume_radius <pixel>]` |

## Physik und Kollision 2D

| Eintrag | Syntax |
| :--- | :--- |
| [`physics_init`](statements/bewegung-und-physik.md#physics_init) | `physics_init <tag> [gravity <px/s²>] [jump_force <px/s>] [ground_y <y>]` |
| [`physics_stop`](statements/bewegung-und-physik.md#physics_stop) | `physics_stop [<tag>]` |
| [`solid_platform`](statements/bewegung-und-physik.md#solid_platform) | `solid_platform <tag> [one_way]` |
| [`moving_platform`](statements/bewegung-und-physik.md#moving_platform) | `moving_platform <tag> between <x1> <y1> <x2> <y2> [speed <px/s>] [one_way]` |
| [`collider`](statements/bewegung-und-physik.md#collider) | `collider wall <id> <x> <y> <breite> <höhe>` |
| [`climb_zone`](statements/bewegung-und-physik.md#climb_zone) | `climb_zone <id> rect <x> <y> <breite> <höhe>` |
| [`surface_friction`](statements/bewegung-und-physik.md#surface_friction) | `surface_friction <id> rect <x> <y> <breite> <höhe> factor <faktor>` |
| [`impulse`](statements/bewegung-und-physik.md#impulse) | `impulse <tag> vx <x> vy <y>` |
| [`knockback`](statements/bewegung-und-physik.md#knockback) | `knockback <tag> vx <x> vy <y> [invuln <sekunden>]` |
| [`attract`](statements/bewegung-und-physik.md#attract) | `attract <tag> target <ziel> [radius <pixel>] [speed <px/s>]` |
| [`hitbox`](statements/bewegung-und-physik.md#hitbox) | `hitbox <tag> circle <radius>` |
| [`collision_mask`](statements/bewegung-und-physik.md#collision_mask) | `collision_mask <tag> <schicht> [collides_with <schicht>]` |
| [`on_collide`](statements/bewegung-und-physik.md#on_collide) | `on_collide <tagA> <tagB> jump <label>` |
| [`on_overlap`](statements/bewegung-und-physik.md#on_overlap) | `on_overlap <tagA> <tagB> enter\|stay\|exit <label>` |
| [`trigger_zone`](statements/bewegung-und-physik.md#trigger_zone) | `trigger_zone <id> rect <x> <y> <breite> <höhe> call\|jump <label>` |
| [`on_interact`](statements/bewegung-und-physik.md#on_interact) | `on_interact <tag> <abstand> jump\|call <label>` |

## Bühne 3D

| Eintrag | Syntax |
| :--- | :--- |
| [`object3d`](statements/buehne-3d.md#object3d) | `object3d <name>:` |
| [`room3d`](statements/buehne-3d.md#room3d) | `room3d <name>:` |
| [`scene3d`](statements/buehne-3d.md#scene3d) | `scene3d <raum>` |
| [`spawn3d`](statements/buehne-3d.md#spawn3d) | `spawn3d [<id>] <objekt> at <x> <y> <z>` |
| [`despawn3d`](statements/buehne-3d.md#despawn3d) | `despawn3d <id>` |
| [`set3d`](statements/buehne-3d.md#set3d) | `set3d <id> position <x> <y> <z> [duration <sekunden>]` |
| [`camera3d`](statements/buehne-3d.md#camera3d) | `camera3d move\|look_at <x> <y> <z> [duration <sekunden>]` |
| [`wasd3d_init`](statements/buehne-3d.md#wasd3d_init) | `wasd3d_init [speed <m/s>] [fov <grad>]` |
| [`explore3d`](statements/buehne-3d.md#explore3d) | `explore3d [first\|third\|off]` |
| [`zone3d`](statements/buehne-3d.md#zone3d) | `zone3d <id> at <x> <y> <z> size <breite> <höhe> <tiefe> jump <label>` |
| [`fog3d`](statements/buehne-3d.md#fog3d) | `fog3d "<#rrggbb>" [density <dichte>] [falloff <wert>]` |
| [`material3d`](statements/buehne-3d.md#material3d) | `material3d <id> tint "<#rrggbb>" [roughness <wert>] [metallic <wert>]` |
| [`light3d`](statements/buehne-3d.md#light3d) | `light3d <id> at <x> <y> <z> [color "<#rrggbb>"] [strength <wert>] [range <wert>]` |
| [`sun3d`](statements/buehne-3d.md#sun3d) | `sun3d [direction <x> <y> <z>] [color "<#rrggbb>"] [strength <wert>] [shadows on\|off] [ambient "<#rrggbb>"]` |
| [`sky3d`](statements/buehne-3d.md#sky3d) | `sky3d ["<#rrggbb>"] [texture "<bild>"]` |
| [`bloom3d`](statements/buehne-3d.md#bloom3d) | `bloom3d on\|off` |
| [`hide3d`](statements/buehne-3d.md#hide3d) | `hide3d` |

## Audio

| Eintrag | Syntax |
| :--- | :--- |
| [`play`](statements/audio.md#play) | `play <kanal> "<datei>" [loop\|noloop] [fadein <sekunden>] [volume <wert>]` |
| [`queue`](statements/audio.md#queue) | `queue <kanal> "<datei>"` |
| [`stop`](statements/audio.md#stop) | `stop <kanal>\|all [fadeout <sekunden>]` |
| [`voice`](statements/audio.md#voice) | `voice "<datei>"` |
| [`music_graph`](statements/audio.md#music_graph) | `music_graph <name>:` |
| [`state`](statements/audio.md#state) | `state <name>:` |
| [`transition`](statements/audio.md#transition) | `transition <von> -> <nach> [on <auslöser>]` |
| [`stinger`](statements/audio.md#stinger) | `stinger <name> ["<datei>"]` |
| [`dsp_bus`](statements/audio.md#dsp_bus) | `dsp_bus <name> [-> <elternbus>]` |
| [`dsp_node`](statements/audio.md#dsp_node) | `dsp_node <art> <name>` |
| [`audio_zone`](statements/audio.md#audio_zone) | `audio_zone <name>:` |

## Eingabe, Körper, Kacheln und Verhalten

Diese Blöcke wirken nicht alle direkt im Spiel. Was wirklich läuft, steht [im Kapitel dazu](statements/eingabe-koerper-tilemap.md#was-im-spiel-wirklich-läuft).

| Eintrag | Syntax |
| :--- | :--- |
| [`input_set`](statements/eingabe-koerper-tilemap.md#input_set) | `input_set <Name> [extends <Eltern>]:` |
| [`action`](statements/eingabe-koerper-tilemap.md#action-analog-und-digital) | `action <name> = <steuer-id>` |
| [`combo`](statements/eingabe-koerper-tilemap.md#combo) | `combo <Name>:` |
| [`trigger_profile`](statements/eingabe-koerper-tilemap.md#trigger_profile) | `trigger_profile <Name>:` |
| [`body`](statements/eingabe-koerper-tilemap.md#body) | `body <Name>` |
| [`@Rigidbody`](statements/eingabe-koerper-tilemap.md#rigidbody) | `@Rigidbody(mass=<zahl>)` |
| [`@BoxCollider`](statements/eingabe-koerper-tilemap.md#boxcollider-spherecollider-und-capsulecollider) | `@BoxCollider(size=[<x>, <y>, <z>])` |
| [`@SphereCollider`](statements/eingabe-koerper-tilemap.md#boxcollider-spherecollider-und-capsulecollider) | `@SphereCollider(radius=<zahl>)` |
| [`@CapsuleCollider`](statements/eingabe-koerper-tilemap.md#boxcollider-spherecollider-und-capsulecollider) | `@CapsuleCollider(radius=<zahl>, height=<zahl>)` |
| [`@Trigger`](statements/eingabe-koerper-tilemap.md#trigger) | `@Trigger` |
| [`tilemap`](statements/eingabe-koerper-tilemap.md#tilemap) | `tilemap <Name>` |
| [`@tilemap`](statements/eingabe-koerper-tilemap.md#tilemap-1) | `@tilemap(width=<zahl>, height=<zahl>, tileSize=<zahl>)` |
| [`@layer`](statements/eingabe-koerper-tilemap.md#layer) | `@layer(name="<ebene>")` |
| [`@autotile`](statements/eingabe-koerper-tilemap.md#autotile) | `@autotile(layer="<ebene>", rule="blob47")` |
| [`behavior`](statements/eingabe-koerper-tilemap.md#behavior) | `behavior <Name> {` |

## Kernsprache

Die Kernsprache läuft nicht mit der Geschichte mit. Du rufst sie aus Java auf, siehe [Einordnung](statements/kernsprache.md#zuerst-lesen-was-wird-wo-ausgeführt).

| Eintrag | Syntax |
| :--- | :--- |
| [`module`](statements/kernsprache.md#module) | `module <name>` |
| [`import`](statements/kernsprache.md#import) | `import <modul> [as <alias>]` |
| [`from`](statements/kernsprache.md#import) | `from <modul> import <name> [as <alias>]` |
| [`export`](statements/kernsprache.md#export) | `export <name>` |
| [`pub use`](statements/kernsprache.md#pub-use) | `pub use <modul>::<name>` |
| [`let`](statements/kernsprache.md#let) | `let <name>[: <Typ>] = <ausdruck>` |
| [`var`](statements/kernsprache.md#var) | `var <name>[: <Typ>] = <ausdruck>` |
| [`def`](statements/kernsprache.md#def) | `def <name>(<parameter>: <Typ>) -> <Typ> = <ausdruck>` |
| [`async def`](statements/kernsprache.md#async-def) | `async def <name>(<parameter>) -> <Typ>:` |
| [`gen fn`](statements/kernsprache.md#gen-fn) | `gen fn <name>(<parameter>) -> <Typ>:` |
| [`record`](statements/kernsprache.md#record) | `record <Name>(<feld>: <Typ>)` |
| [`struct`](statements/kernsprache.md#struct) | `struct <Name>(<feld>: <Typ>)` |
| [`enum`](statements/kernsprache.md#enum) | `[sealed] enum <Name>:` |
| [`trait`](statements/kernsprache.md#trait) | `trait <Name>:` |
| [`impl`](statements/kernsprache.md#impl) | `impl <Trait> for <Typ>:` |
| [`extend`](statements/kernsprache.md#extend) | `extend <Typ>:` |
| [`typealias`](statements/kernsprache.md#typealias) | `typealias <Name> = <Typ>` |
| [`newtype`](statements/kernsprache.md#newtype) | `newtype <Name> = <Typ>` |
| [`defmacro`](statements/kernsprache.md#defmacro) | `defmacro <name>(<parameter>):` |
| [`if`](statements/kernsprache.md#if) | `if <bedingung>:` |
| [`while`](statements/kernsprache.md#while) | `while <bedingung>:` |
| [`return`](statements/kernsprache.md#return) | `return [<ausdruck>]` |
| [`yield`](statements/kernsprache.md#yield) | `yield <ausdruck>` |
| [`requires`](statements/kernsprache.md#requires) | `requires <bedingung>` |
| [`ensures`](statements/kernsprache.md#ensures) | `ensures <bedingung>` |
| [`await`](statements/kernsprache.md#await) | `let <name> = await <ausdruck>` |
| [`task_scope`](statements/kernsprache.md#task_scope) | `task_scope <name>:` |
| [`select`](statements/kernsprache.md#select) | `select:` |
| [`match`](statements/kernsprache.md#match) | `match <ausdruck>:` |
| [`Lambda`](statements/kernsprache.md#x--ausdruck) | `(<a>, <b>) => <ausdruck>` |
| [`Annotationen`](statements/kernsprache.md#annotationen-und-effekte) | `@tailrec, @inline, @pure, @serializable, @deprecated, @hot, @async_iter, @trace, @derive` |

## Ausdrücke in Kürze

| Was | Schreibweise |
| :--- | :--- |
| Rechnen | `+`, `-`, `*`, `/`, `%` |
| Vergleichen | `==`, `!=`, `<`, `<=`, `>`, `>=`, `x in 1..5`, `x between 1 and 5` |
| Verknüpfen | `and` oder `&&`, `or` oder `\|\|`, `not` oder `!` |
| Auswählen | `bedingung ? a : b` |
| Liste und Map | `[1, 2]`, `{"name": "Mia"}` |
| Bereich | `0..3` ergibt 0, 1, 2. `0..=3` ergibt 0, 1, 2, 3 |
| Zugriff | `liste[0]`, `liste[-2:]`, `map["name"]`, `liste.get?(5)` |
| Rechnen mit `Math` | `Math.max(a, b)`, `Math.random()` |
| Schalter | `flag("name")` |

Details: [Ausdrücke in der Spezifikation](vjava-specification.md#ausdrücke-der-geschichte), [Methoden](functions/ausdruecke-und-methoden.md), [eingebaute Objekte](functions/eingebaute-objekte.md), [Funktionen der Kernsprache](functions/kernsprache-builtins.md).

## Kleinstes Spiel

```vjava
define mia = Character("Mia", color="#58a6ff")
default mut = 0

label start:
    mia "Gehst du in den Wald?"
    menu "Was tust du?":
        "Ja":
            $ mut += 1
            jump wald
        "Nein":
            jump ende

label wald:
    mia "Mutig! Dein Mut ist jetzt [mut]."
    jump ende

label ende:
    "Ende."
    return
```
