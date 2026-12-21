package dev.lyricsflow.render;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import dev.lyricsflow.LyricsFlow;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.axolotl.AxolotlModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.AxolotlRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.axolotl.Axolotl.Variant;
import net.minecraft.world.entity.player.Player;

public final class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier WHITE = LyricsFlow.id("textures/misc/white.png");
    private static final float PX = 0.0625F;
    static final float HELMET_FIT = 1.17F;
    private static Map<String, List<CosmeticLayer.Group>> all;
    private static final Identifier RING = LyricsFlow.id("textures/gui/shape/ring.png");
    private static final Identifier GLOW = LyricsFlow.id("textures/gui/shape/glow.png");
    private static final Identifier AXOLOTL_BLUE = Identifier.withDefaultNamespace("textures/entity/axolotl/axolotl_blue.png");
    private static AxolotlModel axolotlModel;
    private static final AxolotlRenderState AXO_STATE = new AxolotlRenderState();
    private static final float AXOLOTL_SCALE = 0.5F;

    public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    public void submit(PoseStack pose, SubmitNodeCollector queue, int light, AvatarRenderState state, float yRot, float xRot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !state.isInvisible && !state.isSpectator) {
            Player owner = Cosmetics.playerOf(state.id);
            if (owner != null) {
                int seat = 0;
                for (String cos : Cosmetics.forEntity(state.id)) {
                    if (Buddies.isBuddy(cos)) {
                        Buddies.Spec spec = Buddies.spec(cos, owner == mc.player);
                        if (spec != null && !spec.walk()) {
                            this.buddy(pose, queue, light, owner, state.id, yRot, xRot, spec, seat++);
                        }
                    } else {
                        this.one(pose, queue, light, state, yRot, xRot, owner, cos);
                    }
                }
            }
        }
    }

    private void one(PoseStack pose, SubmitNodeCollector queue, int light, AvatarRenderState state, float yRot, float xRot, Player owner, String cos) {
        if ("axolotl".equals(cos)) {
            this.axolotl(pose, queue, light, owner);
        } else {
            if (all == null) {
                load();
            }

            List<CosmeticLayer.Group> groups = all.get(cos);
            if (groups != null) {
                double t = System.nanoTime() / 1.0E9 % 3600.0;
                PlayerModel model = this.getParentModel();
                boolean helmetOn = dev.lyricsflow.fx.NoArmor.wears(owner, EquipmentSlot.HEAD);

                for (CosmeticLayer.Group g : groups) {
                    ModelPart part = "body".equals(g.part()) ? model.body : model.head;
                    if (part.visible) {
                        pose.pushPose();
                        part.translateAndRotate(pose);
                        float lift = g.lift();
                        if ("head".equals(g.part()) && helmetOn) {
                            lift *= 1.17F;
                        }

                        if (lift != 1.0F) {
                            pose.translate(0.0F, -0.25F, 0.0F);
                            pose.scale(lift, lift, lift);
                            pose.translate(0.0F, 0.25F, 0.0F);
                        }

                        String a = g.anim();
                        if (a.equals("bob")) {
                            pose.translate(0.0F, -((float)Math.sin(t * 2.2)) * 0.6F * 0.0625F, 0.0F);
                        } else if (a.startsWith("sway:")) {
                            String[] q = a.split(":");
                            float deg = Float.parseFloat(q[1]) * (float)Math.sin(t * 2.4);
                            float py = Float.parseFloat(q[3]) * 0.0625F;
                            float pz = Float.parseFloat(q[4]) * 0.0625F;
                            pose.translate(0.0F, py, pz);

                            pose.mulPose(switch (q[2]) {
                                case "x" -> Axis.XP.rotationDegrees(deg);
                                case "y" -> Axis.YP.rotationDegrees(deg);
                                default -> Axis.ZP.rotationDegrees(deg);
                            });
                            pose.translate(0.0F, -py, -pz);
                        } else if (a.startsWith("flap:")) {
                            int side = Integer.parseInt(a.substring(5));
                            float beat = (float)(0.5 + 0.5 * Math.sin(t * 2.6));
                            float deg = -side * (6.0F + 30.0F * beat);
                            pose.translate(0.0F, 0.0F, 0.21875F);
                            pose.mulPose(Axis.YP.rotationDegrees(deg));
                            pose.mulPose(Axis.ZP.rotationDegrees(side * 6.0F * (beat - 0.5F)));
                            pose.translate(0.0F, 0.0F, -0.21875F);
                        } else if (a.startsWith("arm:")) {
                            // arm:taraf:eklem x (px):gecikme — kanadın dış bölümü. İç bölümle (flap) birlikte açılır,
                            // eklemden ayrıca geriye kıvrılır ve biraz geç çırpar; kanat düz bir levha gibi durmaz.
                            String[] q = a.split(":");
                            int side = Integer.parseInt(q[1]);
                            float joint = Float.parseFloat(q[2]) * 0.0625F;
                            float lag = Float.parseFloat(q[3]);
                            float beat = (float)(0.5 + 0.5 * Math.sin(t * 2.6));
                            pose.translate(0.0F, 0.0F, 0.21875F);
                            pose.mulPose(Axis.YP.rotationDegrees(-side * (6.0F + 30.0F * beat)));
                            pose.mulPose(Axis.ZP.rotationDegrees(side * 6.0F * (beat - 0.5F)));
                            pose.translate(0.0F, 0.0F, -0.21875F);
                            float fold = (float)(0.5 + 0.5 * Math.sin(t * 2.6 - lag));
                            pose.translate(side * joint, 0.0F, 0.21875F);
                            pose.mulPose(Axis.YP.rotationDegrees(-side * (14.0F + 26.0F * fold)));
                            pose.mulPose(Axis.ZP.rotationDegrees(side * (8.0F * (fold - 0.5F) - 4.0F)));
                            pose.translate(-side * joint, 0.0F, -0.21875F);
                        } else if (a.startsWith("spin:")) {
                            // spin:derece/sn:x:z (px) — dikey eksen etrafında döner (pervane).
                            String[] q = a.split(":");
                            float px = Float.parseFloat(q[2]) * 0.0625F;
                            float pz = Float.parseFloat(q[3]) * 0.0625F;
                            pose.translate(px, 0.0F, pz);
                            pose.mulPose(Axis.YP.rotationDegrees((float)(t * Float.parseFloat(q[1]) % 360.0)));
                            pose.translate(-px, 0.0F, -pz);
                        } else if (a.startsWith("wing:")) {
                            // wing:taraf:yelpaze açısı:faz:çırpma genliği:omuz y (px)
                            // Her kanat parçası sırttaki aynı noktadan yelpaze gibi açılır, kendi fazıyla çırpar.
                            String[] q = a.split(":");
                            int side = Integer.parseInt(q[1]);
                            float tilt = Float.parseFloat(q[2]);
                            float phase = Float.parseFloat(q[3]);
                            float amp = Float.parseFloat(q[4]);
                            float py = Float.parseFloat(q[5]) * 0.0625F;
                            float beat = (float)(0.5 + 0.5 * Math.sin(t * 2.6 + phase));
                            pose.translate(0.0F, py, 0.21875F);
                            pose.mulPose(Axis.YP.rotationDegrees(-side * (8.0F + amp * beat)));
                            pose.mulPose(Axis.ZP.rotationDegrees(side * (tilt + 3.0F * (beat - 0.5F))));
                            pose.translate(0.0F, -py, -0.21875F);
                        }

                        RenderType type = g.alpha() < 255 && !g.glow() ? RenderTypes.entityTranslucent(WHITE) : RenderTypes.entityCutoutNoCull(WHITE);
                        int lt = g.glow() ? 15728880 : light;
                        queue.submitCustomGeometry(pose, type, (p, vc) -> emit(vc, p, g, lt));
                        pose.popPose();
                    }
                }

                if ("halo".equals(cos)) {
                    this.haloGlow(pose, queue, helmetOn, t);
                }
            }
        }
    }

    private void haloGlow(PoseStack pose, SubmitNodeCollector queue, boolean helmetOn, double t) {
        ModelPart head = this.getParentModel().head;
        if (head.visible) {
            pose.pushPose();
            head.translateAndRotate(pose);
            float lift = helmetOn ? 1.2636F : 1.08F;
            pose.translate(0.0F, -0.25F, 0.0F);
            pose.scale(lift, lift, lift);
            pose.translate(0.0F, 0.25F, 0.0F);
            pose.translate(0.015625F, -0.6875F - (float)Math.sin(t * 2.2) * 0.6F * 0.0625F, 0.015625F);
            float pulse = 0.82F + 0.18F * (float)Math.sin(t * 3.1);
            int ring = (int)(235.0F * pulse) << 24 | 16766282;
            int soft = (int)(120.0F * pulse) << 24 | 16761402;
            queue.submitCustomGeometry(pose, RenderTypes.eyes(RING), (p, vc) -> flat(vc, p, 0.45F, ring));
            queue.submitCustomGeometry(pose, RenderTypes.eyes(GLOW), (p, vc) -> flat(vc, p, 0.6875F, soft));
            pose.popPose();
        }
    }

    private static void flat(VertexConsumer vc, Pose p, float r, int col) {
        float[][] c = new float[][]{{-r, -r, 0.0F, 0.0F}, {r, -r, 1.0F, 0.0F}, {r, r, 1.0F, 1.0F}, {-r, r, 0.0F, 1.0F}};

        for (int k = 0; k < 4; k++) {
            fv(vc, p, c[k][0], c[k][1], c[k][2], c[k][3], col);
        }

        for (int k = 3; k >= 0; k--) {
            fv(vc, p, c[k][0], c[k][1], c[k][2], c[k][3], col);
        }
    }

    private static void fv(VertexConsumer vc, Pose p, float x, float z, float u, float v, int col) {
        vc.addVertex(p, x, 0.0F, z).setColor(col).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(p, 0.0F, -1.0F, 0.0F);
    }

    private void axolotl(PoseStack pose, SubmitNodeCollector queue, int light, Player owner) {
        ModelPart head = this.getParentModel().head;
        if (head.visible) {
            try {
                if (axolotlModel == null) {
                    axolotlModel = new AxolotlModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.AXOLOTL));
                }

                CosmeticLayer.AxolotlRenderStateSetup.apply(AXO_STATE, (float)(System.nanoTime() / 1.0E9 % 3600.0 * 20.0));
                axolotlModel.setupAnim(AXO_STATE);
                pose.pushPose();
                head.translateAndRotate(pose);
                boolean helm = dev.lyricsflow.fx.NoArmor.wears(owner, EquipmentSlot.HEAD);
                pose.translate(0.0F, (helm ? -9.2F : -8.0F) * 0.0625F, 0.0F);
                pose.scale(0.5F, 0.5F, 0.5F);
                pose.translate(0.0F, -1.375F, 0.0F);
                queue.submitModelPart(axolotlModel.root(), pose, RenderTypes.entityCutoutNoCull(AXOLOTL_BLUE), light, OverlayTexture.NO_OVERLAY, null);
                pose.popPose();
            } catch (Throwable e) {
                LyricsFlow.LOG.warn("[LyricsFlow] Axolotl cosmetic failed: {}", e.toString());
            }
        }
    }

    /** Omuzda oturan mini karakter. seat: 0 seçilen omuz, 1 diğer omuz, sonrası biraz arkada. */
    private void buddy(
        PoseStack pose, SubmitNodeCollector queue, int light, Player owner, int id, float headYaw, float headPitch, Buddies.Spec spec, int seat
    ) {
        ModelPart body = this.getParentModel().body;
        Buddies.Skin skin = Buddies.skin(spec.name());
        if (body.visible && skin != null && skin.tex() != null) {
            PlayerModel b = Buddies.seated(id, seat, skin.slim(), System.nanoTime() / 1.0E9 % 3600.0, headPitch);
            if (b != null) {
                boolean chest = dev.lyricsflow.fx.NoArmor.wears(owner, EquipmentSlot.CHEST);
                // model uzayında -x oyuncunun sağ omzu
                int side = (seat % 2 == 0 ? 1 : -1) * spec.side();
                float back = seat >= 2 ? 2.2F : 0.0F;
                pose.pushPose();
                body.translateAndRotate(pose);
                pose.translate(-side * (chest ? 6.9F : 6.2F) * 0.0625F, (chest ? -1.2F : -0.2F) * 0.0625F, back * 0.0625F);
                float k = Buddies.seatScale(spec);
                pose.scale(k, k, k);
                pose.translate(0.0F, -0.75F, 0.0F);
                pose.mulPose(Axis.YP.rotation((float)Math.toRadians(Mth.clamp(headYaw, -80.0F, 80.0F))));
                queue.submitModelPart(b.root(), pose, RenderTypes.entityTranslucent(skin.tex()), light, OverlayTexture.NO_OVERLAY, null);
                pose.popPose();
            }
        }
    }

    private static void emit(VertexConsumer vc, Pose p, CosmeticLayer.Group g, int light) {
        float[] q = g.quads();
        int alpha = g.alpha() << 24;
        boolean both = false;

        for (int i = 0; i < q.length; i += 16) {
            int col = alpha | Float.floatToRawIntBits(q[i]) & 16777215;
            float nx = g.glow() ? 0.0F : q[i + 1];
            float ny = g.glow() ? 1.0F : q[i + 2];
            float nz = g.glow() ? 0.0F : q[i + 3];

            for (int k = 0; k < 4; k++) {
                v(vc, p, q[i + 4 + k * 3], q[i + 5 + k * 3], q[i + 6 + k * 3], col, light, nx, ny, nz);
            }

            if (both) {
                for (int k = 3; k >= 0; k--) {
                    v(vc, p, q[i + 4 + k * 3], q[i + 5 + k * 3], q[i + 6 + k * 3], col, light, -nx, -ny, -nz);
                }
            }
        }
    }

    private static void v(VertexConsumer vc, Pose p, float x, float y, float z, int col, int light, float nx, float ny, float nz) {
        vc.addVertex(p, x, y, z).setColor(col).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }

    private static synchronized void load() {
        if (all == null) {
            Map<String, List<CosmeticLayer.Group>> out = new HashMap<>();

            try (InputStream in = CosmeticLayer.class.getResourceAsStream("/assets/lyricsflow/cosmetics.json")) {
                if (in != null) {
                    for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                        JsonObject o = e.getAsJsonObject();
                        List<CosmeticLayer.Group> gs = new ArrayList<>();

                        for (JsonElement ge : o.getAsJsonArray("groups")) {
                            gs.add(bake(ge.getAsJsonObject()));
                        }

                        out.put(o.get("id").getAsString(), gs);
                    }
                }
            } catch (Exception ex) {
                LyricsFlow.LOG.warn("[LyricsFlow] Could not load cosmetics: {}", ex.toString());
            }

            all = out;
        }
    }

    private static long key(int x, int y, int z) {
        return (long)(x + 4096) << 26 | (long)(y + 4096) << 13 | z + 4096;
    }

    private static CosmeticLayer.Group bake(JsonObject o) {
        float s = o.get("size").getAsFloat() * 0.0625F;
        float oy = o.has("oy") ? o.get("oy").getAsFloat() * 0.0625F : 0.0F;
        JsonArray v = o.getAsJsonArray("v");
        int n = v.size() / 4;
        int[] xs = new int[n];
        int[] ys = new int[n];
        int[] zs = new int[n];
        int[] cs = new int[n];
        Set<Long> filled = new HashSet<>();

        for (int i = 0; i < n; i++) {
            xs[i] = v.get(i * 4).getAsInt();
            ys[i] = v.get(i * 4 + 1).getAsInt();
            zs[i] = v.get(i * 4 + 2).getAsInt();
            cs[i] = v.get(i * 4 + 3).getAsInt();
            filled.add(key(xs[i], ys[i], zs[i]));
        }

        boolean glow = o.get("glow").getAsBoolean();
        List<Float> q = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            int x = xs[i];
            int y = ys[i];
            int z = zs[i];
            int rgb = cs[i];
            float x0 = x * s;
            float x1 = (x + 1) * s;
            float y0 = y * s + oy;
            float y1 = (y + 1) * s + oy;
            float z0 = z * s;
            float z1 = (z + 1) * s;
            if (!filled.contains(key(x, y - 1, z))) {
                face(q, rgb, glow ? 1.0F : 1.0F, 0.0F, -1.0F, 0.0F, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
            }

            if (!filled.contains(key(x, y + 1, z))) {
                face(q, rgb, glow ? 1.0F : 0.55F, 0.0F, 1.0F, 0.0F, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
            }

            if (!filled.contains(key(x, y, z - 1))) {
                face(q, rgb, glow ? 1.0F : 0.9F, 0.0F, 0.0F, -1.0F, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0);
            }

            if (!filled.contains(key(x, y, z + 1))) {
                face(q, rgb, glow ? 1.0F : 0.8F, 0.0F, 0.0F, 1.0F, x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1);
            }

            if (!filled.contains(key(x - 1, y, z))) {
                face(q, rgb, glow ? 1.0F : 0.72F, -1.0F, 0.0F, 0.0F, x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1);
            }

            if (!filled.contains(key(x + 1, y, z))) {
                face(q, rgb, glow ? 1.0F : 0.72F, 1.0F, 0.0F, 0.0F, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0);
            }
        }

        float[] arr = new float[q.size()];

        for (int i = 0; i < arr.length; i++) {
            arr[i] = q.get(i);
        }

        String part = o.get("part").getAsString();
        return new CosmeticLayer.Group(
            // Kafa kozmetikleri skinin şapka katmanının (kafadan 0.5 px dışarıda) dışında kalsın diye 1.135 ölçekle çizilir;
            // 1.08'de kafa yüzeyine oturan parçalar şapka/saç katmanı olan skinlerde kafanın içinde kayboluyordu.
            part, o.get("anim").getAsString(), glow, o.get("alpha").getAsInt(), arr, !"head".equals(part) ? 1.0F : (o.has("oy") ? 1.01F : 1.135F)
        );
    }

    private static void face(List<Float> q, int rgb, float k, float nx, float ny, float nz, float... c) {
        int r = Math.min(255, (int)((rgb >> 16 & 0xFF) * k));
        int g = Math.min(255, (int)((rgb >> 8 & 0xFF) * k));
        int b = Math.min(255, (int)((rgb & 0xFF) * k));
        q.add(Float.intBitsToFloat(r << 16 | g << 8 | b));
        q.add(nx);
        q.add(ny);
        q.add(nz);

        for (float f : c) {
            q.add(f);
        }
    }

    private static final class AxolotlRenderStateSetup {
        static void apply(AxolotlRenderState s, float age) {
            s.variant = Variant.BLUE;
            s.onGroundFactor = 1.0F;
            s.inWaterFactor = 0.0F;
            s.movingFactor = 0.0F;
            s.playingDeadFactor = 0.0F;
            s.ageInTicks = age;
            s.xRot = 0.0F;
            s.yRot = 0.0F;
            s.walkAnimationPos = 0.0F;
            s.walkAnimationSpeed = 0.0F;
        }
    }

    private record Group(String part, String anim, boolean glow, int alpha, float[] quads, float lift) {
    }
}
