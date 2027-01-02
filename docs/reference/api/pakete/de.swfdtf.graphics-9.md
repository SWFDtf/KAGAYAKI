# `de.swfdtf.graphics`: ObjectMotionController bis PeriodicGradientNoise3D

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ObjectMotionController`

```text
final class ObjectMotionController
```

Coordinates interactive 2D stage motion for `SceneController`-managed sprites: timed position tweens (`move` / `move_by`), cubic Bezier path tweens (`move_path`), shortest-arc rotation tweens (`rotate`), scaling tweens (`scale`), continuous WASD movement with optional acceleration/friction inertia (`wasd_init` / `wasd_stop`), lightweight 2D gravity, jump buffering, coyote-time, and solid/one-way platforms (`physics_init` / `physics_stop` / `solid_platform`), collision masks and circular/rect hitboxes, overlap phase &amp; trigger-zone callbacks, smooth camera follow, and serializable snapshot state.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SUPPORTED_EASINGS` | `Set<String>` | – | Supported easing curves for `move`, `move_path`, `rotate`, and `scale` tweens. |
| `FIXED_PHYSICS_STEP` | `double` | `0.008333333333333333` | Fixed deterministic physics substep duration (1/120 s) to prevent high-speed tunneling. |
| `COYOTE_TIME_SECONDS` | `float` | `0.1` | Coyote-time grace window after walking off a platform edge in seconds. |
| `JUMP_BUFFER_SECONDS` | `float` | `0.1` | Pre-landing jump-input buffer window in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectMotionController(Map<String, SpriteNode> activeSprites)` | Creates an `ObjectMotionController` backed by `activeSprites`. | `activeSprites`: live stage sprite lookup map owned by `SceneController` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void startMove(String tag, float x, float y, boolean relative, double durationSeconds, String easing)` | Starts an absolute or relative linear/eased position tween for `tag`. | `tag`: semantic sprite tag<br>`x`: target X position or relative delta X<br>`y`: target Y position or relative delta Y<br>`relative`: `true` for `move_by`, `false` for `move ... to`<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `void startMovePath(String tag, float x1, float y1, float x2, float y2, float x3, float y3, double durationSeconds, String easing)` | Starts a cubic Bezier path tween from the sprite's current position through `(x1, y1)` and `(x2, y2)` to `(x3, y3)`. | `tag`: semantic sprite tag<br>`x1`: control point 1 X<br>`y1`: control point 1 Y<br>`x2`: control point 2 X<br>`y2`: control point 2 Y<br>`x3`: end point X<br>`y3`: end point Y<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `void startRotate(String tag, float targetDegrees, double durationSeconds, String easing)` | Starts a shortest-arc rotation tween toward `targetDegrees`. | `tag`: semantic sprite tag<br>`targetDegrees`: target rotation in degrees<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `void startScale(String tag, float targetXZoom, float targetYZoom, double durationSeconds, String easing)` | Starts a non-uniform scale tween toward `(targetXZoom, targetYZoom)`. | `tag`: semantic sprite tag<br>`targetXZoom`: target horizontal zoom factor<br>`targetYZoom`: target vertical zoom factor<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`easing`: easing curve name | – | – |
| `boolean hasActiveTween(String tag)` | Returns whether any move, path, rotate, or scale tween is currently running for `tag`. | `tag`: sprite tag | `true` if an active tween exists for `tag` | – |
| `void enableWasd(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY, boolean normalizeDiagonal)` | Enables WASD / arrow-key movement for `tag` without inertia. | `tag`: semantic sprite tag<br>`speedPxPerSec`: movement speed in logical pixels per second<br>`minX`: optional left bound (nullable)<br>`minY`: optional top bound (nullable)<br>`maxX`: optional right bound (nullable)<br>`maxY`: optional bottom bound (nullable)<br>`normalizeDiagonal`: whether diagonal movement is scaled by `1 / sqrt(2)` | – | – |
| `void enableWasd(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY, boolean normalizeDiagonal, float friction, float acceleration)` | Enables WASD / arrow-key movement for `tag` with optional inertia, auto-flip, and dash. | `tag`: semantic sprite tag<br>`speedPxPerSec`: maximum movement speed in logical pixels per second<br>`minX`: optional left bound (nullable)<br>`minY`: optional top bound (nullable)<br>`maxX`: optional right bound (nullable)<br>`maxY`: optional bottom bound (nullable)<br>`normalizeDiagonal`: whether diagonal movement is scaled by `1 / sqrt(2)`<br>`friction`: exponential decay rate on release (`0` = instant stop)<br>`acceleration`: exponential acceleration rate when held (`0` = instant full speed) | – | – |
| `void enableWasd(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY, boolean normalizeDiagonal, float friction, float acceleration, boolean autoFlip, String dashKey)` | Enables WASD / arrow-key movement for `tag` with optional inertia, auto-flip, and dash key. | `tag`: semantic sprite tag<br>`speedPxPerSec`: maximum movement speed in logical pixels per second<br>`minX`: optional left bound (nullable)<br>`minY`: optional top bound (nullable)<br>`maxX`: optional right bound (nullable)<br>`maxY`: optional bottom bound (nullable)<br>`normalizeDiagonal`: whether diagonal movement is scaled by `1 / sqrt(2)`<br>`friction`: exponential decay rate on release (`0` = instant stop)<br>`acceleration`: exponential acceleration rate when held (`0` = instant full speed)<br>`autoFlip`: whether to mirror `xzoom` automatically along movement direction<br>`dashKey`: optional dash key identifier (nullable) | – | – |
| `void setWasdAutoFlip(String tag, boolean autoFlip)` | Configures horizontal sprite flip behavior for an existing WASD binding. | `tag`: sprite tag<br>`autoFlip`: `true` to mirror `xzoom` when walking left | – | – |
| `void configureDash(String tag, float speedMultiplier, float durationSeconds, float cooldownSeconds)` | Configures dash speed boost, burst duration, and cooldown for an existing WASD binding. | `tag`: sprite tag<br>`speedMultiplier`: speed multiplier during active dash (`>= 1`)<br>`durationSeconds`: burst duration in seconds<br>`cooldownSeconds`: cooldown duration before next dash | – | – |
| `boolean isDashing(String tag)` | Returns whether `tag` is currently inside an active dash burst. | `tag`: sprite tag | `true` while dashing | – |
| `float getDashCooldownRemaining(String tag)` | Returns remaining dash cooldown time in seconds for `tag`. | `tag`: sprite tag | remaining cooldown seconds (`0` when ready) | – |
| `void disableWasd(String tag)` | Disables WASD control for `tag`, or all sprites if `tag` is null or blank. | `tag`: target sprite tag, or null/blank to clear all WASD bindings | – | – |
| `void enablePhysics(String tag, float gravityPxPerSec2, float jumpForcePxPerSec, float groundY)` | Enables 2D gravity and jump physics for `tag`. | `tag`: semantic sprite tag<br>`gravityPxPerSec2`: downward acceleration in logical pixels/sec²<br>`jumpForcePxPerSec`: upward initial velocity when jumping from ground<br>`groundY`: Y coordinate of the floor plane in logical coordinates | – | – |
| `void disablePhysics(String tag)` | Disables 2D physics for `tag`, or all sprites if `tag` is null or blank. | `tag`: target sprite tag, or null/blank to clear all physics bodies | – | – |
| `void setCollisionMask(String tag, String layer, List<String> collidesWith)` | Registers or updates a collision layer mask for `tag`. | `tag`: sprite tag<br>`layer`: layer name this sprite belongs to<br>`collidesWith`: layer names accepted for collisions (empty matches any layer) | – | – |
| `void setCircularHitbox(String tag, float radius)` | Configures a circular collision hitbox centered on `tag`'s resolved bounds. | `tag`: sprite tag<br>`radius`: positive circle radius in logical pixels | – | – |
| `void setRectHitbox(String tag, float width, float height)` | Configures an explicit centered rectangular collision hitbox for `tag`. | `tag`: sprite tag<br>`width`: positive hitbox width<br>`height`: positive hitbox height | – | – |
| `void registerSolidPlatform(String tag, boolean oneWay)` | Marks a sprite tag as a solid or one-way collision platform for `physics_init` bodies. | `tag`: platform sprite tag<br>`oneWay`: `true` to allow upward passage from below while catching downward landings | – | – |
| `void registerCollisionTrigger(String tagA, String tagB, String targetLabel)` | Registers an AABB/hitbox collision trigger that jumps to `targetLabel` on initial overlap between `tagA` and `tagB`. | `tagA`: first sprite tag<br>`tagB`: second sprite tag<br>`targetLabel`: label to jump to on collision | – | – |
| `void registerOverlapTrigger(String tagA, String tagB, String phase, String targetLabel)` | Registers an overlap phase callback (`enter`, `stay`, or `exit`) between two sprites. | `tagA`: first sprite tag<br>`tagB`: second sprite tag<br>`phase`: overlap phase (`"enter"`, `"stay"`, or `"exit"`)<br>`targetLabel`: subroutine label to invoke | – | – |
| `void registerTriggerZone(String zoneId, float x, float y, float width, float height, boolean callAction, String targetLabel)` | Registers a rectangular trigger zone invoking or jumping to `targetLabel` on rising-edge entry. | `zoneId`: unique trigger zone ID<br>`x`: zone left X<br>`y`: zone top Y<br>`width`: zone width<br>`height`: zone height<br>`callAction`: `true` to invoke as subroutine `call`, `false` for `jump`<br>`targetLabel`: target label name | – | – |
| `void enableCameraFollow(String targetTag, float smoothFactor)` | Enables smooth camera tracking focused on `targetTag`. | `targetTag`: sprite tag to track<br>`smoothFactor`: smoothing rate (`>= 0`; negative values clamped cleanly to `0`) | – | – |
| `void disableCameraFollow()` | Disables active camera follow tracking and resets offsets to zero. | – | – | – |
| `void setCameraClamp(float minX, float minY, float maxX, float maxY)` | Clamps tracked camera viewport offsets within `[minX, maxX]` and `[minY, maxY]`. | `minX`: minimum camera X offset<br>`minY`: minimum camera Y offset<br>`maxX`: maximum camera X offset<br>`maxY`: maximum camera Y offset | – | – |
| `void clearCameraClamp()` | Clears active camera viewport clamp bounds. | – | – | – |
| `void setTimeScale(float timeScale)` | Sets time dilation scale applied to tweens, WASD, physics, patrols, and timers (`1.0f` = real-time). | `timeScale`: time multiplier (`>= 0.0f`) | – | – |
| `float getTimeScale()` | Returns the current motion/physics time scale multiplier. | – | current time scale multiplier | – |
| `void setLogicalViewport(float width, float height)` | Sets logical viewport dimensions used by `startRelativeViewportMove`. | `width`: logical viewport width<br>`height`: logical viewport height | – | – |
| `void startRelativeViewportMove(String tag, float relX, float relY, double durationSeconds, String easing)` | Starts a move tween targeting normalized viewport coordinates `(relX, relY)` in `[0, 1]`. | `tag`: sprite tag<br>`relX`: normalized horizontal viewport fraction<br>`relY`: normalized vertical viewport fraction<br>`durationSeconds`: duration in seconds<br>`easing`: easing curve name | – | – |
| `void startPatrol(String tag, float x1, float y1, float x2, float y2, float speedPxPerSec, boolean pingPong)` | Starts automated waypoint patrol between `(x1, y1)` and `(x2, y2)`. | `tag`: sprite tag<br>`x1`: start X<br>`y1`: start Y<br>`x2`: end X<br>`y2`: end Y<br>`speedPxPerSec`: travel speed in pixels/sec<br>`pingPong`: `true` to bounce back and forth, `false` to loop | – | – |
| `void stopPatrol(String tag)` | Stops active patrol behavior for `tag`. | `tag`: sprite tag | – | – |
| `void startFollow(String tag, String targetTag, float speedPxPerSec, float stopRadius, float resumeRadius)` | Starts pursuit/follow AI moving `tag` toward `targetTag` with distance hysteresis. | `tag`: follower sprite tag<br>`targetTag`: target sprite tag<br>`speedPxPerSec`: movement speed in pixels/sec<br>`stopRadius`: radius at which pursuit halts<br>`resumeRadius`: radius at which pursuit resumes (`>= stopRadius`) | – | – |
| `void stopFollow(String tag)` | Stops follow AI for `tag`. | `tag`: sprite tag | – | – |
| `void registerInteractTrigger(String targetTag, float maxDistancePx, String targetLabel, boolean callAction)` | Registers a proximity interaction trigger activated by `E`/`Enter` within `maxDistancePx`. | `targetTag`: target sprite tag<br>`maxDistancePx`: maximum Euclidean distance from active player sprite<br>`targetLabel`: label to jump or call when interacted<br>`callAction`: `true` for `call`, `false` for `jump` | – | – |
| `void registerAnimState(String tag, String idleAttr, String walkAttr, String jumpAttr)` | Registers automatic `idle`/`walk`/`jump` sprite state mapping for `tag`. | `tag`: sprite tag<br>`idleAttr`: attribute name while stationary<br>`walkAttr`: attribute name while moving horizontally<br>`jumpAttr`: attribute name while airborne | – | – |
| `void clearAnimState(String tag)` | Clears automatic animation state mapping for `tag`. | `tag`: sprite tag | – | – |
| `Optional<String> getCurrentAnimState(String tag)` | Returns the current resolved animation state attribute name for `tag`, if tracked. | `tag`: sprite tag | optional current animation state name | – |
| `void setAnimStateListener(BiConsumer<String, String> listener)` | Sets a listener invoked whenever a tracked sprite's animation state changes. | `listener`: consumer receiving `(spriteTag, attrName)` | – | – |
| `void addWallCollider(String id, float x, float y, float width, float height)` | Adds a solid rectangular wall collider that blocks WASD movement with axis sliding. | `id`: collider identifier<br>`x`: left X coordinate<br>`y`: top Y coordinate<br>`width`: collider width<br>`height`: collider height | – | – |
| `void addCompoundCollider(String id, List<Rect2f> boxes)` | Adds a multi-box compound collider blocking WASD movement across all component rectangles. | `id`: collider identifier<br>`boxes`: non-empty list of collider rectangles | – | – |
| `void removeCollider(String id)` | Removes a wall or compound collider by `id`. | `id`: collider identifier | – | – |
| `void applyKnockback(String tag, float vx, float vy, float invulnerabilitySec, float frictionDecel)` | Applies a decaying knockback impulse and temporary invulnerability window to `tag`. | `tag`: sprite tag<br>`vx`: initial horizontal velocity<br>`vy`: initial vertical velocity<br>`invulnerabilitySec`: invulnerability window duration in seconds<br>`frictionDecel`: exponential decay rate | – | – |
| `boolean isInvulnerable(String tag)` | Returns whether `tag` is currently inside a knockback invulnerability window. | `tag`: sprite tag | `true` if invulnerable | – |
| `void applyImpulse(String tag, float vx, float vy)` | Applies an instantaneous velocity impulse to `tag` (e.g. jump pad or catapult). | `tag`: sprite tag<br>`vx`: horizontal velocity delta in pixels/sec<br>`vy`: vertical velocity delta in pixels/sec (negative launches upward) | – | – |
| `void addClimbZone(String id, float x, float y, float width, float height)` | Registers a rectangular climbing zone suspending gravity and enabling W/S vertical climb. | `id`: climb zone identifier<br>`x`: left X<br>`y`: top Y<br>`width`: width<br>`height`: height | – | – |
| `void registerMovingPlatform(String tag, float x1, float y1, float x2, float y2, float speedPxPerSec, boolean oneWay)` | Registers a moving platform oscillating along `(x1, y1) <-> (x2, y2)` and carrying riders. | `tag`: platform sprite tag<br>`x1`: start X<br>`y1`: start Y<br>`x2`: end X<br>`y2`: end Y<br>`speedPxPerSec`: speed in pixels/sec<br>`oneWay`: whether platform allows upward passage from below | – | – |
| `void registerAttract(String tag, String targetTag, float radiusPx, float speedPxPerSec)` | Registers magnetic pickup attraction pulling `tag` toward `targetTag` inside `radiusPx`. | `tag`: pickup sprite tag<br>`targetTag`: magnet target tag<br>`radiusPx`: activation radius in pixels<br>`speedPxPerSec`: pull speed in pixels/sec | – | – |
| `void registerTweenEndTrigger(String tag, String targetLabel, boolean callAction)` | Registers an automatic jump or subroutine call executed when `tag`'s tween finishes. | `tag`: sprite tag<br>`targetLabel`: label to jump or call<br>`callAction`: `true` for subroutine `call`, `false` for `jump` | – | – |
| `void attachChild(String childTag, String parentTag, float offsetX, float offsetY)` | Attaches `childTag` to `parentTag` so its position and rotation follow automatically. | `childTag`: child sprite tag<br>`parentTag`: parent sprite tag<br>`offsetX`: local X offset relative to parent<br>`offsetY`: local Y offset relative to parent | – | – |
| `void detachChild(String childTag)` | Detaches a previously attached child sprite. | `childTag`: child sprite tag | – | – |
| `void enablePointClick(String tag, float speedPxPerSec, Float minX, Float minY, Float maxX, Float maxY)` | Enables point-and-click stage movement for `tag`. | `tag`: sprite tag<br>`speedPxPerSec`: walking speed in pixels/sec<br>`minX`: optional left bound<br>`minY`: optional top bound<br>`maxX`: optional right bound<br>`maxY`: optional bottom bound | – | – |
| `boolean handleStageClick(float stageX, float stageY)` | Handles a stage click at `(stageX, stageY)` by starting `MoveTween`s for all enabled `point_click_init` bindings. | `stageX`: target logical X coordinate<br>`stageY`: target logical Y coordinate | `true` if at least one sprite started moving | – |
| `void addSurfaceFrictionZone(String id, float x, float y, float width, float height, float frictionFactor)` | Registers a surface friction zone multiplying WASD acceleration and friction inside the rectangle. | `id`: zone ID<br>`x`: left X<br>`y`: top Y<br>`width`: width<br>`height`: height<br>`frictionFactor`: multiplier (`< 1.0` = slippery ice, `> 1.0` = sticky mud) | – | – |
| `void removeAllBindingsForTag(String tag)` | Removes all motion, physics, AI, trigger, and attachment bindings referencing `tag`. | `tag`: sprite tag to purge | – | – |
| `void setCollisionJumpListener(Consumer<String> listener)` | Sets the listener notified with the destination label name whenever an `on_collide` or jump `trigger_zone` fires. | `listener`: callback receiving the target label name (nullable) | – | – |
| `void setSubroutineCallListener(Consumer<String> listener)` | Sets the listener notified with the subroutine label name for `on_overlap` or `trigger_zone call`. | `listener`: callback receiving the subroutine label name (nullable) | – | – |
| `void setTweenCompleteListener(Consumer<String> listener)` | Sets the listener notified with the sprite tag whenever a motion tween completes. | `listener`: callback receiving completed sprite tag (nullable) | – | – |
| `void clearAll()` | Clears all active tweens, bindings, physics bodies, triggers, masks, hitboxes, and camera follow state. | – | – | – |
| `ObjectMotionController.MotionSnapshot snapshotState()` | Captures a serializable `MotionSnapshot` of active WASD/physics/trigger/platform/camera state. | – | immutable motion snapshot | – |
| `void restoreState(ObjectMotionController.MotionSnapshot snapshot)` | Restores all WASD, physics, collision, platform, hitbox, zone, and camera follow state from `snapshot`. Passing `null` clears all motion state cleanly (e.g., for legacy saves). | `snapshot`: saved motion snapshot (nullable) | – | – |
| `List<String> update(double dt, ObjectMotionController.MotionInput input)` | Advances tweens, WASD input movement, 2D physics (with fixed-timestep substepping), AI behaviors, camera follow/clamp, and collision/zone triggers by `dt` seconds. | `dt`: frame delta in seconds<br>`input`: frame motion input (defaults to `MotionInput#NONE` if null) | immutable list of target label names triggered by new collisions this step | – |
| `Rect2f resolveDebugHitbox(String tag, SpriteNode sprite)` | Resolves the effective debug hitbox rectangle for `tag`/`sprite` (for debug overlays). | `tag`: sprite tag<br>`sprite`: active sprite node | axis-aligned bounding box representing its active hitbox | – |
| `Map<String, Rect2f> getTriggerZoneRects()` | Returns an immutable map of registered trigger zone rectangles keyed by zone ID. | – | map of trigger zone rectangles by ID | – |
| `boolean isCameraFollowActive()` | Returns whether camera follow tracking is currently enabled. | – | `true` if camera follow is active | – |
| `float getCameraOffsetX()` | Returns the current horizontal camera offset in logical pixels. | – | horizontal camera offset | – |
| `float getCameraOffsetY()` | Returns the current vertical camera offset in logical pixels. | – | vertical camera offset | – |
| `boolean hasActiveWasd()` | Returns whether any WASD movement binding is active. | – | `true` if at least one WASD movement binding is currently active | – |
| `boolean hasActivePhysics()` | Returns whether any 2D physics body is active. | – | `true` if at least one 2D physics body is currently active | – |
| `Set<String> getActiveWasdTags()` | Returns an immutable set of sprite tags bound to WASD control. | – | immutable set of sprite tags currently bound to WASD control | – |
| `Set<String> getActivePhysicsTags()` | Returns an immutable set of sprite tags driven by 2D physics. | – | immutable set of sprite tags currently driven by 2D physics | – |
| `int getActiveTweenCount()` | Returns the number of active movement, rotation, and scale tweens. | – | number of currently running motion tweens | – |
| `int getCollisionTriggerCount()` | Returns the number of registered collision triggers. | – | number of registered collision triggers | – |
| `boolean isGrounded(String tag)` | Returns whether the physics body attached to `tag` is currently resting on ground or a platform. | `tag`: semantic sprite tag | `true` if grounded, `false` otherwise or if no physics body is attached | – |
| `String getPrimaryWasdTag()` | Returns the first active WASD-controlled sprite tag, or `null` if none is bound. | – | active WASD sprite tag or `null` | – |
| `List<String> getInteractivePartnersFor(String spriteTag)` | Returns all distinct partner sprite tags linked to `spriteTag` via `on_collide` or `on_overlap` triggers. | `spriteTag`: query sprite tag (nullable) | immutable list of interactive partner tags | – |

## `ObjectMotionController.MotionInput`

```text
static final record ObjectMotionController.MotionInput
```

Frame-level directional, analog, jump, dash, and interact input passed to `update(double, MotionInput)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `up` | `boolean` | whether upward input (W / ArrowUp) is held |
| `down` | `boolean` | whether downward input (S / ArrowDown) is held |
| `left` | `boolean` | whether leftward input (A / ArrowLeft) is held |
| `right` | `boolean` | whether rightward input (D / ArrowRight) is held |
| `jumpPressed` | `boolean` | whether jump (Space / W) transitioned down this frame |
| `analogX` | `float` | normalized analog stick horizontal deflection in `[-1, 1]` |
| `analogY` | `float` | normalized analog stick vertical deflection in `[-1, 1]` |
| `dashPressed` | `boolean` | whether dash transitioned down this frame |
| `interactPressed` | `boolean` | whether interact (E / Enter) transitioned down this frame |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `ObjectMotionController.MotionInput` | – | Neutral zero-input state used when no hardware input is sampled. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionInput(boolean up, boolean down, boolean left, boolean right, boolean jumpPressed)` | Backwards-compatible 5-argument digital-only constructor. | `up`: whether upward input is held<br>`down`: whether downward input is held<br>`left`: whether leftward input is held<br>`right`: whether rightward input is held<br>`jumpPressed`: whether jump transitioned down this frame | – |
| `MotionInput(boolean up, boolean down, boolean left, boolean right, boolean jumpPressed, float analogX, float analogY, boolean dashPressed, boolean interactPressed)` | – | `up`<br>`down`<br>`left`<br>`right`<br>`jumpPressed`<br>`analogX`<br>`analogY`<br>`dashPressed`<br>`interactPressed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean up()` | – | – | – | – |
| `boolean down()` | – | – | – | – |
| `boolean left()` | – | – | – | – |
| `boolean right()` | – | – | – | – |
| `boolean jumpPressed()` | – | – | – | – |
| `float analogX()` | – | – | – | – |
| `float analogY()` | – | – | – | – |
| `boolean dashPressed()` | – | – | – | – |
| `boolean interactPressed()` | – | – | – | – |

## `ObjectMotionController.MotionSnapshot`

```text
static final record ObjectMotionController.MotionSnapshot
```

Immutable serializable snapshot of all active motion, physics, collision, and camera state.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `wasdBindings` | `List<ObjectMotionController.SavedWasdBinding>` | active WASD bindings |
| `physicsBodies` | `List<ObjectMotionController.SavedPhysicsBody>` | active physics bodies |
| `collisionTriggers` | `List<ObjectMotionController.SavedCollisionTrigger>` | registered collision triggers |
| `overlapTriggers` | `List<ObjectMotionController.SavedOverlapTrigger>` | registered overlap phase triggers |
| `solidPlatforms` | `List<ObjectMotionController.SavedSolidPlatform>` | registered solid platforms |
| `triggerZones` | `List<ObjectMotionController.SavedTriggerZone>` | registered trigger zones |
| `collisionMasks` | `List<ObjectMotionController.SavedCollisionMask>` | configured collision masks |
| `hitboxes` | `List<ObjectMotionController.SavedHitbox>` | configured custom hitboxes |
| `follows` | `List<ObjectMotionController.SavedFollow>` | running follow pursuits |
| `cameraFollowTag` | `String` | camera follow target tag (nullable) |
| `cameraSmooth` | `float` | camera smooth rate |
| `cameraOffsetX` | `float` | current camera offset X |
| `cameraOffsetY` | `float` | current camera offset Y |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionSnapshot(List<ObjectMotionController.SavedWasdBinding> wasdBindings, List<ObjectMotionController.SavedPhysicsBody> physicsBodies, List<ObjectMotionController.SavedCollisionTrigger> collisionTriggers, List<ObjectMotionController.SavedOverlapTrigger> overlapTriggers, List<ObjectMotionController.SavedSolidPlatform> solidPlatforms, List<ObjectMotionController.SavedTriggerZone> triggerZones, List<ObjectMotionController.SavedCollisionMask> collisionMasks, List<ObjectMotionController.SavedHitbox> hitboxes, List<ObjectMotionController.SavedFollow> follows, String cameraFollowTag, float cameraSmooth, float cameraOffsetX, float cameraOffsetY)` | Normalizes null lists to empty immutable lists. | `wasdBindings`<br>`physicsBodies`<br>`collisionTriggers`<br>`overlapTriggers`<br>`solidPlatforms`<br>`triggerZones`<br>`collisionMasks`<br>`hitboxes`<br>`follows`<br>`cameraFollowTag`<br>`cameraSmooth`<br>`cameraOffsetX`<br>`cameraOffsetY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<ObjectMotionController.SavedWasdBinding> wasdBindings()` | – | – | – | – |
| `List<ObjectMotionController.SavedPhysicsBody> physicsBodies()` | – | – | – | – |
| `List<ObjectMotionController.SavedCollisionTrigger> collisionTriggers()` | – | – | – | – |
| `List<ObjectMotionController.SavedOverlapTrigger> overlapTriggers()` | – | – | – | – |
| `List<ObjectMotionController.SavedSolidPlatform> solidPlatforms()` | – | – | – | – |
| `List<ObjectMotionController.SavedTriggerZone> triggerZones()` | – | – | – | – |
| `List<ObjectMotionController.SavedCollisionMask> collisionMasks()` | – | – | – | – |
| `List<ObjectMotionController.SavedHitbox> hitboxes()` | – | – | – | – |
| `List<ObjectMotionController.SavedFollow> follows()` | – | – | – | – |
| `String cameraFollowTag()` | – | – | – | – |
| `float cameraSmooth()` | – | – | – | – |
| `float cameraOffsetX()` | – | – | – | – |
| `float cameraOffsetY()` | – | – | – | – |

## `ObjectMotionController.SavedCollisionMask`

```text
static final record ObjectMotionController.SavedCollisionMask
```

Serializable snapshot of a collision mask configuration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `layer` | `String` | own collision layer |
| `collidesWith` | `List<String>` | accepted target layers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedCollisionMask(String tag, String layer, List<String> collidesWith)` | Copies mask targets defensively. | `tag`<br>`layer`<br>`collidesWith` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String layer()` | – | – | – | – |
| `List<String> collidesWith()` | – | – | – | – |

## `ObjectMotionController.SavedCollisionTrigger`

```text
static final record ObjectMotionController.SavedCollisionTrigger
```

Serializable snapshot of an `on_collide` trigger.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tagA` | `String` | first tag |
| `tagB` | `String` | second tag |
| `targetLabel` | `String` | jump label |
| `wasOverlapping` | `boolean` | previous overlap state |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedCollisionTrigger(String tagA, String tagB, String targetLabel, boolean wasOverlapping)` | – | `tagA`<br>`tagB`<br>`targetLabel`<br>`wasOverlapping` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tagA()` | – | – | – | – |
| `String tagB()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean wasOverlapping()` | – | – | – | – |

## `ObjectMotionController.SavedFollow`

```text
static final record ObjectMotionController.SavedFollow
```

Serializable snapshot of a running `follow` pursuit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | follower sprite tag |
| `targetTag` | `String` | target sprite tag |
| `speedPxPerSec` | `float` | movement speed in pixels/sec |
| `stopRadius` | `float` | radius at which pursuit halts |
| `resumeRadius` | `float` | radius at which pursuit resumes |
| `moving` | `boolean` | whether the follower is currently moving |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedFollow(String tag, String targetTag, float speedPxPerSec, float stopRadius, float resumeRadius, boolean moving)` | – | `tag`<br>`targetTag`<br>`speedPxPerSec`<br>`stopRadius`<br>`resumeRadius`<br>`moving` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String targetTag()` | – | – | – | – |
| `float speedPxPerSec()` | – | – | – | – |
| `float stopRadius()` | – | – | – | – |
| `float resumeRadius()` | – | – | – | – |
| `boolean moving()` | – | – | – | – |

## `ObjectMotionController.SavedHitbox`

```text
static final record ObjectMotionController.SavedHitbox
```

Serializable snapshot of a custom hitbox shape.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `shape` | `String` | `"circle"` or `"rect"` |
| `param1` | `float` | radius or width |
| `param2` | `float` | zero or height |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedHitbox(String tag, String shape, float param1, float param2)` | – | `tag`<br>`shape`<br>`param1`<br>`param2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `String shape()` | – | – | – | – |
| `float param1()` | – | – | – | – |
| `float param2()` | – | – | – | – |

## `ObjectMotionController.SavedOverlapTrigger`

```text
static final record ObjectMotionController.SavedOverlapTrigger
```

Serializable snapshot of an `on_overlap` trigger.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tagA` | `String` | first tag |
| `tagB` | `String` | second tag |
| `phase` | `String` | overlap phase (`enter`, `stay`, `exit`) |
| `targetLabel` | `String` | subroutine label |
| `wasOverlapping` | `boolean` | previous overlap state |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedOverlapTrigger(String tagA, String tagB, String phase, String targetLabel, boolean wasOverlapping)` | – | `tagA`<br>`tagB`<br>`phase`<br>`targetLabel`<br>`wasOverlapping` | – |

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
| `boolean wasOverlapping()` | – | – | – | – |

## `ObjectMotionController.SavedPhysicsBody`

```text
static final record ObjectMotionController.SavedPhysicsBody
```

Serializable snapshot of a 2D physics body for save/load persistence.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `gravityPxPerSec2` | `float` | gravity acceleration |
| `jumpForcePxPerSec` | `float` | jump velocity |
| `groundY` | `float` | ground plane Y |
| `velocityY` | `float` | current vertical velocity |
| `grounded` | `boolean` | whether currently grounded |
| `coyoteTimer` | `float` | remaining coyote-time window |
| `jumpBufferTimer` | `float` | remaining jump-buffer window |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedPhysicsBody(String tag, float gravityPxPerSec2, float jumpForcePxPerSec, float groundY, float velocityY, boolean grounded, float coyoteTimer, float jumpBufferTimer)` | – | `tag`<br>`gravityPxPerSec2`<br>`jumpForcePxPerSec`<br>`groundY`<br>`velocityY`<br>`grounded`<br>`coyoteTimer`<br>`jumpBufferTimer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float gravityPxPerSec2()` | – | – | – | – |
| `float jumpForcePxPerSec()` | – | – | – | – |
| `float groundY()` | – | – | – | – |
| `float velocityY()` | – | – | – | – |
| `boolean grounded()` | – | – | – | – |
| `float coyoteTimer()` | – | – | – | – |
| `float jumpBufferTimer()` | – | – | – | – |

## `ObjectMotionController.SavedSolidPlatform`

```text
static final record ObjectMotionController.SavedSolidPlatform
```

Serializable snapshot of a `solid_platform` registration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | platform sprite tag |
| `oneWay` | `boolean` | whether platform is one-way from below |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedSolidPlatform(String tag, boolean oneWay)` | – | `tag`<br>`oneWay` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `boolean oneWay()` | – | – | – | – |

## `ObjectMotionController.SavedTriggerZone`

```text
static final record ObjectMotionController.SavedTriggerZone
```

Serializable snapshot of a `trigger_zone` registration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zoneId` | `String` | zone ID |
| `x` | `float` | zone X |
| `y` | `float` | zone Y |
| `width` | `float` | zone width |
| `height` | `float` | zone height |
| `callAction` | `boolean` | `true` for `call`, `false` for `jump` |
| `targetLabel` | `String` | target label |
| `wasInside` | `boolean` | previous entry state |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedTriggerZone(String zoneId, float x, float y, float width, float height, boolean callAction, String targetLabel, boolean wasInside)` | – | `zoneId`<br>`x`<br>`y`<br>`width`<br>`height`<br>`callAction`<br>`targetLabel`<br>`wasInside` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String zoneId()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float width()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `boolean callAction()` | – | – | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean wasInside()` | – | – | – | – |

## `ObjectMotionController.SavedWasdBinding`

```text
static final record ObjectMotionController.SavedWasdBinding
```

Serializable snapshot of a WASD binding for save/load persistence.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite tag |
| `speedPxPerSec` | `float` | speed in pixels/sec |
| `minX` | `float` | left clamp |
| `minY` | `float` | top clamp |
| `maxX` | `float` | right clamp |
| `maxY` | `float` | bottom clamp |
| `hasBounds` | `boolean` | whether clamping bounds are active |
| `normalizeDiagonal` | `boolean` | whether diagonals are normalized |
| `friction` | `float` | release damping rate |
| `acceleration` | `float` | acceleration ramp rate |
| `velX` | `float` | current horizontal velocity |
| `velY` | `float` | current vertical velocity |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedWasdBinding(String tag, float speedPxPerSec, float minX, float minY, float maxX, float maxY, boolean hasBounds, boolean normalizeDiagonal, float friction, float acceleration, float velX, float velY)` | – | `tag`<br>`speedPxPerSec`<br>`minX`<br>`minY`<br>`maxX`<br>`maxY`<br>`hasBounds`<br>`normalizeDiagonal`<br>`friction`<br>`acceleration`<br>`velX`<br>`velY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float speedPxPerSec()` | – | – | – | – |
| `float minX()` | – | – | – | – |
| `float minY()` | – | – | – | – |
| `float maxX()` | – | – | – | – |
| `float maxY()` | – | – | – | – |
| `boolean hasBounds()` | – | – | – | – |
| `boolean normalizeDiagonal()` | – | – | – | – |
| `float friction()` | – | – | – | – |
| `float acceleration()` | – | – | – | – |
| `float velX()` | – | – | – | – |
| `float velY()` | – | – | – | – |

## `ObliqueNearPlane`

```text
final class ObliqueNearPlane
```

Schräge Nahebene nach Lengyel (Oblique View Frustum) für Portal-Fenster (Kapitel 4, `#1795`). Ersetzt die Nahebene einer Projektion durch eine beliebige Ebene im Kameraraum. Punkte mit `C · p > 0` bleiben sichtbar, Punkte mit `C · p < 0` werden verworfen. Dadurch schneidet die Portalebene nichts vor dem Portal ab, und Geometrie hinter dem Portal bleibt vollständig. Nur die dritte Zeile der Projektion ändert sich. Die Rechnung folgt Lengyel: `q = P^-1 (sgn Cx, sgn Cy, 1, 1)` im Kameraraum, `c = 2 C / (C · q)`, neue dritte Zeile `c - Zeile4`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Matrix4f apply(Matrix4f projection, Vector4f clipPlane)` | Berechnet die schräge Projektion. | `projection`: Projektionsmatrix (Kamera zu Clip), darf nicht verändert werden<br>`clipPlane`: Ebene im Kameraraum als `(nx, ny, nz, d)`, sichtbar wo `n · p + d >= 0` | neue Projektionsmatrix mit angepasster Nahebene | `IllegalArgumentException`: wenn die Kamera nahezu auf der Ebene liegt oder die Projektion ungültig ist |

## `OffMeshLink2D`

```text
final record OffMeshLink2D
```

Gerichtete Spezialkante eines NavMeshs (`#1141`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startX` | `double` | Absprung X |
| `startY` | `double` | Absprung Y |
| `endX` | `double` | Landung X |
| `endY` | `double` | Landung Y |
| `state` | `OffMeshLink2D.State` | Bewegungs-State, der beim Erreichen des Startpunkts gilt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffMeshLink2D(double startX, double startY, double endX, double endY, OffMeshLink2D.State state)` | – | `startX`<br>`startY`<br>`endX`<br>`endY`<br>`state` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double cost()` | Wegkosten. | – | Länge, beim Teleport `0` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double startX()` | – | – | – | – |
| `double startY()` | – | – | – | – |
| `double endX()` | – | – | – | – |
| `double endY()` | – | – | – | – |
| `OffMeshLink2D.State state()` | – | – | – | – |

## `OffMeshLink2D.State`

```text
static final enum OffMeshLink2D.State
```

Bewegungs-States.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WALK` | Normales Gehen. |
| `JUMP` | Sprung. |
| `CLIMB` | Leiter. |
| `TELEPORT` | Teleport (ohne Laufweg). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OffMeshLink2D.State[] values()` | – | – | – | – |
| `static OffMeshLink2D.State valueOf(String name)` | – | `name` | – | – |

## `OffMeshNavigator2D`

```text
final class OffMeshNavigator2D
```

Routenplanung über ein `NavMesh2D` mit `OffMeshLink2D`-Kanten (`#1141`): Dijkstra über Start, Linkenden und Ziel; die Teilstücke dazwischen liefert der Funnel-Pfad des Meshs. Der `Agent` folgt der Route und schaltet am Linkanfang selbsttätig in dessen Bewegungs-State.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffMeshNavigator2D(NavMesh2D mesh)` | Erzeugt den Navigator. | `mesh`: begehbare Fläche | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addLink(OffMeshLink2D link)` | Fügt eine gerichtete Kante hinzu. | `link`: Kante, beide Enden auf dem Mesh | – | `IllegalArgumentException`: wenn ein Ende außerhalb liegt |
| `List<OffMeshNavigator2D.Waypoint> plan(double sx, double sy, double gx, double gy)` | Plant die kürzeste Route. | `sx`: Start X<br>`sy`: Start Y<br>`gx`: Ziel X<br>`gy`: Ziel Y | Wegpunkte ohne den Start, leer wenn unerreichbar | – |

## `OffMeshNavigator2D.Agent`

```text
static final class OffMeshNavigator2D.Agent
```

Wegfolger mit automatischem State-Wechsel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Agent(double x, double y, List<OffMeshNavigator2D.Waypoint> route)` | Erzeugt einen Folger. | `x`: Start X<br>`y`: Start Y<br>`route`: Route aus `OffMeshNavigator2D#plan` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advance(double distance)` | Bewegt den Agenten. | `distance`: zurücklegbare Strecke | – | – |
| `OffMeshLink2D.State state()` | Aktueller Bewegungs-State. | – | State | – |
| `double x()` | Position X. | – | X | – |
| `double y()` | Position Y. | – | Y | – |
| `boolean arrived()` | Ziel erreicht? | – | `true` am Routenende | – |

## `OffMeshNavigator2D.Waypoint`

```text
static final record OffMeshNavigator2D.Waypoint
```

Wegpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X |
| `y` | `double` | Y |
| `state` | `OffMeshLink2D.State` | State für die Bewegung zu diesem Punkt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Waypoint(double x, double y, OffMeshLink2D.State state)` | – | `x`<br>`y`<br>`state` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `OffMeshLink2D.State state()` | – | – | – | – |

## `OffsetSpline2D`

```text
final class OffsetSpline2D
```

Parallele Offset-Kurven zu dicht abgetasteten Splines mit Entfernung von Spitzen und Schleifen (`#1134`). Konvexe Ecken werden rund verbunden. Selbstschnitte des Roh-Offsets werden aufgetrennt und alle Teilstücke verworfen, die näher als `|d|` an der Mittellinie liegen. Positives `d` liegt links der Durchlaufrichtung im mathematischen Koordinatensystem; geschlossene Schleifen werden vorher gegen den Uhrzeigersinn orientiert, sodass dort positives `d` nach innen zeigt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<double[]> normalizeLoop(double[] loop)` | Normalisiert eine geschlossene Schleife: ohne doppelte Punkte, gegen den Uhrzeigersinn. | `loop`: Koordinaten `x0, y0, …` | Punkte als `{x, y}` ohne wiederholten Schlusspunkt | – |
| `static List<List<double[]>> offset(double[] center, double d, boolean closed)` | Berechnet die Parallelkurve. | `center`: Mittellinie `x0, y0, …`<br>`d`: vorzeichenbehafteter Normalabstand<br>`closed`: `true` für eine geschlossene Schleife | zusammenhängende Streckenzüge; geschlossene enden auf ihrem Startpunkt | – |
| `static double distance(double[] p, List<double[]> line)` | Kleinster Abstand eines Punktes zu einem Streckenzug. | `p`: Punkt `{x, y}`<br>`line`: Streckenzug | Abstand | – |

## `OpenTypeFontBuilder`

```text
final class OpenTypeFontBuilder
```

Deterministischer Schreiber für TrueType-Schriften mit `glyf`-Umrissen und optionalen `GDEF`/`GSUB`/`GPOS`-Tabellen. Dient als prozedurale Testfont-Quelle (kein Font-Download nötig) für Shaping (`#2622`), MSDF (`#2625`) und Subsetting (`#2626`). `assemble(Map)` wird zusätzlich vom `FontSubsetterService` genutzt, um Tabellen zu einer gültigen `sfnt`-Datei mit Prüfsummen zusammenzufügen. Zeitstempel in `head` sind 0, damit identische Eingaben bitidentische Dateien ergeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpenTypeFontBuilder(String familyName, int unitsPerEm, int ascender, int descender)` | Erzeugt einen Builder; Glyphe 0 (`.notdef`) wird als Rechteckrahmen angelegt. | `familyName`: Familienname für die `name`-Tabelle<br>`unitsPerEm`: Einheiten pro Em (16–16384)<br>`ascender`: Ascender in Font-Einheiten<br>`descender`: Descender in Font-Einheiten (negativ) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addGlyph(String name, int advanceWidth, List<OpenTypeFontFile.Contour> contours)` | Fügt eine Glyphe hinzu. | `name`: Glyphname (nur informativ)<br>`advanceWidth`: Vorschubbreite<br>`contours`: Konturen (leer für Leerglyphen) | neue Glyph-ID | – |
| `OpenTypeFontBuilder mapCodepoint(int codepoint, int glyphId)` | Ordnet einem Codepoint eine Glyphe zu. | `codepoint`: Unicode-Codepoint<br>`glyphId`: Glyph-ID | dieser Builder | – |
| `OpenTypeFontBuilder markGlyph(int glyphId)` | Markiert eine Glyphe in `GDEF` als Mark (Klasse 3). | `glyphId`: Glyph-ID | dieser Builder | – |
| `OpenTypeFontBuilder addSingleSubstitution(String script, String feature, int from, int to)` | Fügt eine Single-Substitution (GSUB 1) zum Lookup von Skript/Feature hinzu. | `script`: Skript-Tag<br>`feature`: Feature-Tag<br>`from`: Eingabeglyphe<br>`to`: Ersatzglyphe | dieser Builder | – |
| `OpenTypeFontBuilder addLigature(String script, String feature, int ligature, int... components)` | Fügt eine Ligatur (GSUB 4) hinzu; längere Ligaturen werden vor kürzeren geprüft. | `script`: Skript-Tag<br>`feature`: Feature-Tag<br>`ligature`: Ergebnisglyphe<br>`components`: Komponenten (mindestens zwei) | dieser Builder | – |
| `OpenTypeFontBuilder addPairAdjustment(String script, String feature, int left, int right, int xAdvance)` | Fügt eine Paar-Anpassung (GPOS 2, Format 1, XAdvance der ersten Glyphe) hinzu. | `script`: Skript-Tag<br>`feature`: Feature-Tag (typisch `kern`)<br>`left`: erste Glyphe<br>`right`: zweite Glyphe<br>`xAdvance`: Anpassung in Font-Einheiten | dieser Builder | – |
| `OpenTypeFontBuilder addMarkToBase(String script, String feature, int base, OpenTypeFontFile.Anchor baseAnchor, int mark, OpenTypeFontFile.Anchor markAnchor)` | Fügt eine Mark-to-Base-Verankerung (GPOS 4, eine Mark-Klasse) hinzu. | `script`: Skript-Tag<br>`feature`: Feature-Tag (typisch `mark`, `abvm`, `blwm`)<br>`base`: Basisglyphe<br>`baseAnchor`: Anker an der Basis<br>`mark`: Markglyphe<br>`markAnchor`: Anker an der Mark | dieser Builder | – |
| `int glyphCount()` | Liefert die aktuelle Glyphenanzahl. | – | Anzahl Glyphen | – |
| `static OpenTypeFontFile.Contour rectangle(int x0, int y0, int x1, int y1)` | Erzeugt eine gefüllte rechteckige Kontur; die Punkte laufen wie bei TrueType-Außenkonturen im Uhrzeigersinn (y nach oben). | `x0`: linke Kante<br>`y0`: untere Kante<br>`x1`: rechte Kante<br>`y1`: obere Kante | Kontur | – |
| `static OpenTypeFontFile.Contour ellipse(int cx, int cy, int rx, int ry)` | Erzeugt eine geschlossene quadratische Kreis-/Ellipsenkontur aus acht Segmenten (im Uhrzeigersinn). | `cx`: Mittelpunkt x<br>`cy`: Mittelpunkt y<br>`rx`: Radius x<br>`ry`: Radius y | Kontur | – |
| `OpenTypeFontBuilder setVerticalMetrics(int glyphId, int advanceHeight, int topSideBearing)` | Setzt vertikale Metriken einer Glyphe (`vmtx`); die Tabellen `vhea`/`vmtx` werden dann mit `ascender - descender` als Standardvorschub für alle übrigen Glyphen geschrieben. | `glyphId`: Glyph-ID<br>`advanceHeight`: vertikaler Vorschub in Font-Einheiten<br>`topSideBearing`: oberer Seitenabstand in Font-Einheiten | dieser Builder | – |
| `OpenTypeFontBuilder setVertOriginY(int glyphId, int originY)` | Setzt den vertikalen Ursprung einer Glyphe (`VORG`); nicht gesetzte Glyphen erhalten den Ascender. | `glyphId`: Glyph-ID<br>`originY`: y-Koordinate des vertikalen Ursprungs (y nach oben) in Font-Einheiten | dieser Builder | – |
| `byte[] build()` | Serialisiert die Schrift. | – | TrueType-Datei | – |
| `static byte[] headTable(int unitsPerEm, int xMin, int yMin, int xMax, int yMax, int indexToLocFormat)` | Erzeugt eine `head`-Tabelle (54 Byte) mit Zeitstempeln 0 und leerer Prüfsummenanpassung. | `unitsPerEm`: Einheiten pro Em<br>`xMin`: globale Box<br>`yMin`: globale Box<br>`xMax`: globale Box<br>`yMax`: globale Box<br>`indexToLocFormat`: 0 = kurze, 1 = lange `loca`-Offsets | Tabellenbytes | – |
| `static byte[] cmapTable(SortedMap<Integer, Integer> mapping)` | Erzeugt eine `cmap`-Tabelle mit Format 4 (BMP, sofern es in 64 KiB passt) und Format 12. | `mapping`: Codepoint → Glyph-ID | Tabellenbytes | – |
| `static byte[] postTable()` | Erzeugt eine `post`-Tabelle Version 3.0 (ohne Glyphnamen). | – | Tabellenbytes | – |
| `static byte[] assemble(Map<String, byte[]> tables)` | Fügt Tabellen zu einer `sfnt`-Datei zusammen (Tags sortiert, 4-Byte-Ausrichtung, Prüfsummen, `head.checkSumAdjustment`). | `tables`: Tabellen nach Tag | Schriftdatei | – |
| `static long checksum(byte[] bytes)` | Berechnet die OpenType-Tabellenprüfsumme (Summe der Big-Endian-`uint32`, auf 4 Byte aufgefüllt). | `bytes`: Daten | Prüfsumme (32 Bit, vorzeichenlos) | – |

## `OpenTypeFontFile`

```text
final class OpenTypeFontFile
```

Reiner Java-Parser für TrueType-/OpenType-Schriften (`sfnt`) als Grundlage der Shaping-Referenz (`#2622`), der MSDF-Pipeline (`#2625`) und des Font-Subsettings (`#2626`). Unterstützt: Tabellenverzeichnis, `head`/`hhea`/`maxp`/`hmtx`, `cmap` (Formate 4 und 12), `loca`/`glyf` (einfache und zusammengesetzte Glyphen), `GDEF`-Glyphklassen, `GSUB`-Lookups 1 (Single) und 4 (Ligatur), `GPOS`-Lookups 2 (Paar-Anpassung, Formate 1 und 2), 4 (Mark-to-Base) und 6 (Mark-to-Mark) inklusive Extension-Lookups sowie die Legacy-`kern`-Tabelle (Format 0). Kontextuelle Lookups (5/6/8) werden als `UnsupportedLookup` erkannt, aber nicht angewendet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLYPH_CLASS_BASE` | `int` | `1` | GDEF-Glyphklasse „Basis“. |
| `GLYPH_CLASS_LIGATURE` | `int` | `2` | GDEF-Glyphklasse „Ligatur“. |
| `GLYPH_CLASS_MARK` | `int` | `3` | GDEF-Glyphklasse „Mark“. |
| `LOOKUP_FLAG_IGNORE_MARKS` | `int` | `8` | Lookup-Flag `IgnoreMarks`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OpenTypeFontFile parse(byte[] fontBytes)` | Parst eine TrueType-/OpenType-Schrift. | `fontBytes`: Schriftdatei | geparste Schrift | `IllegalArgumentException`: bei ungültigen oder nicht unterstützten Daten (z. B. CFF ohne `glyf`) |
| `static long pairKey(int left, int right)` | Bildet den Schlüssel einer Glyph-Paar-Tabelle. | `left`: erste Glyphe<br>`right`: zweite Glyphe | Schlüssel `(left << 32) \| right` | – |
| `boolean hasTable(String tag)` | Gibt an, ob eine Tabelle vorhanden ist. | `tag`: Tabellen-Tag | `true`, wenn vorhanden | – |
| `List<String> tableTags()` | Liefert alle Tabellen-Tags in Dateireihenfolge. | – | Tabellen-Tags | – |
| `byte[] tableBytes(String tag)` | Liefert eine Kopie der Rohdaten einer Tabelle. | `tag`: Tabellen-Tag | Tabellenbytes | `IllegalArgumentException`: wenn die Tabelle fehlt |
| `int unitsPerEm()` | Liefert die Einheiten pro Em. | – | `unitsPerEm` | – |
| `int numGlyphs()` | Liefert die Glyphenanzahl. | – | Anzahl Glyphen | – |
| `boolean hasVerticalMetrics()` | Gibt an, ob die Schrift vertikale Metriken (`vhea` und `vmtx`) enthält. | – | `true`, wenn `verticalAdvance(int)` aus `vmtx` gelesen wird | – |
| `int verticalAdvance(int glyphId)` | Liefert den vertikalen Vorschub (`advanceHeight`) einer Glyphe; ohne `vmtx` gilt laut OpenType-Spezifikation `ascender - descender`. | `glyphId`: Glyph-ID | Vorschub in Font-Einheiten | – |
| `int verticalOriginY(int glyphId)` | Liefert die y-Koordinate des vertikalen Ursprungs einer Glyphe (Abstand der Oberkante der Glyphzelle von der Grundlinie, y nach oben). Reihenfolge: `VORG`-Eintrag, `VORG`-Standardwert, sonst `topSideBearing + yMax` bei vorhandenem `vmtx`, sonst der Ascender. | `glyphId`: Glyph-ID | vertikaler Ursprung in Font-Einheiten | – |
| `int ascender()` | Liefert den typografischen Ascender (`hhea`). | – | Ascender in Font-Einheiten | – |
| `int descender()` | Liefert den typografischen Descender (`hhea`). | – | Descender in Font-Einheiten (negativ) | – |
| `int glyphForCodepoint(int codepoint)` | Liefert die Glyphe für einen Codepoint oder 0 (`.notdef`). | `codepoint`: Unicode-Codepoint | Glyph-ID | – |
| `SortedMap<Integer, Integer> cmapEntries()` | Liefert die vollständige Codepoint→Glyph-Abbildung. | – | unveränderliche, sortierte Abbildung | – |
| `int advanceWidth(int glyphId)` | Liefert die Vorschubbreite einer Glyphe. | `glyphId`: Glyph-ID | Vorschub in Font-Einheiten | – |
| `int leftSideBearing(int glyphId)` | Liefert die linke Seitenpeilung einer Glyphe. | `glyphId`: Glyph-ID | LSB in Font-Einheiten | – |
| `int glyphClass(int glyphId)` | Liefert die GDEF-Glyphklasse (0 = unklassifiziert). | `glyphId`: Glyph-ID | Glyphklasse | – |
| `boolean isMark(int glyphId)` | Gibt an, ob die Glyphe laut GDEF eine Mark ist. | `glyphId`: Glyph-ID | `true` für Marks | – |
| `boolean hasGlyfOutlines()` | Gibt an, ob die Schrift Glyphumrisse im `glyf`-Format enthält. | – | `true` bei `glyf`/`loca` | – |
| `byte[] rawGlyphData(int glyphId)` | Liefert die rohen `glyf`-Daten einer Glyphe (leer bei Glyphen ohne Umriss). | `glyphId`: Glyph-ID | Glyphdaten | – |
| `List<Integer> compositeComponents(int glyphId)` | Liefert die direkten Komponenten einer zusammengesetzten Glyphe (leer für einfache Glyphen). | `glyphId`: Glyph-ID | Komponenten-Glyph-IDs | – |
| `OpenTypeFontFile.GlyphOutline outline(int glyphId)` | Liefert den aufgelösten Umriss einer Glyphe (Komponenten werden mit ihrem Offset/Skalierung eingesetzt). | `glyphId`: Glyph-ID | Umriss, leer bei Glyphen ohne Konturen | – |
| `int[] lookupIndices(boolean gsubTable, List<String> scriptTags, String featureTag)` | Liefert die Lookup-Indizes eines Features für das erste vorhandene Skript der Kandidatenliste. Fällt auf `DFLT` und danach `latn` zurück. | `gsubTable`: `true` für GSUB, `false` für GPOS<br>`scriptTags`: Skript-Tags in Präferenzreihenfolge (z. B. `dev2`, `deva`)<br>`featureTag`: Feature-Tag (z. B. `liga`) | Lookup-Indizes in aufsteigender Reihenfolge | – |
| `List<OpenTypeFontFile.Lookup> gsubLookups()` | Liefert alle GSUB-Lookups in Lookup-Listen-Reihenfolge. | – | GSUB-Lookups | – |
| `List<OpenTypeFontFile.Lookup> gposLookups()` | Liefert alle GPOS-Lookups in Lookup-Listen-Reihenfolge. | – | GPOS-Lookups | – |
| `Set<String> scriptTags(boolean gsubTable)` | Liefert die Skript-Tags der GSUB- bzw. GPOS-Skriptliste. | `gsubTable`: `true` für GSUB | Skript-Tags | – |
| `int legacyKerning(int left, int right)` | Liefert die Kerning-Anpassung der Legacy-`kern`-Tabelle. | `left`: erste Glyphe<br>`right`: zweite Glyphe | Anpassung in Font-Einheiten (0, wenn nicht vorhanden) | – |

## `OpenTypeFontFile.Anchor`

```text
static final record OpenTypeFontFile.Anchor
```

OpenType-Anker (Format 1, Font-Einheiten).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | x-Koordinate |
| `y` | `int` | y-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Anchor(int x, int y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |

## `OpenTypeFontFile.ClassPairSet`

```text
static final record OpenTypeFontFile.ClassPairSet
```

Klassenbasierte Paar-Anpassung (GPOS 2, Format 2).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `coverage` | `Set<Integer>` | abgedeckte erste Glyphen |
| `classDef1` | `Map<Integer, Integer>` | Klassen der ersten Glyphe |
| `classDef2` | `Map<Integer, Integer>` | Klassen der zweiten Glyphe |
| `xAdvance` | `int[][]` | XAdvance-Werte `[class1][class2]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClassPairSet(Set<Integer> coverage, Map<Integer, Integer> classDef1, Map<Integer, Integer> classDef2, int[][] xAdvance)` | Kopiert die Klassentabellen. | `coverage`: abgedeckte erste Glyphen<br>`classDef1`: Klassen der ersten Glyphe<br>`classDef2`: Klassen der zweiten Glyphe<br>`xAdvance`: XAdvance-Werte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<Integer> coverage()` | – | – | – | – |
| `Map<Integer, Integer> classDef1()` | – | – | – | – |
| `Map<Integer, Integer> classDef2()` | – | – | – | – |
| `int[][] xAdvance()` | – | – | – | – |

## `OpenTypeFontFile.Contour`

```text
static final record OpenTypeFontFile.Contour
```

Einzelne Kontur in Font-Einheiten (TrueType-Quadratik: Off-Curve-Punkte sind Bézier-Kontrollpunkte).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int[]` | x-Koordinaten |
| `y` | `int[]` | y-Koordinaten |
| `onCurve` | `boolean[]` | `true`, wenn der Punkt auf der Kurve liegt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Contour(int[] x, int[] y, boolean[] onCurve)` | Validiert und kopiert die Punktfelder. | `x`: x-Koordinaten<br>`y`: y-Koordinaten<br>`onCurve`: On-Curve-Flags | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int size()` | Liefert die Punktanzahl. | – | Anzahl Punkte | – |
| `int[] x()` | Liefert eine Kopie der x-Koordinaten. | – | x-Koordinaten | – |
| `int[] y()` | Liefert eine Kopie der y-Koordinaten. | – | y-Koordinaten | – |
| `boolean[] onCurve()` | Liefert eine Kopie der On-Curve-Flags. | – | On-Curve-Flags | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `OpenTypeFontFile.GlyphOutline`

```text
static final record OpenTypeFontFile.GlyphOutline
```

Glyphenumriss (bereits aufgelöste Komponenten bei zusammengesetzten Glyphen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `contours` | `List<OpenTypeFontFile.Contour>` | Konturen |
| `xMin` | `int` | minimale x-Koordinate |
| `yMin` | `int` | minimale y-Koordinate |
| `xMax` | `int` | maximale x-Koordinate |
| `yMax` | `int` | maximale y-Koordinate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlyphOutline(List<OpenTypeFontFile.Contour> contours, int xMin, int yMin, int xMax, int yMax)` | Kopiert die Konturliste. | `contours`: Konturen<br>`xMin`: minimale x-Koordinate<br>`yMin`: minimale y-Koordinate<br>`xMax`: maximale x-Koordinate<br>`yMax`: maximale y-Koordinate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OpenTypeFontFile.GlyphOutline empty()` | Liefert einen leeren Umriss (z. B. Leerzeichen). | – | leerer Umriss | – |
| `boolean isEmpty()` | Gibt an, ob der Umriss keine Konturen hat. | – | `true` bei leerem Umriss | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<OpenTypeFontFile.Contour> contours()` | – | – | – | – |
| `int xMin()` | – | – | – | – |
| `int yMin()` | – | – | – | – |
| `int xMax()` | – | – | – | – |
| `int yMax()` | – | – | – | – |

## `OpenTypeFontFile.Ligature`

```text
static final record OpenTypeFontFile.Ligature
```

Ligaturregel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ligatureGlyph` | `int` | Ergebnisglyph |
| `components` | `List<Integer>` | vollständige Komponentenfolge inklusive erster Komponente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ligature(int ligatureGlyph, List<Integer> components)` | Kopiert die Komponentenliste. | `ligatureGlyph`: Ergebnisglyph<br>`components`: Komponenten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int ligatureGlyph()` | – | – | – | – |
| `List<Integer> components()` | – | – | – | – |

## `OpenTypeFontFile.LigatureSubstLookup`

```text
static final record OpenTypeFontFile.LigatureSubstLookup implements OpenTypeFontFile.Lookup
```

GSUB-Lookup-Typ 4 (Ligature Substitution).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `int` | Lookup-Flags |
| `byFirst` | `Map<Integer, List<OpenTypeFontFile.Ligature>>` | Ligaturen je erster Komponente in Prioritätsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LigatureSubstLookup(int flag, Map<Integer, List<OpenTypeFontFile.Ligature>> byFirst)` | Kopiert die Ligaturtabelle. | `flag`: Lookup-Flags<br>`byFirst`: Ligaturen je erster Komponente | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int flag()` | – | – | – | – |
| `Map<Integer, List<OpenTypeFontFile.Ligature>> byFirst()` | – | – | – | – |

## `OpenTypeFontFile.Lookup`

```text
static sealed interface OpenTypeFontFile.Lookup
```

Geparster GSUB-/GPOS-Lookup.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | Liefert den OpenType-Lookup-Typ (nach Auflösung von Extension-Lookups). | – | Lookup-Typ | – |
| `int flag()` | Liefert die Lookup-Flags. | – | Lookup-Flags | – |

## `OpenTypeFontFile.MarkAttachmentLookup`

```text
static final record OpenTypeFontFile.MarkAttachmentLookup implements OpenTypeFontFile.Lookup
```

GPOS-Lookup-Typ 4 (Mark-to-Base) bzw. 6 (Mark-to-Mark).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `int` | 4 oder 6 |
| `flag` | `int` | Lookup-Flags |
| `marks` | `Map<Integer, OpenTypeFontFile.MarkRecord>` | Mark-Glyphen mit Klasse und Anker |
| `bases` | `Map<Integer, List<OpenTypeFontFile.Anchor>>` | Basis- bzw. Ziel-Mark-Glyphen mit Ankern je Mark-Klasse |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MarkAttachmentLookup(int type, int flag, Map<Integer, OpenTypeFontFile.MarkRecord> marks, Map<Integer, List<OpenTypeFontFile.Anchor>> bases)` | Kopiert die Tabellen. | `type`: 4 oder 6<br>`flag`: Lookup-Flags<br>`marks`: Mark-Einträge<br>`bases`: Basis-Einträge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int type()` | – | – | – | – |
| `int flag()` | – | – | – | – |
| `Map<Integer, OpenTypeFontFile.MarkRecord> marks()` | – | – | – | – |
| `Map<Integer, List<OpenTypeFontFile.Anchor>> bases()` | – | – | – | – |

## `OpenTypeFontFile.MarkRecord`

```text
static final record OpenTypeFontFile.MarkRecord
```

Mark-Eintrag eines Mark-Attachment-Lookups.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `markClass` | `int` | Mark-Klasse |
| `anchor` | `OpenTypeFontFile.Anchor` | Mark-Anker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MarkRecord(int markClass, OpenTypeFontFile.Anchor anchor)` | – | `markClass`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int markClass()` | – | – | – | – |
| `OpenTypeFontFile.Anchor anchor()` | – | – | – | – |

## `OpenTypeFontFile.PairPosLookup`

```text
static final record OpenTypeFontFile.PairPosLookup implements OpenTypeFontFile.Lookup
```

GPOS-Lookup-Typ 2 (Pair Adjustment); ausgewertet wird `XAdvance` des ersten Glyphs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `int` | Lookup-Flags |
| `pairs` | `Map<Long, Integer>` | Paarwerte (Schlüssel `(left << 32) \| right`) |
| `classPairs` | `List<OpenTypeFontFile.ClassPairSet>` | klassenbasierte Teiltabellen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PairPosLookup(int flag, Map<Long, Integer> pairs, List<OpenTypeFontFile.ClassPairSet> classPairs)` | Kopiert die Tabellen. | `flag`: Lookup-Flags<br>`pairs`: Paarwerte<br>`classPairs`: klassenbasierte Teiltabellen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | – | – | – | – |
| `Integer adjustment(int left, int right)` | Liefert die XAdvance-Anpassung für ein Paar oder `null`, wenn das Paar nicht abgedeckt ist. | `left`: erste Glyphe<br>`right`: zweite Glyphe | Anpassung in Font-Einheiten oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int flag()` | – | – | – | – |
| `Map<Long, Integer> pairs()` | – | – | – | – |
| `List<OpenTypeFontFile.ClassPairSet> classPairs()` | – | – | – | – |

## `OpenTypeFontFile.SingleSubstLookup`

```text
static final record OpenTypeFontFile.SingleSubstLookup implements OpenTypeFontFile.Lookup
```

GSUB-Lookup-Typ 1 (Single Substitution).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `int` | Lookup-Flags |
| `mapping` | `Map<Integer, Integer>` | Glyph → Ersatzglyph |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SingleSubstLookup(int flag, Map<Integer, Integer> mapping)` | Kopiert die Abbildung. | `flag`: Lookup-Flags<br>`mapping`: Glyph → Ersatzglyph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int type()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int flag()` | – | – | – | – |
| `Map<Integer, Integer> mapping()` | – | – | – | – |

## `OpenTypeFontFile.UnsupportedLookup`

```text
static final record OpenTypeFontFile.UnsupportedLookup implements OpenTypeFontFile.Lookup
```

Erkannter, aber von der Referenz nicht angewendeter Lookup (z. B. kontextuelle Lookups).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `int` | Lookup-Typ |
| `flag` | `int` | Lookup-Flags |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnsupportedLookup(int type, int flag)` | – | `type`<br>`flag` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int type()` | – | – | – | – |
| `int flag()` | – | – | – | – |

## `OpenTypeShaper`

```text
final class OpenTypeShaper implements TextShaper
```

Reine-Java-Referenzimplementierung von `TextShaper` auf Basis von `OpenTypeFontFile` (`#2622`). Bildet die HarfBuzz-Pipeline für die Grundfälle nach: • Cluster-Bildung „monotone graphemes“: kombinierende Zeichen und ZWJ/ZWNJ übernehmen den Cluster des vorherigen Zeichens; Ligaturen verschmelzen Cluster auf das Minimum. • Latein/Standard: GSUB `ccmp`, `locl`, `rlig`, `liga`, `clig`, `calt`; GPOS `kern` (sonst Legacy-`kern`-Tabelle), `mark`, `mkmk`. • Arabisch: Joining-Analyse (Joining-Typen D/R/C/T/U) → `isol`/`init`/`medi`/`fina` je Glyphe, danach `rlig`, `calt`, `liga`; Ausgabe in visueller (RTL-)Reihenfolge. • Devanagari (`dev2`): Silbensegmentierung, Reph-Erkennung (`rphf`), Halbformen (`half`), `akhn`/`pres`/`abvs`/`blws`/`psts`, Vorziehen der Prä-Basis-Matra U+093F, Reph-Endstellung hinter den Konsonanten, Cluster-Verschmelzung je Silbe. • Mark-Positionierung (GPOS 4/6) mit GDEF-Mark-Klassen; Marks erhalten Vorschub 0. Nicht abgedeckt (bewusst vereinfacht): kontextuelle Lookups (GSUB 5/6/8, GPOS 7/8), Multiple-/Alternate- Substitution, Cursive-Attachment, Thai/Khmer/Myanmar-Shaper, vertikales Layout und Varianten-Fonts.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpenTypeShaper(OpenTypeFontFile font)` | Erzeugt einen Referenz-Shaper für eine Schrift. | `font`: geparste Schrift | – |
| `OpenTypeShaper(OpenTypeFontFile font, String language)` | Shaper für ein OpenType-Sprachsystem, damit `locl` die regionalen Formen wählt (`#2780`). | `font`: geparste Schrift<br>`language`: OpenType-Sprachtag mit vier Zeichen wie `"ZHS "`, `"ZHT "` oder `"JAN "`; `null` = Standard | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String languageFor(String localeTag)` | OpenType-Sprachtag zum aktiven Regional-Tag (`#2780`). | `localeTag`: Regional-Tag wie `zh_TW`, `zh-CN` oder `ja` | `"ZHT "`, `"ZHH "`, `"ZHS "`, `"JAN "`, `"KOR "` oder `null` | – |
| `String backendName()` | – | – | – | – |
| `static String detectScript(String text)` | Ermittelt das OpenType-Skript-Tag anhand des ersten Zeichens mit eindeutigem Skript. | `text`: Eingabetext | `arab`, `dev2`, `hebr`, `thai`, `lao`, `tibt`, `khmr`, `mong`, `hani` oder `latn` | – |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction)` | – | `text`<br>`script`<br>`direction` | – | – |
| `TextShaper.ShapedRun shape(String text, String script, TextShaper.Direction direction, FontFeatureSet features)` | – | `text`<br>`script`<br>`direction`<br>`features` | – | – |

## `OptimalParagraphBreaker`

```text
final class OptimalParagraphBreaker
```

Absatzumbruch nach Knuth-Plass (`#2654`) mit Blocksatz-Grenzen (`#2665`): minimiert über den ganzen Absatz die quadrierten Abweichungen statt Zeile für Zeile zu füllen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<List<String>> wrap(String text, double width, ToDoubleFunction<String> measure)` | Bricht einen Absatz mit gleichmäßigen Zeilen um. | `text`: Absatz, Wörter durch Leerzeichen getrennt<br>`width`: Zeilenbreite<br>`measure`: Breitenmaß eines Textstücks | Zeilen mit minimaler Summe der quadrierten Restbreiten, die letzte zählt nicht mit | – |
| `static List<OptimalParagraphBreaker.Line> justify(String text, double width, ToDoubleFunction<String> measure, OptimalParagraphBreaker.Justification limits)` | Blocksatz: Umbruch nur an Stellen, deren Wortabstand innerhalb der Grenzen bleibt, notfalls mit leicht skalierten Glyphen. Die letzte Zeile bleibt linksbündig. | `text`: Absatz<br>`width`: Zeilenbreite<br>`measure`: Breitenmaß<br>`limits`: Grenzen | Zeilen; unvermeidbare Überschreitungen (ein einzelnes Wort) bleiben ungestreckt | – |

## `OptimalParagraphBreaker.Justification`

```text
static final record OptimalParagraphBreaker.Justification
```

Blocksatz-Grenzen als Faktoren der normalen Leerzeichenbreite und der Glyphenbreite.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `spaceMin` | `double` | kleinster Wortabstand |
| `spaceMax` | `double` | größter Wortabstand |
| `glyphScale` | `double` | größte Abweichung der Glyphenbreite, z. B. `0.03` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `OptimalParagraphBreaker.Justification` | – | Vorgabe: 0,75 bis 1,8 Leerzeichen, ±3 % Glyphen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Justification(double spaceMin, double spaceMax, double glyphScale)` | – | `spaceMin`<br>`spaceMax`<br>`glyphScale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double spaceMin()` | – | – | – | – |
| `double spaceMax()` | – | – | – | – |
| `double glyphScale()` | – | – | – | – |

## `OptimalParagraphBreaker.Line`

```text
static final record OptimalParagraphBreaker.Line
```

Eine Blocksatz-Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `words` | `List<String>` | Wörter |
| `spaceWidth` | `double` | Wortabstand |
| `glyphScale` | `double` | waagrechter Faktor der Glyphen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(List<String> words, double spaceWidth, double glyphScale)` | – | `words`<br>`spaceWidth`<br>`glyphScale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> words()` | – | – | – | – |
| `double spaceWidth()` | – | – | – | – |
| `double glyphScale()` | – | – | – | – |

## `OrcaCrowd2D`

```text
final class OrcaCrowd2D
```

Reziproke Hindernisvermeidung nach ORCA (`#1138`): Jeder Nachbar erzeugt eine Halbebene im Geschwindigkeitsraum, ein inkrementelles lineares Programm wählt die Geschwindigkeit nahe der Wunschrichtung, bei Unerfüllbarkeit mit minimaler Verletzung. Alle neuen Geschwindigkeiten entstehen aus demselben Stand, danach bewegen sich alle Agenten. Eine Seitenvorliebe und eine deterministische Mikrostörung brechen Symmetrie-Blockaden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OrcaCrowd2D(double radius, double maxSpeed, double timeHorizon)` | Erzeugt eine leere Menge. | `radius`: Agentenradius (für die Planung intern um 5 % vergrößert)<br>`maxSpeed`: Höchstgeschwindigkeit<br>`timeHorizon`: Vorausschau in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OrcaCrowd2D.Agent add(double x, double y, double goalX, double goalY)` | Fügt einen ruhenden Agenten hinzu. | `x`: Start X<br>`y`: Start Y<br>`goalX`: Ziel X<br>`goalY`: Ziel Y | Agent | – |
| `void step(double dt)` | Simuliert einen Zeitschritt. | `dt`: Schrittweite in Sekunden | – | – |

## `OrcaCrowd2D.Agent`

```text
static final class OrcaCrowd2D.Agent
```

Agent mit Kreisform.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Position X. | – | X | – |
| `double y()` | Position Y. | – | Y | – |

## `OrientToPath`

```text
final class OrientToPath
```

Orient-to-Path und Frenet-Tangent-Ausrichtung für Spline-Mover (`#1049`). Aus Position und Ableitung eines `CentripetalSpline2D` wird der Tangentenwinkel `atan2(y', x')` bestimmt, um `angleOffsetDeg` versetzt und optional weich nachgeführt. Der ausgegebene Winkel ist entfaltet (kontinuierlich, ohne Sprung an der `±180°`-Nahtstelle): die Differenz zum Ziel wird stets auf den kürzesten Weg (`-180°..180°`) reduziert. Zusätzlich liefert `Pose#normalizedDeg()` den Winkel in `[0, 360)`. Das Banking (Rollwinkel) folgt der Krümmung der Kurve (Frenet-Normale): `bank = clamp(bankFactor * Krümmung)`. Instanzen halten den zuletzt ausgegebenen Winkel und sind nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OrientToPath(CentripetalSpline2D spline, double angleOffsetDeg, double bankFactor, double maxBankDeg, double smoothingSeconds)` | Erzeugt einen Orientierer. | `spline`: Pfad<br>`angleOffsetDeg`: konstanter Winkelversatz (z. B. `-90`, wenn das Sprite nach oben zeigt)<br>`bankFactor`: Grad Rollwinkel je `1/Längeneinheit` Krümmung (0 = kein Banking)<br>`maxBankDeg`: Betragsgrenze des Banking in Grad<br>`smoothingSeconds`: Zeitkonstante der Winkelglättung (`0` = exakt der Tangente folgen) | `IllegalArgumentException`: bei negativen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OrientToPath.ClosedPath closedLoop(double[] points)` | Baut aus geschlossenen Stützpunkten (ohne Wiederholung des ersten Punkts) eine periodische Kurve, deren Tangente an der Nahtstelle stetig ist. | `points`: verschränkte Punkte `x0, y0, …` (mindestens drei) | geschlossener Pfad | `IllegalArgumentException`: bei weniger als drei Punkten |
| `void reset()` | Setzt die Winkelhistorie zurück; der nächste Aufruf springt auf die Tangente. | – | – | – |
| `OrientToPath.Pose update(double u, double dt)` | Bestimmt die Pose bei Parameter `u` und führt den Winkel um `dt` nach. | `u`: Kurvenparameter (außerhalb des Definitionsbereichs wird begrenzt)<br>`dt`: Zeitschritt in Sekunden (nicht negativ) | Pose mit entfaltetem Winkel | – |
| `double tangentAngleDeg(double u)` | Liefert den ungeglätteten Tangentenwinkel der Kurve. | `u`: Kurvenparameter | `atan2(y', x')` in Grad im Bereich `(-180, 180]` | – |
| `static double shortestDelta(double deltaDeg)` | Reduziert eine Winkeldifferenz auf den kürzesten Weg. | `deltaDeg`: beliebige Differenz in Grad | äquivalente Differenz in `[-180, 180]` | – |

## `OrientToPath.ClosedPath`

```text
static final record OrientToPath.ClosedPath
```

Geschlossene Kurve mit periodischem Parameterbereich `[uStart, uEnd)`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `spline` | `CentripetalSpline2D` | Spline mit Wrap-Stützpunkten an beiden Enden |
| `uStart` | `double` | Parameter des ersten Originalpunkts |
| `uEnd` | `double` | Parameter, an dem sich die Kurve schließt (entspricht `uStart`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClosedPath(CentripetalSpline2D spline, double uStart, double uEnd)` | – | `spline`<br>`uStart`<br>`uEnd` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double period()` | Liefert die Periodenlänge im Parameterraum. | – | `uEnd - uStart` | – |
| `double wrap(double u)` | Faltet einen beliebigen Parameter in den Bereich `[uStart, uEnd)`. | `u`: beliebiger Parameter | gefalteter Parameter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CentripetalSpline2D spline()` | – | – | – | – |
| `double uStart()` | – | – | – | – |
| `double uEnd()` | – | – | – | – |

## `OrientToPath.Pose`

```text
static final record OrientToPath.Pose
```

Pose eines Movers auf dem Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Position x |
| `y` | `double` | Position y |
| `angleDeg` | `double` | entfalteter, kontinuierlicher Winkel in Grad (`0°` = +x, gegen den Uhrzeigersinn) |
| `normalizedDeg` | `double` | Winkel in `[0, 360)` |
| `bankDeg` | `double` | Banking-Rollwinkel in Grad (positiv = Linkskurve) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(double x, double y, double angleDeg, double normalizedDeg, double bankDeg)` | – | `x`<br>`y`<br>`angleDeg`<br>`normalizedDeg`<br>`bankDeg` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double angleDeg()` | – | – | – | – |
| `double normalizedDeg()` | – | – | – | – |
| `double bankDeg()` | – | – | – | – |

## `OutlineRasterizer`

```text
final class OutlineRasterizer
```

Reiner Java-Rasterisierer für TrueType-Umrisse (`#2651`): glättet quadratische Konturen und berechnet die exakte Flächenabdeckung je Pixel per vorzeichenbehafteter Akkumulation (Nonzero-Näherung für überlappungsfreie Konturen). Dient zum Zeichnen von `COLR`-Schichten und von Maskenglyphen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] coverage(OpenTypeFontFile.GlyphOutline outline, double scale, int width, int height, double tx, double ty)` | Berechnet die Abdeckung (0..1) eines Umrisses. Pixel `(px, py)` liegt bei `x = (px - tx) / scale` und `y = (ty - py) / scale` in Font-Einheiten; die Bitmap-Y-Achse zeigt also nach unten, `ty` ist die Grundlinie in Pixelzeilen. | `outline`: Umriss in Font-Einheiten<br>`scale`: Pixel je Font-Einheit<br>`width`: Bitmap-Breite<br>`height`: Bitmap-Höhe<br>`tx`: x-Versatz des Ursprungs in Pixeln<br>`ty`: y-Position der Grundlinie in Pixeln (von oben) | Abdeckung, zeilenweise (`width*height` Werte) | – |

## `OverdrawHeatmapPass`

```text
final class OverdrawHeatmapPass implements AutoCloseable
```

Overdraw-Heatmap (`#1525`): Jeder Fragment-Schreibzugriff addiert 1 in ein `R16F`-Ziel (exakt bis 2048); `resolve` färbt die Zahl von Blau (1) über Cyan nach Weiß (`scaleMax`), 0 bleibt schwarz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COUNT_FRAGMENT_GLSL` | `String` | `"#version 330 core out vec4 fragColor; void main() { fragColor = vec4(1.0, 0.0, 0.0, 0.0); } "` | Fragment-Shader zum Zählen; mit beliebigem Vertex-Shader kombinierbar. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OverdrawHeatmapPass(int width, int height)` | Erzeugt das Zählziel (GL-Kontext erforderlich). | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin()` | Bindet und leert das Zählziel und aktiviert additives Blending. | – | – | – |
| `void countQuad(float x, float y, float w, float h)` | Zählt ein Rechteck in NDC. | `x`: links<br>`y`: unten<br>`w`: Breite<br>`h`: Höhe | – | – |
| `float[] readCounts()` | Liest die Zähler (Zeile 0 unten). | – | `width * height` Werte | – |
| `void resolve(int targetFbo, float scaleMax)` | Zeichnet die Heatmap. | `targetFbo`: Ziel-Framebuffer<br>`scaleMax`: Zählwert, der Weiß ergibt | – | – |
| `void close()` | – | – | – | – |

## `PageCurlTransition`

```text
final class PageCurlTransition implements AutoCloseable
```

3D-Page-Curl-Übergang (`#1517`): Die alte Szene wird über einen Zylinder von rechts nach links umgeschlagen und gibt die neue Szene mit Schlagschatten frei. Die Rückseite zeigt gespiegeltes Pergament (oder eine eigene Textur). Das umgeschlagene Blatt liegt `2r` über der flachen Seite, daher kein Z-Fighting. Das Ziel-FBO braucht einen Tiefenpuffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PageCurlTransition(float radius)` | Erzeugt Shader und Gitter (GL-Kontext erforderlich). | `radius`: Zylinderradius in Seitenbreiten (`0..0.5`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float foldAt(float progress, float radius)` | Faltlinie zu einem Fortschritt: 1 bei 0, `-radius` bei 1 (Seite vollständig weg). | `progress`: `0..1`<br>`radius`: Zylinderradius | Faltlinie in Seitenbreiten | – |
| `static PageCurlTransition.CurlPoint curl(float u, float fold, float radius)` | CPU-Referenz der Vertex-Verformung. | `u`: Seitenkoordinate `0..1`<br>`fold`: Faltlinie<br>`radius`: Zylinderradius | verformter Punkt | – |
| `void render(int pageTexture, int nextTexture, int backTexture, float progress)` | Zeichnet den Übergang in den aktuellen Framebuffer (ganzer Viewport). | `pageTexture`: alte Szene<br>`nextTexture`: neue Szene<br>`backTexture`: Rückseiten-Textur oder `0` für Pergament<br>`progress`: `0..1` | – | – |
| `void close()` | – | – | – | – |

## `PageCurlTransition.CurlPoint`

```text
static final record PageCurlTransition.CurlPoint
```

Verformte Lage eines Seitenpunkts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Bildschirm-x in Seitenbreiten |
| `height` | `float` | Höhe über der flachen Seite |
| `theta` | `float` | Biegewinkel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CurlPoint(float x, float height, float theta)` | – | `x`<br>`height`<br>`theta` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float height()` | – | – | – | – |
| `float theta()` | – | – | – | – |

## `PairedAnimationAligner`

```text
final class PairedAnimationAligner
```

Richtet zwei Charaktere für Interaktions-Animationen (Umarmungen, Takedowns, Tänze) an gemeinsamen Kontakt-Referenzpunkten aus (`#4917`). Bestimmt die Weltposition des Referenz-Bones beider Charaktere am Kontaktframe und berechnet eine Root-Transformation für Charakter B, sodass beide Kontaktpunkte exakt (oder mit gewünschtem Zielabstand) aufeinandertreffen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PairedAnimationAligner()` | Erzeugt einen neuen Ausrichtungs-Helfer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PairedAnimationAligner.AlignmentResult align(SkeletonAsset skeletonA, PoseBuffer poseA, int poseIndexA, int boneA, PairedAnimationAligner.Transform anchorA, SkeletonAsset skeletonB, PoseBuffer poseB, int poseIndexB, int boneB, float targetYawB)` | Richtet Charakter B relativ zum fest verankerten Charakter A so aus, dass die angegebenen Bones am Kontaktframe zusammenfallen. | `skeletonA`: Skelett von A<br>`poseA`: Pose von A am Kontaktframe<br>`poseIndexA`: Pose-Index von A<br>`boneA`: Kontakt-Bone von A<br>`anchorA`: feste Root-Transformation von A<br>`skeletonB`: Skelett von B<br>`poseB`: Pose von B am Kontaktframe<br>`poseIndexB`: Pose-Index von B<br>`boneB`: Kontakt-Bone von B<br>`targetYawB`: gewünschte Root-Drehung von B in Radiant | Ausrichtungsergebnis mit gemessener Restabweichung | – |
| `PairedAnimationAligner.AlignmentResult alignWithOffset(SkeletonAsset skeletonA, PoseBuffer poseA, int poseIndexA, int boneA, PairedAnimationAligner.Transform anchorA, SkeletonAsset skeletonB, PoseBuffer poseB, int poseIndexB, int boneB, float targetYawB, Vector3f worldOffset)` | Richtet Charakter B mit optionalem Kontakt-Versatz (in Weltkoordinaten relativ zu A's Kontaktpunkt) aus. | `skeletonA`: Skelett von A<br>`poseA`: Pose von A am Kontaktframe<br>`poseIndexA`: Pose-Index von A<br>`boneA`: Kontakt-Bone von A<br>`anchorA`: feste Root-Transformation von A<br>`skeletonB`: Skelett von B<br>`poseB`: Pose von B am Kontaktframe<br>`poseIndexB`: Pose-Index von B<br>`boneB`: Kontakt-Bone von B<br>`targetYawB`: gewünschte Root-Drehung von B in Radiant<br>`worldOffset`: gewünschter Versatz von B's Kontaktpunkt relativ zu A's Kontaktpunkt | Ausrichtungsergebnis mit gemessener Restabweichung | – |
| `static Vector3f modelBonePosition(SkeletonAsset skeleton, PoseBuffer pose, int poseIndex, int bone, Vector3f out)` | Berechnet die Modellraum-Position eines Bones. | `skeleton`: Skelett<br>`pose`: Pose-Puffer<br>`poseIndex`: Pose-Index<br>`bone`: Bone-Index<br>`out`: Zielvektor | `out` | – |
| `static Vector3f worldBonePosition(SkeletonAsset skeleton, PoseBuffer pose, int poseIndex, int bone, PairedAnimationAligner.Transform actor, Vector3f out)` | Berechnet die Weltposition eines Bones unter einer gegebenen Root-Transformation. | `skeleton`: Skelett<br>`pose`: Pose-Puffer<br>`poseIndex`: Pose-Index<br>`bone`: Bone-Index<br>`actor`: Root-Transformation<br>`out`: Zielvektor | `out` | – |

## `PairedAnimationAligner.AlignmentResult`

```text
static final record PairedAnimationAligner.AlignmentResult
```

Ergebnis der Ausrichtung beider Charaktere.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actorA` | `PairedAnimationAligner.Transform` | unveränderte Anker-Transformation von Charakter A |
| `actorB` | `PairedAnimationAligner.Transform` | berechnete Transformation von Charakter B |
| `contactDistance` | `float` | verbleibender euklidischer Abstand der Kontaktpunkte in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AlignmentResult(PairedAnimationAligner.Transform actorA, PairedAnimationAligner.Transform actorB, float contactDistance)` | – | `actorA`<br>`actorB`<br>`contactDistance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PairedAnimationAligner.Transform actorA()` | – | – | – | – |
| `PairedAnimationAligner.Transform actorB()` | – | – | – | – |
| `float contactDistance()` | – | – | – | – |

## `PairedAnimationAligner.Transform`

```text
static final record PairedAnimationAligner.Transform
```

Root-Transformation eines Charakters (Position und Yaw-Drehung um die Y-Achse).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Weltposition X |
| `y` | `float` | Weltposition Y |
| `z` | `float` | Weltposition Z |
| `yawRad` | `float` | Gierwinkel um die Y-Achse in Radiant |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transform(float x, float y, float z, float yawRad)` | – | `x`<br>`y`<br>`z`<br>`yawRad` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Matrix4f toMatrix()` | Erzeugt die zugehörige `Matrix4f`. | – | Transformationsmatrix | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float yawRad()` | – | – | – | – |

## `PaletteDitherPass`

```text
final class PaletteDitherPass
```

Ordered-Dithering- und Farbpaletten-Quantisierer (`#1440`): quantisiert ein Bild über Bayer-8×8- oder Blue-Noise-Schwellen auf eine beliebige Palette mit 16 bis 256 Farben. Jedes Ausgabepixel ist per Konstruktion ein Eintrag der geladenen Palette (nächste Palettenfarbe zu `Pixel + (Schwelle − 0,5) · Streuung`, euklidisch in sRGB). Die Klasse enthält die CPU-Referenz (`apply`) und denselben Algorithmus als GLSL-Shader (`FRAGMENT_SHADER_GLSL`); `GlPass` führt ihn auf der GPU aus. Die Palette liegt als `256×1`-`RGBA8`-Textur ("Paletten-LUT"), die Schwellen als `64×64`-`R32F`-Textur.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_COLORS` | `int` | `16` | Kleinste zulässige Palettengröße. |
| `MAX_COLORS` | `int` | `256` | Größte zulässige Palettengröße. |
| `NOISE_SIZE` | `int` | `64` | Kantenlänge der Schwellenkarten (Bayer 8×8 wird gekachelt, Blue Noise ist 64×64). |
| `VERTEX_SHADER_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader: Vollbilddreieck ohne Vertexdaten. |
| `FRAGMENT_SHADER_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform sampler2D uPalette; uniform sampler2D uThreshold; uniform int uCount; uniform float uSpread; uniform int uThresholdSize; out vec4 fragColor; void main() { ivec2 p = ivec2(gl_FragCoord.xy); vec3 c = texelFetch(uSource, p, 0).rgb; float t = texelFetch(uThreshold, p % uThresholdSize, 0).r; c = clamp(c + (t - 0.5) * uSpread, 0.0, 1.0); vec3 best = vec3(0.0); float bestD = 1.0e30; for (int i = 0; i < uCount; i++) { vec3 q = texelFetch(uPalette, ivec2(i, 0), 0).rgb; vec3 d = c - q; float dd = d.x * d.x + d.y * d.y + d.z * d.z; if (dd < bestD) { bestD = dd; best = q; } } fragColor = vec4(best, 1.0); } "` | Fragment-Shader: geordnetes Dithering mit Suche der nächsten Palettenfarbe (exakter Palettenwert). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] bayer8x8()` | Liefert die Bayer-8×8-Schwellen (`64` Werte, Zeile für Zeile, je `(rang + 0,5) / 64`). | – | Schwellenkarte | – |
| `static float[] blueNoise64()` | Liefert die Blue-Noise-Schwellenkarte (`64 × 64` Werte, je `(rang + 0,5) / 4096`); sie wird per Void-and-Cluster einmalig deterministisch erzeugt. | – | Schwellenkarte | – |
| `static int[] apply(int[] argb, int width, int height, PaletteDitherPass.Palette palette, PaletteDitherPass.Threshold threshold, float spread)` | Quantisiert ein Bild (CPU-Referenz). | `argb`: Quellpixel `0xAARRGGBB`, Zeile für Zeile (Alpha wird ignoriert)<br>`width`: Breite<br>`height`: Höhe<br>`palette`: Zielpalette<br>`threshold`: Schwellenverfahren<br>`spread`: Streuung in sRGB-Einheiten (`0` = reine Nächste-Farbe-Quantisierung) | Ausgabepixel `0xRRGGBB`, jeder Wert ist ein Palettenwert | – |

## `PaletteDitherPass.GlPass`

```text
static final class PaletteDitherPass.GlPass implements AutoCloseable
```

GPU-Ausführung des Passes (verlangt einen aktuellen GL-Kontext). Quelle ist eine Textur mit `NEAREST`-Filter; das Ziel ist ein FBO gleicher Größe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(PaletteDitherPass.Palette palette, PaletteDitherPass.Threshold threshold, float spread)` | Legt Programm, Paletten-LUT und Schwellenkarte an. | `palette`: Zielpalette<br>`threshold`: Schwellenverfahren<br>`spread`: Streuung in sRGB-Einheiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int width, int height, int targetFbo)` | Rendert die Quelltextur quantisiert in das Ziel-FBO. | `sourceTexture`: `RGBA8`-Quelltextur (Filter `NEAREST`)<br>`width`: Breite<br>`height`: Höhe<br>`targetFbo`: Ziel-Framebuffer (RGBA8) | – | – |
| `void close()` | – | – | – | – |

## `PaletteDitherPass.Palette`

```text
static final class PaletteDitherPass.Palette
```

Geladene Farbpalette (`0xRRGGBB`, 16 bis 256 verschiedene Farben).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PaletteDitherPass.Palette of(int... rgb)` | Erzeugt eine Palette aus Farbwerten; Duplikate werden unter Beibehaltung der Reihenfolge entfernt. | `rgb`: Farben als `0xRRGGBB` | Palette | `IllegalArgumentException`: wenn nach der Duplikatbereinigung weniger als `{@value #MIN_COLORS}` oder mehr als `{@value #MAX_COLORS}` Farben bleiben |
| `static PaletteDitherPass.Palette parseHex(String text)` | Liest eine Hex-Palette: je Zeile eine Farbe als `#RRGGBB`, `RRGGBB`, `0xRRGGBB` oder `#RGB`; leere Zeilen sowie Zeilen mit `;` oder `//` am Anfang werden ignoriert (das Lospec-`.hex`-Format ist abgedeckt). | `text`: Dateiinhalt | Palette | `IllegalArgumentException`: bei ungültigen Zeilen oder falscher Farbzahl |
| `int size()` | Liefert die Farbzahl. | – | `16..256` | – |
| `int color(int index)` | Liefert eine Farbe. | `index`: Index `0..size-1` | `0xRRGGBB` | – |
| `boolean contains(int rgb)` | Prüft die Zugehörigkeit einer Farbe zur Palette. | `rgb`: `0xRRGGBB` | `true`, wenn enthalten | – |
| `float defaultSpread()` | Liefert die Standard-Streuung des Ditherings: `1 / ∛Farbzahl`, der mittlere Kanalabstand einer gleichmäßig verteilten Palette. | – | Streuung in sRGB-Einheiten | – |

## `PaletteDitherPass.Threshold`

```text
static final enum PaletteDitherPass.Threshold
```

Schwellenverfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BAYER_8X8` | Bayer-Matrix 8×8 (regelmäßiges Kreuzschraffur-Muster). |
| `BLUE_NOISE` | Blue-Noise-Schwellenkarte 64×64 (Void-and-Cluster, ohne niederfrequente Muster). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PaletteDitherPass.Threshold[] values()` | – | – | – | – |
| `static PaletteDitherPass.Threshold valueOf(String name)` | – | `name` | – | – |

## `PaletteMatchTool`

```text
final class PaletteMatchTool
```

Erzeugt aus zwei pixelgleichen Referenzbildern eine 3D-LUT per Least-Squares-Fit (`#1598`). Jede Ausgabe-Farbe ist eine trilineare Interpolation über die `size^3` Stützstellen. Die Stützwerte werden so bestimmt, dass die LUT das Quellbild möglichst nah an das Zielbild bringt. Mit einem kleinen Regularisierungsterm, der zur Identität zieht, bleiben Stützstellen ohne Abtastung neutral. Der Fit läuft über die Normalengleichung mit dem Konjugierte-Gradienten-Verfahren, ohne dichte Matrix.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PaletteMatchTool.CubeLut fit(int[] source, int[] target, int size)` | Passt eine LUT an ein Quell- und Zielbild an. | `source`: Quellbild als `ARGB`<br>`target`: Zielbild als `ARGB`, gleiche Länge wie `source`<br>`size`: Stützstellen je Achse, mindestens 2 | angepasste LUT | – |
| `static int apply(PaletteMatchTool.CubeLut lut, int argb)` | Wendet eine LUT auf einen Farbwert an. | `lut`: LUT<br>`argb`: Farbe als `ARGB` | Ergebnisfarbe als `ARGB` mit unverändertem Alpha | – |
| `static String toCube(PaletteMatchTool.CubeLut lut)` | Schreibt die LUT im Format `.cube` (Rot läuft am schnellsten). | `lut`: LUT | Textinhalt der Datei | – |
| `static double deltaE(int a, int b)` | CIE-76-Farbabstand zwischen zwei `ARGB`-Farben in CIELAB (D65). | `a`: erste Farbe<br>`b`: zweite Farbe | Delta-E nach CIE 1976 | – |

## `PaletteMatchTool.CubeLut`

```text
static final record PaletteMatchTool.CubeLut
```

Fertige 3D-LUT.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `size` | `int` | Stützstellen je Achse, mindestens 2 |
| `values` | `double[]` | Stützwerte im Bereich `[0, 1]`, Länge `3 * size^3`; Index `3 * (r + size * (g + size * b)) + c` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CubeLut(int size, double[] values)` | – | `size`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int size()` | – | – | – | – |
| `double[] values()` | – | – | – | – |

## `ParallaxHeightShadow`

```text
final class ParallaxHeightShadow
```

2D-Heightmap-Self-Shadowing (`#1453`): Von jedem Texel wird in Richtung des Punktlichts marschiert; liegt die Höhenkarte unterwegs über dem Lichtstrahl, ist der Texel verschattet. Koordinaten sind Texel (Zeile 0 = `y = 0`), Höhen `0..1` werden mit `heightScale` in Texel umgerechnet. Die optionale Höhenkarte liegt als `name_h.png` neben dem Albedo.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uHeightMap; uniform float uScale; uniform vec3 uLight; out vec4 fragColor; void main() { ivec2 size = textureSize(uHeightMap, 0); ivec2 px = ivec2(gl_FragCoord.xy); float h0 = texelFetch(uHeightMap, px, 0).r * uScale; vec2 to = uLight.xy - gl_FragCoord.xy; float dist = length(to); float visible = 1.0; for (float t = 0.5; t < dist; t += 0.5) { float ray = h0 + (uLight.z - h0) * (t / dist); if (ray > uScale) { break; } ivec2 q = ivec2(floor(gl_FragCoord.xy + to * (t / dist))); if (q.x < 0 \|\| q.y < 0 \|\| q.x >= size.x \|\| q.y >= size.y) { break; } if (texelFetch(uHeightMap, q, 0).r * uScale > ray + 1e-4) { visible = 0.0; break; } } fragColor = vec4(visible, 0.0, 0.0, 1.0); } "` | GLSL-Pendant zu `visibility`: Höhenkarte als `R32F`-Textur, Ausgabe R = 0 oder 1. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolveHeightMapPath(Path albedo)` | Pfad der zugehörigen Höhenkarte (`stein.png` zu `stein_h.png`). | `albedo`: Albedo-Datei | Schwesterpfad mit Suffix `_h.png` | – |
| `static Optional<HeightGrid> load(Path albedo)` | Lädt die optionale Höhenkarte zu einem Albedo. | `albedo`: Albedo-Datei | Höhenkarte (Zeile 0 = oberste Bildzeile) oder leer, wenn keine `_h.png` existiert | `IOException`: wenn die vorhandene Datei nicht gelesen oder dekodiert werden kann |
| `static float[] visibility(HeightGrid grid, double heightScale, double lightX, double lightY, double lightZ)` | Berechnet die Sichtbarkeit jedes Texels zum Punktlicht. | `grid`: Höhenkarte<br>`heightScale`: Höhe in Texeln beim Wert `1`<br>`lightX`: Licht x in Texeln<br>`lightY`: Licht y in Texeln<br>`lightZ`: Lichthöhe in Texeln | je Texel `1` (beleuchtet) oder `0` (verschattet) | – |

## `ParallaxOcclusionPass`

```text
final class ParallaxOcclusionPass implements AutoCloseable
```

Parallax-Occlusion-Mapping mit Selbstverschattung (`#1718`) auf einem Quad in der Ebene `z = 0`, `x, y ∈ [−1, 1]`. Die Höhenkarte (Rot, `1` = Quad-Oberfläche) wird im Tangentenraum abgetastet; Strahlen, die den UV-Bereich vor einem Treffer verlassen, werden verworfen (Silhouette). Die Fragment-Tiefe entspricht dem Trefferpunkt. Verlangt einen aktuellen GL-Kontext; Ziel mit Tiefenpuffer ist erlaubt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParallaxOcclusionPass()` | Kompiliert den Shader (verlangt einen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void draw(Matrix4f viewProj, Vector3f camera, Vector3f light, float heightScale, int albedo, int height, boolean selfShadow)` | Zeichnet das Quad in das gebundene Ziel. | `viewProj`: View-Projektion<br>`camera`: Kameraposition<br>`light`: Richtung zum Licht<br>`heightScale`: Relieftiefe in Welteinheiten (`0` = flach)<br>`albedo`: Farbtextur<br>`height`: Höhenkarte<br>`selfShadow`: Selbstverschattung | – | – |
| `void close()` | – | – | – | – |

## `ParticleEmitterNode`

```text
class ParticleEmitterNode extends SpriteNode
```

Scene-graph emitter node wrapping a `ParticleSystem` for built-in atmospheric presets (snow, rain, fireflies, sakura blossoms, sparks) with smooth fade intensity and dialogue-box collision support.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleEmitterNode(String id, ParticleEmitterNode.EffectKind effectKind, int count)` | Creates a `ParticleEmitterNode` over the default `1920x1080` stage. | `id`: node identifier (nullable)<br>`effectKind`: atmospheric effect preset (non-null)<br>`count`: target particle count (`>= 1`) | – |
| `ParticleEmitterNode(String id, ParticleEmitterNode.EffectKind effectKind, int count, float width, float height)` | Creates a `ParticleEmitterNode` with explicit emitter canvas bounds. | `id`: node identifier (nullable)<br>`effectKind`: atmospheric effect preset (non-null)<br>`count`: target particle count (`>= 1`)<br>`width`: emitter width in logical pixels (`> 0`)<br>`height`: emitter height in logical pixels (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void configureEffect(ParticleEmitterNode.EffectKind kind, int count)` | Reconfigures this node's active particle preset and particle pool size. | `kind`: effect preset (non-null)<br>`count`: particle count (`>= 1`) | – | – |
| `void setCollisionFloorY(Float floorY, boolean bounce)` | Sets collision floor Y coordinate (for example, dialogue textbox top edge) across all emitters. | `floorY`: surface Y coordinate in logical pixels, or `null` to disable<br>`bounce`: `true` to bounce slightly, `false` to melt cleanly | – | – |
| `void update(double dt)` | Advances particle physics simulation by `dt` seconds. | `dt`: frame delta in seconds | – | – |
| `ParticleSystem getParticleSystem()` | Returns the backing `ParticleSystem`. | – | backing `ParticleSystem` | – |
| `int getActiveParticleCount()` | Returns total active particles currently managed by this node. | – | active particle count | – |
| `ParticleEmitterNode.EffectKind getEffectKind()` | Returns the configured `EffectKind`. | – | configured `EffectKind` | – |
| `void setIntensity(float intensity)` | Sets emitter blend intensity in `[0.0f, 1.0f]`. | `intensity`: intensity in `[0, 1]` | – | – |
| `float getIntensity()` | Returns current emitter intensity in `[0, 1]`. | – | intensity in `[0, 1]` | – |

## `ParticleEmitterNode.EffectKind`

```text
static final enum ParticleEmitterNode.EffectKind
```

Built-in atmospheric emitter effect presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW` | Drifting snow crystals. |
| `RAIN` | Slanted rain streaks. |
| `FIREFLIES` | Glowing ambient fireflies / motes. |
| `SAKURA` | Drifting cherry blossom petals. |
| `SPARKS` | Rising warm embers / sparks. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ParticleEmitterNode.EffectKind[] values()` | – | – | – | – |
| `static ParticleEmitterNode.EffectKind valueOf(String name)` | – | `name` | – | – |

## `ParticleSystem`

```text
final class ParticleSystem implements CustomDisplayable
```

GPU-batchable and headless-simulatable 2D particle and weather system for KAGAYAKI. Manages one or more `ParticleEmitter` instances across built-in presets (`EmitterKind#SNOW_BLOSSOM`, `EmitterKind#RAIN`, `EmitterKind#CHERRY_BLOSSOM`, `EmitterKind#SPARKS`, `EmitterKind#DUST`). Implements `CustomDisplayable` so the system can attach cleanly to the `SceneGraph#LAYER_FOREGROUND` (`Z = 100`) layer via `attachToForeground(SceneGraph)` or render directly through `RenderPipeline2D`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WIDTH` | `float` | `1920.0` | Default logical simulation canvas width in pixels. |
| `DEFAULT_HEIGHT` | `float` | `1080.0` | Default logical simulation canvas height in pixels. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleSystem()` | Creates an empty `ParticleSystem` configured for `1920x1080`. | – | – |
| `ParticleSystem(float width, float height)` | Creates a `ParticleSystem` with explicit preferred bounds. | `width`: logical width in pixels (`> 0`)<br>`height`: logical height in pixels (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ParticleSystem.ParticleEmitter snowBlossom(int count, float speed, float windX)` | Creates a `SnowBlossom`-style gentle falling snow/blossom emitter across `1920x1080`. | `count`: number of particles (`>= 0`)<br>`speed`: nominal downward fall speed in px/s<br>`windX`: horizontal wind speed in px/s | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter snowBlossom(int count, float speed, float windX, Random random)` | Creates a `SnowBlossom`-style emitter using an explicit `Random` source. | `count`: number of particles (`>= 0`)<br>`speed`: nominal downward fall speed in px/s<br>`windX`: horizontal wind speed in px/s<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter rain(int count, float speed, float windX)` | Creates a fast directional `RAIN` streak emitter across `1920x1080`. | `count`: number of raindrops (`>= 0`)<br>`speed`: nominal downward rain speed in px/s<br>`windX`: horizontal wind velocity in px/s | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter rain(int count, float speed, float windX, Random random)` | Creates a `RAIN` emitter using an explicit `Random` source. | `count`: number of raindrops (`>= 0`)<br>`speed`: nominal downward rain speed in px/s<br>`windX`: horizontal wind velocity in px/s<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter cherryBlossoms(int count)` | Creates a `CHERRY_BLOSSOM` sakura petal emitter with tumbling rotation and gentle wind sway. | `count`: number of sakura petals (`>= 0`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter cherryBlossoms(int count, Random random)` | Creates a `CHERRY_BLOSSOM` emitter using an explicit `Random` source. | `count`: number of sakura petals (`>= 0`)<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter sparks(int count)` | Creates an upward-rising glowing `SPARKS` ember emitter across `1920x1080`. | `count`: number of sparks (`>= 0`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter sparks(int count, Random random)` | Creates a `SPARKS` emitter using an explicit `Random` source. | `count`: number of sparks (`>= 0`)<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter dust(int count)` | Creates a slow ambient floating `DUST` mote emitter across `1920x1080`. | `count`: number of dust motes (`>= 0`) | configured `ParticleEmitter` | – |
| `static ParticleSystem.ParticleEmitter dust(int count, Random random)` | Creates a `DUST` emitter using an explicit `Random` source. | `count`: number of dust motes (`>= 0`)<br>`random`: RNG source (nullable; defaults to a new `Random`) | configured `ParticleEmitter` | – |
| `ParticleSystem addEmitter(ParticleSystem.ParticleEmitter emitter)` | Registers an emitter with this particle system. | `emitter`: emitter to add (non-null) | `this` for fluent chaining | – |
| `boolean removeEmitter(ParticleSystem.ParticleEmitter emitter)` | Removes an emitter from this particle system. | `emitter`: emitter to remove | `true` if present and removed | – |
| `void clearEmitters()` | Removes all emitters from this particle system. | – | – | – |
| `List<ParticleSystem.ParticleEmitter> getEmitters()` | Returns unmodifiable list of registered emitters. | – | unmodifiable list of registered emitters | – |
| `int getTotalParticleCount()` | Returns total number of particles across all registered emitters. | – | total number of particles across all registered emitters | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void render(RenderPipeline2D pipeline)` | Renders all active emitters directly into `pipeline` at full opacity over `1920x1080`. | `pipeline`: active 2D rendering pipeline | – | – |
| `void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)` | – | `pipeline`<br>`bounds`<br>`alpha`<br>`colorMatrix` | – | – |
| `float getPreferredWidth()` | – | – | – | – |
| `float getPreferredHeight()` | – | – | – | – |
| `SpriteNode toSceneNode(String id)` | Wraps this `ParticleSystem` inside a `SpriteNode` configured for foreground display. | `id`: optional node ID | configured `SpriteNode` | – |
| `SpriteNode attachToForeground(SceneGraph sceneGraph)` | Attaches this `ParticleSystem` onto `SceneGraph#LAYER_FOREGROUND` (`Z = 100`). | `sceneGraph`: target scene graph (non-null) | the newly attached `SpriteNode` | – |

## `ParticleSystem.EmitterKind`

```text
static final enum ParticleSystem.EmitterKind
```

Built-in atmospheric and FX particle presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW_BLOSSOM` | Snow Blossom option. |
| `RAIN` | Rain option. |
| `CHERRY_BLOSSOM` | Cherry Blossom option. |
| `SPARKS` | Sparks option. |
| `DUST` | Dust option. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ParticleSystem.EmitterKind[] values()` | – | – | – | – |
| `static ParticleSystem.EmitterKind valueOf(String name)` | – | `name` | – | – |

## `ParticleSystem.Particle`

```text
static final class ParticleSystem.Particle
```

Mutable simulation state for a single particle within a `ParticleEmitter`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `x` | `float` | – | Member value `x`. |
| `y` | `float` | – | Member value `y`. |
| `vx` | `float` | – | Member value `vx`. |
| `vy` | `float` | – | Member value `vy`. |
| `rotation` | `float` | – | Member value `rotation`. |
| `angularVelocity` | `float` | – | Member value `angularVelocity`. |
| `size` | `float` | – | Member value `size`. |
| `alpha` | `float` | – | Member value `alpha`. |
| `life` | `float` | – | Member value `life`. |
| `maxLife` | `float` | – | Member value `maxLife`. |
| `colorRgba` | `float[]` | – | Member value `colorRgba`. |
| `swayPhase` | `float` | – | Member value `swayPhase`. |
| `swayAmplitude` | `float` | – | Member value `swayAmplitude`. |
| `swayFrequency` | `float` | – | Member value `swayFrequency`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Particle(float x, float y, float vx, float vy, float rotation, float angularVelocity, float size, float alpha, float life, float maxLife, float[] colorRgba)` | Creates a particle initialized with full kinematic and visual attributes. | `x`: X coordinate in logical pixels<br>`y`: Y coordinate in logical pixels<br>`vx`: base horizontal velocity in px/s<br>`vy`: base vertical velocity in px/s<br>`rotation`: rotation angle in degrees<br>`angularVelocity`: angular velocity in deg/s<br>`size`: base size in logical pixels<br>`alpha`: opacity multiplier in `[0, 1]`<br>`life`: remaining lifetime in seconds<br>`maxLife`: maximum lifetime in seconds (`<= 0` for immortal wrap-around)<br>`colorRgba`: 4-element straight RGBA array `[r, g, b, a]` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float getX()` | Returns the x value. | – | the resulting value | – |
| `float getY()` | Returns the y value. | – | the resulting value | – |
| `float getVx()` | Returns the vx value. | – | the resulting value | – |
| `float getVy()` | Returns the vy value. | – | the resulting value | – |
| `float getRotation()` | Returns the rotation value. | – | the resulting value | – |
| `float getAngularVelocity()` | Returns the angularVelocity value. | – | the resulting value | – |
| `float getSize()` | Returns the size value. | – | the resulting value | – |
| `float getAlpha()` | Returns the alpha value. | – | the resulting value | – |
| `float getLife()` | Returns the life value. | – | the resulting value | – |
| `float getMaxLife()` | Returns the maxLife value. | – | the resulting value | – |
| `float[] getColorRgba()` | Returns the colorRgba value. | – | the resulting value | – |

## `ParticleSystem.ParticleEmitter`

```text
static final class ParticleSystem.ParticleEmitter
```

Configurable emitter simulating and rendering a fixed pool of `Particle` instances with wind, sinusoidal sway, lifetime respawn, and wrap-around within logical canvas bounds.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParticleEmitter(ParticleSystem.EmitterKind kind, List<ParticleSystem.Particle> particles, float boundsWidth, float boundsHeight, float speed, float windX, Random random)` | Creates an emitter with explicit particle list and bounds. | `kind`: emitter preset classification<br>`particles`: initial particle pool<br>`boundsWidth`: logical wrap width in pixels (`> 0`)<br>`boundsHeight`: logical wrap height in pixels (`> 0`)<br>`speed`: nominal particle speed in px/s<br>`windX`: global horizontal wind velocity in px/s<br>`random`: random generator used on particle respawn | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCollisionFloorY(Float floorY, boolean bounce, float restitution)` | Configures an optional horizontal surface Y coordinate (such as the top edge of the ADV dialogue box) where snow, rain, or blossom particles either bounce slightly or melt/respawn on impact. | `floorY`: surface Y coordinate in logical pixels, or `null` to disable<br>`bounce`: `true` to bounce briefly, `false` to melt/respawn immediately<br>`restitution`: vertical bounce damping factor in `[0, 1]` | – | – |
| `Float getCollisionFloorY()` | Returns the configured collision floor Y coordinate, or `null` if disabled. | – | collision floor Y coordinate or `null` | – |
| `void update(double dt)` | Advances all particles in this emitter by `dt` seconds, applying velocity, wind, sinusoidal sway, angular rotation, optional floor-surface collision, lifetime respawn, and wrap-around. | `dt`: elapsed frame delta in seconds | – | – |
| `void render(RenderPipeline2D pipeline, Rect2f bounds, float alpha, ColorMatrix4f colorMatrix)` | Renders all particles belonging to this emitter using `RenderPipeline2D`. | `pipeline`: active 2D render pipeline<br>`bounds`: destination bounds offset/scale (defaults to `(0,0,boundsWidth,boundsHeight)`)<br>`alpha`: inherited opacity multiplier in `[0, 1]`<br>`colorMatrix`: inherited 4x4 premultiplied color transformation matrix | – | – |
| `ParticleSystem.EmitterKind getKind()` | Returns the kind value. | – | the resulting value | – |
| `List<ParticleSystem.Particle> getParticles()` | Returns the particles value. | – | the resulting value | – |
| `int getParticleCount()` | Returns the particleCount value. | – | the resulting value | – |
| `float getBoundsWidth()` | Returns the boundsWidth value. | – | the resulting value | – |
| `float getBoundsHeight()` | Returns the boundsHeight value. | – | the resulting value | – |
| `ParticleSystem.ParticleEmitter setBounds(float width, float height)` | Executes `setBounds`. | `width`: the width argument<br>`height`: the height argument | the resulting value | – |
| `float getWindX()` | Returns the windX value. | – | the resulting value | – |
| `ParticleSystem.ParticleEmitter setWindX(float windX)` | Sets the windX value. | `windX`: the windX argument | the resulting value | – |
| `float getSpeed()` | Returns the speed value. | – | the resulting value | – |
| `ParticleSystem.ParticleEmitter setSpeed(float speed)` | Sets the speed value. | `speed`: the speed argument | the resulting value | – |
| `Texture getTexture()` | Returns the texture value. | – | the resulting value | – |
| `ParticleSystem.ParticleEmitter setTexture(Texture texture)` | Sets the texture value. | `texture`: the texture argument | the resulting value | – |
| `boolean isActive()` | Returns whether active is active. | – | the resulting value | – |
| `ParticleSystem.ParticleEmitter setActive(boolean active)` | Sets the active value. | `active`: the active argument | the resulting value | – |

## `PathSegment2D`

```text
interface PathSegment2D
```

Ein Segment einer 2D-Bahn über dem Parameter `u in [0, 1]` (`#1077`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] point(double u)` | Punkt der Bahn. | `u`: Parameter in `[0, 1]` | `{x, y}` | – |
| `double[] derivative(double u)` | Erste Ableitung nach `u`. | `u`: Parameter in `[0, 1]` | `{dx, dy}` | – |
| `double[] secondDerivative(double u)` | Zweite Ableitung nach `u`. | `u`: Parameter in `[0, 1]` | `{ddx, ddy}` | – |
| `static PathSegment2D bezier(double... p)` | Kubisches Bezier-Segment. | `p`: Kontrollpunkte als `x0, y0, ..., x3, y3` | Segment | `IllegalArgumentException`: wenn nicht genau acht Werte übergeben werden |
| `static PathSegment2D hermite(double x0, double y0, double mx0, double my0, double x1, double y1, double mx1, double my1)` | Kubisches Hermite-Segment. | `x0`: Start X<br>`y0`: Start Y<br>`mx0`: Starttangente X<br>`my0`: Starttangente Y<br>`x1`: Ende X<br>`y1`: Ende Y<br>`mx1`: Endtangente X<br>`my1`: Endtangente Y | Segment | – |

## `PathTracedLightmapBaker`

```text
final class PathTracedLightmapBaker
```

Progressiver Pfadtracing-Lightmapper (`#4643`) auf CPU-Basis (reines Java, parallel über Texel): Berechnet je Lightmap-Texel die einfallende, kosinusgewichtete Strahldichte `E/π` (albedo-unabhängig) über eine `LightmapBvh` mit Russian Roulette und direkter Lichtabtastung (Next Event Estimation) an Flächenlichtern. Samples werden progressiv akkumuliert (`accumulate`), bis die Ziel-Varianz erreicht ist (`bakeUntil`). Die erste Bounce-Richtung stammt aus einer je Texel Owen-skalierten, indexgemischten Sobol-(0,2)-Folge, die Lichtproben sind geschichtet, alle weiteren Zufallszahlen kommen aus einem Hash — das Ergebnis ist deterministisch und unabhängig von der Thread-Zahl. Ein Sample kann mehrere Pfade enthalten (`pathsPerSample`, Branched Path Tracing). Einschränkung: Es läuft kein Compute-Shader — OpenGL 4.1 (macOS) kennt keine Compute-Shader. Die Algorithmik (BVH-Traversierung, Russian Roulette, Akkumulation) entspricht der GPU-Variante, ist aber nur als Java-Referenz implementiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PathTracedLightmapBaker(List<PathTracedLightmapBaker.Surface> surfaces, int texelsPerSide, boolean russianRoulette, int maxDepth, int pathsPerSample, long seed)` | Erzeugt den Baker. | `surfaces`: Szene (Fläche `i` belegt die Dreiecke `2i` und `2i+1`)<br>`texelsPerSide`: Texel je Seite und gebackener Fläche<br>`russianRoulette`: Russian Roulette ab dem dritten Bounce (sonst feste Tiefe `maxDepth`)<br>`maxDepth`: maximale Zahl der Bounces<br>`pathsPerSample`: Pfade je Sample (Branched Path Tracing: gemeinsam geschichtete erste Richtungen, Mittelwert der Pfade); 1 = klassisch ein Pfad je Sample<br>`seed`: Zufallsstartwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PathTracedLightmapBaker.Surface> cornellBox()` | Erzeugt die Cornell-Box (Raum \[0,1\]³, rote linke und grüne rechte Wand, Deckenlicht, hohe und niedrige Box). | – | Flächenliste (Lichtquelle als letzte Fläche, ohne Lightmap) | – |
| `int texelCount()` | Liefert die Zahl der Texel in der Lightmap. | – | Texelzahl | – |
| `int atlasWidth()` | Liefert die Atlasbreite (gebackene Flächen nebeneinander). | – | Breite in Texeln | – |
| `int atlasHeight()` | Liefert die Atlashöhe. | – | Höhe in Texeln | – |
| `int samplesPerTexel()` | Liefert die bisher akkumulierten Samples je Texel. | – | Samples pro Pixel (jedes Sample enthält `pathsPerSample()` Pfade) | – |
| `int pathsPerSample()` | Liefert die Zahl der Pfade je Sample. | – | Pfade je Sample | – |
| `LightmapBvh bvh()` | Liefert das Dreiecks-BVH (zu Testzwecken). | – | BVH | – |
| `void accumulate(int samples)` | Akkumuliert weitere Samples für alle Texel (parallel). | `samples`: Zahl zusätzlicher Samples je Texel | – | – |
| `int bakeUntil(double targetRelativeStdError, int batch, int maxSpp)` | Backt progressiv in Blöcken, bis die mittlere relative Standardabweichung des Mittelwerts die Ziel-Varianz unterschreitet oder `maxSpp` erreicht ist. | `targetRelativeStdError`: Ziel für `meanRelativeStdError()`<br>`batch`: Samples je Durchlauf<br>`maxSpp`: harte Obergrenze der Samples je Texel | erreichte Samples je Texel | – |
| `double meanRelativeStdError()` | Liefert den Mittelwert der relativen Standardabweichung des Texel-Mittelwerts (aus der Luminanzvarianz). | – | relativer Standardfehler; `Infinity` vor dem zweiten Sample | – |
| `float[] image()` | Liefert das Lightmap-Bild (RGB je Texel, Zeile für Zeile, gebackene Flächen nebeneinander). | – | `float[atlasWidth * atlasHeight * 3]` | – |
| `static double relativeRmse(float[] image, float[] reference)` | Relativer RMSE zweier Bilder: `sqrt(mean((a-b)²)) / mean(ref)` über alle Kanalwerte. | `image`: Testbild<br>`reference`: Referenzbild | relativer RMSE (0,01 = 1 %) | – |

## `PathTracedLightmapBaker.Surface`

```text
static final record PathTracedLightmapBaker.Surface
```

Beidseitig diffuse Parallelogramm-Fläche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `origin` | `double[]` | Ursprung (3) |
| `edgeU` | `double[]` | erste Kante (3) |
| `edgeV` | `double[]` | zweite Kante (3) |
| `albedo` | `double[]` | diffuse Reflexion RGB (3) |
| `emission` | `double[]` | Strahldichte RGB (3); alles 0 = keine Lichtquelle |
| `baked` | `boolean` | `true`, wenn die Fläche Lightmap-Texel erhält |
| `normal` | `double[]` | Einheitsnormale (3) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Surface(String name, double[] origin, double[] edgeU, double[] edgeV, double[] albedo, double[] emission, boolean baked, double[] normal)` | – | `name`<br>`origin`<br>`edgeU`<br>`edgeV`<br>`albedo`<br>`emission`<br>`baked`<br>`normal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PathTracedLightmapBaker.Surface of(String name, double[] origin, double[] edgeU, double[] edgeV, double[] albedo, double[] emission, boolean baked, double[] reference, boolean towardReference)` | Erzeugt eine Fläche, deren Normale zur Referenzseite zeigt (bzw. von ihr weg). | `name`: Name<br>`origin`: Ursprung<br>`edgeU`: erste Kante<br>`edgeV`: zweite Kante<br>`albedo`: Albedo RGB<br>`emission`: Emission RGB<br>`baked`: mit Lightmap<br>`reference`: Referenzpunkt (3)<br>`towardReference`: `true`: Normale zeigt zum Referenzpunkt, sonst von ihm weg | Fläche | – |
| `double area()` | Liefert den Flächeninhalt. | – | Fläche | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double[] origin()` | – | – | – | – |
| `double[] edgeU()` | – | – | – | – |
| `double[] edgeV()` | – | – | – | – |
| `double[] albedo()` | – | – | – | – |
| `double[] emission()` | – | – | – | – |
| `boolean baked()` | – | – | – | – |
| `double[] normal()` | – | – | – | – |

## `PbrLighting`

```text
final class PbrLighting
```

Gemeinsame PBR-Beleuchtung (`#1631`): Cook-Torrance mit GGX-Verteilung, Smith-Schlick-Geometrie und Schlick-Fresnel für Metallic/Roughness-Materialien und Punktlichter (Radiusabfall wie bei `ClusteredForwardPlus`). Forward+ und Deferred-Hybrid benutzen dieselbe Funktion — in Java als CPU-Referenz (`shade`) und als GLSL-Baustein (`GLSL`) —, deshalb unterscheiden sich beide Pfade nur durch die Herkunft der Oberflächenwerte (Vertex-Attribute bzw. G-Buffer). Alle Positionen und Richtungen liegen im View-Space, die Kamera sitzt im Ursprung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `AMBIENT` | `float` | `0.03` | Konstante Umgebungsbeleuchtung (Anteil von `albedo · ao`). |
| `MIN_ROUGHNESS` | `float` | `0.04` | Untere Roughness-Grenze (verhindert Singularitäten der GGX-Verteilung). |
| `GLSL` | `String` | `"uniform samplerBuffer uLights; uniform usamplerBuffer uClusters; uniform usamplerBuffer uIndices; uniform vec2 uViewport; uniform float uNear; uniform float uLogFarOverNear; const float PBR_PI = 3.14159265358979; const uvec3 PBR_GRID = uvec3(16u, 9u, 24u); vec3 pbrLight(int li, vec3 p, vec3 v, vec3 n, vec3 albedo, float roughness, float metallic, vec3 f0) { vec4 positionRadius = texelFetch(uLights, li * 4); vec3 toLight = positionRadius.xyz - p; float dist = length(toLight); if (dist >= positionRadius.w \|\| dist == 0.0) { return vec3(0.0); } vec3 color = texelFetch(uLights, li * 4 + 1).rgb; vec3 l = toLight / dist; float x = dist / positionRadius.w; float att = (1.0 - x * x) * (1.0 - x * x); float nl = max(dot(n, l), 0.0); if (nl <= 0.0) { return vec3(0.0); } vec3 h = normalize(v + l); float nv = max(dot(n, v), 1.0e-4); float nh = max(dot(n, h), 0.0); float vh = max(dot(v, h), 0.0); float a = roughness * roughness; float a2 = a * a; float dd = nh * nh * (a2 - 1.0) + 1.0; float distribution = a2 / (PBR_PI * dd * dd); float k = (roughness + 1.0) * (roughness + 1.0) / 8.0; float geometry = (nv / (nv * (1.0 - k) + k)) * (nl / (nl * (1.0 - k) + k)); vec3 fresnel = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0); vec3 specular = distribution * geometry * fresnel / (4.0 * nv * nl + 1.0e-4); vec3 kd = (1.0 - fresnel) * (1.0 - metallic); return (kd * albedo / PBR_PI + specular) * color * (att * nl); } vec3 shadePbr(vec3 p, vec3 n, vec3 albedo, float roughness, float metallic, float ao, vec3 emissive) { roughness = max(roughness, 0.04); vec3 v = normalize(-p); vec3 f0 = mix(vec3(0.04), albedo, metallic); float depth = -p.z; uint slice = uint(clamp(floor(log(depth / uNear) / uLogFarOverNear * float(PBR_GRID.z)), 0.0, float(PBR_GRID.z - 1u))); uvec2 tile = uvec2(clamp(gl_FragCoord.xy / uViewport * vec2(PBR_GRID.xy), vec2(0.0), vec2(PBR_GRID.xy) - 1.0)); int cluster = int(tile.x + PBR_GRID.x * (tile.y + PBR_GRID.y * slice)); uvec2 oc = texelFetch(uClusters, cluster).xy; vec3 sum = vec3(0.0); for (uint i = 0u; i < oc.y; ++i) { sum += pbrLight(int(texelFetch(uIndices, int(oc.x + i)).x), p, v, n, albedo, roughness, metallic, f0); } return sum + albedo * (0.03 * ao) + emissive; } "` | GLSL-Baustein (GLSL 4.10, ohne `#version`): deklariert die Cluster-Puffer (`uLights`, `uClusters`, `uIndices`), `uViewport`, `uNear`, `uLogFarOverNear` und liefert `vec3 shadePbr(vec3 viewPos, vec3 n, vec3 albedo, float roughness, float metallic, float ao, vec3 emissive)`; die Lichter werden über die Clustergitter-Suche von `ClusteredForwardPlus` gefunden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] shade(PbrLighting.Surface surface, float[] pos, List<PbrLighting.Light> lights)` | Beleuchtet einen Punkt (CPU-Referenz, `float`-Arithmetik wie im Shader). | `surface`: Oberfläche<br>`pos`: View-Space-Position des Punkts<br>`lights`: Lichter | Radianz `(r, g, b)` (HDR, linear) | – |

## `PbrLighting.Light`

```text
static final record PbrLighting.Light
```

Punktlicht im View-Space.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `z` | `float` | Position Z |
| `radius` | `float` | Reichweite (der Abfall endet bei `radius`) |
| `r` | `float` | Farbe rot (inklusive Intensität) |
| `g` | `float` | Farbe grün |
| `b` | `float` | Farbe blau |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Light(float x, float y, float z, float radius, float r, float g, float b)` | – | `x`<br>`y`<br>`z`<br>`radius`<br>`r`<br>`g`<br>`b` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float radius()` | – | – | – | – |
| `float r()` | – | – | – | – |
| `float g()` | – | – | – | – |
| `float b()` | – | – | – | – |

## `PbrLighting.Surface`

```text
static final record PbrLighting.Surface
```

Oberflächenwerte eines Punkts (Metallic/Roughness-Workflow).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `albedo` | `float[]` | Basisfarbe `(r, g, b)` in `0..1` |
| `normal` | `float[]` | Normale (View-Space, normalisiert) |
| `roughness` | `float` | Rauheit `0..1` |
| `metallic` | `float` | Metallizität `0..1` |
| `ao` | `float` | Umgebungsverdeckung `0..1` |
| `emissive` | `float[]` | Eigenleuchten `(r, g, b)` (HDR) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Surface(float[] albedo, float[] normal, float roughness, float metallic, float ao, float[] emissive)` | – | `albedo`<br>`normal`<br>`roughness`<br>`metallic`<br>`ao`<br>`emissive` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] albedo()` | – | – | – | – |
| `float[] normal()` | – | – | – | – |
| `float roughness()` | – | – | – | – |
| `float metallic()` | – | – | – | – |
| `float ao()` | – | – | – | – |
| `float[] emissive()` | – | – | – | – |

## `PcssShadow`

```text
final class PcssShadow
```

Percentage-Closer Soft Shadows mit Blocker-Search (`#1630`, Fernando 2005): Je Pixel wird der mittlere Okkluder-Abstand zur Lichtquelle bestimmt und der Poisson-Disk-Filterradius der Schattenabfrage daraus physikalisch skaliert — die Penumbra weitet sich mit dem Abstand zwischen Okkluder und Empfänger auf, Kontaktschatten bleiben scharf. Ablauf je Empfängerpunkt `(u, v, dR)` (`dR` = lineare Tiefe zur Lichtquelle): • Blocker-Search: `Settings#blockerSamples()` Poisson-Taps im Radius `Settings#searchRadiusUv()`; Texel mit `d < dR − bias` sind Blocker, `dB` ist ihr Mittelwert. Ohne Blocker ist der Punkt beleuchtet (`1`). • Penumbra: Filterradius `r = lightSizeUv · (dR − dB)` (orthografisch/direktional) bzw. `r = lightSizeUv · (dR − dB) / dB` (perspektivisch, Punkt-/Spotlicht). • PCF: `Settings#filterSamples()` Poisson-Taps im Radius `r`; Ergebnis ist der beleuchtete Anteil. Die Klasse enthält die CPU-Referenz (`shadow`) und denselben Algorithmus als GLSL-Fragment-Baustein (`glsl(Settings)`). Die Schattenkarte enthält lineare Tiefe (kein Hardware-Vergleich), die Abfrage nutzt `NEAREST`-Zugriffe auf Texelmitten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SAMPLES` | `int` | `128` | Maximale Anzahl Poisson-Taps. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] poissonDisk()` | Liefert die Poisson-Disk-Taps (Einheitskreis, Mitchell-Best-Candidate mit festem Seed). | – | `x0, y0, x1, y1, …` (`{@value #MAX_SAMPLES}` Punkte) | – |
| `static float penumbraRadius(PcssShadow.Settings settings, float receiver, float avgBlocker)` | Berechnet die Penumbra-Breite (Radius des Filterkerns) für gegebenen Okkluder-/Empfängerabstand. | `settings`: Parameter<br>`receiver`: Tiefe des Empfängers<br>`avgBlocker`: mittlere Blocker-Tiefe | Filterradius in UV | – |
| `static float shadow(PcssShadow.ShadowMap map, PcssShadow.Settings settings, float u, float v, float receiver)` | Liefert den beleuchteten Anteil eines Empfängerpunkts (CPU-Referenz). | `map`: Schattenkarte<br>`settings`: Parameter<br>`u`: Empfänger-U<br>`v`: Empfänger-V<br>`receiver`: Empfängertiefe | `0` (voll im Schatten) bis `1` (voll beleuchtet) | – |
| `static String glsl(PcssShadow.Settings settings)` | Erzeugt den GLSL-Baustein (GLSL 3.30): `float pcssShadow(sampler2D map, int mapSize, vec2 uv, float receiverDepth)` mit denselben Poisson-Taps und derselben Rechnung wie `shadow`. | `settings`: Parameter (werden als Konstanten eingesetzt) | GLSL-Quelltext ohne `#version` | – |

## `PcssShadow.Settings`

```text
static final record PcssShadow.Settings
```

Parameter des Verfahrens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lightSizeUv` | `float` | Lichtgröße in UV je Tiefeneinheit (orthografisch: Tangens des halben Lichtwinkels) |
| `searchRadiusUv` | `float` | Suchradius der Blocker-Search in UV |
| `blockerSamples` | `int` | Anzahl Taps der Blocker-Search (`1..``{@value #MAX_SAMPLES}`) |
| `filterSamples` | `int` | Anzahl Taps des PCF (`1..``{@value #MAX_SAMPLES}`) |
| `bias` | `float` | Tiefenversatz gegen Selbstverschattung |
| `perspective` | `boolean` | `true`: Penumbra zusätzlich durch `dB` geteilt (Punkt-/Spotlicht) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Settings(float lightSizeUv, float searchRadiusUv, int blockerSamples, int filterSamples, float bias, boolean perspective)` | Prüft die Parameter. | `lightSizeUv`: Lichtgröße<br>`searchRadiusUv`: Suchradius<br>`blockerSamples`: Blocker-Taps<br>`filterSamples`: PCF-Taps<br>`bias`: Tiefenversatz<br>`perspective`: perspektivisches Licht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float lightSizeUv()` | – | – | – | – |
| `float searchRadiusUv()` | – | – | – | – |
| `int blockerSamples()` | – | – | – | – |
| `int filterSamples()` | – | – | – | – |
| `float bias()` | – | – | – | – |
| `boolean perspective()` | – | – | – | – |

## `PcssShadow.ShadowMap`

```text
static final record PcssShadow.ShadowMap
```

Schattenkarte mit linearer Tiefe zur Lichtquelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `size` | `int` | Kantenlänge (quadratisch) |
| `depth` | `float[]` | lineare Tiefe, Zeile 0 zuerst (`size · size`); »kein Okkluder« = ein Wert größer als jeder Empfänger |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShadowMap(int size, float[] depth)` | Prüft die Größe. | `size`: Kantenlänge<br>`depth`: Tiefenwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float at(float u, float v)` | Liest die Tiefe an einer UV-Koordinate (nächster Texel, an den Rändern geklemmt). | `u`: horizontale Koordinate `0..1`<br>`v`: vertikale Koordinate `0..1` | Tiefe | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int size()` | – | – | – | – |
| `float[] depth()` | – | – | – | – |

## `PelvisAdjustSolver`

```text
final class PelvisAdjustSolver
```

Körperneigung und Hüftausgleich auf Hängen (`#4862`). Senkt das Becken auf den tieferen Fuß ab (mit kleiner Beuge-Reserve, damit die Knie unter einem konfigurierbaren Maximalwinkel, Standard `172°`, bleiben), neigt den Oberkörper bergauf und platziert beide Füße per analytischer Zwei-Gelenk-IK (`RigPose`) exakt auf dem Hang. Nicht thread-sicher (nutzt eine interne `RigPose`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PelvisAdjustSolver(SkeletonAsset skeleton, String hips, String spine, String upLegL, String legL, String footL, String upLegR, String legR, String footR)` | Erzeugt einen Solver mit Standardwerten (`maxKneeAngleDeg = 172°`, `slopeLeanFactor = 0.5`). | `skeleton`: Skelett<br>`hips`: Hüft-/Becken-Bone<br>`spine`: unterer Wirbelsäulen-Bone<br>`upLegL`: linker Oberschenkel<br>`legL`: linker Unterschenkel<br>`footL`: linker Fuß<br>`upLegR`: rechter Oberschenkel<br>`legR`: rechter Unterschenkel<br>`footR`: rechter Fuß | – |
| `PelvisAdjustSolver(SkeletonAsset skeleton, String hips, String spine, String upLegL, String legL, String footL, String upLegR, String legR, String footR, float maxKneeAngleDeg, float slopeLeanFactor)` | Erzeugt einen konfigurierbaren Hangausgleich-Solver. | `skeleton`: Skelett<br>`hips`: Hüft-/Becken-Bone<br>`spine`: unterer Wirbelsäulen-Bone<br>`upLegL`: linker Oberschenkel<br>`legL`: linker Unterschenkel<br>`footL`: linker Fuß<br>`upLegR`: rechter Oberschenkel<br>`legR`: rechter Unterschenkel<br>`footR`: rechter Fuß<br>`maxKneeAngleDeg`: maximaler Knie-Innenwinkel in Grad (in `(90, 179]`)<br>`slopeLeanFactor`: Anteil der Hangneigung, um den der Oberkörper bergauf geneigt wird | `IllegalArgumentException`: bei ungültigen Parametern oder unbekannten Bones |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PelvisAdjustSolver.Result solve(PoseBuffer pose, int poseIndex, float leftGroundY, float rightGroundY, float slopeAngleRad)` | Passt Becken, Oberkörperneigung und beide Beine in-place an die Hanghöhen an. | `pose`: Pose-Puffer (wird verändert)<br>`poseIndex`: Pose-Index<br>`leftGroundY`: Bodenhöhe unter dem linken Fuß<br>`rightGroundY`: Bodenhöhe unter dem rechten Fuß<br>`slopeAngleRad`: Hangwinkel in Radiant (positiv = ansteigend in `+Z`) | berechnete Absenkung, Neigung und Knie-Innenwinkel | – |

## `PelvisAdjustSolver.Result`

```text
static final record PelvisAdjustSolver.Result
```

Ergebnis des Hangausgleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pelvisDrop` | `float` | Absenkung des Beckens in Metern (&ge; 0) |
| `spineTiltRad` | `float` | Oberkörper-Neigung bergauf in Radiant |
| `leftKneeAngleDeg` | `float` | Innenwinkel des linken Knies in Grad |
| `rightKneeAngleDeg` | `float` | Innenwinkel des rechten Knies in Grad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(float pelvisDrop, float spineTiltRad, float leftKneeAngleDeg, float rightKneeAngleDeg)` | – | `pelvisDrop`<br>`spineTiltRad`<br>`leftKneeAngleDeg`<br>`rightKneeAngleDeg` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float pelvisDrop()` | – | – | – | – |
| `float spineTiltRad()` | – | – | – | – |
| `float leftKneeAngleDeg()` | – | – | – | – |
| `float rightKneeAngleDeg()` | – | – | – | – |

## `PeriodicGradientNoise3D`

```text
final class PeriodicGradientNoise3D
```

Periodisches 3D-Gradientrauschen für driftende Nebeldichte im Froxel-Volumen (`#1759`). Das Gitter wird auf jeder Achse mit der Periode `P` umgebrochen. Dadurch ist `f(x + P) = f(x)` ohne Schnittkante im Volumen, und die Kurve bleibt an den Gitterrändern stetig. Ein Drift entlang der z-Achse wird über eine Phase in `[0, 1)` gesteuert: Die Phase verschiebt z um `phase · P`, bei Phase 1 ist das Ergebnis wieder das von Phase 0. Die Anbindung an die Injektion in `FroxelVolumetricFog` fehlt in diesem Paket.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PeriodicGradientNoise3D(int period, long seed)` | Erzeugt ein periodisches Rauschfeld. | `period`: Periode des Gitters auf jeder Achse, größer oder gleich 2<br>`seed`: Seed für die Gradienten | `IllegalArgumentException`: bei einer Periode kleiner 2 |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double noise(double x, double y, double z)` | Rauschwert an einem Punkt, ungefähr im Bereich `[-1, 1]`. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate | periodischer Rauschwert | – |
| `double driftingNoise(double x, double y, double z, double phase)` | Rauschen mit Drift entlang z. Die Phase läuft von 0 bis 1 und schließt sich nahtlos. | `x`: x-Koordinate<br>`y`: y-Koordinate<br>`z`: z-Koordinate<br>`phase`: Phase in `[0, 1)`, Schleife über die Periode | periodischer Rauschwert | – |
