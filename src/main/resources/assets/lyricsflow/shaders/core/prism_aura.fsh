#version 330

// Prizma aurası: birinci şahıstaki eller, kollar ve tutulan eşya akan bir desenle yeniden boyanır.
// CaptureSampler yalnızca elleri/eşyaları tutar; HaloSampler onun bulanıklaştırılmış halidir.

uniform sampler2D CaptureSampler;
uniform sampler2D HaloSampler;

layout(std140) uniform PrismConfig {
    vec4 P0; // zaman (sn), parlaklık, dış ışıma, renk gücü
    vec4 P1; // renk A rgb, desen
    vec4 P2; // renk B rgb, hız
};

in vec2 texCoord;

out vec4 fragColor;

#moj_import <lyricsflow:prism.glsl>

void main() {
    float t = P0.x * P2.w;
    float brightness = P0.y;
    float outerGlow = P0.z;
    float strength = P0.w;
    int style = int(P1.w + 0.5);

    vec4 hand = texture(CaptureSampler, texCoord);
    float h0 = texture(HaloSampler, texCoord).a;
    if (hand.a <= 0.0 && h0 <= 0.002) {
        discard;
    }

    vec2 res = vec2(textureSize(CaptureSampler, 0));
    vec2 p = texCoord * vec2(res.x / res.y, 1.0);
    vec3 tint = pattern(style, p, texCoord, t, res, P1.rgb, P2.rgb);

    vec3 color = vec3(0.0);
    if (hand.a > 0.0) {
        vec3 base = hand.rgb / hand.a;
        float lum = dot(base, vec3(0.299, 0.587, 0.114));
        // Dokunun açık/koyu ayrıntısı kalsın, rengi desenden gelsin.
        vec3 recolored = tint * (0.30 + 0.95 * lum);
        vec3 mixed = mix(base, recolored, strength);
        float edge = 1.0 - smoothstep(0.55, 0.95, h0);
        vec3 glow = tint * (0.10 + 0.22 * edge) * brightness;
        color = (mixed * (0.85 + 0.25 * brightness) + glow) * hand.a;
    }

    // Elin hemen dışında hafif bir hale.
    float outside = 1.0 - hand.a;
    float near = 1.0 - exp(-2.6 * h0);
    color += tint * near * near * outerGlow * 0.6 * outside;

    fragColor = vec4(color, hand.a);
}
