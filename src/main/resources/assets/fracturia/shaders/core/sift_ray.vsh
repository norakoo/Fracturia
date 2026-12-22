#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

// Couvre tout l'écran. La position d'un point du décor vaut (rayStart + profondeur * rayDepth), divisée par son w.
layout(location = 0) out vec4 rayStart;
layout(location = 1) out vec4 rayDepth;

void main() {
    vec2 uv = vec2((gl_VertexIndex << 1) & 2, gl_VertexIndex & 2);
    vec2 screen = uv * 2.0 - 1.0;
    mat4 toWorld = inverse(ProjMat * ModelViewMat);

    gl_Position = vec4(screen, 0.0, 1.0);
    rayStart = toWorld * vec4(screen, 0.0, 1.0);
    rayDepth = toWorld * vec4(0.0, 0.0, 1.0, 0.0);
}
