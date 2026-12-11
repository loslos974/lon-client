#version 330

uniform sampler2D u_BlurTextureSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform LiquidGlassConfig {
    vec2 u_PanelSize;
    float u_CornerRadius;
    vec4 u_GlassColor;
    float u_BorderThickness;
    float u_GlassAlpha;
};

in vec2 texCoord;
out vec4 fragColor;

float roundedBoxSdf(vec2 point, vec2 halfSize, float radius) {
    vec2 q = abs(point) - halfSize + radius;
    return length(max(q, vec2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
}

void main() {
    vec2 u_Resolution = OutSize;
    vec2 pixel = texCoord * u_Resolution;
    vec2 local = pixel - u_Resolution * 0.5;
    vec2 panelSize = u_PanelSize * u_Resolution;
    float radius = min(u_CornerRadius, min(panelSize.x, panelSize.y) * 0.5);
    vec2 halfSize = max(panelSize * 0.5 - vec2(radius), vec2(0.0));
    float distanceToEdge = roundedBoxSdf(local, halfSize, radius);

    vec2 gradient = vec2(dFdx(distanceToEdge), dFdy(distanceToEdge));
    vec2 normal = length(gradient) > 0.0001 ? normalize(gradient) : vec2(0.0, -1.0);
    float edge = 1.0 - smoothstep(0.0, max(u_BorderThickness, 0.5), abs(distanceToEdge));
    float inside = 1.0 - smoothstep(-0.75, 0.75, distanceToEdge);

    vec2 refractedUv = clamp(texCoord + normal * (1.65 / u_Resolution), vec2(0.001), vec2(0.999));
    vec4 background = texture(u_BlurTextureSampler, texCoord);
    vec4 refracted = texture(u_BlurTextureSampler, refractedUv);
    vec3 glass = mix(refracted.rgb, u_GlassColor.rgb, u_GlassAlpha);
    float sideRim = pow(1.0 - abs(normal.y), 4.0) * edge * 0.16;
    float topGlint = exp(-abs(local.y + panelSize.y * 0.5) * 0.16) * inside * 0.055;
    vec3 panelColor = mix(background.rgb, glass, inside);
    panelColor += vec3(0.95, 0.98, 1.0) * (sideRim + topGlint);
    fragColor = vec4(panelColor, background.a);
}
