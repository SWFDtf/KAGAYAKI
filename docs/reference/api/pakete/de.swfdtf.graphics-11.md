# `de.swfdtf.graphics`: SceneController.StageEntry bis SkeletonRetargeter

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SceneController.StageEntry`

```text
static final record SceneController.StageEntry
```

Immutable serializable snapshot of a single visible sprite or background on stage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | semantic tag (e.g., `"lena"`) |
| `attributes` | `List<String>` | active sprite attributes (e.g., `["happy", "winter"]`) |
| `positionName` | `String` | named preset or transform name (nullable) |
| `assetPath` | `String` | resolved asset path (nullable) |
| `transform` | `Transform2D` | copied transform state |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StageEntry(String tag, List<String> attributes, String positionName, String assetPath, Transform2D transform)` | Normalizes null collections and copies the node transform defensively. | `tag`<br>`attributes`<br>`positionName`<br>`assetPath`<br>`transform` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `List<String> attributes()` | – | – | – | – |
| `String positionName()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `Transform2D transform()` | – | – | – | – |

## `SceneController.StageSnapshot`

```text
static final record SceneController.StageSnapshot
```

Snapshot of the full visual stage state for deterministic M4 rollback/save restoration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `backgroundTag` | `String` | active background tag (nullable) |
| `backgroundAssetPath` | `String` | active background path (nullable) |
| `backgroundTransform` | `Transform2D` | background transform copy |
| `activeSprites` | `Map<String, SceneController.StageEntry>` | ordered map of active character/master sprite tags |
| `motionSnapshot` | `ObjectMotionController.MotionSnapshot` | optional captured `ObjectMotionController.MotionSnapshot` (nullable) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StageSnapshot(String backgroundTag, String backgroundAssetPath, Transform2D backgroundTransform, Map<String, SceneController.StageEntry> activeSprites)` | Backwards-compatible 4-argument constructor without motion state. | `backgroundTag`: active background tag (nullable)<br>`backgroundAssetPath`: active background path (nullable)<br>`backgroundTransform`: background transform copy<br>`activeSprites`: ordered map of active character/master sprite tags | – |
| `StageSnapshot(String backgroundTag, String backgroundAssetPath, Transform2D backgroundTransform, Map<String, SceneController.StageEntry> activeSprites, ObjectMotionController.MotionSnapshot motionSnapshot)` | Normalizes the background transform and defensively copies active sprite entries. | `backgroundTag`<br>`backgroundAssetPath`<br>`backgroundTransform`<br>`activeSprites`<br>`motionSnapshot` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String backgroundTag()` | – | – | – | – |
| `String backgroundAssetPath()` | – | – | – | – |
| `Transform2D backgroundTransform()` | – | – | – | – |
| `Map<String, SceneController.StageEntry> activeSprites()` | – | – | – | – |
| `ObjectMotionController.MotionSnapshot motionSnapshot()` | – | – | – | – |

## `SceneGraph`

```text
final class SceneGraph
```

Root scene graph managing Z-ordered `SceneLayer`s, active `ScreenShake`, and normalized mouse coordinates for 2.5D parallax rendering. Pre-populates the 8 blueprint-standard layers in ascending Z-order: `background (-100)`, `master (0)`, `foreground (100)`, `screens (200)`, `overlay (300)`, `modal (400)`, `toast (500)`, and `inspector (1000)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LAYER_BACKGROUND` | `String` | `"background"` | Standard layer name for backgrounds (`SceneLayer#Z_BACKGROUND`). |
| `LAYER_MASTER` | `String` | `"master"` | Standard layer name for the main character/sprite stage (`SceneLayer#Z_MASTER`). |
| `LAYER_FOREGROUND` | `String` | `"foreground"` | Standard layer name for foreground particles and vignettes (`SceneLayer#Z_FOREGROUND`). |
| `LAYER_SCREENS` | `String` | `"screens"` | Standard layer name for dialog boxes and HUD screens (`SceneLayer#Z_SCREENS`). |
| `LAYER_OVERLAY` | `String` | `"overlay"` | Standard layer name for transient choice/prompt overlays (`SceneLayer#Z_OVERLAY`). |
| `LAYER_MODAL` | `String` | `"modal"` | Standard layer name for modal menus (`SceneLayer#Z_MODAL`). |
| `LAYER_TOAST` | `String` | `"toast"` | Standard layer name for toast notifications (`SceneLayer#Z_TOAST`). |
| `LAYER_INSPECTOR` | `String` | `"inspector"` | Standard layer name for cursors and developer inspectors (`SceneLayer#Z_INSPECTOR`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneGraph()` | Constructs a `SceneGraph` pre-populated with all 8 standard blueprint layers. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SceneLayer getLayer(String name)` | Looks up a layer by exact name. | `name`: layer name | matching `SceneLayer`, or `null` if not registered | – |
| `SceneLayer getOrCreateLayer(String name, int zOrder)` | Returns an existing layer named `name`, or creates and registers a new one with `zOrder`. | `name`: layer name (non-null, non-blank)<br>`zOrder`: Z-order used if a new layer is created | existing or newly created `SceneLayer` | – |
| `List<SceneLayer> getLayersSorted()` | Returns an unmodifiable list of all registered layers stably sorted by `SceneLayer#getZOrder()` in ascending order. | – | Z-sorted layers | – |
| `void addNode(String layerName, SceneNode node)` | Adds a `SceneNode` to the named layer. | `layerName`: target layer name<br>`node`: node to add (must not be `null`) | – | `IllegalArgumentException`: if no layer with `layerName` exists |
| `int removeByTag(String layerName, String tag)` | Removes all top-level nodes with matching `tag` from the specified layer. | `layerName`: target layer name<br>`tag`: tag to remove | number of removed nodes, or `0` if the layer does not exist | – |
| `void clearAll()` | Removes all nodes from every layer while preserving the layer definitions themselves. | – | – | – |
| `ScreenShake getScreenShake()` | Returns the currently active `ScreenShake`, if any. | – | currently active `ScreenShake`, or `null` if none | – |
| `void setScreenShake(ScreenShake screenShake)` | Sets or clears the active `ScreenShake` effect applied to world layers. | `screenShake`: active screen shake or `null` | – | – |
| `void update(float dt)` | Advances active time-dependent scene effects (such as `ScreenShake` and per-layer shakes) by `dt` seconds. | `dt`: elapsed time in seconds (`>= 0`) | – | – |
| `boolean shakeLayer(String layerName, float amplitudePx, float durationSeconds)` | Triggers a layer-local damped screen shake on `layerName` without altering sprite coordinates. | `layerName`: target layer name (e.g. `LAYER_MASTER` or `LAYER_BACKGROUND`)<br>`amplitudePx`: shake amplitude in logical pixels<br>`durationSeconds`: duration in seconds | `true` if the target layer exists | – |
| `Vec2f getLayerShakeOffset(String layerName)` | Returns the current render-time shake offset for `layerName`. | `layerName`: target layer name | layer shake offset, or `Vec2f#ZERO` | – |
| `void setNormalizedMouse(float nx, float ny)` | Sets the normalized mouse position relative to the center of the logical canvas, clamped to `[-1, 1]` along each axis, for 2.5D parallax calculations. | `nx`: normalized horizontal cursor offset in `[-1, 1]` (`0` = center)<br>`ny`: normalized vertical cursor offset in `[-1, 1]` (`0` = center) | – | – |
| `float getNormalizedMouseX()` | Returns the clamped normalized mouse X offset in `[-1, 1]`. | – | clamped normalized mouse X offset in `[-1, 1]` | – |
| `float getNormalizedMouseY()` | Returns the clamped normalized mouse Y offset in `[-1, 1]`. | – | clamped normalized mouse Y offset in `[-1, 1]` | – |
| `Vec2f getNormalizedMouse()` | Returns the normalized mouse offset vector `(nx, ny)`. | – | normalized mouse offset vector `(nx, ny)` | – |

## `SceneLayer`

```text
final class SceneLayer
```

Named, Z-ordered layer within a `SceneGraph`. Holds an ordered list of `SceneNode`s, controls layer visibility and parallax weighting, supports optional Y-position depth sorting (`ysort`) and per-layer `ScreenShake`, and exposes blueprint-standard Z-order constants ranging from `Z_BACKGROUND` (`-100`) to `Z_INSPECTOR` (`1000`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `Z_BACKGROUND` | `int` | `-100` | Z-order for background layer (still images, videos, panoramas). |
| `Z_MASTER` | `int` | `0` | Z-order for master stage layer (2D character sprites, layered images). |
| `Z_FOREGROUND` | `int` | `100` | Z-order for foreground layer (particles, weather, lighting vignettes). |
| `Z_SCREENS` | `int` | `200` | Z-order for UI screens layer (ADV/NVL/bubble dialog boxes, quick menus, HUDs). |
| `Z_OVERLAY` | `int` | `300` | Z-order for transient overlays layer (choice menus, text prompts, popups). |
| `Z_MODAL` | `int` | `400` | Z-order for modal menus layer (main menu, save/load, preferences, history, gallery). |
| `Z_TOAST` | `int` | `500` | Z-order for system toast notifications layer (achievement popups, skip/auto HUD). |
| `Z_INSPECTOR` | `int` | `1000` | Z-order for cursor and developer inspector overlay layer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneLayer(String name, int zOrder)` | Creates a new visible `SceneLayer` with zero layer parallax. | `name`: unique layer name (non-null, non-blank)<br>`zOrder`: layer draw order (lower values render behind higher values) | – |
| `SceneLayer(String name, int zOrder, float parallaxFactor)` | Creates a new visible `SceneLayer` with an explicit parallax factor. | `name`: unique layer name (non-null, non-blank)<br>`zOrder`: layer draw order<br>`parallaxFactor`: normalized mouse-parallax displacement factor for this layer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getName()` | Returns the layer name. | – | layer name | – |
| `int getZOrder()` | Returns the layer Z-order. | – | layer Z-order | – |
| `SceneLayer setZOrder(int zOrder)` | Updates the Z-order of this layer. | `zOrder`: new Z-order | `this` for fluent chaining | – |
| `boolean isVisible()` | Returns whether this layer is rendered. | – | `true` if this layer is rendered | – |
| `SceneLayer setVisible(boolean visible)` | Sets whether this layer should be rendered. | `visible`: visibility toggle | `this` for fluent chaining | – |
| `float getParallaxFactor()` | Returns the layer-wide normalized mouse parallax factor. | – | layer-wide normalized mouse parallax factor | – |
| `SceneLayer setParallaxFactor(float parallaxFactor)` | Sets the layer-wide normalized mouse parallax factor. | `parallaxFactor`: parallax displacement factor | `this` for fluent chaining | – |
| `SceneLayer addNode(SceneNode node)` | Appends a `SceneNode` to this layer if not already present. | `node`: node to add (must not be `null`) | `this` for fluent chaining | – |
| `boolean removeNode(SceneNode node)` | Removes a specific `SceneNode` from this layer. | `node`: node to remove | `true` if the node was present and removed | – |
| `int removeByTag(String tag)` | Removes all top-level nodes in this layer whose `SceneNode#getTag()` equals `tag`. | `tag`: tag to match (returns `0` if `null`) | number of removed nodes | – |
| `List<SceneNode> findByTag(String tag)` | Finds all top-level nodes in this layer whose `SceneNode#getTag()` equals `tag`, preserving insertion order. | `tag`: tag to match | unmodifiable list of matching nodes | – |
| `SceneNode findById(String id)` | Finds the first top-level node in this layer matching `id`. | `id`: node identifier | matching node, or `null` if not found | – |
| `void clear()` | Removes all nodes from this layer. | – | – | – |
| `int size()` | Returns the number of top-level nodes in this layer. | – | number of top-level nodes in this layer | – |
| `boolean isEmpty()` | Returns whether this layer contains no nodes. | – | `true` if this layer contains no nodes | – |
| `List<SceneNode> getNodes()` | Returns an unmodifiable view of top-level nodes in insertion order. | – | unmodifiable node list | – |
| `List<SceneNode> getSortedNodes()` | Returns an unmodifiable snapshot of top-level nodes stably sorted by `SceneNode#getZOrder()` (and by `ypos` when `isYSortEnabled()` is active) in ascending order. | – | sorted node list | – |
| `boolean isYSortEnabled()` | Returns whether Y-position depth sorting is enabled on this layer. | – | `true` if Y-sort is active | – |
| `SceneLayer setYSortEnabled(boolean ysortEnabled)` | Enables or disables Y-position depth sorting so sprites lower on screen render in front. | `ysortEnabled`: `true` to sort by ascending Y within the same Z-order | `this` for fluent chaining | – |
| `void triggerShake(float amplitudePx, float durationSeconds)` | Starts or replaces a layer-local damped screen shake without mutating node transforms. | `amplitudePx`: maximum shake amplitude in logical pixels<br>`durationSeconds`: total shake duration in seconds | – | – |
| `void updateShake(float dt)` | Advances any active layer-local shake by `dt` seconds and clears it on expiry. | `dt`: elapsed delta seconds (`>= 0`) | – | – |
| `Vec2f getShakeOffset()` | Returns the current render-time shake offset for this layer, or `Vec2f#ZERO` when inactive. | – | render shake offset | – |

## `SceneNode`

```text
class SceneNode
```

Base hierarchical node in the KAGAYAKI 2D scene graph. A `SceneNode` represents either a textured sprite/quad (`textureId != 0`), a solid or rounded-rectangle UI primitive (`textureId == 0`), or a container grouping child nodes with inherited bounds, opacity, and color matrix transforms. Custom drawing can be supplied either by subclassing `onCustomRender(RenderPipeline2D)` or by setting a customRenderer callback.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneNode()` | Creates an empty `SceneNode` with default neutral transform, opaque white color, full `(0, 0, 1, 1)` UV rect, and `visible = true`. | – | – |
| `SceneNode(String id)` | Creates a `SceneNode` initialized with an identifier. | `id`: optional node identifier | – |
| `SceneNode(String id, String tag)` | Creates a `SceneNode` initialized with an identifier and lookup tag. | `id`: optional node identifier<br>`tag`: optional lookup tag | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] parseHexRgba(String hex)` | Parses a CSS-style hex color string into 4 straight RGBA float components in `[0, 1]`. Supported formats (with or without leading `'#'`): `RGB`, `RGBA`, `RRGGBB`, and `RRGGBBAA`. | `hex`: hex color string | 4-element straight RGBA float array `[r, g, b, a]` | `IllegalArgumentException`: if `hex` is null or malformed |
| `String getId()` | Returns optional node identifier, or `null`. | – | optional node identifier, or `null` | – |
| `SceneNode setId(String id)` | Sets the node identifier. | `id`: identifier string (may be `null`) | `this` for fluent chaining | – |
| `String getTag()` | Returns optional lookup tag, or `null`. | – | optional lookup tag, or `null` | – |
| `SceneNode setTag(String tag)` | Sets the node tag used for lookup and bulk removal within a `SceneLayer`. | `tag`: tag string (may be `null`) | `this` for fluent chaining | – |
| `int getZOrder()` | Returns local Z-order within the owning layer or parent. | – | local Z-order within the owning layer or parent | – |
| `SceneNode setZOrder(int zOrder)` | Sets the local Z-order used for stable ascending draw sorting. | `zOrder`: Z-order priority | `this` for fluent chaining | – |
| `boolean isVisible()` | Returns `true` if this node and its subtree should be rendered. | – | `true` if this node and its subtree should be rendered | – |
| `SceneNode setVisible(boolean visible)` | Controls whether this node and its children are rendered. | `visible`: visibility flag | `this` for fluent chaining | – |
| `Transform2D getTransform()` | Returns non-null mutable `Transform2D` for this node. | – | non-null mutable `Transform2D` for this node | – |
| `SceneNode setTransform(Transform2D transform)` | Replaces the `Transform2D` attached to this node. | `transform`: non-null transform state | `this` for fluent chaining | – |
| `float getWidth()` | Returns unscaled source width in logical pixels. | – | unscaled source width in logical pixels | – |
| `SceneNode setWidth(float width)` | Sets the unscaled source width in logical pixels. | `width`: width in logical pixels | `this` for fluent chaining | – |
| `float getHeight()` | Returns unscaled source height in logical pixels. | – | unscaled source height in logical pixels | – |
| `SceneNode setHeight(float height)` | Sets the unscaled source height in logical pixels. | `height`: height in logical pixels | `this` for fluent chaining | – |
| `SceneNode setSize(float width, float height)` | Sets both unscaled source width and height in logical pixels. | `width`: width in logical pixels<br>`height`: height in logical pixels | `this` for fluent chaining | – |
| `float[] getFillColorRgba()` | Returns a defensive copy of the 4-element fill/tint RGBA color array. | – | 4-float RGBA array `[r, g, b, a]` | – |
| `SceneNode setFillColorRgba(float[] rgba)` | Sets the straight RGBA fill/tint color from a 4-float array. | `rgba`: 4-element straight RGBA array `[r, g, b, a]` | `this` for fluent chaining | – |
| `SceneNode setFillColor(float r, float g, float b, float a)` | Sets the straight RGBA fill/tint color from individual channel values in `[0, 1]`. | `r`: red channel<br>`g`: green channel<br>`b`: blue channel<br>`a`: alpha channel | `this` for fluent chaining | – |
| `SceneNode setFillColorPremultiplied(float rPre, float gPre, float bPre, float a)` | Sets an already premultiplied RGBA fill/tint color `(R*A, G*A, B*A, A)`. | `rPre`: premultiplied red<br>`gPre`: premultiplied green<br>`bPre`: premultiplied blue<br>`a`: alpha | `this` for fluent chaining | – |
| `SceneNode setColorHex(String hex)` | Sets the straight RGBA fill/tint color from a hex string (`#RRGGBB`, `#RRGGBBAA`, etc.). | `hex`: hex color string | `this` for fluent chaining | – |
| `boolean isFillColorPremultiplied()` | Returns `true` if `fillColorRgba` is stored in premultiplied alpha form. | – | `true` if `fillColorRgba` is stored in premultiplied alpha form | – |
| `float[] getPremultipliedFillColor(float additionalAlpha)` | Computes the premultiplied RGBA fill/tint color scaled by `additionalAlpha`. | `additionalAlpha`: external opacity multiplier (e.g. from `Transform2D#getAlpha()`) | 4-element premultiplied RGBA array `[rPre, gPre, bPre, aOut]` | – |
| `float getCornerRadius()` | Returns rounded-rectangle corner radius in logical pixels. | – | rounded-rectangle corner radius in logical pixels | – |
| `SceneNode setCornerRadius(float cornerRadius)` | Sets the rounded-rectangle corner radius in logical pixels. | `cornerRadius`: radius in pixels (`>= 0`) | `this` for fluent chaining | – |
| `float getBorderThickness()` | Returns border thickness in logical pixels (`0` disables border). | – | border thickness in logical pixels (`0` disables border) | – |
| `SceneNode setBorderThickness(float borderThickness)` | Sets the rectangle border thickness in logical pixels. | `borderThickness`: border thickness (`>= 0`) | `this` for fluent chaining | – |
| `float[] getBorderColorRgba()` | Returns a defensive copy of the 4-element border RGBA color array. | – | 4-float RGBA array `[r, g, b, a]` | – |
| `SceneNode setBorderColorRgba(float[] rgba)` | Sets the straight RGBA border color from a 4-float array. | `rgba`: 4-element straight RGBA array `[r, g, b, a]` | `this` for fluent chaining | – |
| `SceneNode setBorderColor(float r, float g, float b, float a)` | Sets the straight RGBA border color from individual components in `[0, 1]`. | `r`: red channel<br>`g`: green channel<br>`b`: blue channel<br>`a`: alpha channel | `this` for fluent chaining | – |
| `SceneNode setBorderColorHex(String hex)` | Sets the straight RGBA border color from a hex string (`#RRGGBB`, `#RRGGBBAA`, etc.). | `hex`: hex color string | `this` for fluent chaining | – |
| `float[] getPremultipliedBorderColor(float additionalAlpha)` | Computes the premultiplied RGBA border color scaled by `additionalAlpha`. | `additionalAlpha`: external opacity multiplier | 4-element premultiplied RGBA array | – |
| `SceneNode setShadow(float offsetX, float offsetY, float radius, String colorHex)` | Configures soft drop-shadow rendering parameters for this node using a hex color string. | `offsetX`: horizontal shadow offset in logical pixels<br>`offsetY`: vertical shadow offset in logical pixels<br>`radius`: blur/softness radius in logical pixels (`<= 0` disables shadow)<br>`colorHex`: straight RGBA hex color string (nullable keeps current shadow color) | `this` for fluent chaining | – |
| `SceneNode setShadow(float offsetX, float offsetY, float radius, float[] colorRgba)` | Configures soft drop-shadow rendering parameters for this node using a straight RGBA color array. | `offsetX`: horizontal shadow offset in logical pixels<br>`offsetY`: vertical shadow offset in logical pixels<br>`radius`: blur/softness radius in logical pixels (`<= 0` disables shadow)<br>`colorRgba`: 4-element straight RGBA array (nullable keeps current shadow color) | `this` for fluent chaining | – |
| `SceneNode setShadowOffset(float offsetX, float offsetY)` | Sets the soft-shadow offset in logical pixels. | `offsetX`: horizontal offset in logical pixels<br>`offsetY`: vertical offset in logical pixels | `this` for fluent chaining | – |
| `float getShadowOffsetX()` | Returns horizontal soft-shadow offset in logical pixels. | – | horizontal shadow offset | – |
| `float getShadowOffsetY()` | Returns vertical soft-shadow offset in logical pixels. | – | vertical shadow offset | – |
| `float getShadowRadius()` | Returns soft-shadow softness radius in logical pixels (`0` when disabled). | – | shadow softness radius (`>= 0`) | – |
| `SceneNode setShadowRadius(float shadowRadius)` | Sets soft-shadow softness radius in logical pixels (negative or non-finite values clamp to `0`). | `shadowRadius`: softness radius in logical pixels | `this` for fluent chaining | – |
| `float[] getShadowColorRgba()` | Returns a defensive copy of the straight RGBA soft-shadow color array. | – | 4-element straight RGBA array | – |
| `SceneNode setShadowColorRgba(float[] rgba)` | Sets the straight RGBA soft-shadow color from a 4-float array. | `rgba`: 4-element straight RGBA array `[r, g, b, a]` | `this` for fluent chaining | – |
| `SceneNode setShadowColorHex(String hex)` | Sets the straight RGBA soft-shadow color from a hex color string. | `hex`: hex color string (`#RRGGBB` or `#RRGGBBAA`) | `this` for fluent chaining | – |
| `boolean hasShadow()` | Returns whether this node currently has an active soft shadow configured. | – | `true` if shadow radius &gt; 0 and shadow alpha &gt; 0 | – |
| `float[] getPremultipliedShadowColor(float additionalAlpha)` | Computes the premultiplied RGBA soft-shadow color scaled by `additionalAlpha`. | `additionalAlpha`: external opacity multiplier | 4-element premultiplied RGBA shadow color | – |
| `int getTextureId()` | Returns OpenGL texture ID, or `0` for solid/rounded rectangles. | – | OpenGL texture ID, or `0` for solid/rounded rectangles | – |
| `SceneNode setTextureId(int textureId)` | Sets the OpenGL texture handle (`0` renders a solid/rounded rectangle). | `textureId`: OpenGL texture ID | `this` for fluent chaining | – |
| `Rect2f getUvRect()` | Returns non-null normalized texture UV sub-rectangle `(u, v, uWidth, vHeight)`. | – | non-null normalized texture UV sub-rectangle `(u, v, uWidth, vHeight)` | – |
| `SceneNode setUvRect(Rect2f uvRect)` | Sets the normalized UV sub-rectangle within the bound texture. | `uvRect`: UV sub-rectangle (must not be `null`) | `this` for fluent chaining | – |
| `Object getUserData()` | Returns arbitrary user/controller metadata attached to this node, or `null`. | – | arbitrary user/controller metadata attached to this node, or `null` | – |
| `SceneNode setUserData(Object userData)` | Attaches arbitrary user data to this node. | `userData`: custom payload (may be `null`) | `this` for fluent chaining | – |
| `SceneNode getParent()` | Returns parent node if nested inside another `SceneNode`, otherwise `null`. | – | parent node if nested inside another `SceneNode`, otherwise `null` | – |
| `SceneNode addChild(SceneNode child)` | Adds a child node to this node's child list, detaching it from any previous parent first. | `child`: child node (non-null, must not be `this` or an ancestor) | `this` for fluent chaining | – |
| `boolean removeChild(SceneNode child)` | Removes a direct child node from this node. | `child`: child node to remove | `true` if the child was present and removed | – |
| `void clearChildren()` | Removes all direct child nodes from this node. | – | – | – |
| `List<SceneNode> getChildren()` | Returns an unmodifiable view of this node's direct children in insertion order. | – | unmodifiable child list | – |
| `BiConsumer<SceneNode, RenderPipeline2D> getCustomRenderer()` | Returns optional custom render hook callback, or `null`. | – | optional custom render hook callback, or `null` | – |
| `SceneNode setCustomRenderer(BiConsumer<SceneNode, RenderPipeline2D> customRenderer)` | Registers an optional custom render hook invoked by `RenderPipeline2D` after standard node setup. | `customRenderer`: callback receiving `(thisNode, pipeline)`, or `null` to clear | `this` for fluent chaining | – |
| `SceneNode.BlendMode getBlendMode()` | Returns the per-node OpenGL blend mode (`BlendMode#NORMAL` by default). | – | active `BlendMode` | – |
| `SceneNode setBlendMode(SceneNode.BlendMode blendMode)` | Sets the per-node OpenGL blend mode (`NORMAL`, `ADDITIVE`, `MULTIPLY`, or `SCREEN`). | `blendMode`: blend mode (must not be `null`) | `this` for fluent chaining | – |
| `boolean isSilhouetteEnabled()` | Returns whether solid silhouette mode (`tint_solid`) is enabled. | – | `true` if solid silhouette mode is enabled | – |
| `SceneNode setTintSolid(String hexColor)` | Enables solid-color silhouette rendering using `hexColor` while preserving sprite alpha contours. | `hexColor`: hex color string (e.g. `"#0a0e1a"`) | `this` for fluent chaining | – |
| `SceneNode clearTintSolid()` | Disables solid-color silhouette mode so original sprite texels render normally. | – | `this` for fluent chaining | – |
| `float[] getSilhouetteColorRgba()` | Returns a defensive copy of the silhouette RGBA color. | – | 4-element RGBA array | – |
| `boolean isHovered()` | Returns whether hotspot hover outline highlighting is active on this node. | – | `true` when hovered | – |
| `SceneNode setHovered(boolean hovered)` | Marks whether this hotspot node is currently hovered by the cursor. | `hovered`: `true` to activate hover highlight outline | `this` for fluent chaining | – |
| `float getOutlineThickness()` | Returns configured outline highlight thickness in pixels (`0` = disabled). | – | outline thickness in pixels | – |
| `SceneNode setOutlineHighlight(float thicknessPx, String hexColor)` | Configures hover/selection outline thickness and color for interactive stage hotspots. | `thicknessPx`: outline thickness in logical pixels (`>= 0`)<br>`hexColor`: highlight color hex string | `this` for fluent chaining | – |
| `float[] getOutlineColorRgba()` | Returns a defensive copy of the highlight outline RGBA color. | – | 4-element RGBA color | – |
| `SceneNode setUvScrollSpeed(float speedU, float speedV)` | Configures continuous UV scrolling velocity in UV units per second (seamless tiling backgrounds). | `speedU`: horizontal UV scroll speed<br>`speedV`: vertical UV scroll speed | `this` for fluent chaining | – |
| `void updateUvScroll(double dt)` | Advances continuous UV scroll offsets by `dt` seconds, wrapping cleanly in `[0, 1)`. | `dt`: elapsed frame delta in seconds | – | – |
| `float getUvScrollOffsetU()` | Returns current horizontal UV scroll offset wrapped in `[0, 1)`. | – | horizontal UV scroll offset | – |
| `float getUvScrollOffsetV()` | Returns current vertical UV scroll offset wrapped in `[0, 1)`. | – | vertical UV scroll offset | – |
| `boolean isPixelArtSampling()` | Returns whether crisp pixel-art nearest sampling is requested for this node. | – | `true` if pixel-art nearest filtering is requested | – |
| `SceneNode setPixelArtSampling(boolean pixelArtSampling)` | Enables or disables pixel-art nearest-neighbor sampling on this node. | `pixelArtSampling`: `true` for crisp pixel-art edges | `this` for fluent chaining | – |
| `boolean isGhostEffectEnabled()` | Returns whether additive floating ghost/dream effect metadata is enabled. | – | `true` if ghost effect is enabled | – |
| `SceneNode setGhostEffect(boolean enabled, float amplitudePx)` | Configures the additive dream/ghost floating effect (`BlendMode#ADDITIVE` + vertical sine bobbing). | `enabled`: whether ghost effect is active<br>`amplitudePx`: vertical sine-wave bobbing amplitude in pixels | `this` for fluent chaining | – |
| `float computeGhostBobOffsetY(double timeSeconds)` | Evaluates deterministic vertical bobbing offset in pixels at `timeSeconds` when ghost effect is active. | `timeSeconds`: elapsed time in seconds | vertical pixel offset | – |

## `SceneNode.BlendMode`

```text
static final enum SceneNode.BlendMode
```

Per-node OpenGL blend mode controlling how fragment colors combine with the destination framebuffer.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Standard premultiplied alpha blending (`GL_ONE, GL_ONE_MINUS_SRC_ALPHA`). |
| `ADDITIVE` | Bright additive glow (`GL_ONE, GL_ONE`). |
| `MULTIPLY` | Darkening multiplicative shading (`GL_DST_COLOR, GL_ONE_MINUS_SRC_ALPHA`). |
| `SCREEN` | Soft photographic screen lightening (`GL_ONE, GL_ONE_MINUS_SRC_COLOR`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SceneNode.BlendMode[] values()` | – | – | – | – |
| `static SceneNode.BlendMode valueOf(String name)` | – | `name` | – | – |

## `ScreenshotCaptureService`

```text
final class ScreenshotCaptureService
```

Pure LWJGL/STB screenshot capture and directory listing service. Writes tightly packed straight RGBA8 pixel buffers directly to PNG files via `TextureManager#writePng(Path, int, int, byte[])` without any `java.awt.*` or `javax.imageio.*` dependencies.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenshotCaptureService()` | Creates a `ScreenshotCaptureService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String sanitizeFileName(String raw)` | Sanitizes a raw file base name so it contains only safe filename characters and no directory traversal sequences or path separators. | `raw`: input file name or stem (must not be `null`) | non-empty sanitized filename stem | `NullPointerException`: if `raw` is `null` |
| `Path captureRgba(Path outputDir, String baseName, int width, int height, byte[] rgbaBytes)` | Writes an RGBA8 pixel buffer to a uniquely named PNG file inside `outputDir`. Creates `outputDir` if it does not yet exist, sanitizes `baseName`, validates that `rgbaBytes.length == width * height * 4`, and encodes the image through `TextureManager#writePng(Path, int, int, byte[])`. | `outputDir`: target directory for the PNG screenshot (must not be `null`)<br>`baseName`: desired base file name before sanitization (must not be `null`)<br>`width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`rgbaBytes`: tightly packed top-to-bottom straight RGBA8 bytes (must not be `null`) | normalized path to the newly written PNG file | `IOException`: if creating `outputDir` or writing the PNG file fails<br>`NullPointerException`: if `outputDir`, `baseName`, or `rgbaBytes` is `null`<br>`IllegalArgumentException`: if dimensions are non-positive or `rgbaBytes.length != width * height * 4` |
| `Path captureRgbaWithGuides(Path outputDir, String baseName, int width, int height, byte[] rgbaBytes, boolean includeGuides, CompositionGuides.Options guides)` | Speichert ein RGBA-Bild und blendet Kompositionsraster nur bei aktivem Include-Guides-Schalter ein (`#1397`). Ohne Schalter entspricht der Export exakt `captureRgba`. | `outputDir`: Zielverzeichnis<br>`baseName`: gewünschter Dateiname ohne Erweiterung<br>`width`: Bildbreite in Pixeln<br>`height`: Bildhöhe in Pixeln<br>`rgbaBytes`: top-down RGBA8-Bytes<br>`includeGuides`: `true` nur, wenn der Benutzer `Include Guides` ausdrücklich aktiviert hat<br>`guides`: Raster, die bei aktivem Schalter eingeblendet werden | Pfad der geschriebenen PNG-Datei | `IOException`: bei Schreibfehlern |
| `List<Path> listScreenshots(Path outputDir)` | Lists all regular `.png` files directly inside `outputDir` sorted lexicographically by file name. Returns an empty unmodifiable list if `outputDir` does not exist. | `outputDir`: directory to inspect (must not be `null`) | unmodifiable sorted list of PNG `Path` entries | `IOException`: if `outputDir` exists and is not a directory, or listing fails<br>`NullPointerException`: if `outputDir` is `null` |
| `static byte[] flipVerticalRgba(byte[] rgba, int width, int height)` | Vertically flips tightly packed RGBA8 pixels in-place/copy so bottom-left OpenGL origin buffers convert cleanly into top-to-bottom image scanline order. | `rgba`: source RGBA8 buffer (`width * height * 4` bytes)<br>`width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`) | vertically flipped top-to-bottom RGBA8 buffer | – |
| `static byte[] resizeBilinearRgba(byte[] srcRgba, int srcW, int srcH, int dstW, int dstH)` | Bilinearly downscales (or resizes) a top-to-bottom RGBA8 buffer to target dimensions, e.g. `320x180` save-slot thumbnails. | `srcRgba`: source top-to-bottom RGBA8 buffer<br>`srcW`: source width (`> 0`)<br>`srcH`: source height (`> 0`)<br>`dstW`: target width (`> 0`)<br>`dstH`: target height (`> 0`) | resized RGBA8 buffer | – |
| `Path captureFramebufferPng(Framebuffer fbo, Path outputDir, String baseName)` | Reads pixels from an offscreen OpenGL `Framebuffer` and writes a PNG screenshot without `java.awt`. | `fbo`: initialized framebuffer (must not be `null`)<br>`outputDir`: target output directory<br>`baseName`: desired screenshot base name | path to the written PNG file | `IOException`: if writing fails |
| `Path captureActiveBackbufferPng(Path outputDir, String baseName, int width, int height)` | Reads pixels from the currently bound OpenGL backbuffer using `glReadPixels`, flips vertically into top-to-bottom scanline order, and saves as PNG via `TextureManager#writePng`. | `outputDir`: target directory<br>`baseName`: desired base filename<br>`width`: framebuffer width in pixels (`> 0`)<br>`height`: framebuffer height in pixels (`> 0`) | path to the written PNG file | `IOException`: if writing fails |

## `ScreenSpaceGiPass`

```text
final class ScreenSpaceGiPass implements AutoCloseable
```

Stochastisches Screen-Space-GI mit zeitlichem und räumlichem Entrauschen (`#1715`). In Viertelauflösung wird je Pixel und Frame ein kosinusgewichteter Strahl (bis 3 m) gegen den G-Buffer marschiert; der Treffer liefert dessen beleuchtete Farbe. Die Schätzung wird mit dem reprojizierten Verlauf gemittelt (Verwerfen bei Tiefensprung) und in voller Auflösung kantenerhaltend hochgerechnet. Ergebnis: indirektes Licht `E/π` (vor Multiplikation mit der Albedo). Verlangt einen aktuellen GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenSpaceGiPass(int width, int height)` | Erzeugt den Pass. | `width`: volle Breite<br>`height`: volle Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int position, int normal, int color, Matrix4f projection, Matrix4f reproject, int targetFbo)` | Rechnet einen Frame. | `position`: View-Positionen (`z < 0`; `z >= 0`: Hintergrund)<br>`normal`: View-Normalen<br>`color`: beleuchtete Farbe<br>`projection`: Projektion<br>`reproject`: Vorframe-Projektion × Vorframe-View × inverse aktuelle View<br>`targetFbo`: Ziel in voller Auflösung | – | – |
| `void close()` | – | – | – | – |

## `ScreenSpaceReflections`

```text
final class ScreenSpaceReflections
```

Screen-Space-Reflections mit Hi-Z-Raymarching und Temporal-Filter (`#1638`). Der Reflexionsstrahl wird im Bildschirmraum parametrisiert: Position `(x, y)` in Pixeln und `k = 1/z` (linearer Betrachtertiefe `z`) sind entlang des Strahls linear in `s`; damit ist die Tiefeninterpolation perspektivisch korrekt. Der Marsch läuft durch die Hi-Z-Pyramide der nächsten Tiefe je Zelle (Mip-Kette aus linearer Tiefe, gebaut mit `HiZPyramid.Convention#REVERSED_Z`, d. h. die Reduktion nimmt das Minimum): Liegt der Strahl innerhalb einer Zelle vollständig vor der nächsten Fläche, wird die Zelle übersprungen und die Mip-Ebene erhöht; sonst steigt der Marsch eine Ebene ab, bis auf Texelebene entweder die Fläche geschnitten (Treffer exakt am Schnittpunkt von Strahl- und Flächentiefe) oder hinter dünner Geometrie weitergelaufen wird (Dicke `thickness`). Weil jeder Schritt exakt zur Zellgrenze führt und der Schnitt analytisch bestimmt wird, entstehen keine Treppenstufen wie bei festen Schrittweiten. Verdeckte Strahlen, Strahlen, die den Bildrand verlassen, und Treffer nahe am Rand werden über `confidence` weich ausgeblendet; `blend` mischt dann auf die lokale IBL-Probe um (`BoxProjectedProbes`). `temporal` glättet das Ergebnis über die Zeit (TAA-Resolve mit Nachbarschafts-Clipping). `trace` ist die CPU-Referenz; `TRACE_GLSL` enthält denselben Algorithmus als GLSL 3.30 und `GlPass` rendert ihn auf der GPU.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_STEPS` | `int` | `192` | Standard-Schrittgrenze des Marsches. |
| `DEFAULT_THICKNESS` | `double` | `0.3` | Standarddicke dünner Geometrie in Weltmetern (Tiefendifferenz, hinter der ein Strahl hindurchläuft). |
| `EDGE_FADE` | `double` | `0.1` | Breite des weichen Bildrand-Ausblendens als Anteil der Bildkante. |
| `START_OFFSET_PX` | `double` | `1.5` | Mindestabstand des Marschstarts von der reflektierenden Fläche in Pixeln. |
| `TRACE_GLSL` | `String` | `"uniform sampler2D uHiZ; uniform vec2 uSize; uniform int uLevels; uniform float uThickness; uniform int uMaxSteps; uniform float uMaxDistance; uniform float uNear; uniform vec2 uTanHalf; vec3 ssrProject(vec3 v) { float z = -v.z; return vec3((0.5 + 0.5 * v.x / (z * uTanHalf.x)) * uSize.x, (0.5 - 0.5 * v.y / (z * uTanHalf.y)) * uSize.y, 1.0 / z); } bool ssrSetup(vec3 o, vec3 dir, out vec2 p0, out float k0, out vec2 p1, out float k1) { if (o.z >= -uNear) { return false; } float tEnd = uMaxDistance; if (dir.z > 0.0) { float tn = (-uNear - o.z) / dir.z; if (tn <= 0.0) { return false; } tEnd = min(tEnd, tn); } vec3 a = ssrProject(o); vec3 b = ssrProject(o + dir * tEnd); p0 = a.xy; k0 = a.z; vec2 d = b.xy - a.xy; float sMax = 1.0; if (d.x > 0.0) { sMax = min(sMax, (uSize.x - a.x) / d.x); } else if (d.x < 0.0) { sMax = min(sMax, -a.x / d.x); } if (d.y > 0.0) { sMax = min(sMax, (uSize.y - a.y) / d.y); } else if (d.y < 0.0) { sMax = min(sMax, -a.y / d.y); } sMax = max(sMax, 0.0); p1 = a.xy + d * sMax; k1 = a.z + (b.z - a.z) * sMax; return true; } bool ssrTrace(vec2 p0, float k0, vec2 p1, float k1, out vec2 hitPx, out float hitDepth, out int steps) { vec2 d = p1 - p0; float dk = k1 - k0; float len = length(d); steps = 0; if (len < 1e-6) { return false; } float invLen = 1.0 / len; float eps = 0.01 * invLen; float s = min(1.0, 1.5 * invLen); int level = 0; int maxLevel = uLevels - 1; for (int i = 0; i < uMaxSteps; i++) { steps = i; if (s >= 1.0) { return false; } vec2 p = p0 + d * s; int c = 1 << level; ivec2 dims = max(ivec2(uSize) >> level, ivec2(1)); ivec2 cell = min(ivec2(floor(p / float(c))), dims - 1); vec2 lo = vec2(cell * c); vec2 hi = vec2((cell + 1) * c); if (cell.x == dims.x - 1) { hi.x = uSize.x; } if (cell.y == dims.y - 1) { hi.y = uSize.y; } float tx = d.x > 0.0 ? (hi.x - p0.x) / d.x : (d.x < 0.0 ? (lo.x - p0.x) / d.x : 1e30); float ty = d.y > 0.0 ? (hi.y - p0.y) / d.y : (d.y < 0.0 ? (lo.y - p0.y) / d.y : 1e30); float sExit = max(min(min(tx, ty), 1.0), s); float zIn = 1.0 / (k0 + s * dk); float zOut = 1.0 / (k0 + sExit * dk); float zNear = texelFetch(uHiZ, cell, level).r; if (max(zIn, zOut) <= zNear) { s = sExit + eps; level = min(level + 1, maxLevel); continue; } if (level > 0) { level--; continue; } if (zIn >= zNear) { if (zIn - zNear <= uThickness) { hitPx = p; hitDepth = zIn; return true; } s = sExit + eps; continue; } float sc = clamp((1.0 / zNear - k0) / dk, s, sExit); hitPx = p0 + d * sc; hitDepth = zNear; return true; } return false; } "` | GLSL-Funktionen `ssrSetup` und `ssrTrace` (Gegenstück zu `setup` und `trace`). |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uHiZ; uniform vec2 uSize; uniform int uLevels; uniform float uThickness; uniform int uMaxSteps; uniform float uMaxDistance; uniform float uNear; uniform vec2 uTanHalf; vec3 ssrProject(vec3 v) { float z = -v.z; return vec3((0.5 + 0.5 * v.x / (z * uTanHalf.x)) * uSize.x, (0.5 - 0.5 * v.y / (z * uTanHalf.y)) * uSize.y, 1.0 / z); } bool ssrSetup(vec3 o, vec3 dir, out vec2 p0, out float k0, out vec2 p1, out float k1) { if (o.z >= -uNear) { return false; } float tEnd = uMaxDistance; if (dir.z > 0.0) { float tn = (-uNear - o.z) / dir.z; if (tn <= 0.0) { return false; } tEnd = min(tEnd, tn); } vec3 a = ssrProject(o); vec3 b = ssrProject(o + dir * tEnd); p0 = a.xy; k0 = a.z; vec2 d = b.xy - a.xy; float sMax = 1.0; if (d.x > 0.0) { sMax = min(sMax, (uSize.x - a.x) / d.x); } else if (d.x < 0.0) { sMax = min(sMax, -a.x / d.x); } if (d.y > 0.0) { sMax = min(sMax, (uSize.y - a.y) / d.y); } else if (d.y < 0.0) { sMax = min(sMax, -a.y / d.y); } sMax = max(sMax, 0.0); p1 = a.xy + d * sMax; k1 = a.z + (b.z - a.z) * sMax; return true; } bool ssrTrace(vec2 p0, float k0, vec2 p1, float k1, out vec2 hitPx, out float hitDepth, out int steps) { vec2 d = p1 - p0; float dk = k1 - k0; float len = length(d); steps = 0; if (len < 1e-6) { return false; } float invLen = 1.0 / len; float eps = 0.01 * invLen; float s = min(1.0, 1.5 * invLen); int level = 0; int maxLevel = uLevels - 1; for (int i = 0; i < uMaxSteps; i++) { steps = i; if (s >= 1.0) { return false; } vec2 p = p0 + d * s; int c = 1 << level; ivec2 dims = max(ivec2(uSize) >> level, ivec2(1)); ivec2 cell = min(ivec2(floor(p / float(c))), dims - 1); vec2 lo = vec2(cell * c); vec2 hi = vec2((cell + 1) * c); if (cell.x == dims.x - 1) { hi.x = uSize.x; } if (cell.y == dims.y - 1) { hi.y = uSize.y; } float tx = d.x > 0.0 ? (hi.x - p0.x) / d.x : (d.x < 0.0 ? (lo.x - p0.x) / d.x : 1e30); float ty = d.y > 0.0 ? (hi.y - p0.y) / d.y : (d.y < 0.0 ? (lo.y - p0.y) / d.y : 1e30); float sExit = max(min(min(tx, ty), 1.0), s); float zIn = 1.0 / (k0 + s * dk); float zOut = 1.0 / (k0 + sExit * dk); float zNear = texelFetch(uHiZ, cell, level).r; if (max(zIn, zOut) <= zNear) { s = sExit + eps; level = min(level + 1, maxLevel); continue; } if (level > 0) { level--; continue; } if (zIn >= zNear) { if (zIn - zNear <= uThickness) { hitPx = p; hitDepth = zIn; return true; } s = sExit + eps; continue; } float sc = clamp((1.0 / zNear - k0) / dk, s, sExit); hitPx = p0 + d * sc; hitDepth = zNear; return true; } return false; } uniform vec3 uNormal; uniform float uFar; out vec4 fragColor; void main() { ivec2 px = ivec2(gl_FragCoord.xy); float z = texelFetch(uHiZ, px, 0).r; if (z >= uFar) { fragColor = vec4(0.0); return; } vec2 pc = gl_FragCoord.xy; vec3 pos = vec3((pc.x / uSize.x - 0.5) * 2.0 * z * uTanHalf.x, (0.5 - pc.y / uSize.y) * 2.0 * z * uTanHalf.y, -z); vec3 r = reflect(normalize(pos), normalize(uNormal)); vec2 p0; vec2 p1; float k0; float k1; vec2 hitPx = vec2(0.0); float hitDepth = 0.0; int steps; if (ssrSetup(pos, r, p0, k0, p1, k1) && ssrTrace(p0, k0, p1, k1, hitPx, hitDepth, steps)) { fragColor = vec4(hitPx, hitDepth, 1.0); } else { fragColor = vec4(0.0); } } "` | Fragment-Shader des Test-/Referenzpasses: je Pixel Hit-Koordinate, Tiefe und Trefferflag. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScreenSpaceReflections.Ray setup(ScreenSpaceReflections.Camera cam, Vec3 origin, Vec3 direction, double maxDistance)` | Erzeugt aus einem Betrachterraum-Strahl den auf den Bildschirm geklemmten Bildschirmraum-Strahl. | `cam`: Kamera<br>`origin`: Startpunkt (Betrachterraum, vor der Near-Ebene)<br>`direction`: normierte Richtung<br>`maxDistance`: größte Weglänge | Strahl oder `null`, wenn Start hinter der Near-Ebene liegt oder der Strahl sofort endet | – |
| `static ScreenSpaceReflections.Hit trace(HiZPyramid nearest, ScreenSpaceReflections.Ray ray, double thickness, int maxSteps)` | Marschiert den Strahl durch die Hi-Z-Pyramide der nächsten Tiefe. | `nearest`: Pyramide aus linearer Tiefe, gebaut mit `HiZPyramid.Convention#REVERSED_Z` (Minimum je Zelle)<br>`ray`: Bildschirmraum-Strahl aus `setup`<br>`thickness`: Dicke dünner Geometrie (Tiefendifferenz)<br>`maxSteps`: Schrittgrenze | Treffer oder Fehlschuss | – |
| `static double confidence(ScreenSpaceReflections.Camera cam, ScreenSpaceReflections.Hit hit)` | Vertrauen in einen Treffer: `0` ohne Treffer, sonst weiches Ausblenden zum Bildrand hin (`smoothstep` über `EDGE_FADE`) und gegen Ende der Strahllänge (letzte 30 %). | `cam`: Kamera<br>`hit`: Treffer | Vertrauen `0..1` | – |
| `static double[] blend(double[] ssr, double confidence, double[] probe)` | Mischt die SSR-Farbe mit der Probe-Farbe: `ssr·c + probe·(1−c)`. | `ssr`: SSR-Farbe (RGB)<br>`confidence`: Vertrauen `0..1`<br>`probe`: Farbe der lokalen IBL-Probe (RGB, siehe `BoxProjectedProbes#reflection`) | gemischte Farbe | – |
| `static double[] sampleBilinear(float[] rgb, int width, int height, double x, double y)` | Tastet ein RGB-Bild bilinear an einer kontinuierlichen Pixelposition ab (Pixelmitte bei `+0,5`). | `rgb`: Bild, Zeile 0 zuerst, 3 Floats je Pixel<br>`width`: Breite<br>`height`: Höhe<br>`x`: X in Pixeln<br>`y`: Y in Pixeln | RGB | – |
| `static float[] temporal(float[] current, float[] history, float[] velocity, int width, int height)` | Temporal-Filter: TAA-Resolve des SSR-Bildes gegen die Historie (Nachbarschafts-Clipping verwirft veraltete Historie, Bewegungsvektoren in Pixeln). | `current`: aktuelles SSR-Bild (RGB)<br>`history`: gefilterte Historie oder `null` im ersten Bild<br>`velocity`: Bewegungsvektoren in Pixeln (2 Floats je Pixel)<br>`width`: Breite<br>`height`: Höhe | gefiltertes Bild | – |

## `ScreenSpaceReflections.Camera`

```text
static final record ScreenSpaceReflections.Camera
```

Perspektivische Kamera (Blick entlang `−z` des Betrachterraums).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `tanHalfY` | `double` | Tangens des halben vertikalen Sichtfelds |
| `near` | `double` | Near-Ebene (positiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Camera(int width, int height, double tanHalfY, double near)` | Prüft die Parameter. | `width`<br>`height`<br>`tanHalfY`<br>`near` | `IllegalArgumentException`: bei nicht positiven Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double tanHalfX()` | Liefert den Tangens des halben horizontalen Sichtfelds. | – | `tanHalfY · width / height` | – |
| `double[] project(Vec3 v)` | Projiziert einen Betrachterraum-Punkt auf den Bildschirm (Zeile 0 oben, Pixelmitte bei `+0,5`). | `v`: Punkt im Betrachterraum (`z < 0`) | `{x, y, k}` mit `k = 1/z_linear` | – |
| `Vec3 unproject(double x, double y, double depth)` | Rekonstruiert den Betrachterraum-Punkt eines Pixels bei gegebener linearer Tiefe. | `x`: Pixel-X (Mitte `+0,5`)<br>`y`: Pixel-Y<br>`depth`: lineare Tiefe `z > 0` | Punkt im Betrachterraum | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `double tanHalfY()` | – | – | – | – |
| `double near()` | – | – | – | – |

## `ScreenSpaceReflections.GlPass`

```text
static final class ScreenSpaceReflections.GlPass implements AutoCloseable
```

GPU-Pass: je Pixel Reflexionsstrahl an einer Ebene mit fester Normale, Ausgabe `(x, y, tiefe, treffer)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int hizTexture, int levels, ScreenSpaceReflections.Camera cam, float[] normal, float thickness, int maxSteps, float maxDist, float far)` | Rendert die Treffer in das aktuell gebundene FBO (RGBA32F, Größe der Kamera). | `hizTexture`: Textur der Nächste-Tiefe-Pyramide (`HiZPyramid.GlBuilder#texture()`)<br>`levels`: Anzahl der Mips<br>`cam`: Kamera<br>`normal`: Normale der reflektierenden Fläche im Betrachterraum<br>`thickness`: Dicke dünner Geometrie<br>`maxSteps`: Schrittgrenze<br>`maxDist`: größte Strahllänge<br>`far`: Tiefen ab diesem Wert gelten als Himmel (keine Reflexion) | – | – |
| `void close()` | – | – | – | – |

## `ScreenSpaceReflections.Hit`

```text
static final record ScreenSpaceReflections.Hit
```

Trefferergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hit` | `boolean` | `true` bei Treffer |
| `x` | `double` | Trefferposition X in Pixeln (kontinuierlich) |
| `y` | `double` | Trefferposition Y in Pixeln |
| `depth` | `double` | lineare Tiefe am Treffer |
| `s` | `double` | Strahlparameter `0..1` des Treffers |
| `steps` | `int` | verbrauchte Schleifendurchläufe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(boolean hit, double x, double y, double depth, double s, int steps)` | – | `hit`<br>`x`<br>`y`<br>`depth`<br>`s`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean hit()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double depth()` | – | – | – | – |
| `double s()` | – | – | – | – |
| `int steps()` | – | – | – | – |

## `ScreenSpaceReflections.Ray`

```text
static final record ScreenSpaceReflections.Ray
```

Bildschirmraum-Strahl: Start und (am Bildrand geklemmtes) Ende in Pixeln und `1/z`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x0` | `double` | Start-X |
| `y0` | `double` | Start-Y |
| `k0` | `double` | Start-`1/z` |
| `x1` | `double` | End-X |
| `y1` | `double` | End-Y |
| `k1` | `double` | End-`1/z` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ray(double x0, double y0, double k0, double x1, double y1, double k1)` | – | `x0`<br>`y0`<br>`k0`<br>`x1`<br>`y1`<br>`k1` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x0()` | – | – | – | – |
| `double y0()` | – | – | – | – |
| `double k0()` | – | – | – | – |
| `double x1()` | – | – | – | – |
| `double y1()` | – | – | – | – |
| `double k1()` | – | – | – | – |

## `SdfShapeMorph`

```text
final class SdfShapeMorph
```

Morphing zweier Distanzfelder (`#1466`); negative Werte liegen innen. Beide Felder werden auf den linear wandernden Schwerpunkt ausgerichtet und gemischt. Zerfiele die Form dabei in mehr Teile als die Quellen, wird das Feld so weit aufgeweitet, bis sie wieder zusammenhängt; Löcher, die in keiner Quelle vorkommen, werden gefüllt. Das Ergebnis lässt sich mit `SdfStylePass` zeichnen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] morph(float[] a, float[] b, int width, int height, double t)` | Zwischenfeld. | `a`: Startfeld, zeilenweise<br>`b`: Zielfeld gleicher Größe<br>`width`: Breite<br>`height`: Höhe<br>`t`: Anteil in `[0, 1]` | Distanzfeld; bei `t = 0` und `t = 1` die Quelle selbst | – |
| `static int components(float[] field, int width, int height)` | Anzahl zusammenhängender Innenflächen (8er-Nachbarschaft). | `field`: Distanzfeld<br>`width`: Breite<br>`height`: Höhe | Anzahl | – |
| `static int holes(float[] field, int width, int height)` | Anzahl Löcher: Außenflächen (4er-Nachbarschaft), die den Feldrand nicht erreichen. | `field`: Distanzfeld<br>`width`: Breite<br>`height`: Höhe | Anzahl | – |

## `SdfStylePass`

```text
final class SdfStylePass
```

Konturen, Neon-Glow und Bevel aus Distanzfeldern (`#1465`). Alle Breiten sind Bildschirmpixel: der Abstand wird über den SDF-Gradienten und `dFdx`/`dFdy` umgerechnet und bleibt bei jeder (auch nicht-uniformen) Skalierung konstant. Form ist ein abgerundetes Rechteck oder, mit `uUseField = 1`, ein beliebiges Distanzfeld in lokalen Einheiten. Ausgabe vormultipliziert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BANDS` | `int` | `4` | Maximale Anzahl Konturbänder. |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core in vec2 vLocal; uniform int uUseField; uniform sampler2D uField; uniform vec2 uFieldSize; uniform vec2 uHalfSize; uniform float uCorner; uniform vec4 uFill; uniform int uBandCount; uniform float uBandWidth[4]; uniform vec4 uBandColor[4]; uniform float uGlowRadius; uniform vec4 uGlowColor; uniform float uBevelWidth; uniform vec2 uLightDir; out vec4 fragColor; float fieldAt(vec2 p) { return textureLod(uField, p / uFieldSize + 0.5, 0.0).r; } float boxSdf(vec2 p) { vec2 q = abs(p) - uHalfSize + uCorner; return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - uCorner; } vec2 boxGradient(vec2 p) { vec2 q = abs(p) - uHalfSize + uCorner; vec2 s = vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0); if (q.x > 0.0 && q.y > 0.0) { return s * normalize(q); } return q.x > q.y ? vec2(s.x, 0.0) : vec2(0.0, s.y); } void main() { float d; vec2 n; if (uUseField == 1) { vec2 e = uFieldSize / vec2(textureSize(uField, 0)); d = fieldAt(vLocal); n = vec2(fieldAt(vLocal + vec2(e.x, 0.0)) - fieldAt(vLocal - vec2(e.x, 0.0)), fieldAt(vLocal + vec2(0.0, e.y)) - fieldAt(vLocal - vec2(0.0, e.y))); n = length(n) > 1e-6 ? normalize(n) : vec2(1.0, 0.0); } else { d = boxSdf(vLocal); n = boxGradient(vLocal); } vec2 screen = vec2(dot(n, dFdx(vLocal)), dot(n, dFdy(vLocal))); float unit = max(length(screen), 1e-6); float px = d / unit; vec4 color = uFill * clamp(0.5 - px, 0.0, 1.0); if (uBevelWidth > 0.0 && px < 0.0 && px > -uBevelWidth) { float light = dot(screen / unit, uLightDir) * (1.0 + px / uBevelWidth); color.rgb = clamp(color.rgb + light * color.a, 0.0, color.a); } float start = 0.0; for (int i = 0; i < uBandCount; i++) { float end = start + uBandWidth[i]; float cover = clamp(px - start + 0.5, 0.0, 1.0) - clamp(px - end + 0.5, 0.0, 1.0); color += vec4(uBandColor[i].rgb, 1.0) * uBandColor[i].a * cover; start = end; } if (uGlowRadius > 0.0) { float glow = exp(-max(px - start, 0.0) / uGlowRadius) * clamp(px - start + 0.5, 0.0, 1.0); color += vec4(uGlowColor.rgb, 1.0) * uGlowColor.a * glow; } fragColor = color; } "` | Fragment-Shader; `vLocal` sind lokale Koordinaten um die Formmitte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double bandCoverage(double distancePx, double startPx, double widthPx)` | CPU-Referenz der Band-Deckung. | `distancePx`: Bildschirmabstand zur Kontur (außen positiv)<br>`startPx`: Bandbeginn<br>`widthPx`: Bandbreite | Deckung in `[0, 1]` | – |

## `SdfUiCompiler`

```text
final class SdfUiCompiler
```

Wandelt eine pixelige Form in ein auflösungsunabhängiges SDF-Template um (`#1590`). Die Form wird binär über den Alpha-Schwellwert ausgewertet. Danach berechnet eine Zwei-Pass-Chamfer-Distanz die Abstände nach innen und außen, und das Ergebnis wird als 8-Bit-Signed-Distance abgelegt. Der Wert `128` liegt genau auf der Kante, Werte darüber sind innen. Das Template ist auf dem Pixelraster des Eingabebildes abgetastet, geteilt durch `downscale`. Die Darstellung mit scharfer Kante bei 4K braucht einen SDF-Shader, der hier nicht gebaut ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SdfUiCompiler.Template compile(int[] argb, int width, int height, int downscale, double spread)` | Kompiliert eine Form in ein SDF-Template. | `argb`: Eingabe als `ARGB`, zeilenweise<br>`width`: Breite der Eingabe in Pixeln, positiv<br>`height`: Höhe der Eingabe in Pixeln, positiv<br>`downscale`: Teilungsfaktor, mindestens 1<br>`spread`: Distanz in Eingabe-Pixeln, die auf den Wertebereich `0..255` abgebildet wird, positiv | Template | – |

## `SdfUiCompiler.Template`

```text
static final record SdfUiCompiler.Template
```

SDF-Template.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Template-Pixeln |
| `height` | `int` | Höhe in Template-Pixeln |
| `distance` | `byte[]` | 8-Bit-Abstand je Pixel, `128` ist die Kante, Länge `width * height` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Template(int width, int height, byte[] distance)` | – | `width`<br>`height`<br>`distance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long bytes()` | Speicherbedarf des Templates in Bytes. | – | Länge des Distanzfeldes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `byte[] distance()` | – | – | – | – |

## `SecondaryRenderQueue`

```text
final class SecondaryRenderQueue
```

Paralleles Aufnehmen von Render-Befehlen in Buckets (#1559) mit deterministischem Merge. Jeder Bucket wird von genau einem Worker-Thread befüllt und liefert seine eigene Befehlsliste. Der Merge hängt die Listen strikt in Bucket-Reihenfolge aneinander, unabhängig davon, welcher Thread zuerst fertig wird. Dadurch ist die Befehlsreihenfolge bit-identisch zur Einzel-Thread-Aufnahme. Die Aufnahme ist ein reiner CPU-Schritt; der GPU-Submit erfolgt danach durch den Aufrufer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BUCKET_TIMEOUT_SECONDS` | `long` | `30` | Obergrenze für das Warten auf einen einzelnen Bucket, damit kein Aufruf unbegrenzt blockiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> List<T> record(int bucketCount, int threads, IntFunction<List<T>> recorder)` | Nimmt `bucketCount` Buckets auf, verteilt auf `threads` Worker-Threads. | `bucketCount`: Anzahl der Buckets; Bucket `i` wird von `recorder.apply(i)` befüllt<br>`threads`: Anzahl der Worker-Threads (mindestens 1)<br>`recorder`: liefert die Befehle eines Buckets; darf nur auf eigenen Daten arbeiten | alle Befehle in fester Bucket-Reihenfolge | `IllegalArgumentException`: wenn `bucketCount` negativ oder `threads` kleiner 1 ist<br>`IllegalStateException`: wenn ein Bucket fehlschlägt oder das Zeitlimit überschritten wird |

## `SelectiveEmissionPass`

```text
final class SelectiveEmissionPass
```

Emissive-Mask-Bloom-Routing (`#1455`): Nur der Emissionskanal des MRT-Ziels speist den HDR-Bloom. Die Farbe (helle UI, weißer Text) wird nie gefiltert und kann deshalb keinen Halo erzeugen. Bilder sind linear, `3 · width · height` Floats. Der Bloom ist ein separabler Gauß-Filter mit `sigma = radius / 2`, Ränder werden geklemmt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BLUR_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform ivec2 uStep; uniform int uRadius; out vec4 fragColor; void main() { ivec2 size = textureSize(uSource, 0); float sigma = float(uRadius) * 0.5; vec3 sum = vec3(0.0); float total = 0.0; for (int i = -uRadius; i <= uRadius; i++) { ivec2 q = clamp(ivec2(gl_FragCoord.xy) + uStep * i, ivec2(0), size - 1); float w = exp(-float(i * i) / (2.0 * sigma * sigma)); sum += texelFetch(uSource, q, 0).rgb * w; total += w; } fragColor = vec4(sum / total, 1.0); } "` | Separabler Gauß-Durchgang über den Emissionspuffer; `uStep` ist `(1,0)` oder `(0,1)`. |
| `COMPOSITE_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uColor; uniform sampler2D uBloom; uniform float uStrength; out vec4 fragColor; void main() { ivec2 px = ivec2(gl_FragCoord.xy); fragColor = vec4(texelFetch(uColor, px, 0).rgb + uStrength * texelFetch(uBloom, px, 0).rgb, 1.0); } "` | Addiert den gefilterten Emissions-Bloom auf die Farbe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] composite(float[] color, float[] emission, int width, int height, int radius, float strength)` | Berechnet Farbe plus Bloom des Emissionskanals. | `color`: Farb-Attachment<br>`emission`: Emissions-Attachment<br>`width`: Breite<br>`height`: Höhe<br>`radius`: Filterradius in Pixeln (`>= 1`)<br>`strength`: Bloom-Stärke | Ergebnisbild | `IllegalArgumentException`: bei unpassenden Größen oder `radius < 1` |

## `SelectiveFxMask`

```text
final class SelectiveFxMask
```

Beschränkt Post-Effekte über einen ID-Puffer auf bestimmte Render-Layer oder Charakter-IDs (`#1553`). Je Pixel steht im ID-Puffer die Kennung der zuoberst sichtbaren Figur (`idFor`). Der Effekt wirkt nur auf ausgewählte Pixel, und versetzte Abtastungen zählen nur, wenn sie in derselben Figur liegen; so bleiben alle übrigen Pixel bitgleich und keine Nachbarfarbe wandert in die Figur. Der Aufrufer füllt den Puffer beim Zeichnen (`stamp`); eine Anbindung an `RenderPipeline2D` gibt es noch nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform sampler2D uIds; uniform int uSelected[32]; uniform int uCount; uniform int uEffect; uniform int uAmount; out vec4 fragColor; int idAt(ivec2 p) { return int(texelFetch(uIds, p, 0).r * 255.0 + 0.5); } vec3 same(ivec2 p, ivec2 q, int id) { ivec2 size = textureSize(uSource, 0); bool inside = all(greaterThanEqual(q, ivec2(0))) && all(lessThan(q, size)); return texelFetch(uSource, inside && idAt(q) == id ? q : p, 0).rgb; } void main() { ivec2 p = ivec2(gl_FragCoord.xy); vec4 src = texelFetch(uSource, p, 0); int id = idAt(p); bool selected = false; for (int i = 0; i < uCount; ++i) { selected = selected \|\| uSelected[i] == id; } if (!selected) { fragColor = src; return; } vec3 c = src.rgb; if (uEffect == 0) { int shift = ((p.y / 3) % 2 == 0 ? 1 : -1) * uAmount; c = vec3(same(p, p + ivec2(shift, 0), id).r, src.g, same(p, p - ivec2(shift, 0), id).b); } else if (uEffect == 1) { c = same(p, p - p % uAmount + uAmount / 2, id); } else if (uEffect == 2) { c = 1.0 - src.rgb; } else { vec3 halo = same(p, p + ivec2(uAmount, 0), id) + same(p, p - ivec2(uAmount, 0), id) + same(p, p + ivec2(0, uAmount), id) + same(p, p - ivec2(0, uAmount), id); c = min(src.rgb + 0.125 * halo, vec3(1.0)); } fragColor = vec4(c, src.a); } "` | Fragment-Shader. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectiveFxMask(int width, int height)` | Erzeugt einen leeren ID-Puffer. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int idFor(String layer, String character)` | Liefert die Kennung zu Ebene und Figur (höchstens 255 Kombinationen). | `layer`: Ebenenname<br>`character`: Charakter-ID | Kennung `1..255` | – |
| `void clear()` | Leert den ID-Puffer. | – | – | – |
| `void stamp(int id, int x, int y, int w, int h, float[] alpha)` | Zeichnet die Deckung einer Figur in Zeichenreihenfolge; spätere Figuren verdecken frühere. | `id`: Kennung aus `idFor`<br>`x`: linke Kante<br>`y`: obere Kante<br>`w`: Breite<br>`h`: Höhe<br>`alpha`: Deckung je Texel (`w·h`); Werte ab `0,5` zählen | – | – |
| `void selectLayer(String layer)` | Wählt eine ganze Ebene. | `layer`: Ebenenname | – | – |
| `void selectCharacter(String character)` | Wählt eine Figur. | `character`: Charakter-ID | – | – |
| `int[] selectedIds()` | Liefert die ausgewählten Kennungen. | – | Kennungen | – |
| `float[] apply(float[] rgb, SelectiveFxMask.Effect effect, int amount)` | CPU-Referenz des Shaders. | `rgb`: Bild, `3·w·h`<br>`effect`: Effekt<br>`amount`: Versatz bzw. Blockgröße in Pixeln (`>= 1`) | Ausgabe | – |
| `void upload(int texture)` | Lädt den ID-Puffer in eine `R32F`-/`R8`-Textur passender Größe. | `texture`: Zieltextur | – | – |

## `SelectiveFxMask.Effect`

```text
static final enum SelectiveFxMask.Effect
```

Verfügbare Effekte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLITCH` | Zeilenversatz mit Kanaltrennung. |
| `PIXELATE` | Grobe Pixelblöcke. |
| `INVERT` | Farbumkehr. |
| `GLOW` | Aufhellendes Leuchten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SelectiveFxMask.Effect[] values()` | – | – | – | – |
| `static SelectiveFxMask.Effect valueOf(String name)` | – | `name` | – | – |

## `SelectiveFxMask.GlPass`

```text
static final class SelectiveFxMask.GlPass implements AutoCloseable
```

GPU-Ausführung mit eigener ID-Textur.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt das Programm an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, SelectiveFxMask mask, SelectiveFxMask.Effect effect, int amount, int targetFbo)` | Rendert den maskierten Effekt. | `sourceTexture`: Quelle<br>`mask`: Maske mit gefülltem ID-Puffer<br>`effect`: Effekt<br>`amount`: Versatz bzw. Blockgröße<br>`targetFbo`: Ziel | – | – |
| `void close()` | – | – | – | – |

## `ShaderCompareOverlay`

```text
final class ShaderCompareOverlay implements AutoCloseable
```

Split-Screen-Vergleich zweier Render-Graph-Pässe mit ziehbarer Trennlinie (`#1499`). Spalten links der Trennspalte zeigen Pass A, ab der Trennspalte Pass B, Texel für Texel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderCompareOverlay(String passA, String passB)` | Erzeugt das Overlay. | `passA`: Pass links<br>`passB`: Pass rechts | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void select(String left, String right)` | Wählt die verglichenen Pässe. | `left`: Pass links<br>`right`: Pass rechts | – | – |
| `boolean press(float mouseX, int viewportWidth)` | Beginnt das Ziehen, wenn die Maus nahe der Trennlinie ist. | `mouseX`: Maus-X im Viewport<br>`viewportWidth`: Viewport-Breite | `true`, wenn gezogen wird | – |
| `void drag(float mouseX, int viewportWidth)` | Zieht die Trennlinie. | `mouseX`: Maus-X im Viewport<br>`viewportWidth`: Viewport-Breite | – | – |
| `void release()` | Beendet das Ziehen. | – | – | – |
| `int splitColumn(int viewportWidth)` | Erste Spalte von Pass B. | `viewportWidth`: Viewport-Breite | Spalte in `0..viewportWidth` | – |
| `void render(ToIntFunction<String> passOutput, int targetFbo, int width, int height, int lineWidth)` | Zeichnet den Vergleich. | `passOutput`: liefert zum Pass-Namen die Ausgabetextur in Viewport-Größe<br>`targetFbo`: Ziel-Framebuffer<br>`width`: Viewport-Breite<br>`height`: Viewport-Höhe<br>`lineWidth`: Breite der sichtbaren Trennlinie in Pixeln (`0` = keine) | – | – |
| `void close()` | – | – | – | – |

## `ShaderComplexityPass`

```text
final class ShaderComplexityPass
```

Statische Kostenanalyse von SPIR-V-Funktionen für das Studio-Overlay (`#1581`). Zählt je Funktion die ALU-Operationen und die bedingten Verzweigungen im SPIR-V-Wortstrom. Eine Funktion mit mehr als `ALU_BUDGET` ALU-Operationen gilt als über Budget. Die Überschreitung wird als rote Markierung vorgesehen. Den Overlay-Anschluss im Studio gibt es noch nicht; `overlayArgb` liefert nur die Farbe dafür.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ALU_BUDGET` | `int` | `64` | ALU-Operationen pro Fragment, ab denen eine Funktion als über Budget gilt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ShaderComplexityPass.FunctionCost> analyze(int[] spirv)` | Analysiert ein SPIR-V-Modul. | `spirv`: Wörter des Moduls, Little-Endian bereits decodiert | Kosten je Funktion in Modulreihenfolge | – |
| `static int overlayArgb(ShaderComplexityPass.FunctionCost cost)` | Farbe für das Studio-Overlay einer Funktion. | `cost`: Kosten der Funktion | `0xFFFF0000` (rot) bei Überschreitung, sonst `0x00000000` (keine Markierung) | – |

## `ShaderComplexityPass.FunctionCost`

```text
static final record ShaderComplexityPass.FunctionCost
```

Kosten einer Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `functionIndex` | `int` | laufende Nummer der Funktion im Modul, ab 0 |
| `aluOps` | `int` | Anzahl der ALU-Operationen |
| `branches` | `int` | Anzahl der bedingten Verzweigungen und Switches |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FunctionCost(int functionIndex, int aluOps, int branches)` | – | `functionIndex`<br>`aluOps`<br>`branches` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean overBudget()` | Gibt an, ob die Funktion das ALU-Budget überschreitet. | – | `true` bei mehr als `ALU_BUDGET` ALU-Operationen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int functionIndex()` | – | – | – | – |
| `int aluOps()` | – | – | – | – |
| `int branches()` | – | – | – | – |

## `ShaderGraphCompiler`

```text
final class ShaderGraphCompiler
```

Shader-Graph-zu-GLSL/SPIR-V-Codegen (`#4637`): topologische Sortierung, Common-Subexpression-Elimination und Ausgabe eines GLSL-450-Fragment-Shaders (vereinheitlichter Engine-Dialekt), der über `glslc` (`shaderc`) zu SPIR-V kompiliert werden kann. Ein `Graph` wird mit den Knoten-Fabriken aufgebaut (Konstanten, Eingaben, Uniforms, Sampler, Rechenknoten, Swizzle, Vektorbau). Der Builder dedupliziert nicht ; `compile(Graph)` arbeitet dann in drei Schritten; es • findet per iterativer Tiefensuche ab den Ausgaben alle erreichbaren Knoten und ordnet sie topologisch (Post-Order, deterministisch nach Ausgabe- und Argumentreihenfolge), • fasst strukturell gleiche Knoten zusammen (CSE; kommutative Operanden werden kanonisch sortiert), • gibt je verbleibendem Rechenknoten genau eine lokale Variable `n<k>` aus. Eingaben werden `layout(location)`-Varyings, Uniforms ein `std140`-Block `Params` (`binding = 0`), Sampler `sampler2D` (`binding = 1 + i`), Ausgaben `layout(location) out vec4`. Das ist der „vereinheitlichte“ Dialekt der Engine (ohne `set`): für Vulkan landen alle Bindings in Set 0, `ShaderTranspiler` bildet ihn auf OpenGL und Vulkan ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderGraphCompiler.Result compile(ShaderGraphCompiler.Graph graph)` | Kompiliert den Graphen zu GLSL 450. | `graph`: Graph mit mindestens einer Ausgabe | Ergebnis | `GraphException`: bei fehlender Ausgabe oder widersprüchlichen Deklarationen |
| `static Optional<Path> findGlslc()` | Sucht `glslc` (shaderc-Kommandozeile) im `PATH`. | – | Pfad, falls vorhanden | – |
| `static byte[] toSpirv(String glsl)` | Kompiliert einen generierten Fragment-Shader mit `glslc --target-env=vulkan1.2` zu SPIR-V. | `glsl`: GLSL-450-Fragment-Shader | SPIR-V-Binärdaten (Little-Endian) | `IOException`: wenn `glslc` fehlt, nicht fehlerfrei durchläuft oder Dateifehler auftreten |
| `static ShaderGraphCompiler.Graph pbrStandardGraph()` | Baut den PBR-Standardgraphen (Cook-Torrance: GGX-NDF, Smith-Schlick-Geometrie, Schlick-Fresnel, eine gerichtete Lichtquelle und Umgebungsterm). Gemeinsame Teilausdrücke (z. B. `N·L`) werden bewusst mehrfach angelegt — die CSE des Compilers fasst sie zusammen. | – | Graph mit der Ausgabe `outColor` | – |

## `ShaderGraphCompiler.Graph`

```text
static final class ShaderGraphCompiler.Graph
```

Veränderlicher Shader-Graph (Builder).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Graph()` | Erzeugt einen leeren Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ShaderGraphCompiler.Node constant(float v)` | Skalare Konstante. | `v`: Wert (endlich) | Knoten | – |
| `ShaderGraphCompiler.Node constant(float... values)` | Vektorkonstante (`vec2..vec4`). | `values`: 2 bis 4 endliche Komponenten | Knoten | – |
| `ShaderGraphCompiler.Node input(String name, ShaderGraphCompiler.Type type)` | Varying-Eingabe des Fragment-Shaders. | `name`: Bezeichner<br>`type`: Typ | Knoten | – |
| `ShaderGraphCompiler.Node uniform(String name, ShaderGraphCompiler.Type type)` | Uniform (im Block `Params`). | `name`: Bezeichner<br>`type`: Typ | Knoten | – |
| `ShaderGraphCompiler.Node sampler(String name)` | 2D-Sampler. | `name`: Bezeichner | Knoten (nur für `sample(Node, Node)` verwendbar) | – |
| `ShaderGraphCompiler.Node sample(ShaderGraphCompiler.Node sampler, ShaderGraphCompiler.Node uv)` | Texturzugriff `texture(sampler, uv)`. | `sampler`: Sampler-Knoten<br>`uv`: `vec2`-Koordinate | `vec4`-Knoten | – |
| `ShaderGraphCompiler.Node add(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Komponentenweise Addition. | `a`: Operand<br>`b`: Operand | Knoten | – |
| `ShaderGraphCompiler.Node sub(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Komponentenweise Subtraktion. | `a`: Operand<br>`b`: Operand | Knoten | – |
| `ShaderGraphCompiler.Node mul(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Komponentenweise Multiplikation. | `a`: Operand<br>`b`: Operand | Knoten | – |
| `ShaderGraphCompiler.Node div(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Komponentenweise Division. | `a`: Operand<br>`b`: Operand | Knoten | – |
| `ShaderGraphCompiler.Node max(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Komponentenweises Maximum. | `a`: Operand<br>`b`: Operand | Knoten | – |
| `ShaderGraphCompiler.Node min(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Komponentenweises Minimum. | `a`: Operand<br>`b`: Operand | Knoten | – |
| `ShaderGraphCompiler.Node dot(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Skalarprodukt. | `a`: Vektor<br>`b`: Vektor gleichen Typs | `float`-Knoten | – |
| `ShaderGraphCompiler.Node normalize(ShaderGraphCompiler.Node a)` | Normalisierung. | `a`: Vektor | Knoten gleichen Typs | – |
| `ShaderGraphCompiler.Node negate(ShaderGraphCompiler.Node a)` | Negation. | `a`: Operand | Knoten gleichen Typs | – |
| `ShaderGraphCompiler.Node saturate(ShaderGraphCompiler.Node a)` | Begrenzung auf `[0, 1]`. | `a`: Operand | Knoten gleichen Typs | – |
| `ShaderGraphCompiler.Node pow(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b)` | Potenz `pow(a, b)`. | `a`: Basis<br>`b`: Exponent gleichen Typs | Knoten | – |
| `ShaderGraphCompiler.Node mix(ShaderGraphCompiler.Node a, ShaderGraphCompiler.Node b, ShaderGraphCompiler.Node t)` | Lineare Interpolation `mix(a, b, t)`. | `a`: Start<br>`b`: Ende gleichen Typs<br>`t`: `float` oder gleicher Typ | Knoten | – |
| `ShaderGraphCompiler.Node swizzle(ShaderGraphCompiler.Node a, String mask)` | Swizzle, z. B. `"xyz"`. | `a`: Vektor<br>`mask`: 1 bis 4 Komponenten aus `xyzw` | Knoten | – |
| `ShaderGraphCompiler.Node compose(ShaderGraphCompiler.Node... parts)` | Baut einen Vektor aus Teilen, z. B. `vec4(rgb, 1.0)`. | `parts`: Teile mit insgesamt 2 bis 4 Komponenten | Knoten | – |
| `void output(String name, ShaderGraphCompiler.Node value)` | Legt eine Fragment-Ausgabe fest. | `name`: Bezeichner<br>`value`: `vec4`-Knoten | – | – |
| `int nodeCount()` | Anzahl der Knoten (inklusive nicht erreichbarer). | – | Knotenzahl | – |

## `ShaderGraphCompiler.GraphException`

```text
static final class ShaderGraphCompiler.GraphException extends RuntimeException
```

Ungültiger Graph (Typfehler, fehlende Ausgabe, ungültiger Name).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GraphException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `ShaderGraphCompiler.Node`

```text
static final record ShaderGraphCompiler.Node
```

Verweis auf einen Knoten eines `Graph`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Knotennummer im Graphen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(int id)` | – | `id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |

## `ShaderGraphCompiler.Result`

```text
static final record ShaderGraphCompiler.Result
```

Ergebnis der Kompilierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glsl` | `String` | GLSL-450-Fragment-Shader |
| `order` | `List<Integer>` | erreichbare Knoten in topologischer Reihenfolge (vor CSE, Graph-IDs) |
| `nodesReachable` | `int` | Zahl der erreichbaren Knoten vor CSE |
| `nodesEmitted` | `int` | Zahl der Knoten nach CSE (inklusive Eingaben, Uniforms, Sampler, Konstanten) |
| `variables` | `int` | Zahl der ausgegebenen Rechen-Variablen `n<k>` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String glsl, List<Integer> order, int nodesReachable, int nodesEmitted, int variables)` | Kopiert die Ordnung. | `glsl`: GLSL<br>`order`: Reihenfolge<br>`nodesReachable`: erreichbare Knoten<br>`nodesEmitted`: Knoten nach CSE<br>`variables`: Variablenzahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String glsl()` | – | – | – | – |
| `List<Integer> order()` | – | – | – | – |
| `int nodesReachable()` | – | – | – | – |
| `int nodesEmitted()` | – | – | – | – |
| `int variables()` | – | – | – | – |

## `ShaderGraphCompiler.Type`

```text
static final enum ShaderGraphCompiler.Type
```

Skalar- und Vektortypen des Graphen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | `float`. |
| `VEC2` | `vec2`. |
| `VEC3` | `vec3`. |
| `VEC4` | `vec4`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderGraphCompiler.Type[] values()` | – | – | – | – |
| `static ShaderGraphCompiler.Type valueOf(String name)` | – | `name` | – | – |
| `String glsl()` | GLSL-Typname. | – | Name | – |
| `int components()` | Komponentenzahl. | – | 1..4 | – |

## `ShaderProgram`

```text
final class ShaderProgram
```

OpenGL 3.3 Core GLSL shader program compiler, linker, and uniform binder with location caching.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderProgram()` | Creates an uncompiled `ShaderProgram`. Call `compile(String, String)` before binding. | – | – |
| `ShaderProgram(String vertexSrc, String fragmentSrc)` | Creates and immediately compiles a `ShaderProgram` from GLSL vertex and fragment sources. | `vertexSrc`: GLSL vertex shader source<br>`fragmentSrc`: GLSL fragment shader source | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void setBinaryCache(ShaderBinaryCache cache)` | Installiert den Binär-Cache für alle folgenden `compile(String, String)`-Aufrufe (`#5561`). | `cache`: Cache oder `null` zum Abschalten | – | – |
| `void compile(String vertexSrc, String fragmentSrc)` | Compiles and links the vertex and fragment shader stages into an OpenGL program. Any previously compiled program held by this instance is disposed first. | `vertexSrc`: GLSL vertex shader source (non-null, non-blank)<br>`fragmentSrc`: GLSL fragment shader source (non-null, non-blank) | – | `IllegalStateException`: if shader compilation or program linking fails |
| `void bind()` | Binds this shader program as the active OpenGL program. | – | – | `IllegalStateException`: if the shader program has not been compiled or was disposed |
| `void unbind()` | Unbinds any active OpenGL shader program (`glUseProgram(0)`). | – | – | – |
| `void setUniformMat4(String name, float[] columnMajorMatrix)` | Uploads a 16-element column-major matrix to a `mat4` uniform. The shader program must currently be bound via `bind()`. | `name`: uniform variable name<br>`columnMajorMatrix`: 16-float column-major matrix array | – | – |
| `void setUniformMat4(String name, Matrix4f matrix)` | Uploads a JOML `Matrix4f` to a `mat4` uniform. The shader program must currently be bound via `bind()`. | `name`: uniform variable name<br>`matrix`: JOML 4x4 matrix (must not be `null`) | – | – |
| `void setUniformVec4(String name, float x, float y, float z, float w)` | Sets a `vec4` uniform. The shader program must currently be bound via `bind()`. | `name`: uniform variable name<br>`x`: X component<br>`y`: Y component<br>`z`: Z component<br>`w`: W component | – | – |
| `void setUniformVec2(String name, float x, float y)` | Sets a `vec2` uniform. The shader program must currently be bound via `bind()`. | `name`: uniform variable name<br>`x`: X component<br>`y`: Y component | – | – |
| `void setUniformFloat(String name, float value)` | Sets a `float` uniform. The shader program must currently be bound via `bind()`. | `name`: uniform variable name<br>`value`: scalar float value | – | – |
| `void setUniformInt(String name, int value)` | Sets an `int` or `sampler2D` texture-unit uniform. The shader program must currently be bound via `bind()`. | `name`: uniform variable name<br>`value`: integer value | – | – |
| `int getUniformLocation(String name)` | Looks up and caches the OpenGL uniform location for `name`. | `name`: uniform variable name (non-null) | uniform location index, or `-1` if unused/absent in the linked program | – |
| `int getProgramId()` | Returns the native OpenGL program handle. | – | native OpenGL program handle, or `0` if not compiled or disposed | – |
| `boolean isCompiled()` | Returns whether a compiled and linked OpenGL program is held. | – | `true` if a compiled and linked OpenGL program is currently held | – |
| `void dispose()` | Deletes the native OpenGL program and clears cached uniform locations. Safe to invoke multiple times. | – | – | – |

## `ShaderTranspiler`

```text
final class ShaderTranspiler
```

Shader-Cross-Compiler-Pipeline (`#1426`): einheitliche GLSL-4.50-Quellen (sowie `.vjava`-Shader- Blöcke) werden verlustfrei nach OpenGL Core und Vulkan-GLSL (Eingabe für `shaderc`/`glslc` → SPIR-V) übersetzt, für Vertex-, Fragment- und Compute-Stufen. Die Referenz-Implementierung arbeitet als deterministische Token-Transformation in reinem Java: • Vereinheitlichen (`unify(String)`): beliebiger Dialekt → `#version 450 core` (bzw. 460 bei `gl_BaseInstance`/`gl_DrawID`); von dieser Klasse erzeugte `#pragma kagayaki_*`-Annotationen werden zurückgespielt. • OpenGL Core : kleinste ausreichende Version (330/400/430/460); was die Zielversion nicht kennt (`binding` unter 420, Varying-`location` unter 410), wird entfernt und als `#pragma kagayaki_layout` festgehalten (zugleich die Sampler-Unit-Tabelle für die Engine). • Vulkan : lose Uniforms werden an Ort und Stelle durch Platzhalter ersetzt und in einen `std140`-Block `KagayakiGlobals<Stufe>` verschoben, Sampler/Blöcke erhalten programmweit eindeutige `set`/`binding`, Ein-/Ausgaben `location`s (Varyings programmweit nach Namen), `gl_VertexID`/`gl_InstanceID` werden auf `gl_VertexIndex`/ `(gl_InstanceIndex - gl_BaseInstance)` abgebildet; alles Hinzugefügte wird per `#pragma kagayaki_strip`/`kagayaki_global` annotiert. „Verlustfrei“ heißt: `unify(lower(U, Ziel))` ist kanonisch identisch zu `U`, und für GLSL-330-Quellen reproduziert das OpenGL-Ziel die Quelle tokengenau. `roundTrip(ProgramSource)` prüft das zusammen mit Ziel-Validierung und Determinismus (SHA-256 zweier Läufe); der CLI-Validator `ShaderValidatorCli` liefert darauf Exit-Code 0/1. Die echten Werkzeuge `glslc` und `spirv-cross` sind über `ExternalToolchain` optional angebunden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String unify(String glsl)` | Überführt eine Quelle beliebigen unterstützten Dialekts (GLSL 330–460, Vulkan-GLSL, Ausgaben dieser Klasse) in die kanonische, einheitliche GLSL-4.50/4.60-Form. | `glsl`: Quelltext | kanonischer einheitlicher Quelltext | `IllegalArgumentException`: bei strukturell defektem Quelltext |
| `static ShaderTranspiler.CompiledStage compile(ShaderTranspiler.StageSource source, ShaderTranspiler.Target target)` | Übersetzt eine einzelne Stufe (Programm aus einer Stufe). | `source`: Stufe<br>`target`: Ziel | übersetzte Stufe | – |
| `static List<ShaderTranspiler.CompiledStage> compile(ShaderTranspiler.ProgramSource program, ShaderTranspiler.Target target)` | Übersetzt ein Programm deterministisch für ein Ziel. | `program`: Programm<br>`target`: Ziel | übersetzte Stufen in Eingabereihenfolge | `IllegalArgumentException`: bei strukturell defektem Quelltext |
| `static List<String> validate(List<ShaderTranspiler.CompiledStage> program)` | Validiert übersetzte Stufen eines Programms gegen die Regeln ihres Ziels. | `program`: übersetzte Stufen eines Programms (gleiches Ziel) | Fehlermeldungen (leer = gültig) | – |
| `static ShaderTranspiler.RoundTripReport roundTrip(ShaderTranspiler.ProgramSource program)` | Führt die vollständige Round-Trip-Prüfung eines Programms für beide Ziele durch: Übersetzen, Validieren, Zurückführen in die einheitliche Form (muss kanonisch identisch sein), zweiter Lauf (muss bitgleich sein) und — für Quellen mit OpenGL-Version unter 450 — tokengenaue Reproduktion der Quelle durch das OpenGL-Ziel. | `program`: Programm | Bericht | – |
| `static List<ShaderTranspiler.ProgramSource> parseVJavaShaders(String vjava)` | Liest Shader-Blöcke aus `.vjava`-Quelltext: `define shader <name> <vertex\|fragment\|compute> @->{ <GLSL> }<<`. Blöcke gleichen Namens bilden ein Programm. | `vjava`: Quelltext | Programme in Reihenfolge des ersten Auftretens | – |
| `static List<ShaderTranspiler.ProgramSource> engineCoreShaders()` | Liefert alle Engine-Core-Shader als Programme (2D-Pipeline, Transitions, Licht, Text, 3D, Terrain, Post-FX, Deferred-2D, AZDO-Sprites, Radiance-Cascades- und JFA-Compute). | – | Programme | – |

## `ShaderTranspiler.CompiledStage`

```text
static final record ShaderTranspiler.CompiledStage
```

Übersetzte Stufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `stage` | `ShaderTranspiler.Stage` | Stufe |
| `target` | `ShaderTranspiler.Target` | Ziel |
| `glsl` | `String` | erzeugter Quelltext (`\n`-Zeilenenden) |
| `sha256` | `String` | SHA-256 des Quelltexts (hex) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompiledStage(String name, ShaderTranspiler.Stage stage, ShaderTranspiler.Target target, String glsl, String sha256)` | – | `name`<br>`stage`<br>`target`<br>`glsl`<br>`sha256` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ShaderTranspiler.Stage stage()` | – | – | – | – |
| `ShaderTranspiler.Target target()` | – | – | – | – |
| `String glsl()` | – | – | – | – |
| `String sha256()` | – | – | – | – |

## `ShaderTranspiler.ExternalToolchain`

```text
static final class ShaderTranspiler.ExternalToolchain
```

Optionale Anbindung an `glslc` (shaderc) und `spirv-cross` über Prozesse. Ohne die Werkzeuge im `PATH` ist sie nicht verfügbar; die Referenz-Pipeline dieser Klasse bleibt dann maßgeblich.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<ShaderTranspiler.ExternalToolchain> detect()` | Sucht `glslc` und `spirv-cross` im `PATH`. | – | Toolchain, falls beide gefunden wurden | – |
| `String crossCompile(ShaderTranspiler.CompiledStage vulkan, int glVersion)` | Kompiliert Vulkan-GLSL mit `glslc` zu SPIR-V und rekonstruiert mit `spirv-cross` GLSL für OpenGL Core. | `vulkan`: Vulkan-Ausgabe dieser Pipeline<br>`glVersion`: Ziel-GLSL-Version für SPIRV-Cross | rekonstruierter GLSL-Quelltext | `IOException`: bei Prozess- oder Dateifehlern bzw. Exit-Code ungleich 0 |

## `ShaderTranspiler.ProgramSource`

```text
static final record ShaderTranspiler.ProgramSource
```

Ein Programm aus einer oder mehreren Stufen (gemeinsame Bindings und Varying-Locations).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Programmname |
| `stages` | `List<ShaderTranspiler.StageSource>` | Stufen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProgramSource(String name, List<ShaderTranspiler.StageSource> stages)` | Kopiert die Stufenliste. | `name`: Programmname<br>`stages`: Stufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<ShaderTranspiler.StageSource> stages()` | – | – | – | – |

## `ShaderTranspiler.RoundTripReport`

```text
static final record ShaderTranspiler.RoundTripReport
```

Ergebnis einer Round-Trip-Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `program` | `String` | Programmname |
| `outputs` | `List<ShaderTranspiler.CompiledStage>` | übersetzte Stufen beider Ziele |
| `errors` | `List<String>` | Fehler (leer = bestanden) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoundTripReport(String program, List<ShaderTranspiler.CompiledStage> outputs, List<String> errors)` | Kopiert die Listen. | `program`: Programmname<br>`outputs`: übersetzte Stufen<br>`errors`: Fehler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean ok()` | Prüft, ob der Round-Trip fehlerfrei war. | – | `true` ohne Fehler | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String program()` | – | – | – | – |
| `List<ShaderTranspiler.CompiledStage> outputs()` | – | – | – | – |
| `List<String> errors()` | – | – | – | – |

## `ShaderTranspiler.Stage`

```text
static final enum ShaderTranspiler.Stage
```

Shader-Stufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX` | Vertex-Shader. |
| `FRAGMENT` | Fragment-Shader. |
| `COMPUTE` | Compute-Shader. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderTranspiler.Stage[] values()` | – | – | – | – |
| `static ShaderTranspiler.Stage valueOf(String name)` | – | `name` | – | – |
| `String extension()` | Liefert die übliche Dateiendung (`glslc -fshader-stage`). | – | Endung ohne Punkt | – |

## `ShaderTranspiler.StageSource`

```text
static final record ShaderTranspiler.StageSource
```

Eine Shader-Stufe als Quelltext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `stage` | `ShaderTranspiler.Stage` | Stufe |
| `glsl` | `String` | Quelltext (beliebiger unterstützter Dialekt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StageSource(String name, ShaderTranspiler.Stage stage, String glsl)` | Prüft die Felder. | `name`: Name<br>`stage`: Stufe<br>`glsl`: Quelltext | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ShaderTranspiler.Stage stage()` | – | – | – | – |
| `String glsl()` | – | – | – | – |

## `ShaderTranspiler.Target`

```text
static final enum ShaderTranspiler.Target
```

Zielplattform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPENGL_CORE` | OpenGL Core Profile (330–460). |
| `VULKAN` | Vulkan-GLSL 450/460 als Eingabe für SPIR-V. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderTranspiler.Target[] values()` | – | – | – | – |
| `static ShaderTranspiler.Target valueOf(String name)` | – | `name` | – | – |

## `ShaderUniformLayout`

```text
final class ShaderUniformLayout
```

Uniform-Buffer-Reflection und Material-Parametrisierung (`#1447`): liest `std140`-/`std430`- Blocklayouts direkt aus SPIR-V-Metadaten (Offsets, Array- und Matrix-Strides, Namen — reiner Java-Parser ohne Bibliothek) und bindet `.vjava`-Materialdeklarationen typgeprüft an einen GLSL-Block. Material-Syntax in `.vjava`: define material Stone block Material &#64;-&gt;\{ vec4 tint = vec4(1.0, 0.5, 0.0, 1.0); float roughness = 0.5; float weights\[3\] = \{0.1, 0.2, 0.3\}; int mode; \}&lt;&lt; Beim Laden (`load`) wird jeder Parameter gegen das gleichnamige Member des GLSL-Blocks geprüft: Eine Typabweichung (Skalartyp, Vektor-/Matrixdimension oder Array-Länge) wirft eine `ShaderLayoutException` mit dem Diagnosecode `{@value #CODE_TYPE_MISMATCH}`; ein unbekanntes Member oder ein unbekannter Block den Code `{@value #CODE_UNKNOWN_MEMBER}`; ungültiges SPIR-V den Code `{@value #CODE_INVALID_SPIRV}`. Grenzen: Verschachtelte Structs, Arrays von Arrays, Doubles und Arrays von Blöcken werden nicht unterstützt (Fehler `{@value #CODE_INVALID_SPIRV}`). SPIR-V muss Debug-Namen enthalten (`glslc` ohne `-O` bzw. mit `-g`). Das Layout wird aus den expliziten Offsets abgelesen und gegen die eigene `std140`-/`std430`-Berechnung abgeglichen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_INVALID_SPIRV` | `String` | `"KGY-SHD-101"` | Diagnosecode: ungültiges oder nicht unterstütztes SPIR-V. |
| `CODE_TYPE_MISMATCH` | `String` | `"KGY-SHD-104"` | Diagnosecode: Typabweichung zwischen `.vjava`-Material und GLSL-Block. |
| `CODE_UNKNOWN_MEMBER` | `String` | `"KGY-SHD-105"` | Diagnosecode: Material verweist auf ein unbekanntes Block-Member oder einen unbekannten Block. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ShaderUniformLayout.Block> fromSpirv(byte[] spirv)` | Liest alle Uniform-/Storage-Blöcke aus einem SPIR-V-Binärmodul (Little-Endian). | `spirv`: Modul als Bytes | Blöcke in Reihenfolge ihrer Variablen | `ShaderLayoutException`: (`{@value #CODE_INVALID_SPIRV}`) bei ungültigem oder nicht unterstütztem Modul |
| `static List<ShaderUniformLayout.Block> fromSpirv(int[] words)` | Liest alle Uniform-/Storage-Blöcke aus einem SPIR-V-Modul. | `words`: Modul als 32-Bit-Wörter | Blöcke in Reihenfolge ihrer Variablen | `ShaderLayoutException`: (`{@value #CODE_INVALID_SPIRV}`) bei ungültigem oder nicht unterstütztem Modul |
| `static List<ShaderUniformLayout.MaterialDecl> parseVJavaMaterials(String vjava)` | Liest `define material <name> block <Block> @->{ <typ> <name> [= wert]; … }<<`-Deklarationen. | `vjava`: `.vjava`-Quelltext | Materialdeklarationen in Reihenfolge | `ShaderLayoutException`: (`{@value #CODE_TYPE_MISMATCH}`) bei unbekanntem Typ oder falscher Standardwert-Anzahl |
| `static ShaderUniformLayout.MaterialBinding bind(ShaderUniformLayout.MaterialDecl decl, ShaderUniformLayout.Block block)` | Bindet ein Material typgeprüft an einen Block. | `decl`: Materialdeklaration<br>`block`: GLSL-Block | Bindung | `ShaderLayoutException`: (`{@value #CODE_TYPE_MISMATCH}`) bei abweichendem Typ oder Array-Länge; (`{@value #CODE_UNKNOWN_MEMBER}`) wenn das Member im Block fehlt |
| `static List<ShaderUniformLayout.MaterialBinding> load(byte[] spirv, String vjava)` | Lädt SPIR-V-Layouts und bindet alle `.vjava`-Materialien typgeprüft. | `spirv`: SPIR-V-Modul (Little-Endian-Bytes)<br>`vjava`: `.vjava`-Quelltext mit `define material`-Deklarationen | Bindungen in Deklarationsreihenfolge | `ShaderLayoutException`: `{@value #CODE_TYPE_MISMATCH}` bei Typabweichung, `{@value #CODE_UNKNOWN_MEMBER}` bei unbekanntem Block oder Member, `{@value #CODE_INVALID_SPIRV}` bei ungültigem Modul |

## `ShaderUniformLayout.Block`

```text
static final record ShaderUniformLayout.Block
```

Uniform- oder Storage-Block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Typname des Blocks (GLSL: Blockname) |
| `instanceName` | `String` | Instanzname der Variablen (kann leer sein) |
| `set` | `int` | Descriptor-Set oder `-1` |
| `binding` | `int` | Binding oder `-1` |
| `std` | `ShaderUniformLayout.Std` | erkanntes Layout |
| `storage` | `boolean` | `true` bei Storage-Buffer (`buffer`), `false` bei `uniform` |
| `members` | `List<ShaderUniformLayout.Member>` | Member in Deklarationsreihenfolge |
| `size` | `int` | Blockgröße in Bytes (aufgerundet auf das Layout-Alignment, ohne Laufzeit-Array) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(String name, String instanceName, int set, int binding, ShaderUniformLayout.Std std, boolean storage, List<ShaderUniformLayout.Member> members, int size)` | – | `name`<br>`instanceName`<br>`set`<br>`binding`<br>`std`<br>`storage`<br>`members`<br>`size` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ShaderUniformLayout.Member> member(String memberName)` | Sucht ein Member. | `memberName`: Name | Member oder leer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String instanceName()` | – | – | – | – |
| `int set()` | – | – | – | – |
| `int binding()` | – | – | – | – |
| `ShaderUniformLayout.Std std()` | – | – | – | – |
| `boolean storage()` | – | – | – | – |
| `List<ShaderUniformLayout.Member> members()` | – | – | – | – |
| `int size()` | – | – | – | – |

## `ShaderUniformLayout.GlslType`

```text
static final record ShaderUniformLayout.GlslType
```

Skalar, Vektor oder Matrix: `columns == 1` und `rows == 1` Skalar; `columns == 1` Vektor mit `rows` Komponenten; sonst Matrix mit `columns` Spalten zu je `rows` Zeilen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scalar` | `ShaderUniformLayout.Scalar` | Komponententyp |
| `columns` | `int` | Spaltenzahl `1..4` |
| `rows` | `int` | Zeilenzahl bzw. Vektorlänge `1..4` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlslType(ShaderUniformLayout.Scalar scalar, int columns, int rows)` | Validiert den Typ. | `scalar`: Komponententyp<br>`columns`: Spaltenzahl<br>`rows`: Zeilenzahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int components()` | Liefert die Komponentenzahl. | – | `columns · rows` | – |
| `boolean isMatrix()` | Gibt an, ob es eine Matrix ist. | – | `true` bei `columns > 1` | – |
| `String glslName()` | Liefert den GLSL-Namen (`float`, `ivec3`, `mat4`, `mat2x3` …). | – | Typname | – |
| `static Optional<ShaderUniformLayout.GlslType> parse(String name)` | Liest einen GLSL-Typnamen. | `name`: Name wie `vec3`, `uint`, `mat2x3` | Typ oder leer bei unbekanntem Namen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ShaderUniformLayout.Scalar scalar()` | – | – | – | – |
| `int columns()` | – | – | – | – |
| `int rows()` | – | – | – | – |

## `ShaderUniformLayout.MaterialBinding`

```text
static final class ShaderUniformLayout.MaterialBinding
```

Material, das typgeprüft an einen GLSL-Block gebunden ist und dessen Bytes im Block-Layout erzeugt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ShaderUniformLayout.MaterialDecl decl()` | Liefert die Deklaration. | – | Materialdeklaration | – |
| `ShaderUniformLayout.Block block()` | Liefert den gebundenen Block. | – | Block | – |
| `ByteBuffer pack(Map<String, Object> values)` | Schreibt Standardwerte und `values` in einen Puffer im `std140`-/`std430`-Layout des Blocks. Werte: `Float`/`Double`/`float[]` für `float`-Typen, `Integer`/`int[]` für `int`/`uint`, `Boolean` für `bool`; Vektor-, Matrix- und Array-Parameter erwarten ein Array mit allen Komponenten (Matrizen spaltenweise). | `values`: Parameterwerte nach Name (fehlende bleiben beim Standardwert) | Puffer der Blockgröße (Little-Endian, Position 0) | `ShaderLayoutException`: (`{@value ShaderUniformLayout#CODE_TYPE_MISMATCH}`) bei falschem Werttyp oder falscher Anzahl; (`{@value ShaderUniformLayout#CODE_UNKNOWN_MEMBER}`) bei unbekanntem Parameter |

## `ShaderUniformLayout.MaterialDecl`

```text
static final record ShaderUniformLayout.MaterialDecl
```

`.vjava`-Materialdeklaration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Materialname |
| `blockName` | `String` | Name des GLSL-Blocks, an den gebunden wird |
| `params` | `List<ShaderUniformLayout.MaterialParam>` | Parameter in Deklarationsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialDecl(String name, String blockName, List<ShaderUniformLayout.MaterialParam> params)` | – | `name`<br>`blockName`<br>`params` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String blockName()` | – | – | – | – |
| `List<ShaderUniformLayout.MaterialParam> params()` | – | – | – | – |

## `ShaderUniformLayout.MaterialParam`

```text
static final record ShaderUniformLayout.MaterialParam
```

Parameter einer Materialdeklaration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Parametername |
| `type` | `ShaderUniformLayout.GlslType` | deklarierter Typ |
| `arrayLength` | `int` | Array-Länge (`0` = kein Array) |
| `defaults` | `double[]` | Standardwerte (leer = `0`); bei Arrays Elemente hintereinander |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MaterialParam(String name, ShaderUniformLayout.GlslType type, int arrayLength, double[] defaults)` | – | `name`<br>`type`<br>`arrayLength`<br>`defaults` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ShaderUniformLayout.GlslType type()` | – | – | – | – |
| `int arrayLength()` | – | – | – | – |
| `double[] defaults()` | – | – | – | – |

## `ShaderUniformLayout.Member`

```text
static final record ShaderUniformLayout.Member
```

Member eines Blocks mit explizitem Speicherlayout.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Member-Name |
| `type` | `ShaderUniformLayout.GlslType` | Skalar-/Vektor-/Matrixtyp |
| `arrayLength` | `int` | Array-Länge, `0` = kein Array, `-1` = Laufzeit-Array |
| `offset` | `int` | Byte-Offset im Block |
| `size` | `int` | belegte Bytes (bei Arrays `arrayLength · arrayStride`, bei Laufzeit-Array 0) |
| `arrayStride` | `int` | Abstand der Array-Elemente in Bytes (`0` ohne Array) |
| `matrixStride` | `int` | Abstand der Matrixspalten (bzw. -zeilen bei `rowMajor`), sonst `0` |
| `rowMajor` | `boolean` | `true`, wenn die Matrix zeilenweise abgelegt ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Member(String name, ShaderUniformLayout.GlslType type, int arrayLength, int offset, int size, int arrayStride, int matrixStride, boolean rowMajor)` | – | `name`<br>`type`<br>`arrayLength`<br>`offset`<br>`size`<br>`arrayStride`<br>`matrixStride`<br>`rowMajor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ShaderUniformLayout.GlslType type()` | – | – | – | – |
| `int arrayLength()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `int size()` | – | – | – | – |
| `int arrayStride()` | – | – | – | – |
| `int matrixStride()` | – | – | – | – |
| `boolean rowMajor()` | – | – | – | – |

## `ShaderUniformLayout.Scalar`

```text
static final enum ShaderUniformLayout.Scalar
```

Skalartyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | 32-Bit-Float. |
| `INT` | 32-Bit-Integer mit Vorzeichen. |
| `UINT` | 32-Bit-Integer ohne Vorzeichen. |
| `BOOL` | Boolean (4 Byte). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderUniformLayout.Scalar[] values()` | – | – | – | – |
| `static ShaderUniformLayout.Scalar valueOf(String name)` | – | `name` | – | – |

## `ShaderUniformLayout.ShaderLayoutException`

```text
static final class ShaderUniformLayout.ShaderLayoutException extends RuntimeException
```

Fehler beim Laden von SPIR-V-Layouts oder beim Binden eines Materials; trägt einen Diagnosecode.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderLayoutException(String code, String message)` | Erzeugt die Ausnahme. | `code`: Diagnosecode, z. B. `{@value ShaderUniformLayout#CODE_TYPE_MISMATCH}`<br>`message`: Beschreibung (ohne Code) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String code()` | Liefert den Diagnosecode. | – | Code, z. B. `KGY-SHD-104` | – |

## `ShaderUniformLayout.Std`

```text
static final enum ShaderUniformLayout.Std
```

Speicherlayout-Regelwerk eines Blocks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STD140` | OpenGL-`std140`: Array- und Matrixspalten-Strides auf 16 Byte aufgerundet. |
| `STD430` | OpenGL-`std430`: kompaktere Strides (nur Basis-Alignment). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderUniformLayout.Std[] values()` | – | – | – | – |
| `static ShaderUniformLayout.Std valueOf(String name)` | – | `name` | – | – |

## `ShaderValidatorCli`

```text
final class ShaderValidatorCli
```

Kommandozeilen-Validator der Shader-Cross-Compiler-Pipeline (`#1426`). Aufruf: `java -cp <classpath> de.swfdtf.graphics.ShaderValidatorCli [--engine-core] [--external] [Dateien…]`. Dateien `name.vert|.frag|.comp|.glsl` mit gleichem Basisnamen bilden ein Programm; `.vjava`-Dateien liefern `define shader`-Blöcke. Jedes Programm durchläuft `ShaderTranspiler#roundTrip(ShaderTranspiler.ProgramSource)` für OpenGL Core und Vulkan; mit `--external` werden die Vulkan-Ausgaben zusätzlich durch `glslc`/`spirv-cross` geschickt, sofern verfügbar. Exit-Codes: `0` alle Programme gültig und verlustfrei, `1` mindestens ein Fehler, `2` Aufruf- oder Lesefehler.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exit-Code: alles gültig. |
| `EXIT_INVALID` | `int` | `1` | Exit-Code: Validierungs- oder Round-Trip-Fehler. |
| `EXIT_USAGE` | `int` | `2` | Exit-Code: Aufruf- oder Lesefehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstiegspunkt; beendet die JVM mit dem Exit-Code von `run(String[], PrintStream, PrintStream)`. | `args`: Argumente | – | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt den Validator aus. | `args`: Argumente<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code | – |

## `ShaderVariantCache`

```text
final class ShaderVariantCache
```

Übersetzt nur tatsächlich angeforderte `#define`-Kombinationen nach SPIR-V und legt die Binaries dauerhaft ab (`#1531`). Deaktivierte Features fehlen bereits im Präprozessor und hinterlassen keine Instruktionen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderVariantCache(Path directory, ShaderVariantCache.Compiler compiler)` | Erzeugt den Cache. | `directory`: Ablageverzeichnis<br>`compiler`: Übersetzer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] variant(String template, String stage, Set<String> features)` | Liefert das SPIR-V einer Variante, aus Speicher, Platte oder durch Übersetzen. | `template`: Quelle mit `#version`-Zeile<br>`stage`: Shader-Stufe<br>`features`: aktive Defines (nur Bezeichner) | SPIR-V-Bytes (Kopie) | – |
| `int compileCount()` | Zahl der tatsächlichen Übersetzungen dieser Instanz. | – | Anzahl | – |
| `static String specialize(String template, Set<String> features)` | Setzt die Defines (sortiert) hinter die `#version`-Zeile. | `template`: Quelle<br>`features`: Defines | Variantenquelle | – |
| `static int instructionCount(byte[] spirv)` | Zählt die Instruktionen eines SPIR-V-Moduls (ohne 5-Wort-Kopf). | `spirv`: Modul | Anzahl | `IllegalArgumentException`: wenn das Modul beschädigt ist |

## `ShaderVariantCache.Compiler`

```text
static interface ShaderVariantCache.Compiler
```

SPIR-V-Übersetzer.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Kennung für den Cache-Schlüssel (Werkzeug, Version, Optionen). | – | Kennung | – |
| `byte[] compile(String source, String stage)` | Übersetzt eine GLSL-Stufe. | `source`: Quelle<br>`stage`: `vert`, `frag` oder `comp` | SPIR-V-Bytes | – |

## `ShaderVariantCache.Glslc`

```text
static final class ShaderVariantCache.Glslc implements ShaderVariantCache.Compiler
```

Übersetzer über das lokal installierte `glslc` (optimiert, Ziel Vulkan 1.0).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Glslc(String executable)` | Erzeugt den Übersetzer. | `executable`: Pfad oder Name von `glslc` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `byte[] compile(String source, String stage)` | – | `source`<br>`stage` | – | – |

## `ShadowCaster2D`

```text
final class ShadowCaster2D
```

2D-Soft-Shadows aus konvexen Polygon-Occludern für Punkt- und Richtungslichter (`#1432`). Zwei Verfahren liefern einen Sichtbarkeitswert `0..1` (1 = voll beleuchtet) je Empfängerpunkt: • Analytisch (`visibility`): Der Occluder wird auf den Bereich zwischen Empfänger und Lichtebene zugeschnitten; sein vom Empfänger aus gesehenes Winkelintervall wird auf die Lichtscheibe projiziert, der verdeckte Flächenanteil der Scheibe ergibt sich exakt über den Kreissegment-Anteil `F(t)`. Dadurch wächst die Penumbra linear mit dem Lichtradius und läuft an der Occluder-Kante exakt auf Breite 0 zu (nahtloser Anschluss). • Raymarching (`raymarchedVisibility`): Sphere-Tracing im vorzeichenbehafteten Jump-Flooding-Distanzfeld (`DistanceField`); Minimum von `F(k·d/t)` mit `k = 1/tan(Halbwinkel des Lichts)`. Lichtmodell: Die Lichtscheibe wird auf die Ebene durch ihren Mittelpunkt senkrecht zur Blickrichtung des Empfängers projiziert (Näherung für `R ≪ Abstand`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShadowCaster2D()` | Erzeugt einen leeren Schattenwerfer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ShadowCaster2D addOccluder(double... xy)` | Fügt einen konvexen Occluder hinzu. | `xy`: Eckpunkte als `x0,y0,x1,y1,...` (beliebige Windungsrichtung, mindestens 3 Ecken) | dieser Schattenwerfer | `IllegalArgumentException`: bei weniger als 3 Ecken oder nichtkonvexem Polygon |
| `int occluderCount()` | Liefert die Anzahl der Occluder. | – | Anzahl | – |
| `static double penumbraAngle(ShadowCaster2D.Light light, double vx, double vy)` | Liefert den Winkel der Penumbra, den ein Occluder-Silhouettenpunkt aufspannt. | `light`: Licht<br>`vx`: Silhouettenpunkt X<br>`vy`: Silhouettenpunkt Y | Öffnungswinkel in Radiant (`2·atan(R/d)` bzw. `2ρ`) | – |
| `double visibility(ShadowCaster2D.Light light, double qx, double qy)` | Berechnet die analytische Sichtbarkeit des Lichts am Empfängerpunkt. | `light`: Licht<br>`qx`: Empfänger X<br>`qy`: Empfänger Y | Sichtbarkeit `0..1`; im Inneren eines Occluders `0` | – |
| `ShadowCaster2D.DistanceField buildDistanceField(int width, int height, double cell)` | Rasterisiert die Occluder und erzeugt per Jump-Flooding (JFA + 1) ein vorzeichenbehaftetes Distanzfeld (positiv außerhalb, negativ im Occluder; die Grenze liegt zwischen belegten und freien Zellmittelpunkten). | `width`: Zellen in X<br>`height`: Zellen in Y<br>`cell`: Zellgröße in Weltmaßen | Distanzfeld | – |
| `double raymarchedVisibility(ShadowCaster2D.DistanceField field, ShadowCaster2D.Light light, double qx, double qy, int maxSteps)` | Berechnet die Sichtbarkeit per Sphere-Tracing im vorzeichenbehafteten Distanzfeld. Je Probe geht der Kreissegment-Anteil `F(k·d/t)` der Lichtscheibe ein (`d` = Randabstand, `t` = Strahllänge vom Empfänger, `k = 1/tan(Halbwinkel des Lichts)`); das Minimum über den Strahl ist die Sichtbarkeit. | `field`: Distanzfeld aus `buildDistanceField`<br>`light`: Licht<br>`qx`: Empfänger X<br>`qy`: Empfänger Y<br>`maxSteps`: maximale Schrittzahl (Iterationsgrenze) | Sichtbarkeit `0..1` | – |

## `ShadowCaster2D.DistanceField`

```text
static final class ShadowCaster2D.DistanceField
```

Jump-Flooding-Distanzfeld der Occluder (vorzeichenbehafteter Abstand zum Occluder-Rand).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Liefert die Rasterbreite. | – | Zellen in X | – |
| `int height()` | Liefert die Rasterhöhe. | – | Zellen in Y | – |
| `float cellDistance(int cx, int cy)` | Liefert den Abstand an einer Zelle. | `cx`: Zellspalte<br>`cy`: Zellzeile | vorzeichenbehafteter Abstand in Weltmaßen (negativ im Occluder) | – |
| `double distance(double x, double y)` | Tastet das Feld bilinear ab; außerhalb des Rasters wird geklemmt. | `x`: Weltposition X<br>`y`: Weltposition Y | vorzeichenbehafteter Abstand zum nächsten Occluder-Rand | – |

## `ShadowCaster2D.Light`

```text
static final record ShadowCaster2D.Light
```

Lichtquelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `directional` | `boolean` | `true` für ein Richtungslicht |
| `x` | `double` | Punktlicht: Position X; Richtungslicht: Richtung zum Licht hin (X) |
| `y` | `double` | Punktlicht: Position Y; Richtungslicht: Richtung zum Licht hin (Y) |
| `radius` | `double` | Punktlicht: Lichtradius in Weltmaßen; Richtungslicht: Halbwinkel in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(boolean directional, double x, double y, double radius)` | – | `directional`<br>`x`<br>`y`<br>`radius` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShadowCaster2D.Light point(double x, double y, double radius)` | Erzeugt ein Punktlicht mit Flächenradius. | `x`: Position X<br>`y`: Position Y<br>`radius`: Lichtradius in Weltmaßen (`0` = harter Schatten) | Licht | – |
| `static ShadowCaster2D.Light directional(double towardsX, double towardsY, double angularRadiusRad)` | Erzeugt ein Richtungslicht. | `towardsX`: X der Richtung zum Licht hin (wird normiert)<br>`towardsY`: Y der Richtung zum Licht hin (wird normiert)<br>`angularRadiusRad`: Halbwinkel der Lichtquelle in Radiant (`0` = hart) | Licht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean directional()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double radius()` | – | – | – | – |

## `ShadowCatcherAlpha`

```text
final class ShadowCatcherAlpha
```

Alpha-Berechnung für den unsichtbaren Schatten-Catcher im Compositing (Kapitel 4, `#1798`). Der Catcher schreibt nur Schatten und Ambient-Occlusion in den Alpha-Kanal. Er ist farblos (Schwarz, Alpha = Schattenstärke), daher ist die Umrechnung von vormultipliziert nach gerade trivial. Der AO-Radius ist endlich: Außerhalb des Radius ist der Beitrag exakt null.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float shadowAlpha(float light, float occlusion, float strength)` | Schattenalpha aus Licht- und Okklusionsanteil. | `light`: Licht am Punkt, 1 bedeutet voll beleuchtet, 0 bedeutet Schatten<br>`occlusion`: Ambient-Occlusion am Punkt, 1 bedeutet frei, 0 bedeutet vollständig verdeckt<br>`strength`: Gesamtstärke des Catchers zwischen 0 und 1 | Alpha zwischen 0 und 1 | – |
| `static float ambientOcclusion(double distance, double radius)` | Ambient-Occlusion mit endlichem Radius: `(1 - d / r)^2` innerhalb, exakt 0 ab `r`. | `distance`: Abstand zum verdeckenden Körper, nicht negativ<br>`radius`: Radius, positiv | Okklusion zwischen 0 und 1 | `IllegalArgumentException`: wenn der Radius nicht positiv ist |
| `static float straightChannel(float premultiplied, float alpha)` | Umrechnung eines vormultiplizierten Kanals in gerades Alpha für den PNG-Export. | `premultiplied`: vormultiplizierter Kanalwert<br>`alpha`: Alpha des Pixels | gerader Kanalwert, bei Alpha 0 ist das Ergebnis 0 | – |

## `ShadowSkewTransform`

```text
final class ShadowSkewTransform
```

Dynamische Schatten-Skewing-Transformation (Ziel `#1187`). Der Bodenschatten eines Charakters wird mit der Sprunghöhe `h` linear kleiner (`s = max(MIN_SCALE, 1 − shrink·h)`), entlang der Lichtrichtung verschoben (`offset = offset·h·L̂`) und entlang der horizontalen Bewegung geschert (`shear = skew·h·v̂x`). Das Ergebnis ist ein `KagayakiMath2D.Mat3x2`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShadowSkewTransform(double shrinkPerUnit, double offsetPerUnit, double skewPerUnit)` | Erzeugt die Transformation mit festen Koeffizienten. | `shrinkPerUnit`: Verkleinerung je Höheneinheit, nicht negativ<br>`offsetPerUnit`: Verschiebung entlang des Lichtstrahls je Höheneinheit, nicht negativ<br>`skewPerUnit`: Scherung je Höheneinheit, nicht negativ | `IllegalArgumentException`: bei negativen Koeffizienten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiMath2D.Mat3x2 compute(double jumpHeight, double lightX, double lightY, double moveX, double moveY, KagayakiMath2D.Mat3x2 out)` | Berechnet die Schattenmatrix für einen Frame. | `jumpHeight`: Sprunghöhe, negative Werte werden als 0 behandelt<br>`lightX`: x-Komponente der Lichtrichtung (vom Licht zum Boden), wird normiert<br>`lightY`: y-Komponente der Lichtrichtung<br>`moveX`: horizontale Bewegung des Charakters, Richtung wird normiert; 0 bedeutet keine Scherung<br>`moveY`: vertikale Bewegung, nur für die Richtungsnormierung relevant<br>`out`: Zielmatrix, wird überschrieben | `out` | `IllegalArgumentException`: wenn die Lichtrichtung der Nullvektor ist |

## `SimulatedDebugUtils`

```text
final class SimulatedDebugUtils implements DebugUtilsBackend
```

Headless-Referenz von `VK_EXT_debug_utils` (`#4646`): hält Objektnamen und baut aus Begin/End-Labels die Pass-Hierarchie auf, wie sie ein RenderDoc-Capture anzeigen würde. Kein echtes Vulkan, kein echter Capture.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedDebugUtils()` | Erzeugt das leere Backend. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setObjectName(VulkanObjectType type, long handle, String name)` | – | `type`<br>`handle`<br>`name` | – | – |
| `void beginLabel(String name)` | – | `name` | – | – |
| `void endLabel()` | – | – | – | – |
| `String nameOf(long handle)` | Liefert den Namen eines Objekts (`TYP:Name`). | `handle`: Handle | Name oder `null`, wenn unbenannt | – |
| `int namedObjectCount()` | Liefert die Zahl benannter Objekte. | – | Anzahl | – |
| `List<SimulatedDebugUtils.LabelNode> roots()` | Liefert die Top-Level-Labels. | – | Wurzel-Kinder | – |
| `boolean isBalanced()` | Prüft, ob alle Labels geschlossen wurden und nie ein `End` ohne `Begin` kam. | – | `true` bei korrekter Verschachtelung | – |

## `SimulatedDebugUtils.LabelNode`

```text
static final class SimulatedDebugUtils.LabelNode
```

Knoten der Label-Hierarchie.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Label-Namen. | – | Name | – |
| `List<SimulatedDebugUtils.LabelNode> children()` | Liefert die verschachtelten Labels. | – | Kindknoten in Aufrufreihenfolge | – |
| `String shape()` | Liefert die Struktur als Klammerausdruck, z. B. `Frame(Shadow(Cascade0),GBuffer)`. | – | Kurzschreibweise | – |

## `SimulatedPipelineCompiler`

```text
final class SimulatedPipelineCompiler implements PipelineLibraryBackend
```

Headless Referenz-Implementierung von `PipelineLibraryBackend` (`#4628`, `#4629`). Ersetzt den Treiber-Shader-Compiler durch echte, aber synthetische CPU-Arbeit (Mischrunden einer Hash-Funktion): ein neu kompilierter Teil kostet Rechenzeit proportional zu seinem Anteil, ein Cache-Treffer und ein Link nur einen Bruchteil. Der Cache-Inhalt ist ein serialisiertes `Schlüssel → Binärblob`-Verzeichnis. Es wird keine GPU angesprochen; die Zeiten belegen das Zusammenspiel von Cache und Linker, nicht die Leistung eines echten Treibers.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_COMPILE_ROUNDS` | `long` | `400000` | Mischrunden einer vollständigen Pipeline-Kompilierung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedPipelineCompiler(String gpuUuid, String driverVersion, boolean librarySupport, long compileRounds)` | Erzeugt einen Compiler. | `gpuUuid`: 32 Hex-Zeichen Geräte-UUID<br>`driverVersion`: Treiberversion<br>`librarySupport`: ob `VK_EXT_graphics_pipeline_library` verfügbar ist<br>`compileRounds`: Mischrunden je vollständiger Kompilierung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SimulatedPipelineCompiler create(String gpuUuid, String driverVersion)` | Erzeugt einen Compiler mit Library-Unterstützung und `DEFAULT_COMPILE_ROUNDS`. | `gpuUuid`: 32 Hex-Zeichen Geräte-UUID<br>`driverVersion`: Treiberversion | Compiler | – |
| `String gpuUuid()` | – | – | – | – |
| `String driverVersion()` | – | – | – | – |
| `void loadCache(byte[] data)` | – | `data` | – | – |
| `byte[] cacheData()` | – | – | – | – |
| `long createPipeline(String key)` | – | `key` | – | – |
| `void destroyPipeline(long handle)` | – | `handle` | – | – |
| `boolean supportsGraphicsPipelineLibrary()` | – | – | – | – |
| `long compilePart(PipelineLibraryBackend.Part part, String key)` | – | `part`<br>`key` | – | – |
| `long link(long[] parts)` | – | `parts` | – | – |
| `int compiledCount()` | Anzahl tatsächlich kompilierter Objekte (Cache-Fehlschläge). | – | Anzahl | – |
| `int cacheHitCount()` | Anzahl der aus dem Cache bedienten Erzeugungen. | – | Anzahl | – |
| `int linkCount()` | Anzahl durchgeführter Link-Vorgänge. | – | Anzahl | – |
| `int liveCount()` | Anzahl lebender Pipelines und Libraries (Leck-Prüfung). | – | Anzahl | – |

## `SimulatedSpirvCompiler`

```text
final class SimulatedSpirvCompiler implements SpecConstantVariantSet.ModuleCompiler
```

Headless-Referenz eines SPIR-V-Compilers (`#4641`): validiert nur die GLSL-Kopfzeile und zählt Module. Es wird kein echtes SPIR-V erzeugt (kein `glslang`/`shaderc` im Build).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedSpirvCompiler()` | Erzeugt den Compiler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long compile(String shaderName, String glslSource)` | – | `shaderName`<br>`glslSource` | – | – |
| `int moduleCount()` | Liefert die Zahl kompilierter Module. | – | Anzahl der `compile`-Aufrufe | – |
| `String source(long module)` | Liefert die Quelle eines Moduls. | `module`: Handle aus `compile` | GLSL-Quelle | – |

## `SimulatedSwapchainDriver`

```text
final class SimulatedSwapchainDriver implements SwapchainDriver
```

Headless Referenz-Implementierung von `SwapchainDriver` (`#4632`). Bildet die für einen Resize-Sturm relevanten Treiberregeln nach: Die Surface hat eine veränderliche Fenstergröße (`setSurfaceExtent`); eine Swapchain mit abweichender Größe liefert beim Acquire/Present `OUT_OF_DATE`, bei `setSuboptimalOnPresent` `SUBOPTIMAL`; `0×0` ist beim Erzeugen ungültig, und ein Acquire mit unendlichem Timeout auf einer minimierten Surface würde für immer blockieren — das Referenzgerät wirft dafür `IllegalStateException`, statt zu hängen; mit endlicher Frist meldet es `TIMEOUT`. Gebucht werden lebende Swapchains, Images und deren Bytes.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedSwapchainDriver(List<SwapchainDriver.SurfaceFormat> formats, Set<SwapchainDriver.PresentMode> modes, int width, int height)` | Erzeugt eine Surface. | `formats`: unterstützte Formate<br>`modes`: unterstützte Present-Modi<br>`width`: Anfangsbreite<br>`height`: Anfangshöhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SimulatedSwapchainDriver desktop(int width, int height)` | Typische Desktop-Surface mit SDR, HDR10, scRGB und allen drei Present-Modi. | `width`: Anfangsbreite<br>`height`: Anfangshöhe | Treiber | – |
| `void setSurfaceExtent(int width, int height)` | Setzt die Fenstergröße der Surface (Fenstersystem). `0×0` entspricht einem minimierten Fenster. | `width`: Breite<br>`height`: Höhe | – | – |
| `void setSuboptimalOnPresent(boolean value)` | Legt fest, dass `present` `SUBOPTIMAL` statt `SUCCESS` meldet. | `value`: `true` für `SUBOPTIMAL` | – | – |
| `List<SwapchainDriver.SurfaceFormat> surfaceFormats()` | – | – | – | – |
| `Set<SwapchainDriver.PresentMode> presentModes()` | – | – | – | – |
| `SwapchainDriver.SurfaceCapabilities capabilities()` | – | – | – | – |
| `long createSwapchain(SwapchainDriver.SwapchainCreateInfo info)` | – | `info` | – | – |
| `SwapchainDriver.Acquired acquire(long swapchain, long timeoutNanos)` | – | `swapchain`<br>`timeoutNanos` | – | – |
| `SwapchainDriver.Result present(long swapchain, int imageIndex)` | – | `swapchain`<br>`imageIndex` | – | – |
| `void destroySwapchain(long swapchain)` | – | `swapchain` | – | – |
| `void deviceWaitIdle()` | – | – | – | – |
| `int liveSwapchains()` | Anzahl lebender Swapchains. | – | Anzahl | – |
| `int liveImages()` | Anzahl lebender Swapchain-Images. | – | Anzahl | – |
| `long liveBytes()` | Bytes aller lebenden Swapchain-Images. | – | Bytes | – |
| `long peakBytes()` | Höchststand der gebuchten Bytes. | – | Bytes | – |
| `int timeoutCount()` | Anzahl der Acquire-Aufrufe, die auf einer minimierten Surface in die Frist gelaufen sind. | – | Anzahl | – |
| `int createdCount()` | Anzahl insgesamt erzeugter Swapchains. | – | Anzahl | – |
| `int destroyedCount()` | Anzahl insgesamt zerstörter Swapchains. | – | Anzahl | – |

## `SimulatedValidationLayer`

```text
final class SimulatedValidationLayer
```

Headless Nachbildung der Image-Layout-Prüfung der Khronos-Validation-Layer (`#4631`): verfolgt je Image das zuletzt per Barrier gesetzte Layout und meldet eine fehlerhafte Barrier (`oldLayout` passt nicht zum tatsächlichen Layout) wie `VUID-VkImageMemoryBarrier-oldLayout-01197` über den `VkDebugMessenger`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedValidationLayer(VkDebugMessenger messenger)` | Erzeugt die Prüfschicht. | `messenger`: Ziel der Meldungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void cmdImageBarrier(long image, DynamicRenderingEncoder.ImageLayout oldLayout, DynamicRenderingEncoder.ImageLayout newLayout)` | Zeichnet eine Image-Barrier auf (`vkCmdPipelineBarrier2`) und prüft `oldLayout`. | `image`: Image-Handle<br>`oldLayout`: in der Barrier angegebenes altes Layout<br>`newLayout`: neues Layout | – | – |

## `Skeletal2DAdapter`

```text
interface Skeletal2DAdapter
```

Modular plugin adapter contract for 2D skeletal and mesh-deformed portrait/character runtimes compatible with Spine, DragonBones, and custom procedural rig backends (`#0213`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String getFormatName()` | Returns the runtime backend format identifier (e.g. `"Spine"`, `"DragonBones"`). | – | skeletal backend format name | – |
| `void setAnimation(String animationName, boolean loop, double mixDurationSeconds)` | Switches or crossfades to `animationName`. | `animationName`: target animation clip name<br>`loop`: whether playback loops<br>`mixDurationSeconds`: crossfade mix time in seconds | – | – |
| `String getCurrentAnimation()` | Returns the currently active animation clip name. | – | active animation name, or empty string if none | – |
| `void update(double dt)` | Advances skeletal timeline playback by `dt` seconds. | `dt`: elapsed frame delta in seconds | – | – |
| `List<Skeletal2DAdapter.BonePose> getWorldBonePoses()` | Returns an immutable list of resolved `BonePose` transforms for the current frame. | – | immutable bone pose list | – |
| `List<Skeletal2DAdapter.SlotAttachment> getResolvedSlots()` | Returns an immutable list of resolved `SlotAttachment`s sorted in ascending draw order. | – | immutable slot list | – |
| `List<Skeletal2DAdapter.MeshDeformVertex> getSlotMeshVertices(String slotName)` | Returns optional mesh-deformed vertices for `slotName`, or an empty list for rigid quads. | `slotName`: slot identifier | immutable deformed vertex list | – |
| `float getPreferredWidth()` | Returns preferred logical width for layout when embedded inside a `SpriteNode`. | – | preferred width in logical pixels | – |
| `float getPreferredHeight()` | Returns preferred logical height for layout when embedded inside a `SpriteNode`. | – | preferred height in logical pixels | – |

## `Skeletal2DAdapter.BonePose`

```text
static final record Skeletal2DAdapter.BonePose
```

Resolved world-space 2D bone transform produced by the skeletal backend.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | bone identifier |
| `parentName` | `String` | optional parent bone name (nullable for root) |
| `x` | `float` | world/local canvas X offset relative to displayable origin |
| `y` | `float` | world/local canvas Y offset relative to displayable origin |
| `rotationDeg` | `float` | bone rotation in degrees |
| `scaleX` | `float` | horizontal scale multiplier |
| `scaleY` | `float` | vertical scale multiplier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BonePose(String name, String parentName, float x, float y, float rotationDeg, float scaleX, float scaleY)` | – | `name`<br>`parentName`<br>`x`<br>`y`<br>`rotationDeg`<br>`scaleX`<br>`scaleY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String parentName()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float rotationDeg()` | – | – | – | – |
| `float scaleX()` | – | – | – | – |
| `float scaleY()` | – | – | – | – |

## `Skeletal2DAdapter.MeshDeformVertex`

```text
static final record Skeletal2DAdapter.MeshDeformVertex
```

Deformed 2D mesh vertex for free-form mesh (FFM) bone-weighted portrait attachments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | deformed local X coordinate |
| `y` | `float` | deformed local Y coordinate |
| `u` | `float` | normalized texture U coordinate |
| `v` | `float` | normalized texture V coordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MeshDeformVertex(float x, float y, float u, float v)` | – | `x`<br>`y`<br>`u`<br>`v` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float u()` | – | – | – | – |
| `float v()` | – | – | – | – |

## `Skeletal2DAdapter.SimpleRigAdapter`

```text
static final class Skeletal2DAdapter.SimpleRigAdapter implements Skeletal2DAdapter
```

Built-in lightweight Spine/DragonBones-compatible keyframe rig adapter ready for tests and procedural plugin prototypes.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimpleRigAdapter(String formatName, float preferredWidth, float preferredHeight)` | Creates a built-in skeletal 2D rig adapter. | `formatName`: format tag (e.g. `"Spine-JSON"` or `"DragonBones"`)<br>`preferredWidth`: natural portrait width in logical pixels<br>`preferredHeight`: natural portrait height in logical pixels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Skeletal2DAdapter.SimpleRigAdapter putBone(Skeletal2DAdapter.BonePose bone)` | Registers or updates a bone definition. | `bone`: bone pose | `this` for fluent chaining | – |
| `Skeletal2DAdapter.SimpleRigAdapter putSlot(Skeletal2DAdapter.SlotAttachment slot)` | Registers or updates a slot attachment. | `slot`: slot attachment | `this` for fluent chaining | – |
| `Skeletal2DAdapter.SimpleRigAdapter registerClip(String animationName, double durationSec)` | Registers an animation clip duration in seconds. | `animationName`: clip identifier<br>`durationSec`: duration in seconds (`> 0`) | `this` for fluent chaining | – |
| `String getFormatName()` | – | – | – | – |
| `void setAnimation(String animationName, boolean loop, double mixDurationSeconds)` | – | `animationName`<br>`loop`<br>`mixDurationSeconds` | – | – |
| `String getCurrentAnimation()` | – | – | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `double getNormalizedTime()` | Returns current normalized clip progress in `[0, 1]`. | – | normalized clip progress | – |
| `double getMixRemaining()` | Returns remaining mix transition time in seconds. | – | remaining mix duration | – |
| `List<Skeletal2DAdapter.BonePose> getWorldBonePoses()` | – | – | – | – |
| `List<Skeletal2DAdapter.SlotAttachment> getResolvedSlots()` | – | – | – | – |
| `float getPreferredWidth()` | – | – | – | – |
| `float getPreferredHeight()` | – | – | – | – |

## `Skeletal2DAdapter.SlotAttachment`

```text
static final record Skeletal2DAdapter.SlotAttachment
```

Drawable slot attachment bound to a bone.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotName` | `String` | slot identifier |
| `boneName` | `String` | controlling bone identifier |
| `attachmentName` | `String` | active attachment or skin region name |
| `textureId` | `int` | OpenGL texture handle (`0` in headless mode) |
| `alpha` | `float` | slot opacity in `[0, 1]` |
| `width` | `float` | attachment width in logical pixels |
| `height` | `float` | attachment height in logical pixels |
| `drawOrder` | `int` | ascending draw order index |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SlotAttachment(String slotName, String boneName, String attachmentName, int textureId, float alpha, float width, float height, int drawOrder)` | – | `slotName`<br>`boneName`<br>`attachmentName`<br>`textureId`<br>`alpha`<br>`width`<br>`height`<br>`drawOrder` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String slotName()` | – | – | – | – |
| `String boneName()` | – | – | – | – |
| `String attachmentName()` | – | – | – | – |
| `int textureId()` | – | – | – | – |
| `float alpha()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `int drawOrder()` | – | – | – | – |

## `Skeletal2DDisplayable`

```text
final class Skeletal2DDisplayable implements CustomDisplayable
```

`CustomDisplayable` bridge embedding any `Skeletal2DAdapter` seamlessly into a `SpriteNode` inside the Z-ordered `SceneGraph` (`#0213`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Skeletal2DDisplayable(Skeletal2DAdapter adapter)` | Wraps a `Skeletal2DAdapter` as a `CustomDisplayable`. | `adapter`: skeletal 2D plugin adapter (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Skeletal2DAdapter getAdapter()` | Returns the backing skeletal 2D adapter. | – | skeletal 2D adapter | – |
| `int getLastRenderedSlotCount()` | Returns the number of visible slots processed in the most recent `render` call. | – | slot count rendered last frame | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)` | – | `pipeline`<br>`bounds`<br>`alpha`<br>`colorMatrix` | – | – |
| `float getPreferredWidth()` | – | – | – | – |
| `float getPreferredHeight()` | – | – | – | – |

## `Skeleton2D`

```text
final class Skeleton2D
```

Vorwärtskinematik-Skelett (`#1042`): verwaltet beliebig tiefe Knochenbäume und propagiert lokale Translation, Rotation und Skalierung in topologischer Reihenfolge (Eltern vor Kindern) zu Weltmatrizen. Die Auswertung ist iterativ (keine Rekursion), daher sind auch sehr tiefe Ketten stapelsicher. Mehrere Wurzeln (Wald) sind erlaubt. Die Reihenfolge wird nur nach Strukturänderungen neu berechnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Skeleton2D()` | Erzeugt ein leeres Skelett. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BoneNode2D addBone(String name, BoneNode2D parent, double length)` | Fügt einen Knochen hinzu. | `name`: eindeutiger Name<br>`parent`: Elternknochen dieses Skeletts oder `null` für eine Wurzel<br>`length`: Knochenlänge entlang der lokalen X-Achse | der neue Knochen (Lokaltransformation anschließend per `BoneNode2D#setLocal` setzen) | `IllegalArgumentException`: wenn der Name vergeben ist oder der Elternknochen nicht zu diesem Skelett gehört |
| `void reparent(BoneNode2D bone, BoneNode2D newParent)` | Hängt einen Knochen um. | `bone`: umzuhängender Knochen dieses Skeletts<br>`newParent`: neuer Elternknochen oder `null` für eine Wurzel | – | `IllegalArgumentException`: wenn dadurch ein Zyklus entstünde oder ein Knochen fremd ist |
| `BoneNode2D bone(String name)` | Sucht einen Knochen. | `name`: Name | Knochen oder `null` | – |
| `List<BoneNode2D> bones()` | Alle Knochen in Einfügereihenfolge. | – | unveränderliche Sicht | – |
| `List<BoneNode2D> topologicalOrder()` | Topologische Reihenfolge (jeder Knochen steht nach seinem Elternknochen). | – | unveränderliche Sicht | – |
| `void update()` | Berechnet alle Weltmatrizen: `Welt = Welt(Eltern) · Lokal` in topologischer Reihenfolge. | – | – | – |

## `SkeletonAsset`

```text
final class SkeletonAsset
```

Unveränderliches 3D-Skelett mit fester Bone-Reihenfolge (`#4822`, `#4827`). Bones sind topologisch sortiert: der Elternindex jedes Bones ist kleiner als sein eigener Index (`-1` = Wurzel). Diese Reihenfolge ist zugleich die Spaltenreihenfolge jedes `PoseBuffer`s und jedes `ClipAsset`s des Skeletts. Gespeichert werden die lokale Bind-Pose (Translation, Quaternion `x y z w`, Skalierung) und die inversen Bind-Matrizen (spaltenweise, Modellraum → Bone-Raum) für das Skinning. Serialisierung über `toBytes()`/`fromBytes(byte[])` (Magic `KSKL`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkeletonAsset(String name, String[] boneNames, int[] parents, float[] bindLocal, float[] inverseBind)` | Erstellt ein Skelett. | `name`: Name des Skeletts<br>`boneNames`: Bone-Namen in fester Reihenfolge (eindeutig)<br>`parents`: Elternindex je Bone (`-1` oder kleiner als der eigene Index)<br>`bindLocal`: lokale Bind-Pose, `10` Floats je Bone (`tx ty tz qx qy qz qw sx sy sz`)<br>`inverseBind`: inverse Bind-Matrizen (`16` Floats je Bone, spaltenweise) oder `null`, um sie aus der Bind-Pose zu berechnen | `IllegalArgumentException`: bei inkonsistenten Längen, Duplikaten oder ungültiger Topologie |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen. | – | Name | – |
| `int boneCount()` | Liefert die Bone-Anzahl. | – | Anzahl Bones | – |
| `String boneName(int bone)` | Liefert den Namen eines Bones. | `bone`: Bone-Index | Name | – |
| `int parent(int bone)` | Liefert den Elternindex. | `bone`: Bone-Index | Elternindex oder `-1` | – |
| `int indexOf(String boneName)` | Sucht einen Bone per Namen. | `boneName`: Name | Index oder `-1` | – |
| `boolean isLeaf(int bone)` | Prüft, ob ein Bone keine Kinder hat (Endeffektor). | `bone`: Bone-Index | `true` für Blatt-Bones | – |
| `float bindValue(int bone, int channel)` | Liefert einen Wert der lokalen Bind-Pose. | `bone`: Bone-Index<br>`channel`: Kanal `0..9` (siehe `PoseBuffer`) | Wert | – |
| `float[] bindLocalPose()` | Liefert eine Kopie der lokalen Bind-Pose (10 Floats je Bone). | – | Bind-Pose | – |
| `float[] inverseBindMatrices()` | Liefert eine Kopie der inversen Bind-Matrizen. | – | 16 Floats je Bone, spaltenweise | – |
| `void computeModelMatrices(float[] local, int offset, float[] out)` | Berechnet die Modellraum-Matrizen aus einer AoS-Pose (10 Floats je Bone). | `local`: lokale Pose<br>`offset`: Startindex in `local`<br>`out`: Ziel, 16 Floats je Bone (spaltenweise) | – | – |
| `void computeModelMatrices(PoseBuffer pose, int poseIndex, float[] out)` | Berechnet die Modellraum-Matrizen einer Pose aus einem `PoseBuffer`. | `pose`: Pose-Puffer dieses Skeletts<br>`poseIndex`: Pose-Index<br>`out`: Ziel, 16 Floats je Bone (spaltenweise) | – | – |
| `void computeSkinningMatrices(PoseBuffer pose, int poseIndex, float[] out)` | Berechnet die Skinning-Matrizen `model · inverseBind` einer Pose. | `pose`: Pose-Puffer dieses Skeletts<br>`poseIndex`: Pose-Index<br>`out`: Ziel, 16 Floats je Bone (spaltenweise) | – | – |
| `byte[] toBytes()` | Serialisiert das Skelett (Big Endian, Magic `KSKL`). | – | Bytes | – |
| `static SkeletonAsset fromBytes(byte[] data)` | Liest ein mit `toBytes()` serialisiertes Skelett. | `data`: Bytes | Skelett | `IllegalArgumentException`: bei ungültigen Daten |
| `boolean equals(Object o)` | – | `o` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `SkeletonRetargeter`

```text
final class SkeletonRetargeter
```

Überträgt Clips zwischen Skeletten (`#4837`) anhand von Bone-Mapping und Referenz-Posen (Bind-Posen). Je Frame: Rotationen werden als Abweichung von der Referenz-Pose im Modellraum übertragen, die Hüftbewegung wird mit dem Beinlängenverhältnis skaliert. Anschließend folgt die Proportionskorrektur: die Füße werden per Zwei-Gelenk-IK auf die skalierte Quellbahn gesetzt (ein in der Quelle stehender Fuß steht damit auch im Ziel), die Hände auf die mit dem Armlängenverhältnis skalierte Bahn. Reichen die Zielbeine nicht, wird die Hüfte abgesenkt. Boden ist die XZ-Ebene, oben ist +Y.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkeletonRetargeter(SkeletonAsset sourceSkeleton, SkeletonAsset targetSkeleton, Map<String, String> boneMapping, String hips, List<SkeletonRetargeter.Limb> legs, List<SkeletonRetargeter.Limb> arms)` | Erstellt den Retargeter. | `sourceSkeleton`: Quellskelett (Bind-Pose = Referenz-Pose)<br>`targetSkeleton`: Zielskelett (Bind-Pose = Referenz-Pose in derselben Körperhaltung)<br>`boneMapping`: Quell-Bone → Ziel-Bone<br>`hips`: Hüft-Bone der Quelle<br>`legs`: Beine (mindestens eines)<br>`arms`: Arme | `IllegalArgumentException`: bei unbekannten oder nicht gemappten Bones |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float legRatio()` | Liefert das Beinlängenverhältnis Ziel/Quelle (zugleich Skalierung der Fortbewegung). | – | Verhältnis | – |
| `void setLimbCorrection(boolean enabled)` | Schaltet die Proportionskorrektur der Gliedmaßen ab (nur Rotationsübertragung). | `enabled`: Standard `true` | – | – |
| `ClipAsset retarget(ClipAsset clip)` | Überträgt einen Clip. | `clip`: Clip des Quellskeletts | Clip des Zielskeletts mit gleicher Frame-Zahl und -Rate | `IllegalArgumentException`: wenn die Bone-Anzahl nicht zum Quellskelett passt |
