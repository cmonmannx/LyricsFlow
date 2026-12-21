package dev.lyricsflow;

import dev.lyricsflow.app.Core;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.gui.Ui;
import dev.lyricsflow.media.CosmeticSync;
import dev.lyricsflow.media.MediaManager;
import dev.lyricsflow.perf.AutoPerf;
import dev.lyricsflow.render.Chroma;
import dev.lyricsflow.render.CosmeticLayer;
import dev.lyricsflow.render.ExtraHud;
import dev.lyricsflow.render.HelmetLayer;
import dev.lyricsflow.render.Hud;
import dev.lyricsflow.render.LivePing;
import dev.lyricsflow.render.WorldLyrics;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.InteractionResult;

public class LyricsFlowClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ConfigManager.load();
        Keys.register();
        dev.lyricsflow.cape.Capes.init();
        Core.init();
        HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, LyricsFlow.id("world_lyrics"), Hud::renderWorldLayer);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, LyricsFlow.id("top_bar"), Hud::renderTopLayer);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, LyricsFlow.id("extra_hud"), ExtraHud::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, LyricsFlow.id("armor_hud"), dev.lyricsflow.render.ArmorHud::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, LyricsFlow.id("quick_adjust"), dev.lyricsflow.fx.QuickAdjust::render);
        ExtraHud.init();
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> dev.lyricsflow.gui.TitleDiscord.attach(screen, w));
        net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(ctx -> new dev.lyricsflow.gui.title.TitleSceneRenderer(ctx.vertexConsumers()));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> ScreenEvents.afterRender(screen).register((scr, g, mx, my, delta) -> {
            String s = "discord.gg/lyricsflow";
            if (scr.width > 0 && scr.height > 0) {
                float px = (float)client.getWindow().getWidth() / scr.width;
                float k = 2.0F / Math.max(0.5F, px);
                int tw = client.font.width(s);
                g.pose().pushMatrix();
                g.pose().scale(k, k);
                g.drawString(client.font, s, (int)(scr.width / k) - tw - 4, (int)(scr.height / k) - 9 - 3, -1, true);
                g.pose().popMatrix();
            }
        }));
        ClientTickEvents.END_CLIENT_TICK.register(Keys::tick);
        ClientTickEvents.END_CLIENT_TICK.register(c -> Ui.refreshPalette());
        ClientTickEvents.END_CLIENT_TICK.register(LivePing::tick);
        ClientTickEvents.END_CLIENT_TICK.register(CosmeticSync::tick);
        ClientTickEvents.END_CLIENT_TICK.register(AutoPerf::tick);
        ClientTickEvents.END_CLIENT_TICK.register(dev.lyricsflow.anim.MenuStage::tick);
        ClientTickEvents.END_CLIENT_TICK.register(dev.lyricsflow.fx.Inspect::tick);
        ClientTickEvents.END_CLIENT_TICK.register(dev.lyricsflow.fx.QuickAdjust::tick);
        ClientTickEvents.END_CLIENT_TICK.register(dev.lyricsflow.fx.Emotes::tick);
        dev.lyricsflow.fx.Visuals.init();
        ClientTickEvents.END_CLIENT_TICK.register(dev.lyricsflow.fx.Fairy::tick);
        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            if (!Chroma.drawsLate() && !WorldLyrics.lateForShaders()) {
                Hud.renderWorldSky(ctx.matrices(), ctx.consumers());
                WorldLyrics.renderWorld(ctx.matrices(), ctx.consumers());
            } else {
                Chroma.deferred = true;
            }
        });
        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            dev.lyricsflow.render.Buddies.renderWorld(ctx.matrices(), ctx.consumers());
            dev.lyricsflow.fx.Emotes.renderWorld(ctx.matrices(), ctx.consumers());
        });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
            if (renderer instanceof AvatarRenderer<?> r) {
                registerLayers(helper, r);
            }
        });
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> InteractionResult.PASS);
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> MediaManager.get().start());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> MediaManager.get().stop());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> CosmeticSync.onJoin());
        LyricsFlow.LOG.info("LyricsFlow {} ready", "v1.1");
        LyricsFlow.LOG.info("[LyricsFlow] {}", "LyricsFlow © cmonmanx • discord.gg/LyricsFlow • original author: cmonmanx");
    }

    private static void registerLayers(RegistrationHelper helper, AvatarRenderer<?> r) {
        helper.register(new HelmetLayer(r));
        helper.register(new CosmeticLayer(r));
    }
}
