#version 330

// Prizma aurası "tüm vücut": karakterin derisi, eldeki eşyayla aynı ekran desenine boyanır.
// Sampler3 ayarları taşır: (0,0) desen/hız/güç/parlaklık, (1,0) renk A, (2,0) renk B.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
#moj_import <lyricsflow:prism.glsl>

uniform sampler2D Sampler0;
uniform sampler2D Sampler3;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexPerFaceColorBack;
in vec4 vertexPerFaceColorFront;
in vec4 lightMapColor;
in vec4 overlayColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 skin = texture(Sampler0, texCoord0);
    if (skin.a < 0.1) {
        discard;
    }

    vec4 cfg = texelFetch(Sampler3, ivec2(0, 0), 0);
    vec3 colA = texelFetch(Sampler3, ivec2(1, 0), 0).rgb;
    vec3 colB = texelFetch(Sampler3, ivec2(2, 0), 0).rgb;
    int style = int(cfg.r * 255.0 + 0.5);
    float speed = cfg.g * 3.0;
    float strength = cfg.b;
    float brightness = cfg.a * 1.5;
    float t = GameTime * 1200.0 * speed;

    vec2 res = ScreenSize;
    vec2 uv = gl_FragCoord.xy / res;
    // Karakter ekranda eldeki eşyadan çok daha küçük; desen sıklaşsın ki şeritler/yıldızlar seçilsin.
    vec2 p = uv * vec2(res.x / res.y, 1.0) * 2.4;
    vec3 tint = pattern(style, p, uv, t, res, colA, colB);

    float lum = dot(skin.rgb, vec3(0.299, 0.587, 0.114));
    vec3 recolored = tint * (0.30 + 0.95 * lum);
    vec3 color = mix(skin.rgb, recolored, strength);

    // Gölgelendirme yarı yarıya: şekil okunsun ama desen eldeki gibi parlak kalsın.
    vec4 face = gl_FrontFacing ? vertexPerFaceColorFront : vertexPerFaceColorBack;
    vec3 shade = face.rgb * ColorModulator.rgb * lightMapColor.rgb;
    color = color * mix(shade, vec3(1.0), 0.45) * (0.85 + 0.25 * brightness) + tint * 0.12 * brightness;
    color = mix(overlayColor.rgb, color, overlayColor.a);

    fragColor = apply_fog(vec4(color, skin.a * face.a), sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
