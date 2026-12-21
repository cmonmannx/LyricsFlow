package dev.lyricsflow.fx;

import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

/**
 * Creamkeys (Anubis Titans'tan): tuşa basınca ve tıklayınca mekanik klavye/fare sesi.
 * Üç kayıtlı paketin (creamy, thock, clicky) farklı tınılarla çalınmasından on ses profili çıkar.
 * Yalnızca sen duyarsın.
 */
public final class CreamKeys {
    /** Profil adları; dil dosyasında lyricsflow.keys.<ad>. */
    public static final String[] PROFILES = {
        "creamy", "thock", "clicky", "deep", "marble", "bubble", "typewriter", "pillow", "pop", "mixed"
    };
    private static final String[] PACK = {"creamy", "thock", "clicky", "thock", "clicky", "creamy", "clicky", "creamy", "thock", ""};
    private static final float[] PITCH = {1.0F, 1.0F, 1.0F, 0.8F, 1.28F, 1.42F, 0.78F, 0.86F, 1.5F, 1.0F};
    private static final String[] PACKS = {"creamy", "thock", "clicky"};
    private static final SoundEvent MOUSE_DOWN = event("keys.mouse.down");
    private static final SoundEvent MOUSE_UP = event("keys.mouse.up");

    private CreamKeys() {
    }

    private static SoundEvent event(String name) {
        return SoundEvent.createVariableRangeEvent(LyricsFlow.id(name));
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    /** Klavye: action 1 basış, 0 bırakış, 2 basılı tutma tekrarı. */
    public static void key(int key, int action) {
        LFConfig cfg = c();
        if (!cfg.keysSoundOn || !cfg.keysKeyboard || action == 2 || key < 0) {
            return;
        }

        if (action == 0 && !cfg.keysRelease) {
            return;
        }

        int p = Mth.clamp(cfg.keysSound, 0, PROFILES.length - 1);
        String pack = PACK[p].isEmpty() ? PACKS[ThreadLocalRandom.current().nextInt(PACKS.length)] : PACK[p];
        String kind = action == 0 ? "up" : (big(key) ? "big" : "down");
        // Her tuş kendi küçük tınısını alır; aynı tuş hep aynı tonda, klavye canlı duyulur.
        float perKey = ((key * 2654435761L >>> 16) % 7 - 3) * 0.012F;
        play(event("keys." + pack + "." + kind), PITCH[p] + perKey);
    }

    /** Fare: action 1 basış, 0 bırakış. */
    public static void mouse(int action) {
        LFConfig cfg = c();
        if (!cfg.keysSoundOn || !cfg.keysMouse) {
            return;
        }

        if (action == 1) {
            play(MOUSE_DOWN, 1.0F);
        } else if (action == 0 && cfg.keysRelease) {
            play(MOUSE_UP, 1.0F);
        }
    }

    private static boolean big(int key) {
        return key == 32 || key == 257 || key == 259 || key == 258 || key == 280 || key == 340 || key == 344;
    }

    private static void play(SoundEvent event, float pitch) {
        float volume = Mth.clamp(c().keysVolume, 0.0F, 1.0F);
        if (volume <= 0.0F) {
            return;
        }

        float jitter = ThreadLocalRandom.current().nextFloat(0.98F, 1.02F);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch * jitter, volume));
    }
}
