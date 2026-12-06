#version 150

uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;
in vec2 texCoord0;
in vec3 viewPos;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(127.1, 311.7));
    p += dot(p, p + 34.53);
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
        p = p * 2.07 + vec2(1.7, -2.3);
        amp *= 0.5;
    }
    return v;
}

void main() {
    float t = GameTime * 1200.0;
    float u = texCoord0.x;
    float v = clamp(texCoord0.y, 0.0, 1.0);

    // Turbulent horizontal sway that intensifies near flame tips
    float sway = (fbm(vec2(u * 2.8, v * 3.5 - t * 4.8)) - 0.5) * 0.52 * (0.25 + v * 0.95);
    float dx = abs((u - 0.5) + sway) * 2.0;

    // Flame tapers toward the tip
    float maxHalfWidth = mix(0.95, 0.22, pow(v, 0.85));
    float silhouette = 1.0 - smoothstep(maxHalfWidth * 0.15, maxHalfWidth, dx);

    // Rising roaring fire turbulence
    float turb = fbm(vec2(u * 4.8 + sway * 1.6, v * 5.2 - t * 7.2));
    float detail = noise(vec2(u * 10.0, v * 11.0 - t * 11.0));
    float flameEnergy = turb * 0.72 + detail * 0.28;

    // Ragged licking flame tongues at top & soft entry at bottom
    float heightFade = smoothstep(v * 0.92 - 0.12, v * 0.92 + 0.34, flameEnergy + (1.0 - v) * 0.58);
    float baseSoft = smoothstep(0.0, 0.10, v);
    float mask = silhouette * heightFade * baseSoft;

    if (mask < 0.02) {
        discard;
    }

    // Blackbody temperature ramp: white-yellow core -> blazing orange -> deep crimson
    float heat = clamp((1.0 - v) * 0.72 + flameEnergy * 0.58 + silhouette * 0.28 - 0.26, 0.0, 1.0);
    vec3 crimson = vec3(0.78, 0.05, 0.01);
    vec3 orange = vec3(1.0, 0.38, 0.02);
    vec3 gold = vec3(1.0, 0.82, 0.22);
    vec3 whiteHot = vec3(1.0, 0.99, 0.88);

    vec3 fireCol = mix(crimson, orange, smoothstep(0.0, 0.42, heat));
    fireCol = mix(fireCol, gold, smoothstep(0.38, 0.76, heat));
    fireCol = mix(fireCol, whiteHot, smoothstep(0.74, 1.0, heat));

    // Gently tint by vertex color while keeping true fire brilliance
    vec3 tint = mix(vec3(1.0), vertexColor.rgb * ColorModulator.rgb, 0.32);
    vec3 finalRgb = fireCol * tint * (1.05 + 0.45 * detail);
    float alpha = clamp(mask * vertexColor.a * ColorModulator.a * 1.15, 0.0, 1.0);

    fragColor = vec4(finalRgb, alpha);
}
