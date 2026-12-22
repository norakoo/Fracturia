#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:fog.glsl>
#include <minecraft:globals.glsl>

// ColorModulator = couleur et opacité de la brume. ModelOffset = (hauteur où elle commence, épaisseur, rien).
uniform sampler2D InSampler;

layout(location = 0) in vec4 rayStart;
layout(location = 1) in vec4 rayDepth;

layout(location = 0) out vec4 fragColor;

const float TAU = 6.2831853;
const int STEPS = 10;
const float REACH = 90.0;
const float DENSITY = 0.075;

float hash(vec3 p) {
    // Le motif se répète tous les 64 pas, soit 1024 blocs : la position reste précise très loin du centre du monde.
    p = fract(mod(p, 64.0) * 0.1031);
    p += dot(p, p.zyx + 31.32);
    return fract((p.x + p.y) * p.z);
}

float noise(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    vec2 e = vec2(0.0, 1.0);
    vec4 low = vec4(hash(cell), hash(cell + e.yxx), hash(cell + e.xyx), hash(cell + e.yyx));
    vec4 high = vec4(hash(cell + e.xxy), hash(cell + e.yxy), hash(cell + e.xyy), hash(cell + e.yyy));
    vec4 slice = mix(low, high, f.z);
    vec2 line = mix(slice.xz, slice.yw, f.x);
    return mix(line.x, line.y, f.y);
}

void main() {
    float depth = texelFetch(InSampler, ivec2(gl_FragCoord.xy), 0).r;
    #ifndef RENDERPEARL_DEPTH_IS_ZERO_TO_ONE
    depth = depth * 2.0 - 1.0;
    #endif
    vec4 point = rayStart + rayDepth * depth;
    vec3 position = point.xyz / point.w;
    float distance = length(position);
    vec3 dir = position / distance;
    vec3 camera = vec3(CameraBlockPos.x & 1023, CameraBlockPos.y, CameraBlockPos.z & 1023) - CameraOffset;

    // Partie du regard qui traverse la brume.
    float above = camera.y - ModelOffset.x;
    float start = 0.0;
    float end = distance;
    if (above > 0.0) {
        if (dir.y >= 0.0) {
            discard;
        }
        start = above / -dir.y;
    } else if (dir.y > 0.0) {
        end = min(end, -above / dir.y);
    }
    end = min(end, start + REACH);
    if (end <= start) {
        discard;
    }

    vec3 drift = vec3(sin(GameTime * TAU * 2.0), sin(GameTime * TAU * 5.0) * 0.25, cos(GameTime * TAU * 2.0)) * 4.0;
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float stride = (end - start) / float(STEPS);
    float thickness = 0.0;
    float swirl = 0.0;
    for (int i = 0; i < STEPS; i++) {
        vec3 p = camera + dir * (start + (float(i) + jitter) * stride);
        float billow = noise(p / 16.0 + drift) * 0.65 + noise(p / 8.0 - drift) * 0.35;
        float deep = clamp((ModelOffset.x - p.y) / ModelOffset.y + (billow - 0.5) * 0.35, 0.0, 1.0);
        float amount = deep * deep * (0.45 + 1.1 * billow) * stride;
        thickness += amount;
        swirl += amount * billow;
    }

    float opacity = 1.0 - exp(-thickness * DENSITY);
    float tone = thickness > 0.0 ? swirl / thickness : 0.5;
    float hidden = total_fog_value(start, start, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    fragColor = vec4(ColorModulator.rgb * (0.72 + 0.6 * tone), opacity * ColorModulator.a * (1.0 - hidden));
}
