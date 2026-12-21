// Prizma desenleri: eldeki aura (prism_aura.fsh) ve karakter (prism_body.fsh) aynı kodu kullanır.

const float TAU = 6.2831853;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p = p * 2.03 + vec2(1.7, 9.2);
        a *= 0.5;
    }
    return v;
}

vec3 hsv(float h, float s, float v) {
    vec3 c = clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    return v * mix(vec3(1.0), c, s);
}

// Üç renk arasında dönen döngü: a -> b -> c -> a
vec3 cycle(vec3 a, vec3 b, vec3 c, float t) {
    t = fract(t) * 3.0;
    if (t < 1.0) return mix(a, b, smoothstep(0.0, 1.0, t));
    if (t < 2.0) return mix(b, c, smoothstep(0.0, 1.0, t - 1.0));
    return mix(c, a, smoothstep(0.0, 1.0, t - 2.0));
}

float stars(vec2 p, float t, float density) {
    vec2 cell = floor(p * density);
    vec2 f = fract(p * density) - 0.5;
    float h = hash(cell);
    if (h < 0.82) return 0.0;
    vec2 off = vec2(hash(cell + 3.1), hash(cell + 7.7)) - 0.5;
    float d = length(f - off * 0.6);
    float tw = 0.5 + 0.5 * sin(t * (2.0 + h * 5.0) + h * 40.0);
    return smoothstep(0.12, 0.0, d) * tw;
}

float voronoiEdge(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    float d1 = 8.0;
    float d2 = 8.0;
    for (int y = -1; y <= 1; y++) {
        for (int x = -1; x <= 1; x++) {
            vec2 g = vec2(float(x), float(y));
            vec2 o = vec2(hash(i + g), hash(i + g + 11.3));
            float d = length(g + o - f);
            if (d < d1) {
                d2 = d1;
                d1 = d;
            } else if (d < d2) {
                d2 = d;
            }
        }
    }
    return d2 - d1;
}

vec3 pattern(int s, vec2 p, vec2 uv, float t, vec2 res, vec3 colA, vec3 colB) {
    if (s == 1) { // buz
        float w = 0.5 + 0.5 * sin((dot(p, vec2(0.55, 0.35)) - t * 0.35) * TAU);
        vec3 c = mix(vec3(0.62, 0.92, 1.0), vec3(0.86, 0.78, 1.0), w);
        return c + vec3(0.9) * stars(p, t, 26.0);
    }
    if (s == 2) { // ateş
        float n = fbm(vec2(p.x * 4.0, p.y * 3.0 - t * 2.2));
        n = clamp(n + (0.55 - uv.y) * 0.5, 0.0, 1.0);
        vec3 c = mix(vec3(0.75, 0.06, 0.0), vec3(1.0, 0.5, 0.05), smoothstep(0.3, 0.55, n));
        return mix(c, vec3(1.0, 0.95, 0.55), smoothstep(0.6, 0.85, n));
    }
    if (s == 3) { // galaksi
        float n = fbm(p * 3.0 + vec2(t * 0.08, -t * 0.05));
        vec3 c = mix(vec3(0.06, 0.03, 0.22), vec3(0.42, 0.1, 0.62), n);
        c = mix(c, vec3(0.95, 0.35, 0.75), smoothstep(0.55, 0.8, fbm(p * 2.0 - t * 0.04)) * 0.6);
        return c + vec3(1.0) * (stars(p, t, 34.0) + stars(p + 0.37, t * 1.3, 18.0));
    }
    if (s == 4) { // okyanus
        float w = 0.5 + 0.5 * sin(p.x * 7.0 + t * 1.6 + sin(p.y * 6.0 + t));
        vec3 c = mix(vec3(0.02, 0.18, 0.5), vec3(0.05, 0.75, 0.85), w);
        float caustic = pow(1.0 - abs(sin(fbm(p * 5.0 + t * 0.3) * TAU)), 10.0);
        return c + vec3(0.7, 0.95, 1.0) * caustic * 0.7;
    }
    if (s == 5) { // zehir
        vec3 c = mix(vec3(0.15, 0.55, 0.05), vec3(0.55, 1.0, 0.15), fbm(p * 4.0 + vec2(0.0, -t * 0.4)));
        vec2 q = vec2(p.x * 7.0, p.y * 7.0 - t * 1.2);
        vec2 cell = floor(q);
        vec2 f = fract(q) - 0.5;
        float r = 0.12 + 0.18 * hash(cell);
        float ring = smoothstep(0.04, 0.0, abs(length(f) - r)) * step(0.55, hash(cell + 2.0));
        return c + vec3(0.8, 1.0, 0.6) * ring;
    }
    if (s == 6) { // gün batımı
        return cycle(vec3(1.0, 0.42, 0.62), vec3(1.0, 0.62, 0.2), vec3(0.55, 0.25, 0.85), p.y * 0.8 + p.x * 0.2 - t * 0.25);
    }
    if (s == 7) { // neon şerit
        float k = fract((p.x + p.y) * 5.0 - t * 0.8);
        float band = smoothstep(0.42, 0.5, k) - smoothstep(0.92, 1.0, k);
        return mix(vec3(1.0, 0.15, 0.75), vec3(0.1, 0.95, 1.0), band);
    }
    if (s == 8) { // kutup ışığı
        float v = sin(p.x * 5.0 + fbm(vec2(p.x * 2.0, t * 0.25)) * 6.0 + p.y * 2.0);
        vec3 c = mix(vec3(0.15, 1.0, 0.55), vec3(0.6, 0.3, 1.0), 0.5 + 0.5 * v);
        return mix(c, vec3(0.1, 0.8, 0.95), 0.5 + 0.5 * sin(p.y * 4.0 - t * 0.7));
    }
    if (s == 9) { // lav
        float e = voronoiEdge(p * 5.0 + vec2(0.0, t * 0.25));
        float glow = smoothstep(0.18, 0.0, e);
        float flicker = 0.75 + 0.25 * sin(t * 3.0 + fbm(p * 6.0) * 6.0);
        vec3 rock = mix(vec3(0.2, 0.03, 0.02), vec3(0.42, 0.08, 0.03), fbm(p * 8.0));
        return mix(rock, mix(vec3(1.0, 0.35, 0.0), vec3(1.0, 0.85, 0.3), glow), glow * flicker);
    }
    if (s == 10) { // hologram
        vec3 c = hsv(p.y * 1.6 + sin(p.x * 9.0) * 0.08 + t * 0.2, 0.45, 1.0);
        float lines = 0.82 + 0.18 * sin(uv.y * res.y * 0.9 - t * 8.0);
        return c * lines;
    }
    if (s == 11) { // şeker
        float k = fract((p.x - p.y) * 6.0 + t * 0.6);
        float band = smoothstep(0.45, 0.5, k) - smoothstep(0.95, 1.0, k);
        return mix(vec3(1.0), vec3(1.0, 0.3, 0.55), band);
    }
    if (s == 12) { // altın
        vec3 c = vec3(1.0, 0.76, 0.28) * (0.78 + 0.3 * fbm(p * 7.0));
        float d = dot(p, vec2(0.8, 0.6)) - fract(t * 0.35) * 3.4 + 1.0;
        return c + vec3(1.0, 0.97, 0.85) * exp(-d * d * 40.0) * 0.9;
    }
    if (s == 13) { // matrix
        float col = floor(p.x * 34.0);
        float sp = 0.4 + hash(vec2(col, 1.0)) * 0.9;
        float drop = fract(p.y * 1.2 + t * sp + hash(vec2(col, 5.0)));
        float glyph = step(0.35, hash(vec2(col, floor(p.y * 40.0) + floor(t * 8.0))));
        float k = pow(drop, 5.0) * (0.4 + 0.6 * glyph);
        return mix(vec3(0.0, 0.18, 0.05), vec3(0.45, 1.0, 0.5), k) + vec3(0.8, 1.0, 0.85) * step(0.985, drop);
    }
    if (s == 14) { // dama
        float c = mod(floor(p.x * 8.0 + t * 0.6) + floor(p.y * 8.0), 2.0);
        return mix(colA, colB, c);
    }
    if (s == 15) { // iki renk
        return mix(colA, colB, 0.5 + 0.5 * sin((dot(p, vec2(0.55, 0.35)) - t * 0.4) * TAU));
    }
    if (s == 16) { // tek renk
        return colA;
    }
    if (s == 17) { // halkalar
        float d = length((uv - vec2(0.5, 0.0)) * vec2(res.x / res.y, 1.0));
        return hsv(d * 2.5 - t * 0.5, 0.78, 1.0);
    }
    if (s == 18) { // plazma
        float v = sin(p.x * 6.0 + t) + sin(p.y * 5.0 - t * 1.3) + sin((p.x + p.y) * 4.0 + t * 0.7) + sin(length(p - 0.5) * 8.0 - t);
        return hsv(v * 0.15 + t * 0.05, 0.75, 1.0);
    }
    if (s == 19) { // kaplan
        float v = sin(p.x * 7.0 + fbm(p * 3.0 + t * 0.1) * 5.0 + t * 0.3);
        return mix(vec3(1.0, 0.55, 0.08), vec3(0.04, 0.02, 0.02), smoothstep(0.35, 0.55, v));
    }
    // gökkuşağı
    return hsv(dot(p, vec2(0.55, 0.35)) - t * 0.15, 0.8, 1.0);
}

