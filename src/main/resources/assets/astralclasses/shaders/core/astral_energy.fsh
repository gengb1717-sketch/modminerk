#version 150

uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;
in vec2 texCoord0;
in vec3 viewPos;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    float t = GameTime * 1200.0;

    // Soft ribbon / beam cross-section profile along UV0.x (0..1)
    float distCenter = abs(texCoord0.x - 0.5) * 2.0;
    float edgeFade = clamp(1.0 - smoothstep(0.05, 1.0, distCenter), 0.0, 1.0);
    float hotCore = pow(edgeFade, 2.8);

    // Dual-layer procedural streaming plasma along UV0.y
    float n1 = valueNoise(vec2(texCoord0.x * 4.5, texCoord0.y * 6.0 - t * 3.8));
    float n2 = valueNoise(vec2(texCoord0.x * 9.0 + 1.7, texCoord0.y * 12.0 - t * 6.5));
    float stream = 0.55 + 0.45 * (n1 * 0.65 + n2 * 0.35);

    // Pulsing energy waves
    float wave = 0.80 + 0.20 * sin(texCoord0.y * 14.0 - t * 9.0);

    vec3 baseCol = vertexColor.rgb * ColorModulator.rgb;
    vec3 finalRgb = mix(baseCol, vec3(1.0, 1.0, 1.0), hotCore * 0.65) * (0.95 + 0.55 * stream * wave);
    float alpha = vertexColor.a * ColorModulator.a * pow(edgeFade, 0.85) * (0.65 + 0.35 * stream);

    if (alpha < 0.015) {
        discard;
    }

    fragColor = vec4(finalRgb, clamp(alpha, 0.0, 1.0));
}
