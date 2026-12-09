#version 450
// Testshader für ShaderUniformLayout (#1447): ein std140-UBO und ein std430-SSBO.
// Übersetzt mit: glslc --target-env=vulkan1.0 -fshader-stage=frag -o uniform_layout_test_vk10.spv uniform_layout_test.frag
//            und: glslc --target-env=vulkan1.2 -fshader-stage=frag -o uniform_layout_test_vk12.spv uniform_layout_test.frag
layout(std140, set = 0, binding = 0) uniform Material {
    vec4 tint;
    float roughness;
    vec3 emissive;
    mat4 model;
    float weights[3];
    int mode;
    mat3 uvTransform;
    uint flags;
    vec2 uvScale;
} material;

layout(std430, set = 0, binding = 1) buffer Particles {
    vec3 origin;
    float size;
    vec2 uv[2];
    mat2 rot;
    int count;
    float tail[];
} particles;

layout(location = 0) out vec4 outColor;

void main() {
    outColor = material.tint * material.roughness + vec4(material.emissive, 0.0) + material.model[0]
        + vec4(material.weights[2], float(material.mode), float(material.flags), material.uvTransform[1][1])
        + vec4(material.uvScale, 0.0, 0.0) + vec4(particles.origin, particles.size)
        + vec4(particles.uv[1], particles.rot[1][1], float(particles.count)) + vec4(particles.tail[0]);
}
