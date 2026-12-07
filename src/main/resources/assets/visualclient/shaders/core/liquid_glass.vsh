#version 330
#extension GL_ARB_separate_shader_objects : require

// Visual Client: Liquid Glass rounded rectangle (refracted blurred backdrop + Fresnel specular rim).
// Self-contained like blur_rect.vsh so ShaderC compiles identically for Vulkan SPIR-V and OpenGL.
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;       // rgb: glass tint, a: overall fade alpha
layout(location = 2) in vec2 UV0;         // fragment position relative to rect center (GUI units)
layout(location = 3) in ivec2 UV1;        // x: bevel width * 16, y: highlight/glass strength * 256 (0..255)
layout(location = 4) in vec2 UV3;         // half size of the rect (GUI units)
layout(location = 5) in float LineWidth;  // corner radius (GUI units)

layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec2 localPos;
layout(location = 2) flat out vec2 halfSize;
layout(location = 3) flat out vec4 params;
layout(location = 4) out vec2 screenUv;

void main() {
    vec4 clip = ProjMat * ModelViewMat * vec4(Position, 1.0);
    gl_Position = clip;
    // Same convention as vanilla screenquad / blur_rect: texture uv = ndc * 0.5 + 0.5 on every backend.
    screenUv = clip.xy / clip.w * 0.5 + 0.5;
    vertexColor = Color;
    localPos = UV0;
    halfSize = UV3;
    int specByte = UV1.y & 255;
    int opCode = (UV1.y >> 8) & 127;
    float userOpacity = opCode > 0 ? float(opCode - 1) / 100.0 : -1.0;
    params = vec4(LineWidth, float(UV1.x) / 16.0, float(specByte) / 256.0, userOpacity);
}
