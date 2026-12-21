package dev.lyricsflow.fx;

import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Zırhı gizle (Anubis Titans'tan): giydiğin zırh yalnızca kendi ekranında görünmez, derin görünür. */
public final class NoArmor {
    private NoArmor() {
    }

    public static boolean on() {
        return ConfigManager.get().noArmor;
    }

    /** Bu parça gerçekten görünüyor mu (zırhı gizle açıksa kendi karakterimizde görünmez). */
    public static boolean wears(net.minecraft.world.entity.player.Player player, net.minecraft.world.entity.EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (stack.isEmpty()) {
            return false;
        }

        LFConfig cfg = ConfigManager.get();
        if (!cfg.noArmor || player != Minecraft.getInstance().player) {
            return true;
        }

        return slot == net.minecraft.world.entity.EquipmentSlot.CHEST && stack.is(Items.ELYTRA) && cfg.noArmorElytra;
    }

    public static void apply(LivingEntity entity, HumanoidRenderState state) {
        LFConfig cfg = ConfigManager.get();
        if (!cfg.noArmor || entity == null || entity != Minecraft.getInstance().player) {
            return;
        }

        state.headEquipment = ItemStack.EMPTY;
        ItemStack chest = state.chestEquipment;
        boolean elytra = chest != null && chest.is(Items.ELYTRA);
        if (!elytra || !cfg.noArmorElytra) {
            state.chestEquipment = ItemStack.EMPTY;
        }

        state.legsEquipment = ItemStack.EMPTY;
        state.feetEquipment = ItemStack.EMPTY;
    }
}
