#version 150


uniform vec2 RectSize;
uniform vec4 Params;
uniform vec4 BorderColor;
uniform vec4 ShadowColor;
uniform vec4 ColorModulator;

in vec2 vLocal;
in vec4 vColor;

out vec4 fragColor;

float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, vec2(0.0))) - r;
}

void main() {
    vec2 halfSize = max(RectSize, vec2(0.0));
    float limit = min(halfSize.x, halfSize.y);

    float r  = clamp(Params.x, 0.0, limit);
    float bw = clamp(Params.y, 0.0, limit);
    float soft = max(Params.z, 0.001);

    float aa = max(max(fwidth(vLocal.x), fwidth(vLocal.y)), 0.0001);

    float d = sdRoundBox(vLocal, halfSize, r);
    float outerA = 1.0 - smoothstep(-0.5 * aa, 0.5 * aa, d);

    float innerA = 0.0;
    if (bw > 0.0) {
        float dIn = sdRoundBox(vLocal, halfSize - vec2(bw), max(r - bw, 0.0));
        innerA = 1.0 - smoothstep(-0.5 * aa, 0.5 * aa, dIn);
    }

    float ds = d - Params.w;
    float z = ds / max(soft * 0.5, 0.001);
    float glowA = (1.0 / (1.0 + exp(1.702 * z))) * ShadowColor.a;

    float fillA   = vColor.a * outerA;
    float borderA = BorderColor.a * max(outerA - innerA, 0.0);

    vec3 rgb = ShadowColor.rgb * glowA;
    float a = glowA;

    rgb = vColor.rgb * fillA + rgb * (1.0 - fillA);
    a = fillA + a * (1.0 - fillA);

    rgb = BorderColor.rgb * borderA + rgb * (1.0 - borderA);
    a = borderA + a * (1.0 - borderA);

    if (a <= 0.0) {
        discard;
    }

    fragColor = vec4(rgb, a) * ColorModulator;
}
