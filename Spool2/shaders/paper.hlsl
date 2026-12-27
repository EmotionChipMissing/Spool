// Area sample the on-screen footprint of one pixel in the original tile.
// The print raster and exported PNG never go through this shader.
Texture2D source : register(t0, space2);
SamplerState sampling : register(s0, space2);
cbuffer Filter : register(b0, space3) { float4 gain; };
float4 main(float4 color : TEXCOORD0, float2 uv : TEXCOORD1) : SV_Target {
    float2 dx = ddx(uv) / 3.0;
    float2 dy = ddy(uv) / 3.0;
    float4 sum = 0;
    [unroll] for (int j = -1; j <= 1; ++j)
        [unroll] for (int i = -1; i <= 1; ++i)
            sum += source.Sample(sampling, uv + i * dx + j * dy);
    return sum * (1.0 / 9.0) * color * gain;
}
