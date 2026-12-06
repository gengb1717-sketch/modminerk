#version 150

uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;
in vec2 texCoord0;
in vec3 viewPos;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(269.5, 183.3));
    p += dot(p, p + 19.19);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float amp = 0.55;
    for (int i = 0; i < 3; i++) {
        v += amp * noise(p);
        p = p * 2.05 + vec2(3.1, 1.9);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;

    // Soft radial billowing puff mask in UV [0..1]
    vec2 centered = texCoord0 - vec2(0.5);
    float dist = length(centered) * 2.0;

    float billow = fbm(texCoord0 * 3.6 + vec2(t * 0.25, -t * 0.35));
    float fine = noise(texCoord0 * 8.0 - vec2(t * 0.4, t * 0.25));

    float distortedDist = dist + (billow - 0.5) * 0.48;
    float puffMask = 1.0 - smoothstep(0.18, 0.98, distortedDist);

    if (puffMask < 0.015) {
        discard;
    }

    // Fake 3D volumetric cloud lighting: sunlit top, shadowed bottom + billow depth
    float topLight = clamp(0.68 - centered.y * 0.85 + (billow - 0.45) * 0.42 + (fine - 0.5) * 0.14, 0.32, 1.18);
    vec3 baseCol = vertexColor.rgb * ColorModulator.rgb;
    vec3 finalRgb = baseCol * topLight;

    float alpha = clamp(vertexColor.a * ColorModulator.a * puffMask * (0.72 + 0.28 * billow), 0.0, 0.94);
    fragColor = vec4(finalRgb, alpha);
}
