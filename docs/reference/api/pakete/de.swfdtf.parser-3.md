# `de.swfdtf.parser`: VJavaAst.InputStatement bis VJavaBudgetScheduler

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VJavaAst.InputStatement`

```text
static final record VJavaAst.InputStatement implements VJavaAst.Statement
```

Prompts the player for text input stored into a state variable.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetVar` | `String` | target state variable name |
| `prompt` | `String` | prompt text |
| `defaultValue` | `String` | default input text |
| `allowChars` | `String` | optional allowed-character filter |
| `maxLength` | `int` | maximum input length |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputStatement(String targetVar, String prompt, String defaultValue, String allowChars, int maxLength, String sourceFile, int lineNumber)` | – | `targetVar`<br>`prompt`<br>`defaultValue`<br>`allowChars`<br>`maxLength`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetVar()` | – | – | – | – |
| `String prompt()` | – | – | – | – |
| `String defaultValue()` | – | – | – | – |
| `String allowChars()` | – | – | – | – |
| `int maxLength()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.JavaBlockNode`

```text
static final record VJavaAst.JavaBlockNode
```

Embedded native Java block (`@->{ ... }<<`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | generated or explicit block identifier |
| `description` | `String` | optional block description text |
| `code` | `String` | raw Java source inside the block |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based starting line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JavaBlockNode(String id, String description, String code, String sourceFile, int lineNumber)` | Validates ID and normalizes optional strings. | `id`<br>`description`<br>`code`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.JavaBlockStatement`

```text
static final record VJavaAst.JavaBlockStatement implements VJavaAst.Statement
```

Statement executing an embedded native Java block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `block` | `VJavaAst.JavaBlockNode` | compiled Java block AST node |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JavaBlockStatement(VJavaAst.JavaBlockNode block, String sourceFile, int lineNumber)` | – | `block`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaAst.JavaBlockNode block()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.JumpStatement`

```text
static final record VJavaAst.JumpStatement implements VJavaAst.Statement
```

Unconditional jump to another label (`jump <target>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetLabel` | `String` | target label name or expression |
| `isExpression` | `boolean` | whether `targetLabel` should be evaluated as an expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JumpStatement(String targetLabel, boolean isExpression, String sourceFile, int lineNumber)` | – | `targetLabel`<br>`isExpression`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean isExpression()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.KnockbackStatement`

```text
static final record VJavaAst.KnockbackStatement implements VJavaAst.Statement
```

Knockback impulse with temporary invulnerability (`knockback <tag> vx <x> vy <y>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `vx` | `double` | horizontal impulse velocity |
| `vy` | `double` | vertical impulse velocity |
| `invulnSeconds` | `double` | invulnerability window in seconds |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KnockbackStatement(String tag, double vx, double vy, double invulnSeconds, String sourceFile, int lineNumber)` | – | `tag`<br>`vx`<br>`vy`<br>`invulnSeconds`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double vx()` | – | – | – | – |
| `double vy()` | – | – | – | – |
| `double invulnSeconds()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.LabelNode`

```text
static final record VJavaAst.LabelNode
```

Script label containing sequential VN statements (`label start:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | label name |
| `statements` | `List<VJavaAst.Statement>` | ordered statements inside the label |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelNode(String name, List<VJavaAst.Statement> statements, String sourceFile, int lineNumber)` | Validates label name and copies statements list. | `name`<br>`statements`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAst.Statement> statements()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.LayeredEntry`

```text
static sealed interface VJavaAst.LayeredEntry
```

Entry inside a `LayeredImageDef`.

## `VJavaAst.LayeredImageDef`

```text
static final record VJavaAst.LayeredImageDef
```

Multi-layered composite sprite definition (`layeredimage lena:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | layered image tag name |
| `entries` | `List<VJavaAst.LayeredEntry>` | ordered layer entries |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LayeredImageDef(String name, List<VJavaAst.LayeredEntry> entries, String sourceFile, int lineNumber)` | Validates name and copies entries list. | `name`<br>`entries`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAst.LayeredEntry> entries()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Light3DStatement`

```text
static final record VJavaAst.Light3DStatement implements VJavaAst.Statement
```

Places or removes a point light (`light3d <id> at <x> <y> <z> ...` or `light3d <id> off`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | light identifier |
| `position` | `List<String>` | three coordinate expressions, empty for `off` |
| `color` | `String` | colour (`#rrggbb` or expression) |
| `strength` | `String` | brightness expression |
| `range` | `String` | reach expression in metres |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light3DStatement(String id, List<String> position, String color, String strength, String range, String sourceFile, int lineNumber)` | Copies the position list. | `id`<br>`position`<br>`color`<br>`strength`<br>`range`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<String> position()` | – | – | – | – |
| `String color()` | – | – | – | – |
| `String strength()` | – | – | – | – |
| `String range()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.LocalVarStatement`

```text
static final record VJavaAst.LocalVarStatement implements VJavaAst.Statement
```

Frame-scoped local variable assignment (`local $tmp = <expr>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `varName` | `String` | variable name |
| `expression` | `String` | initializer expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalVarStatement(String varName, String expression, String sourceFile, int lineNumber)` | – | `varName`<br>`expression`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String varName()` | – | – | – | – |
| `String expression()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.MatchCase`

```text
static final record VJavaAst.MatchCase
```

Single `case <pattern>:` arm inside a `MatchStatement`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `patternExpr` | `String` | pattern expression compared for equality against the match subject |
| `body` | `List<VJavaAst.Statement>` | arm body statements |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MatchCase(String patternExpr, List<VJavaAst.Statement> body, String sourceFile, int lineNumber)` | Copies case body statements defensively. | `patternExpr`<br>`body`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String patternExpr()` | – | – | – | – |
| `List<VJavaAst.Statement> body()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.MatchStatement`

```text
static final record VJavaAst.MatchStatement implements VJavaAst.Statement
```

Pattern-matching control-flow statement (`match <expr>:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `subjectExpr` | `String` | expression evaluated once and matched against each case |
| `cases` | `List<VJavaAst.MatchCase>` | ordered case arms |
| `defaultBody` | `List<VJavaAst.Statement>` | optional default branch statements (`null` when `default:` is omitted) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MatchStatement(String subjectExpr, List<VJavaAst.MatchCase> cases, List<VJavaAst.Statement> defaultBody, String sourceFile, int lineNumber)` | Copies case arms and optional default body defensively. | `subjectExpr`<br>`cases`<br>`defaultBody`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String subjectExpr()` | – | – | – | – |
| `List<VJavaAst.MatchCase> cases()` | – | – | – | – |
| `List<VJavaAst.Statement> defaultBody()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Material3DStatement`

```text
static final record VJavaAst.Material3DStatement implements VJavaAst.Statement
```

Overrides PBR/Toon material properties on a spawned 3D node (`material3d <id> tint <hex> [roughness <r>] [metallic <m>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetId` | `String` | target 3D node ID |
| `tintHex` | `String` | hex albedo override |
| `roughness` | `double` | surface roughness `[0, 1]` |
| `metallic` | `double` | metallic factor `[0, 1]` |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Material3DStatement(String targetId, String tintHex, double roughness, double metallic, String sourceFile, int lineNumber)` | – | `targetId`<br>`tintHex`<br>`roughness`<br>`metallic`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetId()` | – | – | – | – |
| `String tintHex()` | – | – | – | – |
| `double roughness()` | – | – | – | – |
| `double metallic()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.MenuChoice`

```text
static final record VJavaAst.MenuChoice
```

Single choice option inside a `MenuStatement`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | choice display label |
| `conditionExpr` | `String` | optional visibility/enabled condition |
| `disabledWhenFalse` | `boolean` | whether failed condition disables instead of hides |
| `body` | `List<VJavaAst.Statement>` | nested statements executed on selection |
| `inlineJumpTarget` | `String` | optional inline jump target label |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MenuChoice(String text, String conditionExpr, boolean disabledWhenFalse, List<VJavaAst.Statement> body, String inlineJumpTarget, String sourceFile, int lineNumber)` | Copies body statements list defensively. | `text`<br>`conditionExpr`<br>`disabledWhenFalse`<br>`body`<br>`inlineJumpTarget`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String conditionExpr()` | – | – | – | – |
| `boolean disabledWhenFalse()` | – | – | – | – |
| `List<VJavaAst.Statement> body()` | – | – | – | – |
| `String inlineJumpTarget()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.MenuStatement`

```text
static final record VJavaAst.MenuStatement implements VJavaAst.Statement
```

Interactive player choice menu (`menu:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `caption` | `String` | optional menu caption |
| `timeoutSeconds` | `Double` | optional choice timeout in seconds |
| `timeoutJumpLabel` | `String` | optional label jumped to on timeout |
| `choices` | `List<VJavaAst.MenuChoice>` | ordered choice entries |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MenuStatement(String caption, Double timeoutSeconds, String timeoutJumpLabel, List<VJavaAst.MenuChoice> choices, String sourceFile, int lineNumber)` | Copies choices list defensively. | `caption`<br>`timeoutSeconds`<br>`timeoutJumpLabel`<br>`choices`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String caption()` | – | – | – | – |
| `Double timeoutSeconds()` | – | – | – | – |
| `String timeoutJumpLabel()` | – | – | – | – |
| `List<VJavaAst.MenuChoice> choices()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.MovePathStatement`

```text
static final record VJavaAst.MovePathStatement implements VJavaAst.Statement
```

Cubic Bezier path tween statement (`move_path <tag> x1 y1 x2 y2 x3 y3 [duration <d>] [ease <e>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `x1` | `double` | first control point X |
| `y1` | `double` | first control point Y |
| `x2` | `double` | second control point X |
| `y2` | `double` | second control point Y |
| `x3` | `double` | end point X |
| `y3` | `double` | end point Y |
| `durationSeconds` | `double` | duration in seconds |
| `easing` | `String` | easing curve name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MovePathStatement(String tag, double x1, double y1, double x2, double y2, double x3, double y3, double durationSeconds, String easing, String sourceFile, int lineNumber)` | – | `tag`<br>`x1`<br>`y1`<br>`x2`<br>`y2`<br>`x3`<br>`y3`<br>`durationSeconds`<br>`easing`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double x1()` | – | – | – | – |
| `double y1()` | – | – | – | – |
| `double x2()` | – | – | – | – |
| `double y2()` | – | – | – | – |
| `double x3()` | – | – | – | – |
| `double y3()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |
| `String easing()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.MoveStatement`

```text
static final record VJavaAst.MoveStatement implements VJavaAst.Statement
```

Moves a sprite to an absolute, viewport-relative, or delta stage coordinate, optionally animated over time.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `targetX` | `double` | target X coordinate (or relative delta/fraction X) |
| `targetY` | `double` | target Y coordinate (or relative delta/fraction Y) |
| `relative` | `boolean` | `true` for `move_by`, `false` for `move ... to/rel` |
| `viewportRelative` | `boolean` | `true` when coordinates represent normalized `[0, 1]` viewport fractions |
| `durationSeconds` | `double` | tween duration in seconds (`0` for instant placement) |
| `easing` | `String` | easing curve name (`linear`, `ease_in`, `ease_out`, `spring`) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MoveStatement(String tag, double targetX, double targetY, boolean relative, double durationSeconds, String easing, String sourceFile, int lineNumber)` | Backwards-compatible 8-argument constructor without viewport-relative flag. | `tag`: target sprite tag<br>`targetX`: target X coordinate<br>`targetY`: target Y coordinate<br>`relative`: `true` for relative delta<br>`durationSeconds`: tween duration in seconds<br>`easing`: easing curve name<br>`sourceFile`: source script path<br>`lineNumber`: 1-based line number | – |
| `MoveStatement(String tag, double targetX, double targetY, boolean relative, boolean viewportRelative, double durationSeconds, String easing, String sourceFile, int lineNumber)` | – | `tag`<br>`targetX`<br>`targetY`<br>`relative`<br>`viewportRelative`<br>`durationSeconds`<br>`easing`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double targetX()` | – | – | – | – |
| `double targetY()` | – | – | – | – |
| `boolean relative()` | – | – | – | – |
| `boolean viewportRelative()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |
| `String easing()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.MovingPlatformStatement`

```text
static final record VJavaAst.MovingPlatformStatement implements VJavaAst.Statement
```

Moving solid/one-way platform carrying standing sprites (`moving_platform ...`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | platform sprite tag |
| `x1` | `double` | start X |
| `y1` | `double` | start Y |
| `x2` | `double` | end X |
| `y2` | `double` | end Y |
| `speedPxPerSec` | `double` | speed in pixels/sec |
| `oneWay` | `boolean` | whether platform allows upward passage from below |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MovingPlatformStatement(String tag, double x1, double y1, double x2, double y2, double speedPxPerSec, boolean oneWay, String sourceFile, int lineNumber)` | – | `tag`<br>`x1`<br>`y1`<br>`x2`<br>`y2`<br>`speedPxPerSec`<br>`oneWay`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double x1()` | – | – | – | – |
| `double y1()` | – | – | – | – |
| `double x2()` | – | – | – | – |
| `double y2()` | – | – | – | – |
| `double speedPxPerSec()` | – | – | – | – |
| `boolean oneWay()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.NvlStatement`

```text
static final record VJavaAst.NvlStatement implements VJavaAst.Statement
```

Controls NVL cumulative dialogue mode (`nvl show`, `nvl hide`, `nvl clear`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | NVL action keyword |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NvlStatement(String action, String sourceFile, int lineNumber)` | – | `action`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Object3DDecl`

```text
static final record VJavaAst.Object3DDecl implements VJavaAst.Declaration3D
```

`object3d <name>:` block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `object` | `Object3D` | template |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Object3DDecl(Object3D object, String sourceFile, int lineNumber)` | – | `object`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Object3D object()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.OnCollideStatement`

```text
static final record VJavaAst.OnCollideStatement implements VJavaAst.Statement
```

Registers an AABB collision trigger between two sprites that jumps to `targetLabel`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tagA` | `String` | first sprite tag |
| `tagB` | `String` | second sprite tag |
| `targetLabel` | `String` | label to jump to on overlap |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnCollideStatement(String tagA, String tagB, String targetLabel, String sourceFile, int lineNumber)` | – | `tagA`<br>`tagB`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tagA()` | – | – | – | – |
| `String tagB()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.OnEventStatement`

```text
static final record VJavaAst.OnEventStatement implements VJavaAst.Statement
```

Subscribes to an `EngineEventBus` event name (`on_event "<name>" call|jump <label>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `eventName` | `String` | event identifier |
| `action` | `String` | `"call"` or `"jump"` |
| `targetLabel` | `String` | handler label name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnEventStatement(String eventName, String action, String targetLabel, String sourceFile, int lineNumber)` | – | `eventName`<br>`action`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String eventName()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.OnInteractStatement`

```text
static final record VJavaAst.OnInteractStatement implements VJavaAst.Statement
```

Proximity interact trigger (`on_interact <tag> <dist> jump|call <label>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetTag` | `String` | target sprite tag |
| `maxDistancePx` | `double` | interaction distance radius in pixels |
| `action` | `String` | `"jump"` or `"call"` |
| `targetLabel` | `String` | target label name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnInteractStatement(String targetTag, double maxDistancePx, String action, String targetLabel, String sourceFile, int lineNumber)` | – | `targetTag`<br>`maxDistancePx`<br>`action`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetTag()` | – | – | – | – |
| `double maxDistancePx()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.OnOverlapStatement`

```text
static final record VJavaAst.OnOverlapStatement implements VJavaAst.Statement
```

Registers an overlap phase callback (`enter`, `stay`, `exit`) between two sprites.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tagA` | `String` | first sprite tag |
| `tagB` | `String` | second sprite tag |
| `phase` | `String` | overlap phase (`"enter"`, `"stay"`, or `"exit"`) |
| `targetLabel` | `String` | subroutine label to invoke |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnOverlapStatement(String tagA, String tagB, String phase, String targetLabel, String sourceFile, int lineNumber)` | – | `tagA`<br>`tagB`<br>`phase`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tagA()` | – | – | – | – |
| `String tagB()` | – | – | – | – |
| `String phase()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.OnTweenEndStatement`

```text
static final record VJavaAst.OnTweenEndStatement implements VJavaAst.Statement
```

Triggers a jump or call once a sprite's active tween completes (`on_tween_end <tag> jump <label>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `action` | `String` | `"jump"` or `"call"` |
| `targetLabel` | `String` | destination label name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OnTweenEndStatement(String tag, String action, String targetLabel, String sourceFile, int lineNumber)` | – | `tag`<br>`action`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ParallelStatement`

```text
static final record VJavaAst.ParallelStatement implements VJavaAst.Statement
```

Executes nested statements concurrently in the same frame (`parallel:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `statements` | `List<VJavaAst.Statement>` | nested statements launched simultaneously |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParallelStatement(List<VJavaAst.Statement> statements, String sourceFile, int lineNumber)` | Copies nested statements list defensively. | `statements`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaAst.Statement> statements()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.PatrolStatement`

```text
static final record VJavaAst.PatrolStatement implements VJavaAst.Statement
```

Waypoint patrol statement (`patrol <tag> between x1 y1 x2 y2 [speed <s>] [loop <bool>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `x1` | `double` | start X |
| `y1` | `double` | start Y |
| `x2` | `double` | end X |
| `y2` | `double` | end Y |
| `speedPxPerSec` | `double` | travel speed in pixels/sec |
| `pingPong` | `boolean` | `true` to bounce between waypoints, `false` to wrap loop |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PatrolStatement(String tag, double x1, double y1, double x2, double y2, double speedPxPerSec, boolean pingPong, String sourceFile, int lineNumber)` | – | `tag`<br>`x1`<br>`y1`<br>`x2`<br>`y2`<br>`speedPxPerSec`<br>`pingPong`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double x1()` | – | – | – | – |
| `double y1()` | – | – | – | – |
| `double x2()` | – | – | – | – |
| `double y2()` | – | – | – | – |
| `double speedPxPerSec()` | – | – | – | – |
| `boolean pingPong()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.PauseStatement`

```text
static final record VJavaAst.PauseStatement implements VJavaAst.Statement
```

Pauses execution for a fixed duration or until player click (`pause [sec]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seconds` | `Double` | duration in seconds (`null` to wait for click) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PauseStatement(Double seconds, String sourceFile, int lineNumber)` | – | `seconds`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Double seconds()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.PhysicsInitStatement`

```text
static final record VJavaAst.PhysicsInitStatement implements VJavaAst.Statement
```

Enables 2D vertical gravity and jump physics for a sprite tag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `gravityPxPerSec2` | `double` | downward gravity acceleration |
| `jumpForcePxPerSec` | `double` | upward jump velocity |
| `groundY` | `double` | ground plane Y coordinate |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsInitStatement(String tag, double gravityPxPerSec2, double jumpForcePxPerSec, double groundY, String sourceFile, int lineNumber)` | – | `tag`<br>`gravityPxPerSec2`<br>`jumpForcePxPerSec`<br>`groundY`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double gravityPxPerSec2()` | – | – | – | – |
| `double jumpForcePxPerSec()` | – | – | – | – |
| `double groundY()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.PhysicsStopStatement`

```text
static final record VJavaAst.PhysicsStopStatement implements VJavaAst.Statement
```

Disables 2D physics for a specific sprite tag or all sprites (`tag == null`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | optional sprite tag (nullable) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhysicsStopStatement(String tag, String sourceFile, int lineNumber)` | – | `tag`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.PlayStatement`

```text
static final record VJavaAst.PlayStatement implements VJavaAst.Statement
```

Plays an audio track or sound effect on a named channel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `channel` | `String` | audio channel name |
| `assetPath` | `String` | audio asset path |
| `loop` | `boolean` | whether playback loops |
| `fadeInSeconds` | `double` | fade-in duration in seconds |
| `volume` | `double` | target volume multiplier |
| `loopStartSeconds` | `double` | loop restart position in seconds when wrapping (`>= 0`) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |
| `pitchMin` | `double` | lowest random pitch factor (`#2197`), `1` without modifier |
| `pitchMax` | `double` | highest random pitch factor |
| `lowPassHz` | `double` | low-pass cutoff, `0` for none |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayStatement(String channel, String assetPath, boolean loop, double fadeInSeconds, double volume, double loopStartSeconds, String sourceFile, int lineNumber)` | Statement without sound modifiers. | `channel`: audio channel name<br>`assetPath`: audio asset path<br>`loop`: whether playback loops<br>`fadeInSeconds`: fade-in duration in seconds<br>`volume`: target volume multiplier<br>`loopStartSeconds`: loop restart position in seconds<br>`sourceFile`: source script path<br>`lineNumber`: 1-based line number | – |
| `PlayStatement(String channel, String assetPath, boolean loop, double fadeInSeconds, double volume, String sourceFile, int lineNumber)` | Backwards-compatible constructor defaulting `loopStartSeconds` to `0.0`. | `channel`: audio channel name<br>`assetPath`: audio asset path<br>`loop`: whether playback loops<br>`fadeInSeconds`: fade-in duration in seconds<br>`volume`: target volume multiplier<br>`sourceFile`: source script path<br>`lineNumber`: 1-based line number | – |
| `PlayStatement(String channel, String assetPath, boolean loop, double fadeInSeconds, double volume, double loopStartSeconds, String sourceFile, int lineNumber, double pitchMin, double pitchMax, double lowPassHz)` | – | `channel`<br>`assetPath`<br>`loop`<br>`fadeInSeconds`<br>`volume`<br>`loopStartSeconds`<br>`sourceFile`<br>`lineNumber`<br>`pitchMin`<br>`pitchMax`<br>`lowPassHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String channel()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `boolean loop()` | – | – | – | – |
| `double fadeInSeconds()` | – | – | – | – |
| `double volume()` | – | – | – | – |
| `double loopStartSeconds()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `double pitchMin()` | – | – | – | – |
| `double pitchMax()` | – | – | – | – |
| `double lowPassHz()` | – | – | – | – |

## `VJavaAst.PointClickInitStatement`

```text
static final record VJavaAst.PointClickInitStatement implements VJavaAst.Statement
```

Enables point-and-click stage movement for a sprite (`point_click_init <tag> ...`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `speedPxPerSec` | `double` | walk speed in pixels/sec |
| `minX` | `Double` | optional left bound (nullable) |
| `minY` | `Double` | optional top bound (nullable) |
| `maxX` | `Double` | optional right bound (nullable) |
| `maxY` | `Double` | optional bottom bound (nullable) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointClickInitStatement(String tag, double speedPxPerSec, Double minX, Double minY, Double maxX, Double maxY, String sourceFile, int lineNumber)` | – | `tag`<br>`speedPxPerSec`<br>`minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double speedPxPerSec()` | – | – | – | – |
| `Double minX()` | – | – | – | – |
| `Double minY()` | – | – | – | – |
| `Double maxX()` | – | – | – | – |
| `Double maxY()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.PreloadStatement`

```text
static final record VJavaAst.PreloadStatement implements VJavaAst.Statement
```

Loads assets into the cache in the background (`preload chapter "ch02"` or `preload asset "bg/park"`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapter` | `boolean` | `true` for `preload chapter` (label name), `false` for `preload asset` (asset path or key) |
| `target` | `String` | chapter label or asset path (unquoted) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PreloadStatement(boolean chapter, String target, String sourceFile, int lineNumber)` | – | `chapter`<br>`target`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean chapter()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ProjectAst`

```text
static final record VJavaAst.ProjectAst
```

Unified global AST produced by `ProjectScanner` from all `**\/*.vjava` files across a project directory.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectRoot` | `Path` | normalized project root directory |
| `descriptor` | `ProjectDescriptor` | loaded project descriptor |
| `scriptFiles` | `List<Path>` | scanned script file paths |
| `characters` | `Map<String, VJavaAst.CharacterDef>` | merged character definitions keyed by ID |
| `images` | `Map<String, VJavaAst.ImageDef>` | merged image definitions keyed by full key |
| `layeredImages` | `Map<String, VJavaAst.LayeredImageDef>` | merged layered image definitions keyed by name |
| `transforms` | `Map<String, VJavaAst.TransformDef>` | merged transform definitions keyed by name |
| `labels` | `Map<String, VJavaAst.LabelNode>` | merged label definitions keyed by name |
| `screens` | `Map<String, VJavaAst.ScreenDef>` | merged screen definitions keyed by name |
| `translations` | `List<VJavaAst.TranslateBlock>` | all translation blocks |
| `topLevelJavaBlocks` | `List<VJavaAst.JavaBlockNode>` | all top-level embedded Java blocks |
| `defaultVariables` | `List<VJavaAst.SetVarStatement>` | all default variable declarations |
| `discoveredAssets` | `List<String>` | project-relative paths of discovered asset files |
| `warnings` | `List<String>` | non-fatal scanner warnings |
| `configValues` | `Map<String, String>` | merged declarative `config:` entries |
| `includes` | `List<String>` | ordered resolved include paths |
| `inputDeclarations` | `List<VJavaInputAst.InputDeclaration>` | declarative input-action, combo, and trigger-profile blocks (`#2445`) |
| `declarations3d` | `List<VJavaAst.Declaration3D>` | 3D templates and rooms |
| `javaImports` | `List<String>` | names listed by `@Java import {...}` |
| `audioSnapshots` | `List<VJavaAudioAst.SnapshotDecl>` | `audio_snapshot` declarations of all scripts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectAst(Path projectRoot, ProjectDescriptor descriptor, List<Path> scriptFiles, Map<String, VJavaAst.CharacterDef> characters, Map<String, VJavaAst.ImageDef> images, Map<String, VJavaAst.LayeredImageDef> layeredImages, Map<String, VJavaAst.TransformDef> transforms, Map<String, VJavaAst.LabelNode> labels, Map<String, VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, List<String> discoveredAssets, List<String> warnings, Map<String, String> configValues, List<String> includes, List<VJavaInputAst.InputDeclaration> inputDeclarations, List<VJavaAst.Declaration3D> declarations3d, List<String> javaImports)` | Constructor without `audio_snapshot` declarations. | `projectRoot`: see record component<br>`descriptor`: see record component<br>`scriptFiles`: see record component<br>`characters`: see record component<br>`images`: see record component<br>`layeredImages`: see record component<br>`transforms`: see record component<br>`labels`: see record component<br>`screens`: see record component<br>`translations`: see record component<br>`topLevelJavaBlocks`: see record component<br>`defaultVariables`: see record component<br>`discoveredAssets`: see record component<br>`warnings`: see record component<br>`configValues`: see record component<br>`includes`: see record component<br>`inputDeclarations`: see record component<br>`declarations3d`: see record component<br>`javaImports`: see record component | – |
| `ProjectAst(Path projectRoot, ProjectDescriptor descriptor, List<Path> scriptFiles, Map<String, VJavaAst.CharacterDef> characters, Map<String, VJavaAst.ImageDef> images, Map<String, VJavaAst.LayeredImageDef> layeredImages, Map<String, VJavaAst.TransformDef> transforms, Map<String, VJavaAst.LabelNode> labels, Map<String, VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, List<String> discoveredAssets, List<String> warnings, Map<String, String> configValues, List<String> includes, List<VJavaInputAst.InputDeclaration> inputDeclarations, List<VJavaAst.Declaration3D> declarations3d)` | Constructor without `@Java import` names. | `projectRoot`: see record component<br>`descriptor`: see record component<br>`scriptFiles`: see record component<br>`characters`: see record component<br>`images`: see record component<br>`layeredImages`: see record component<br>`transforms`: see record component<br>`labels`: see record component<br>`screens`: see record component<br>`translations`: see record component<br>`topLevelJavaBlocks`: see record component<br>`defaultVariables`: see record component<br>`discoveredAssets`: see record component<br>`warnings`: see record component<br>`configValues`: see record component<br>`includes`: see record component<br>`inputDeclarations`: see record component<br>`declarations3d`: see record component | – |
| `ProjectAst(Path projectRoot, ProjectDescriptor descriptor, List<Path> scriptFiles, Map<String, VJavaAst.CharacterDef> characters, Map<String, VJavaAst.ImageDef> images, Map<String, VJavaAst.LayeredImageDef> layeredImages, Map<String, VJavaAst.TransformDef> transforms, Map<String, VJavaAst.LabelNode> labels, Map<String, VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, List<String> discoveredAssets, List<String> warnings, Map<String, String> configValues, List<String> includes, List<VJavaInputAst.InputDeclaration> inputDeclarations)` | Backwards-compatible constructor without 3D declarations. | `projectRoot`: see record component<br>`descriptor`: see record component<br>`scriptFiles`: see record component<br>`characters`: see record component<br>`images`: see record component<br>`layeredImages`: see record component<br>`transforms`: see record component<br>`labels`: see record component<br>`screens`: see record component<br>`translations`: see record component<br>`topLevelJavaBlocks`: see record component<br>`defaultVariables`: see record component<br>`discoveredAssets`: see record component<br>`warnings`: see record component<br>`configValues`: see record component<br>`includes`: see record component<br>`inputDeclarations`: see record component | – |
| `ProjectAst(Path projectRoot, ProjectDescriptor descriptor, List<Path> scriptFiles, Map<String, VJavaAst.CharacterDef> characters, Map<String, VJavaAst.ImageDef> images, Map<String, VJavaAst.LayeredImageDef> layeredImages, Map<String, VJavaAst.TransformDef> transforms, Map<String, VJavaAst.LabelNode> labels, Map<String, VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, List<String> discoveredAssets, List<String> warnings, Map<String, String> configValues, List<String> includes)` | Backwards-compatible 16-argument constructor without input DSL declarations. | `projectRoot`: normalized project root directory<br>`descriptor`: loaded project descriptor<br>`scriptFiles`: scanned script file paths<br>`characters`: merged character definitions keyed by ID<br>`images`: merged image definitions keyed by full key<br>`layeredImages`: merged layered image definitions keyed by name<br>`transforms`: merged transform definitions keyed by name<br>`labels`: merged label definitions keyed by name<br>`screens`: merged screen definitions keyed by name<br>`translations`: all translation blocks<br>`topLevelJavaBlocks`: all top-level embedded Java blocks<br>`defaultVariables`: all default variable declarations<br>`discoveredAssets`: project-relative paths of discovered asset files<br>`warnings`: non-fatal scanner warnings<br>`configValues`: merged declarative `config:` entries<br>`includes`: ordered resolved include paths | – |
| `ProjectAst(Path projectRoot, ProjectDescriptor descriptor, List<Path> scriptFiles, Map<String, VJavaAst.CharacterDef> characters, Map<String, VJavaAst.ImageDef> images, Map<String, VJavaAst.LayeredImageDef> layeredImages, Map<String, VJavaAst.TransformDef> transforms, Map<String, VJavaAst.LabelNode> labels, Map<String, VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, List<String> discoveredAssets, List<String> warnings)` | Backwards-compatible 14-argument constructor without `config:` or `include` metadata. | `projectRoot`: normalized project root directory<br>`descriptor`: loaded project descriptor<br>`scriptFiles`: scanned script file paths<br>`characters`: merged character definitions keyed by ID<br>`images`: merged image definitions keyed by full key<br>`layeredImages`: merged layered image definitions keyed by name<br>`transforms`: merged transform definitions keyed by name<br>`labels`: merged label definitions keyed by name<br>`screens`: merged screen definitions keyed by name<br>`translations`: all translation blocks<br>`topLevelJavaBlocks`: all top-level embedded Java blocks<br>`defaultVariables`: all default variable declarations<br>`discoveredAssets`: project-relative paths of discovered asset files<br>`warnings`: non-fatal scanner warnings | – |
| `ProjectAst(Path projectRoot, ProjectDescriptor descriptor, List<Path> scriptFiles, Map<String, VJavaAst.CharacterDef> characters, Map<String, VJavaAst.ImageDef> images, Map<String, VJavaAst.LayeredImageDef> layeredImages, Map<String, VJavaAst.TransformDef> transforms, Map<String, VJavaAst.LabelNode> labels, Map<String, VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, List<String> discoveredAssets, List<String> warnings, Map<String, String> configValues, List<String> includes, List<VJavaInputAst.InputDeclaration> inputDeclarations, List<VJavaAst.Declaration3D> declarations3d, List<String> javaImports, List<VJavaAudioAst.SnapshotDecl> audioSnapshots)` | Defensively copies all AST collections and maps. | `projectRoot`<br>`descriptor`<br>`scriptFiles`<br>`characters`<br>`images`<br>`layeredImages`<br>`transforms`<br>`labels`<br>`screens`<br>`translations`<br>`topLevelJavaBlocks`<br>`defaultVariables`<br>`discoveredAssets`<br>`warnings`<br>`configValues`<br>`includes`<br>`inputDeclarations`<br>`declarations3d`<br>`javaImports`<br>`audioSnapshots` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean usesStage3d()` | Whether the project uses the 3D stage: it declares 3D objects or rooms, or a label enters or fills a scene. | – | `true` for a project with 3D content | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path projectRoot()` | – | – | – | – |
| `ProjectDescriptor descriptor()` | – | – | – | – |
| `List<Path> scriptFiles()` | – | – | – | – |
| `Map<String, VJavaAst.CharacterDef> characters()` | – | – | – | – |
| `Map<String, VJavaAst.ImageDef> images()` | – | – | – | – |
| `Map<String, VJavaAst.LayeredImageDef> layeredImages()` | – | – | – | – |
| `Map<String, VJavaAst.TransformDef> transforms()` | – | – | – | – |
| `Map<String, VJavaAst.LabelNode> labels()` | – | – | – | – |
| `Map<String, VJavaAst.ScreenDef> screens()` | – | – | – | – |
| `List<VJavaAst.TranslateBlock> translations()` | – | – | – | – |
| `List<VJavaAst.JavaBlockNode> topLevelJavaBlocks()` | – | – | – | – |
| `List<VJavaAst.SetVarStatement> defaultVariables()` | – | – | – | – |
| `List<String> discoveredAssets()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |
| `Map<String, String> configValues()` | – | – | – | – |
| `List<String> includes()` | – | – | – | – |
| `List<VJavaInputAst.InputDeclaration> inputDeclarations()` | – | – | – | – |
| `List<VJavaAst.Declaration3D> declarations3d()` | – | – | – | – |
| `List<String> javaImports()` | – | – | – | – |
| `List<VJavaAudioAst.SnapshotDecl> audioSnapshots()` | – | – | – | – |

## `VJavaAst.QueueStatement`

```text
static final record VJavaAst.QueueStatement implements VJavaAst.Statement
```

Enqueues audio tracks on a named channel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `channel` | `String` | audio channel name |
| `assetPaths` | `List<String>` | ordered audio asset paths |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueStatement(String channel, List<String> assetPaths, String sourceFile, int lineNumber)` | Copies asset paths list defensively. | `channel`<br>`assetPaths`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String channel()` | – | – | – | – |
| `List<String> assetPaths()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.RandomBranch`

```text
static final record VJavaAst.RandomBranch
```

Weighted branch inside a `RandomStatement`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `weight` | `double` | relative selection weight (`> 0`) |
| `body` | `List<VJavaAst.Statement>` | branch statements |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RandomBranch(double weight, List<VJavaAst.Statement> body, String sourceFile, int lineNumber)` | Copies branch statements defensively. | `weight`<br>`body`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double weight()` | – | – | – | – |
| `List<VJavaAst.Statement> body()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.RandomStatement`

```text
static final record VJavaAst.RandomStatement implements VJavaAst.Statement
```

Weighted random branch selector (`random:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `branches` | `List<VJavaAst.RandomBranch>` | weighted candidate branches |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RandomStatement(List<VJavaAst.RandomBranch> branches, String sourceFile, int lineNumber)` | Copies branches defensively. | `branches`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaAst.RandomBranch> branches()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.RepeatStatement`

```text
static final record VJavaAst.RepeatStatement implements VJavaAst.Statement
```

Fixed-count loop block (`repeat <countExpr>:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `countExpr` | `String` | integer count expression |
| `body` | `List<VJavaAst.Statement>` | loop body statements |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RepeatStatement(String countExpr, List<VJavaAst.Statement> body, String sourceFile, int lineNumber)` | Copies loop body defensively. | `countExpr`<br>`body`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String countExpr()` | – | – | – | – |
| `List<VJavaAst.Statement> body()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ReturnStatement`

```text
static final record VJavaAst.ReturnStatement implements VJavaAst.Statement
```

Returns from a called subroutine or terminates script execution.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `expression` | `String` | optional return value expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReturnStatement(String expression, String sourceFile, int lineNumber)` | – | `expression`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String expression()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Room3DDecl`

```text
static final record VJavaAst.Room3DDecl implements VJavaAst.Declaration3D
```

`room3d <name>:` block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | room name |
| `floor` | `Object3D` | floor template or `null` |
| `statements` | `List<VJavaAst.Statement>` | 3D statements run when the room is entered |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Room3DDecl(String name, Object3D floor, List<VJavaAst.Statement> statements, String sourceFile, int lineNumber)` | Copies the statement list. | `name`<br>`floor`<br>`statements`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Object3D floor()` | – | – | – | – |
| `List<VJavaAst.Statement> statements()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.RotateStatement`

```text
static final record VJavaAst.RotateStatement implements VJavaAst.Statement
```

Shortest-arc sprite rotation tween (`rotate <tag> [to] <deg> [duration <d>] [ease <e>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `targetDegrees` | `double` | target rotation angle in degrees |
| `durationSeconds` | `double` | duration in seconds |
| `easing` | `String` | easing curve name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RotateStatement(String tag, double targetDegrees, double durationSeconds, String easing, String sourceFile, int lineNumber)` | – | `tag`<br>`targetDegrees`<br>`durationSeconds`<br>`easing`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double targetDegrees()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |
| `String easing()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SayStatement`

```text
static final record VJavaAst.SayStatement implements VJavaAst.Statement
```

Dialogue or narration statement.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speakerId` | `String` | speaker character ID (nullable for narrator) |
| `text` | `String` | dialogue text |
| `transitionExpr` | `String` | optional inline transition expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SayStatement(String speakerId, String text, String transitionExpr, String sourceFile, int lineNumber)` | – | `speakerId`<br>`text`<br>`transitionExpr`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speakerId()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String transitionExpr()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ScaleStatement`

```text
static final record VJavaAst.ScaleStatement implements VJavaAst.Statement
```

Sprite non-uniform scale tween (`scale <tag> [to] <zx> [<zy>] [duration <d>] [ease <e>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `targetXZoom` | `double` | target horizontal zoom factor |
| `targetYZoom` | `double` | target vertical zoom factor |
| `durationSeconds` | `double` | duration in seconds |
| `easing` | `String` | easing curve name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScaleStatement(String tag, double targetXZoom, double targetYZoom, double durationSeconds, String easing, String sourceFile, int lineNumber)` | – | `tag`<br>`targetXZoom`<br>`targetYZoom`<br>`durationSeconds`<br>`easing`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double targetXZoom()` | – | – | – | – |
| `double targetYZoom()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |
| `String easing()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Scene3DStatement`

```text
static final record VJavaAst.Scene3DStatement implements VJavaAst.Statement
```

Switches or initializes a 3D scene prefab or backdrop (`scene3d <prefab>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `prefabOrAsset` | `String` | 3D scene prefab ID or mesh asset path |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Scene3DStatement(String prefabOrAsset, String sourceFile, int lineNumber)` | – | `prefabOrAsset`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String prefabOrAsset()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SceneStatement`

```text
static final record VJavaAst.SceneStatement implements VJavaAst.Statement
```

Background scene change statement (`scene <bgTag> [with <transition>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bgTag` | `String` | background image tag |
| `transitionExpr` | `String` | optional transition expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneStatement(String bgTag, String transitionExpr, String sourceFile, int lineNumber)` | – | `bgTag`<br>`transitionExpr`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String bgTag()` | – | – | – | – |
| `String transitionExpr()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ScreenDef`

```text
static final record VJavaAst.ScreenDef
```

Declarative UI screen definition (`screen main_menu():`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | screen name |
| `parameters` | `List<String>` | declared parameter names |
| `modal` | `boolean` | whether screen blocks input to lower screens |
| `zOrder` | `int` | z-order priority |
| `items` | `List<VJavaAst.ScreenItem>` | top-level screen items |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenDef(String name, List<String> parameters, boolean modal, int zOrder, List<VJavaAst.ScreenItem> items, String sourceFile, int lineNumber)` | Validates name and copies parameter and item lists. | `name`<br>`parameters`<br>`modal`<br>`zOrder`<br>`items`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<String> parameters()` | – | – | – | – |
| `boolean modal()` | – | – | – | – |
| `int zOrder()` | – | – | – | – |
| `List<VJavaAst.ScreenItem> items()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ScreenItem`

```text
static final record VJavaAst.ScreenItem
```

Declarative UI element inside a `screen` block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `keyword` | `String` | widget/container keyword |
| `primaryArg` | `String` | primary positional argument |
| `properties` | `Map<String, String>` | widget property map |
| `children` | `List<VJavaAst.ScreenItem>` | nested child screen items |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenItem(String keyword, String primaryArg, Map<String, String> properties, List<VJavaAst.ScreenItem> children, String sourceFile, int lineNumber)` | Validates keyword and defensively copies properties and children. | `keyword`<br>`primaryArg`<br>`properties`<br>`children`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String keyword()` | – | – | – | – |
| `String primaryArg()` | – | – | – | – |
| `Map<String, String> properties()` | – | – | – | – |
| `List<VJavaAst.ScreenItem> children()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ScriptFileAst`

```text
static final record VJavaAst.ScriptFileAst
```

Single parsed `.vjava` source unit prior to global project merging.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filePath` | `Path` | source file path |
| `characters` | `List<VJavaAst.CharacterDef>` | character definitions in this file |
| `images` | `List<VJavaAst.ImageDef>` | standalone image definitions |
| `layeredImages` | `List<VJavaAst.LayeredImageDef>` | layered image definitions |
| `transforms` | `List<VJavaAst.TransformDef>` | ATL transform definitions |
| `labels` | `List<VJavaAst.LabelNode>` | label definitions |
| `screens` | `List<VJavaAst.ScreenDef>` | UI screen definitions |
| `translations` | `List<VJavaAst.TranslateBlock>` | translation blocks |
| `topLevelJavaBlocks` | `List<VJavaAst.JavaBlockNode>` | top-level embedded Java blocks |
| `defaultVariables` | `List<VJavaAst.SetVarStatement>` | default variable declarations |
| `configValues` | `Map<String, String>` | declarative `config:` key-value entries |
| `includes` | `List<String>` | declared `include` script paths |
| `coreDeclarations` | `List<VJavaAst.CoreDeclaration>` | typed vJava core declarations (`module`, `import`, `def`, `record`, `enum` …; `#1022`–`#1026`) |
| `audioDeclarations` | `List<VJavaAudioAst.AudioDeclaration>` | adaptive-music / DSP-graph declarations (`music_graph`, `dsp_bus`, `dsp_node`, `audio_zone`; `#2025`) |
| `inputDeclarations` | `List<VJavaInputAst.InputDeclaration>` | declarative input-action, combo, and trigger-profile blocks (`#2445`) |
| `declarations3d` | `List<VJavaAst.Declaration3D>` | 3D templates and rooms |
| `javaImports` | `List<String>` | names listed by `@Java import {...}` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptFileAst(Path filePath, List<VJavaAst.CharacterDef> characters, List<VJavaAst.ImageDef> images, List<VJavaAst.LayeredImageDef> layeredImages, List<VJavaAst.TransformDef> transforms, List<VJavaAst.LabelNode> labels, List<VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, Map<String, String> configValues, List<String> includes, List<VJavaAst.CoreDeclaration> coreDeclarations, List<VJavaAudioAst.AudioDeclaration> audioDeclarations, List<VJavaInputAst.InputDeclaration> inputDeclarations, List<VJavaAst.Declaration3D> declarations3d)` | Constructor without `@Java import` names. | `filePath`: see record component<br>`characters`: see record component<br>`images`: see record component<br>`layeredImages`: see record component<br>`transforms`: see record component<br>`labels`: see record component<br>`screens`: see record component<br>`translations`: see record component<br>`topLevelJavaBlocks`: see record component<br>`defaultVariables`: see record component<br>`configValues`: see record component<br>`includes`: see record component<br>`coreDeclarations`: see record component<br>`audioDeclarations`: see record component<br>`inputDeclarations`: see record component<br>`declarations3d`: see record component | – |
| `ScriptFileAst(Path filePath, List<VJavaAst.CharacterDef> characters, List<VJavaAst.ImageDef> images, List<VJavaAst.LayeredImageDef> layeredImages, List<VJavaAst.TransformDef> transforms, List<VJavaAst.LabelNode> labels, List<VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, Map<String, String> configValues, List<String> includes, List<VJavaAst.CoreDeclaration> coreDeclarations, List<VJavaAudioAst.AudioDeclaration> audioDeclarations, List<VJavaInputAst.InputDeclaration> inputDeclarations)` | Backwards-compatible constructor without 3D declarations. | `filePath`: see record component<br>`characters`: see record component<br>`images`: see record component<br>`layeredImages`: see record component<br>`transforms`: see record component<br>`labels`: see record component<br>`screens`: see record component<br>`translations`: see record component<br>`topLevelJavaBlocks`: see record component<br>`defaultVariables`: see record component<br>`configValues`: see record component<br>`includes`: see record component<br>`coreDeclarations`: see record component<br>`audioDeclarations`: see record component<br>`inputDeclarations`: see record component | – |
| `ScriptFileAst(Path filePath, List<VJavaAst.CharacterDef> characters, List<VJavaAst.ImageDef> images, List<VJavaAst.LayeredImageDef> layeredImages, List<VJavaAst.TransformDef> transforms, List<VJavaAst.LabelNode> labels, List<VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, Map<String, String> configValues, List<String> includes, List<VJavaAst.CoreDeclaration> coreDeclarations, List<VJavaAudioAst.AudioDeclaration> audioDeclarations)` | Backwards-compatible 14-argument constructor without input DSL declarations. | `filePath`: source file path<br>`characters`: character definitions<br>`images`: standalone image definitions<br>`layeredImages`: layered image definitions<br>`transforms`: ATL transform definitions<br>`labels`: label definitions<br>`screens`: UI screen definitions<br>`translations`: translation blocks<br>`topLevelJavaBlocks`: top-level embedded Java blocks<br>`defaultVariables`: default variable declarations<br>`configValues`: declarative `config:` key-value entries<br>`includes`: declared `include` script paths<br>`coreDeclarations`: typed vJava core declarations<br>`audioDeclarations`: adaptive-music / DSP-graph declarations | – |
| `ScriptFileAst(Path filePath, List<VJavaAst.CharacterDef> characters, List<VJavaAst.ImageDef> images, List<VJavaAst.LayeredImageDef> layeredImages, List<VJavaAst.TransformDef> transforms, List<VJavaAst.LabelNode> labels, List<VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, Map<String, String> configValues, List<String> includes, List<VJavaAst.CoreDeclaration> coreDeclarations)` | Backwards-compatible 13-argument constructor without audio DSL declarations. | `filePath`: source file path<br>`characters`: character definitions<br>`images`: standalone image definitions<br>`layeredImages`: layered image definitions<br>`transforms`: ATL transform definitions<br>`labels`: label definitions<br>`screens`: UI screen definitions<br>`translations`: translation blocks<br>`topLevelJavaBlocks`: top-level embedded Java blocks<br>`defaultVariables`: default variable declarations<br>`configValues`: declarative `config:` key-value entries<br>`includes`: declared `include` script paths<br>`coreDeclarations`: typed vJava core declarations | – |
| `ScriptFileAst(Path filePath, List<VJavaAst.CharacterDef> characters, List<VJavaAst.ImageDef> images, List<VJavaAst.LayeredImageDef> layeredImages, List<VJavaAst.TransformDef> transforms, List<VJavaAst.LabelNode> labels, List<VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, Map<String, String> configValues, List<String> includes)` | Backwards-compatible 12-argument constructor without typed core declarations. | `filePath`: source file path<br>`characters`: character definitions<br>`images`: standalone image definitions<br>`layeredImages`: layered image definitions<br>`transforms`: ATL transform definitions<br>`labels`: label definitions<br>`screens`: UI screen definitions<br>`translations`: translation blocks<br>`topLevelJavaBlocks`: top-level embedded Java blocks<br>`defaultVariables`: default variable declarations<br>`configValues`: declarative `config:` key-value entries<br>`includes`: declared `include` script paths | – |
| `ScriptFileAst(Path filePath, List<VJavaAst.CharacterDef> characters, List<VJavaAst.ImageDef> images, List<VJavaAst.LayeredImageDef> layeredImages, List<VJavaAst.TransformDef> transforms, List<VJavaAst.LabelNode> labels, List<VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables)` | Backwards-compatible 10-argument constructor without `config:` or `include` metadata. | `filePath`: source file path<br>`characters`: character definitions<br>`images`: standalone image definitions<br>`layeredImages`: layered image definitions<br>`transforms`: ATL transform definitions<br>`labels`: label definitions<br>`screens`: UI screen definitions<br>`translations`: translation blocks<br>`topLevelJavaBlocks`: top-level embedded Java blocks<br>`defaultVariables`: default variable declarations | – |
| `ScriptFileAst(Path filePath, List<VJavaAst.CharacterDef> characters, List<VJavaAst.ImageDef> images, List<VJavaAst.LayeredImageDef> layeredImages, List<VJavaAst.TransformDef> transforms, List<VJavaAst.LabelNode> labels, List<VJavaAst.ScreenDef> screens, List<VJavaAst.TranslateBlock> translations, List<VJavaAst.JavaBlockNode> topLevelJavaBlocks, List<VJavaAst.SetVarStatement> defaultVariables, Map<String, String> configValues, List<String> includes, List<VJavaAst.CoreDeclaration> coreDeclarations, List<VJavaAudioAst.AudioDeclaration> audioDeclarations, List<VJavaInputAst.InputDeclaration> inputDeclarations, List<VJavaAst.Declaration3D> declarations3d, List<String> javaImports)` | Copies all AST collection lists and maps defensively. | `filePath`<br>`characters`<br>`images`<br>`layeredImages`<br>`transforms`<br>`labels`<br>`screens`<br>`translations`<br>`topLevelJavaBlocks`<br>`defaultVariables`<br>`configValues`<br>`includes`<br>`coreDeclarations`<br>`audioDeclarations`<br>`inputDeclarations`<br>`declarations3d`<br>`javaImports` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path filePath()` | – | – | – | – |
| `List<VJavaAst.CharacterDef> characters()` | – | – | – | – |
| `List<VJavaAst.ImageDef> images()` | – | – | – | – |
| `List<VJavaAst.LayeredImageDef> layeredImages()` | – | – | – | – |
| `List<VJavaAst.TransformDef> transforms()` | – | – | – | – |
| `List<VJavaAst.LabelNode> labels()` | – | – | – | – |
| `List<VJavaAst.ScreenDef> screens()` | – | – | – | – |
| `List<VJavaAst.TranslateBlock> translations()` | – | – | – | – |
| `List<VJavaAst.JavaBlockNode> topLevelJavaBlocks()` | – | – | – | – |
| `List<VJavaAst.SetVarStatement> defaultVariables()` | – | – | – | – |
| `Map<String, String> configValues()` | – | – | – | – |
| `List<String> includes()` | – | – | – | – |
| `List<VJavaAst.CoreDeclaration> coreDeclarations()` | – | – | – | – |
| `List<VJavaAudioAst.AudioDeclaration> audioDeclarations()` | – | – | – | – |
| `List<VJavaInputAst.InputDeclaration> inputDeclarations()` | – | – | – | – |
| `List<VJavaAst.Declaration3D> declarations3d()` | – | – | – | – |
| `List<String> javaImports()` | – | – | – | – |

## `VJavaAst.Set3DStatement`

```text
static final record VJavaAst.Set3DStatement implements VJavaAst.Statement
```

Changes a placed object (`set3d <id> <property> <values> [duration <s>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | node identifier |
| `property` | `String` | `position`, `rotation`, `scale`, `color`, `visible` or `animation` |
| `values` | `List<String>` | value expressions |
| `duration` | `String` | transition duration expression in seconds |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Set3DStatement(String id, String property, List<String> values, String duration, String sourceFile, int lineNumber)` | Copies the value list. | `id`<br>`property`<br>`values`<br>`duration`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String property()` | – | – | – | – |
| `List<String> values()` | – | – | – | – |
| `String duration()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SetBlockStatement`

```text
static final record VJavaAst.SetBlockStatement implements VJavaAst.Statement
```

Atomic multi-variable assignment group (`set:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assignments` | `List<VJavaAst.SetVarStatement>` | ordered variable assignments executed atomically |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SetBlockStatement(List<VJavaAst.SetVarStatement> assignments, String sourceFile, int lineNumber)` | Copies assignments defensively. | `assignments`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VJavaAst.SetVarStatement> assignments()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SetVarStatement`

```text
static final record VJavaAst.SetVarStatement implements VJavaAst.Statement
```

Variable assignment or default initialization (`$ x = ...` or `default x = ...`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `varName` | `String` | variable name |
| `expression` | `String` | value expression |
| `isDefaultOnly` | `boolean` | `true` for `default` statements |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SetVarStatement(String varName, String expression, boolean isDefaultOnly, String sourceFile, int lineNumber)` | – | `varName`<br>`expression`<br>`isDefaultOnly`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String varName()` | – | – | – | – |
| `String expression()` | – | – | – | – |
| `boolean isDefaultOnly()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ShakeLayerStatement`

```text
static final record VJavaAst.ShakeLayerStatement implements VJavaAst.Statement
```

Layer-local damped screen shake (`shake <layer> amp <px> dur <s>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layerName` | `String` | target `SceneLayer` name |
| `amplitudePx` | `double` | shake amplitude in pixels |
| `durationSeconds` | `double` | shake duration in seconds |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShakeLayerStatement(String layerName, double amplitudePx, double durationSeconds, String sourceFile, int lineNumber)` | – | `layerName`<br>`amplitudePx`<br>`durationSeconds`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String layerName()` | – | – | – | – |
| `double amplitudePx()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.ShowStatement`

```text
static final record VJavaAst.ShowStatement implements VJavaAst.Statement
```

Displays or updates a character/sprite on stage (`show <tag> ...`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite or layered image tag |
| `attributes` | `List<String>` | attribute qualifiers |
| `positionExpr` | `String` | optional position/transform expression |
| `transitionExpr` | `String` | optional transition expression |
| `inlineAtl` | `List<VJavaAst.AtlStep>` | inline ATL animation steps |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShowStatement(String tag, List<String> attributes, String positionExpr, String transitionExpr, List<VJavaAst.AtlStep> inlineAtl, String sourceFile, int lineNumber)` | Copies attribute and inline ATL lists defensively. | `tag`<br>`attributes`<br>`positionExpr`<br>`transitionExpr`<br>`inlineAtl`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `List<String> attributes()` | – | – | – | – |
| `String positionExpr()` | – | – | – | – |
| `String transitionExpr()` | – | – | – | – |
| `List<VJavaAst.AtlStep> inlineAtl()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Sky3DStatement`

```text
static final record VJavaAst.Sky3DStatement implements VJavaAst.Statement
```

Sets the sky (`sky3d [<color>] [texture "<panorama>"]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `color` | `String` | colour or `null` |
| `texture` | `String` | panorama asset path, empty without |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sky3DStatement(String color, String texture, String sourceFile, int lineNumber)` | – | `color`<br>`texture`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String color()` | – | – | – | – |
| `String texture()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SolidPlatformStatement`

```text
static final record VJavaAst.SolidPlatformStatement implements VJavaAst.Statement
```

Marks a sprite tag as a solid or one-way collision platform for physics bodies.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target platform sprite tag |
| `oneWay` | `boolean` | `true` if upward jumps may pass through the platform from below |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SolidPlatformStatement(String tag, boolean oneWay, String sourceFile, int lineNumber)` | – | `tag`<br>`oneWay`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `boolean oneWay()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Spawn3DStatement`

```text
static final record VJavaAst.Spawn3DStatement implements VJavaAst.Statement
```

Places an object on the 3D stage (`spawn3d [<id>] <object|mesh> at <x> <y> <z>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | node identifier (the object name if omitted) |
| `meshAsset` | `String` | `object3d` name, built-in shape or mesh asset path |
| `x` | `String` | world X position expression |
| `y` | `String` | world Y position expression |
| `z` | `String` | world Z position expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Spawn3DStatement(String id, String meshAsset, String x, String y, String z, String sourceFile, int lineNumber)` | – | `id`<br>`meshAsset`<br>`x`<br>`y`<br>`z`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String meshAsset()` | – | – | – | – |
| `String x()` | – | – | – | – |
| `String y()` | – | – | – | – |
| `String z()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SpawnCutsceneStatement`

```text
static final record VJavaAst.SpawnCutsceneStatement implements VJavaAst.Statement
```

Launches an asynchronous background cutscene coroutine (`spawn_cutscene <label>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetLabel` | `String` | cutscene label name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpawnCutsceneStatement(String targetLabel, String sourceFile, int lineNumber)` | – | `targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SpawnStatement`

```text
static final record VJavaAst.SpawnStatement implements VJavaAst.Statement
```

Dynamically spawns a sprite on stage (`spawn <tag> <asset> [at <x> <y>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | new sprite tag |
| `assetOrTag` | `String` | registered image tag or asset path |
| `x` | `Double` | optional initial X (nullable) |
| `y` | `Double` | optional initial Y (nullable) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpawnStatement(String tag, String assetOrTag, Double x, Double y, String sourceFile, int lineNumber)` | – | `tag`<br>`assetOrTag`<br>`x`<br>`y`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String assetOrTag()` | – | – | – | – |
| `Double x()` | – | – | – | – |
| `Double y()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Statement`

```text
static sealed interface VJavaAst.Statement
```

Sealed hierarchy of all executable VN statements inside labels, menu branches, and conditionals.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String sourceFile()` | Returns the source file path where this statement appears. | – | source file path | – |
| `int lineNumber()` | Returns the 1-based line number where this statement appears. | – | 1-based line number | – |

## `VJavaAst.StopStatement`

```text
static final record VJavaAst.StopStatement implements VJavaAst.Statement
```

Stops playback on a named audio channel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `channel` | `String` | audio channel name |
| `fadeOutSeconds` | `double` | fade-out duration in seconds |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StopStatement(String channel, double fadeOutSeconds, String sourceFile, int lineNumber)` | – | `channel`<br>`fadeOutSeconds`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String channel()` | – | – | – | – |
| `double fadeOutSeconds()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Sun3DStatement`

```text
static final record VJavaAst.Sun3DStatement implements VJavaAst.Statement
```

Changes sun and ambient light (`sun3d ...`); unnamed settings stay as they are.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `direction` | `List<String>` | three expressions or empty |
| `color` | `String` | colour or `null` |
| `strength` | `String` | brightness expression or `null` |
| `shadows` | `Boolean` | `on`/`off` or `null` |
| `ambient` | `String` | ambient colour or `null` |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Sun3DStatement(List<String> direction, String color, String strength, Boolean shadows, String ambient, String sourceFile, int lineNumber)` | Copies the direction list. | `direction`<br>`color`<br>`strength`<br>`shadows`<br>`ambient`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> direction()` | – | – | – | – |
| `String color()` | – | – | – | – |
| `String strength()` | – | – | – | – |
| `Boolean shadows()` | – | – | – | – |
| `String ambient()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.SurfaceFrictionStatement`

```text
static final record VJavaAst.SurfaceFrictionStatement implements VJavaAst.Statement
```

Defines a floor surface friction multiplier zone (`surface_friction <id> rect x y w h factor <f>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | zone identifier |
| `x` | `double` | left X |
| `y` | `double` | top Y |
| `width` | `double` | zone width |
| `height` | `double` | zone height |
| `frictionFactor` | `double` | multiplier for acceleration and release friction |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SurfaceFrictionStatement(String id, double x, double y, double width, double height, double frictionFactor, String sourceFile, int lineNumber)` | – | `id`<br>`x`<br>`y`<br>`width`<br>`height`<br>`frictionFactor`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `double frictionFactor()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.TimeScaleStatement`

```text
static final record VJavaAst.TimeScaleStatement implements VJavaAst.Statement
```

Adjusts motion/physics time dilation scale (`time_scale <factor>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `factor` | `double` | time multiplier (`>= 0`) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimeScaleStatement(double factor, String sourceFile, int lineNumber)` | – | `factor`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double factor()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.TransformDef`

```text
static final record VJavaAst.TransformDef
```

Named ATL transform declaration (`transform center_zoom:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | transform identifier |
| `steps` | `List<VJavaAst.AtlStep>` | ordered ATL steps |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransformDef(String name, List<VJavaAst.AtlStep> steps, String sourceFile, int lineNumber)` | Validates name and copies steps list. | `name`<br>`steps`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAst.AtlStep> steps()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.TranslateBlock`

```text
static final record VJavaAst.TranslateBlock
```

Localization translation block (`translate deutsch <id>:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | target language name |
| `id` | `String` | block/line identifier or `"strings"` |
| `entries` | `List<VJavaAst.TranslateEntry>` | translation entries |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslateBlock(String language, String id, List<VJavaAst.TranslateEntry> entries, String sourceFile, int lineNumber)` | Validates language and id and copies entries list. | `language`<br>`id`<br>`entries`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `List<VJavaAst.TranslateEntry> entries()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.TranslateEntry`

```text
static final record VJavaAst.TranslateEntry
```

Single translated string entry inside a `TranslateBlock`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speaker` | `String` | optional speaker ID |
| `originalText` | `String` | source language text |
| `translatedText` | `String` | target language text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslateEntry(String speaker, String originalText, String translatedText)` | – | `speaker`<br>`originalText`<br>`translatedText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speaker()` | – | – | – | – |
| `String originalText()` | – | – | – | – |
| `String translatedText()` | – | – | – | – |

## `VJavaAst.TriggerZoneStatement`

```text
static final record VJavaAst.TriggerZoneStatement implements VJavaAst.Statement
```

Defines an invisible rectangular trigger zone invoking or jumping to a label upon entry.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zoneId` | `String` | unique trigger zone identifier |
| `x` | `double` | zone left X coordinate |
| `y` | `double` | zone top Y coordinate |
| `width` | `double` | zone width |
| `height` | `double` | zone height |
| `action` | `String` | trigger action (`"call"` or `"jump"`) |
| `targetLabel` | `String` | target label name |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerZoneStatement(String zoneId, double x, double y, double width, double height, String action, String targetLabel, String sourceFile, int lineNumber)` | – | `zoneId`<br>`x`<br>`y`<br>`width`<br>`height`<br>`action`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String zoneId()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.VoiceStatement`

```text
static final record VJavaAst.VoiceStatement implements VJavaAst.Statement
```

Associates a voice audio file with the next dialogue line.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | voice audio asset path |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceStatement(String assetPath, String sourceFile, int lineNumber)` | – | `assetPath`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.WaitMoveStatement`

```text
static final record VJavaAst.WaitMoveStatement implements VJavaAst.Statement
```

Pauses script progression until all active motion tweens for `tag` complete.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WaitMoveStatement(String tag, String sourceFile, int lineNumber)` | – | `tag`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Wasd3DInitStatement`

```text
static final record VJavaAst.Wasd3DInitStatement implements VJavaAst.Statement
```

Initializes first-person/orbit WASD 3D camera exploration (`wasd3d_init [speed <s>] [fov <deg>]`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speed` | `double` | movement speed in world units per second |
| `fovDegrees` | `double` | perspective field of view in degrees |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Wasd3DInitStatement(double speed, double fovDegrees, String sourceFile, int lineNumber)` | – | `speed`<br>`fovDegrees`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double speed()` | – | – | – | – |
| `double fovDegrees()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.WasdInitStatement`

```text
static final record VJavaAst.WasdInitStatement implements VJavaAst.Statement
```

Binds interactive WASD / arrow-key movement to a sprite tag with optional speed, bounds, inertia, auto-flip, and dash configuration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | target sprite tag |
| `speedPxPerSec` | `double` | speed in logical pixels per second |
| `minX` | `Double` | optional minimum X clamp (nullable) |
| `minY` | `Double` | optional minimum Y clamp (nullable) |
| `maxX` | `Double` | optional maximum X clamp (nullable) |
| `maxY` | `Double` | optional maximum Y clamp (nullable) |
| `normalizeDiagonal` | `boolean` | whether diagonal vectors are normalized to constant speed |
| `friction` | `double` | deceleration damping rate when input is released (`<= 0` disables inertia) |
| `acceleration` | `double` | acceleration responsiveness when input is held (`<= 0` uses instant speed) |
| `autoFlip` | `boolean` | whether to mirror `xzoom` automatically along movement direction |
| `dashKey` | `String` | optional dash key identifier (nullable) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WasdInitStatement(String tag, double speedPxPerSec, Double minX, Double minY, Double maxX, Double maxY, boolean normalizeDiagonal, double friction, double acceleration, String sourceFile, int lineNumber)` | Backwards-compatible constructor without auto-flip and dash key parameters. | `tag`: target sprite tag<br>`speedPxPerSec`: speed in logical pixels per second<br>`minX`: optional minimum X clamp (nullable)<br>`minY`: optional minimum Y clamp (nullable)<br>`maxX`: optional maximum X clamp (nullable)<br>`maxY`: optional maximum Y clamp (nullable)<br>`normalizeDiagonal`: whether diagonal vectors are normalized to constant speed<br>`friction`: deceleration damping rate when input is released<br>`acceleration`: acceleration responsiveness when input is held<br>`sourceFile`: source script path<br>`lineNumber`: 1-based line number | – |
| `WasdInitStatement(String tag, double speedPxPerSec, Double minX, Double minY, Double maxX, Double maxY, boolean normalizeDiagonal, String sourceFile, int lineNumber)` | Backwards-compatible constructor without explicit inertia parameters. | `tag`: target sprite tag<br>`speedPxPerSec`: speed in logical pixels per second<br>`minX`: optional minimum X clamp (nullable)<br>`minY`: optional minimum Y clamp (nullable)<br>`maxX`: optional maximum X clamp (nullable)<br>`maxY`: optional maximum Y clamp (nullable)<br>`normalizeDiagonal`: whether diagonal vectors are normalized to constant speed<br>`sourceFile`: source script path<br>`lineNumber`: 1-based line number | – |
| `WasdInitStatement(String tag, double speedPxPerSec, Double minX, Double minY, Double maxX, Double maxY, boolean normalizeDiagonal, double friction, double acceleration, boolean autoFlip, String dashKey, String sourceFile, int lineNumber)` | – | `tag`<br>`speedPxPerSec`<br>`minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`normalizeDiagonal`<br>`friction`<br>`acceleration`<br>`autoFlip`<br>`dashKey`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `double speedPxPerSec()` | – | – | – | – |
| `Double minX()` | – | – | – | – |
| `Double minY()` | – | – | – | – |
| `Double maxX()` | – | – | – | – |
| `Double maxY()` | – | – | – | – |
| `boolean normalizeDiagonal()` | – | – | – | – |
| `double friction()` | – | – | – | – |
| `double acceleration()` | – | – | – | – |
| `boolean autoFlip()` | – | – | – | – |
| `String dashKey()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.WasdStopStatement`

```text
static final record VJavaAst.WasdStopStatement implements VJavaAst.Statement
```

Stops WASD control for a specific sprite tag or all sprites (`tag == null`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | optional sprite tag (nullable) |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WasdStopStatement(String tag, String sourceFile, int lineNumber)` | – | `tag`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.WhileStatement`

```text
static final record VJavaAst.WhileStatement implements VJavaAst.Statement
```

Conditional loop block guarded against infinite loops (`while <condExpr>:`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `conditionExpr` | `String` | boolean loop condition |
| `body` | `List<VJavaAst.Statement>` | loop body statements |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WhileStatement(String conditionExpr, List<VJavaAst.Statement> body, String sourceFile, int lineNumber)` | Copies loop body defensively. | `conditionExpr`<br>`body`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String conditionExpr()` | – | – | – | – |
| `List<VJavaAst.Statement> body()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.WindowStatement`

```text
static final record VJavaAst.WindowStatement implements VJavaAst.Statement
```

Controls dialogue window visibility (`window show|hide|auto`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `action` | `String` | window action keyword |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowStatement(String action, String sourceFile, int lineNumber)` | – | `action`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String action()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.WithStatement`

```text
static final record VJavaAst.WithStatement implements VJavaAst.Statement
```

Applies a standalone transition to the active stage (`with <transition>`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `transitionExpr` | `String` | transition expression |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WithStatement(String transitionExpr, String sourceFile, int lineNumber)` | – | `transitionExpr`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String transitionExpr()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.YSortStatement`

```text
static final record VJavaAst.YSortStatement implements VJavaAst.Statement
```

Enables or disables Y-position depth sorting on the master sprite layer (`ysort true|false`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `enabled` | `boolean` | whether Y-sorting is enabled |
| `sourceFile` | `String` | source script path |
| `lineNumber` | `int` | 1-based line number |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `YSortStatement(boolean enabled, String sourceFile, int lineNumber)` | – | `enabled`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean enabled()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAst.Zone3DStatement`

```text
static final record VJavaAst.Zone3DStatement implements VJavaAst.Statement
```

Invisible trigger box (`zone3d <id> at x y z size w h d jump <label>` or `zone3d <id> off`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | zone id |
| `box` | `List<String>` | x, y, z, width, height, depth expressions; empty for `off` |
| `targetLabel` | `String` | label jumped to on entering, empty for `off` |
| `sourceFile` | `String` | source file |
| `lineNumber` | `int` | source line |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Zone3DStatement(String id, List<String> box, String targetLabel, String sourceFile, int lineNumber)` | Copies the expressions. | `id`<br>`box`<br>`targetLabel`<br>`sourceFile`<br>`lineNumber` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `List<String> box()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |

## `VJavaAudioAst`

```text
final class VJavaAudioAst
```

AST der `.vjava`-Adaptive-Music- und DSP-Graph-DSL (`#2025`). Erstklassige Deklarationen: `music_graph` (mit `state`, `transition`, `stinger`), `dsp_bus` (mit verschachtelten `dsp_node`), freistehende `dsp_node` und `audio_zone`. Jeder Knoten trägt einen exakten `SourceSpan`. `print(List)` erzeugt eine kanonische, wieder einlesbare Quelltextform (Round-Trip).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String unquote(String raw)` | Entfernt Anführungszeichen und `\`-Escapes eines Rohwerts. | `raw`: Rohwert | Klartext | – |
| `static String print(List<? extends VJavaAudioAst.AudioDeclaration> declarations)` | Druckt Deklarationen in kanonischer Form (4 Leerzeichen Einrückung, eine Leerzeile dazwischen). | `declarations`: Deklarationen | Quelltext | – |

## `VJavaAudioAst.AudioDeclaration`

```text
static sealed interface VJavaAudioAst.AudioDeclaration
```

Gemeinsame Schnittstelle aller Top-Level-Audio-Deklarationen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name der Deklaration. | – | Name | – |
| `VJavaAudioAst.SourceSpan span()` | Quelltextbereich inklusive Block. | – | Span | – |

## `VJavaAudioAst.AudioMaterialDecl`

```text
static final record VJavaAudioAst.AudioMaterialDecl implements VJavaAudioAst.AudioDeclaration
```

Akustik-Material einer Fläche, `@audio_material FLAECHE MATERIAL` (`#2141`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Flächen- oder Raumname |
| `material` | `String` | Materialname |
| `span` | `VJavaAudioAst.SourceSpan` | Fundstelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioMaterialDecl(String name, String material, VJavaAudioAst.SourceSpan span)` | – | `name`<br>`material`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String material()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.AudioPortalDecl`

```text
static final record VJavaAudioAst.AudioPortalDecl implements VJavaAudioAst.AudioDeclaration
```

Akustisches Portal zwischen zwei Räumen, `@audio_portal VON NACH [BREITE]` (`#2141`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | erster Raum |
| `to` | `String` | zweiter Raum |
| `width` | `double` | Öffnungsbreite in Metern |
| `span` | `VJavaAudioAst.SourceSpan` | Fundstelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioPortalDecl(String from, String to, double width, VJavaAudioAst.SourceSpan span)` | – | `from`<br>`to`<br>`width`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.AudioZoneDecl`

```text
static final record VJavaAudioAst.AudioZoneDecl implements VJavaAudioAst.AudioDeclaration
```

Räumliche Audiozone `audio_zone name`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Zonenname |
| `properties` | `List<VJavaAudioAst.Property>` | Eigenschaften (z. B. `bounds`, `bus`, `snapshot`) |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioZoneDecl(String name, List<VJavaAudioAst.Property> properties, VJavaAudioAst.SourceSpan span)` | Kopiert die Liste defensiv. | `name`<br>`properties`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAudioAst.Property> properties()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.DspBusDecl`

```text
static final record VJavaAudioAst.DspBusDecl implements VJavaAudioAst.AudioDeclaration
```

Mix-Bus `dsp_bus name [-> parent]` mit Eigenschaften und DSP-Kette.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Busname |
| `parent` | `String` | Elternbus oder `null` |
| `properties` | `List<VJavaAudioAst.Property>` | Eigenschaften (z. B. `gain`, `cutoff`) |
| `nodes` | `List<VJavaAudioAst.DspNodeDecl>` | DSP-Kette in Routing-Reihenfolge |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DspBusDecl(String name, String parent, List<VJavaAudioAst.Property> properties, List<VJavaAudioAst.DspNodeDecl> nodes, VJavaAudioAst.SourceSpan span)` | Kopiert die Listen defensiv. | `name`<br>`parent`<br>`properties`<br>`nodes`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String parent()` | – | – | – | – |
| `List<VJavaAudioAst.Property> properties()` | – | – | – | – |
| `List<VJavaAudioAst.DspNodeDecl> nodes()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.DspNodeDecl`

```text
static final record VJavaAudioAst.DspNodeDecl implements VJavaAudioAst.AudioDeclaration
```

DSP-Knoten `dsp_node kind name`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | Knotentyp (z. B. `lowpass`, `compressor`, `reverb`) |
| `name` | `String` | Knotenname |
| `properties` | `List<VJavaAudioAst.Property>` | Parameter |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DspNodeDecl(String kind, String name, List<VJavaAudioAst.Property> properties, VJavaAudioAst.SourceSpan span)` | Kopiert die Liste defensiv. | `kind`<br>`name`<br>`properties`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAudioAst.Property> properties()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.MusicGraphDecl`

```text
static final record VJavaAudioAst.MusicGraphDecl implements VJavaAudioAst.AudioDeclaration
```

Adaptiver Musik-Zustandsgraph.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Graphname |
| `properties` | `List<VJavaAudioAst.Property>` | Graph-Eigenschaften (z. B. `tempo`, `meter`, `initial`) |
| `states` | `List<VJavaAudioAst.MusicStateDecl>` | Musikzustände |
| `transitions` | `List<VJavaAudioAst.TransitionDecl>` | Übergänge |
| `stingers` | `List<VJavaAudioAst.StingerDecl>` | Stinger |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicGraphDecl(String name, List<VJavaAudioAst.Property> properties, List<VJavaAudioAst.MusicStateDecl> states, List<VJavaAudioAst.TransitionDecl> transitions, List<VJavaAudioAst.StingerDecl> stingers, VJavaAudioAst.SourceSpan span)` | Kopiert die Listen defensiv. | `name`<br>`properties`<br>`states`<br>`transitions`<br>`stingers`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAudioAst.Property> properties()` | – | – | – | – |
| `List<VJavaAudioAst.MusicStateDecl> states()` | – | – | – | – |
| `List<VJavaAudioAst.TransitionDecl> transitions()` | – | – | – | – |
| `List<VJavaAudioAst.StingerDecl> stingers()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.MusicStateDecl`

```text
static final record VJavaAudioAst.MusicStateDecl
```

Musikzustand (`state`) mit Stems und Eigenschaften.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Zustandsname |
| `properties` | `List<VJavaAudioAst.Property>` | Eigenschaften (z. B. `stem`, `loop`) |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicStateDecl(String name, List<VJavaAudioAst.Property> properties, VJavaAudioAst.SourceSpan span)` | Kopiert die Liste defensiv. | `name`<br>`properties`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAudioAst.Property> properties()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.PolyphonyGroupDecl`

```text
static final record VJavaAudioAst.PolyphonyGroupDecl implements VJavaAudioAst.AudioDeclaration
```

Stimmgrenze `polyphony_group name` (`#2155`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Gruppenname |
| `maxVoices` | `int` | höchstens gleichzeitige Stimmen |
| `stealingPolicy` | `String` | `oldest`, `quietest` oder `furthest` |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolyphonyGroupDecl(String name, int maxVoices, String stealingPolicy, VJavaAudioAst.SourceSpan span)` | – | `name`<br>`maxVoices`<br>`stealingPolicy`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int maxVoices()` | – | – | – | – |
| `String stealingPolicy()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.Property`

```text
static final record VJavaAudioAst.Property
```

Eigenschaftszeile `key value…` innerhalb einer Deklaration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `String` | Schlüssel |
| `values` | `List<String>` | Rohwerte (Strings inklusive Anführungszeichen) |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich der Zeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Property(String key, List<String> values, VJavaAudioAst.SourceSpan span)` | Kopiert die Werte defensiv. | `key`<br>`values`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String value(int index)` | Wert ohne Anführungszeichen. | `index`: Wertindex | Wert (Strings unquoted und unescaped) | – |
| `double number(int index)` | Wert als Zahl. | `index`: Wertindex | numerischer Wert | `NumberFormatException`: wenn der Wert keine Zahl ist |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String key()` | – | – | – | – |
| `List<String> values()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.SnapshotDecl`

```text
static final record VJavaAudioAst.SnapshotDecl implements VJavaAudioAst.AudioDeclaration
```

Mix-Zustand `audio_snapshot name` mit Zeilen `bus_parameter BUS gain DB` (`#2105`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Snapshot-Name |
| `parameters` | `List<VJavaAudioAst.Property>` | Zeilen mit Schlüssel `bus_parameter` und Werten Bus, Parameter, Zahl |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SnapshotDecl(String name, List<VJavaAudioAst.Property> parameters, VJavaAudioAst.SourceSpan span)` | Kopiert die Liste. | `name`<br>`parameters`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<String, Double> gainsDb()` | Lautstärken je Bus. | – | Bus → Pegel in dB, höchstens 0 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<VJavaAudioAst.Property> parameters()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.SourceSpan`

```text
static final record VJavaAudioAst.SourceSpan
```

Exakter Quelltextbereich (1-basierte Zeilen und Spalten; Spalten zählen Tabs als 4 Spalten wie `VJavaLexer`; `endColumn` ist exklusiv).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | Quelldatei |
| `startLine` | `int` | erste Zeile |
| `startColumn` | `int` | erste Spalte |
| `endLine` | `int` | letzte Zeile |
| `endColumn` | `int` | Spalte hinter dem letzten Zeichen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SourceSpan(String sourceFile, int startLine, int startColumn, int endLine, int endColumn)` | – | `sourceFile`<br>`startLine`<br>`startColumn`<br>`endLine`<br>`endColumn` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `int startLine()` | – | – | – | – |
| `int startColumn()` | – | – | – | – |
| `int endLine()` | – | – | – | – |
| `int endColumn()` | – | – | – | – |

## `VJavaAudioAst.StingerDecl`

```text
static final record VJavaAudioAst.StingerDecl
```

Stinger (kurzes musikalisches Akzent-Sample).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Stinger-Name |
| `asset` | `String` | Asset-Pfad (roh, mit Anführungszeichen) oder `null` |
| `properties` | `List<VJavaAudioAst.Property>` | Eigenschaften |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StingerDecl(String name, String asset, List<VJavaAudioAst.Property> properties, VJavaAudioAst.SourceSpan span)` | Kopiert die Liste defensiv. | `name`<br>`asset`<br>`properties`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String asset()` | – | – | – | – |
| `List<VJavaAudioAst.Property> properties()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioAst.TransitionDecl`

```text
static final record VJavaAudioAst.TransitionDecl
```

Zustandsübergang `transition from -> to [on trigger]`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `String` | Quellzustand (`*` = beliebig) |
| `to` | `String` | Zielzustand |
| `trigger` | `String` | Auslöser (roh, z. B. `"enemy_spotted"`) oder `null` |
| `properties` | `List<VJavaAudioAst.Property>` | Eigenschaften (z. B. `quantize`, `fade`, `stinger`) |
| `span` | `VJavaAudioAst.SourceSpan` | Quelltextbereich |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransitionDecl(String from, String to, String trigger, List<VJavaAudioAst.Property> properties, VJavaAudioAst.SourceSpan span)` | Kopiert die Liste defensiv. | `from`<br>`to`<br>`trigger`<br>`properties`<br>`span` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String from()` | – | – | – | – |
| `String to()` | – | – | – | – |
| `String trigger()` | – | – | – | – |
| `List<VJavaAudioAst.Property> properties()` | – | – | – | – |
| `VJavaAudioAst.SourceSpan span()` | – | – | – | – |

## `VJavaAudioDslParser`

```text
final class VJavaAudioDslParser
```

Parser der Adaptive-Music- und DSP-Graph-DSL (`#2025`). Arbeitet auf den einrückungsbewussten Tokens von `VJavaLexer` und zerlegt jede Zeile mit `VJavaLexer#splitDslWords(String)`. Grammatik (Blöcke per Einrückung, `:` am Kopf genau dann, wenn ein Block folgt): music\_graph NAME\[:\] \{ property | state NAME\[:\] \{property\} | transition (NAME|\*) -&gt; NAME \[on TRIGGER\]\[:\] \{property\} | stinger NAME \[ASSET\]\[:\] \{property\} \} dsp\_bus NAME \[-&gt; PARENT\]\[:\] \{ property | dsp\_node KIND NAME\[:\] \{property\} \} dsp\_node KIND NAME\[:\] \{ property \} audio\_zone NAME\[:\] \{ property \} polyphony\_group NAME\[:\] \{ max\_voices N | stealing\_policy oldest|quietest|furthest \} property := KEY \{VALUE\} Semantische Prüfungen: eindeutige Zustands-/Stinger-Namen je Graph, Übergänge referenzieren deklarierte Zustände, `stinger`-Eigenschaften in Übergängen referenzieren deklarierte Stinger, eindeutige Knotennamen je Bus.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaAudioAst.AudioDeclaration> parse(String sourceFile, String source)` | Parst eine Quelle, die ausschließlich Audio-DSL-Deklarationen enthält. | `sourceFile`: logischer Dateiname für Spans und Fehler<br>`source`: Quelltext | Deklarationen in Quellreihenfolge | `VJavaParseException`: bei Syntax- oder Semantikfehlern |
| `static boolean isTopLevelKeyword(String keyword)` | Ob ein Top-Level-Schlüsselwort eine Audio-DSL-Deklaration einleitet. | `keyword`: erstes Wort einer Zeile | `true` für `music_graph`, `dsp_bus`, `dsp_node`, `audio_zone` | – |
| `static VJavaAudioAst.AudioDeclaration parseDeclaration(List<VJavaLexer.Token> tokens)` | Parst eine einzelne Top-Level-Deklaration aus Kopfzeile plus Block-Tokens. | `tokens`: Kopf-LINE gefolgt von optionalem INDENT…DEDENT-Block | Deklaration | `VJavaParseException`: bei Fehlern |

## `VJavaAudioGraphAnalyzer`

```text
final class VJavaAudioGraphAnalyzer
```

Statische Analyse der Adaptive-Music- und DSP-Graph-Deklarationen (`#2049`). Prüft Zyklenfreiheit der `dsp_bus`-Verbindungen (`-> parent`), das Vorhandensein der Stem-Dateien, konsistente Abtastraten und Stem-Längen sowie die Erreichbarkeit aller `state`-Knoten eines `music_graph` vom Startzustand. Die Analyse ist frei von Datei- und Audio-Abhängigkeiten: Audio-Metadaten liefert ein `StemProbe`, den `de.swfdtf.tools.VJavaLinter` über den Audio-Decoder bereitstellt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DURATION_TOLERANCE_SECONDS` | `double` | `0.002` | Toleranz in Sekunden, innerhalb derer zwei Stem-Längen als gleich lang gelten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VJavaAudioGraphAnalyzer.Finding> analyze(List<? extends VJavaAudioAst.AudioDeclaration> declarations, VJavaAudioGraphAnalyzer.StemProbe probe)` | Analysiert Audio-Deklarationen. | `declarations`: Deklarationen (beliebig viele Dateien; Spans tragen ihre Datei)<br>`probe`: Audio-Metadaten | Befunde in Quellreihenfolge je Prüfung | – |

## `VJavaAudioGraphAnalyzer.Code`

```text
static final enum VJavaAudioGraphAnalyzer.Code
```

Stabile Fehlercodes der Audio-Graph-Analyse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUDIO_GRAPH_CYCLE` | Zyklus in den `dsp_bus`-Verbindungen. |
| `STEM_DURATION_MISMATCH` | Stems desselben Zustands haben unterschiedliche Längen. |
| `UNREACHABLE_MUSIC_STATE` | Zustand ist vom Startzustand aus über keine Transition erreichbar. |
| `MISSING_STEM_FILE` | Referenzierte Stem- oder Stinger-Datei existiert nicht. |
| `STEM_SAMPLE_RATE_MISMATCH` | Stems eines `music_graph` haben unterschiedliche Abtastraten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VJavaAudioGraphAnalyzer.Code[] values()` | – | – | – | – |
| `static VJavaAudioGraphAnalyzer.Code valueOf(String name)` | – | `name` | – | – |

## `VJavaAudioGraphAnalyzer.Finding`

```text
static final record VJavaAudioGraphAnalyzer.Finding
```

Einzelner Befund mit exakter Quellposition.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `VJavaAudioGraphAnalyzer.Code` | Fehlercode |
| `message` | `String` | Meldung |
| `sourceFile` | `String` | Quelldatei |
| `line` | `int` | 1-basierte Zeile |
| `column` | `int` | 1-basierte Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(VJavaAudioGraphAnalyzer.Code code, String message, String sourceFile, int line, int column)` | – | `code`<br>`message`<br>`sourceFile`<br>`line`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VJavaAudioGraphAnalyzer.Code code()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `VJavaAudioGraphAnalyzer.StemInfo`

```text
static final record VJavaAudioGraphAnalyzer.StemInfo
```

Audio-Metadaten einer Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sampleRate` | `int` | Abtastrate in Hz (`<= 0`, wenn unbekannt) |
| `durationSeconds` | `double` | Länge in Sekunden (`NaN`, wenn unbekannt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StemInfo(int sampleRate, double durationSeconds)` | – | `sampleRate`<br>`durationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int sampleRate()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |

## `VJavaAudioGraphAnalyzer.StemProbe`

```text
static interface VJavaAudioGraphAnalyzer.StemProbe
```

Liefert Audio-Metadaten zu einem Asset-Pfad der Deklaration.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<VJavaAudioGraphAnalyzer.StemInfo> probe(String assetPath)` | Untersucht eine Audiodatei. | `assetPath`: Pfad, wie er in der Deklaration steht (ohne Anführungszeichen) | Metadaten oder `Optional#empty()`, wenn die Datei nicht existiert | – |

## `VJavaBudgetScheduler`

```text
final class VJavaBudgetScheduler
```

Kooperativer Scheduler mit Zeitbudget je Frame für Hintergrund-Coroutines (`#1120`). Unterbrochen wird an Schleifenkanten; synchrone Aufrufe innerhalb eines Schleifendurchlaufs laufen zu Ende. Die Prüfung rechnet den bisher längsten Durchlauf ein, damit der nächste das Budget nicht überzieht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VJavaBudgetScheduler(long budgetNanos)` | Erzeugt einen Scheduler mit Systemuhr. | `budgetNanos`: Budget je Frame, z. B. `500_000` | – |
| `VJavaBudgetScheduler(long budgetNanos, LongSupplier clock)` | Erzeugt einen Scheduler mit eigener Uhr. | `budgetNanos`: Budget je Frame<br>`clock`: monotone Uhr in Nanosekunden | `IllegalArgumentException`: bei nicht positivem Budget |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CoroutineScheduler.Coroutine spawn(VJavaCoreInterpreter interpreter, String module, String function, Object... args)` | Startet eine `async def`-Funktion als Hintergrund-Task. | `interpreter`: Interpreter<br>`module`: Modul<br>`function`: Funktion<br>`args`: Argumente | Coroutine | – |
| `long tick(double dt)` | Führt Tasks reihum aus, bis das Budget erschöpft ist oder jeder einmal an der Reihe war. | `dt`: Frame-Dauer in Sekunden | verbrauchte Nanosekunden | – |
| `int activeCount()` | Anzahl noch laufender Tasks. | – | Anzahl | – |
