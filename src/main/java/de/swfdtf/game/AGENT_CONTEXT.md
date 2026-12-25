# Package `de.swfdtf.game` — AGENT_CONTEXT

## Zweck des Pakets
Stabile API fuer eigene `.java`-Dateien im Spielprojekt; nur additive Aenderungen. Die Engine implementiert die
Schnittstellen.

## Enthaltene Typen

| Typ | Art |
| :-- | :-- |
| `FakeGame` | class |
| `Await` | class |
| `Draw` | @interface |
| `EveryFrame` | @interface |
| `Game` | interface |
| `GameAudio` | interface |
| `GameCanvas` | interface |
| `GameLog` | interface |
| `GameScene` | interface |
| `GameStage` | interface |
| `GameVars` | interface |
| `Keep` | @interface |
| `OnClick` | @interface |
| `OnLabel` | @interface |
| `OnLoad` | @interface |
| `OnSave` | @interface |
| `OnZone` | @interface |
| `Save` | @interface |
| `VJava` | @interface |
| `package-info` | Paketdoku |

## Öffentliche API-Signaturen

### `FakeGame`

```java
public FakeGame()
public <T> T inject(T target)
public List<String> events()
public List<String> jumps()
public void advance(double seconds)
public void returnFrom(String label, Object value)
public GameVars vars()
public GameScene scene()
public GameAudio audio()
public GameStage stage3d()
public GameLog log()
public void jump(String label)
public void call(String label, Consumer<Object> onReturn)
public void after(double seconds, Runnable task)
```


### `Await`

```java
public Await()
public synchronized void complete(T result)
public synchronized boolean isDone()
public synchronized T value()
```

### `Draw`

```java
String value() default ""
```

### `EveryFrame`

Marker-Annotation.

### `Game`

```java
GameVars vars()
GameScene scene()
GameAudio audio()
GameStage stage3d()
GameLog log()
void jump(String label)
void call(String label, Consumer<Object> onReturn)
void after(double seconds, Runnable task)
```

### `GameAudio`

```java
void music(String file)
void stopMusic()
void sound(String file)
```

### `GameCanvas`

```java
double width()
double height()
void rect(double x, double y, double w, double h, String color)
void line(double x1, double y1, double x2, double y2, double width, String color)
void image(String image, double x, double y, double w, double h)
void text(String text, double x, double y, String color)
double mouseX()
double mouseY()
boolean clicked()
boolean pressed(String action)
```

### `GameLog`

```java
void info(String message)
void warn(String message)
```

### `GameScene`

```java
void background(String image)
void show(String image, double x, double y)
void hide(String tag)
```

### `GameStage`

```java
void spawn(String model, String id, double x, double y, double z)
void despawn(String id)
void move(String id, double x, double y, double z)
double[] position(String id)
```

### `GameVars`

```java
Object get(String name)
void set(String name, Object value)
default int getInt(String name, int fallback)
```

### `Keep`

Marker-Annotation.

### `OnClick`

```java
String value()
```

### `OnLabel`

```java
String value() default ""
```

### `OnLoad`

Marker-Annotation.

### `OnSave`

Marker-Annotation.

### `OnZone`

```java
String value()
```

### `Save`

Marker-Annotation.

### `VJava`

Marker-Annotation.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine.

## Architekturentscheidungen (ADR)
- [ADR-0006](../../../../../../docs/adr/0006-api-fuer-eigene-java-klassen.md)
- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
