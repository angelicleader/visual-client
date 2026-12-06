#version 330
#extension GL_ARB_separate_shader_objects : require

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

layout(location = 0) out vec4 fragColor;

float roundedBoxSdf(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

void main() {
    float radius = min(params.x, min(halfSize.x, halfSize.y));
    float softness = params.y;
    float outline = params.z;

    float dist = roundedBoxSdf(localPos, halfSize, radius);
    // anti-aliasing width of about one physical pixel
    float aa = max(fwidth(dist), 0.0001);

    float alpha;
    if (softness > 0.0) {
        // soft shadow / glow: smooth falloff over `softness` units outside the shape
        float s = 1.0 - smoothstep(-softness * 0.5, softness, dist);
        alpha = s * s;
    } else {
        alpha = 1.0 - smoothstep(-aa * 0.5, aa * 0.5, dist);
    }
    if (outline > 0.0) {
        float inner = smoothstep(-outline - aa * 0.5, -outline + aa * 0.5, dist);
        alpha *= inner;
    }

    vec4 color = vec4(vertexColor.rgb, vertexColor.a * alpha);
    if (color.a <= 0.0) {
        discard;
    }
    fragColor = color * ColorModulator;
}
