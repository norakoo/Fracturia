#version 330
#extension GL_ARB_separate_shader_objects : require

// L'interface vue par un joueur assommé : floue et dédoublée.
// vertexColor.a = opacité, vertexColor.r = flou, de 0 à 1.
uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

const int TAPS = 28;
const float GOLDEN_ANGLE = 2.3999632;
// En part de la hauteur de l'écran.
const float RADIUS = 0.014;
const float DOUBLE = 0.016;

void main() {
    float blur = vertexColor.r;
    vec2 size = vec2(textureSize(Sampler0, 0));
    vec2 unit = vec2(size.y / size.x, 1.0);
    vec4 sum = vec4(0.0);
    for (int i = 0; i < TAPS; i++) {
        float angle = float(i) * GOLDEN_ANGLE;
        vec2 disc = sqrt((float(i) + 0.5) / float(TAPS)) * vec2(cos(angle), sin(angle)) * RADIUS;
        disc.x += (i & 1) == 0 ? DOUBLE : -DOUBLE;
        sum += texture(Sampler0, texCoord0 + disc * unit * blur);
    }
    fragColor = sum / float(TAPS) * vertexColor.a;
}
