#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:globals.glsl>

// ColorModulator = couleur et opacité des voiles. ModelOffset.x = force des aurores.
layout(location = 0) in vec4 rayStart;
layout(location = 1) in vec4 rayDepth;

layout(location = 0) out vec4 fragColor;

const float TAU = 6.2831853;
const int CURTAIN_STEPS = 18;

float hash(vec2 p) {
    vec3 q = fract(vec3(p.xyx) * 0.1031);
    q += dot(q, q.yzx + 33.33);
    return fract((q.x + q.y) * q.z);
}

float noise(vec2 p) {
    vec2 cell = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(cell), hash(cell + vec2(1.0, 0.0)), f.x), mix(hash(cell + vec2(0.0, 1.0)), hash(cell + vec2(1.0, 1.0)), f.x), f.y);
}

// GameTime fait un tour en 20 minutes : tous les mouvements sont des boucles entières, donc sans saut.
float wave(float turns, float phase) {
    return sin(GameTime * TAU * turns + phase);
}

vec3 aurora(vec3 dir) {
    vec2 plane = dir.xz / (dir.y + 0.18) * 1.5;
    vec2 middle = plane * 1.2;
    float patches = smoothstep(0.28, 0.66, noise(middle * 0.45 + 11.0 + wave(3.0, 0.6) * 0.5)) * smoothstep(0.02, 0.3, dir.y);
    if (patches <= 0.0) {
        return vec3(0.0);
    }

    // Déforme les rideaux pour qu'ils serpentent.
    vec2 bend = vec2(noise(middle * 0.7 + 7.0), noise(middle * 0.7 + 31.0)) * 1.6 + vec2(wave(9.0, 0.0), wave(7.0, 1.7)) * 0.35;
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    vec3 light = vec3(0.0);
    float total = 0.0;
    for (int i = 0; i < CURTAIN_STEPS; i++) {
        float h = (float(i) + 0.5 + jitter) / float(CURTAIN_STEPS);
        // Chaque pas monte dans le rideau : les rayons s'étirent vers le haut.
        vec2 p = plane * (1.0 + h * 0.75) + bend;
        // Un rideau est la crête d'un bruit : une ligne fine.
        float ridge = 1.0 - abs(noise(p * vec2(0.55, 1.25)) * 2.0 - 1.0);
        float rays = 0.35 + 1.1 * noise(p * 6.5);
        float fade = exp(-h * 2.3);
        vec3 tint = mix(vec3(0.20, 1.0, 0.66), vec3(0.22, 0.80, 0.95), smoothstep(0.1, 0.5, h));
        tint = mix(tint, vec3(0.90, 0.42, 1.0), smoothstep(0.4, 0.95, h));
        light += pow(ridge, 8.0) * rays * fade * tint;
        total += fade;
    }
    return light / total * patches;
}

vec4 veils(vec3 dir) {
    vec2 p = dir.xz / (dir.y + 0.22);
    p += vec2(wave(2.0, 0.0), wave(1.0, 2.1)) * 0.6;
    float warp = noise(p * 0.9 + 3.0);
    vec2 q = vec2(p.x * 0.55 + p.y * 0.45, p.y * 1.5 - p.x * 0.9) + warp * 1.1;
    float cloud = noise(q) * 0.55 + noise(q * 2.1 + 9.0) * 0.3 + noise(q * 4.3 + 17.0) * 0.15;
    float amount = smoothstep(0.42, 0.78, cloud) * smoothstep(0.0, 0.25, dir.y);
    // Reflet irisé : la teinte glisse un peu vers le turquoise ou le mauve.
    vec3 shift = 0.5 + 0.5 * cos(TAU * (warp * 0.9 + cloud * 0.6) + vec3(0.0, 2.1, 4.2));
    vec3 color = mix(ColorModulator.rgb, ColorModulator.rgb * (0.65 + 0.6 * shift), 0.55);
    return vec4(color, amount * ColorModulator.a);
}

void main() {
    // Direction entre un point proche et un point lointain du même rayon. Viser depuis le centre de la caméra
    // ferait bouger le ciel à chaque pas, car le balancement de la marche déplace l'œil.
    #ifdef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    vec4 far = rayStart;
    #else
    vec4 far = rayStart - rayDepth;
    #endif
    vec4 near = rayStart + rayDepth;
    vec3 dir = normalize(far.xyz / far.w - near.xyz / near.w);
    if (dir.y <= 0.0) {
        discard;
    }

    vec4 veil = veils(dir);
    vec3 color = veil.rgb * veil.a;
    if (ModelOffset.x > 0.0) {
        color += aurora(dir) * ModelOffset.x * 2.5;
    }
    fragColor = vec4(color, veil.a);
}
