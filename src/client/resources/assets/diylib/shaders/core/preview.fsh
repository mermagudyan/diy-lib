#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DiyShaderParams {
    vec4 Frame;
    vec4 Params;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    float phase = Frame.z * 0.55;
    float light = 0.5 + 0.5 * cos(6.2831853 * texCoord.x - phase);
    float edge = 1.0 - smoothstep(0.2, 0.5, abs(texCoord.y - 0.5));
    vec3 base = vec3(0.17, 0.15, 0.14);
    fragColor = vec4(base + (0.08 + 0.31 * light * edge) * Params.rgb, 1.0);
}
