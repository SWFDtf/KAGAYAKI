package de.swfdtf.graphics;

/**
 * Vulkan-Objekttypen, die ein {@link VulkanDriver} je Gerät buchführt ({@code #4622}, {@code #4627}).
 */
public enum VulkanObjectType {
    /** {@code VkImage}. */
    IMAGE,
    /** {@code VkImageView}. */
    IMAGE_VIEW,
    /** {@code VkBuffer}. */
    BUFFER,
    /** {@code VkDeviceMemory}. */
    DEVICE_MEMORY,
    /** {@code VkSampler}. */
    SAMPLER,
    /** {@code VkPipeline}. */
    PIPELINE,
    /** {@code VkPipelineLayout}. */
    PIPELINE_LAYOUT,
    /** {@code VkDescriptorSetLayout}. */
    DESCRIPTOR_SET_LAYOUT,
    /** {@code VkDescriptorPool}. */
    DESCRIPTOR_POOL,
    /** {@code VkSemaphore} (binär oder Timeline). */
    SEMAPHORE,
    /** {@code VkCommandPool}. */
    COMMAND_POOL,
    /** {@code VkCommandBuffer}. */
    COMMAND_BUFFER,
    /** {@code VkQueue}. */
    QUEUE,
    /** {@code VkEvent}. */
    EVENT,
    /** {@code VkShaderModule}. */
    SHADER_MODULE,
    /** {@code VkDescriptorSet}. */
    DESCRIPTOR_SET,
    /** {@code VkRenderPass} — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. */
    RENDER_PASS,
    /** {@code VkFramebuffer} — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. */
    FRAMEBUFFER
}
