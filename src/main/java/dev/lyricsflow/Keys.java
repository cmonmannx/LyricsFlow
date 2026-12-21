package dev.lyricsflow;

import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.lyricsflow.app.cosmetic.PhoneMenu;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.gui.LyricsFlowScreen;
import dev.lyricsflow.gui.PlayerScreen;
import dev.lyricsflow.gui.UiSounds;
import dev.lyricsflow.media.MediaManager;
import dev.lyricsflow.media.Track;
import dev.lyricsflow.render.WorldLyrics;
import java.util.HashMap;
import java.util.Locale;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.network.chat.Component;

public final class Keys {
    public static final Category CATEGORY = Category.register(LyricsFlow.id("main"));
    public static KeyMapping openMenu;
    public static KeyMapping playPause;
    public static KeyMapping next;
    public static KeyMapping previous;
    public static KeyMapping openPlayer;
    public static KeyMapping toggle;
    public static KeyMapping lyricsEarlier;
    public static KeyMapping lyricsLater;
    public static KeyMapping capes;
    public static KeyMapping inspect;
    public static KeyMapping freelook;
    public static KeyMapping zoom;
    public static KeyMapping aspectUp;
    public static KeyMapping aspectDown;
    public static KeyMapping emote;
    public static KeyMapping quickAdjust;
    private static boolean movedKeys;

    private Keys() {
    }

    public static void register() {
        openMenu = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.menu", Type.KEYSYM, 75, CATEGORY));
        playPause = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.play_pause", Type.KEYSYM, 264, CATEGORY));
        next = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.next", Type.KEYSYM, 262, CATEGORY));
        openPlayer = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.player", Type.KEYSYM, 74, CATEGORY));
        toggle = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.onoff", Type.KEYSYM, 79, CATEGORY));
        previous = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.previous", Type.KEYSYM, 263, CATEGORY));
        lyricsEarlier = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.earlier", Type.KEYSYM, 93, CATEGORY));
        lyricsLater = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.later", Type.KEYSYM, 91, CATEGORY));
        // Kozmetik/pelerin sayfası: varsayılan boş (N emote'un).
        capes = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.capes", Type.KEYSYM, -1, CATEGORY));
        // Silah inceleme: R (oyunda boş bir tuş).
        inspect = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.inspect", Type.KEYSYM, 82, CATEGORY));
        // Serbest bakış: Sol Alt (Mac'te Option), oyunda boş.
        freelook = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.freelook", Type.KEYSYM, 342, CATEGORY));
        // Zoom: C. Görüntü oranı artır/azalt: varsayılan boş.
        zoom = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.zoom", Type.KEYSYM, 67, CATEGORY));
        aspectUp = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.aspect_up", Type.KEYSYM, -1, CATEGORY));
        aspectDown = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.aspect_down", Type.KEYSYM, -1, CATEGORY));
        // Emote: N.
        emote = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.emote", Type.KEYSYM, 78, CATEGORY));
        // Hızlı ayar: orta fare tuşu; bas aç, bas kapa (Kontroller'den değiştirilebilir).
        quickAdjust = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyricsflow.quick_adjust", Type.MOUSE, 2, CATEGORY));
    }

    private static void moveOldKeys(Minecraft mc) {
        movedKeys = true;
        // Menü varsayılanı yeniden K: eski varsayılan Sağ Shift'te kalanları bir kez K'ya taşı.
        LFConfig cfg = ConfigManager.get();
        if (!cfg.menuKeyBackToK && mc.options != null) {
            cfg.menuKeyBackToK = true;
            cfg.menuKeyMoved = true;
            if (move(openMenu, "key.keyboard.right.shift")) {
                KeyMapping.resetMapping();
                mc.options.save();
            }

            ConfigManager.save();
        }

        // Bir kez: N artık emote (pelerin sayfası boş), zoom ve silah inceleme kapalı başlar.
        if (!cfg.keysV2 && mc.options != null) {
            cfg.keysV2 = true;
            cfg.zoomOn = false;
            cfg.inspectOn = false;
            boolean changedKeys = false;
            if ("key.keyboard.n".equals(capes.saveString())) {
                capes.setKey(capes.getDefaultKey());
                changedKeys = true;
            }

            changedKeys |= move(emote, "key.keyboard.b");
            if (changedKeys) {
                KeyMapping.resetMapping();
                mc.options.save();
            }

            ConfigManager.save();
        }

        if (ConfigManager.moveKeys && mc.options != null) {
            ConfigManager.moveKeys = false;
            boolean changed = false;
            changed |= move(openMenu, "key.keyboard.period");
            changed |= move(openPlayer, "key.keyboard.semicolon");
            changed |= move(toggle, "key.keyboard.right.bracket");
            if (changed) {
                KeyMapping.resetMapping();
                mc.options.save();
            }

            ConfigManager.save();
        }
    }

    private static boolean move(KeyMapping k, String old) {
        if (!old.equals(k.saveString())) {
            return false;
        }

        k.setKey(k.getDefaultKey());
        return true;
    }

    public static void tick(Minecraft mc) {
        if (!movedKeys) {
            moveOldKeys(mc);
        }

        while (openMenu.consumeClick()) {
            if (mc.screen == null) {
                PhoneMenu.open(mc);
            }
        }

        while (capes.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
                LyricsFlowScreen.openAt(mc, LyricsFlowScreen.Tab.COSMETICS);
            }
        }

        while (openPlayer.consumeClick()) {
            if (mc.screen == null) {
                mc.setScreen(new PlayerScreen());
            }
        }

        while (toggle.consumeClick()) {
            LFConfig c = ConfigManager.get();
            c.enabled = !c.enabled;
            ConfigManager.save();
            if (!c.enabled) {
                WorldLyrics.clear();
            }

            mc.gui
                .setOverlayMessage(
                    Component.literal("LyricsFlow: ")
                        .append(
                            Component.translatable(c.enabled ? "lyricsflow.toggle.on" : "lyricsflow.toggle.off")
                                .withStyle(c.enabled ? ChatFormatting.GREEN : ChatFormatting.RED)
                        ),
                    false
                );
            UiSounds.play(c.enabled ? UiSounds.TOGGLE_ON : UiSounds.TOGGLE_OFF, 1.0F);
        }

        while (zoom.consumeClick()) {
            dev.lyricsflow.fx.Zoom.pressed();
        }

        dev.lyricsflow.fx.Zoom.tick(mc);
        int ratio = 0;
        while (aspectUp.consumeClick()) {
            ratio++;
        }

        while (aspectDown.consumeClick()) {
            ratio--;
        }

        if (ratio != 0 && mc.screen == null && ConfigManager.get().enabled) {
            float r = dev.lyricsflow.fx.View.nudgeAspect(ratio);
            ConfigManager.save();
            mc.gui.setOverlayMessage(Component.literal("LyricsFlow: ").append(Component.translatable("lyricsflow.toast.aspect", String.format(Locale.ROOT, "%.2f", r))), false);
        }

        while (lyricsEarlier.consumeClick()) {
            nudge(mc, 100);
        }

        while (lyricsLater.consumeClick()) {
            nudge(mc, -100);
        }

        boolean media = ConfigManager.get().mediaKeys;

        while (playPause.consumeClick()) {
            if (media) {
                MediaManager.get().playPause();
            }
        }

        while (next.consumeClick()) {
            if (media) {
                MediaManager.get().next();
            }
        }

        while (previous.consumeClick()) {
            if (media) {
                MediaManager.get().previous();
            }
        }
    }

    public static KeyMapping[] all() {
        return new KeyMapping[]{openMenu, openPlayer, capes, toggle, emote, quickAdjust, playPause, next, previous};
    }

    private static void nudge(Minecraft mc, int ms) {
        Track t = MediaManager.get().track();
        if (t != null) {
            LFConfig c = ConfigManager.get();
            if (c.songOffsets == null) {
                c.songOffsets = new HashMap<>();
            }

            int v = Math.max(-5000, Math.min(5000, c.songOffsets.getOrDefault(t.key(), 0) + ms));
            if (v == 0) {
                c.songOffsets.remove(t.key());
            } else {
                c.songOffsets.put(t.key(), v);
            }

            ConfigManager.save();
            String shown = v == 0 ? "0 s" : (v > 0 ? "+" : "") + String.format(Locale.ROOT, "%.1f s", v / 1000.0);
            mc.gui.setOverlayMessage(Component.literal("LyricsFlow: ").append(Component.translatable("lyricsflow.toast.song_offset", shown)), false);
            UiSounds.play(UiSounds.CLICK, ms > 0 ? 1.15F : 0.9F);
        }
    }
}
