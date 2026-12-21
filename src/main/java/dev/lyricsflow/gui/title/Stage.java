package dev.lyricsflow.gui.title;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lyricsflow.app.cosmetic.DeathFx;
import dev.lyricsflow.cape.Capes;
import dev.lyricsflow.util.Col;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Ana menü sahnesi: kamera, zemin ızgarası, blok platform, oyuncu ve ölüm efektleri.
 * Fizik (döndürme, yaylı sallanma) ekran karesi başına {@link #step} ile ilerler;
 * çizim {@link TitleSceneRenderer} içinde, ayrı bir dokuya perspektifle yapılır.
 */
final class Stage {
    static final float FOV = 30.0F;
    static final float CAM_Y = 2.0F;
    static final float CAM_Z = 10.4F;
    static final float PITCH = 9.0F;
    static final float PLATFORM_R = 4.3F;
    /** Platform blok boyu: küçük bloklar, daha yuvarlak ve ekrana sığan platform. */
    static final float CELL = 0.32F;
    private static final int FULL = 15728880;

    // görünüm
    private int w = 1;
    private int h = 1;
    final Matrix4f proj = new Matrix4f();
    final Matrix4f view = new Matrix4f();
    final Matrix4f rot = new Matrix4f();
    private final float[] box = new float[4];
    private float horizon;
    private float sx;

    // fizik
    float yaw = -24.0F;
    private float yawVel;
    private float tiltZ;
    private float tiltZVel;
    private float tiltX;
    private float tiltXVel;
    private boolean held;
    private float t;
    // kafa fareye bakar
    private float lookX;
    private float lookY;
    private float headYaw;
    private float headPitch;
    private static final Identifier SHADOW = Identifier.withDefaultNamespace("textures/misc/shadow.png");

    // yaşam
    boolean dead;
    long respawnAt;
    PlayerSkin skin;

    // modeller
    private PlayerModel wide;
    private PlayerModel slim;
    private PlayerCapeModel capeModel;
    private ModelPart capePart;

    void layout(int width, int height, float screenXFrac, float screenYFrac) {
        this.w = Math.max(1, width);
        this.h = Math.max(1, height);
        float aspect = (float)this.w / this.h;
        this.rot.identity().rotateX((float)Math.toRadians(PITCH));
        this.view.set(this.rot).translate(0.0F, -CAM_Y, -CAM_Z);
        Matrix4f base = new Matrix4f().perspective((float)Math.toRadians(FOV), aspect, 0.05F, 400.0F);
        // karakterin göğsünü istenen ekran noktasına getiren eksen dışı kaydırma
        Vector4f c = base.transform(this.view.transform(new Vector4f(0.0F, 0.95F, 0.0F, 1.0F)));
        float nx = c.x / c.w;
        float ny = c.y / c.w;
        float tx = screenXFrac * 2.0F - 1.0F - nx;
        float ty = 1.0F - screenYFrac * 2.0F - ny;
        this.proj.identity().translate(tx, ty, 0.0F).mul(base);
        Vector4f hz = this.proj.transform(this.rot.transform(new Vector4f(0.0F, 0.0F, -1.0F, 0.0F)));
        this.horizon = (1.0F - hz.y / hz.w) * 0.5F * this.h;
        this.sx = screenXFrac * this.w;

        float x0 = Float.MAX_VALUE;
        float y0 = Float.MAX_VALUE;
        float x1 = -Float.MAX_VALUE;
        float y1 = -Float.MAX_VALUE;
        for (int i = 0; i < 8; i++) {
            float px = (i & 1) == 0 ? -0.5F : 0.5F;
            float py = (i & 2) == 0 ? 0.0F : 2.0F;
            float pz = (i & 4) == 0 ? -0.35F : 0.35F;
            float[] s = this.project(px, py, pz);
            x0 = Math.min(x0, s[0]);
            y0 = Math.min(y0, s[1]);
            x1 = Math.max(x1, s[0]);
            y1 = Math.max(y1, s[1]);
        }

        this.box[0] = x0;
        this.box[1] = y0;
        this.box[2] = x1;
        this.box[3] = y1;
    }

    float[] project(float x, float y, float z) {
        Vector4f v = this.proj.transform(this.view.transform(new Vector4f(x, y, z, 1.0F)));
        return new float[]{(v.x / v.w + 1.0F) * 0.5F * this.w, (1.0F - v.y / v.w) * 0.5F * this.h};
    }

    float horizonY() {
        return this.horizon;
    }

    float screenX() {
        return this.sx;
    }

    float[] screenBox() {
        return this.box;
    }

    // ------------------------------------------------------------------ fizik

    void step(float dt, boolean holding) {
        this.t += dt;
        this.held = holding;
        if (!holding) {
            this.yaw += this.yawVel * dt;
            this.yawVel *= (float)Math.exp(-dt * 1.8F);
        }

        // yay: sallanma açısı sıfıra döner, sönümlü
        this.tiltZVel += (-this.tiltZ * 90.0F - this.tiltZVel * 6.5F) * dt;
        this.tiltZ += this.tiltZVel * dt;
        this.tiltXVel += (-this.tiltX * 90.0F - this.tiltXVel * 6.5F) * dt;
        this.tiltX += this.tiltXVel * dt;
        this.tiltZ = Math.max(-26.0F, Math.min(26.0F, this.tiltZ));
        this.tiltX = Math.max(-18.0F, Math.min(18.0F, this.tiltX));
        this.yaw = this.yaw % 360.0F;

        // kafa: önce kameraya, sonra fareye doğru; gövdeye göre en çok ~55 derece
        float toCam = wrap(-this.yaw);
        float wantYaw = -Math.max(-55.0F, Math.min(55.0F, toCam * 0.6F + this.lookX * 32.0F));
        float wantPitch = -this.lookY * 22.0F;
        if (Math.abs(toCam) > 100.0F) {
            wantYaw = 0.0F;
            wantPitch = 0.0F;
        }
        float k = Math.min(1.0F, dt * 6.0F);
        this.headYaw += (wantYaw - this.headYaw) * k;
        this.headPitch += (wantPitch - this.headPitch) * k;
    }

    private static float wrap(float a) {
        a = a % 360.0F;
        if (a > 180.0F) {
            a -= 360.0F;
        } else if (a < -180.0F) {
            a += 360.0F;
        }
        return a;
    }

    /** Farenin karaktere göre yeri, -1..1. Kafa o yöne döner. */
    void look(float nx, float ny) {
        this.lookX = Math.max(-1.0F, Math.min(1.0F, nx));
        this.lookY = Math.max(-1.0F, Math.min(1.0F, ny));
    }

    /** Ada ve karakter uzayda yavaşça süzülür. */
    private float bob() {
        return (float)Math.sin(this.t * 0.9F) * 0.06F;
    }

    void grab() {
        this.yawVel = 0.0F;
    }

    void drag(float dx, float dy, float sec) {
        float d = dx * 1.15F;
        this.yaw += d;
        this.yawVel = this.yawVel * 0.5F + d / sec * 0.5F;
        // sürüklenirken alt taraf geride kalır: yana ve öne doğru savrulma
        this.tiltZVel += -dx * 18.0F;
        this.tiltXVel += dy * 12.0F;
    }

    void release(float sinceMove) {
        if (sinceMove > 0.08F) {
            this.yawVel = 0.0F;
        }

        this.yawVel = Math.max(-1400.0F, Math.min(1400.0F, this.yawVel));
    }

    void kill(Minecraft mc, int kind) {
        this.dead = true;
        this.yawVel = 0.0F;
        this.tiltZ = this.tiltZVel = this.tiltX = this.tiltXVel = 0.0F;
        Identifier tex = this.skinTexture();
        net.minecraft.world.level.block.Block[] b = blocks();
        DeathFx.spawnMenu(mc, kind, tex, this.yaw, color(b[0]), color(b[2]));
    }

    void respawn() {
        this.dead = false;
        this.respawnAt = System.nanoTime();
        this.tiltZVel = 120.0F;
    }

    /** Yeniden doğarken 0'dan 1'e (biraz taşarak) büyüme. */
    float spawnScale() {
        if (this.respawnAt == 0L) {
            return 1.0F;
        }

        float x = (System.nanoTime() - this.respawnAt) / 1.0E9F / 0.55F;
        if (x >= 1.0F) {
            return 1.0F;
        }

        float c1 = 1.70158F;
        float c3 = c1 + 1.0F;
        float u = x - 1.0F;
        return Math.max(0.0F, 1.0F + c3 * u * u * u + c1 * u * u);
    }

    float visible() {
        return this.dead ? 0.0F : Math.min(1.0F, this.spawnScale());
    }

    /** Temaya göre asteroid blokları: üst, alt, parlak benekler. */
    private static net.minecraft.world.level.block.Block[] blocks() {
        return switch (TitleBackdrop.theme().key()) {
            case "galaxy" -> new net.minecraft.world.level.block.Block[]{Blocks.STONE, Blocks.DEEPSLATE, Blocks.DIAMOND_ORE};
            case "ember" -> new net.minecraft.world.level.block.Block[]{Blocks.BLACKSTONE, Blocks.POLISHED_BLACKSTONE, Blocks.MAGMA_BLOCK};
            case "emerald" -> new net.minecraft.world.level.block.Block[]{Blocks.STONE, Blocks.DEEPSLATE, Blocks.EMERALD_ORE};
            default -> new net.minecraft.world.level.block.Block[]{Blocks.STONE, Blocks.DEEPSLATE, Blocks.AMETHYST_BLOCK};
        };
    }

    private static int color(net.minecraft.world.level.block.Block b) {
        try {
            return b.defaultBlockState().getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
        } catch (Throwable e) {
            return 0x3A2A55;
        }
    }

    private Identifier skinTexture() {
        if (this.skin != null) {
            return this.skin.body().texturePath();
        }

        return DefaultPlayerSkin.getDefaultTexture();
    }

    // ------------------------------------------------------------------ çizim

    void draw(Minecraft mc, MultiBufferSource.BufferSource buffers) {
        PoseStack ps = new PoseStack();
        ps.last().pose().set(this.view);
        ps.last().normal().set(new org.joml.Matrix3f(this.rot));

        this.drawRocks(mc, ps, buffers);
        ps.pushPose();
        ps.translate(0.0F, this.bob(), 0.0F);
        this.drawPlatform(mc, ps, buffers);
        buffers.endBatch();
        if (!this.dead) {
            this.drawShadow(ps, buffers);
            buffers.endBatch();
            this.drawPlayer(mc, ps, buffers);
            buffers.endBatch();
        }
        ps.popPose();

        DeathFx.renderMenu(mc, buffers, new Matrix4f(this.rot), new Vec3(0.0, CAM_Y, CAM_Z));
        buffers.endBatch();
    }

    /** Karakterin durduğu blok asteroid: üstü düz, aşağı doğru daralan düzensiz kaya. */
    private void drawPlatform(Minecraft mc, PoseStack ps, MultiBufferSource buffers) {
        net.minecraft.world.level.block.Block[] b = blocks();
        int r = (int)Math.ceil(PLATFORM_R);
        BackdropTheme th = TitleBackdrop.theme();
        for (int layer = 0; layer < 8; layer++) {
            // aşağı indikçe karanlık ve bulutsu rengine boyanır: ada uzayın içinde erir
            float f = layer / 7.0F;
            int tint = Col.lerp(Col.lerp(0xFFFFFFFF, 0xFF000000 | th.neb1(), 0.12F), Col.lerp(0xFF000000 | th.space(), 0xFF000000 | th.neb1(), 0.55F), (float)Math.pow(f, 0.7F) * 0.92F);
            MultiBufferSource tb = tinted(buffers, tint);
            float rl = PLATFORM_R - layer * 0.62F - layer * layer * 0.03F;
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    float d = (float)Math.sqrt(x * x + z * z);
                    float jitter = layer == 0 ? 0.0F : (cellHash(x, layer, z) - 0.5F) * 1.1F;
                    if (d > rl + jitter && !(x == 0 && z == 0 && layer < 7)) {
                        continue;
                    }

                    boolean spot = cellHash(z * 7 + 3, layer * 5 + 1, x * 3) < 0.15F;
                    net.minecraft.world.level.block.Block blk = spot ? b[2] : (layer == 0 ? b[0] : b[1]);
                    ps.pushPose();
                    ps.translate((x - 0.5F) * CELL, -(layer + 1) * CELL, (z - 0.5F) * CELL);
                    ps.scale(CELL, CELL, CELL);
                    mc.getBlockRenderer().renderSingleBlock(blk.defaultBlockState(), ps, tb, FULL, OverlayTexture.NO_OVERLAY);
                    ps.popPose();
                }
            }
        }
    }

    /** Ayakların altında yumuşak gölge. */
    private void drawShadow(PoseStack ps, MultiBufferSource buffers) {
        float sc = this.spawnScale();
        float r = 0.8F * Math.min(1.0F, sc);
        int a = (int)(70 * Math.min(1.0F, sc));
        VertexConsumer vc = buffers.getBuffer(RenderTypes.entityShadow(SHADOW));
        PoseStack.Pose p = ps.last();
        float y = 0.003F;
        shadowVertex(vc, p, -r, y, -r, 0.0F, 0.0F, a);
        shadowVertex(vc, p, -r, y, r, 0.0F, 1.0F, a);
        shadowVertex(vc, p, r, y, r, 1.0F, 1.0F, a);
        shadowVertex(vc, p, r, y, -r, 1.0F, 0.0F, a);
    }

    private static void shadowVertex(VertexConsumer vc, PoseStack.Pose p, float x, float y, float z, float u, float v, int a) {
        vc.addVertex(p, x, y, z).setColor(255, 255, 255, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(p, 0.0F, 1.0F, 0.0F);
    }

    /** Çizilen her köşenin rengini verilen renkle çarpar. */
    static MultiBufferSource tinted(MultiBufferSource src, int argb) {
        float mr = (argb >> 16 & 255) / 255.0F;
        float mg = (argb >> 8 & 255) / 255.0F;
        float mb = (argb & 255) / 255.0F;
        return rt -> new Tint(src.getBuffer(rt), mr, mg, mb);
    }

    private record Tint(VertexConsumer d, float mr, float mg, float mb) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.d.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            this.d.setColor((int)(r * this.mr), (int)(g * this.mg), (int)(b * this.mb), a);
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            return this.setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            this.d.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            this.d.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            this.d.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            this.d.setNormal(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float w) {
            this.d.setLineWidth(w);
            return this;
        }
    }

    /** Arkada yavaşça dönerek süzülen küçük kaya parçaları. */
    private void drawRocks(Minecraft mc, PoseStack ps, MultiBufferSource buffers) {
        net.minecraft.world.level.block.Block[] b = blocks();
        float[][] rocks = {{2.9F, -1.1F, -2.2F, 0.22F}, {-2.6F, -1.8F, -4.0F, 0.3F}};
        int[][][] shapes = {
            {{0, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, 0, 1}, {1, 0, 1}},
            {{0, 0, 0}, {1, 0, 0}, {0, 0, 1}},
            {{0, 0, 0}, {0, 1, 0}, {1, 0, 0}, {1, 1, 1}}
        };
        BackdropTheme th = TitleBackdrop.theme();
        MultiBufferSource tb = tinted(buffers, Col.lerp(0xFFFFFFFF, 0xFF000000 | th.neb1(), 0.35F));
        for (int i = 0; i < rocks.length; i++) {
            float[] rk = rocks[i];
            float s = rk[3];
            ps.pushPose();
            ps.translate(rk[0], rk[1] + (float)Math.sin(this.t * 0.8F + i * 1.7F) * 0.12F, rk[2]);
            ps.mulPose(Axis.YP.rotationDegrees(this.t * (10.0F + i * 4.0F) + i * 70.0F));
            ps.mulPose(Axis.XP.rotationDegrees(this.t * (6.0F + i * 3.0F) + i * 40.0F));
            for (int[] c : shapes[i]) {
                net.minecraft.world.level.block.Block blk = cellHash(i * 13 + c[0], c[1], c[2]) < 0.3F ? b[2] : b[1];
                ps.pushPose();
                ps.translate((c[0] - 0.5F) * s, (c[1] - 0.5F) * s, (c[2] - 0.5F) * s);
                ps.scale(s, s, s);
                mc.getBlockRenderer().renderSingleBlock(blk.defaultBlockState(), ps, tb, FULL, OverlayTexture.NO_OVERLAY);
                ps.popPose();
            }

            ps.popPose();
        }
    }

    private static float cellHash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h = (h ^ h >>> 13) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535.0F;
    }

    private void drawPlayer(Minecraft mc, PoseStack ps, MultiBufferSource buffers) {
        if (this.wide == null) {
            this.wide = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            this.slim = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
            try {
                ModelPart root = mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_CAPE);
                this.capeModel = new PlayerCapeModel(root);
                this.capePart = root.getChild("body").getChild("cape");
            } catch (Throwable e) {
                this.capeModel = null;
            }
        }

        PlayerSkin s = this.skin;
        boolean isSlim = s != null && s.model() == PlayerModelType.SLIM;
        PlayerModel model = isSlim ? this.slim : this.wide;
        Identifier tex = this.skinTexture();
        float sc = this.spawnScale();
        if (sc <= 0.001F) {
            return;
        }

        ps.pushPose();
        // sallanma ayakların altından
        ps.mulPose(Axis.ZP.rotationDegrees(this.tiltZ));
        ps.mulPose(Axis.XP.rotationDegrees(this.tiltX));
        ps.scale(sc, sc, sc);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - this.yaw));
        ps.scale(-1.0F, -1.0F, 1.0F);
        ps.translate(0.0F, -1.501F, 0.0F);

        model.resetPose();
        // kollar yerçekimiyle sarkar: gövde eğilince kollar dik kalmaya çalışır, dönerken açılır
        float spin = Math.min(1.0F, Math.abs(this.yawVel) / 900.0F);
        float lean = (float)Math.toRadians(this.tiltZ) * 0.85F;
        model.rightArm.zRot = 0.06F + spin * 0.9F + lean;
        model.leftArm.zRot = -0.06F - spin * 0.9F + lean;
        model.rightArm.xRot = (float)Math.toRadians(this.tiltX) * 0.7F;
        model.leftArm.xRot = (float)Math.toRadians(this.tiltX) * 0.7F;
        // nefes: kollar hafifçe sallanır
        float br = this.t * 1.6F;
        model.rightArm.zRot += (float)Math.cos(br) * 0.045F + 0.03F;
        model.leftArm.zRot -= (float)Math.cos(br) * 0.045F + 0.03F;
        model.rightArm.xRot += (float)Math.sin(br * 0.75F) * 0.04F;
        model.leftArm.xRot -= (float)Math.sin(br * 0.75F) * 0.04F;
        model.head.yRot = (float)Math.toRadians(this.headYaw);
        model.head.xRot = (float)Math.toRadians(this.headPitch);
        // sahnenin ışığı: tema rengine çok hafif boyanır
        BackdropTheme th = TitleBackdrop.theme();
        int light = Col.lerp(0xFFFFFFFF, 0xFF000000 | th.neb1(), 0.1F);
        model.renderToBuffer(ps, buffers.getBuffer(model.renderType(tex)), FULL, OverlayTexture.NO_OVERLAY, light);

        Identifier cape = this.capeTexture();
        if (cape != null && this.capeModel != null && this.capePart != null) {
            this.capeModel.resetPose();
            float flare = 6.0F + Math.min(70.0F, Math.abs(this.yawVel) * 0.07F) + Math.abs(this.tiltZ) * 0.6F + Math.max(0.0F, this.tiltX) * 0.9F;
            // vanilla ile aynı: pelerin gövdenin arkasında, açı artınca geriye doğru savrulur
            this.capePart.rotateBy(new org.joml.Quaternionf().rotateY((float)-Math.PI).rotateX((float)Math.toRadians(flare)).rotateY((float)Math.PI));
            VertexConsumer vc = buffers.getBuffer(RenderTypes.entitySolid(cape));
            this.capeModel.renderToBuffer(ps, vc, FULL, OverlayTexture.NO_OVERLAY, light);
        }

        ps.popPose();
    }

    private Identifier capeTexture() {
        try {
            Capes.Cape c = Capes.selected();
            if (c != null && Capes.ready(c)) {
                return Capes.texture(c);
            }
        } catch (Throwable ignored) {
        }

        if (this.skin != null && this.skin.cape() != null) {
            return this.skin.cape().texturePath();
        }

        return null;
    }
}
