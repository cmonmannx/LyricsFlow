package dev.lyricsflow.fx;

import com.mojang.authlib.GameProfile;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Peri (Anubis Titans'tan): omzunun yanında uçan, senin deriyi giyen minik sen. Kanatları pelerininin
 * desenindedir. Dururken numaralar yapar, elytra ile uçarken yanında uçar. Yalnızca kendi ekranında.
 */
public final class Fairy {
    public static final int ID = -1337500;
    private static final int IDLE_TICKS = 100;
    private static final int TRICK_TICKS = 80;
    private static final int FLIGHT_TICKS = 60;

    private enum Flight { RIGHT, LEFT, CORKSCREW, AHEAD, WAVE }

    private enum Trick { NONE, ORBIT, SPIN, WAVE, DANCE, LOOP, EIGHT }

    private static Body fairy;
    private static int idle;
    private static Trick trick = Trick.NONE;
    private static int trickTick;
    private static Flight flight = Flight.RIGHT;
    private static int flightTick;

    private Fairy() {
    }

    private static LFConfig c() {
        return ConfigManager.get();
    }

    public static boolean isFairy(int id) {
        return fairy != null && id == ID;
    }

    public static void tick(Minecraft mc) {
        boolean on = c().fairyOn;
        if (!on || mc.player == null || mc.level == null) {
            remove(mc);
            return;
        }

        if (fairy == null || fairy.level() != mc.level || fairy.isRemoved()) {
            Body body = new Body(mc.level);
            body.setId(ID);
            body.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
            Vec3 at = shoulder(mc.player, 0);
            body.snapTo(at.x, at.y, at.z, mc.player.getYRot(), 0.0F);
            fairy = body;
            mc.level.addEntity(body);
            // Oyuncu listesinde görünmesin (sekme listesi, diğer özellikler).
            mc.level.players().remove(body);
        }
    }

    private static void remove(Minecraft mc) {
        Body body = fairy;
        fairy = null;
        idle = 0;
        trick = Trick.NONE;
        ClientLevel level = mc.level;
        if (body != null && level != null && level.getEntity(ID) == body) {
            level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
        }
    }

    /** Çizimden önce: kendi derini giyer, kanatlarını çırpar, isim yazısı çıkmaz. */
    public static void decorate(AvatarRenderState state, float partialTick) {
        if (fairy == null || state.id != ID) {
            return;
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            state.skin = player.getSkin();
        }

        state.nameTag = null;
        if (!fairy.isFallFlying()) {
            float t = fairy.tickCount + partialTick;
            float speed = trick == Trick.NONE ? 0.9F : 1.4F;
            float open = 0.5F + 0.5F * Mth.sin(t * speed);
            state.elytraRotX = 0.3F;
            state.elytraRotY = 0.0F;
            state.elytraRotZ = -(0.45F + 0.85F * open);
        }
    }

    private static Vec3 shoulder(LocalPlayer player, int ticks) {
        double yaw = Math.toRadians(player.getYRot());
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        double bob = 0.14 * Math.sin(ticks * 0.15) + 0.06 * Math.sin(ticks * 0.37);
        double side = 0.75 + 0.18 * Math.sin(ticks * 0.07);
        double back = 0.45 + 0.15 * Math.sin(ticks * 0.11);
        return player.position().add(-fz * side - fx * back, 1.35 + bob, fx * side - fz * back);
    }

    private static Vec3 wingman(LocalPlayer player) {
        if (++flightTick >= FLIGHT_TICKS) {
            Flight[] all = Flight.values();
            Flight pick;
            do {
                pick = all[ThreadLocalRandom.current().nextInt(all.length)];
            } while (pick == flight);

            flight = pick;
            flightTick = 0;
        }

        Vec3 fwd = player.getViewVector(1.0F);
        double yaw = Math.toRadians(player.getYRot());
        Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
        Vec3 up = right.cross(fwd).normalize();
        double t = flightTick;
        Vec3 off = switch (flight) {
            case RIGHT -> right.scale(1.1).add(up.scale(0.25 + 0.2 * Math.sin(t * 0.2))).add(fwd.scale(-0.8));
            case LEFT -> right.scale(-1.1).add(up.scale(0.25 + 0.2 * Math.sin(t * 0.2))).add(fwd.scale(-0.8));
            case CORKSCREW -> {
                double a = t * 0.25;
                yield right.scale(Math.cos(a) * 1.3).add(up.scale(Math.sin(a) * 1.3)).add(fwd.scale(-0.5));
            }
            case AHEAD -> fwd.scale(1.6).add(up.scale(1.1)).add(right.scale(1.2 + 0.3 * Math.sin(t * 0.2)));
            case WAVE -> right.scale(1.1 * Math.sin(t * 0.12)).add(up.scale(0.2 + 0.6 * Math.sin(t * 0.24))).add(fwd.scale(-0.9));
        };
        return player.position().add(off);
    }

    private static void follow(Body body) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || body != fairy) {
            return;
        }

        float size = Mth.clamp(c().fairySize, 0.15F, 0.7F);
        AttributeInstance scale = body.getAttribute(Attributes.SCALE);
        if (scale != null && scale.getBaseValue() != size) {
            scale.setBaseValue(size);
        }

        body.copyLook(player);
        Vec3 moved = player.position().subtract(player.xo, player.yo, player.zo);
        boolean flying = player.isFallFlying();
        body.fly(flying, moved);
        updateIdle(moved, flying);
        float pull = 0.3F;
        Vec3 to;
        float yaw;
        float pitch;
        if (flying) {
            to = wingman(player);
            yaw = player.getYRot();
            pitch = player.getXRot();
            pull = 0.5F;
        } else if (trick != Trick.NONE) {
            to = trickSpot(player, body);
            yaw = trickYaw(player, body, to);
            pitch = 0.0F;
            pull = 0.45F;
        } else {
            to = shoulder(player, body.tickCount);
            yaw = player.getYRot() + 30.0F * (float)Math.sin(body.tickCount * 0.045) * (float)Math.max(0.0, Math.sin(body.tickCount * 0.013));
            pitch = player.getXRot() * 0.5F;
        }

        Vec3 at = body.position().add(moved);
        Vec3 next = at.distanceToSqr(to) > 64.0 ? to : at.add(to.subtract(at).scale(pull));
        body.setPos(next);
        float turned = trick == Trick.SPIN ? yaw : Mth.rotLerp(0.4F, body.getYRot(), yaw);
        body.setYRot(turned);
        body.setXRot(pitch);
        body.setYHeadRot(turned);
        body.setYBodyRot(turned);
        body.setPose(flying ? Pose.FALL_FLYING : (trick == Trick.DANCE && trickTick / 4 % 2 == 0 ? Pose.CROUCHING : Pose.STANDING));
        if (trick == Trick.WAVE && trickTick % 8 == 0) {
            body.swing(InteractionHand.MAIN_HAND);
        }

        // Birinci şahısta parıltılar kameranın önünü kapatmasın: daha seyrek ve yalnızca küçük olanlar.
        boolean firstPerson = mc.options.getCameraType().isFirstPerson();
        int every = firstPerson ? 5 : (!flying && trick == Trick.NONE ? 3 : 2);
        if (c().fairySparkles && body.tickCount % every == 0) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            double spread = 0.25 * size / 0.35;
            body.level().addParticle(
                firstPerson || r.nextInt(4) == 0 ? ParticleTypes.WAX_ON : ParticleTypes.END_ROD,
                next.x + r.nextGaussian() * spread,
                next.y + body.getBbHeight() * 0.6 + r.nextGaussian() * spread,
                next.z + r.nextGaussian() * spread,
                0.0,
                -0.015,
                0.0
            );
        }
    }

    private static void updateIdle(Vec3 moved, boolean flying) {
        boolean still = !flying && moved.lengthSqr() < 1.0E-4 && c().fairyTricks;
        idle = still ? idle + 1 : 0;
        if (idle < IDLE_TICKS) {
            trick = Trick.NONE;
        } else if (trick == Trick.NONE || ++trickTick >= TRICK_TICKS) {
            Trick[] all = Trick.values();
            Trick pick;
            do {
                pick = all[ThreadLocalRandom.current().nextInt(1, all.length)];
            } while (pick == trick);

            trick = pick;
            trickTick = 0;
        }
    }

    private static Vec3 trickSpot(LocalPlayer player, Body body) {
        double t = trickTick;
        double yaw = Math.toRadians(player.getYRot());
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        Vec3 base = player.position();
        return switch (trick) {
            case ORBIT -> {
                double a = t * 0.12;
                yield base.add(Math.cos(a) * 1.2, 1.4 + 0.15 * Math.sin(t * 0.3), Math.sin(a) * 1.2);
            }
            case SPIN -> shoulder(player, 0).add(0.0, 0.35 + 0.1 * Math.sin(t * 0.4), 0.0);
            case WAVE, DANCE -> base.add(fx * 1.1, trick == Trick.WAVE ? 1.45 : 1.2 + 0.05 * Math.sin(t * 0.8), fz * 1.1);
            case LOOP -> {
                double a = t * 0.1;
                yield base.add(fx * 1.3 - fz * Math.cos(a) * 0.7, 1.5 + Math.sin(a) * 0.7, fz * 1.3 + fx * Math.cos(a) * 0.7);
            }
            case EIGHT -> {
                double a = t * 0.09;
                double side = Math.sin(a) * 1.3;
                double depth = Math.sin(a * 2.0) * 0.6;
                yield base.add(-fz * side + fx * (0.6 + depth), 1.4, fx * side + fz * (0.6 + depth));
            }
            default -> shoulder(player, body.tickCount);
        };
    }

    private static float trickYaw(LocalPlayer player, Body body, Vec3 to) {
        return switch (trick) {
            case ORBIT, EIGHT -> {
                Vec3 step = to.subtract(body.position());
                yield step.horizontalDistanceSqr() < 1.0E-5 ? body.getYRot() : (float)(Math.toDegrees(Math.atan2(step.z, step.x)) - 90.0);
            }
            case SPIN -> body.getYRot() + 24.0F;
            case WAVE, DANCE -> facing(to, player.position());
            default -> player.getYRot();
        };
    }

    private static float facing(Vec3 from, Vec3 to) {
        return (float)(Math.toDegrees(Math.atan2(to.z - from.z, to.x - from.x)) - 90.0);
    }

    private static final class Body extends RemotePlayer {
        Body(ClientLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "fairy"));
        }

        void copyLook(LocalPlayer player) {
            this.entityData.set(DATA_PLAYER_MODE_CUSTOMISATION, player.getEntityData().get(DATA_PLAYER_MODE_CUSTOMISATION));
        }

        void fly(boolean flying, Vec3 motion) {
            this.setSharedFlag(7, flying);
            this.fallFlyTicks = flying ? this.fallFlyTicks + 1 : 0;
            this.setDeltaMovement(flying ? motion : Vec3.ZERO);
        }

        @Override
        public void tick() {
            super.tick();
            Fairy.follow(this);
        }

        @Override
        public boolean isPickable() {
            return false;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean canCollideWith(Entity entity) {
            return false;
        }

        @Override
        public boolean canBeCollidedWith(Entity entity) {
            return false;
        }

        @Override
        protected void pushEntities() {
        }

        @Override
        protected void doPush(Entity entity) {
        }

        @Override
        public void push(Entity entity) {
        }

        @Override
        public boolean shouldShowName() {
            return false;
        }
    }
}
