# `de.swfdtf.graphics`: VulkanDevice.QueueFamilies bis XpbdParticleSolver2D

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VulkanDevice.QueueFamilies`

```text
static final record VulkanDevice.QueueFamilies
```

Gewählte Queue-Familien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `graphics` | `int` | Grafik-Familie |
| `compute` | `int` | Compute-Familie |
| `transfer` | `int` | Transfer-Familie |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueFamilies(int graphics, int compute, int transfer)` | – | `graphics`<br>`compute`<br>`transfer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean asyncCompute()` | Gibt an, ob Compute auf einer eigenen Familie läuft. | – | `true` bei asynchronem Compute | – |
| `boolean dedicatedTransfer()` | Gibt an, ob Transfers auf einer eigenen Familie laufen. | – | `true` bei dedizierter Transfer-Familie | – |
| `List<Integer> distinct()` | Liefert die verschiedenen Familien in der Reihenfolge Grafik, Compute, Transfer. | – | eindeutige Familienindizes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int graphics()` | – | – | – | – |
| `int compute()` | – | – | – | – |
| `int transfer()` | – | – | – | – |

## `VulkanDevice.VulkanUnavailableException`

```text
static final class VulkanDevice.VulkanUnavailableException extends RuntimeException
```

Kein passendes Gerät bzw. kein Loader vorhanden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanUnavailableException(String message, Throwable cause)` | Erzeugt die Ausnahme. | `message`: Grund<br>`cause`: Ursache oder `null` | – |

## `VulkanDriver`

```text
interface VulkanDriver
```

Service-Provider-Schnittstelle zum Vulkan-Loader (`#4622`). Ein natives Backend (LWJGL-`vulkan`-Bindings bzw. FFM gegen `libvulkan`/MoltenVK) bildet diese Aufrufe eins zu eins auf `vkCreateInstance`, `vkEnumeratePhysicalDevices`, `vkCreateDevice`, `vkCreate*`/`vkDestroy*` und den `VK_EXT_debug_utils`-Messenger ab. Der Build enthält bewusst keine `lwjgl-vulkan`-Abhängigkeit; mitgeliefert wird die headless Referenz `HeadlessVulkanDriver`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String loaderName()` | Name des Loaders bzw. der Implementierung. | – | Name | – |
| `boolean loaderAvailable()` | Gibt an, ob die Loader-Bibliothek (`libvulkan`, `vulkan-1.dll`, MoltenVK) geladen werden konnte. | – | `true`, wenn verfügbar | – |
| `long createInstance(String applicationName, int apiVersion, boolean validation)` | Erzeugt eine Instance. | `applicationName`: Anwendungsname<br>`apiVersion`: angeforderte API-Version<br>`validation`: ob die Validation-Layer (inkl. Synchronization-Validation) aktiviert werden | Instance-Handle | `VulkanException`: wenn kein Loader vorhanden ist (`VK_ERROR_INCOMPATIBLE_DRIVER`) |
| `List<VulkanPhysicalDeviceInfo> enumeratePhysicalDevices(long instance)` | Zählt die physischen Geräte auf. | `instance`: Instance | Geräte | – |
| `long createDevice(long instance, VulkanPhysicalDeviceInfo physical, List<VulkanDriver.QueueRequest> queues, List<VulkanDriver.FeatureStruct> featureChain, List<String> extensions)` | Erzeugt ein logisches Gerät. | `instance`: Instance<br>`physical`: physisches Gerät<br>`queues`: Queue-Anforderungen<br>`featureChain`: Feature-Chain<br>`extensions`: Geräte-Extensions | Device-Handle | `VulkanException`: bei `VK_ERROR_FEATURE_NOT_PRESENT` u. ä. |
| `long createObject(long device, VulkanObjectType type)` | Erzeugt ein Kind-Objekt eines Geräts. | `device`: Gerät<br>`type`: Objekttyp | Handle | – |
| `void destroyObject(long device, long handle)` | Zerstört ein Kind-Objekt. | `device`: Gerät<br>`handle`: Objekt-Handle | – | – |
| `void destroyDevice(long device)` | Zerstört ein logisches Gerät (`vkDestroyDevice`). | `device`: Gerät | – | – |
| `void destroyInstance(long instance)` | Zerstört eine Instance. | `instance`: Instance | – | – |
| `List<String> validationMessages()` | Bisher gemeldete Validation-Meldungen (Fehler und Warnungen der Validation-Layer). | – | Meldungen in Meldungsreihenfolge | – |

## `VulkanDriver.FeatureStruct`

```text
static final record VulkanDriver.FeatureStruct
```

Ein Glied der `pNext`-Feature-Chain von `VkDeviceCreateInfo`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `structure` | `String` | Strukturname (z. B. `VkPhysicalDeviceVulkan13Features`) |
| `enabled` | `Set<VulkanFeature>` | in dieser Struktur eingeschaltete Merkmale |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FeatureStruct(String structure, Set<VulkanFeature> enabled)` | Validiert und kopiert die Werte. | `structure`: Strukturname<br>`enabled`: Merkmale | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String structure()` | – | – | – | – |
| `Set<VulkanFeature> enabled()` | – | – | – | – |

## `VulkanDriver.QueueRequest`

```text
static final record VulkanDriver.QueueRequest
```

Anforderung von Queues einer Familie (`VkDeviceQueueCreateInfo`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `familyIndex` | `int` | Familienindex |
| `queueCount` | `int` | Anzahl Queues |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueRequest(int familyIndex, int queueCount)` | – | `familyIndex`<br>`queueCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int familyIndex()` | – | – | – | – |
| `int queueCount()` | – | – | – | – |

## `VulkanDriver.VulkanException`

```text
static final class VulkanDriver.VulkanException extends RuntimeException
```

Fehler eines Vulkan-Aufrufs (`VkResult` ungleich `VK_SUCCESS`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung inkl. `VkResult` | – |

## `VulkanDynamicRenderer`

```text
final class VulkanDynamicRenderer implements AutoCloseable
```

Führt aufgezeichnete `DynamicRenderingEncoder.Command`s auf einem echten Vulkan-1.3-Gerät per `vkCmdBeginRendering` ohne `VkRenderPass`- oder `VkFramebuffer`-Objekte aus (`#4627`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanDynamicRenderer(VulkanDevice device)` | Erzeugt den Dynamic-Rendering-Ausführer für ein Vulkan-1.3-Gerät. | `device`: Gerät mit `LwjglVulkanDriver`, `VulkanFeature#DYNAMIC_RENDERING` und `VulkanFeature#SYNCHRONIZATION_2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long ensurePipeline(GpuTextureFormat format, RenderBlendMode blend)` | Erzeugt bei Bedarf eine Dynamic-Rendering-Pipeline (mit `VkPipelineRenderingCreateInfo`, ohne `VkRenderPass`) für Format und Mischmodus. | `format`: Farbziel-Format<br>`blend`: Mischmodus | `VkPipeline`-Handle | – |
| `int pipelineCount()` | Anzahl bisher erzeugter Vulkan-Pipelines. | – | Anzahl | – |
| `void execute(List<DynamicRenderingEncoder.Command> commands, RenderTarget target)` | Führt die aufgezeichneten Dynamic-Rendering-Befehle auf der GPU aus und liest das Ergebnis in `target` zurück (inklusive vertikalem Flip in die OpenGL-Konvention von `RenderTarget`). | `commands`: aufgezeichnete Befehle eines `DynamicRenderingEncoder`<br>`target`: Ausgabe-Ziel | – | – |
| `void close()` | Gibt alle Pipelines, Shader, Puffer, Images und den Command-Pool frei. | – | – | – |

## `VulkanFeature`

```text
final enum VulkanFeature
```

Für KAGAYAKI relevante Vulkan-Gerätemerkmale samt Feature-Struktur bzw. Extension, über die sie aktiviert werden (`#4622`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DYNAMIC_RENDERING` | `dynamicRendering` (Vulkan 1.3) — Rendering ohne `VkRenderPass`/`VkFramebuffer`. |
| `SYNCHRONIZATION_2` | `synchronization2` (Vulkan 1.3) — `vkQueueSubmit2` und 64-Bit-Stage-Masks. |
| `TIMELINE_SEMAPHORE` | `timelineSemaphore` (Vulkan 1.2). |
| `DESCRIPTOR_INDEXING` | `descriptorIndexing` inkl. `UPDATE_AFTER_BIND` und `PARTIALLY_BOUND` (Vulkan 1.2). |
| `BUFFER_DEVICE_ADDRESS` | `bufferDeviceAddress` (Vulkan 1.2). |
| `MEMORY_BUDGET` | Speicherbudget-Abfrage über die Geräte-Extension `VK_EXT_memory_budget`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanFeature[] values()` | – | – | – | – |
| `static VulkanFeature valueOf(String name)` | – | `name` | – | – |
| `String featureStructure()` | Name der `pNext`-Feature-Struktur, in der das Merkmal eingeschaltet wird. | – | Strukturname oder `null` bei reinen Extensions | – |
| `String extension()` | Name der zu aktivierenden Geräte-Extension. | – | Extension-Name oder `null` bei Kern-Merkmalen | – |
| `int minMinorVersion()` | Kleinste Vulkan-1.x-Minor-Version, ab der das Merkmal zum Kern gehört. | – | Minor-Version (`0` für Extensions) | – |

## `VulkanObjectType`

```text
final enum VulkanObjectType
```

Vulkan-Objekttypen, die ein `VulkanDriver` je Gerät buchführt (`#4622`, `#4627`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | `VkImage`. |
| `IMAGE_VIEW` | `VkImageView`. |
| `BUFFER` | `VkBuffer`. |
| `DEVICE_MEMORY` | `VkDeviceMemory`. |
| `SAMPLER` | `VkSampler`. |
| `PIPELINE` | `VkPipeline`. |
| `PIPELINE_LAYOUT` | `VkPipelineLayout`. |
| `DESCRIPTOR_SET_LAYOUT` | `VkDescriptorSetLayout`. |
| `DESCRIPTOR_POOL` | `VkDescriptorPool`. |
| `SEMAPHORE` | `VkSemaphore` (binär oder Timeline). |
| `COMMAND_POOL` | `VkCommandPool`. |
| `COMMAND_BUFFER` | `VkCommandBuffer`. |
| `QUEUE` | `VkQueue`. |
| `EVENT` | `VkEvent`. |
| `SHADER_MODULE` | `VkShaderModule`. |
| `DESCRIPTOR_SET` | `VkDescriptorSet`. |
| `RENDER_PASS` | `VkRenderPass` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |
| `FRAMEBUFFER` | `VkFramebuffer` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanObjectType[] values()` | – | – | – | – |
| `static VulkanObjectType valueOf(String name)` | – | `name` | – | – |

## `VulkanPhysicalDeviceInfo`

```text
final record VulkanPhysicalDeviceInfo
```

Beschreibung eines physischen Vulkan-Geräts, wie sie `vkGetPhysicalDeviceProperties2`, `vkGetPhysicalDeviceQueueFamilyProperties` und `vkGetPhysicalDeviceFeatures2` liefern (`#4622`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Gerätename |
| `type` | `VulkanPhysicalDeviceInfo.DeviceType` | Gerätetyp |
| `apiVersion` | `int` | unterstützte API-Version (gepackt, siehe `apiVersion(int, int, int)`) |
| `queueFamilies` | `List<VulkanPhysicalDeviceInfo.QueueFamily>` | Queue-Familien in Indexreihenfolge |
| `features` | `Set<VulkanFeature>` | unterstützte Merkmale |
| `maxImageDimension2D` | `int` | maximale 2D-Bildkantenlänge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanPhysicalDeviceInfo(String name, VulkanPhysicalDeviceInfo.DeviceType type, int apiVersion, List<VulkanPhysicalDeviceInfo.QueueFamily> queueFamilies, Set<VulkanFeature> features, int maxImageDimension2D)` | Validiert und kopiert die Werte. | `name`: Gerätename<br>`type`: Gerätetyp<br>`apiVersion`: API-Version<br>`queueFamilies`: Queue-Familien<br>`features`: Merkmale<br>`maxImageDimension2D`: maximale Bildkantenlänge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int apiVersion(int major, int minor, int patch)` | Packt eine Version wie `VK_MAKE_API_VERSION(0, major, minor, patch)`. | `major`: Major-Version<br>`minor`: Minor-Version<br>`patch`: Patch-Version | gepackte Version | – |
| `static int major(int version)` | Major-Version einer gepackten Version. | `version`: gepackte Version | Major | – |
| `static int minor(int version)` | Minor-Version einer gepackten Version. | `version`: gepackte Version | Minor | – |
| `boolean supportsVulkan13()` | Prüft, ob das Gerät mindestens Vulkan 1.3 unterstützt. | – | `true` ab 1.3 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `VulkanPhysicalDeviceInfo.DeviceType type()` | – | – | – | – |
| `int apiVersion()` | – | – | – | – |
| `List<VulkanPhysicalDeviceInfo.QueueFamily> queueFamilies()` | – | – | – | – |
| `Set<VulkanFeature> features()` | – | – | – | – |
| `int maxImageDimension2D()` | – | – | – | – |

## `VulkanPhysicalDeviceInfo.DeviceType`

```text
static final enum VulkanPhysicalDeviceInfo.DeviceType
```

Gerätetyp (`VkPhysicalDeviceType`); die Reihenfolge entspricht absteigender Präferenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DISCRETE_GPU` | Diskrete GPU. |
| `INTEGRATED_GPU` | Integrierte GPU. |
| `VIRTUAL_GPU` | Virtuelle GPU. |
| `CPU` | Software-Implementierung auf der CPU (z. B. Lavapipe). |
| `OTHER` | Sonstiges Gerät. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanPhysicalDeviceInfo.DeviceType[] values()` | – | – | – | – |
| `static VulkanPhysicalDeviceInfo.DeviceType valueOf(String name)` | – | `name` | – | – |

## `VulkanPhysicalDeviceInfo.QueueFamily`

```text
static final record VulkanPhysicalDeviceInfo.QueueFamily
```

Queue-Familie.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Familienindex |
| `queueCount` | `int` | Anzahl Queues |
| `graphics` | `boolean` | `VK_QUEUE_GRAPHICS_BIT` |
| `compute` | `boolean` | `VK_QUEUE_COMPUTE_BIT` |
| `transfer` | `boolean` | `VK_QUEUE_TRANSFER_BIT` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QueueFamily(int index, int queueCount, boolean graphics, boolean compute, boolean transfer)` | Validiert die Werte. | `index`: Familienindex (≥ 0)<br>`queueCount`: Anzahl Queues (≥ 1)<br>`graphics`: Grafikfähigkeit<br>`compute`: Compute-Fähigkeit<br>`transfer`: Transferfähigkeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `int queueCount()` | – | – | – | – |
| `boolean graphics()` | – | – | – | – |
| `boolean compute()` | – | – | – | – |
| `boolean transfer()` | – | – | – | – |

## `VulkanRenderDevice`

```text
final class VulkanRenderDevice implements RenderDevice, AutoCloseable
```

Vulkan-1.3-Implementierung von `RenderDevice` auf Basis von `VulkanDevice` und `DynamicRenderingEncoder` (`#4626`, `#4627`). Jeder `submit` baut einen `FrameGraph3D` mit dem importierten Ziel als Color-Attachment eines `FrameGraph3D.PassKind#FORWARD_PLUS`-Passes, übersetzt den backend-neutralen Befehlspuffer in Dynamic-Rendering-Befehle (führender Clear → `LOAD_OP_CLEAR`, späterer Clear → `vkCmdClearAttachments`, GL-Viewport → Vulkan-Viewport mit negativer Höhe, Blend-Modus → Pipeline) und führt sie aus. Pipelines werden je Blend-Modus einmal über das Gerät erzeugt; `VkRenderPass`- oder `VkFramebuffer`-Objekte entstehen nie. Mit `LwjglVulkanDriver` rendert `VulkanDynamicRenderer` echt über `vkCmdBeginRendering`; headless läuft die Ausführung über `DynamicRenderingEncoder#replay` auf dem `SoftwareRasterizer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanRenderDevice(VulkanDevice device)` | Erzeugt das Render-Gerät. | `device`: Vulkan-Gerät mit `VulkanFeature#DYNAMIC_RENDERING` | `IllegalArgumentException`: ohne Dynamic Rendering |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |
| `List<DynamicRenderingEncoder.Command> lastCommands()` | Befehle des letzten `submit`. | – | Befehle | – |
| `int pipelineCount()` | Anzahl erzeugter Pipelines. | – | Anzahl | – |
| `VulkanDevice device()` | Zugrunde liegendes Vulkan-Gerät. | – | Gerät | – |
| `void close()` | Gibt ggf. erzeugte Vulkan-GPU-Ressourcen frei; das `VulkanDevice` gehört dem Aufrufer. | – | – | – |

## `VulkanShaderCompiler`

```text
final class VulkanShaderCompiler
```

Übersetzt GLSL-450-Quelltext über `lwjgl-shaderc` in Vulkan-1.3-SPIR-V und erzeugt `VkShaderModule`s (`#4623`, `#4627`, `#4634`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] compileGlsl(String source, VulkanShaderCompiler.Stage stage, String sourceName)` | Kompiliert GLSL-Quelltext nach Vulkan-1.3-SPIR-V (mit Performance-Optimierung). | `source`: GLSL-Quelltext<br>`stage`: Shader-Stufe<br>`sourceName`: virtueller Dateiname für Fehlermeldungen | SPIR-V-Bytes (Länge ist ein Vielfaches von 4) | `IllegalStateException`: bei Kompilierfehler |
| `static byte[] compileGlsl(String source, VulkanShaderCompiler.Stage stage, String sourceName, boolean optimize)` | Kompiliert GLSL-Quelltext nach Vulkan-1.3-SPIR-V. | `source`: GLSL-Quelltext<br>`stage`: Shader-Stufe<br>`sourceName`: virtueller Dateiname für Fehlermeldungen<br>`optimize`: `true` für Performance-Optimierung, `false` für unoptimiertes SPIR-V | SPIR-V-Bytes (Länge ist ein Vielfaches von 4) | `IllegalStateException`: bei Kompilierfehler |
| `static long createShaderModule(VkDevice device, byte[] spirv)` | Erzeugt ein `VkShaderModule` aus SPIR-V-Bytes. | `device`: logisches Vulkan-Gerät<br>`spirv`: SPIR-V-Bytes | Shader-Modul-Handle | `VulkanDriver.VulkanException`: bei Vulkan-Fehler |

## `VulkanShaderCompiler.Stage`

```text
static final enum VulkanShaderCompiler.Stage
```

Unterstützte Shader-Stufen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX` | Vertex-Shader. |
| `FRAGMENT` | Fragment-Shader. |
| `COMPUTE` | Compute-Shader. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VulkanShaderCompiler.Stage[] values()` | – | – | – | – |
| `static VulkanShaderCompiler.Stage valueOf(String name)` | – | `name` | – | – |

## `VulkanTimelineScheduler`

```text
final class VulkanTimelineScheduler implements AutoCloseable
```

Echte Vulkan-1.3-Anbindung des Timeline-Semaphore-Frame-Schedulers (`#4624`). Ersetzt Fences pro Frame vollständig durch je eine echte `VK_SEMAPHORE_TYPE_TIMELINE`-Semaphore für Grafik- und Transfer-Queue. Submits laufen über `vkQueueSubmit2` mit den Sync2-Stage-Masks aus `TimelineFrameScheduler.PipelineStage`: vor Wiederverwendung des Frame-Slots `n mod F` wartet die CPU über `vkWaitSemaphores` auf `n − F`; asynchrone Uploads auf der Transfer-Queue signalisieren ihre Timeline, auf die der folgende Grafik-Submit GPU-seitig wartet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_UPLOAD_WAIT_STAGES` | `long` | – | Standard-Wait-Stages eines Grafik-Frames auf abgeschlossene Transfer-Uploads. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanTimelineScheduler(VulkanDevice device, int framesInFlight)` | Erzeugt den Scheduler mit Standard-Upload-Ringgröße (`max(8, 2 * framesInFlight)`). | `device`: Vulkan-Gerät mit `VulkanFeature#TIMELINE_SEMAPHORE` und `VulkanFeature#SYNCHRONIZATION_2`<br>`framesInFlight`: Frames-in-Flight (1..8) | – |
| `VulkanTimelineScheduler(VulkanDevice device, int framesInFlight, int uploadRingSize)` | Erzeugt den Scheduler. | `device`: Vulkan-Gerät mit `VulkanFeature#TIMELINE_SEMAPHORE` und `VulkanFeature#SYNCHRONIZATION_2`<br>`framesInFlight`: Frames-in-Flight (1..8)<br>`uploadRingSize`: Anzahl Upload-Slots im Transfer-Ring (≥ 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VulkanTimelineScheduler.FrameSlot beginFrame()` | Beginnt Frame `n`: wartet bei Bedarf per `vkWaitSemaphores` auf `n − F`, setzt den Command-Pool des Slots zurück und öffnet den Command-Buffer. | – | geöffneter Frame-Slot | `IllegalStateException`: wenn bereits ein Frame offen ist oder der Scheduler geschlossen wurde |
| `long uploadAsync(Consumer<VkCommandBuffer> recorder)` | Startet einen asynchronen Upload auf der Transfer-Queue. | `recorder`: zeichnet die Transfer-Befehle in den Command-Buffer auf | Timeline-Wert dieses Uploads | – |
| `long uploadAsync(BiConsumer<VkCommandBuffer, Integer> recorder)` | Startet einen asynchronen Upload auf der Transfer-Queue und übergibt zusätzlich den freien Upload-Slot-Index (`0..uploadRingSize-1`), dessen vorige Nutzung bereits abgeschlossen ist. | `recorder`: zeichnet die Transfer-Befehle für `(commandBuffer, uploadSlot)` auf | Timeline-Wert dieses Uploads | – |
| `void submitFrame(VulkanTimelineScheduler.FrameSlot frame)` | Schließt den offenen Command-Buffer und schickt den Frame per `vkQueueSubmit2` ab (Standard-Wait-Stages). | `frame`: geöffneter Frame | – | – |
| `void submitFrame(VulkanTimelineScheduler.FrameSlot frame, long uploadWaitStages)` | Schließt den offenen Command-Buffer und schickt den Frame per `vkQueueSubmit2` ab. | `frame`: geöffneter Frame<br>`uploadWaitStages`: Sync2-Stage-Mask für das GPU-Warten auf offene Uploads | – | – |
| `void waitIdle()` | Wartet per Timeline-Semaphoren, bis alle abgeschickten Frames und Uploads beendet sind. | – | – | – |
| `long graphicsTimelineValue()` | Aktueller Zählerstand der Grafik-Timeline (`vkGetSemaphoreCounterValue`). | – | zuletzt abgeschlossene Frame-Nummer | – |
| `long transferTimelineValue()` | Aktueller Zählerstand der Transfer-Timeline (`vkGetSemaphoreCounterValue`). | – | zuletzt abgeschlossener Upload | – |
| `long graphicsTimelineHandle()` | Handle der Grafik-Timeline-Semaphore. | – | `VkSemaphore`-Handle | – |
| `long transferTimelineHandle()` | Handle der Transfer-Timeline-Semaphore. | – | `VkSemaphore`-Handle | – |
| `int framesInFlight()` | Konfigurierte Frames-in-Flight. | – | Anzahl | – |
| `int uploadRingSize()` | Konfigurierte Upload-Ringgröße. | – | Anzahl Slots | – |
| `long cpuWaits()` | Anzahl der `beginFrame()`-Aufrufe, bei denen die CPU auf die Timeline warten musste. | – | Warteanzahl | – |
| `long maxFramesInFlight()` | Höchste beobachtete Zahl gleichzeitig unfertiger Frames direkt nach einem Submit. | – | Maximum | – |
| `void close()` | Wartet auf Leerlauf und gibt alle Command-Pools und Timeline-Semaphoren frei. | – | – | – |

## `VulkanTimelineScheduler.FrameSlot`

```text
static final record VulkanTimelineScheduler.FrameSlot
```

Geöffneter Frame-Slot mit zurückgesetztem und begonnenem Command-Buffer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `number` | `long` | monotone Frame-Nummer ab 1 |
| `slot` | `int` | Ring-Index `0..framesInFlight-1` |
| `commandBuffer` | `VkCommandBuffer` | offener primärer Command-Buffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameSlot(long number, int slot, VkCommandBuffer commandBuffer)` | – | `number`<br>`slot`<br>`commandBuffer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long number()` | – | – | – | – |
| `int slot()` | – | – | – | – |
| `VkCommandBuffer commandBuffer()` | – | – | – | – |

## `WatercolorPostPass`

```text
final class WatercolorPostPass
```

Aquarell- und Tusche-Stilisierung (`#1539`): Kuwahara-Filter, Pigment-Randsaum und Papierfaser. Der Saum entsteht innen an der Kante dunkler Striche: Ein Pixel wird um den Betrag abgedunkelt, um den seine Umgebung heller ist; das Innere eines Strichs bleibt unberührt. Pixel unter der UI-Maske (Wert ab `0,5`) werden bitgleich durchgereicht, damit Text lesbar bleibt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KUWAHARA_RADIUS` | `int` | `3` | Radius der Kuwahara-Quadranten. |
| `RIM_RADIUS` | `int` | `3` | Reichweite des Randsaums in Pixeln. |
| `KUWAHARA_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; out vec4 fragColor; void main() { ivec2 size = textureSize(uSource, 0); ivec2 p = ivec2(gl_FragCoord.xy); float best = 1.0e20; vec3 result = vec3(0.0); for (int q = 0; q < 4; ++q) { ivec2 origin = ivec2(q % 2 == 0 ? -3 : 0, q < 2 ? -3 : 0); vec3 sum = vec3(0.0); float sl = 0.0; float sl2 = 0.0; for (int j = 0; j <= 3; ++j) { for (int i = 0; i <= 3; ++i) { vec3 c = texelFetch(uSource, clamp(p + origin + ivec2(i, j), ivec2(0), size - 1), 0).rgb; float l = dot(c, vec3(0.2126, 0.7152, 0.0722)); sum += c; sl += l; sl2 += l * l; } } float variance = sl2 / 16.0 - (sl / 16.0) * (sl / 16.0); if (variance < best - 1.0e-6) { best = variance; result = sum / 16.0; } } fragColor = vec4(result, 1.0); } "` | Erster Pass: Kuwahara-Filter. |
| `COMPOSE_GLSL` | `String` | `"#version 330 core uniform sampler2D uSource; uniform sampler2D uPainted; uniform sampler2D uUiMask; uniform float uRim; uniform float uPaper; out vec4 fragColor; float rnd(int a, int b) { uint h = uint(a) * 374761393u + uint(b) * 668265263u; h = (h ^ (h >> 13u)) * 1274126177u; h ^= h >> 16u; return float(h >> 8u) / 16777216.0; } void main() { ivec2 size = textureSize(uSource, 0); ivec2 p = ivec2(gl_FragCoord.xy); if (texelFetch(uUiMask, p, 0).r >= 0.5) { fragColor = texelFetch(uSource, p, 0); return; } vec3 c = texelFetch(uPainted, p, 0).rgb; vec3 w = vec3(0.2126, 0.7152, 0.0722); float own = dot(c, w); float brightest = own; for (int d = 1; d <= 3; ++d) { brightest = max(brightest, dot(texelFetch(uPainted, clamp(p + ivec2(d, 0), ivec2(0), size - 1), 0).rgb, w)); brightest = max(brightest, dot(texelFetch(uPainted, clamp(p - ivec2(d, 0), ivec2(0), size - 1), 0).rgb, w)); brightest = max(brightest, dot(texelFetch(uPainted, clamp(p + ivec2(0, d), ivec2(0), size - 1), 0).rgb, w)); brightest = max(brightest, dot(texelFetch(uPainted, clamp(p - ivec2(0, d), ivec2(0), size - 1), 0).rgb, w)); } float fibre = 0.6 * rnd(p.x / 7, p.y) + 0.4 * rnd(p.x, p.y / 5); fragColor = vec4(c * (1.0 - uRim * clamp(brightest - own, 0.0, 1.0)) * (1.0 - uPaper * fibre), 1.0); } "` | Zweiter Pass: Randsaum, Papierfaser und UI-Maske. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] apply(float[] rgb, float[] uiMask, int width, int height, float rim, float paper)` | CPU-Referenz beider Pässe. | `rgb`: Quelle, `3·w·h`<br>`uiMask`: UI-Maske, `w·h` (ab `0,5` geschützt)<br>`width`: Breite<br>`height`: Höhe<br>`rim`: Stärke des Randsaums<br>`paper`: Stärke der Papierfaser | Ausgabe | – |

## `WatercolorPostPass.GlPass`

```text
static final class WatercolorPostPass.GlPass implements AutoCloseable
```

GPU-Ausführung mit internem Zwischenziel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass()` | Legt die Programme an (verlangt einen aktuellen GL-Kontext). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void render(int sourceTexture, int uiMaskTexture, float rim, float paper, int targetFbo, int w, int h)` | Rendert beide Pässe. | `sourceTexture`: Quelle<br>`uiMaskTexture`: UI-Maske (Rotkanal)<br>`rim`: Randsaum<br>`paper`: Papierfaser<br>`targetFbo`: Ziel<br>`w`: Breite<br>`h`: Höhe | – | – |
| `void close()` | – | – | – | – |

## `WaypointEdgeClamp`

```text
final class WaypointEdgeClamp
```

Projektion von Quest-Zielen in das 2D-HUD (`#1777`, CPU): Ziele vor der Kamera werden an den Bildrand elliptisch geklemmt. Ziele hinter der Kamera (`w < 0`) werden nicht gespiegelt in die Mitte projiziert, sondern kleben am unteren Rand. Ein Höhen-Indikator zeigt `↑` oder `↓`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ARROW_UP` | `String` | `"↑"` | Pfeil für ein Ziel oberhalb des Beobachters. |
| `ARROW_DOWN` | `String` | `"↓"` | Pfeil für ein Ziel unterhalb des Beobachters. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WaypointEdgeClamp.Placement place(double clipX, double clipY, double clipW, double screenWidth, double screenHeight, double margin, double heightDelta)` | Platziert ein Ziel anhand seiner Clip-Koordinaten im HUD. | `clipX`: Clip-X des Ziels<br>`clipY`: Clip-Y des Ziels<br>`clipW`: Clip-W des Ziels (negativ oder null bedeutet hinter der Kamera)<br>`screenWidth`: Breite des HUD in Pixeln (`> 0`)<br>`screenHeight`: Höhe des HUD in Pixeln (`> 0`)<br>`margin`: Randabstand in Pixeln (`>= 0`, kleiner als die halbe Ausdehnung)<br>`heightDelta`: Höhendifferenz Ziel minus Beobachter in Welteinheiten | Platzierung im HUD | `IllegalArgumentException`: wenn Größen oder Rand ungültig sind |

## `WaypointEdgeClamp.Placement`

```text
static final record WaypointEdgeClamp.Placement
```

Ergebnis einer Platzierung im HUD.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | Bildschirm-X in Pixeln (Ursprung oben links) |
| `y` | `double` | Bildschirm-Y in Pixeln |
| `onScreen` | `boolean` | `true`, wenn das Ziel direkt im sichtbaren Bereich liegt |
| `behindCamera` | `boolean` | `true`, wenn das Ziel hinter der Kamera liegt |
| `heightArrow` | `String` | `ARROW_UP`, `ARROW_DOWN` oder leer bei gleicher Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Placement(double x, double y, boolean onScreen, boolean behindCamera, String heightArrow)` | – | `x`<br>`y`<br>`onScreen`<br>`behindCamera`<br>`heightArrow` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `boolean onScreen()` | – | – | – | – |
| `boolean behindCamera()` | – | – | – | – |
| `String heightArrow()` | – | – | – | – |

## `WboitPass`

```text
final class WboitPass
```

Weighted-Blended Order-Independent Transparency (`#1450`, McGuire/Bavoil): löst Überlappungsartefakte bei tausenden halbtransparenten Rauch- und Magiepartikeln ohne CPU-Sortierung. Jedes transparente Fragment mit Farbe `c`, Alpha `a` und Betrachtertiefe `z` schreibt in zwei Ziele: `accum += (c·a, a) · w(z, a)` (additiv) und `reveal *= (1 − a)` (multiplikativ). Beides ist kommutativ — die Zeichenreihenfolge ändert das Ergebnis nur um Gleitkomma-Rundung. Die Auflösung berechnet `Σ(c·a·w) / Σ(a·w)` als mittlere Farbe und mischt sie mit der Abdeckung `1 − reveal` über den Hintergrund. Die Klasse enthält die CPU-Referenz (`Accumulator`) und denselben Algorithmus als GLSL-Bausteine (`ACCUMULATE_GLSL`, `COMPOSITE_FRAGMENT_GLSL`); `GlPass` verwaltet Ziele, Blend-Zustand und Auflösung auf der GPU (GL 4.1, `glBlendFunci`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ACCUMULATE_GLSL` | `String` | `"layout(location = 0) out vec4 outAccum; layout(location = 1) out float outReveal; float wboitWeight(float viewDepth, float alpha) { float z = viewDepth; float s = z / 5.0; float t = z / 200.0; float w = 10.0 / (1.0e-5 + s * s + t * t * t * t * t * t); return alpha * clamp(w, 1.0e-2, 3.0e3); } void wboitWrite(vec4 color, float viewDepth) { float w = wboitWeight(viewDepth, color.a); outAccum = vec4(color.rgb * color.a, color.a) * w; outReveal = color.a; } "` | GLSL-Baustein für Fragment-Shader transparenter Objekte: deklariert `outAccum`/`outReveal` und liefert `wboitWrite(color, viewDepth)`. `viewDepth` ist die positive Betrachtertiefe. |
| `COMPOSITE_VERTEX_GLSL` | `String` | `"#version 330 core void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); } "` | Vertex-Shader der Auflösung: Vollbilddreieck ohne Vertexdaten. |
| `COMPOSITE_FRAGMENT_GLSL` | `String` | `"#version 330 core uniform sampler2D uAccum; uniform sampler2D uReveal; uniform sampler2D uBackground; out vec4 fragColor; void main() { ivec2 p = ivec2(gl_FragCoord.xy); vec4 bg = texelFetch(uBackground, p, 0); float reveal = texelFetch(uReveal, p, 0).r; if (reveal >= 1.0) { fragColor = bg; return; } vec4 accum = texelFetch(uAccum, p, 0); vec3 average = accum.rgb / max(accum.a, 1.0e-5); fragColor = vec4(average * (1.0 - reveal) + bg.rgb * reveal, bg.a); } "` | Fragment-Shader der Auflösung: mittlere Farbe über den Hintergrund mit Abdeckung `1 − reveal`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float weight(float viewDepth, float alpha)` | Gewichtungsfunktion `w(z, a)` (McGuire/Bavoil, Gleichung 10): nahe Fragmente zählen stärker. | `viewDepth`: positive Betrachtertiefe<br>`alpha`: Alpha des Fragments | Gewicht | – |

## `WboitPass.Accumulator`

```text
static final class WboitPass.Accumulator
```

CPU-Referenz: akkumuliert Fragmente in `float`-Genauigkeit in beliebiger Reihenfolge und löst sie über einen Hintergrund auf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Accumulator(int width, int height)` | Erzeugt einen geleerten Akkumulator. | `width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void clear()` | Leert beide Ziele (`accum = 0`, `reveal = 1`). | – | – | – |
| `void add(int x, int y, float r, float g, float b, float a, float viewDepth)` | Akkumuliert ein Fragment. | `x`: Spalte<br>`y`: Zeile<br>`r`: Rot (nicht vormultipliziert)<br>`g`: Grün<br>`b`: Blau<br>`a`: Alpha `0..1`<br>`viewDepth`: positive Betrachtertiefe | – | – |
| `float[] resolve(float[] backgroundRgba)` | Löst die Akkumulation über einen Hintergrund auf. | `backgroundRgba`: Hintergrund `RGBA` als Float (`width · height · 4`) | Ergebnis `RGBA` als Float | – |
| `int width()` | Liefert die Breite. | – | Pixel | – |
| `int height()` | Liefert die Höhe. | – | Pixel | – |

## `WboitPass.GlPass`

```text
static final class WboitPass.GlPass implements AutoCloseable
```

GPU-Ausführung (aktueller GL-Kontext, GL 4.1): zwei Ziele (`accum`, `reveal`), Blend-Zustand für die Akkumulation und Auflösung in ein Ziel-FBO.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlPass(int width, int height, WboitPass.Precision precision)` | Legt die Akkumulationsziele an. | `width`: Breite<br>`height`: Höhe<br>`precision`: Genauigkeit der Ziele | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin(int opaqueDepthTexture)` | Beginnt die Akkumulation: bindet die Ziele (und die Opak-Tiefe zum Testen), leert sie und setzt den Blend-Zustand (`accum`: `ONE, ONE`; `reveal`: `ZERO, ONE_MINUS_SRC_COLOR`). Tiefenschreiben ist aus. | `opaqueDepthTexture`: Tiefentextur der opaken Geometrie (`DEPTH_COMPONENT`) oder `0` für keinen Tiefentest | – | – |
| `void end()` | Beendet die Akkumulation und stellt Blend-/Tiefenzustand zurück. | – | – | – |
| `void composite(int backgroundTexture, int targetFbo)` | Löst die Akkumulation über den Hintergrund auf. | `backgroundTexture`: Hintergrund (opak gerendert, `NEAREST`)<br>`targetFbo`: Ziel-Framebuffer | – | – |
| `void close()` | – | – | – | – |

## `WboitPass.Precision`

```text
static final enum WboitPass.Precision
```

Genauigkeit der Akkumulationsziele.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT32` | `RGBA32F`/`R32F`: Reihenfolgeabweichung weit unter 1 LSB, auch bei tausenden Schichten. |
| `FLOAT16` | `RGBA16F`/`R16F`: halber Speicher; wegen der 11-Bit-Mantisse streut das Endbild bei umgekehrter Reihenfolge um bis zu 2 LSB (gemessen, Apple M3), Überlauf bei sehr vielen hellen Schichten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WboitPass.Precision[] values()` | – | – | – | – |
| `static WboitPass.Precision valueOf(String name)` | – | `name` | – | – |

## `WeatherOverlayController`

```text
final class WeatherOverlayController
```

Controller for atmospheric weather overlays, wind velocities, color-grading tint matrices, and optional headless-safe synchronization with a `ParticleSystem`. Supports smooth frame-rate-independent transitions between `WeatherPreset` states and intensity levels in `[0.0f, 1.0f]`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WeatherOverlayController()` | Creates a `WeatherOverlayController` initialized to `WeatherPreset#CLEAR` with `0.0f` intensity and zero wind. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWeather(WeatherOverlayController.WeatherPreset preset, float targetIntensity, double transitionSeconds)` | Transitions the weather state to `preset` and `targetIntensity` over `transitionSeconds`. When `transitionSeconds == 0.0`, the target state and tint matrix are applied immediately. If a `ParticleSystem` is attached, its emitters are synchronized without requiring an OpenGL context. | `preset`: target weather preset (must not be `null`)<br>`targetIntensity`: target effect intensity in `[0.0f, 1.0f]`<br>`transitionSeconds`: transition duration in seconds (`>= 0.0`) | – | `NullPointerException`: if `preset` is `null`<br>`IllegalArgumentException`: if `targetIntensity` is outside `[0.0f, 1.0f]` or non-finite, or if `transitionSeconds < 0.0` or non-finite |
| `void setWind(float windX, float windY)` | Sets the global atmospheric wind velocity in logical pixels per second. If a `ParticleSystem` is attached, all emitters are updated with `windX`. | `windX`: horizontal wind velocity in px/s (must be finite)<br>`windY`: vertical wind velocity in px/s (must be finite) | – | `IllegalArgumentException`: if `windX` or `windY` is non-finite |
| `void attachParticleSystem(ParticleSystem particles)` | Attaches a `ParticleSystem` to keep its emitters synchronized with the active weather preset and wind velocity. | `particles`: particle system to attach (must not be `null`) | – | `NullPointerException`: if `particles` is `null` |
| `void detachParticleSystem()` | Detaches any currently attached `ParticleSystem`. | – | – | – |
| `void update(double deltaSeconds)` | Advances active weather transitions and updates any attached `ParticleSystem`. | `deltaSeconds`: elapsed frame time in seconds (`>= 0.0`) | – | `IllegalArgumentException`: if `deltaSeconds < 0.0` or non-finite |
| `WeatherOverlayController.WeatherPreset getCurrentPreset()` | Returns the currently active `WeatherPreset`. | – | current weather preset | – |
| `float getCurrentIntensity()` | Returns the current interpolated weather intensity in `[0.0f, 1.0f]`. | – | current intensity | – |
| `float getTargetIntensity()` | Returns the target weather intensity in `[0.0f, 1.0f]`. | – | target intensity | – |
| `float getWindX()` | Returns the configured horizontal wind velocity in logical pixels per second. | – | horizontal wind velocity | – |
| `float getWindY()` | Returns the configured vertical wind velocity in logical pixels per second. | – | vertical wind velocity | – |
| `boolean isTransitioning()` | Returns whether a weather transition is currently in progress. | – | `true` if transitioning toward a target intensity/tint | – |
| `ColorMatrix4f computeTintMatrix()` | Computes the current 4x4 premultiplied-alpha color grading and fog tint matrix. | – | current `ColorMatrix4f` tint matrix | – |
| `Optional<ParticleSystem> getAttachedParticleSystem()` | Returns the attached `ParticleSystem`, if present. | – | `Optional` containing the attached particle system, or empty if none is attached | – |

## `WeatherOverlayController.WeatherPreset`

```text
static final enum WeatherOverlayController.WeatherPreset
```

Built-in atmospheric weather presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLEAR` | Clear atmosphere with neutral tint and no active weather particles. |
| `RAIN` | Cool overcast rain streaks with desaturated slate tint. |
| `SNOW` | Gentle drifting snow with crisp cool-white tint. |
| `SAKURA` | Falling cherry blossoms with soft spring-pink ambient tint. |
| `FOG` | Dense hazy mist with lifted brightness, reduced contrast, and floating motes. |
| `EMBERS` | Warm glowing rising embers with amber-orange color grading. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WeatherOverlayController.WeatherPreset[] values()` | – | – | – | – |
| `static WeatherOverlayController.WeatherPreset valueOf(String name)` | – | `name` | – | – |

## `WeatherSurfaceOverlay`

```text
final class WeatherSurfaceOverlay
```

Nässe- und Schnee-Overlay für PBR-Materialien, gesteuert über globale Wetterwerte (`#1684`). Überdachte Stellen erkennt eine Vertikal-Occlusion-Karte: je Zelle die Höhe des höchsten Hindernisses. Liegt ein Punkt darunter, sind Schnee- und Nässemaske exakt `0`. Dieselbe Karte liegt im Shader als `R32F`-Textur vor.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FUNCTION_GLSL` | `String` | `"uniform sampler2D uOcclusion; uniform vec2 uOrigin; uniform vec2 uSize; uniform float uWetness; uniform float uSnow; uniform float uTime; vec2 rainRipple(vec2 xz, float time) { vec2 cell = floor(xz * 4.0); vec2 d = fract(xz * 4.0) - 0.5; float phase = fract(time + fract(sin(dot(cell, vec2(12.9898, 78.233))) * 43758.5453)); float r = length(d); float wave = sin((r - phase * 0.5) * 60.0) * (1.0 - phase) * step(abs(r - phase * 0.5), 0.05); return d / max(r, 1e-4) * wave * 0.3; } float applyWeather(vec3 world, inout vec3 albedo, inout float rough, inout vec3 n) { float roof = texture(uOcclusion, (world.xz - uOrigin) / uSize).r; float exposed = world.y >= roof - 0.01 ? 1.0 : 0.0; float wet = uWetness * exposed; albedo *= mix(1.0, 0.6, wet); rough = mix(rough, 0.05, wet); vec2 ripple = rainRipple(world.xz, uTime) * wet * step(0.9, n.y); n = normalize(n + vec3(ripple.x, 0.0, ripple.y)); float snow = uSnow * exposed * smoothstep(0.5, 0.9, n.y); albedo = mix(albedo, vec3(0.92, 0.94, 0.98), snow); rough = mix(rough, 0.8, snow); return snow; } "` | Fragment-Funktion `applyWeather`: verändert Albedo, Roughness und Normale und liefert die Schneemaske. `uOcclusion` bildet `(world.xz - uOrigin) / uSize` ab. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WeatherSurfaceOverlay(float originX, float originZ, float cellSize, int columns, int rows)` | Erzeugt eine leere Occlusion-Karte. | `originX`: Weltkoordinate X der ersten Zelle<br>`originZ`: Weltkoordinate Z der ersten Zelle<br>`cellSize`: Kantenlänge einer Zelle<br>`columns`: Zellen in X<br>`rows`: Zellen in Z | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addOccluder(float minX, float minZ, float maxX, float maxZ, float height)` | Trägt ein Hindernis (Dach) als Rechteck mit Oberkante ein. | `minX`: linke Kante<br>`minZ`: vordere Kante<br>`maxX`: rechte Kante<br>`maxZ`: hintere Kante<br>`height`: Höhe des Hindernisses | – | – |
| `float snowMask(float x, float y, float z, float normalY, float amount)` | Schneemaske eines Punkts (CPU-Referenz). | `x`: Welt X<br>`y`: Welt Y<br>`z`: Welt Z<br>`normalY`: Y-Anteil der normierten Flächennormale<br>`amount`: globale Schneemenge in `[0, 1]` | Maske; `0` unter einem Dach | – |
| `boolean isExposed(float x, float y, float z)` | Prüft, ob von oben nichts über dem Punkt liegt. | `x`: Welt X<br>`y`: Welt Y<br>`z`: Welt Z | `true`, wenn der Punkt dem Wetter ausgesetzt ist | – |
| `float[] occlusionHeights()` | Karte für die `R32F`-Textur (Zeile = Z). | – | Kopie der Hindernishöhen | – |

## `WebpVp8lDecoder`

```text
final class WebpVp8lDecoder
```

Pure-Java decoder for lossless `RIFF/WEBP/VP8L` WebP images producing straight RGBA8 pixels. Validates container framing, `VP8L` bitstream headers, prefix trees (both 1/2-symbol simple codes and canonical Huffman tables), LZ77 back-references, and optional color caches without any dependency on `java.awt` or `javax.imageio`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isWebp(byte[] data)` | Returns `true` if `data` begins with a `RIFF....WEBP` signature. | `data`: raw encoded image bytes | `true` when `data` has a RIFF/WEBP header | – |
| `static WebpVp8lDecoder.DecodedRgba decode(byte[] data)` | Decodes a lossless `RIFF/WEBP/VP8L` byte stream into straight RGBA8 pixels. | `data`: encoded WebP container bytes | decoded width, height, and straight RGBA8 pixels | `IllegalStateException`: if the RIFF/WEBP container or VP8L bitstream is malformed or unsupported |

## `WebpVp8lDecoder.DecodedRgba`

```text
static final record WebpVp8lDecoder.DecodedRgba
```

Decoded WebP image result containing pixel dimensions and tightly packed straight RGBA8 bytes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | image width in pixels (`> 0`) |
| `height` | `int` | image height in pixels (`> 0`) |
| `straightRgba` | `byte[]` | tightly packed top-to-bottom straight RGBA8 byte array |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecodedRgba(int width, int height, byte[] straightRgba)` | Validates dimensions and copies the RGBA byte buffer defensively. | `width`<br>`height`<br>`straightRgba` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] straightRgba()` | Returns a defensive copy of the straight RGBA8 byte array. | – | cloned RGBA8 byte array | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `WindowManager`

```text
final class WindowManager
```

Manages the GLFW subsystem lifecycle and creates either dual Studio/Game windows (Window A + Window B sharing texture/buffer namespaces) or a single standalone game window.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowManager()` | Creates a `WindowManager` backed by an internal default `EngineLogger`. | – | – |
| `WindowManager(EngineLogger logger)` | Creates a `WindowManager` that forwards GLFW error callbacks to `logger`. | `logger`: structured logger (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void initDualWindows(String studioTitle, String gameTitle, int gameWidth, int gameHeight, boolean vsync)` | Initializes GLFW (if not yet initialized) and creates both Window B (Live Game) and Window A (Studio) using default Studio dimensions (`1280x800`). Window A shares OpenGL object namespaces (textures, buffers, programs) with Window B while retaining its own OpenGL 3.3 Core context, capabilities, VAOs, and FBOs. | `studioTitle`: title for Window A (Studio)<br>`gameTitle`: title for Window B (Live Game)<br>`gameWidth`: initial Window B width in screen coordinates (`> 0`)<br>`gameHeight`: initial Window B height in screen coordinates (`> 0`)<br>`vsync`: whether VSync should be enabled on both windows | – | – |
| `void initDualWindows(String studioTitle, int studioWidth, int studioHeight, String gameTitle, int gameWidth, int gameHeight, boolean vsync)` | Initializes GLFW and creates both Window B (Live Game) and Window A (Studio) with explicit sizes. | `studioTitle`: title for Window A (Studio)<br>`studioWidth`: initial Window A width (`> 0`)<br>`studioHeight`: initial Window A height (`> 0`)<br>`gameTitle`: title for Window B (Live Game)<br>`gameWidth`: initial Window B width (`> 0`)<br>`gameHeight`: initial Window B height (`> 0`)<br>`vsync`: whether VSync should be enabled on both windows | – | – |
| `void initStandaloneWindow(String gameTitle, int width, int height, boolean vsync)` | Initializes GLFW and creates only Window B (Live Game) for standalone runtime execution. | `gameTitle`: title for Window B<br>`width`: initial window width (`> 0`)<br>`height`: initial window height (`> 0`)<br>`vsync`: whether VSync should be enabled | – | – |
| `GlfwWindow getGameWindow()` | Returns the live game window (Window B). | – | live game window (Window B), or `null` if not initialized | – |
| `GlfwWindow getStudioWindow()` | Returns the studio authoring window (Window A). | – | studio authoring window (Window A), or `null` in standalone mode | – |
| `boolean hasStudioWindow()` | Returns whether a Studio window (Window A) is currently open. | – | `true` if a Studio window (Window A) is currently open | – |
| `void pollEvents()` | Polls pending OS/GLFW window and input events. | – | – | – |
| `boolean anyWindowShouldClose()` | Returns whether any managed window has its close flag set. | – | `true` if the game window or (when present) studio window should close | – |
| `void cancelCloseRequests()` | Verwirft Schließanfragen aller Fenster, z. B. wenn ein Speichern-Dialog das Beenden aufhält (`#5455`). | – | – | – |
| `boolean isGlfwInitialized()` | Returns whether GLFW has been initialized by this manager. | – | `true` if GLFW has been initialized by this manager | – |
| `List<WindowManager.MonitorInfo> enumerateMonitors()` | Enumerates available monitors when GLFW is initialized (returning empty list in headless environments without GLFW active). | – | immutable list of `MonitorInfo` entries | – |
| `static long resolveMonitorHandle(int monitorIndex)` | Resolves a GLFW monitor handle by clamped zero-based index, falling back to the primary monitor. | `monitorIndex`: zero-based monitor index | native monitor handle or `MemoryUtil#NULL` if unavailable | – |
| `void dispose()` | Destroys all managed windows, frees the GLFW error callback, and terminates GLFW. Safe to invoke multiple times. | – | – | – |

## `WindowManager.MonitorInfo`

```text
static final record WindowManager.MonitorInfo
```

Descriptor for an available OS display monitor connected to GLFW.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | zero-based monitor index |
| `name` | `String` | human-readable monitor name |
| `width` | `int` | native mode width in pixels |
| `height` | `int` | native mode height in pixels |
| `refreshRate` | `int` | native vertical refresh rate in Hz |
| `primary` | `boolean` | whether this monitor is the primary desktop display |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MonitorInfo(int index, String name, int width, int height, int refreshRate, boolean primary)` | – | `index`<br>`name`<br>`width`<br>`height`<br>`refreshRate`<br>`primary` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int refreshRate()` | – | – | – | – |
| `boolean primary()` | – | – | – | – |

## `WrapLight2D`

```text
final class WrapLight2D
```

Subsurface-Scattering-Näherung für 2D-Haut und Laub (`#1458`): Wrapped-Diffuse plus Durchlicht über eine Dickenmaske (`0` = dünn, `1` = massiv). Der Lichtvektor zeigt zum Licht; `z < 0` heißt Licht hinter dem Sprite. Vorder- und Streulicht werden per Screen-Blend (`1 − (1 − a)(1 − b)`) gemischt, das Ergebnis bleibt damit in `[0, 1]`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAGMENT_GLSL` | `String` | `"#version 330 core uniform vec3 uAlbedo; uniform vec3 uNormal; uniform vec3 uLightDir; uniform vec3 uLightColor; uniform float uWrap; uniform sampler2D uThickness; out vec4 fragColor; void main() { float thickness = clamp(texelFetch(uThickness, ivec2(gl_FragCoord.xy), 0).r, 0.0, 1.0); vec3 l = normalize(uLightDir); float wrap = clamp((dot(normalize(uNormal), l) + uWrap) / (1.0 + uWrap), 0.0, 1.0); vec3 front = clamp(uAlbedo * uLightColor * wrap, 0.0, 1.0); vec3 scatter = clamp(uAlbedo * uLightColor * vec3(1.0, 0.35, 0.2) * (max(-l.z, 0.0) * (1.0 - thickness)), 0.0, 1.0); fragColor = vec4(1.0 - (1.0 - front) * (1.0 - scatter), 1.0); } "` | GLSL-Pendant zu `shade`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] shade(double[] albedo, double[] normal, double[] lightDir, double[] lightColor, double wrap, double thickness)` | Schattiert einen Texel. | `albedo`: Albedo RGB<br>`normal`: Normale<br>`lightDir`: Richtung zum Licht<br>`lightColor`: Lichtfarbe RGB<br>`wrap`: Wrap-Faktor (`0` = Lambert)<br>`thickness`: Dickenmaske | RGB in `[0, 1]` | – |

## `XpbdBoneChain`

```text
final class XpbdBoneChain
```

Sekundär-Physik für 3D-Bone-Ketten (Haare, Schwänze, Ohrringe) per XPBD mit Kapsel-Kollidern (`#4876`). Simuliert eine offene Partikelkette mit fixiertem Wurzelknoten (Index `0`), XPBD-Distanzbedingungen und radialer Kollisionsauflösung gegen Körperkapseln. Substepping sorgt für numerische Stabilität auch bei schnellen Drehungen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XpbdBoneChain(int nodeCount, float segmentLength, float startX, float startY, float startZ, float particleRadius, float compliance, float damping, int substeps)` | Erzeugt eine XPBD-Kette ab einem Startpunkt mit gegebener Segmentrichtung. | `nodeCount`: Anzahl der Knoten (&ge; 2, Knoten `0` ist die Wurzel)<br>`segmentLength`: Länge eines Segments in Metern (&gt; 0)<br>`startX`: Wurzel-X<br>`startY`: Wurzel-Y<br>`startZ`: Wurzel-Z<br>`particleRadius`: Kollisionsradius je Knoten (&ge; 0)<br>`compliance`: XPBD-Nachgiebigkeit (&ge; 0; `0` = starr)<br>`damping`: Geschwindigkeitsdämpfung je Schritt in `[0, 1]`<br>`substeps`: Anzahl Teilschritte je Update (&ge; 1) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCapsules(List<XpbdBoneChain.CapsuleCollider> newCapsules)` | Ersetzt die aktiven Kollisionskapseln. | `newCapsules`: Kapsel-Liste | – | – |
| `void step(float anchorX, float anchorY, float anchorZ, float gravityX, float gravityY, float gravityZ, float dt)` | Schreitet die XPBD-Simulation mit neuem Wurzelanker um `dt` Sekunden fort. | `anchorX`: Ziel-Wurzel-X<br>`anchorY`: Ziel-Wurzel-Y<br>`anchorZ`: Ziel-Wurzel-Z<br>`gravityX`: Gravitation X in m/s²<br>`gravityY`: Gravitation Y in m/s²<br>`gravityZ`: Gravitation Z in m/s²<br>`dt`: Zeitschritt in Sekunden (&ge; 0) | – | – |
| `float distanceToCapsule(int node, XpbdBoneChain.CapsuleCollider cap)` | Liefert den signierten Abstand eines Knotens zur angegebenen Kapseloberfläche. | `node`: Knotenindex<br>`cap`: Kapsel | Abstand (&ge; 0 bedeutet keine Durchdringung) | – |
| `Vector3f position(int index)` | Liefert die aktuelle Weltposition eines Knotens. | `index`: Knotenindex | Kopie der Position | – |
| `int nodeCount()` | Liefert die Knotenzahl der Kette. | – | Anzahl Knoten | – |
| `float restLength(int segment)` | Liefert die Ruhelänge eines Segments. | `segment`: Segmentindex (`0..nodeCount-2`) | Länge in Metern | – |

## `XpbdBoneChain.CapsuleCollider`

```text
static final record XpbdBoneChain.CapsuleCollider
```

Bewegliche Kollisionskapsel im Weltraum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ax` | `float` | Startpunkt X |
| `ay` | `float` | Startpunkt Y |
| `az` | `float` | Startpunkt Z |
| `bx` | `float` | Endpunkt X |
| `by` | `float` | Endpunkt Y |
| `bz` | `float` | Endpunkt Z |
| `radius` | `float` | Kapselradius (&gt; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CapsuleCollider(float ax, float ay, float az, float bx, float by, float bz, float radius)` | Validiert den Kapselradius. | `ax`: Startpunkt X<br>`ay`: Startpunkt Y<br>`az`: Startpunkt Z<br>`bx`: Endpunkt X<br>`by`: Endpunkt Y<br>`bz`: Endpunkt Z<br>`radius`: Radius (&gt; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float ax()` | – | – | – | – |
| `float ay()` | – | – | – | – |
| `float az()` | – | – | – | – |
| `float bx()` | – | – | – | – |
| `float by()` | – | – | – | – |
| `float bz()` | – | – | – | – |
| `float radius()` | – | – | – | – |

## `XpbdParticleSolver2D`

```text
final class XpbdParticleSolver2D
```

Echtzeit-2D-XPBD-Solver für Partikelfluide mit Substepping (Ziel `#1213`). Jeder Partikel trägt eine unilaterale Dichte-Constraint `C = ρ/ρ₀ − 1 ≥ 0` mit dem Spiky-artigen Kern `W(r) = (1 − r²/h²)³`. Die Lösung folgt XPBD: `Δλ = (−C − α̃·λ) / (Σ|∇C|² + α̃)` mit `α̃ = α / Δt²` und sequenzieller Aktualisierung. Nachbarn kommen aus einem flachen Zellgitter ohne Allokation pro Schritt. Die Ruhedichte `ρ₀` wird aus der Startanordnung bestimmt, so dass eine ruhende Anordnung keine Dichtefehler hat. Das Feld ist ein Rechteck `[0, W] × [0, H]` mit Boden bei `y = 0`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `XpbdParticleSolver2D(double[] positions, double width, double height, double h, double compliance, double gravity, int substeps, int iterations)` | Erzeugt den Solver aus Startpositionen; die Ruhedichte wird aus diesen Positionen bestimmt. | `positions`: Startpositionen als flaches Array `x0, y0, …`<br>`width`: Feldbreite, größer als 0<br>`height`: Feldhöhe, größer als 0<br>`h`: Glättungsradius des Kerns, größer als 0<br>`compliance`: XPBD-Nachgiebigkeit der Dichte-Constraint, nicht negativ<br>`gravity`: Erdbeschleunigung nach unten, positiv<br>`substeps`: Anzahl der Teilschritte je Frame, mindestens 1<br>`iterations`: Constraint-Iterationen je Teilschritt, mindestens 1 | `IllegalArgumentException`: bei ungültigen Argumenten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(double dt)` | Schreitet die Simulation um `dt` Sekunden voran. | `dt`: Frame-Zeit in Sekunden, größer als 0 | – | `IllegalArgumentException`: wenn `dt` nicht positiv ist |
| `void position(int index, double[] out)` | Liefert die Position eines Partikels. | `index`: Partikelindex<br>`out`: Ziel mit mindestens zwei Elementen: x und y | – | – |
| `double meanDensityError()` | Liefert den mittleren absoluten Dichtefehler `\|ρ/ρ₀ − 1\|` über alle Partikel. | – | mittlerer Dichtefehler | – |
| `int particleCount()` | Liefert die Anzahl der Partikel. | – | Partikelanzahl | – |
