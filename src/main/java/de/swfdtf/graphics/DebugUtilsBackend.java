package de.swfdtf.graphics;

/**
 * Schnittstelle zu {@code VK_EXT_debug_utils} ({@code #4646}): Objektnamen und verschachtelte Command-Buffer-Labels.
 * Die Referenzimplementierung {@link SimulatedDebugUtils} arbeitet headless; ein echtes Backend ruft
 * {@code vkSetDebugUtilsObjectNameEXT} und {@code vkCmdBegin/EndDebugUtilsLabelEXT} auf.
 */
public interface DebugUtilsBackend {

    /**
     * {@code vkSetDebugUtilsObjectNameEXT}.
     *
     * @param type Objekttyp
     * @param handle Objekt-Handle
     * @param name Anzeigename
     */
    void setObjectName(VulkanObjectType type, long handle, String name);

    /**
     * {@code vkCmdBeginDebugUtilsLabelEXT}.
     *
     * @param name Label-Name
     */
    void beginLabel(String name);

    /** {@code vkCmdEndDebugUtilsLabelEXT}. */
    void endLabel();
}
