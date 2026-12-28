Texture2D source : register(t0, space2);
SamplerState sampling : register(s0, space2);
cbuffer Filter : register(b0, space3) { float4 gain; };
float4 resolvePaper(float2 uv) {
    // One screen pixel, including rotation and high-DPI transforms.
    float2 dx = ddx(uv), dy = ddy(uv);
    uint width, height;
    source.GetDimensions(width, height);
    float2 extent = float2(width, height);
    float sizePx = max(length(dx * extent), length(dy * extent));
    if (sizePx <= 1.05) return source.SampleLevel(sampling, uv, 0);
    // Bilinear sampling already covers one texel. Ramp in the extra
    // footprint so nearly native-sized detail is not softened twice.
    float spread = sqrt(max(0.0, 1.0 - 1.0 / (sizePx * sizePx)));
    dx *= spread;
    dy *= spread;
    float4 sum = 0;
    if (sizePx <= 2.4) {
        [unroll] for (int j = 0; j < 2; ++j)
            [unroll] for (int i = 0; i < 2; ++i) {
                float4 tap = source.SampleLevel(sampling, uv + (i - 0.5) * 0.5 * dx + (j - 0.5) * 0.5 * dy, 0);
                sum += float4(tap.rgb * tap.a, tap.a);
            }
        sum *= 0.25;
    } else {
        [unroll] for (int j = 0; j < 4; ++j)
            [unroll] for (int i = 0; i < 4; ++i) {
                float4 tap = source.SampleLevel(sampling, uv + (i - 1.5) * 0.25 * dx + (j - 1.5) * 0.25 * dy, 0);
                sum += float4(tap.rgb * tap.a, tap.a);
            }
        sum *= 0.0625;
    }
    return float4(sum.rgb / max(sum.a, 0.00001), sum.a);
}
float4 main(float4 color : TEXCOORD0, float2 uv : TEXCOORD1) : SV_Target {
    return resolvePaper(uv) * color * gain;
}
