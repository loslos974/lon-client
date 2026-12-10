#version 330

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform KawaseConfig {
    float Offset;
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 stepSize = vec2(Offset) / InSize;
    vec4 color = texture(InSampler, texCoord + stepSize * vec2(-1.0, -1.0));
    color += texture(InSampler, texCoord + stepSize * vec2(1.0, -1.0));
    color += texture(InSampler, texCoord + stepSize * vec2(-1.0, 1.0));
    color += texture(InSampler, texCoord + stepSize * vec2(1.0, 1.0));
    color += texture(InSampler, texCoord) * 2.0;
    fragColor = color / 6.0;
}
