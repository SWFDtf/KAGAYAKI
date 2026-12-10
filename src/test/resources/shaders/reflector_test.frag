#version 450
layout(constant_id = 0) const int kTaps = 4;
layout(constant_id = 3) const float kScale = 1.5;
layout(constant_id = 5) const bool kFlag = true;
layout(location = 0) in vec2 vUv;
layout(location = 0) out vec4 outColor;
layout(set = 0, binding = 0) uniform sampler2D uAlbedo;
layout(set = 0, binding = 2) uniform Globals { mat4 uViewProj; vec4 uTint; } globals;
layout(set = 1, binding = 0) uniform texture2D uTex;
layout(set = 1, binding = 1) uniform sampler uSamp;
layout(set = 1, binding = 3, rgba8) uniform readonly image2D uStore;
layout(set = 2, binding = 0) buffer Materials { vec4 data[]; } mats;
layout(set = 2, binding = 1) uniform sampler2D uArr[4];
layout(push_constant) uniform Push { vec4 a; mat4 m; float f; } pc;
void main() {
    vec4 c = texture(uAlbedo, vUv) * globals.uTint * kScale;
    c += texture(sampler2D(uTex, uSamp), vUv) + imageLoad(uStore, ivec2(0));
    c += mats.data[kFlag ? 1 : 0] + texture(uArr[kTaps & 3], vUv);
    c.x += pc.f + pc.a.x + pc.m[0][0];
    outColor = c;
}
