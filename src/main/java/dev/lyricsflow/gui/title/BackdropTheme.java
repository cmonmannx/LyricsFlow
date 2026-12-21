package dev.lyricsflow.gui.title;

/** Ana menünün uzay arka planının renk takımı. Renkler 0xRRGGBB. */
public record BackdropTheme(
    String key,
    int space, int neb1, int neb2, int neb3,
    int planet0, int planet1, int planet2, int ring,
    int accent, int skyTop, int skyLow, int pulse, int grid
) {
    public static final BackdropTheme[] ALL = {
        new BackdropTheme("nebula",
            0x03020C, 0x7A2BFF, 0xFF3FA8, 0x2BB8FF,
            0xFFB0E0, 0xB04FD8, 0x2A0A4A, 0xFFD2F0,
            0xC48BFF, 0x0A0620, 0x3A1A66, 0xFF5FC8, 0x9B5CFF),
        new BackdropTheme("galaxy",
            0x02040E, 0x2B6BFF, 0x2BE0FF, 0x8A5CFF,
            0xC8F4FF, 0x3FA8E8, 0x0A1E44, 0xCFF2FF,
            0x6FC8FF, 0x040A20, 0x123060, 0x3FD8FF, 0x3F9CFF),
        new BackdropTheme("ember",
            0x0A0204, 0xFF3F2B, 0xFF9A2B, 0xB02B6A,
            0xFFE0A0, 0xE8783F, 0x3A0A0A, 0xFFD8B0,
            0xFF8A5C, 0x140406, 0x4A1410, 0xFF6A3F, 0xFF5A3F),
        new BackdropTheme("emerald",
            0x020A08, 0x1FD89A, 0x2BB8FF, 0x7AFF6A,
            0xD8FFE8, 0x3FC890, 0x062A20, 0xD0FFE8,
            0x5CF0B0, 0x041410, 0x0E3A30, 0x3FFFB0, 0x2BE0A0)
    };

    public static BackdropTheme get(int i) {
        return ALL[Math.floorMod(i, ALL.length)];
    }
}
