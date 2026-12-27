#version 450
layout(location = 0) in vec4 color;
layout(location = 1) in vec2 uv;
layout(location = 0) out vec4 result;
layout(set = 2, binding = 0) uniform sampler2D source;
layout(set = 3, binding = 0, std140) uniform Filter { vec4 gain; };
vec4 resolvePaper(vec2 uv) {
    // One screen pixel, including rotation and high-DPI transforms.
    vec2 dx = dFdx(uv), dy = dFdy(uv);
    vec2 extent = vec2(textureSize(source, 0));
    float sizePx = max(length(dx * extent), length(dy * extent));
    if (sizePx <= 1.05) return texture(source, uv);
    // Bilinear sampling already covers one texel. Ramp in the extra
    // footprint so nearly native-sized detail is not softened twice.
    float spread = sqrt(max(0.0, 1.0 - 1.0 / (sizePx * sizePx)));
    dx *= spread;
    dy *= spread;
    vec4 sum = vec4(0.0);
    if (sizePx <= 2.4) {
        for (int j = 0; j < 2; ++j)
            for (int i = 0; i < 2; ++i) {
                vec4 tap = texture(source, uv + (i - 0.5) * 0.5 * dx + (j - 0.5) * 0.5 * dy);
                sum += vec4(tap.rgb * tap.a, tap.a);
            }
        sum *= 0.25;
    } else {
        for (int j = 0; j < 4; ++j)
            for (int i = 0; i < 4; ++i) {
                vec4 tap = texture(source, uv + (i - 1.5) * 0.25 * dx + (j - 1.5) * 0.25 * dy);
                sum += vec4(tap.rgb * tap.a, tap.a);
            }
        sum *= 0.0625;
    }
    return vec4(sum.rgb / max(sum.a, 0.00001), sum.a);
}
void main() {
    result = resolvePaper(uv) * color * gain;
}
