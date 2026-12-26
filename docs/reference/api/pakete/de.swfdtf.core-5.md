# `de.swfdtf.core`: PrecisionQualifierInjector.Result bis StreamControlBackchannel.ClientSender

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PrecisionQualifierInjector.Result`

```text
static final record PrecisionQualifierInjector.Result
```

Ergebnis der Injektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext mit injizierten Präzisionsangaben |
| `fragment` | `boolean` | `true` für Fragment-, `false` für Vertex-Shader |
| `defaultFloatPrecision` | `String` | ergänzte Standardpräzision für `float` (leer, wenn nichts ergänzt wurde) |
| `highpVaryings` | `List<String>` | als `highp` markierte Varyings |
| `mediumpVaryings` | `List<String>` | als `mediump` markierte Varyings |
| `highpUniforms` | `List<String>` | als `highp` markierte Uniforms |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String source, boolean fragment, String defaultFloatPrecision, List<String> highpVaryings, List<String> mediumpVaryings, List<String> highpUniforms)` | Erzeugt unveränderliche Kopien der Listen. | `source`<br>`fragment`<br>`defaultFloatPrecision`<br>`highpVaryings`<br>`mediumpVaryings`<br>`highpUniforms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `boolean fragment()` | – | – | – | – |
| `String defaultFloatPrecision()` | – | – | – | – |
| `List<String> highpVaryings()` | – | – | – | – |
| `List<String> mediumpVaryings()` | – | – | – | – |
| `List<String> highpUniforms()` | – | – | – | – |

## `PrefabLibrary`

```text
final class PrefabLibrary
```

Registry der `PrefabTemplate`s mit Auflösung der Variant-Inheritance (`#1705`). `put(PrefabTemplate)` prüft, dass die Basis existiert, dass die Vererbungskette nicht in einen Zyklus läuft und dass jedes Delta einen vorhandenen Knoten der aufgelösten Basis überschreibt. Eine Änderung eines Basiswerts wirkt beim nächsten `resolve(String)` auf alle Varianten und Instanzen, die diesen Wert nicht selbst überschrieben haben. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrefabLibrary()` | Erzeugt eine leere Bibliothek. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(PrefabTemplate template)` | Legt ein Template an oder ersetzt es. | `template`: Template | – | `NullPointerException`: wenn `template` `null` ist<br>`IllegalArgumentException`: wenn die Basis fehlt, ein Zyklus entsteht oder ein Delta einen unbekannten Knoten betrifft |
| `PrefabTemplate get(String id)` | Liefert ein registriertes Template. | `id`: Template-ID | Template | `IllegalArgumentException`: wenn das Template unbekannt ist |
| `Map<String, Map<String, String>> resolve(String id)` | Löst ein Template über seine gesamte Vererbungskette auf. | `id`: Template-ID | Knotenname zu Eigenschaften (unveränderlich) | `IllegalArgumentException`: wenn das Template unbekannt ist |
| `Map<String, Map<String, String>> resolveInstance(String templateId, Map<String, Map<String, String>> instanceOverrides)` | Löst eine Instanz auf: zuerst das Template, danach die Instanz-Overrides (sie gewinnen). Ein Instanz-Override bleibt auch dann erhalten, wenn sein Wert dem späteren Basiswert entspricht, weil er als eigener Eintrag gespeichert wird. | `templateId`: Template-ID<br>`instanceOverrides`: Instanz-Deltas je Knotenname | Knotenname zu Eigenschaften (unveränderlich) | `IllegalArgumentException`: wenn das Template unbekannt ist oder ein Delta einen unbekannten Knoten betrifft |

## `PrefabTemplate`

```text
final record PrefabTemplate
```

Vererbbares 3D-Raumgruppen-Template mit Property-Deltas (`#1705`). Ein Template ist entweder eine Basis (mit `Node`-Liste, z. B. Laterne, Punktlicht, Partikel und Collider) oder eine Variante (`baseId()` gesetzt). Eine Variante enthält keine eigenen Knoten, sondern nur `overrides()`: Eigenschaftswerte je Knotenname, die den geerbten Wert der Basis überschreiben. Die Auflösung läuft über `PrefabLibrary#resolve(String)`. Ein explizit gesetzter Wert bleibt auch dann erhalten, wenn er zufällig dem Basiswert entspricht, weil er als Eintrag im Delta-Map steht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Template-ID |
| `baseId` | `String` | ID des Basis-Templates oder `null` für eine Basis |
| `nodes` | `List<PrefabTemplate.Node>` | Knoten einer Basis (leer bei Varianten) |
| `overrides` | `Map<String, Map<String, String>>` | Eigenschafts-Deltas je Knotenname (nur bei Varianten sinnvoll) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrefabTemplate(String id, String baseId, List<PrefabTemplate.Node> nodes, Map<String, Map<String, String>> overrides)` | Kopiert alle Listen und Maps unveränderlich. | `id`: Template-ID<br>`baseId`: Basis-ID oder `null`<br>`nodes`: Knoten<br>`overrides`: Deltas je Knotenname | `NullPointerException`: wenn `id`, `nodes` oder `overrides` `null` sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PrefabTemplate base(String id, List<PrefabTemplate.Node> nodes)` | Erzeugt eine Basis-Vorlage ohne Vererbung. | `id`: Template-ID<br>`nodes`: Knoten | neue Basis | – |
| `static PrefabTemplate variant(String id, String baseId, Map<String, Map<String, String>> overrides)` | Erzeugt eine Variante mit Property-Deltas. | `id`: Template-ID<br>`baseId`: ID der Basis oder der Eltern-Variante<br>`overrides`: Deltas je Knotenname | neue Variante | – |
| `String toJson()` | Serialisiert das Template als JSON. | – | JSON-Text | – |
| `static PrefabTemplate fromJson(String json)` | Liest ein Template aus JSON. | `json`: JSON-Text | Template | `IllegalArgumentException`: wenn der Text kein gültiges Template beschreibt |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String baseId()` | – | – | – | – |
| `List<PrefabTemplate.Node> nodes()` | – | – | – | – |
| `Map<String, Map<String, String>> overrides()` | – | – | – | – |

## `PrefabTemplate.Node`

```text
static final record PrefabTemplate.Node
```

Ein Knoten des Templates mit seinen Eigenschaften (z. B. `color`, `intensity`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Knotenname innerhalb des Templates |
| `properties` | `Map<String, String>` | Eigenschaften als Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(String name, Map<String, String> properties)` | Kopiert die Eigenschaften unveränderlich. | `name`: Knotenname<br>`properties`: Eigenschaften | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |

## `PrivacyFilter`

```text
final class PrivacyFilter
```

Maskiert private Angaben in Log- und Fenstertexten während einer Studio-Übertragung (`#1385`). Ersetzt absolute Home-Verzeichnisse durch `<workspace>` (macOS, Linux und Windows), Werte hinter `token`, `secret`, `password` oder `api_key` durch `<redacted>` und `@spoiler`-Markierungen durch `<spoiler>`. Der Filter ist abschaltbar; ausgeschaltet gibt `apply` den Originaltext unverändert zurück.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORKSPACE` | `String` | `"<workspace>"` | Ersatz für das Home-Verzeichnis. |
| `REDACTED` | `String` | `"<redacted>"` | Ersatz für geheime Werte. |
| `SPOILER` | `String` | `"<spoiler>"` | Ersatz für `@spoiler`-Labels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PrivacyFilter(String homeDirectory)` | Erzeugt einen ausgeschalteten Filter für das angegebene Home-Verzeichnis. | `homeDirectory`: exakter Home-Pfad, der zusätzlich ersetzt wird; `null` oder leer für keinen | – |
| `PrivacyFilter()` | Erzeugt einen ausgeschalteten Filter für das Home-Verzeichnis des Benutzers. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setEnabled(boolean on)` | Schaltet den Filter ein oder aus. | `on`: `true` zum Maskieren | – | – |
| `boolean isEnabled()` | Liefert, ob der Filter maskiert. | – | `true` wenn aktiv | – |
| `String apply(String text)` | Maskiert einen Text, wenn der Filter aktiv ist. | `text`: Originaltext, `null` bleibt `null` | maskierter oder unveränderter Text | – |

## `ProjectDescriptor`

```text
final class ProjectDescriptor
```

Gson-serializable metadata descriptor persisted as `project.vjava.json` in the root of every KAGAYAKI visual novel project.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"project.vjava.json"` | Standard file name of the project descriptor within a project directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectDescriptor()` | Creates a descriptor initialized with default settings (used by Gson during deserialization). | – | – |
| `ProjectDescriptor(String title, String version, String author, String renderMode, int logicalWidth, int logicalHeight, String entryLabel, String defaultLanguage, String dialogueMode, String windowTitle, String iconPath)` | Creates a fully specified `ProjectDescriptor`. | `title`: project title<br>`version`: semantic version string<br>`author`: author or studio name<br>`renderMode`: render mode (`"2D"` or `"3D"`)<br>`logicalWidth`: logical canvas width<br>`logicalHeight`: logical canvas height<br>`entryLabel`: initial `.vjava` label name<br>`defaultLanguage`: default translation language code<br>`dialogueMode`: default dialogue presentation mode (`"ADV"`, `"NVL"`, or `"BUBBLE"`)<br>`windowTitle`: window title override<br>`iconPath`: relative path to window icon asset | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectDescriptor createDefault(String title)` | Creates a default `ProjectDescriptor` for a newly created project. | `title`: project title (falls back to `"Untitled KAGAYAKI Project"` if null or blank) | initialized project descriptor | – |
| `static ProjectDescriptor load(Path projectDir)` | Loads and validates `project.vjava.json` from the specified project directory. | `projectDir`: root directory containing `project.vjava.json` | deserialized and normalized `ProjectDescriptor` | `IOException`: if the file does not exist, cannot be read, or contains invalid JSON |
| `static ProjectDescriptor parseJson(String json)` | Deserializes and normalizes a `ProjectDescriptor` from a UTF-8 JSON string. | `json`: JSON representation of `project.vjava.json` | parsed and normalized `ProjectDescriptor` | `IOException`: if `json` is empty or malformed |
| `static void save(Path projectDir, ProjectDescriptor descriptor)` | Saves the specified `ProjectDescriptor` as formatted JSON to `projectDir/project.vjava.json`. | `projectDir`: root directory of the project<br>`descriptor`: descriptor instance to serialize | – | `IOException`: if creating directories or writing the file fails |
| `void normalizeDefaults()` | Ensures all optional or invalid fields fall back to safe project defaults. | – | – | – |
| `String getTitle()` | Returns the project title. | – | project title | – |
| `void setTitle(String title)` | Sets the project title. | `title`: project title | – | – |
| `String getVersion()` | Returns the project version string. | – | project version | – |
| `void setVersion(String version)` | Sets the project version string. | `version`: project version | – | – |
| `String getAuthor()` | Returns the project author name. | – | author name | – |
| `void setAuthor(String author)` | Sets the project author name. | `author`: author name | – | – |
| `String getRenderMode()` | Returns the configured render mode (`"2D"` or `"3D"`). | – | render mode string | – |
| `void setRenderMode(String renderMode)` | Sets the render mode (`"2D"` or `"3D"`). | `renderMode`: render mode string | – | – |
| `int getLogicalWidth()` | Returns the logical canvas width. | – | logical width in pixels | – |
| `void setLogicalWidth(int logicalWidth)` | Sets the logical canvas width. | `logicalWidth`: logical width in pixels | – | – |
| `int getLogicalHeight()` | Returns the logical canvas height. | – | logical height in pixels | – |
| `void setLogicalHeight(int logicalHeight)` | Sets the logical canvas height. | `logicalHeight`: logical height in pixels | – | – |
| `String getEntryLabel()` | Returns the initial entry label in `.vjava` scripts. | – | entry label name | – |
| `void setEntryLabel(String entryLabel)` | Sets the initial entry label in `.vjava` scripts. | `entryLabel`: entry label name | – | – |
| `String getDefaultLanguage()` | Returns the default language identifier. | – | default language | – |
| `void setDefaultLanguage(String defaultLanguage)` | Sets the default language identifier. | `defaultLanguage`: default language | – | – |
| `String getDialogueMode()` | Returns the default dialogue presentation mode (`"ADV"`, `"NVL"`, or `"BUBBLE"`). | – | dialogue mode | – |
| `void setDialogueMode(String dialogueMode)` | Sets the default dialogue presentation mode. | `dialogueMode`: dialogue mode | – | – |
| `String getWindowTitle()` | Returns the game window title. | – | window title | – |
| `void setWindowTitle(String windowTitle)` | Sets the game window title. | `windowTitle`: window title | – | – |
| `String getIconPath()` | Returns the relative path to the window icon image. | – | icon asset path | – |
| `void setIconPath(String iconPath)` | Sets the relative path to the window icon image. | `iconPath`: icon asset path | – | – |
| `String getVpakEncryptionKey()` | Returns the optional encryption key used for AES-CTR `.vpak` packaging. | – | encryption key string (empty when unencrypted) | – |
| `void setVpakEncryptionKey(String vpakEncryptionKey)` | Sets the optional encryption key used when exporting encrypted `.vpak` archives. | `vpakEncryptionKey`: encryption key string (empty or `null` to disable encryption) | – | – |
| `String getAccentColorHex()` | Returns optional project UI accent color hex override (`#0409`). | – | custom accent hex string or empty when default Dark Slate accent applies | – |
| `void setAccentColorHex(String accentColorHex)` | Sets optional project UI accent color hex override (`#0409`). | `accentColorHex`: hex color string (empty or null restores default) | – | – |
| `boolean isUseCustomMainMenuScreen()` | Returns whether a custom `.vjava` screen (such as `template_main_menu`) takes precedence over the built-in Dark Slate main menu (`#0341`). | – | `true` when custom `.vjava` main menu screen leads | – |
| `void setUseCustomMainMenuScreen(boolean useCustomMainMenuScreen)` | Sets whether a custom `.vjava` screen takes precedence over the built-in Dark Slate main menu (`#0341`). | `useCustomMainMenuScreen`: `true` to use custom `.vjava` main menu | – | – |
| `String getCustomMainMenuScreenName()` | Returns the custom `.vjava` main menu screen identifier (`"template_main_menu"` by default) used when `isUseCustomMainMenuScreen()` is `true` (`#0341`). | – | custom main menu screen name | – |
| `void setCustomMainMenuScreenName(String customMainMenuScreenName)` | Sets the custom `.vjava` main menu screen identifier (`#0341`). | `customMainMenuScreenName`: screen identifier (null/blank resets to `"template_main_menu"`) | – | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `boolean isJavaFullAccess()` | Ob eigene `.java`-Dateien ohne Sperre laufen duerfen (`"java": {"fullAccess": true}`). | – | ob die Sperre aufgehoben ist | – |
| `void setJavaFullAccess(boolean fullAccess)` | Setzt die Freischaltung fuer eigene Java-Klassen. | `fullAccess`: ob die Sperre aufgehoben ist | – | – |

## `ProjectResourceAudit`

```text
final class ProjectResourceAudit
```

Abhängigkeitsgraph und Audit verwaister Ressourcen vor Release-Builds (`#1789`). Wurzeln sind alle `.vjava`-Skripte sowie alle übrigen Textdateien außerhalb von `assets/` (z. B. `project.vjava.json`). Von dort wird rekursiv allen Zeichenketten gefolgt, die als Datei im Projekt existieren: relativ zum Projektwurzelverzeichnis oder zum Verzeichnis der referenzierenden Datei. Jede Datei unter `assets/`, die so nicht erreicht wird, gilt als verwaist. Die CLI `run(String[], PrintStream, PrintStream)` liefert Exit-Code `0` bei einem sauberen Projekt, `1` bei verwaisten Assets (Liste der Pfade auf der Standardausgabe) und `2` bei Ein-/Ausgabefehlern. Binärdateien wie `.glb` werden nicht geparst, nur als erreichbar oder verwaist gewertet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_CLEAN` | `int` | `0` | Exit-Code: kein verwaistes Asset. |
| `EXIT_ORPHANS` | `int` | `1` | Exit-Code: mindestens ein verwaistes Asset gefunden. |
| `EXIT_ERROR` | `int` | `2` | Exit-Code: Ein-/Ausgabe- oder Aufrufefehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectResourceAudit.Report analyze(Path projectRoot)` | Analysiert ein Projektverzeichnis. | `projectRoot`: Projektwurzel | Audit-Bericht | `IOException`: bei Lesefehlern |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt die CLI aus. | `args`: optional Projektverzeichnis (Standard: aktuelles Verzeichnis)<br>`out`: Standardausgabe für die Liste verwaister Pfade<br>`err`: Fehlerausgabe | Exit-Code `EXIT_CLEAN`, `EXIT_ORPHANS` oder `EXIT_ERROR` | – |
| `static void main(String[] args)` | Einstiegspunkt der CLI; beendet die JVM mit dem Exit-Code aus `run(String[], PrintStream, PrintStream)`. | `args`: Projektverzeichnis (optional) | – | – |

## `ProjectResourceAudit.Report`

```text
static final record ProjectResourceAudit.Report
```

Ergebnis einer Audit-Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetCount` | `int` | Anzahl der Dateien unter `assets/` |
| `reachableCount` | `int` | Anzahl der davon erreichbaren Dateien |
| `orphans` | `List<String>` | verwaiste Asset-Pfade relativ zur Projektwurzel, sortiert, mit `/` als Trenner |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int assetCount, int reachableCount, List<String> orphans)` | Erstellt einen unveränderlichen Bericht. | `assetCount`: Anzahl der Assets<br>`reachableCount`: Anzahl der erreichbaren Assets<br>`orphans`: verwaiste Pfade | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isClean()` | Gibt an, ob kein Asset verwaist ist. | – | `true` bei leerer Orphan-Liste | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int assetCount()` | – | – | – | – |
| `int reachableCount()` | – | – | – | – |
| `List<String> orphans()` | – | – | – | – |

## `PropertyCheck`

```text
final class PropertyCheck
```

Minimales, abhängigkeitsfreies Property-Based-Testing (`#3228`): seed-basierte Generatoren mit wachsender Größe und `forAll(long, int, Gen, Predicate)`, das bei einem Fehlschlag Seed, Versuch und Gegenbeispiel meldet (reproduzierbar mit demselben Seed). Ersetzt `jqwik`, ohne eine Bibliothek einzubinden; Shrinking erfolgt nur über die Größe (frühe Versuche sind klein).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> int forAll(long seed, int tries, PropertyCheck.Gen<T> gen, Predicate<? super T> property)` | Prüft eine Eigenschaft für `tries` erzeugte Werte; die Größe wächst linear von 0 bis `100`. | `seed`: Seed<br>`tries`: Anzahl Versuche (&gt; 0)<br>`gen`: Generator<br>`property`: Eigenschaft (`false` oder Ausnahme = verletzt) | Anzahl bestandener Versuche (`== tries`) | `PropertyFailure`: beim ersten Gegenbeispiel |
| `static PropertyCheck.Gen<Integer> ints(int min, int max)` | Ganzzahlen inkl. Randwerte. | `min`: Minimum (inklusive)<br>`max`: Maximum (inklusive) | Generator | – |
| `static PropertyCheck.Gen<Long> longs()` | Beliebige `long`s mit Randwerten. | – | Generator | – |
| `static PropertyCheck.Gen<Double> finiteDoubles()` | Endliche `double`s inkl. `-0.0`, Subnormalen und Extremwerten. | – | Generator | – |
| `static PropertyCheck.Gen<Boolean> booleans()` | Wahrheitswerte. | – | Generator | – |
| `static PropertyCheck.Gen<String> strings()` | Unicode-Zeichenketten (ASCII, Umlaute, Steuerzeichen, CJK, Emoji als Surrogatpaare) mit Länge bis `size`. | – | Generator | – |
| `static <T> PropertyCheck.Gen<List<T>> listOf(PropertyCheck.Gen<? extends T> element, int maxLength)` | Listen mit Länge bis `min(size, maxLength)`. | `element`: Elementgenerator<br>`maxLength`: Maximallänge | Generator | – |
| `static <K, V> PropertyCheck.Gen<Map<K, V>> mapOf(PropertyCheck.Gen<? extends K> key, PropertyCheck.Gen<? extends V> value, int maxEntries)` | Maps mit eindeutigen Schlüsseln und Größe bis `min(size, maxEntries)`. | `key`: Schlüsselgenerator<br>`value`: Wertgenerator<br>`maxEntries`: Maximalgröße | Generator (Einfügereihenfolge bleibt erhalten) | – |
| `static <T> PropertyCheck.Gen<T> oneOf(PropertyCheck.Gen<? extends T>... gens)` | Wählt gleichverteilt einen der Generatoren. | `gens`: Generatoren | Generator | – |
| `static <T> PropertyCheck.Gen<T> nullable(PropertyCheck.Gen<T> gen, int oneIn)` | Generator, der mit Wahrscheinlichkeit 1/`oneIn` `null` liefert. | `gen`: Generator<br>`oneIn`: Kehrwert der `null`-Wahrscheinlichkeit | Generator | – |

## `PropertyCheck.Gen`

```text
static interface PropertyCheck.Gen<T>
```

Generator für Werte vom Typ `T`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `T generate(SplittableRandom random, int size)` | Erzeugt einen Wert. | `random`: Zufallsquelle (deterministisch aus dem Seed)<br>`size`: aktuelle Größe (`0..maxSize`), steuert Länge und Tiefe | Wert | – |
| `<R> PropertyCheck.Gen<R> map(Function<? super T, ? extends R> mapper)` | Bildet erzeugte Werte ab. | `mapper`: Abbildung | abgeleiteter Generator | – |

## `PropertyCheck.PropertyFailure`

```text
static final class PropertyCheck.PropertyFailure extends AssertionError
```

Gegenbeispiel einer verletzten Eigenschaft.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PropertyFailure(long seed, int attempt, Object counterexample, Throwable cause)` | Erzeugt den Fehler. | `seed`: Seed des Laufs<br>`attempt`: Versuch (0-basiert)<br>`counterexample`: Gegenbeispiel<br>`cause`: Ausnahme der Eigenschaft oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long seed()` | Seed zum Reproduzieren. | – | Seed | – |
| `int attempt()` | Fehlgeschlagener Versuch. | – | Versuch (0-basiert) | – |
| `Object counterexample()` | Gegenbeispiel. | – | Wert | – |

## `PropertyShrinker`

```text
final class PropertyShrinker
```

Schrumpft Gegenbeispiele von Listen-Eigenschaften (`#1163`), die `PropertyCheck` erzeugt hat.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> List<T> shrinkList(List<T> failing, Predicate<? super List<T>> holds)` | Entfernt einzelne Elemente, solange die Eigenschaft weiterhin verletzt ist. Das Ergebnis ist lokal minimal: das Entfernen eines beliebigen Elements macht die Eigenschaft wieder wahr. | `failing`: Gegenbeispiel, für das `holds` `false` liefert<br>`holds`: Eigenschaft; `true` bedeutet erfüllt | kleinstes lokal minimales, weiterhin verletzendes Gegenbeispiel | – |

## `QualityPreset`

```text
final record QualityPreset
```

Automatische Qualitätsvoreinstellung (`#5541`): Auflösung, Partikeldichte und Nachbearbeitung als Startwerte je `DeviceTierClassifier.Tier`. Der Spieler kann jeden Wert mit `withOverrides(Double, Integer, Boolean)` überschreiben; nicht gesetzte Werte bleiben erhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `resolutionScale` | `double` | Anteil der Fensterauflösung für die Szenen-Pässe, `0.25..1.0` |
| `particleDensityPercent` | `int` | Anteil der maximalen Partikelzahl in Prozent, `0..100` |
| `postProcessing` | `boolean` | `true`, wenn die Nachbearbeitung läuft |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QualityPreset(double resolutionScale, int particleDensityPercent, boolean postProcessing)` | Prüft die Wertebereiche. | `resolutionScale`<br>`particleDensityPercent`<br>`postProcessing` | `IllegalArgumentException`: bei Auflösung außerhalb von `0.25..1.0` oder Dichte außerhalb von `0..100` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityPreset forTier(DeviceTierClassifier.Tier tier)` | Liefert die Startwerte einer Geräteklasse. | `tier`: Leistungsklasse | Voreinstellung | – |
| `int particleCount(int maxParticles)` | Liefert die Partikelobergrenze, die diese Voreinstellung bei gegebenem Maximum zulässt. | `maxParticles`: Partikelzahl bei 100 % Dichte | gerundete Partikelzahl, mindestens `0` | – |
| `QualityPreset withOverrides(Double scale, Integer densityPct, Boolean postProcess)` | Liefert eine Kopie mit den gesetzten Überschreibungen; `null` lässt den Startwert stehen. | `scale`: neue Auflösung oder `null`<br>`densityPct`: neue Partikeldichte in Prozent oder `null`<br>`postProcess`: neue Nachbearbeitung oder `null` | überschriebene Voreinstellung | `IllegalArgumentException`: bei ungültigen Werten (siehe Konstruktor) |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double resolutionScale()` | – | – | – | – |
| `int particleDensityPercent()` | – | – | – | – |
| `boolean postProcessing()` | – | – | – | – |

## `RadixSorter`

```text
final class RadixSorter
```

Stabiler LSD-Radix-Sort für vorzeichenlose 64-Bit-Schlüssel mit Nutzlast (`#1751`). Die Sortierung läuft über acht Byte-Pässe, niederwertigstes Byte zuerst, und ist damit unsigniert aufsteigend (`Long#compareUnsigned(long, long)`). Pässe, bei denen alle Schlüssel dasselbe Byte haben, werden übersprungen. Alle Puffer werden im Konstruktor angelegt, `sort(long[], int[], int)` allokiert nichts. Nicht thread-sicher; eine Instanz pro Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadixSorter(int capacity)` | Erzeugt einen Sorter mit vorallokierten Puffern. | `capacity`: größte Anzahl Schlüssel, die `sort(long[], int[], int)` verarbeitet | `IllegalArgumentException`: wenn `capacity` negativ ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void sort(long[] keys, int[] payload, int count)` | Sortiert die ersten `count` Schlüssel aufsteigend (unsigniert) und ordnet die Nutzlast mit. | `keys`: Schlüssel, werden in place sortiert<br>`payload`: Nutzlast je Schlüssel, wird mitsortiert<br>`count`: Anzahl zu sortierender Einträge | – | `NullPointerException`: wenn ein Array `null` ist<br>`IllegalArgumentException`: wenn `count` außerhalb der Arrays oder der Kapazität liegt |

## `RenderBackendSwitcher`

```text
final class RenderBackendSwitcher
```

Wechselt das `RenderDevice` einer laufenden Szene ohne Neustart (`#5613`, Prototyp). Alle über den Umschalter erzeugten Targets werden auf dem neuen Gerät neu aufgebaut und ihr Inhalt übernommen. Der Szenenzustand selbst liegt außerhalb des Geräts und bleibt unberührt. Ein Vulkan-Backend gibt es noch nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderBackendSwitcher(RenderDevice initial, Consumer<RenderDevice> release)` | Erzeugt den Umschalter. | `initial`: erstes Gerät<br>`release`: gibt die nativen Ressourcen eines abgelösten Geräts frei | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RenderDevice device()` | Aktives Gerät. | – | Gerät | – |
| `void createTarget(String name, int width, int height, RenderTargetFormat format)` | Legt ein benanntes Target an. | `name`: Name<br>`width`: Breite<br>`height`: Höhe<br>`format`: Format | – | – |
| `RenderTarget target(String name)` | Liefert das aktuelle Target; nach einem Wechsel ist es ein neues Objekt. | `name`: Name | Target | `IllegalArgumentException`: bei unbekanntem Namen |
| `void submit(String name, RenderCommandBuffer commands)` | Führt Befehle auf einem benannten Target aus. | `name`: Target<br>`commands`: Befehle | – | – |
| `void switchTo(Supplier<? extends RenderDevice> factory)` | Wechselt das Gerät. Scheitert der Aufbau, bleibt das alte Gerät unverändert aktiv. | `factory`: erzeugt das neue Gerät | – | – |

## `RenderBlendMode`

```text
final enum RenderBlendMode
```

Mischmodus für Zeichenbefehle eines `RenderCommandBuffer` (`#5423`). Alle Farben gelten als vormultipliziert (Premultiplied Alpha), passend zu `RenderPipeline2D`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REPLACE` | Quelle ersetzt das Ziel. |
| `PREMULTIPLIED_ALPHA` | `dst = src + dst · (1 − srcA)`. |
| `ADDITIVE` | `dst = src + dst`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderBlendMode[] values()` | – | – | – | – |
| `static RenderBlendMode valueOf(String name)` | – | `name` | – | – |

## `RenderBudgetProfile`

```text
final enum RenderBudgetProfile
```

Gebündelte Render-Budgets für Zielgerätklassen (`#1791`): Cluster-Gitter, Volumetric-Samples, Shadow-Cascades, LOD-Bias und Auflösungsfaktor der Render-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HANDHELD` | Mobile bzw. Handheld-Geräte: kleinste Budgets, stärkerer LOD-Bias. |
| `LAPTOP` | Notebooks: mittlere Budgets. |
| `DESKTOP_ULTRA` | Leistungsstarke Desktop-Systeme: volle Budgets ohne LOD-Bias. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderBudgetProfile[] values()` | – | – | – | – |
| `static RenderBudgetProfile valueOf(String name)` | – | `name` | – | – |
| `int clusterTilesX()` | Anzahl Cluster-Kacheln in X-Richtung. | – | Kacheln X | – |
| `int clusterTilesY()` | Anzahl Cluster-Kacheln in Y-Richtung. | – | Kacheln Y | – |
| `int clusterDepthSlices()` | Anzahl Tiefenscheiben der Cluster. | – | Tiefenscheiben | – |
| `int volumetricSamples()` | Stichprobenanzahl für Volumetric-Fog bzw. Volumetric-Licht. | – | Samples je Strahl | – |
| `int shadowCascades()` | Anzahl der Schatten-Cascades. | – | Cascades | – |
| `float lodBias()` | LOD-Verschiebung; positive Werte wählen gröbere Detailstufen. | – | LOD-Bias | – |
| `double passResolutionScale()` | Faktor, mit dem die Auflösung aller Render-Pässe relativ zur Basisauflösung skaliert wird. | – | Auflösungsfaktor im Bereich (0, 1\] | – |

## `RenderBudgetSwitcher`

```text
final class RenderBudgetSwitcher implements AutoCloseable
```

Wendet ein `RenderBudgetProfile` auf alle Render-Pass-Ziele gebündelt an (`#1791`). Ein Wechsel erzeugt zuerst alle geänderten Ziele neu und gibt danach nur die ersetzten Ziele frei. Schlägt die Erzeugung fehl, wird das bisherige Profil mit seinen Zielen beibehalten und die bereits neu erzeugten Ziele werden wieder freigegeben. Ziele, deren Größe sich nicht ändert, bleiben unverändert erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderBudgetSwitcher(List<RenderBudgetSwitcher.PassTarget> passes, RenderBudgetSwitcher.TargetAllocator allocator, RenderBudgetProfile initial)` | Erzeugt alle Ziele für das Startprofil. | `passes`: Render-Pass-Ziele<br>`allocator`: Ressourcen-Allokator<br>`initial`: Startprofil | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int apply(RenderBudgetProfile profile)` | Wendet ein Profil an. Geänderte Ziele werden neu erzeugt, unveränderte bleiben bestehen. | `profile`: Zielprofil | Anzahl der neu erzeugten Ziele | `IllegalStateException`: wenn die Erzeugung eines Ziels fehlschlägt; das bisherige Profil bleibt aktiv |
| `RenderBudgetProfile active()` | Liefert das aktive Profil. | – | aktives Profil | – |
| `int[] sizeOf(String pass)` | Liefert die aktuelle Größe eines Pass-Ziels. | `pass`: Pass-Name | Breite und Höhe in Pixeln, oder `null` bei unbekanntem Pass | – |
| `void close()` | Gibt alle aktiven Ziele frei. | – | – | – |

## `RenderBudgetSwitcher.PassTarget`

```text
static final record RenderBudgetSwitcher.PassTarget
```

Render-Pass-Ziel mit Basisauflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Pass-Name |
| `baseWidth` | `int` | Basisbreite in Pixeln |
| `baseHeight` | `int` | Basishöhe in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PassTarget(String name, int baseWidth, int baseHeight)` | Validiert Name und Basisgröße. | `name`<br>`baseWidth`<br>`baseHeight` | `IllegalArgumentException`: bei leerem Namen oder Größe kleiner 1 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int baseWidth()` | – | – | – | – |
| `int baseHeight()` | – | – | – | – |

## `RenderBudgetSwitcher.TargetAllocator`

```text
static interface RenderBudgetSwitcher.TargetAllocator
```

Erzeugt und gibt GPU-Ziele frei; die Implementierung ist für Tests austauschbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object create(String pass, int width, int height)` | Erzeugt ein Ziel. | `pass`: Pass-Name<br>`width`: Breite in Pixeln<br>`height`: Höhe in Pixeln | Handle des Ziels | – |
| `void release(Object handle)` | Gibt ein zuvor erzeugtes Ziel frei. | `handle`: Handle aus `create(String, int, int)` | – | – |

## `RenderCommandBuffer`

```text
final class RenderCommandBuffer
```

Backend-neutraler Befehlspuffer für `RenderDevice#submit(RenderCommandBuffer, RenderTarget)` (`#5423`). Engine-Code zeichnet ausschließlich über diesen Puffer; welches Backend (GL 3.3, GLES 3, WebGL 2) die Befehle ausführt, entscheidet allein das übergebene `RenderDevice`. Vertexpositionen liegen in normalisierten Gerätekoordinaten (`[-1, 1]`, y nach oben), Farben sind vormultipliziert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLOATS_PER_VERTEX` | `int` | `6` | Anzahl Floats pro Vertex: `x, y, r, g, b, a`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderCommandBuffer()` | Erzeugt einen leeren Befehlspuffer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RenderCommandBuffer clear(float r, float g, float b, float a)` | Zeichnet einen Clear-Befehl auf. | `r`: Rot<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha | dieser Puffer | – |
| `RenderCommandBuffer viewport(int x, int y, int width, int height)` | Zeichnet einen Viewport-Befehl auf. | `x`: linke Kante<br>`y`: untere Kante<br>`width`: Breite<br>`height`: Höhe | dieser Puffer | – |
| `RenderCommandBuffer scissor(int x, int y, int width, int height)` | Aktiviert den Scissor-Test für ein Rechteck. | `x`: linke Kante<br>`y`: untere Kante<br>`width`: Breite<br>`height`: Höhe | dieser Puffer | – |
| `RenderCommandBuffer disableScissor()` | Deaktiviert den Scissor-Test. | – | dieser Puffer | – |
| `RenderCommandBuffer blend(RenderBlendMode mode)` | Setzt den Mischmodus. | `mode`: Mischmodus | dieser Puffer | – |
| `RenderCommandBuffer drawTriangles(float... vertices)` | Zeichnet Dreiecke auf. | `vertices`: Vertexdaten (`x, y, r, g, b, a` je Vertex) | dieser Puffer | – |
| `List<RenderCommandBuffer.Command> commands()` | Unveränderliche Sicht auf die aufgezeichneten Befehle. | – | Befehle in Aufzeichnungsreihenfolge | – |
| `void reset()` | Verwirft alle Befehle (Wiederverwendung pro Frame). | – | – | – |

## `RenderCommandBuffer.Blend`

```text
static final record RenderCommandBuffer.Blend implements RenderCommandBuffer.Command
```

Setzt den Mischmodus folgender Zeichenbefehle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `RenderBlendMode` | Mischmodus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blend(RenderBlendMode mode)` | – | `mode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `RenderBlendMode mode()` | – | – | – | – |

## `RenderCommandBuffer.Clear`

```text
static final record RenderCommandBuffer.Clear implements RenderCommandBuffer.Command
```

Löscht Viewport-/Scissor-unabhängig das gesamte Target mit einer Farbe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `r` | `float` | Rot |
| `g` | `float` | Grün |
| `b` | `float` | Blau |
| `a` | `float` | Alpha |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clear(float r, float g, float b, float a)` | – | `r`<br>`g`<br>`b`<br>`a` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |
| `float a()` | – | – | – | – |

## `RenderCommandBuffer.Command`

```text
static sealed interface RenderCommandBuffer.Command
```

Ein aufgezeichneter Befehl.

## `RenderCommandBuffer.DrawTriangles`

```text
static final record RenderCommandBuffer.DrawTriangles implements RenderCommandBuffer.Command
```

Zeichnet Dreiecke aus einer Vertexliste (`FLOATS_PER_VERTEX` Floats je Vertex).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertices` | `float[]` | Vertexdaten (Kopie) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DrawTriangles(float[] vertices)` | Validiert und kopiert die Vertexdaten. | `vertices`: Vertexdaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] vertices()` | Kopie der Vertexdaten. | – | Vertexdaten | – |
| `int triangleCount()` | Anzahl der Dreiecke. | – | Dreiecke | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `RenderCommandBuffer.Scissor`

```text
static final record RenderCommandBuffer.Scissor implements RenderCommandBuffer.Command
```

Aktiviert oder deaktiviert den Scissor-Test.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | ob der Test aktiv ist |
| `x` | `int` | linke Kante |
| `y` | `int` | untere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scissor(boolean enabled, int x, int y, int width, int height)` | – | `enabled`<br>`x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `RenderCommandBuffer.Viewport`

```text
static final record RenderCommandBuffer.Viewport implements RenderCommandBuffer.Command
```

Setzt den Viewport in Pixeln (Ursprung unten links).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | untere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `RenderDevice`

```text
interface RenderDevice
```

Render-Geräte-Abstraktion, die Engine-Code von einer konkreten Grafik-API entkoppelt (`#5423`). Engine-Systeme zeichnen über einen `RenderCommandBuffer` und übergeben ihn mit `submit(RenderCommandBuffer, RenderTarget)`; das Backend (`Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`) übersetzt in seinen Dialekt. Die mitgelieferten Backends führen headless auf dem `SoftwareRasterizer` aus und bilden dabei die Präzisions- und Formatunterschiede ihres Ziel-APIs nach; ein natives GPU-Backend implementiert dieselbe Schnittstelle.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | Name des Backends (z. B. `"GL33"`). | – | Backend-Name | – |
| `ShaderDialect shaderDialect()` | Shader-Dialekt dieses Backends. | – | Dialekt | – |
| `int maxTextureSize()` | Maximale Texturkantenlänge in Pixeln. | – | maximale Texturgröße | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | Gibt an, ob in ein Target dieses Formats gerendert werden kann. | `format`: Format | `true`, wenn das Format farbrenderbar ist | – |
| `RenderTarget createRenderTarget(int width, int height, RenderTargetFormat format)` | Erzeugt ein Render-Target. | `width`: Breite<br>`height`: Höhe<br>`format`: Format | neues Target | `IllegalArgumentException`: bei nicht unterstütztem Format oder ungültiger Größe |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | Führt einen Befehlspuffer auf einem Target aus. | `commands`: Befehle<br>`target`: Ziel (von diesem Gerät erzeugt) | – | – |
| `String translateShader(String body)` | Übersetzt einen backend-neutralen Shader-Rumpf in den Dialekt dieses Geräts. | `body`: Shader-Rumpf ohne `#version` | Quelltext im Dialekt | – |

## `RenderSnapshot`

```text
final class RenderSnapshot
```

Unveränderliche Sicht auf einen extrahierten 3D-Frame (`#1623`). Ein Snapshot liegt vollständig in einer `FrameLinearArena` (Off-Heap): ein Kopf mit Kamera-Matrizen und je Instanz ein Block aus Entity-ID, Mesh-ID, Material-ID und Modellmatrix (Spaltenhauptordnung). Die Simulation füllt ihn über den `Writer` des `RenderSnapshotBuffer`; der Render-Thread liest ihn nach `RenderSnapshotBuffer#acquire()` ausschließlich über die Getter dieser Klasse. Alle Getter sind absolute Pufferzugriffe ohne Heap-Allokation. Zur Diagnose von Data-Races trägt jeder Snapshot eine beim Veröffentlichen berechnete Prüfsumme über seinen gesamten Inhalt (`verifyChecksum()`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MATRIX_FLOATS` | `int` | `16` | Floats einer 4×4-Matrix. |
| `INSTANCE_BYTES` | `int` | `80` | Bytes je Instanz: Entity-ID (8), Mesh-ID (4), Material-ID (4), Modellmatrix (64). |
| `HEADER_BYTES` | `int` | `128` | Bytes des Kopfes: View- und Projektionsmatrix. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean verifyChecksum()` | Prüft die Prüfsumme gegen den aktuellen Inhalt (Data-Race-Diagnose; allokationsfrei). | – | `true`, wenn der Inhalt seit dem Veröffentlichen unverändert ist | – |
| `long checksum()` | Liefert die beim Veröffentlichen berechnete Prüfsumme. | – | Prüfsumme | – |
| `long frameIndex()` | Liefert die fortlaufende Frame-Nummer der Extraktion. | – | Frame-Index | – |
| `long simulationTick()` | Liefert den Simulations-Tick, aus dem der Snapshot extrahiert wurde. | – | Tick | – |
| `int instanceCount()` | Liefert die Anzahl der Instanzen. | – | Anzahl | – |
| `int maxInstances()` | Liefert die maximale Instanzzahl. | – | Kapazität | – |
| `float viewMatrix(int element)` | Liefert ein Element der View-Matrix. | `element`: Index `0..15` (Spaltenhauptordnung) | Wert | – |
| `float projectionMatrix(int element)` | Liefert ein Element der Projektionsmatrix. | `element`: Index `0..15` (Spaltenhauptordnung) | Wert | – |
| `long entityId(int instance)` | Liefert die Entity-ID einer Instanz. | `instance`: Instanzindex | Entity-ID | – |
| `int meshId(int instance)` | Liefert die Mesh-ID einer Instanz. | `instance`: Instanzindex | Mesh-ID | – |
| `int materialId(int instance)` | Liefert die Material-ID einer Instanz. | `instance`: Instanzindex | Material-ID | – |
| `float modelMatrix(int instance, int element)` | Liefert ein Element der Modellmatrix einer Instanz. | `instance`: Instanzindex<br>`element`: Index `0..15` (Spaltenhauptordnung) | Wert | – |
| `void copyModelMatrix(int instance, float[] out, int offset)` | Kopiert die Modellmatrix einer Instanz (z. B. in einen Instanzpuffer). | `instance`: Instanzindex<br>`out`: Ziel<br>`offset`: Startindex im Ziel | – | – |

## `RenderSnapshot.Writer`

```text
final class RenderSnapshot.Writer
```

Schreibzugang der Simulation; nur zwischen `RenderSnapshotBuffer#beginWrite(long)` und `RenderSnapshotBuffer#publish()` gültig.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCamera(float[] view, float[] projection)` | Setzt die Kamera-Matrizen (Spaltenhauptordnung). | `view`: View-Matrix (16 Floats)<br>`projection`: Projektionsmatrix (16 Floats) | – | `IllegalStateException`: außerhalb der Schreibphase |
| `int addInstance(long entityId, int meshId, int materialId, float[] model)` | Hängt eine Instanz an. | `entityId`: Entity-ID<br>`meshId`: Mesh-ID<br>`materialId`: Material-ID<br>`model`: Modellmatrix (16 Floats, Spaltenhauptordnung) | Instanzindex | `IllegalStateException`: außerhalb der Schreibphase oder bei voller Kapazität |
| `int instanceCount()` | Liefert die Anzahl bisher geschriebener Instanzen. | – | Anzahl | – |

## `RenderSnapshotBuffer`

```text
final class RenderSnapshotBuffer
```

Double-Buffered Übergabe unveränderlicher `RenderSnapshot`s von der Simulation an den Render-Thread (`#1623`). Zwei vorab allokierte Snapshots (je eine eigene `FrameLinearArena`) wechseln sich ab. Der gesamte Übergabezustand steckt in einem einzigen `AtomicInteger`: zuletzt veröffentlichter Slot und vom Render-Thread gehaltener Slot. Daraus folgen die Garantien: • Die Simulation schreibt immer den Slot, der nicht zuletzt veröffentlicht wurde; hält der Render-Thread genau diesen Slot noch, wartet `beginWrite(long)`, bis er ihn freigibt (höchstens ein Render-Frame). Ein gelesener Snapshot wird also nie gleichzeitig beschrieben. • Der Render-Thread erhält mit `acquire()` stets den neuesten vollständigen Snapshot; die Veröffentlichung per CAS stellt die Happens-Before-Beziehung zu allen Schreibzugriffen her. • `acquire()`, `release(RenderSnapshot)` und alle Getter des Snapshots allozieren nichts auf dem Heap. Protokoll: genau ein Simulations-Thread (`beginWrite → Writer → publish`) und genau ein Render-Thread (`acquire → lesen → release`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderSnapshotBuffer(int maxInstances)` | Erzeugt einen Puffer mit zwei Snapshots. | `maxInstances`: maximale Instanzzahl je Snapshot | `IllegalArgumentException`: wenn `maxInstances <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RenderSnapshot.Writer beginWrite(long simulationTick)` | Beginnt die Extraktion eines neuen Frames (Simulations-Thread). Wartet, falls der Render-Thread den Zielslot noch hält. | `simulationTick`: Simulations-Tick, aus dem extrahiert wird | Schreibzugang des Zielsnapshots | `IllegalStateException`: wenn bereits ein Frame in Arbeit ist |
| `void publish()` | Veröffentlicht den beschriebenen Snapshot; er ist danach unveränderlich. | – | – | `IllegalStateException`: ohne vorheriges `beginWrite(long)` |
| `RenderSnapshot acquire()` | Übernimmt den neuesten veröffentlichten Snapshot (Render-Thread); allokationsfrei. | – | Snapshot oder `null`, solange noch keiner veröffentlicht wurde | `IllegalStateException`: wenn der Render-Thread noch einen Snapshot hält |
| `void release(RenderSnapshot snapshot)` | Gibt einen mit `acquire()` übernommenen Snapshot frei (Render-Thread); allokationsfrei. | `snapshot`: freizugebender Snapshot | – | `IllegalStateException`: wenn `snapshot` nicht der gehaltene ist |
| `long writerWaits()` | Liefert die Anzahl der Fälle, in denen `beginWrite(long)` auf den Render-Thread warten musste. | – | Wartefälle (nur vom Simulations-Thread zu lesen) | – |
| `long framesWritten()` | Liefert die Anzahl bisher begonnener Frames. | – | Frames (nur vom Simulations-Thread zu lesen) | – |

## `RenderSortKey`

```text
final class RenderSortKey
```

Kodiert Render-Befehle in 64-Bit-Sortierschlüssel (`#1751`), damit ein `RadixSorter` sie nach Zustandswechseln ordnet. Opake Befehle (`opaque`) sortieren nach Layer, Shader, Material und danach Tiefe von vorn nach hinten: \[63..56\] layer | \[55\] 0 | \[54..39\] shader | \[38..23\] material | \[22..0\] tiefe Transparente Befehle (`transparent`) sortieren nach Layer, Tiefe von hinten nach vorn, dann Shader und Material: \[63..56\] layer | \[55\] 1 | \[54..32\] (2²³−1 − tiefe) | \[31..16\] shader | \[15..0\] material Die Tiefe ist ein Wert in `[0, 1]` und wird auf 23 Bit quantisiert. Shader- und Material-IDs müssen in 16 Bit passen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DEPTH` | `int` | `8388607` | Größter quantisierter Tiefenwert (23 Bit). |
| `MAX_ID` | `int` | `65535` | Größte Shader- und Material-ID (16 Bit). |
| `MAX_LAYER` | `int` | `255` | Größter Layer (8 Bit). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long opaque(int layer, int shader, int material, float depth)` | Kodiert einen opaken Befehl. | `layer`: Render-Layer (0 bis 255)<br>`shader`: Shader-ID (0 bis 65535)<br>`material`: Material-ID (0 bis 65535)<br>`depth`: Tiefe in `[0, 1]` (0 = vorn) | Sortierschlüssel | `IllegalArgumentException`: wenn eine ID oder der Layer außerhalb des Bereichs liegt |
| `static long transparent(int layer, int shader, int material, float depth)` | Kodiert einen transparenten Befehl (hinten zuerst). | `layer`: Render-Layer (0 bis 255)<br>`shader`: Shader-ID (0 bis 65535)<br>`material`: Material-ID (0 bis 65535)<br>`depth`: Tiefe in `[0, 1]` (0 = vorn) | Sortierschlüssel | `IllegalArgumentException`: wenn eine ID oder der Layer außerhalb des Bereichs liegt |
| `static int layer(long key)` | Liefert den Layer eines Schlüssels. | `key`: Sortierschlüssel | Layer | – |
| `static int shader(long key)` | Liefert die Shader-ID eines Schlüssels. | `key`: Sortierschlüssel | Shader-ID | – |
| `static boolean isTransparent(long key)` | Liefert, ob der Schlüssel einen transparenten Befehl beschreibt. | `key`: Sortierschlüssel | `true` bei transparent | – |

## `RenderTarget`

```text
final class RenderTarget
```

Farbziel eines `RenderDevice` mit Pixelursprung unten links (OpenGL-Konvention) (`#5423`). Die Pixel werden als vormultiplizierte RGBA-Gleitkommawerte gehalten und beim Schreiben auf die Genauigkeit des `RenderTargetFormat` quantisiert (8 Bit bzw. FP16).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Breite in Pixeln. | – | Breite | – |
| `int height()` | Höhe in Pixeln. | – | Höhe | – |
| `RenderTargetFormat format()` | Pixelformat. | – | Format | – |
| `float channel(int x, int y, int channel)` | Liest einen Kanal eines Pixels. | `x`: Spalte (`0` = links)<br>`y`: Zeile (`0` = unten)<br>`channel`: Kanal `0..3` (R, G, B, A) | Kanalwert im Format des Targets | – |
| `float[] pixels()` | Kopie aller Pixel als RGBA-Gleitkommawerte, zeilenweise von unten nach oben. | – | Pixelkopie | – |
| `byte[] toRgba8()` | Liest das Target als RGBA8 aus (geklemmt auf `[0, 1]`, gerundet), wie `glReadPixels`. | – | `width · height · 4` Bytes, Zeile 0 = unten | – |
| `void upload(byte[] rgba)` | Übernimmt von einem GPU-Backend ausgelesene Pixel (Gegenstück zu `toRgba8()`). | `rgba`: `width · height · 4` Bytes, Zeile 0 = unten | – | `IllegalArgumentException`: bei abweichender Länge |

## `RenderTargetFormat`

```text
final enum RenderTargetFormat
```

Pixelformat eines `RenderTarget` (`#5423`, `#5425`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit je Kanal, normalisiert auf `[0, 1]`. |
| `RGBA16F` | 16-Bit-Gleitkomma je Kanal (HDR), nicht auf `[0, 1]` begrenzt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderTargetFormat[] values()` | – | – | – | – |
| `static RenderTargetFormat valueOf(String name)` | – | `name` | – | – |

## `ReplayRecorder`

```text
final class ReplayRecorder
```

Run-Length-kodierter Replay-Rekorder für `InputFramePacket`s (`#2244`). Jeder Logik-Frame liefert ein Paket mit Tastatur-, Maus-, Gamepad- und Choice-Zustand. Der Rekorder schreibt nur Frame-Deltas in einen wachsenden Byte-Ringpuffer (FIFO, per `drainTo(OutputStream)` leerbar): • unveränderte Frames werden zu einem Leerlauf-Lauf zusammengefasst (`tag 0` + Varint-Länge), • geänderte Frames tragen ein Feld-Bitmaske-Tag und nur die geänderten Felder (XOR- bzw. ZigZag-Varint-Deltas). Dateiformat `.vreplay` (unverschlüsselt): Magic `VRPL`, Version, Tickrate (Varint), Frame-Anzahl (Varint), Delta-Strom, End-Tag `0xFF`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `byte[]` | – | Datei-Magic `VRPL`. |
| `VERSION` | `int` | `1` | Formatversion. |
| `AXES` | `int` | `6` | Anzahl der aufgezeichneten Gamepad-Achsen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayRecorder(int tickRate, int initialCapacity)` | Erzeugt einen Rekorder. | `tickRate`: Logik-Tickrate (z. B. 60)<br>`initialCapacity`: Startkapazität des Ringpuffers in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(ReplayRecorder.InputFramePacket packet)` | Zeichnet den Eingabezustand des nächsten Frames auf. | `packet`: Frame-Zustand | – | – |
| `long frameCount()` | Liefert die Anzahl aufgezeichneter Frames. | – | Frame-Anzahl | – |
| `int bufferedBytes()` | Liefert die aktuell im Ringpuffer liegenden Bytes (ohne offenen Leerlauf-Lauf). | – | gepufferte Bytes | – |
| `int drainTo(OutputStream out)` | Schließt einen offenen Leerlauf-Lauf ab und verschiebt alle gepufferten Delta-Bytes in `out`. | `out`: Ziel (z. B. Hintergrund-Writer) | Anzahl geschriebener Bytes | `IOException`: bei Schreibfehlern |
| `void writeVreplay(OutputStream out)` | Schreibt die komplette Aufnahme als `.vreplay`. Setzt voraus, dass noch nichts per `drainTo(OutputStream)` entnommen wurde. | `out`: Ziel-Stream | – | `IOException`: bei Schreibfehlern |
| `static List<ReplayRecorder.InputFramePacket> readVreplay(InputStream in)` | Liest eine `.vreplay`-Datei und rekonstruiert alle Frames. | `in`: Quell-Stream | Frame-Pakete in Aufnahmereihenfolge | `IOException`: bei ungültigem Format |

## `ReplayRecorder.InputFramePacket`

```text
static final record ReplayRecorder.InputFramePacket
```

Eingabezustand eines Logik-Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `keys` | `long` | Bitmaske der gehaltenen logischen Tasten (bis 64) |
| `mouseX` | `int` | logische Maus-X-Koordinate |
| `mouseY` | `int` | logische Maus-Y-Koordinate |
| `mouseButtons` | `int` | Bitmaske der Maustasten |
| `padButtons` | `int` | Bitmaske der Gamepad-Tasten |
| `axes` | `short[]` | `{@value #AXES}` quantisierte Gamepad-Achsen |
| `choice` | `int` | in diesem Frame gewählte Choice (`-1` = keine) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `IDLE` | `ReplayRecorder.InputFramePacket` | – | Leerer Ruhezustand. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputFramePacket(long keys, int mouseX, int mouseY, int mouseButtons, int padButtons, short[] axes, int choice)` | Prüft und kopiert die Achsen. | `keys`<br>`mouseX`<br>`mouseY`<br>`mouseButtons`<br>`padButtons`<br>`axes`<br>`choice` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `short[] axes()` | Liefert eine Kopie der Achsen. | – | Achsenwerte | – |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `long keys()` | – | – | – | – |
| `int mouseX()` | – | – | – | – |
| `int mouseY()` | – | – | – | – |
| `int mouseButtons()` | – | – | – | – |
| `int padButtons()` | – | – | – | – |
| `int choice()` | – | – | – | – |

## `ReplayTrack`

```text
final class ReplayTrack
```

Frame-genauer Replay-Track für Kamera-Posen, Blend-Gewichte und Licht-Zustände (`#1706`). Jeder Frame besteht aus einer Kamerapose (16 Floats, spaltenweise 4×4), `blendChannels` Blend-Gewichten und `lightFloats` Floats Licht-Zustand. Alle Werte werden als rohe IEEE-754-Bits gespeichert, daher sind Checksummen über Speichern und Laden hinweg stabil. `checksum(int)` hasht die Zustandsbits eines Frames (XXH3-64); `pixelChecksum(int, int, int)` rasterisiert den Frame headless über `SoftwareRasterizer` und hasht die Pixel. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `POSE_FLOATS` | `int` | `16` | Floats der Kamerapose je Frame. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayTrack(int blendChannels, int lightFloats)` | Erzeugt einen leeren Track. | `blendChannels`: Anzahl Blend-Gewichte je Frame<br>`lightFloats`: Floats Licht-Zustand je Frame | `IllegalArgumentException`: wenn ein Wert negativ ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(float[] pose, float[] blend, float[] lights)` | Hängt einen Frame an. | `pose`: Kamerapose (16 Floats)<br>`blend`: Blend-Gewichte (`blendChannels` Floats)<br>`lights`: Licht-Zustand (`lightFloats` Floats) | – | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn eine Länge nicht passt |
| `int frameCount()` | Liefert die Anzahl Frames. | – | Frame-Anzahl | – |
| `ReplayTrack.Frame frame(int index)` | Liefert einen Frame als Kopie. | `index`: Frame-Index | Frame | `IndexOutOfBoundsException`: wenn `index` außerhalb liegt |
| `long checksum(int index)` | Berechnet die Zustands-Checksumme eines Frames über die rohen Float-Bits. | `index`: Frame-Index | XXH3-64 | `IndexOutOfBoundsException`: wenn `index` außerhalb liegt |
| `long[] playChecksums()` | Spielt den gesamten Track ab und liefert die Zustands-Checksumme jedes Frames. | – | Checksummen in Frame-Reihenfolge | – |
| `long pixelChecksum(int index, int width, int height)` | Rasterisiert einen Frame headless und liefert die Checksumme der RGBA8-Pixel. Die Kamerapose projiziert ein Einheitsquadrat in den Clip-Raum; Blend-Gewichte 0 bis 2 färben es. | `index`: Frame-Index<br>`width`: Bildbreite in Pixeln<br>`height`: Bildhöhe in Pixeln | XXH3-64 über die Pixel | `IndexOutOfBoundsException`: wenn `index` außerhalb liegt |
| `byte[] toBytes()` | Serialisiert den Track im portablen Binärformat (rohe Float-Bits). | – | Binärdaten | – |
| `static ReplayTrack fromBytes(byte[] bytes)` | Liest einen Track aus Binärdaten. | `bytes`: Binärdaten aus `toBytes()` | Track | `SaveCorruptionException`: wenn das Schema, der Header oder die Länge nicht passt |

## `ReplayTrack.Frame`

```text
static final record ReplayTrack.Frame
```

Ein aufgelöster Frame mit Kopien aller Werte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pose` | `float[]` | Kamerapose (16 Floats) |
| `blend` | `float[]` | Blend-Gewichte |
| `lights` | `float[]` | Licht-Zustand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(float[] pose, float[] blend, float[] lights)` | Kopiert die Arrays. | `pose`: Kamerapose<br>`blend`: Blend-Gewichte<br>`lights`: Licht-Zustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] pose()` | Liefert eine Kopie der Kamerapose. | – | Pose (16 Floats) | – |
| `float[] blend()` | Liefert eine Kopie der Blend-Gewichte. | – | Blend-Gewichte | – |
| `float[] lights()` | Liefert eine Kopie des Licht-Zustands. | – | Licht-Zustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |

## `ResourceProvider`

```text
interface ResourceProvider extends AutoCloseable
```

Abstraction for read-only access to packed or filesystem-backed project resources (`project.vjava.json`, `.vjava` scripts, textures, audio, and translations).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contains(String relativePath)` | Checks whether a resource exists at `relativePath`. | `relativePath`: relative Unix-style path inside the project root or archive | `true` if the resource is present | – |
| `byte[] readBytes(String relativePath)` | Reads and returns all bytes of the resource at `relativePath`. | `relativePath`: relative Unix-style path inside the project root or archive | decoded resource payload bytes | `IOException`: if the resource is missing, cannot be decrypted, or fails integrity verification |
| `List<String> listPaths()` | Returns an immutable list of all normalized relative resource paths known to this provider. | – | immutable list of resource paths | – |
| `String getSourceDescription()` | Returns a short human-readable description of the backing source (e.g. `"game.vpak"`). | – | backing source label | – |
| `void verifyIntegrity()` | Performs full integrity verification across all entries supplied by this provider. | – | – | `IOException`: if any entry is corrupt or fails cryptographic/checksum validation |
| `void close()` | – | – | – | `IOException` |

## `ResponseSpring`

```text
final class ResponseSpring
```

Unterbrechbare Feder nach Apple-Art mit den zwei Parametern Dämpfung und Reaktionszeit (`docs/APPLE_STIL_LEITLINIE.md`, Abschnitt Bewegung). Die Dämpfung `ζ` ist das Dämpfungsverhältnis (1,0 = kritisch gedämpft, kein Überschwingen; ca. 0,8 nur, wenn die Geste Schwung hatte). Die Reaktionszeit `T` ist die Dauer einer ungedämpften Schwingung in Sekunden; daraus folgen Eigenfrequenz `ω = 2π / T`, Steifigkeit `ω²` und Dämpfung `2ζω`. Unterbrechbarkeit: `setTarget(double)` ändert nur das Ziel; Position und Geschwindigkeit bleiben erhalten. Eine neue Bewegung startet daher immer vom aktuell angezeigten Wert und mit der aktuellen Geschwindigkeit (Geschwindigkeitsübergabe), nie vom alten Ziel. Die Integration erfolgt in festen Teilschritten von `SUBSTEP_SECONDS` und ist damit bildratenunabhängig.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUBSTEP_SECONDS` | `double` | `0.001` | Fester Integrations-Teilschritt in Sekunden (1/1000 s). |
| `MAX_STEP_SECONDS` | `double` | `5.0` | Obergrenze für einen einzelnen `step(double)`-Aufruf in Sekunden (schützt vor Zeitsprüngen). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResponseSpring(double dampingRatio, double responseSeconds, double start)` | Erzeugt eine ruhende Feder. | `dampingRatio`: Dämpfungsverhältnis `ζ` (≥ 0; 1,0 = kein Überschwingen)<br>`responseSeconds`: Reaktionszeit `T` in Sekunden (`> 0`)<br>`start`: Startwert (zugleich Ziel) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTarget(double value)` | Setzt das Ziel, ohne Position oder Geschwindigkeit zu verändern (unterbrechbar). | `value`: neues Ziel | – | – |
| `double target()` | Liefert das aktuelle Ziel. | – | Ziel | – |
| `double value()` | Liefert den aktuell angezeigten Wert. | – | Position | – |
| `double velocity()` | Liefert die aktuelle Geschwindigkeit in Einheiten pro Sekunde. | – | Geschwindigkeit | – |
| `void setVelocity(double unitsPerSecond)` | Übergibt eine Anfangsgeschwindigkeit (z. B. Loslass-Geschwindigkeit einer Geste). | `unitsPerSecond`: Geschwindigkeit in Einheiten pro Sekunde | – | – |
| `void snapTo(double value)` | Setzt Wert und Ziel hart auf `value` und die Geschwindigkeit auf 0. | `value`: neuer Wert | – | – |
| `boolean isAtRest()` | Liefert, ob die Feder am Ziel ruht. | – | `true`, wenn Abstand und Geschwindigkeit nahezu 0 sind | – |
| `void step(double dtSeconds)` | Integriert die Feder um `dtSeconds` (semi-implizites Euler-Verfahren in festen Teilschritten). | `dtSeconds`: Zeitschritt in Sekunden (negative und nicht endliche Werte werden ignoriert) | – | – |

## `RollingStateHasher`

```text
final class RollingStateHasher
```

Inkrementelle 64-Bit-Prüfsumme des Simulationszustands pro Logik-Tick auf `Xxh3`-Basis (`#2245`). Der Variablenbestand (z. B. `StateStore.snapshotMap()` aus `de.swfdtf.state`) wird nicht pro Tick neu gehasht: Jede Variable trägt einen gemischten Einzelhash bei, deren Summe (mod 2 64 ) als reihenfolgeunabhängiger Digest bei `putVariable`/`removeVariable` in O(1) nachgeführt wird. `tick` kombiniert diesen Digest mit Tick-Nummer, Script-PC, RNG-State und den Minigame-Entity-Daten in einem wiederverwendeten Puffer und hasht ihn mit dem vorherigen Tick-Hash als Seed — dadurch ist der Hash rollierend (jede frühere Abweichung bleibt in allen Folgehashes sichtbar) und der Tick-Pfad allokationsfrei. Werte werden über Typname und `String#valueOf(Object)` kanonisiert; verschachtelte Collections müssen daher eine deterministische `toString`-Reihenfolge besitzen (siehe `DeterministicCollections`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollingStateHasher()` | Erzeugt einen Hasher mit Start-Seed `0`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void putVariable(String key, Object value)` | Setzt oder ändert eine Variable (O(1) bezogen auf die Variablenzahl). | `key`: Variablenname<br>`value`: Wert; `null` entfernt die Variable | – | – |
| `void removeVariable(String key)` | Entfernt eine Variable. | `key`: Variablenname | – | – |
| `void syncVariables(Map<String, ?> snapshot)` | Ersetzt den gesamten Variablenbestand (z. B. nach Laden eines Spielstands). | `snapshot`: alle Variablen; die Iterationsreihenfolge ist für das Ergebnis unerheblich | – | – |
| `long tick(long tick, long scriptPc, long rngState, long[] entities, int entityLongs)` | Berechnet den rollierenden Hash eines Logik-Ticks. | `tick`: Tick-Nummer<br>`scriptPc`: aktiver Script-Programmzähler (z. B. Label-Hash und Statement-Index kombiniert)<br>`rngState`: interner Zustand des deterministischen PRNG<br>`entities`: Entity-Zustand der Minigame-Simulation (z. B. Fixed-Point-Positionen)<br>`entityLongs`: Anzahl gültiger Einträge in `entities` | neuer rollierender 64-Bit-Hash | – |
| `long variableDigest()` | Reihenfolgeunabhängiger Digest aller Variablen. | – | Summe der Variablenbeiträge (mod 2 64 ) | – |
| `long current()` | Zuletzt berechneter rollierender Hash. | – | Hash oder `0` vor dem ersten Tick | – |
| `int variableCount()` | Anzahl gehashter Variablen. | – | Variablenzahl | – |
| `void reset(long seed)` | Setzt den rollierenden Hash zurück (Variablen bleiben erhalten), z. B. bei Replay-Start. | `seed`: neuer Start-Seed | – | – |

## `RuntimeQualityAndDiagnosticsServices`

```text
final class RuntimeQualityAndDiagnosticsServices
```

Runtime diagnostics, smoke-test watchdog, idle loop throttling, GameClock modal-pause handling, and semantic API stability helpers (`#0962`, `#0980`, `#0990`, `#0996`, `#1013`).

## `RuntimeQualityAndDiagnosticsServices.ApiStabilityPolicy`

```text
static final class RuntimeQualityAndDiagnosticsServices.ApiStabilityPolicy
```

Enforces semantic versioning deprecation grace windows (&gt;= 1 minor version before removal) (`#0996`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ApiStabilityPolicy()` | Creates an `ApiStabilityPolicy`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isRemovalAllowed(String deprecatedSince, String currentVersion)` | Returns `true` only if `currentVersion` is strictly at least one minor or major release ahead of `deprecatedSince` (`#0996`). | `deprecatedSince`: version string where API was first `@Deprecated` (e.g. `"1.0.0"`)<br>`currentVersion`: target removal version string (e.g. `"1.1.0"`) | `true` when removal respects the minimum 1-minor-version deprecation window | – |

## `RuntimeQualityAndDiagnosticsServices.GameClockPauseHelper`

```text
static final class RuntimeQualityAndDiagnosticsServices.GameClockPauseHelper
```

Safe OS-modal / window-minimize pause wrapper ensuring accumulated real deltas do not distort animations upon resume (`#1013`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GameClockPauseHelper()` | Creates a `GameClockPauseHelper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int pauseAndDiscardDelta(GameClock clock, double modalElapsedSeconds)` | Pauses `clock` during `modalElapsedSeconds`, advances with discarded delta, and unpauses cleanly without accumulating drift (`#1013`). | `clock`: target simulation clock (must not be `null`)<br>`modalElapsedSeconds`: simulated wall time while modal/minimized (`>= 0.0`) | number of steps executed during pause (always `0`) | – |

## `RuntimeQualityAndDiagnosticsServices.IdleWaitPolicy`

```text
static final class RuntimeQualityAndDiagnosticsServices.IdleWaitPolicy
```

Computes GLFW wait timeout policy keeping CPU usage low during static pause/menu reading states (`#0990`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STATIC_MENU_WAIT_TIMEOUT_SECONDS` | `double` | `0.016` | Recommended wait timeout in seconds for static Visual Novel menus (~60 Hz wakeup ceiling). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IdleWaitPolicy()` | Creates an `IdleWaitPolicy`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double computeWaitTimeoutSeconds(boolean inStaticMenu, boolean animating)` | Selects wait timeout passed to `glfwWaitEventsTimeout` (`#0990`). | `inStaticMenu`: `true` when foreground UI sits in a pause/main menu<br>`animating`: `true` when active transitions/tweens/physics are advancing | `0.016` seconds when safely idle, otherwise `0.0` | – |

## `RuntimeQualityAndDiagnosticsServices.NativeDriverDiagnostics`

```text
static final class RuntimeQualityAndDiagnosticsServices.NativeDriverDiagnostics
```

Generates user-friendly fallback error reports when native GLFW/OpenGL/OpenAL driver initialization fails (`#0962`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeDriverDiagnostics()` | Creates a `NativeDriverDiagnostics` helper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatGlfwFailure(String cause)` | Formats an actionable OpenGL 3.3 Core diagnostic report from a raw native init failure (`#0962`). | `cause`: low-level native error reason (nullable) | clear German/English user-facing diagnostic guidance | – |

## `RuntimeQualityAndDiagnosticsServices.SmokeTestWatchdog`

```text
static final class RuntimeQualityAndDiagnosticsServices.SmokeTestWatchdog
```

Deterministic frame &amp; wall-clock budget watchdog preventing CI `--smoke-test` runs from ever hanging indefinitely (`#0980`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmokeTestWatchdog(int maxFrames, double maxSeconds)` | Creates a watchdog with explicit frame and wall-clock limits (`#0980`). | `maxFrames`: maximum allowed ticks (`> 0`)<br>`maxSeconds`: maximum wall-clock duration in seconds (`> 0.0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean tickAndShouldTerminate()` | Records one completed loop iteration and returns whether smoke execution should stop. | – | `true` once frame budget or timeout budget has been reached | – |
| `int getFramesRecorded()` | Returns the count of completed iterations recorded so far. | – | recorded frame count | – |

## `RuntimeWatchdog`

```text
final class RuntimeWatchdog implements AutoCloseable
```

Laufzeit-Watchdog und Deadlock-Detektor für Engine-Threads (`#3249`). Überwacht registrierte Threads (z. B. Main-, Render- und Audio-Thread) über `ThreadMXBean` sowohl auf zyklische Monitor-/Synchronizer-Deadlocks als auch auf ausgebliebene Heartbeats (Hänger über `DEFAULT_HANG_THRESHOLD_NANOS`, Standard 5 s) und schreibt bei Bedarf vollständige Thread-Dumps (ohne 8-Frame-Kürzung) als Diagnose-Bericht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HANG_THRESHOLD_NANOS` | `long` | `5000000000` | Standard-Hänger-Schwelle: 5 Sekunden ohne Heartbeat. |
| `DEFAULT_POLL_INTERVAL_MILLIS` | `long` | `250` | Standard-Prüfintervall des Hintergrund-Threads in Millisekunden. |
| `DEFAULT_DUMP_COOLDOWN_NANOS` | `long` | `5000000000` | Standard-Sperrfrist zwischen gleichartigen Diagnose-Dumps: 5 Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RuntimeWatchdog(EngineLogger logger, Path dumpDirectory)` | Erzeugt einen Watchdog mit Standardwerten (5 s Hänger-Schwelle, 250 ms Prüfintervall, 5 s Cooldown). | `logger`: Engine-Logger für Diagnose-Meldungen<br>`dumpDirectory`: Zielverzeichnis für geschriebene Dump-Dateien (oder `null` für nur In-Memory) | – |
| `RuntimeWatchdog(EngineLogger logger, Path dumpDirectory, long hangThresholdNanos, long pollIntervalMillis, long dumpCooldownNanos, Consumer<RuntimeWatchdog.DiagnosticDump> listener)` | Erzeugt einen vollständig konfigurierbaren Watchdog. | `logger`: Engine-Logger für Diagnose-Meldungen<br>`dumpDirectory`: Zielverzeichnis für geschriebene Dump-Dateien (oder `null`)<br>`hangThresholdNanos`: erlaubte Zeit ohne Heartbeat in Nanosekunden (&gt; 0)<br>`pollIntervalMillis`: Prüfintervall des Hintergrund-Threads in Millisekunden (&gt; 0)<br>`dumpCooldownNanos`: Mindestabstand zwischen gleichartigen Dumps in Nanosekunden (&gt;= 0)<br>`listener`: optionaler Listener für neu erzeugte Dumps (kann `null` sein) | `IllegalArgumentException`: bei ungültigen Zeitparametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerThread(String role, Thread thread)` | Registriert einen Thread unter einer logischen Rolle (z. B. `"Main"`, `"Render"`, `"Audio"`) für die Hänger-Überwachung und setzt den initialen Heartbeat. | `role`: eindeutiger Rollenname<br>`thread`: zu überwachender Thread | – | – |
| `void unregisterThread(String role)` | Entfernt eine Thread-Rolle aus der Hänger-Überwachung. | `role`: Rollenname | – | – |
| `void heartbeat(String role)` | Meldet einen Lebenszeichen-Heartbeat für die angegebene Rolle. | `role`: Rollenname | – | – |
| `void heartbeatCurrentThread()` | Meldet einen Lebenszeichen-Heartbeat für alle Rollen, die an den aktuellen Thread gebunden sind. | – | – | – |
| `void start()` | Startet den Daemon-Watchdog-Thread (idempotent). | – | – | – |
| `boolean isRunning()` | Prüft, ob der Watchdog-Thread aktiv läuft. | – | `true`, wenn gestartet und noch nicht geschlossen | – |
| `List<RuntimeWatchdog.DiagnosticDump> pollOnce()` | Führt eine einzelne Deadlock- und Hänger-Prüfung synchron aus. | – | in diesem Prüfzyklus neu erzeugte Dumps (leer, wenn alles gesund oder im Cooldown) | – |
| `List<RuntimeWatchdog.DiagnosticDump> recordedDumps()` | Liefert alle bisher aufgezeichneten Diagnose-Dumps. | – | unveränderlicher Schnappschuss der Dumps | – |
| `long hangThresholdNanos()` | Liefert die konfigurierte Hänger-Schwelle in Nanosekunden. | – | Schwelle in ns | – |
| `void close()` | Beendet den Watchdog-Thread sauber und wartet auf dessen Abschluss. | – | – | – |

## `RuntimeWatchdog.DiagnosticDump`

```text
static final record RuntimeWatchdog.DiagnosticDump
```

Erzeugter Diagnose-Dump mit Metadaten, betroffenem Thread-Kreis und vollständigem Thread-Dump.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timestamp` | `Instant` | Zeitpunkt der Erfassung |
| `kind` | `RuntimeWatchdog.TriggerKind` | Auslöseursache (`TriggerKind`) |
| `summary` | `String` | Kurzzusammenfassung der Störung |
| `affectedThreadIds` | `List<Long>` | IDs der direkt betroffenen Threads |
| `fullThreadDump` | `String` | vollständiger JVM-Thread-Dump inklusive Lock-Informationen |
| `dumpFile` | `Path` | geschriebene Diagnose-Datei oder `null`, falls kein Verzeichnis konfiguriert ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiagnosticDump(Instant timestamp, RuntimeWatchdog.TriggerKind kind, String summary, List<Long> affectedThreadIds, String fullThreadDump, Path dumpFile)` | Validiert die Pflichtfelder und erstellt eine unveränderliche Kopie der Thread-ID-Liste. | `timestamp`<br>`kind`<br>`summary`<br>`affectedThreadIds`<br>`fullThreadDump`<br>`dumpFile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant timestamp()` | – | – | – | – |
| `RuntimeWatchdog.TriggerKind kind()` | – | – | – | – |
| `String summary()` | – | – | – | – |
| `List<Long> affectedThreadIds()` | – | – | – | – |
| `String fullThreadDump()` | – | – | – | – |
| `Path dumpFile()` | – | – | – | – |

## `RuntimeWatchdog.TriggerKind`

```text
static final enum RuntimeWatchdog.TriggerKind
```

Auslöser eines Diagnose-Dumps.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEADLOCK` | Zyklischer Monitor- oder Ownable-Synchronizer-Deadlock. |
| `HANG` | Überwachter Thread meldet länger als die Schwelle keinen Heartbeat. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RuntimeWatchdog.TriggerKind[] values()` | – | – | – | – |
| `static RuntimeWatchdog.TriggerKind valueOf(String name)` | – | `name` | – | – |

## `SafeAreaProvider`

```text
final class SafeAreaProvider
```

Safe-Area-Anbieter (`#5444`). Beschreibt pro Geräteprofil (Querformat, physische Pixel) die System-Insets (Notch/Dynamic Island, Kamera-Loch, Home-Indikator/Gestenleiste), die Bildschirm-Eckradien und die Ausschnitt-Rechtecke. Die Engine rendert den logischen Canvas (`1920×1080`) letterboxed in den Bildschirm; `safeRectLogical()` bildet den sicheren Bereich zurück in logische Koordinaten ab, und `fit(Rect2f)` verschiebt bzw. verkleinert UI-Anker (Textbox, Menüs) so, dass sie keinen unsicheren Bereich überlappen. `AdvDialogueScreen` wendet einen als Service registrierten Anbieter automatisch an. Die Profilwerte (iPhone 15 Pro, Pixel 8) entsprechen den von iOS bzw. Android gemeldeten Insets im Querformat, in Pixel umgerechnet (iOS `@3x`, Android `2.625 dp→px`); Ausschnitte und Eckradien sind auf ganze Pixel gerundete Näherungen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DESKTOP_1080P` | `SafeAreaProvider.DeviceProfile` | – | Desktop-Monitor 1920×1080 ohne unsichere Bereiche. |
| `IPHONE_15_PRO` | `SafeAreaProvider.DeviceProfile` | – | iPhone 15 Pro quer (Dynamic Island links): 2556×1179 px, Insets 59/0/59/21 pt @3x. |
| `PIXEL_8` | `SafeAreaProvider.DeviceProfile` | – | Pixel 8 quer (Kamera-Loch links): 2400×1080 px, Cutout-Inset 132 px, Gestenleiste 63 px. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeAreaProvider(SafeAreaProvider.DeviceProfile profile)` | Erzeugt einen Anbieter für den Standard-Canvas `1920×1080`. | `profile`: Geräteprofil | – |
| `SafeAreaProvider(SafeAreaProvider.DeviceProfile profile, float logicalWidth, float logicalHeight)` | Erzeugt einen Anbieter. | `profile`: Geräteprofil<br>`logicalWidth`: logische Canvas-Breite<br>`logicalHeight`: logische Canvas-Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SafeAreaProvider.DeviceProfile profile()` | Liefert das Geräteprofil. | – | Profil | – |
| `Rect2f viewportPx()` | Liefert das letterboxed Canvas-Rechteck in Bildschirmpixeln. | – | Viewport | – |
| `Rect2f safeRectPx()` | Liefert den sicheren Bereich in Bildschirmpixeln: System-Insets, erweitert um alle Ausschnitte am jeweiligen Rand, geschnitten mit dem Canvas-Viewport und so weit eingerückt, dass die Ecken des Rechtecks innerhalb der abgerundeten Bildschirmecken liegen. | – | sicheres Rechteck in Pixeln | – |
| `Rect2f safeRectLogical()` | Liefert den sicheren Bereich in logischen Canvas-Koordinaten (geschnitten mit dem Canvas). | – | sicheres Rechteck in logischen Koordinaten | – |
| `Rect2f toDevicePx(Rect2f logical)` | Bildet ein logisches Rechteck in Bildschirmpixel ab. | `logical`: logisches Rechteck | Rechteck in Pixeln | – |
| `Rect2f fit(Rect2f logical)` | Verschiebt ein logisches UI-Rechteck minimal in den sicheren Bereich und verkleinert es nur, wenn es nicht hineinpasst. | `logical`: gewünschtes Rechteck | angepasstes Rechteck | – |
| `boolean overlapsUnsafe(Rect2f logical)` | Prüft, ob ein logisches Rechteck einen unsicheren Bereich überlappt: System-Insets, Ausschnitte oder die Außenseite einer abgerundeten Bildschirmecke. | `logical`: logisches Rechteck | `true` bei Überlappung | – |

## `SafeAreaProvider.DeviceProfile`

```text
static final record SafeAreaProvider.DeviceProfile
```

Geräteprofil im Querformat.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Profil-ID |
| `platform` | `SafeAreaProvider.Platform` | Plattform |
| `widthPx` | `int` | Bildschirmbreite in Pixeln |
| `heightPx` | `int` | Bildschirmhöhe in Pixeln |
| `systemInsets` | `SafeAreaProvider.Insets` | von der Plattform gemeldete Safe-Area-Insets |
| `cornerRadius` | `float` | Radius der abgerundeten Bildschirmecken in Pixeln |
| `cutouts` | `List<Rect2f>` | Ausschnitte (Notch, Dynamic Island, Kamera-Loch) in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceProfile(String id, SafeAreaProvider.Platform platform, int widthPx, int heightPx, SafeAreaProvider.Insets systemInsets, float cornerRadius, List<Rect2f> cutouts)` | Validiert und kopiert die Ausschnittliste. | `id`<br>`platform`<br>`widthPx`<br>`heightPx`<br>`systemInsets`<br>`cornerRadius`<br>`cutouts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `SafeAreaProvider.Platform platform()` | – | – | – | – |
| `int widthPx()` | – | – | – | – |
| `int heightPx()` | – | – | – | – |
| `SafeAreaProvider.Insets systemInsets()` | – | – | – | – |
| `float cornerRadius()` | – | – | – | – |
| `List<Rect2f> cutouts()` | – | – | – | – |

## `SafeAreaProvider.Insets`

```text
static final record SafeAreaProvider.Insets
```

Abstände vom Bildschirmrand in physischen Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `float` | links |
| `top` | `float` | oben |
| `right` | `float` | rechts |
| `bottom` | `float` | unten |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `SafeAreaProvider.Insets` | – | Keine Insets. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Insets(float left, float top, float right, float bottom)` | – | `left`<br>`top`<br>`right`<br>`bottom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float left()` | – | – | – | – |
| `float top()` | – | – | – | – |
| `float right()` | – | – | – | – |
| `float bottom()` | – | – | – | – |

## `SafeAreaProvider.Platform`

```text
static final enum SafeAreaProvider.Platform
```

Plattformfamilie eines Profils.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Desktop ohne Ausschnitte. |
| `IOS` | Apple iOS. |
| `ANDROID` | Google Android. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SafeAreaProvider.Platform[] values()` | – | – | – | – |
| `static SafeAreaProvider.Platform valueOf(String name)` | – | `name` | – | – |

## `SaveCorruptionException`

```text
class SaveCorruptionException extends KagayakiException
```

Unchecked engine exception signaling corrupted, truncated, or schema-incompatible save slot data (`#0974`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveCorruptionException(String message)` | Creates a `SaveCorruptionException` with descriptive error details. | `message`: human-readable save corruption message | – |
| `SaveCorruptionException(String message, Throwable cause)` | Creates a `SaveCorruptionException` wrapping a lower-level parsing or I/O cause. | `message`: human-readable save corruption message<br>`cause`: underlying root cause | – |

## `SceneEnergyMeter`

```text
final class SceneEnergyMeter
```

Misst Joule pro Szene aus der Energieabrechnung des macOS-Kernels für den eigenen Prozess (`proc_pid_rusage`, `ri_energy_nj`, nur Apple Silicon) (`#5612`, Prototyp). Der Wert ist die vom Kernel modellierte CPU-Energie aller Threads des Prozesses. GPU, Display und Speicher sind nicht enthalten; ein externes Messgerät ersetzt er nicht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneEnergyMeter()` | Bindet die Kernel-Schnittstelle. | – | `IllegalStateException`: wenn `isSupported()` falsch ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSupported()` | Gibt an, ob die Plattform Energiewerte liefert. | – | `true` auf macOS arm64 | – |
| `long processEnergyNanojoules()` | Bisher vom Prozess verbrauchte Energie. | – | Nanojoule | – |
| `SceneEnergyMeter.Report measure(Runnable scene, int warmup, int runs)` | Misst eine Szene mehrfach. | `scene`: deterministische Szene<br>`warmup`: Läufe ohne Messung (JIT)<br>`runs`: gemessene Läufe, mindestens 2 | Ergebnis | – |

## `SceneEnergyMeter.Report`

```text
static final record SceneEnergyMeter.Report
```

Messergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `joules` | `List<Double>` | Energie je Lauf |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<Double> joules)` | Kopiert die Werte. | `joules` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double meanJoules()` | Mittelwert. | – | Joule pro Szene | – |
| `double relativeStdDev()` | Relative Standardabweichung (Stichprobe). | – | Streuung als Anteil des Mittelwerts | – |
| `String summary()` | Kurzbericht. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Double> joules()` | – | – | – | – |

## `SceneSeedPropagator`

```text
final class SceneSeedPropagator
```

Leitet deterministische Teil-Seeds aus einem Szenen-Seed ab und platziert prozedurale Bäume (`#1792`). Ableitung und Platzierung verwenden nur `Xxh3` und IEEE-754-Grundrechenarten. Trigonometrische Funktionen aus `Math` werden nicht genutzt, weil ihre letzte Stelle zwischen Plattformen abweichen kann. Gleicher Seed ergibt damit identische Werte bitgenau.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long derive(long sceneSeed, String label)` | Leitet einen benannten, unabhängigen Teil-Seed ab (z. B. `"forest"`, `"wind"`, `"particles"`). | `sceneSeed`: Szenen-Seed<br>`label`: Name des Teilstroms | abgeleiteter Seed; hängt nur von Szenen-Seed und Name ab | – |
| `static double[] placeTrees(long streamSeed, int count, double extent)` | Platziert Bäume auf einer quadratischen Fläche mit zufälliger Blickrichtung. | `streamSeed`: Teil-Seed, z. B. aus `derive(long, String)`<br>`count`: Anzahl der Bäume, nicht negativ<br>`extent`: Kantenlänge der Fläche in Metern, positiv | Array mit je drei Werten pro Baum: X, Z und Yaw in Radiant (`3 * count` Einträge) | `IllegalArgumentException`: bei negativer Anzahl oder nicht-positiver Fläche |

## `ScreenOrientation`

```text
final enum ScreenOrientation
```

Ausrichtung des logischen Canvas (`#5592`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LANDSCAPE` | Querformat mit dem konfigurierten Canvas. |
| `PORTRAIT` | Hochformat: Breite und Höhe getauscht, Bühne oben, Textbox unten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScreenOrientation[] values()` | – | – | – | – |
| `static ScreenOrientation valueOf(String name)` | – | `name` | – | – |

## `ScriptFlags`

```text
final class ScriptFlags
```

Quelle für benannte Feature-Flags der vJava-Funktion `flag("name")` (`#5840`). Die Quelle wird beim Start einmalig gesetzt (z. B. aus einer Ferneinstellung mit lokalem Standard). Ohne Quelle sind alle Flags ausgeschaltet. Das Modul liegt in `core`, damit `parser` nicht von `liveops` abhängt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void install(ScriptFlags.Source newSource)` | Setzt die Quelle für alle `flag(...)`-Aufrufe. | `newSource`: Quelle, nicht `null` | – | – |
| `static void reset()` | Stellt die Quelle zurück, bei der alle Flags ausgeschaltet sind. | – | – | – |
| `static boolean isEnabled(String name)` | Wert eines Flags aus der aktuell installierten Quelle. | `name`: Flag-Name | `true`, wenn das Flag eingeschaltet ist | – |

## `ScriptFlags.Source`

```text
static interface ScriptFlags.Source
```

Auflösung eines Flag-Namens zu einem Wahrheitswert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isEnabled(String name)` | Liefert den Wert eines Flags. | `name`: Flag-Name | `true`, wenn das Flag eingeschaltet ist | – |

## `ScriptTextNormalizer`

```text
final class ScriptTextNormalizer
```

Normalisiert `.vjava`-Quelltext (`#5501`): Dekodierung stets als UTF-8, ein führendes BOM wird entfernt, Zeilenenden CRLF und CR werden zu LF. Dadurch stimmen Zeilennummern in Fehlermeldungen unabhängig von der Plattform und der Speicherart überein.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String normalize(byte[] raw)` | Normalisiert Rohbytes eines Skripts. | `raw`: Dateiinhalt als Bytes | normalisierter Text mit LF-Zeilenenden ohne BOM | – |
| `static String normalize(String text)` | Normalisiert bereits dekodierten Text. | `text`: Quelltext | Text mit LF-Zeilenenden ohne führendes BOM | – |

## `SessionHandoff`

```text
final class SessionHandoff
```

Überträgt einen Szenenzustand als benannte Abschnitte per TCP von Gerät zu Gerät (`#5603`, Prototyp). Der Empfänger sendet eine Zufallszahl, der Sender antwortet mit dem Zustand und einem HMAC-SHA256 über beides mit dem gemeinsamen Kopplungsschlüssel. Ungeprüfte Daten werden nie ausgewertet. Die Übertragung ist authentifiziert, aber nicht verschlüsselt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BYTES` | `int` | `8388608` | Größte angenommene Nutzlast in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Duration send(InetSocketAddress target, byte[] pairingKey, Map<String, byte[]> sections, Duration timeout)` | Sendet den Zustand und wartet, bis das Ziel ihn angewendet hat. | `target`: Zieladresse<br>`pairingKey`: Kopplungsschlüssel<br>`sections`: Abschnitte nach Name<br>`timeout`: Zeitgrenze je Netzschritt | Dauer vom Verbindungsaufbau bis zur Bestätigung | `IOException`: wenn das Ziel nicht bestätigt |

## `SessionHandoff.Applier`

```text
static interface SessionHandoff.Applier
```

Wendet empfangene Abschnitte auf die Zielsitzung an.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(Map<String, byte[]> sections)` | Stellt den Zustand her. | `sections`: Abschnitte nach Name | – | `IOException`: wenn der Zustand nicht angewendet werden kann |

## `SessionHandoff.Receiver`

```text
static final class SessionHandoff.Receiver implements AutoCloseable
```

Wartende Empfängerseite.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Receiver(InetSocketAddress bind, byte[] pairingKey)` | Öffnet den Empfangsport. | `bind`: Adresse und Port (Port 0 = frei wählen)<br>`pairingKey`: Kopplungsschlüssel, mindestens 16 Bytes | `IOException`: wenn der Port nicht geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Tatsächlich belegter Port. | – | Port | – |
| `void accept(Duration timeout, SessionHandoff.Applier applier)` | Nimmt genau eine Übergabe an und bestätigt sie nach erfolgreichem Anwenden. | `timeout`: Zeitgrenze je Netzschritt<br>`applier`: wendet den Zustand an | – | `IOException`: bei Netzfehlern oder zu großer Nutzlast<br>`SecurityException`: bei falschem Kopplungsschlüssel |
| `void close()` | – | – | – | `IOException` |

## `ShaderBinaryCache`

```text
final class ShaderBinaryCache
```

Persistenter Cache für Shader-Programm-Binaries (`#5561`). Die Dateien liegen unter `<root>/<SHA-256 des Treiber-Fingerprints>/<SHA-256 der Quellen>.bin`. Beim ersten Zugriff werden die Verzeichnisse anderer Fingerprints (Treiberupdate, andere GPU) gelöscht. Beschädigte oder vom Treiber abgelehnte Binaries führen zur Neuübersetzung. Treiber ohne Binärformate übersetzen stets. Schreibfehler sind nicht fatal. Nicht thread-sicher; gedacht für den Render-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderBinaryCache(Path root, ShaderBinaryCache.Backend backend)` | Erzeugt den Cache. | `root`: Cache-Wurzelverzeichnis<br>`backend`: Treiberzugriff | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int program(String vertexSrc, String fragmentSrc, IntSupplier compiler)` | Liefert ein gelinktes Programm: aus dem Cache oder über `compiler`. | `vertexSrc`: Vertex-Quelle<br>`fragmentSrc`: Fragment-Quelle<br>`compiler`: übersetzt und linkt (Programm sollte mit Retrievable-Hint gelinkt sein) | Programmname | – |
| `long compiledCount()` | Zahl der übersetzten Programme. | – | Anzahl | – |
| `long loadedCount()` | Zahl der aus dem Cache geladenen Programme. | – | Anzahl | – |

## `ShaderBinaryCache.Backend`

```text
static interface ShaderBinaryCache.Backend
```

Zugriff auf den Treiber.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String driverFingerprint()` | Kennung aus Hersteller, Renderer und Treiberversion. | – | Fingerprint | – |
| `boolean supportsBinaries()` | Meldet, ob der Treiber Programm-Binaries unterstützt. | – | `true` bei mindestens einem Binärformat | – |
| `ShaderBinaryCache.Binary retrieve(int program)` | Liest das Binary eines gelinkten Programms. | `program`: Programm | Binary oder `null`, wenn der Treiber keines liefert | – |
| `int load(ShaderBinaryCache.Binary binary)` | Erzeugt ein Programm aus einem Binary. | `binary`: Binary | Programm oder `0`, wenn der Treiber es ablehnt | – |

## `ShaderBinaryCache.Binary`

```text
static final record ShaderBinaryCache.Binary
```

Ein Programm-Binary.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `int` | Treiberformat |
| `data` | `byte[]` | Nutzdaten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binary(int format, byte[] data)` | – | `format`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int format()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `ShaderBinaryCache.GlBackend`

```text
static final class ShaderBinaryCache.GlBackend implements ShaderBinaryCache.Backend
```

OpenGL-Zugriff über `glGetProgramBinary` (GL 4.1 bzw. `ARB_get_program_binary`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlBackend()` | Erzeugt das Backend; ein aktueller GL-Kontext wird erst bei der Benutzung verlangt. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String driverFingerprint()` | – | – | – | – |
| `boolean supportsBinaries()` | – | – | – | – |
| `ShaderBinaryCache.Binary retrieve(int program)` | – | `program` | – | – |
| `int load(ShaderBinaryCache.Binary binary)` | – | `binary` | – | – |

## `ShaderDialect`

```text
final enum ShaderDialect
```

Shader-Dialekt eines `RenderDevice`-Backends (`#5423`, `#5426`). Der Dialekt bestimmt die Präambel, die vor jeden backend-neutralen Shader-Rumpf gesetzt wird, sowie die Standard-Genauigkeit der Fragment-Stufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLSL_330_CORE` | Desktop-OpenGL 3.3 Core (`#version 330 core`), volle Float-Genauigkeit. |
| `GLSL_300_ES` | OpenGL ES 3.0 (`#version 300 es`) mit `mediump`-Fragmentgenauigkeit. |
| `GLSL_300_ES_WEBGL2` | WebGL 2 (GLSL ES 3.00) mit `mediump`-Fragmentgenauigkeit. |
| `GLSL_450_VULKAN` | Vulkan-GLSL 4.50 (`#version 450`) für SPIR-V-Erzeugung, volle Float-Genauigkeit (`#4627`). |
| `WGSL` | WGSL für WebGPU (`#5514`); ohne Vorspann. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderDialect[] values()` | – | – | – | – |
| `static ShaderDialect valueOf(String name)` | – | `name` | – | – |
| `String preamble()` | Dialektspezifische Präambel (Versionszeile und Präzisionsqualifizierer). | – | Präambel mit abschließendem Zeilenumbruch | – |
| `boolean mediumPrecision()` | Gibt an, ob Fragment-Berechnungen standardmäßig in `mediump` (FP16) erfolgen. | – | `true` für ES-/WebGL-Dialekte | – |
| `String apply(String body)` | Setzt die Präambel vor einen backend-neutralen Shader-Rumpf. | `body`: Shader-Rumpf ohne `#version`-Zeile | vollständiger Shader-Quelltext im Dialekt | `IllegalArgumentException`: wenn der Rumpf bereits eine `#version`-Zeile enthält |

## `ShaderDialectTranslator`

```text
final class ShaderDialectTranslator
```

GLSL-Dialektübersetzer (`#5481`): wandelt GLSL-330-Core-Shader in GLSL ES 300 und WebGL2-kompatible Varianten um. Schritte: `#version 330 core` → `#version 300 es`; harmlose `#extension`-Zeilen der Desktop-Welt (`GL_ARB_explicit_attrib_location` u. ä., in ES 3.00 Kernfunktion) entfallen; `layout(binding = N)` (erst ab ES 3.1) wird entfernt; anschließend ergänzt der `PrecisionQualifierInjector` Präzisionsangaben. Konstrukte, die ES 3.00 nicht kennt (z. B. `gl_ClipDistance`, `double`, `sampler2DRect`, `textureGather`, Image-/Atomic-Zugriffe), lassen die Übersetzung mit `IllegalArgumentException` scheitern, statt unübersetzbaren Code zu erzeugen (`unsupportedConstructs(String)`). GLSL ES 300 ist die Shader-Sprache von WebGL 2; `ShaderDialect#GLSL_300_ES_WEBGL2` erzeugt daher denselben Quelltext. Zusätzlich gilt für WebGL 2 die strengere Regel, dass keinerlei `#extension`-Zeile übrig bleiben darf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String translate(String glsl330, ShaderDialect target)` | Übersetzt einen GLSL-330-Core-Shader. | `glsl330`: Shader-Quelltext mit `#version 330 core`<br>`target`: Zieldialekt (`ShaderDialect#GLSL_300_ES` oder `ShaderDialect#GLSL_300_ES_WEBGL2`); `ShaderDialect#GLSL_330_CORE` liefert den Quelltext unverändert | Quelltext im Zieldialekt | `IllegalArgumentException`: bei fehlender `#version 330`-Zeile, nicht unterstütztem Zieldialekt oder nicht übersetzbaren Konstrukten |
| `static List<String> unsupportedConstructs(String glsl330)` | Listet Konstrukte, die GLSL ES 300 nicht kennt. | `glsl330`: Shader-Quelltext | Fundstellen (leer, wenn übersetzbar); ebenso nicht harmlose `#extension`-Zeilen | – |

## `ShaderPermutationCache`

```text
final class ShaderPermutationCache implements AutoCloseable
```

Shader-Permutation-Varianten-Manager mit Pre-Warming-Cache (`#1644`). Jede Variante wird durch einen 64-Bit-Bitmask-Key identifiziert (Bit `i` = `Feature` mit Ordinal `i`); der Cache setzt die passenden `#define`s direkt hinter die `#version`-Zeile der Vorlagen. `prewarm(Collection)` kompiliert, linkt und „wärmt“ (Probe-Draw gegen treiberseitig verzögertes Kompilieren) alle aktiven Varianten während des Ladens. `acquire(long)` im Renderloop liefert dann nur noch Cache-Treffer; ein Fehlgriff wird als Laufzeit-Compile gezählt und mit seiner Dauer protokolliert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderPermutationCache(String vertexTemplate, String fragmentTemplate, ShaderPermutationCache.VariantCompiler compiler)` | Erzeugt den Cache. | `vertexTemplate`: Vertex-Vorlage mit `#version`-Zeile<br>`fragmentTemplate`: Fragment-Vorlage mit `#version`-Zeile<br>`compiler`: Übersetzer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long key(ShaderPermutationCache.Feature... features)` | Bildet den Variantenschlüssel aus Merkmalen. | `features`: Merkmale | 64-Bit-Schlüssel | – |
| `static String defines(long key)` | Erzeugt die `#define`-Zeilen eines Schlüssels. | `key`: Variantenschlüssel | Define-Block (eine Zeile je Merkmal) | – |
| `static String specialize(String template, long key)` | Setzt die Defines eines Schlüssels hinter die `#version`-Zeile einer Vorlage. | `template`: Vorlage<br>`key`: Variantenschlüssel | Variantenquelltext | – |
| `int prewarm(Collection<Long> keys)` | Kompiliert und wärmt alle noch nicht vorhandenen Varianten (Ladephase). | `keys`: aktive Variantenschlüssel | Anzahl neu kompilierter Varianten | – |
| `int acquire(long key)` | Liefert das Programm einer Variante (Renderloop). Ein Cache-Fehlgriff kompiliert synchron und wird als Laufzeit-Compile gezählt. | `key`: Variantenschlüssel | Programm-Handle | – |
| `boolean contains(long key)` | Prüft, ob eine Variante im Cache liegt. | `key`: Variantenschlüssel | `true` bei Cache-Treffer | – |
| `int size()` | Anzahl gecachter Varianten. | – | Varianten | – |
| `long runtimeCompiles()` | Anzahl der Compiles, die im Renderloop (Cache-Fehlgriff) stattfanden. | – | Laufzeit-Compiles | – |
| `long maxRuntimeCompileNanos()` | Längster Laufzeit-Compile. | – | Nanosekunden | – |
| `long prewarmNanos()` | Gesamtdauer aller Pre-Warm-Phasen. | – | Nanosekunden | – |
| `static ShaderPermutationCache.VariantCompiler openGl(IntConsumer warmDraw)` | OpenGL-Übersetzer (aktueller GL-3.3-Kontext erforderlich). | `warmDraw`: Probe-Draw mit gebundenem Programm (Renderer-spezifisch: VAO/FBO wie im Spiel), oder `null` für reines Kompilieren | Übersetzer | – |
| `void close()` | – | – | – | – |

## `ShaderPermutationCache.Feature`

```text
static final enum ShaderPermutationCache.Feature
```

Schaltbare Shader-Merkmale (Bit = Ordinal).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SKINNING` | GPU-Skinning über Knochenmatrizen. |
| `INSTANCING` | Hardware-Instancing. |
| `TOON` | Toon-/Cel-Shading. |
| `FOG` | Distanznebel. |
| `ALPHA_TEST` | Alpha-Test mit `discard`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderPermutationCache.Feature[] values()` | – | – | – | – |
| `static ShaderPermutationCache.Feature valueOf(String name)` | – | `name` | – | – |
| `long bit()` | Bit dieses Merkmals im Variantenschlüssel. | – | Bitmaske | – |

## `ShaderPermutationCache.VariantCompiler`

```text
static interface ShaderPermutationCache.VariantCompiler
```

Übersetzt Quelltexte einer Variante in ein Programm.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compile(long key, String vertexSource, String fragmentSource)` | Kompiliert und linkt eine Variante. | `key`: Variantenschlüssel<br>`vertexSource`: Vertex-Shader inkl. `#define`s<br>`fragmentSource`: Fragment-Shader inkl. `#define`s | Programm-Handle | – |
| `void warm(int program)` | Erzwingt die endgültige Treiber-Übersetzung (z. B. Probe-Draw); Standard: nichts. | `program`: Programm-Handle | – | – |
| `void destroy(int program)` | Gibt ein Programm frei. | `program`: Programm-Handle | – | – |

## `ShotPresetRegistry`

```text
final class ShotPresetRegistry
```

Registry benannter Kamera-Schuss-Vorlagen für Regie-Skripte (`#1756`). Eine `ShotTemplate` beschreibt einen Schuss relativ zum Körper eines Akteurs: Abstand hinter und seitlich neben dem Körper-Forward, Höhe relativ zur Augenhöhe sowie Blickwinkel. `bind(String, ActorPose)` löst die Vorlage gegen eine konkrete Akteurspose auf. Wechselt der Akteur, bleibt der relative Schusswinkel identisch; `bodyFrame(ActorPose, ShotPose)` liefert die körperbezogenen Kennwerte zur Prüfung. Konvention: Forward `(sin yaw, 0, cos yaw)`, Rechts `(cos yaw, 0, -sin yaw)`, Y ist oben. Trigonometrie läuft über `DeterministicMath`, damit die Ergebnisse plattformübergreifend identisch sind.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotPresetRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShotPresetRegistry withDefaults()` | Erzeugt eine Registry mit den drei Standard-Vorlagen `over_shoulder_left`, `low_angle_hero` und `dutch_tension`. | – | vorbelegte Registry | – |
| `void register(ShotPresetRegistry.ShotTemplate template)` | Registriert eine Vorlage. | `template`: Vorlage | – | `IllegalArgumentException`: wenn der Name bereits vergeben ist |
| `Optional<ShotPresetRegistry.ShotTemplate> find(String name)` | Sucht eine Vorlage anhand des Namens. | `name`: Vorlagenname | Vorlage, falls vorhanden | – |
| `Set<String> names()` | Liefert die Namen aller registrierten Vorlagen in Registrierungsreihenfolge. | – | unveränderliche Namensmenge | – |
| `ShotPresetRegistry.ShotPose bind(String name, ShotPresetRegistry.ActorPose actor)` | Löst eine Vorlage gegen die aktuelle Pose eines Akteurs in eine Weltpose auf. | `name`: Vorlagenname<br>`actor`: Akteurspose | Kamerapose in Weltkoordinaten | `IllegalArgumentException`: wenn die Vorlage unbekannt ist |
| `static ShotPresetRegistry.BodyFrameShot bodyFrame(ShotPresetRegistry.ActorPose actor, ShotPresetRegistry.ShotPose camera)` | Berechnet die körperbezogenen Kennwerte einer Kamerapose relativ zu einem Akteur. | `actor`: Akteurspose<br>`camera`: Kamerapose in Weltkoordinaten | körperbezogene Kennwerte | – |

## `ShotPresetRegistry.ActorPose`

```text
static final record ShotPresetRegistry.ActorPose
```

Körperbezogene Pose eines Akteurs: Fußpunkt, Blickrichtung (Yaw in Radiant) und Augenhöhe in Metern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Weltposition X des Fußpunkts |
| `y` | `double` | Weltposition Y des Fußpunkts |
| `z` | `double` | Weltposition Z des Fußpunkts |
| `yawRadians` | `double` | Blickrichtung um Y in Radiant |
| `eyeHeight` | `double` | Augenhöhe über dem Fußpunkt in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ActorPose(double x, double y, double z, double yawRadians, double eyeHeight)` | Validiert, dass alle Werte endlich sind und die Augenhöhe nicht negativ ist. | `x`<br>`y`<br>`z`<br>`yawRadians`<br>`eyeHeight` | `IllegalArgumentException`: bei nicht-endlichen Werten oder negativer Augenhöhe |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double yawRadians()` | – | – | – | – |
| `double eyeHeight()` | – | – | – | – |

## `ShotPresetRegistry.BodyFrameShot`

```text
static final record ShotPresetRegistry.BodyFrameShot
```

Körperbezogene Kennwerte eines Schusses, unabhängig von der Weltposition des Akteurs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `forwardMeters` | `double` | Abstand entlang der Körper-Forward-Achse (negativ = hinter dem Körper) |
| `sideMeters` | `double` | seitlicher Versatz nach rechts |
| `heightAboveEye` | `double` | Höhe der Kamera relativ zur Augenhöhe |
| `relativeYaw` | `double` | Blickwinkel relativ zur Körper-Blickrichtung, normalisiert auf `(-pi, pi]` |
| `pitch` | `double` | Neigung in Radiant |
| `roll` | `double` | Kipp-Winkel in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BodyFrameShot(double forwardMeters, double sideMeters, double heightAboveEye, double relativeYaw, double pitch, double roll)` | – | `forwardMeters`<br>`sideMeters`<br>`heightAboveEye`<br>`relativeYaw`<br>`pitch`<br>`roll` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double forwardMeters()` | – | – | – | – |
| `double sideMeters()` | – | – | – | – |
| `double heightAboveEye()` | – | – | – | – |
| `double relativeYaw()` | – | – | – | – |
| `double pitch()` | – | – | – | – |
| `double roll()` | – | – | – | – |

## `ShotPresetRegistry.ShotPose`

```text
static final record ShotPresetRegistry.ShotPose
```

Aufgelöste Kamerapose in Weltkoordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Weltposition X |
| `y` | `double` | Weltposition Y (oben) |
| `z` | `double` | Weltposition Z |
| `yaw` | `double` | Blickrichtung um Y in Radiant |
| `pitch` | `double` | Neigung in Radiant |
| `roll` | `double` | Kipp-Winkel in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotPose(double x, double y, double z, double yaw, double pitch, double roll)` | – | `x`<br>`y`<br>`z`<br>`yaw`<br>`pitch`<br>`roll` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double yaw()` | – | – | – | – |
| `double pitch()` | – | – | – | – |
| `double roll()` | – | – | – | – |

## `ShotPresetRegistry.ShotTemplate`

```text
static final record ShotPresetRegistry.ShotTemplate
```

Schuss-Vorlage relativ zum Körper.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Vorlagenname, z. B. `over_shoulder_left` |
| `behindMeters` | `double` | Abstand hinter dem Körper entlang der Forward-Achse (positiv = dahinter) |
| `sideMeters` | `double` | seitlicher Versatz (positiv = rechts vom Körper) |
| `heightOffsetMeters` | `double` | Höhe relativ zur Augenhöhe (negativ = unterhalb der Augen) |
| `yawOffsetRadians` | `double` | Blickwinkel-Abweichung relativ zur Körper-Blickrichtung |
| `pitchRadians` | `double` | Neigung (positiv = nach oben) |
| `rollRadians` | `double` | Kipp-Winkel um die Blickachse (Dutch-Tilt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShotTemplate(String name, double behindMeters, double sideMeters, double heightOffsetMeters, double yawOffsetRadians, double pitchRadians, double rollRadians)` | Validiert Namen und Zahlenwerte. | `name`<br>`behindMeters`<br>`sideMeters`<br>`heightOffsetMeters`<br>`yawOffsetRadians`<br>`pitchRadians`<br>`rollRadians` | `IllegalArgumentException`: bei leerem Namen oder nicht-endlichen Zahlen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double behindMeters()` | – | – | – | – |
| `double sideMeters()` | – | – | – | – |
| `double heightOffsetMeters()` | – | – | – | – |
| `double yawOffsetRadians()` | – | – | – | – |
| `double pitchRadians()` | – | – | – | – |
| `double rollRadians()` | – | – | – | – |

## `SimultaneousOppositeCardinalFilter`

```text
final class SimultaneousOppositeCardinalFilter
```

SOCD-Cleaner (Simultaneous Opposite Cardinal Directions) für Tastatur-, D-Pad- und Hitbox-Eingaben (`#2434`). Bereinigt gleichzeitige entgegengesetzte Richtungseingaben (`Left+Right`, `Up+Down`) deterministisch und ohne steckende Achsen nach einem der vier umschaltbaren Modi (`Mode`). Nach dem Loslassen einer priorisierten Richtung wird eine weiterhin gehaltene Gegentaste sofort wieder aktiv.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimultaneousOppositeCardinalFilter()` | Erzeugt einen Filter mit `Mode#NEUTRAL`. | – | – |
| `SimultaneousOppositeCardinalFilter(SimultaneousOppositeCardinalFilter.Mode mode)` | Erzeugt einen Filter mit dem angegebenen Modus. | `mode`: SOCD-Modus | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SimultaneousOppositeCardinalFilter.Mode mode()` | Aktueller Bereinigungsmodus. | – | Modus | – |
| `void setMode(SimultaneousOppositeCardinalFilter.Mode mode)` | Schaltet den Bereinigungsmodus im laufenden Betrieb um und wertet den aktuellen Rohzustand sofort neu aus. | `mode`: neuer SOCD-Modus | – | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput current()` | Zuletzt bereinigter Richtungszustand. | – | aktueller `ResolvedInput` | – |
| `void reset()` | Setzt alle gehaltenen Rohzustände und Sequenznummern auf Neutral zurück. | – | – | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filter(boolean left, boolean right, boolean down, boolean up)` | Verarbeitet rohe Kardinal-Eingaben (z. B. Hitbox-Taster) und liefert den bereinigten Zustand. | `left`: Links gedrückt<br>`right`: Rechts gedrückt<br>`down`: Unten gedrückt<br>`up`: Oben gedrückt | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterKeyboard(InputManager input, int leftKey, int rightKey, int downKey, int upKey)` | Liest beliebige Tastaturcodes aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager<br>`leftKey`: GLFW-Taste für Links<br>`rightKey`: GLFW-Taste für Rechts<br>`downKey`: GLFW-Taste für Unten<br>`upKey`: GLFW-Taste für Oben | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterKeyboardWasd(InputManager input)` | Liest WASD-Tasten aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterKeyboardArrows(InputManager input)` | Liest Pfeiltasten aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterDpad(InputManager input, int joystickId)` | Liest die D-Pad-Tasten eines Gamepads aus einem `InputManager` und bereinigt sie. | `input`: Input-Manager<br>`joystickId`: Gamepad-Slot | bereinigter `ResolvedInput` | – |
| `SimultaneousOppositeCardinalFilter.ResolvedInput filterHitbox(boolean left, boolean right, boolean down, boolean up)` | Bereinigt direkte Hitbox-Signale (Alias für `filter(boolean, boolean, boolean, boolean)`). | `left`: Links gedrückt<br>`right`: Rechts gedrückt<br>`down`: Unten gedrückt<br>`up`: Oben gedrückt | bereinigter `ResolvedInput` | – |

## `SimultaneousOppositeCardinalFilter.DeviceKind`

```text
static final enum SimultaneousOppositeCardinalFilter.DeviceKind
```

Eingabegerätetyp zur Einordnung bzw. Simulation von Eingabequellen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Tastatur-Eingabe (z. B. WASD oder Pfeiltasten). |
| `DPAD` | Gamepad-Steuerkreuz (D-Pad). |
| `HITBOX` | Leverless-/Hitbox-Controller. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SimultaneousOppositeCardinalFilter.DeviceKind[] values()` | – | – | – | – |
| `static SimultaneousOppositeCardinalFilter.DeviceKind valueOf(String name)` | – | `name` | – | – |

## `SimultaneousOppositeCardinalFilter.Mode`

```text
static final enum SimultaneousOppositeCardinalFilter.Mode
```

Bereinigungsmodus für entgegengesetzte Kardinalrichtungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEUTRAL` | `Left+Right → Neutral`, `Up+Down → Neutral`. |
| `LAST_INPUT_PRIORITY` | Zuletzt gedrückte Richtung gewinnt; exakt gleichzeitiger Druck ergibt Neutral. |
| `UP_PRIORITY` | Vertikal gewinnt `Up` immer über `Down`; horizontal neutral. |
| `FIRST_INPUT_PRIORITY` | Zuerst gedrückte Richtung bleibt aktiv; exakt gleichzeitiger Druck ergibt Neutral. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SimultaneousOppositeCardinalFilter.Mode[] values()` | – | – | – | – |
| `static SimultaneousOppositeCardinalFilter.Mode valueOf(String name)` | – | `name` | – | – |

## `SimultaneousOppositeCardinalFilter.ResolvedInput`

```text
static final record SimultaneousOppositeCardinalFilter.ResolvedInput
```

Bereinigter Richtungszustand eines Frames ohne widersprüchliche Achsen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `boolean` | bereinigtes Links |
| `right` | `boolean` | bereinigtes Rechts |
| `down` | `boolean` | bereinigtes Unten |
| `up` | `boolean` | bereinigtes Oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResolvedInput(boolean left, boolean right, boolean down, boolean up)` | Validiert, dass keine entgegengesetzten Richtungen gleichzeitig aktiv sind. | `left`: Links<br>`right`: Rechts<br>`down`: Unten<br>`up`: Oben | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int axisX()` | Horizontale Achse in `{-1, 0, +1}`. | – | `-1` (Links), `0` (Neutral) oder `+1` (Rechts) | – |
| `int axisY()` | Vertikale Achse in `{-1, 0, +1}`. | – | `-1` (Unten), `0` (Neutral) oder `+1` (Oben) | – |
| `int numpadDirection()` | Numpad-Richtung (`1..9`, neutral `5`). | – | Numpad-Richtung | – |
| `boolean isNeutral()` | Ob keine Richtung aktiv ist. | – | `true` bei Neutralstellung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean left()` | – | – | – | – |
| `boolean right()` | – | – | – | – |
| `boolean down()` | – | – | – | – |
| `boolean up()` | – | – | – | – |

## `SoakTestRunner`

```text
final class SoakTestRunner
```

Deterministischer Soak- und Langzeit-Stress-Test-Runner (`#3233`). Führt eine feste Anzahl virtueller Game-Ticks (Standard: `100.000`) mit periodischen Szenenwechseln und Auto-Saves aus, überwacht Tick-Latenzen sowie Live-Heap nach GC-Stabilisierung und bestimmt per linearer Regression (OLS) die Heap-Steigung in `MB/h`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoakTestRunner.SoakReport run(SoakTestRunner.Config config, SoakTestRunner.SoakWorkload workload)` | Führt einen deterministischen Soak-Lauf aus und liefert Heap-Regression sowie Frame-Zeit-Kennzahlen. | `config`: Laufkonfiguration<br>`workload`: deterministische Simulationslast | vollständiger Soak-Bericht | – |
| `static double[] linearRegression(double[] xs, double[] ys)` | Berechnet eine gewöhnliche lineare Regression `y = slope * x + intercept`. | `xs`: X-Werte (mindestens 2 Punkte)<br>`ys`: Y-Werte (gleiche Länge wie `xs`) | zweielementiges Array `[slope, intercept]` | – |
| `static SoakTestRunner.SoakWorkload createDefaultSceneParticleWorkload(long seed)` | Erstellt eine deterministische Standard-Workload mit `SceneGraph` und `ParticleSystem`. | `seed`: Start-Seed für Partikel- und Szenenwechsel | betriebsbereite `SoakWorkload` | – |

## `SoakTestRunner.Config`

```text
static final record SoakTestRunner.Config
```

Konfiguration für einen Soak-Lauf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalTicks` | `long` | Gesamtanzahl virtueller Ticks (`> 0`) |
| `fixedDeltaSeconds` | `double` | virtuelle Tick-Dauer in Sekunden (`> 0`) |
| `warmupTicks` | `long` | Aufwärm-Ticks vor Beginn der Heap-Proben (`>= 0`) |
| `sampleIntervalTicks` | `long` | Abstand zwischen Heap-Proben in Ticks (`> 0`) |
| `sceneSwitchIntervalTicks` | `long` | Abstand zwischen Szenenwechseln (`<= 0` deaktiviert) |
| `autoSaveIntervalTicks` | `long` | Abstand zwischen Auto-Saves (`<= 0` deaktiviert) |
| `triggerGcBeforeSample` | `boolean` | ob vor jeder Heap-Probe ein GC zur Live-Set-Bereinigung ausgelöst wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(long totalTicks, double fixedDeltaSeconds, long warmupTicks, long sampleIntervalTicks, long sceneSwitchIntervalTicks, long autoSaveIntervalTicks, boolean triggerGcBeforeSample)` | Validiert alle Konfigurationsparameter. | `totalTicks`: Gesamtanzahl Ticks<br>`fixedDeltaSeconds`: Tick-Dauer<br>`warmupTicks`: Aufwärm-Ticks<br>`sampleIntervalTicks`: Proben-Intervall<br>`sceneSwitchIntervalTicks`: Szenenwechsel-Intervall<br>`autoSaveIntervalTicks`: Auto-Save-Intervall<br>`triggerGcBeforeSample`: GC vor Heap-Probe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoakTestRunner.Config defaultHundredThousand()` | Standardkonfiguration für den 100.000-Tick-Soak-Test (60 Hz, 100 Szenenwechsel, 40 Auto-Saves). | – | Standardkonfiguration | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalTicks()` | – | – | – | – |
| `double fixedDeltaSeconds()` | – | – | – | – |
| `long warmupTicks()` | – | – | – | – |
| `long sampleIntervalTicks()` | – | – | – | – |
| `long sceneSwitchIntervalTicks()` | – | – | – | – |
| `long autoSaveIntervalTicks()` | – | – | – | – |
| `boolean triggerGcBeforeSample()` | – | – | – | – |

## `SoakTestRunner.HeapSample`

```text
static final record SoakTestRunner.HeapSample
```

Einzelne Live-Heap-Stichprobe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Tick-Index der Messung |
| `virtualHours` | `double` | verstrichene virtuelle Spielzeit in Stunden |
| `liveHeapBytes` | `long` | gemessener genutzter Java-Heap in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeapSample(long tick, double virtualHours, long liveHeapBytes)` | – | `tick`<br>`virtualHours`<br>`liveHeapBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double liveHeapMiB()` | Genutzter Heap in MiB (`1 MiB = 1.048.576 Byte`). | – | Heap in MiB | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `double virtualHours()` | – | – | – | – |
| `long liveHeapBytes()` | – | – | – | – |

## `SoakTestRunner.SoakReport`

```text
static final record SoakTestRunner.SoakReport
```

Zusammenfassung eines abgeschlossenen Soak-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalTicks` | `long` | ausgeführte Ticks |
| `virtualHours` | `double` | simulierte Spielzeit in Stunden |
| `sceneSwitches` | `int` | Anzahl durchgeführter Szenenwechsel |
| `autoSaves` | `int` | Anzahl durchgeführter Auto-Saves |
| `samples` | `List<SoakTestRunner.HeapSample>` | aufgezeichnete Heap-Stichproben nach dem Warmup |
| `heapSlopeMbPerHour` | `double` | Steigung des linearen Fits in MiB/h |
| `heapInterceptMb` | `double` | Achsenabschnitt des linearen Fits in MiB |
| `meanTickMs` | `double` | mittlere Tick-Ausführungszeit in Millisekunden |
| `p95TickMs` | `double` | 95.-Perzentil der Tick-Zeit in Millisekunden |
| `p99TickMs` | `double` | 99.-Perzentil der Tick-Zeit in Millisekunden |
| `maxTickMs` | `double` | maximale Tick-Zeit in Millisekunden |
| `finalStateHash` | `long` | abschließender Zustandshash der Workload |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoakReport(long totalTicks, double virtualHours, int sceneSwitches, int autoSaves, List<SoakTestRunner.HeapSample> samples, double heapSlopeMbPerHour, double heapInterceptMb, double meanTickMs, double p95TickMs, double p99TickMs, double maxTickMs, long finalStateHash)` | – | `totalTicks`<br>`virtualHours`<br>`sceneSwitches`<br>`autoSaves`<br>`samples`<br>`heapSlopeMbPerHour`<br>`heapInterceptMb`<br>`meanTickMs`<br>`p95TickMs`<br>`p99TickMs`<br>`maxTickMs`<br>`finalStateHash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalTicks()` | – | – | – | – |
| `double virtualHours()` | – | – | – | – |
| `int sceneSwitches()` | – | – | – | – |
| `int autoSaves()` | – | – | – | – |
| `List<SoakTestRunner.HeapSample> samples()` | – | – | – | – |
| `double heapSlopeMbPerHour()` | – | – | – | – |
| `double heapInterceptMb()` | – | – | – | – |
| `double meanTickMs()` | – | – | – | – |
| `double p95TickMs()` | – | – | – | – |
| `double p99TickMs()` | – | – | – | – |
| `double maxTickMs()` | – | – | – | – |
| `long finalStateHash()` | – | – | – | – |

## `SoakTestRunner.SoakWorkload`

```text
static interface SoakTestRunner.SoakWorkload
```

Vom `SoakTestRunner` getriebene deterministische Last.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onTick(long tick, double dt)` | Führt einen einzelnen Simulations-Tick aus. | `tick`: 0-basierter Tick-Index<br>`dt`: feste Schrittweite in Sekunden | – | – |
| `void onSceneSwitch(long tick, int sceneIndex)` | Führt einen Szenenwechsel aus. | `tick`: aktueller Tick<br>`sceneIndex`: 1-basierter Zähler des Szenenwechsels | – | – |
| `void onAutoSave(long tick, int saveIndex)` | Führt einen Auto-Save aus. | `tick`: aktueller Tick<br>`saveIndex`: 1-basierter Zähler des Auto-Saves | – | – |
| `long stateHash()` | Liefert einen deterministischen Zustandshash für Reproduzierbarkeitsprüfungen. | – | 64-Bit-Zustandshash | – |

## `SoftwareRasterizer`

```text
final class SoftwareRasterizer
```

Headless Referenz-Rasterisierer, auf dem alle mitgelieferten `RenderDevice`-Backends ausführen (`#5423`). Implementiert die für KAGAYAKI relevante Teilmenge der OpenGL-Semantik: Viewport-Transformation, Pixelzentren bei `+0,5`, Top-Left-Füllregel, baryzentrische Farbinterpolation, Scissor-Test sowie Premultiplied-/Additiv-Blending. Bei `mediump`-Dialekten wird die interpolierte Fragmentfarbe wie auf ES-/WebGL-Hardware auf FP16 gerundet; dadurch entstehen dieselben kleinen Abweichungen wie zwischen echten GL- und GLES-Treibern.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoftwareRasterizer(boolean mediumPrecision)` | Erzeugt einen Rasterisierer. | `mediumPrecision`: ob Fragmentfarben auf FP16 (`mediump`) gerundet werden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean mediumPrecision()` | Gibt an, ob dieser Rasterisierer mit `mediump`-Genauigkeit arbeitet. | – | `true` bei FP16-Fragmentgenauigkeit | – |
| `void execute(RenderCommandBuffer buffer, RenderTarget target)` | Führt alle Befehle eines Puffers auf einem Target aus. Der Zustand (Viewport = ganzes Target, Scissor aus, `RenderBlendMode#REPLACE`) wird pro Aufruf zurückgesetzt. | `buffer`: Befehlspuffer<br>`target`: Ziel | – | – |

## `SpscRingBuffer`

```text
final class SpscRingBuffer<E> extends SpscPad3<E> implements LockFreeRingBuffer<E>
```

Wait-free Single-Producer / Single-Consumer-Ringpuffer mit 128-Byte-Cache-Line-Padding (`#3433`). Genau ein Producer-Thread darf `offer(Object)` aufrufen und genau ein Consumer-Thread darf `poll()`, `peek()` oder `drain(Consumer, int)` aufrufen. Die Synchronisation erfolgt ausschließlich über `VarHandle` Acquire/Release-Operationen (0 `synchronized`-Blöcke) und ein Lookahead-Verfahren zur Vermeidung unnötiger Cache-Line-Misses.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_CAPACITY` | `int` | `1073741824` | Maximal unterstützte Kapazität (größte positive Zweierpotenz in 32-Bit-Arrays). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpscRingBuffer(int requestedCapacity)` | Erzeugt einen SPSC-Ringpuffer mit mindestens der gewünschten Kapazität (aufgerundet auf die nächste Zweierpotenz, mindestens 2). | `requestedCapacity`: Mindestkapazität (&gt;= 1) | `IllegalArgumentException`: wenn `requestedCapacity < 1` oder `> MAX_CAPACITY` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean offer(E element)` | `{@inheritDoc}` | `element` | – | – |
| `E poll()` | `{@inheritDoc}` | – | – | – |
| `E peek()` | `{@inheritDoc}` | – | – | – |
| `int drain(Consumer<? super E> consumer, int limit)` | `{@inheritDoc}` | `consumer`<br>`limit` | – | – |
| `int capacity()` | `{@inheritDoc}` | – | – | – |
| `int size()` | `{@inheritDoc}` | – | – | – |
| `boolean isEmpty()` | `{@inheritDoc}` | – | – | – |

## `StartupArchive`

```text
final record StartupArchive
```

Startabbild über AppCDS (`#5552`): erzeugt die JVM-Optionen, um ein dynamisches Class-Data-Sharing-Archiv beim ersten Lauf zu schreiben und bei späteren Starts zu nutzen. Die Klasse startet selbst keine JVM und misst nichts; das Archiv wirkt nur für Klassen aus JAR-Dateien (Standalone-Build), nicht für Klassenverzeichnisse. CRaC-Checkpoints sind nicht enthalten: das auf dieser Maschine verfügbare JDK 21 bietet kein CRaC.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | absolute, normalisierte Archivdatei |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"kagayaki.jsa"` | Dateiname des Archivs im Zielverzeichnis. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StartupArchive(Path file)` | Normalisiert den Pfad auf eine absolute Form. | `file` | `NullPointerException`: wenn `file` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StartupArchive in(Path directory)` | Liefert das Archiv im angegebenen Verzeichnis unter `FILE_NAME`. | `directory`: Verzeichnis, in dem das Archiv liegt | Archivbeschreibung | – |
| `List<String> dumpOptions()` | Liefert die Optionen, mit denen ein Lauf das Archiv beim Beenden schreibt. | – | JVM-Optionen für den Dump-Lauf | – |
| `List<String> useOptions()` | Liefert die Optionen, mit denen ein Lauf das vorhandene Archiv nutzt. | – | JVM-Optionen für den Nutzungslauf | – |
| `boolean isPresent()` | Prüft, ob die Archivdatei vorhanden ist. | – | `true`, wenn eine reguläre Datei am Pfad liegt | – |
| `List<String> launchOptions()` | Liefert die Nutzungsoptionen nur, wenn das Archiv existiert; sonst startet die JVM ohne Abbild. | – | `useOptions()` oder eine leere Liste | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |

## `StartupConfig`

```text
final record StartupConfig
```

Konfiguration des Startbildschirms (`#5621d`), im Standalone-Betrieb aus dem `startup:`-Block der `main.vjava` gelesen. startup: title = "Schneewittchen" subtitle = "Ein Märchen" logo = "assets/logo.png" background = "#101820" min\_duration = 2.0 progress\_bar = true skip\_key = space Die Einträge erreichen die Engine als `startup.<schlüssel>`-Konfigurationswerte (wie beim `theme`-Block). Unbekannte Schlüssel und ungültige Werte führen zu einer `IllegalArgumentException`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | `false` unterdrückt den Startbildschirm vollständig |
| `title` | `String` | Titel (nie `null`) |
| `subtitle` | `String` | Untertitel (leer = keiner) |
| `logo` | `String` | Logo-Pfad relativ zum Projekt (leer = kein Logo) |
| `background` | `String` | Hintergrund: Farbe `#rrggbb` bzw. `#rrggbbaa` oder Bildpfad |
| `minDurationSeconds` | `double` | Mindestdauer in Sekunden (≥ 0), gemessen ab Fenstererzeugung |
| `progressBar` | `boolean` | Ladebalken sichtbar |
| `skipKey` | `String` | Taste zum Überspringen der Mindestdauer (`space`, `enter`, `escape`, `any`, `none`) |
| `reducedMotion` | `StartupConfig.ReducedMotion` | Reduced-Motion-Auswahl |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BACKGROUND` | `String` | `"#0d0e15"` | Standard-Hintergrundfarbe (dunkles Anthrazit). |
| `DEFAULT_MIN_DURATION_SECONDS` | `double` | `1.5` | Standard-Mindestdauer in Sekunden. |
| `MAX_MIN_DURATION_SECONDS` | `double` | `30.0` | Obergrenze der Mindestdauer in Sekunden. |
| `ANY_KEY` | `int` | `-1` | Pseudo-Tastencode: jede Taste überspringt. |
| `NO_KEY` | `int` | `-2` | Pseudo-Tastencode: keine Überspringen-Taste. |
| `KEY_PREFIX` | `String` | `"startup."` | Präfix der Konfigurationsschlüssel im `config`-Namensraum. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StartupConfig(boolean enabled, String title, String subtitle, String logo, String background, double minDurationSeconds, boolean progressBar, String skipKey, StartupConfig.ReducedMotion reducedMotion)` | Validiert und normalisiert die Felder. | `enabled`<br>`title`<br>`subtitle`<br>`logo`<br>`background`<br>`minDurationSeconds`<br>`progressBar`<br>`skipKey`<br>`reducedMotion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StartupConfig defaults(String title, String subtitle)` | Liefert die Standardkonfiguration. | `title`: Titel<br>`subtitle`: Untertitel (leer = keiner) | Standardwerte mit `DEFAULT_MIN_DURATION_SECONDS` | – |
| `static StartupConfig fromConfigValues(StartupConfig base, Map<String, String> configValues)` | Überlagert `base` mit den `startup.*`-Einträgen aus `configValues`. | `base`: Ausgangswerte (Standard bzw. Projekttitel)<br>`configValues`: zusammengeführte `config`-Werte eines Skripts (andere Schlüssel werden ignoriert) | überlagerte Konfiguration; `base`, wenn kein `startup.*`-Eintrag vorkommt | `IllegalArgumentException`: bei unbekannten Schlüsseln oder ungültigen Werten |
| `boolean backgroundIsColor()` | Liefert, ob `background()` eine Farbe (und kein Bildpfad) ist. | – | `true` bei `#rrggbb` bzw. `#rrggbbaa` | – |
| `int skipKeyCode()` | Liefert den GLFW-Tastencode der Überspringen-Taste. | – | GLFW-Code, `ANY_KEY` oder `NO_KEY` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String subtitle()` | – | – | – | – |
| `String logo()` | – | – | – | – |
| `String background()` | – | – | – | – |
| `double minDurationSeconds()` | – | – | – | – |
| `boolean progressBar()` | – | – | – | – |
| `String skipKey()` | – | – | – | – |
| `StartupConfig.ReducedMotion reducedMotion()` | – | – | – | – |

## `StartupConfig.ReducedMotion`

```text
static final enum StartupConfig.ReducedMotion
```

Auswahl für Bewegungsreduktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUTO` | Systemeinstellung bzw. Property `kagayaki.reducedMotion` / Umgebungsvariable entscheidet. |
| `ON` | Immer nur Cross-Fade. |
| `OFF` | Immer volle Bewegung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StartupConfig.ReducedMotion[] values()` | – | – | – | – |
| `static StartupConfig.ReducedMotion valueOf(String name)` | – | `name` | – | – |

## `StartupOverlay`

```text
interface StartupOverlay
```

Entkopplungsschnittstelle für den Startbildschirm (`#5621d`): `EngineApplication` treibt ihn ab dem ersten gerenderten Frame nach der Fenstererzeugung an, ohne von der Implementierung im Paket `tools` abzuhängen. Der Startbildschirm blockiert weder Simulation noch Eingabe.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dtSeconds, InputManager input)` | Schreitet Zeit und Animation voran und wertet die Überspringen-Taste aus. | `dtSeconds`: verstrichene Wanduhrzeit in Sekunden<br>`input`: Eingabe-Manager für die Überspringen-Taste (darf `null` sein) | – | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textures)` | Zeichnet den Startbildschirm über den aktuellen Frame in logischen Koordinaten der Pipeline. | `pipeline`: initialisierte 2D-Pipeline, deren Frame gerade offen ist<br>`fontManager`: Schrift-Manager (darf `null` sein: eingebauter Fallback)<br>`textures`: Textur-Manager für Logo und Hintergrundbild (darf `null` sein) | – | – |
| `boolean isActive()` | Liefert, ob der Startbildschirm noch sichtbar ist (inklusive Ausblendung). | – | `true`, solange gezeichnet werden muss | – |
| `void reportProgress(float fraction)` | Meldet den Ladefortschritt. | `fraction`: Fortschritt in `[0, 1]` | – | – |
| `void markLoadingComplete()` | Meldet, dass das Laden abgeschlossen ist; der Startbildschirm darf nach der Mindestdauer ausblenden. | – | – | – |

## `StateHashDivergence`

```text
final class StateHashDivergence
```

Findet den ersten divergierenden Tick zwischen zwei Referenzläufen (`#5499`). Meldet Tick und die erste abweichende Variable, damit CI-Berichte die Ursache benennen. Der Vergleich ist rein datengetrieben. Das Laden goldener Referenzdateien und das CI-Gate sind nicht Teil dieser Klasse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<StateHashDivergence.Divergence> firstDivergence(long[] expectedHashes, long[] actualHashes, List<Map<String, String>> expectedVars, List<Map<String, String>> actualVars)` | Vergleicht Hash-Sequenzen und liefert die erste Abweichung. | `expectedHashes`: Hashes der Referenz pro Tick<br>`actualHashes`: Hashes des aktuellen Laufs pro Tick<br>`expectedVars`: Variablenzustand der Referenz pro Tick (Name zu kanonischem Wert)<br>`actualVars`: Variablenzustand des aktuellen Laufs pro Tick | erste Abweichung oder leer, wenn alle Ticks übereinstimmen | `IllegalArgumentException`: bei ungleich langen Eingaben |

## `StateHashDivergence.Divergence`

```text
static final record StateHashDivergence.Divergence
```

Erster Unterschied zwischen zwei Läufen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Logik-Tick der ersten Abweichung |
| `variable` | `String` | erste abweichende Variable in alphabetischer Reihenfolge, `<hash>` wenn nur der Tick-Hash abweicht |
| `expectedHash` | `long` | Referenz-Hash |
| `actualHash` | `long` | Hash des aktuellen Laufs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Divergence(long tick, String variable, long expectedHash, long actualHash)` | – | `tick`<br>`variable`<br>`expectedHash`<br>`actualHash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `String variable()` | – | – | – | – |
| `long expectedHash()` | – | – | – | – |
| `long actualHash()` | – | – | – | – |

## `StaticPluginRegistry`

```text
final class StaticPluginRegistry
```

Statische Plugin-Registrierung für AOT-Ziele (`#5550`): ersetzt `java.util.ServiceLoader`-Lookups durch eine feste Liste von Fabriken. Die Klasse nutzt weder Reflexion noch `META-INF/services`, daher braucht ein natives Build keine Reflexionskonfiguration, um Plugins zu finden. Die Liste wird vom Aufrufer beim Start übergeben; eine zur Build-Zeit generierte Fassung ist noch nicht vorhanden. Doppelte oder leere Plugin-Kennungen werden abgewiesen, bevor ein Plugin registriert wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StaticPluginRegistry of(List<Supplier<? extends EnginePlugin>> factories)` | Erzeugt eine Registrierung aus festen Plugin-Fabriken in der übergebenen Reihenfolge. | `factories`: Fabriken, je eine pro Plugin; `null`-Einträge sind verboten | unveränderliche Registrierung | `NullPointerException`: wenn die Liste oder ein Eintrag `null` ist |
| `List<EnginePlugin> instantiate()` | Erzeugt alle Plugins in Reihenfolge und prüft ihre Kennungen. | – | neue Plugin-Instanzen | `IllegalStateException`: wenn eine Kennung leer oder doppelt vorkommt |
| `int registerAll(PluginRegistry registry)` | Registriert alle Plugins in der übergebenen Registry. | `registry`: Ziel-Registry | Anzahl registrierter Plugins | – |

## `StreamControlBackchannel`

```text
final class StreamControlBackchannel
```

Zuverlässiger, geordneter Rückkanal für Cloud-Streaming (`#6050`). Überträgt Bedienereignisse (`ControlEvent`: Zeiger, Tasten, Steuerbefehle) vom Browser-Client zum Streaming-Host. Die Klasse implementiert die Zuverlässigkeits- und Ordnungsschicht über einem unzuverlässigen Datagramm-Transport (`DatagramSink`), wie ihn ein WebRTC-Datenkanal im Modus `ordered=false, maxRetransmits=0` oder UDP bereitstellt: fortlaufende Sequenznummern, Sendefenster, kumulative + selektive Bestätigungen (64-Bit-Maske), Zeitüberschreitungs-Wiederholung, Duplikat- und Integritätsprüfung (CRC-32 über `PortableBinaryWriter`) sowie In-Order-Auslieferung auf Host-Seite. Die WebRTC-Anbindung selbst (ICE/DTLS/SCTP) ist nicht Teil dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA_TAG` | `String` | `"kag.ctl"` | Schemakennung der Datagramme. |
| `SCHEMA_VERSION` | `int` | `1` | Schemaversion der Datagramme. |

## `StreamControlBackchannel.ClientSender`

```text
static final class StreamControlBackchannel.ClientSender
```

Client-Seite: nummeriert Ereignisse, sendet im Fenster und wiederholt unbestätigte Datagramme.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClientSender(StreamControlBackchannel.DatagramSink out, int window, long retransmitNanos)` | Erzeugt den Sender. | `out`: Transport zum Host<br>`window`: maximale Anzahl unbestätigter Ereignisse (`1..64`)<br>`retransmitNanos`: Wartezeit bis zur Wiederholung (`> 0`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void offer(StreamControlBackchannel.ControlEvent event)` | Stellt ein Ereignis zum Senden ein; gesendet wird beim nächsten `poll(long)`. | `event`: Ereignis | – | – |
| `void poll(long nowNanos)` | Sendet neue Ereignisse im Fenster und wiederholt zeitüberschrittene. | `nowNanos`: aktuelle monotone Zeit | – | – |
| `void onDatagram(byte[] datagram)` | Verarbeitet eine Bestätigung des Hosts; beschädigte oder fremde Datagramme werden verworfen. | `datagram`: empfangene Bytes | – | – |
| `int outstanding()` | Liefert die Anzahl noch nicht bestätigter oder noch nicht gesendeter Ereignisse. | – | offene Ereignisse | – |
| `long retransmissions()` | Liefert die Anzahl wiederholter Datagramme. | – | Wiederholungen | – |
