#version 330
#extension GL_ARB_separate_shader_objects : require

// Visual Client: sharp passthrough copy for 0% Glass Blur (avoids reading/writing main target simultaneously on Vulkan).
uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    fragColor = vec4(texture(InSampler, texCoord).rgb, 1.0);
}
