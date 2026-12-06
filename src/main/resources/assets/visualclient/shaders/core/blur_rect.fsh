#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D Sampler0;

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

layout(location = 0) in vec4 vertexColor;
layout(location = 1) in vec2 localPos;
layout(location = 2) flat in vec2 halfSize;
layout(location = 3) flat in vec3 params;
layout(location = 4) in vec2 screenUv;

layout(location = 0) out vec4 fragColor;

float roundedBoxSdf(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

void main() {
    float radius = min(params.x, min(halfSize.x, halfSize.y));
    float dist = roundedBoxSdf(localPos, halfSize, radius);
    float aa = max(fwidth(dist), 0.0001);
    float alpha = 1.0 - smoothstep(-aa * 0.5, aa * 0.5, dist);
    vec3 blurred = texture(Sampler0, screenUv).rgb;
    // vertex colour tints the blur (rgb multiply) and carries the fade
    vec4 color = vec4(blurred * vertexColor.rgb, vertexColor.a * alpha);
    if (color.a <= 0.0) {
        discard;
    }
    fragColor = color * ColorModulator;
}
