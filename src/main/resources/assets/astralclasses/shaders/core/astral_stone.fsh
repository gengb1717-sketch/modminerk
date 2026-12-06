#version 150

uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;
in vec2 texCoord0;
in vec3 viewPos;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(419.2, 371.9));
    p += dot(p, p + 27.13);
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

void main() {
    // Crisp faceted rock normal
    vec3 c = cross(dFdx(viewPos), dFdy(viewPos));
    vec3 normal = length(c) > 0.00001 ? normalize(c) : vec3(0.0, 1.0, 0.0);

    vec3 sunDir = normalize(vec3(0.4, 0.85, 0.35));
    float diff = clamp(abs(dot(normal, sunDir)), 0.0, 1.0);
    float shade = 0.42 + 0.58 * diff;

    // Rocky grain & crack texture
    float grain = noise(texCoord0 * 11.0) * 0.65 + noise(texCoord0 * 24.0) * 0.35;
    float rockMod = 0.78 + 0.34 * grain;

    vec3 baseCol = vertexColor.rgb * ColorModulator.rgb;
    vec3 finalRgb = baseCol * shade * rockMod;

    // Slight dusty rim near base of erupting pillar
    float baseDust = 1.0 - smoothstep(0.0, 0.22, texCoord0.y);
    finalRgb = mix(finalRgb, finalRgb * 0.75 + vec3(0.18, 0.15, 0.11), baseDust * 0.45);

    float alpha = clamp(vertexColor.a * ColorModulator.a, 0.0, 1.0);
    if (alpha < 0.05) {
        discard;
    }
    fragColor = vec4(finalRgb, alpha);
}
