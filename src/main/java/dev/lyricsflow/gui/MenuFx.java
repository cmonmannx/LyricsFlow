/*
 * LyricsFlow — (c) cmonmanx — discord.gg/LyricsFlow
 * Original author: cmonmanx. Do not reupload, resell or claim as your own.
 */
package dev.lyricsflow.gui;

import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.render.Gfx;
import dev.lyricsflow.util.Col;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Menu themes: Winter, Sakura, Summer and Halloween. Each one tints the menu, fills the panel with its own soft
 * animation (snow, petals, fireflies, bats), opens with a themed shine and bursts on every click.
 */
public final class MenuFx {
	private MenuFx() {}

	public static final int NONE = 0, WINTER = 1, SAKURA = 2, SUMMER = 3, HALLOWEEN = 4;
	public static final String[] KEYS = {"lyricsflow.menutheme.none", "lyricsflow.menutheme.winter", "lyricsflow.menutheme.sakura",
			"lyricsflow.menutheme.summer", "lyricsflow.menutheme.halloween"};

	public static int theme() {
		int t = ConfigManager.get().menuTheme;
		return t < 0 || t > 4 ? 0 : t;
	}

	/** The menu tint of a theme (0 = keep the normal look). */
	public static int tint(int t) {
		return switch (t) {
			case WINTER -> 0x6EC8FF;
			case SAKURA -> 0xFF86C2;
			case SUMMER -> 0xFFAE45;
			case HALLOWEEN -> 0xFF7A1C;
			default -> 0;
		};
	}

	/** The color used for the menu: your own menu color wins, otherwise the theme's. */
	public static int menuColor() {
		int own = ConfigManager.get().menuColor;
		return own != 0 ? own : tint(theme());
	}

	private static final class P {
		float x, y, vx, vy, life, max, size, rot, vr, phase;
		int kind, color;
		boolean burst;
	}

	private static final List<P> PS = new ArrayList<>();
	private static final Random R = new Random();
	private static long last;
	private static float spawnAcc;
	private static int lastTheme = -1;
	private static float lastW, lastH;

	/** Resets the particles (theme changed or menu reopened). */
	public static void reset() { PS.clear(); spawnAcc = 0; last = 0; }

	/** Ambient animation inside the panel (drawn over the panel background, under the cards). */
	public static void ambient(GuiGraphics g, float px, float py, float pw, float ph, float a, float openSec) {
		int t = theme();
		var c = ConfigManager.get();
		if (t != lastTheme) { reset(); lastTheme = t; }
		long now = System.nanoTime();
		float dt = last == 0 ? 0.016f : Math.min(0.05f, (now - last) / 1e9f);
		last = now;
		lastW = pw; lastH = ph;
		if (t == NONE) { PS.removeIf(p -> !p.burst); stepAndDraw(g, px, py, a, dt, false); return; }
		int col = tint(t) | 0xFF000000;
		// stay inside the panel's rounded corners: effects are inset by the corner radius so they
		// don't paint the square corner that the rounded panel leaves transparent.
		float R = 16f;
		g.enableScissor((int) px, (int) py, (int) Math.ceil(px + pw), (int) Math.ceil(py + ph));
		// a soft themed glow in a corner of the panel
		switch (t) {
			case SUMMER -> {
				float pulse = 0.5f + 0.5f * (float) Math.sin(now / 1e9 * 0.8);
				Gfx.glow(g, px + pw - 70, py - 30, 60, 60, 30, 40, Col.alpha(0xFFFFC266, a * (0.20f + 0.08f * pulse)));
			}
			case WINTER -> Gfx.gradientV(g, px + R, py + ph - 40, pw - 2 * R, 40 - R, Col.alpha(0x006EC8FF, a), Col.alpha(0xFF6EC8FF, a * 0.10f));
			case HALLOWEEN -> Gfx.gradientV(g, px + R, py + ph - 50, pw - 2 * R, 50 - R, Col.alpha(0x007A2BFF, a), Col.alpha(0xFF7A2BFF, a * 0.16f));
			case SAKURA -> Gfx.glow(g, px - 30, py - 30, 70, 70, 35, 40, Col.alpha(0xFFFF9FD0, a * 0.16f));
			default -> {}
		}
		// keep a gentle stream of particles coming
		if (c.menuFx) {
			float rate = switch (t) { case WINTER -> 7f; case SAKURA -> 3.2f; case SUMMER -> 2.6f; default -> 1.8f; };
			spawnAcc += dt * rate;
			while (spawnAcc >= 1f && PS.size() < 70) {
				spawnAcc -= 1f;
				PS.add(ambientParticle(t, pw, ph));
			}
		}
		// opening: a shine sweeps over the panel in the theme color
		if (openSec < 0.9f) {
			float k = openSec / 0.9f;
			float sx = px - 80 + (pw + 160) * Anim_ease(k);
			for (int i = 0; i < 14; i++) {
				float off = i * 4f;
				Gfx.rect(g, sx + off - ph * 0.35f, py + R, 3.6f, ph - 2 * R, Col.alpha(col, a * 0.035f * (1f - Math.abs(i - 7) / 7f) * (1f - k)));
			}
		}
		stepAndDraw(g, px, py, a, dt, false);
		g.disableScissor();
	}

	private static float Anim_ease(float k) { return 1f - (float) Math.pow(1f - k, 3); }

	/** The click and open bursts, drawn on top of everything. */
	public static void bursts(GuiGraphics g, float px, float py, float a) {
		stepAndDraw(g, px, py, a, 0f, true);
	}

	/** A burst of themed particles at a point (panel coordinates relative to px/py given to the draw calls). */
	public static void burst(float x, float y, int n) {
		int t = theme();
		if (t == NONE || !ConfigManager.get().menuClickFx) return;
		for (int i = 0; i < n && PS.size() < 140; i++) {
			P p = base(t);
			p.burst = true;
			p.x = x; p.y = y;
			double ang = R.nextDouble() * Math.PI * 2;
			float sp = 30f + R.nextFloat() * 55f;
			p.vx = (float) Math.cos(ang) * sp;
			p.vy = (float) Math.sin(ang) * sp - (t == SUMMER ? 20 : 0);
			p.max = p.life = 0.55f + R.nextFloat() * 0.35f;
			p.size *= 0.9f;
			PS.add(p);
		}
	}

	private static float bx, by;

	/** Remembers where the panel sits so clicks can be turned into panel coordinates. */
	public static void origin(float px, float py) { bx = px; by = py; }

	/** Click on the menu at screen-space menu coordinates. */
	public static void click(double mx, double my) { burst((float) (mx - bx), (float) (my - by), 12); }

	/** Opening: a burst from the middle of the panel. */
	public static void opened() {
		reset();
		if (theme() != NONE && lastW > 0) burst(lastW / 2f, lastH / 2f, 26);
	}

	private static P base(int t) {
		P p = new P();
		p.kind = t;
		p.rot = R.nextFloat() * 6.28f;
		p.vr = (R.nextFloat() - 0.5f) * 3f;
		p.phase = R.nextFloat() * 6.28f;
		switch (t) {
			case WINTER -> { p.size = 0.8f + R.nextFloat() * 1.8f; p.color = R.nextInt(4) == 0 ? 0xFFBFE6FF : 0xFFFFFFFF; }
			case SAKURA -> { p.size = 1.8f + R.nextFloat() * 1.6f; p.color = R.nextBoolean() ? 0xFFFFB3D6 : 0xFFFF86C2; }
			case SUMMER -> { p.size = 0.9f + R.nextFloat() * 1.3f; p.color = R.nextBoolean() ? 0xFFFFE07A : 0xFFFFB347; }
			default -> { p.size = 1.6f + R.nextFloat() * 1.4f; p.color = R.nextInt(3) == 0 ? 0xFF9B4DFF : 0xFFFF8A2A; }
		}
		return p;
	}

	private static P ambientParticle(int t, float pw, float ph) {
		P p = base(t);
		switch (t) {
			case WINTER -> { p.x = R.nextFloat() * pw; p.y = -4; p.vx = 4f; p.vy = 12f + R.nextFloat() * 14f; p.max = 12f; }
			case SAKURA -> { p.x = R.nextFloat() * pw * 0.8f - 20; p.y = -6; p.vx = 9f + R.nextFloat() * 8f; p.vy = 10f + R.nextFloat() * 8f; p.max = 14f; }
			case SUMMER -> { p.x = R.nextFloat() * pw; p.y = ph + 4; p.vx = 0; p.vy = -(5f + R.nextFloat() * 6f); p.max = 9f; }
			default -> {
				if (R.nextInt(3) == 0) { // a bat flying across
					p.kind = 40;
					boolean ltr = R.nextBoolean();
					p.x = ltr ? -10 : pw + 10; p.y = 20 + R.nextFloat() * ph * 0.5f;
					p.vx = (ltr ? 1 : -1) * (24f + R.nextFloat() * 14f); p.vy = (R.nextFloat() - 0.5f) * 4f;
					p.size = 2.2f + R.nextFloat(); p.color = 0xFF1B1024; p.max = 8f;
				} else { // embers rising
					p.x = R.nextFloat() * pw; p.y = ph + 4; p.vy = -(8f + R.nextFloat() * 8f); p.max = 8f;
				}
			}
		}
		p.life = p.max;
		return p;
	}

	private static void stepAndDraw(GuiGraphics g, float px, float py, float a, float dt, boolean bursts) {
		float tsec = System.nanoTime() / 1e9f;
		for (int i = PS.size() - 1; i >= 0; i--) {
			P p = PS.get(i);
			if (p.burst != bursts) continue;
			float d = bursts ? Math.min(0.05f, 1f / 60f) : dt;
			p.life -= d;
			if (p.life <= 0 || p.y > lastH + 20 || p.y < -30 || p.x < -40 || p.x > lastW + 40) { PS.remove(i); continue; }
			if (p.burst) { p.vx *= (1f - 2.6f * d); p.vy *= (1f - 2.6f * d); p.vy += (p.kind == SUMMER ? -6 : 22) * d; }
			p.x += p.vx * d + (p.kind == WINTER || p.kind == SAKURA ? (float) Math.sin(tsec * 1.3f + p.phase) * 6f * d : 0);
			p.y += p.vy * d;
			p.rot += p.vr * d;
			float life = p.life / p.max;
			float fade = p.burst ? life : Math.min(1f, Math.min(life * 3f, (p.max - p.life) * 2f));
			draw(g, px + p.x, py + p.y, p, a * fade, tsec);
		}
	}

	private static void draw(GuiGraphics g, float x, float y, P p, float a, float tsec) {
		if (a < 0.01f) return;
		switch (p.kind) {
			case WINTER -> {
				if (p.size > 1.9f) { // a little six-armed flake
					g.pose().pushMatrix();
					g.pose().translate(x, y);
					for (int k = 0; k < 3; k++) {
						g.pose().pushMatrix();
						g.pose().rotate(p.rot + k * 1.047f);
						Gfx.rect(g, -p.size * 1.3f, -0.25f, p.size * 2.6f, 0.5f, Col.alpha(p.color, a * 0.85f));
						g.pose().popMatrix();
					}
					g.pose().popMatrix();
				} else Gfx.circle(g, x, y, p.size * 0.6f, Col.alpha(p.color, a * 0.8f));
			}
			case SAKURA -> {
				g.pose().pushMatrix();
				g.pose().translate(x, y);
				g.pose().rotate(p.rot);
				float squish = 0.55f + 0.45f * Math.abs((float) Math.sin(tsec * 2f + p.phase));
				Gfx.round(g, -p.size, -p.size * 0.5f * squish, p.size * 2f, p.size * squish, p.size * 0.5f * squish, Col.alpha(p.color, a * 0.85f));
				g.pose().popMatrix();
			}
			case SUMMER -> {
				float pulse = 0.55f + 0.45f * (float) Math.sin(tsec * 3f + p.phase);
				Gfx.circle(g, x, y, p.size * 2.6f, Col.alpha(p.color, a * 0.14f * pulse));
				Gfx.circle(g, x, y, p.size * 0.7f, Col.alpha(0xFFFFF6C8, a * (0.6f + 0.4f * pulse)));
			}
			case 40 -> { // bat: body and two flapping wings
				float flap = (float) Math.sin(tsec * 14f + p.phase) * 0.6f;
				float s = p.size;
				g.pose().pushMatrix();
				g.pose().translate(x, y);
				for (int side = -1; side <= 1; side += 2) {
					g.pose().pushMatrix();
					g.pose().rotate(side * (0.35f + flap));
					Gfx.round(g, side < 0 ? -s * 2.4f : 0, -s * 0.35f, s * 2.4f, s * 0.7f, s * 0.35f, Col.alpha(p.color, a * 0.95f));
					g.pose().popMatrix();
				}
				Gfx.circle(g, 0, 0, s * 0.6f, Col.alpha(p.color, a));
				Gfx.circle(g, -s * 0.22f, -s * 0.15f, s * 0.13f, Col.alpha(0xFFFF8A2A, a));
				Gfx.circle(g, s * 0.22f, -s * 0.15f, s * 0.13f, Col.alpha(0xFFFF8A2A, a));
				g.pose().popMatrix();
			}
			default -> { // halloween embers
				Gfx.circle(g, x, y, p.size * 1.8f, Col.alpha(p.color, a * 0.12f));
				Gfx.circle(g, x, y, p.size * 0.55f, Col.alpha(p.color, a * 0.9f));
			}
		}
	}
}
