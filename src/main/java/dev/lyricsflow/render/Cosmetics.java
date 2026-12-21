package dev.lyricsflow.render;

import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.media.CosmeticSync;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.player.Player;

public final class Cosmetics {
    public static final String[] IDS = new String[]{
        "none",
        "kuz3y_wqq",
        "lazzyq",
        "buddy_dream",
        "buddy_technoblade",
        "buddy_tommyinnit",
        "buddy_georgenotfound",
        "buddy_sapnap",
        "buddy_notch",
        "buddy_herobrine",
        "buddy_steve",
        "buddy_custom",
        "astronaut_helmet",
        "axolotl",
        "snorkel",
        "cat_ears",
        "pixel_glasses",
        "halo",
        "hair_bow",
        "cap_back",
        "devil_horns",
        "viking",
        "cat_headphones",
        "straw_hat",
        "pirate_hat",
        "spartan",
        "dragon_wings",
        "red_dragon_wings",
        "bat_wings",
        "captain_hat",
        "knight_helmet",
        "top_hat",
        "witch_hat",
        "jack_o_lantern",
        "cowboy_hat",
        "snapback",
        "ninja_band",
        "traffic_cone",
        "crown",
        "party_hat",
        "santa_hat",
        "wizard_hat",
        "chef_hat",
        "beanie",
        "bunny_ears",
        "fox_ears",
        "bear_ears",
        "antlers",
        "flower_crown",
        "propeller_cap",
        "shades",
        "heart_glasses",
        "gamer_headset",
        "frog_hat",
        "mushroom_hat",
        "angel_wings",
        "seraph_wings",
        "gold_wings",
        "phoenix_wings",
        "tri_phoenix_wings",
        "rainbow_wings",
        "tri_rainbow_wings",
        "galaxy_wings",
        "void_wings",
        "tri_demon_wings",
        "ice_wings",
        "tri_crystal_wings",
        "tri_neon_wings",
        "mech_wings",
        "bone_wings",
        "butterfly_wings",
        "fairy_wings",
        "bee_wings",
        "fox_tail",
        "cat_tail",
        "devil_tail",
        "samurai_helmet",
        "oni_mask",
        "flame_crown",
        "ice_crown",
        "orbit_ring",
        "unicorn_horn",
        "mohawk",
        "sombrero",
        "graduation_cap",
        "pilot_goggles",
        "backpack",
        "jetpack",
        "katana_back",
        "guitar_back",
        "scarf",
        "shark_fin",
        "turtle_shell",
        "shoulder_parrot",
        "balloon",
        "dragon_tail"
    };
    private Cosmetics() {
    }

    public static List<String> wornBy(Player p) {
        Minecraft mc = Minecraft.getInstance();
        if (!ConfigManager.get().enabled) {
            return List.of();
        }

        if (p == mc.player) {
            return ConfigManager.get().worn();
        }

        String s = CosmeticSync.of(p.getUUID());
        if (s != null && !s.isEmpty() && !"none".equals(s)) {
            // her karede yeniden ayrıştırmamak için: aynı metin geldiyse hazır listeyi ver
            Object[] hit = PARSED.get(p.getUUID());
            if (hit != null && s.equals(hit[0])) {
                @SuppressWarnings("unchecked")
                List<String> ready = (List<String>)hit[1];
                return ready;
            }

            List<String> out = new ArrayList<>();

            for (String x : s.split(",")) {
                if (!x.isEmpty() && !"none".equals(x) && !x.startsWith("kn_") && !out.contains(x) && out.size() < 5) {
                    out.add(x);
                }
            }

            if (PARSED.size() > 256) {
                PARSED.clear();
            }

            out = List.copyOf(out);
            PARSED.put(p.getUUID(), new Object[]{s, out});
            return out;
        } else {
            return List.of();
        }
    }

    private static final java.util.Map<java.util.UUID, Object[]> PARSED = new java.util.HashMap<>();

    public static List<String> forEntity(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return List.of();
        } else if (mc.player != null && entityId == mc.player.getId()) {
            return wornBy(mc.player);
        } else {
            return mc.level.getEntity(entityId) instanceof Player p ? wornBy(p) : List.of();
        }
    }

    public static Player playerOf(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        } else {
            return mc.level.getEntity(entityId) instanceof Player p ? p : null;
        }
    }
}
