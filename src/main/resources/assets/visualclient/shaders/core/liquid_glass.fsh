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
layout(location = 3) flat in vec4 params;
layout(location = 4) in vec2 screenUv;

layout(location = 0) out vec4 fragColor;

float roundedBoxSdf(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

// Smooth analytic outward unit normal of the rounded-box SDF (zero dFdx/dFdy quad blockiness).
// Exact along all straight edges and circular corner arcs; blends continuously across interior diagonals.
vec2 roundedBoxNormal(vec2 p, vec2 b, float r) {
    vec2 s = vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    vec2 q = abs(p) - b + vec2(r);
    vec2 posQ = max(q, vec2(0.0));
    float lenQ = length(posQ);
    if (lenQ > 1e-5) {
        return s * (posQ / lenQ);
    }
    float depth = max(-max(q.x, q.y), 1e-4);
    float t = smoothstep(-depth, depth, q.x - q.y);
    return s * normalize(vec2(t, 1.0 - t));
}

void main() {
    float minHalf = max(min(halfSize.x, halfSize.y), 0.001);
    float radius = clamp(params.x, 0.0, minHalf);
    float bevel = clamp(params.y, 0.0, minHalf);
    float strength = clamp(params.z, 0.0, 1.0);

    float dist = roundedBoxSdf(localPos, halfSize, radius);
    // Compute screen-space derivatives in uniform control flow before any conditional discard.
    float aa = max(fwidth(dist), 0.0001);
    float px = clamp(length(vec2(dFdx(dist), dFdy(dist))), 0.35, 2.0);
    float mask = 1.0 - smoothstep(-aa * 0.5, aa * 0.5, dist);

    vec2 normal = roundedBoxNormal(localPos, halfSize, radius);

    // 1. Subtle optical rim refraction: flat interior stays crisp/undistorted for readable text,
    //    while the curved outer bevel bends the blurred scene gently inward like thick crystal.
    float edge = bevel > 0.001 ? smoothstep(-bevel, 0.0, dist) : 0.0;
    float rimCurve = edge * edge;

    vec2 texSize = max(vec2(textureSize(Sampler0, 0)), vec2(1.0));
    vec2 aspectScale = vec2(min(texSize.x, texSize.y)) / texSize;
    // GUI localPos +y points down whereas screenUv +y points up -> flip Y into texture UV space.
    vec2 uvNormal = vec2(normal.x, -normal.y) * aspectScale;
    vec2 refractUv = clamp(screenUv - uvNormal * (rimCurve * 0.012), vec2(0.002), vec2(0.998));

    // 2. Whisper-subtle edge chromatic dispersion ONLY inside the outer bevel rim (crown-glass n_B > n_G > n_R).
    vec3 scene;
    if (rimCurve > 0.001 && strength > 0.001) {
        vec2 disp = uvNormal * (rimCurve * 0.0013 * strength);
        float rCh = textureLod(Sampler0, clamp(refractUv + disp, vec2(0.002), vec2(0.998)), 0.0).r;
        float gCh = textureLod(Sampler0, refractUv, 0.0).g;
        float bCh = textureLod(Sampler0, clamp(refractUv - disp, vec2(0.002), vec2(0.998)), 0.0).b;
        scene = vec3(rCh, gCh, bCh);
    } else {
        scene = textureLod(Sampler0, refractUv, 0.0).rgb;
    }

    // 3. Adaptive frosted readability: subtle vibrancy + smoked cool-neutral crystal tint.
    //    Low opacity (~0.28..0.36) normally for genuine glassy transparency, smoothly increasing
    //    up to ~0.52 over bright daytime sky/snow (luma > 0.65) so white text remains razor-sharp.
    float luma = dot(scene, vec3(0.2126, 0.7152, 0.0722));
    vec3 vibrantScene = clamp(mix(vec3(luma), scene, 1.12), vec3(0.0), vec3(1.0));

    float baseTint = mix(0.28, 0.36, smoothstep(0.20, 0.65, luma));
    float brightBoost = smoothstep(0.65, 0.95, luma);
    float tintLuma = dot(vertexColor.rgb, vec3(0.2126, 0.7152, 0.0722));
    float adaptiveRange = mix(0.16, 0.04, smoothstep(0.30, 0.75, tintLuma));
    float userOpacity = params.w;
    float tintOpacity;
    if (userOpacity >= 0.0) {
        float skyLift = brightBoost * adaptiveRange * smoothstep(0.0, 0.25, userOpacity);
        tintOpacity = clamp(userOpacity + skyLift, 0.0, 0.95);
    } else {
        tintOpacity = baseTint + brightBoost * adaptiveRange;
    }
    vec3 glass = mix(vibrantScene, vertexColor.rgb, tintOpacity);

    // Subtle overhead studio-light curvature across the glass surface
    float topGrad = clamp(-localPos.y / max(halfSize.y, 1.0), -1.0, 1.0);
    glass += vec3(0.94, 0.97, 1.0) * (topGrad * 0.018 * strength);

    // 4. Physical Fresnel directional glass lighting (top-left key + delicate bottom-right bounce).
    vec2 lightDir = normalize(vec2(-0.55, -0.83));
    float nDotL = dot(normal, lightDir);
    float keyPos = max(nDotL, 0.0);
    float bouncePos = max(-nDotL, 0.0);
    float keyLight = keyPos * sqrt(keyPos);        // nDotL^1.5, NaN-free at 0
    float bounceLight = bouncePos * bouncePos;     // (-nDotL)^2, delicate opposite-edge bounce

    // Isotropic ~1.15 physical-pixel inner specular rim stroke (no corner bulge)
    float rim = smoothstep(-1.4 * px, -0.25 * px, dist);
    float rimIntensity = (0.14 + keyLight * 0.62 + bounceLight * 0.32) * strength;

    // Whisper-soft inner top specular sheen inside the curved bevel
    float innerSheen = edge * keyLight * (0.10 * strength);
    float bottomBounce = rimCurve * bounceLight * (0.04 * strength);

    vec3 specColor = vec3(0.95, 0.975, 1.0);
    vec3 color = glass + specColor * (innerSheen + bottomBounce);
    color = mix(color, specColor, clamp(rim * rimIntensity, 0.0, 0.85));
    color = clamp(color, vec3(0.0), vec3(1.0));

    vec4 outColor = vec4(color, vertexColor.a * mask);
    if (outColor.a <= 0.0) {
        discard;
    }
    fragColor = outColor * ColorModulator;
}
