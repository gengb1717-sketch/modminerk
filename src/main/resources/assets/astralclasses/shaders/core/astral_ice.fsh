#version 150

uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;
in vec2 texCoord0;
in vec3 viewPos;

out vec4 fragColor;

float hash21(vec2 p) {
    p = fract(p * vec2(234.12, 789.45));
    p += dot(p, p + 33.43);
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

    // Exact faceted geometric normal via screen-space derivatives
    vec3 c = cross(dFdx(viewPos), dFdy(viewPos));
    vec3 normal = length(c) > 0.00001 ? normalize(c) : vec3(0.0, 0.0, 1.0);
    vec3 viewDir = normalize(-viewPos);

    // Fresnel rim lighting (glows strongly along crystal edges and barrier curves)
    float ndotv = clamp(abs(dot(normal, viewDir)), 0.0, 1.0);
    float fresnel = pow(1.0 - ndotv, 2.0);

    // Directional icy specular highlight
    vec3 lightDir = normalize(vec3(0.35, 0.85, 0.45));
    float spec = pow(max(dot(reflect(-lightDir, normal), viewDir), 0.0), 12.0);

    // Internal frost veins / energy bands scrolling smoothly
    float veins = valueNoise(texCoord0 * 8.0 + vec2(0.0, -t * 0.45));
    float frostHighlight = smoothstep(0.60, 0.90, veins);
    float shimmer = 0.88 + 0.12 * sin(texCoord0.y * 16.0 - t * 3.0 + veins * 5.0);

    vec3 baseCol = vertexColor.rgb * ColorModulator.rgb;
    vec3 rimCol = mix(baseCol, vec3(0.92, 0.98, 1.0), 0.78);
    vec3 finalRgb = mix(baseCol * (0.75 + 0.35 * veins), rimCol, fresnel * 0.85 + frostHighlight * 0.30);
    finalRgb += vec3(0.95, 0.99, 1.0) * spec * 0.55;
    finalRgb *= shimmer;

    // Translucent core so frozen mobs remain visible inside, bright opaque edges
    float alpha = vertexColor.a * ColorModulator.a * clamp(0.36 + fresnel * 0.60 + frostHighlight * 0.22 + spec * 0.25, 0.0, 0.95);

    if (alpha < 0.015) {
        discard;
    }

    fragColor = vec4(finalRgb, alpha);
}
