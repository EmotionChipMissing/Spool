#version 450
layout(location = 0) in vec4 color;
layout(location = 1) in vec2 uv;
layout(location = 0) out vec4 result;
layout(set = 2, binding = 0) uniform sampler2D source;
layout(set = 3, binding = 0, std140) uniform Filter { vec4 gain; };
void main() {
    vec2 dx = dFdx(uv) / 3.0, dy = dFdy(uv) / 3.0;
    vec4 sum = vec4(0.0);
    for (int j = -1; j <= 1; ++j)
        for (int i = -1; i <= 1; ++i)
            sum += texture(source, uv + i * dx + j * dy);
    result = sum * (1.0 / 9.0) * color * gain;
}
