/*
 * LyricsFlow — (c) cmonmanx — discord.gg/LyricsFlow
 * The look and layout of this armor HUD follow "Armor HUD" by SaolGhra (MIT License).
 * The warning texture armor_warn.png comes from that mod.
 */
package dev.lyricsflow.render;

import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Armor HUD: the four armor pieces on the vanilla off-hand slot frame, helmet first, left of the hotbar.
 * Under each piece a small bar shows the durability left (green when new, red when almost broken),
 * or the number of points left; a bobbing "!!" warns when a piece is almost broken.
 */
public final class ArmorHud {
	private ArmorHud() {}

	/** The vanilla off-hand slot frame: the texture is 29x24, its left 23x24 is the frame. */
	private static final Identifier FRAME = Identifier.withDefaultNamespace("textures/gui/sprites/hud/hotbar_offhand_left.png");
	private static final Identifier WARN = LyricsFlow.id("textures/gui/armor_warn.png");
	private static final int FRAME_W = 23, FRAME_H = 24, FRAME_TEX_W = 29, FRAME_TEX_H = 24;
	private static final int BAR_W = 13;

	public static void render(GuiGraphics g, DeltaTracker tick) {
		Minecraft mc = Minecraft.getInstance();
		LFConfig c = ConfigManager.get();
		if (!c.enabled || !c.hudArmor || mc.player == null || mc.level == null || mc.options.hideGui) return;
		// armor slots 36..39 of the inventory: boots, leggings, chestplate, helmet
		ItemStack[] st = new ItemStack[4];
		for (int i = 0; i < 4; i++) st[i] = mc.player.getInventory().getItem(36 + i);
		int box = c.armorBox, step = box + c.armorSpacing;
		boolean vertical = c.armorVertical;
		int baseX = g.guiWidth() / 2 + c.armorX;
		int baseY = g.guiHeight() + c.armorY;
		for (int i = 0; i < 4; i++) {
			if (st[i].isEmpty()) continue;
			int x = slotX(vertical, baseX, i, step), y = slotY(vertical, baseY, box, i, step);
			g.blit(RenderPipelines.GUI_TEXTURED, FRAME, x + (box - FRAME_W) / 2, y + (box - FRAME_H) / 2, 0f, 0f,
					FRAME_W, FRAME_H, FRAME_TEX_W, FRAME_TEX_H);
			g.renderItem(st[i], x + (box - 16) / 2, y + (box - 16) / 2);
		}
		for (int i = 0; i < 4; i++) {
			ItemStack s = st[i];
			if (s.isEmpty()) continue;
			int x = slotX(vertical, baseX, i, step), y = slotY(vertical, baseY, box, i, step);
			if (c.armorPoints) points(g, mc, x, y, box, s);
			else bar(g, x, y + box - 6, box, s);
			if (c.armorWarn && low(s, c.armorWarnAt)) warn(g, x, y);
		}
	}

	/** Helmet on the left (or on top), boots on the right (or at the bottom). */
	static int slotX(boolean vertical, int baseX, int i, int step) {
		return vertical ? baseX : baseX + (3 - i) * step;
	}

	static int slotY(boolean vertical, int baseY, int box, int i, int step) {
		return vertical ? baseY - box - i * step : baseY;
	}

	static float ratio(int max, int damage) {
		if (max <= 0) return 0f;
		return Math.max(0f, Math.min(1f, (max - damage) / (float) max));
	}

	static boolean low(ItemStack s, float at) {
		int max = s.getMaxDamage(), dmg = s.getDamageValue();
		return max > 0 && dmg > 0 && ratio(max, dmg) < at;
	}

	/** Durability left as a short bar: a black line, the coloured part on top (hue 0 red .. 120 green). */
	private static void bar(GuiGraphics g, int x, int y, int box, ItemStack s) {
		int max = s.getMaxDamage(), dmg = s.getDamageValue();
		if (max <= 0 || dmg <= 0) return;
		int bx = x + box / 2 - BAR_W / 2;
		float r = ratio(max, dmg);
		int w = Math.max(0, Math.min(BAR_W, Math.round(r * BAR_W)));
		int col = hsv(r * 120f, 1f, 1f);
		g.fill(bx, y, bx + BAR_W, y + 2, 0xFF000000);
		if (w > 0) g.fill(bx, y, bx + w, y + 1, 0xFF000000 | (col & 0xFFFFFF));
	}

	/** Durability points left, small and see-through in the top right of the slot. */
	private static void points(GuiGraphics g, Minecraft mc, int x, int y, int box, ItemStack s) {
		int max = s.getMaxDamage();
		if (max <= 0) return;
		String t = String.valueOf(max - s.getDamageValue());
		g.drawString(mc.font, t, x + box - 2 - mc.font.width(t), y + 2, 0x88FFFFFF, true);
	}

	/** The "!!" bobbing up and down over the top left of the slot. */
	private static void warn(GuiGraphics g, int x, int y) {
		float bob = (float) Math.sin(System.currentTimeMillis() / 200.0) * 2f;
		g.blit(RenderPipelines.GUI_TEXTURED, WARN, x - 1, y - 2 + (int) bob, 0f, 0f, 11, 11, 11, 11);
	}

	static int hsv(float h, float s, float v) {
		h = ((h % 360f) + 360f) % 360f;
		float hh = h / 60f;
		int i = (int) hh % 6;
		float f = hh - (int) hh;
		float p = v * (1 - s), q = v * (1 - f * s), t = v * (1 - (1 - f) * s);
		float r, gg, b;
		switch (i) {
			case 0 -> { r = v; gg = t; b = p; }
			case 1 -> { r = q; gg = v; b = p; }
			case 2 -> { r = p; gg = v; b = t; }
			case 3 -> { r = p; gg = q; b = v; }
			case 4 -> { r = t; gg = p; b = v; }
			default -> { r = v; gg = p; b = q; }
		}
		return 0xFF000000 | (Math.round(r * 255) << 16) | (Math.round(gg * 255) << 8) | Math.round(b * 255);
	}
}
