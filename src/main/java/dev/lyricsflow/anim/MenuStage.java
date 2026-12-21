package dev.lyricsflow.anim;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Brightness;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.world.phys.Vec3;

/**
 * Menü açılışındaki giriş efektleri: launcher'ın Skin sayfasındaki efektlerin
 * (`wardrobeStage.ts`) oyundaki karşılıkları. Oyunun kendi varlıkları, parçacıkları
 * ve sesleriyle yapılır; varlıklar sadece bu bilgisayarda, istemcide yaşar (dünyaya
 * dokunmaz, sunucuya gitmez, başka oyuncular görmez) ve menü kapanınca silinir.
 *
 * Konumlar karakterin önüne göre verilir (launcher'daki gibi): x karakterin solu,
 * y yukarı, z karakterin önü (kameraya doğru). Zamanlar efekt başladıktan sonraki saniyedir.
 */
public final class MenuStage {
    /** Efektin girişi: hangi hareketle, kaç saniye sonra; `then` girişten sonraki hareket. */
    public record Staging(String enter, float delay, String then) {}

    private static final String[] EFFECTS = {"tnt", "creeper", "lightning", "smoke", "ice", "hearts", "speakers", "coins", "car", "ender"};
    private static final List<String> bag = new ArrayList<>();
    private static String lastEffect;

    private static Effect live;
    private static float startedAt;
    private static Vec3 anchor;
    private static double leftX;
    private static double leftZ;
    private static float bodyYaw;
    private static final List<Entity> spawned = new ArrayList<>();
    private static int nextId = -0x4C460000;

    private MenuStage() {
    }

    private static Staging staging(String effect) {
        return switch (effect) {
            case "tnt" -> new Staging("appear", 1.07F, "hands_head");
            case "creeper" -> new Staging("drop_in", 1.2F, null);
            case "lightning" -> new Staging("appear", 0.3F, null);
            case "smoke" -> new Staging("appear", 0.14F, "arms_out");
            case "ice" -> new Staging("frozen", 0.0F, "arms_out");
            case "coins" -> new Staging("walk_in_left", 0.0F, "hold_coin");
            case "car" -> new Staging("hit", 0.0F, null);
            case "ender" -> new Staging("appear", 0.45F, null);
            default -> new Staging("walk_in_left", 0.0F, null);
        };
    }

    /** Tekrar etmeyen rastgele torba: hepsi bir kez çıkmadan aynısı gelmez. */
    private static String nextEffect() {
        if (bag.isEmpty()) {
            Collections.addAll(bag, EFFECTS);
            Collections.shuffle(bag);
            if (bag.get(0).equals(lastEffect)) {
                Collections.swap(bag, 0, bag.size() - 1);
            }
        }

        lastEffect = bag.remove(0);
        return lastEffect;
    }

    /** Yeni bir menü açılışı: efekti seçer ve karakterin girişini döndürür. Varlıklar ilk oyun adımında doğar. */
    static Staging begin(float now) {
        clear();
        String effect = nextEffect();
        live = create(effect);
        startedAt = now;
        anchor = null;
        return staging(effect);
    }

    /** Menü kapanınca: efektin bütün varlıklarını siler. */
    public static void clear() {
        for (Entity e : spawned) {
            if (!e.isRemoved()) {
                e.discard();
            }
        }

        spawned.clear();
        live = null;
    }

    /** Her oyun adımında (20/sn): efekti ilerletir. */
    public static void tick(Minecraft mc) {
        if (live == null) {
            return;
        }

        LocalPlayer p = mc.player;
        if (!MenuPose.running() || p == null || mc.level == null) {
            clear();
            return;
        }

        if (anchor == null) {
            anchor = p.position();
            bodyYaw = p.yBodyRot;
            double yaw = Math.toRadians(bodyYaw);
            leftX = Math.cos(yaw);
            leftZ = Math.sin(yaw);
        }

        float t = MenuPose.time() - startedAt;
        live.update(t, mc.level);
        live.last = t;
        if (t > 7.0F) {
            clear();
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    private static Vec3 at(double x, double y, double z) {
        // Sol = (cos, 0, sin) yaw; ön = (-sin, 0, cos) yaw.
        return new Vec3(anchor.x + leftX * x - leftZ * z, anchor.y + y, anchor.z + leftZ * x + leftX * z);
    }

    private static Vec3 dir(double x, double y, double z) {
        return new Vec3(leftX * x - leftZ * z, y, leftZ * x + leftX * z);
    }

    private static void particle(ClientLevel level, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz) {
        Vec3 p = at(x, y, z);
        Vec3 v = dir(vx, vy, vz);
        level.addParticle(type, true, true, p.x, p.y, p.z, v.x, v.y, v.z);
    }

    private static void sound(ClientLevel level, SoundEvent s, double x, double y, double z, float volume, float pitch) {
        Vec3 p = at(x, y, z);
        level.playLocalSound(p.x, p.y, p.z, s, SoundSource.PLAYERS, volume, pitch, false);
    }

    private static <T extends Entity> T spawn(ClientLevel level, T e, double x, double y, double z, float yawToFront) {
        Vec3 p = at(x, y, z);
        e.setId(nextId++);
        e.snapTo(p.x, p.y, p.z, facing(yawToFront), 0.0F);
        level.addEntity(e);
        spawned.add(e);
        return e;
    }

    /** Karakterin yönüne göre bir bakış (derece): 0 kameraya bakar, -90 karakterin soluna doğru. */
    private static float facing(float rel) {
        return bodyYaw + rel;
    }

    /** Kenarı `size` olan, merkezi (x, y, z)'de duran bir blok (istemcide bir "block display"). */
    private static Display.BlockDisplay cube(ClientLevel level, BlockState state, double x, double y, double z, float size) {
        Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
        if (d == null) {
            return null;
        }

        d.setBlockState(state);
        float h = -size / 2.0F;
        d.setTransformation(new Transformation(new Vector3f(h, h, h), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
        d.setPosRotInterpolationDuration(2);
        return spawn(level, d, x, y, z, 0.0F);
    }

    /** Bir bloğu karakterin çerçevesinde yeni yere taşır (oyun yumuşakça kaydırır). */
    private static void moveTo(Entity e, double x, double y, double z) {
        if (e != null && !e.isRemoved()) {
            e.moveOrInterpolateTo(at(x, y, z), facing(0.0F), 0.0F);
        }
    }

    private static void remove(List<? extends Entity> list) {
        for (Entity e : list) {
            if (e != null && !e.isRemoved()) {
                e.discard();
            }
        }
    }

    private static void explode(ClientLevel level, double x, double y, double z, Random r) {
        // Oyunun büyük patlaması bu yakınlıkta ekranı kaplar: birkaç tekil patlama yeter.
        for (int i = 0; i < 4; i++) {
            particle(level, ParticleTypes.EXPLOSION, x + (r.nextDouble() - 0.5) * 0.9, y + (r.nextDouble() - 0.5) * 0.9, z + (r.nextDouble() - 0.5) * 0.5, 0.6, 0, 0);
        }
        for (int i = 0; i < 16; i++) {
            particle(level, ParticleTypes.POOF, x + (r.nextDouble() - 0.5) * 1.4, y + (r.nextDouble() - 0.5) * 1.4, z + (r.nextDouble() - 0.5), 0, 0.04, 0);
        }

        sound(level, SoundEvents.GENERIC_EXPLODE.value(), x, y, z, 1.6F, 0.9F + r.nextFloat() * 0.2F);
    }

    private static void poof(ClientLevel level, double x, double y, double z, Random r, int count, double spread) {
        for (int i = 0; i < count; i++) {
            particle(level, ParticleTypes.POOF, x + (r.nextDouble() - 0.5) * spread, y + (r.nextDouble() - 0.5) * spread * 1.6, z + (r.nextDouble() - 0.5) * spread * 0.6,
                (r.nextDouble() - 0.5) * 0.08, r.nextDouble() * 0.06, (r.nextDouble() - 0.5) * 0.04);
        }
    }

    // ------------------------------------------------------------------ efektler

    private abstract static class Effect {
        final Random r = new Random();
        float last = -1.0F;

        abstract void update(float t, ClientLevel level);

        /** `at` anı bu adımda geçildi mi (bir kez). */
        boolean once(float t, float at) {
            return t >= at && this.last < at;
        }
    }

    private static Effect create(String kind) {
        return switch (kind) {
            case "tnt" -> new Tnt();
            case "creeper" -> new CreeperFx();
            case "lightning" -> new Lightning();
            case "smoke" -> new Smoke();
            case "ice" -> new Ice();
            case "hearts" -> new Hearts();
            case "speakers" -> new Speakers();
            case "coins" -> new Coins();
            case "car" -> new Car();
            default -> new Ender();
        };
    }

    /** Yukarıdan düşen, fitili yanan TNT; patlamanın içinden karakter çıkar. */
    private static final class Tnt extends Effect {
        @Override
        void update(float t, ClientLevel level) {
            if (this.once(t, 0.0F)) {
                PrimedTnt tnt = EntityType.TNT.create(level, EntitySpawnReason.TRIGGERED);
                if (tnt != null) {
                    tnt.setFuse(21);
                    spawn(level, tnt, 0.0, 2.2, 0.1, 0.0F);
                    tnt.setDeltaMovement(0.0, -0.25, 0.0);
                }

                sound(level, SoundEvents.TNT_PRIMED, 0.0, 1.0, 0.0, 1.0F, 1.0F);
            }

            if (this.once(t, 1.05F)) {
                explode(level, 0.0, 1.0, 0.0, this.r);
            }
        }
    }

    /** Karakterin sağından yürüyüp ortaya gelen, tıslayıp şişen ve patlayan creeper. */
    private static final class CreeperFx extends Effect {
        private Creeper creeper;

        @Override
        void update(float t, ClientLevel level) {
            if (this.once(t, 0.0F)) {
                this.creeper = EntityType.CREEPER.create(level, EntitySpawnReason.TRIGGERED);
                if (this.creeper != null) {
                    spawn(level, this.creeper, -1.9, 0.0, 0.05, -90.0F);
                }
            }

            if (this.creeper == null || this.creeper.isRemoved()) {
                return;
            }

            if (t < 0.85F) {
                float walk = smooth(t / 0.7F);
                float turn = smooth((t - 0.5F) / 0.25F);
                float yaw = facing(-90.0F * (1.0F - turn));
                this.creeper.moveOrInterpolateTo(at(-1.9 * (1.0 - walk), 0.0, 0.05), yaw, 0.0F);
                this.creeper.yBodyRot = yaw;
                this.creeper.setYHeadRot(yaw);
            }

            // Oyun yürüme hızını konum farkından hesaplar; ani kaydırmada bacaklar neredeyse
            // yataya açılıp creeper devriliyormuş gibi görünür. Adım hızını kendimiz veririz.
            float stride = t < 0.62F ? 0.42F : 0.42F * Math.max(0.0F, 1.0F - (t - 0.62F) / 0.2F);
            this.creeper.walkAnimation.setSpeed(stride);

            if (this.once(t, 0.72F)) {
                this.creeper.setSwellDir(1);
                sound(level, SoundEvents.CREEPER_PRIMED, 0.0, 1.0, 0.0, 1.0F, 0.5F);
            }

            if (this.once(t, 1.25F)) {
                this.creeper.discard();
                explode(level, 0.0, 0.95, 0.0, this.r);
            }
        }
    }

    /** Karakterin arkasına düşen yıldırım (oyunun kendi yıldırımı; ateş yakmaz). */
    private static final class Lightning extends Effect {
        @Override
        void update(float t, ClientLevel level) {
            if (this.once(t, 0.18F)) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.setVisualOnly(true);
                    spawn(level, bolt, 0.0, 0.0, -0.4, 0.0F);
                }
            }

            if (this.once(t, 0.28F)) {
                poof(level, 0.0, 0.9, 0.0, this.r, 20, 0.9);
                for (int i = 0; i < 14; i++) {
                    double a = this.r.nextDouble() * Math.PI * 2.0;
                    double speed = 0.05 + this.r.nextDouble() * 0.1;
                    particle(level, ParticleTypes.FLAME, (this.r.nextDouble() - 0.5) * 0.4, 0.15, 0.3, Math.cos(a) * speed, 0.1 + this.r.nextDouble() * 0.1, Math.sin(a) * speed * 0.4);
                    particle(level, ParticleTypes.ELECTRIC_SPARK, (this.r.nextDouble() - 0.5) * 0.8, 0.2 + this.r.nextDouble() * 1.6, 0.2, 0, 0, 0);
                }
            }
        }
    }

    /** Büyük bir duman bulutu; dağılırken karakter içinde belirir. */
    private static final class Smoke extends Effect {
        @Override
        void update(float t, ClientLevel level) {
            if (this.once(t, 0.08F)) {
                poof(level, 0.0, 1.0, 0.2, this.r, 46, 1.1);
                for (int i = 0; i < 16; i++) {
                    particle(level, ParticleTypes.LARGE_SMOKE, (this.r.nextDouble() - 0.5) * 1.3, 0.25 + this.r.nextDouble() * 1.8, 0.3 + this.r.nextDouble() * 0.4,
                        (this.r.nextDouble() - 0.5) * 0.05, 0.01 + this.r.nextDouble() * 0.03, 0);
                }

                sound(level, SoundEvents.FIRE_EXTINGUISH, 0.0, 1.0, 0.0, 0.8F, 0.7F);
            }
        }
    }

    /** Buz: karakter donmuş girer, çevresinde kar uçuşur, buz kırılıp dağılır. */
    private static final class Ice extends Effect {
        private float next;
        private final List<Entity> blocks = new ArrayList<>();

        @Override
        void update(float t, ClientLevel level) {
            if (this.once(t, 0.0F)) {
                // İki buz bloğu karakteri sarar (oyundaki gibi yarı saydam).
                for (double y : new double[]{0.6, 1.8}) {
                    this.blocks.add(cube(level, Blocks.ICE.defaultBlockState(), 0.0, y, 0.0, 1.2F));
                }
            }

            if (this.once(t, 0.9F)) {
                remove(this.blocks);
            }

            while (t >= this.next && this.next < 0.9F) {
                double a = this.r.nextDouble() * Math.PI * 2.0;
                particle(level, ParticleTypes.SNOWFLAKE, Math.cos(a) * 0.7, this.r.nextDouble() * 2.0, Math.sin(a) * 0.5, -Math.cos(a) * 0.02, 0.01, 0);
                this.next += 0.02F;
            }

            if (this.once(t, 0.9F)) {
                BlockParticleOption ice = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState());
                for (int i = 0; i < 60; i++) {
                    particle(level, ice, (this.r.nextDouble() - 0.5) * 1.1, this.r.nextDouble() * 2.1, (this.r.nextDouble() - 0.5) * 0.8,
                        (this.r.nextDouble() - 0.5) * 0.3, this.r.nextDouble() * 0.25, (this.r.nextDouble() - 0.5) * 0.3);
                }

                sound(level, SoundEvents.GLASS_BREAK, 0.0, 1.0, 0.0, 1.0F, 0.8F);
            }
        }
    }

    /** Evcilleştirme kalpleri: karakter yürüyerek gelirken çevresinde belirip yükselir. */
    private static final class Hearts extends Effect {
        private float next = 0.75F;

        @Override
        void update(float t, ClientLevel level) {
            while (t >= this.next && this.next < 3.1F) {
                particle(level, ParticleTypes.HEART, (this.r.nextDouble() - 0.5) * 1.5, 0.9 + this.r.nextDouble() * 1.5, 0.2 + this.r.nextDouble() * 0.4, 0, 0, 0);
                this.next += 0.11F + this.r.nextFloat() * 0.09F;
            }

            if (this.once(t, 0.75F)) {
                sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.0, 1.0, 0.0, 1.0F, 1.2F);
            }
        }
    }

    /** İki yanda nota blokları çalar; her notada nota parçacığı gökkuşağında bir adım kayar. */
    private static final class Speakers extends Effect {
        private static final int[] MELODY = {12, 16, 19, 24, 19, 16, 14, 17, 21, 24, 21, 17, 12};
        /** Sol kule biraz geride durur ki menünün kamerasında ekrandan taşmasın. */
        private static final double[] SIDES = {-1.2, 1.3};
        private static final double[] DEPTHS = {-1.0, -0.25};
        private static final float END = 3.3F;
        private float next = 0.55F;
        private int played;
        private final List<Entity> blocks = new ArrayList<>();

        @Override
        void update(float t, ClientLevel level) {
            if (this.once(t, 0.0F)) {
                // İki yanda müzik kutusu + nota bloğu; yukarıdan düşüp yere oturur.
                for (double x : SIDES) {
                    this.blocks.add(cube(level, Blocks.JUKEBOX.defaultBlockState(), x, 5.5, -0.25, 1.0F));
                    this.blocks.add(cube(level, Blocks.NOTE_BLOCK.defaultBlockState(), x, 6.5, -0.25, 1.0F));
                }
            }

            if (t < 0.5F && this.blocks.size() == 4) {
                for (int i = 0; i < 2; i++) {
                    float drop = Math.min(1.0F, Math.max(0.0F, (t - i * 0.08F) / 0.3F));
                    double y = (1.0F - drop * drop) * 5.0F;
                    moveTo(this.blocks.get(i * 2), SIDES[i], 0.5 + y, DEPTHS[i]);
                    moveTo(this.blocks.get(i * 2 + 1), SIDES[i], 1.5 + y, DEPTHS[i]);
                }
            }

            if (this.once(t, END)) {
                remove(this.blocks);
                for (int i = 0; i < 2; i++) {
                    poof(level, SIDES[i], 1.0, DEPTHS[i], this.r, 12, 0.8);
                }
            }

            while (t >= this.next && this.next < END - 0.35F) {
                double x = SIDES[this.played % 2];
                double z = DEPTHS[this.played % 2];
                int note = MELODY[this.played % MELODY.length];
                particle(level, ParticleTypes.NOTE, x, 2.25, z, note / 24.0, 0, 0);
                float pitch = (float)Math.pow(2.0, (note - 12) / 12.0);
                sound(level, this.played % 4 == 3 ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HARP.value(), x, 1.5, z, 0.7F, pitch);
                this.played++;
                this.next += 0.19F;
            }
        }
    }



    /** Ender ışınlanması: mor tozlar bir noktaya toplanır, karakter orada belirir, tozlar dağılır. */
    private static final class Ender extends Effect {
        private float next;

        @Override
        void update(float t, ClientLevel level) {
            while (t >= this.next && this.next < 0.45F) {
                for (int i = 0; i < 8; i++) {
                    // Portal parçacığı verilen uzaklıktan başlayıp doğduğu noktaya toplanır.
                    particle(level, ParticleTypes.PORTAL, 0.0, 1.0, 0.0, (this.r.nextDouble() - 0.5) * 3.5, (this.r.nextDouble() - 0.4) * 3.0, (this.r.nextDouble() - 0.5) * 1.2);
                }

                this.next += 0.05F;
            }

            if (this.once(t, 0.45F)) {
                for (int i = 0; i < 60; i++) {
                    double a = this.r.nextDouble() * Math.PI * 2.0;
                    double speed = 0.02 + this.r.nextDouble() * 0.08;
                    particle(level, ParticleTypes.REVERSE_PORTAL, (this.r.nextDouble() - 0.5) * 0.7, 0.1 + this.r.nextDouble() * 1.9, 0.1,
                        Math.cos(a) * speed, (this.r.nextDouble() - 0.3) * 0.06, Math.sin(a) * speed * 0.4);
                }

                sound(level, SoundEvents.ENDERMAN_TELEPORT, 0.0, 1.0, 0.0, 1.0F, 1.0F);
            }
        }
    }

    /** Coin: yüzü bizim 16x16 çizimimiz olan, kalınlığıyla dönen bir eşya (istemcide bir "item display"). */
    private static Display.ItemDisplay coin(ClientLevel level, String kind, double x, double y, double z) {
        Display.ItemDisplay d = EntityType.ITEM_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
        if (d == null) {
            return null;
        }

        ItemStack stack = new ItemStack(Items.GOLD_NUGGET);
        stack.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("lyricsflow", "coin_" + kind));
        d.setItemStack(stack);
        d.setItemTransform(ItemDisplayContext.NONE);
        d.setBrightnessOverride(new Brightness(15, 15));
        d.setPosRotInterpolationDuration(2);
        scale(d, 0.0F);
        return spawn(level, d, x, y, z, 0.0F);
    }

    private static void scale(Display d, float size) {
        d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
    }

    /** Coinler karakterin çevresinde döner; avucunu açınca elinde bir Bitcoin belirir. */
    private static final class Coins extends Effect {
        private static final String[] RING = {"b", "l", "e", "d", "b", "l", "e", "b"};
        private static final float START = 0.7F, END = 4.7F, HELD_IN = 2.0F, HELD_OUT = 4.85F;
        private final List<Display.ItemDisplay> ring = new ArrayList<>();
        private Display.ItemDisplay held;

        private static float pop(float x) {
            float c = Math.min(1.0F, Math.max(0.0F, x));
            return c < 1.0F ? 1.0F - (1.0F - c) * (1.0F - c) * (1.0F - c) * (1.0F - 2.2F * c) : 1.0F;
        }

        @Override
        void update(float t, ClientLevel level) {
            if (this.once(t, 0.0F)) {
                for (String kind : RING) {
                    this.ring.add(coin(level, kind, 0.0, -5.0, 0.0));
                }

                this.held = coin(level, "b", 0.0, -5.0, 0.0);
            }

            double cx = MenuPose.rootX();
            double cz = MenuPose.rootZ();
            for (int i = 0; i < this.ring.size(); i++) {
                Display.ItemDisplay c = this.ring.get(i);
                if (c == null || c.isRemoved()) {
                    continue;
                }

                double angle = i / (double)this.ring.size() * Math.PI * 2.0 + t * 1.5;
                scale(c, 0.42F * pop((t - START - i * 0.07F) / 0.3F) * (1.0F - smooth((t - END - i * 0.03F) / 0.25F)));
                double y = 1.15 + Math.sin(angle * 2.0 + i * 1.3) * 0.45 + (i % 2) * 0.35;
                c.moveOrInterpolateTo(at(cx + Math.cos(angle) * 1.35, y, cz + Math.sin(angle) * 0.95), facing((float)Math.toDegrees(t * 4.5 + i)), 0.0F);
                if (this.once(t, START + i * 0.07F)) {
                    sound(level, SoundEvents.AMETHYST_BLOCK_CHIME, 0.0, 1.2, 0.0, 0.5F, 1.4F + i * 0.06F);
                }
            }

            if (this.held != null && !this.held.isRemoved()) {
                // Sağ avucun üstü (karakterin sağı -x, önü +z).
                scale(this.held, 0.5F * pop((t - HELD_IN) / 0.35F) * (1.0F - smooth((t - HELD_OUT) / 0.15F)));
                double hy = 1.1 + 0.36 + Math.sin(t * 3.0) * 0.03;
                this.held.moveOrInterpolateTo(at(cx - 0.4, hy, cz + 0.4), facing((float)Math.toDegrees(t * 3.2)), 0.0F);
                if (this.once(t, HELD_IN) || this.once(t, HELD_OUT)) {
                    for (int i = 0; i < 14; i++) {
                        particle(level, ParticleTypes.WAX_ON, cx - 0.4 + (this.r.nextDouble() - 0.5) * 0.4, hy + (this.r.nextDouble() - 0.5) * 0.4, cz + 0.4, 0, 0, 0);
                    }

                    sound(level, SoundEvents.EXPERIENCE_ORB_PICKUP, cx - 0.4, hy, cz + 0.4, 0.6F, 1.2F);
                }
            }

            if (this.once(t, 5.2F)) {
                remove(this.ring);
                if (this.held != null) {
                    this.held.discard();
                }
            }
        }
    }

    /**
     * Launcher'daki kutulardan blok araba (lacivert alt, sedef üst, krom ızgara, farlar),
     * 0,6 ölçekte. Soldan hızla gelir, karaktere çarpar, karakter takla atarak uçar.
     * Kutular: { genişlik(x), yükseklik(y), uzunluk(z), merkez x, y, z, renk } — arabanın
     * kendi ekseninde, ön yüzü +z.
     */
    private static final class Car extends Effect {
        private static final float S = 0.6F, HIT = 0.9F, SPEED = 11.5F, FRONT = 3.0F, LENGTH = 6.0F;
        private static final int NAVY = 0, DARK = 1, PEARL = 2, CHROME = 3, GLASS = 4, TIRE = 5, LIGHT = 6, TAIL = 7;
        private static final float[][] BOXES = buildBoxes();
        private final List<Display.BlockDisplay> parts = new ArrayList<>();
        private float nextSmoke = 0.5F;

        private static float[][] buildBoxes() {
            List<float[]> b = new ArrayList<>();
            for (int x : new int[]{-1, 1}) {
                for (float z : new float[]{1.95F, -1.95F}) {
                    b.add(new float[]{0.44F, 0.94F, 0.94F, x * 1.14F, 0.47F, z, TIRE});
                    b.add(new float[]{0.46F, 0.3F, 0.3F, x * 1.14F, 0.47F, z, CHROME});
                }
            }

            b.add(new float[]{2.6F, 0.86F, 6.0F, 0, 0.78F, 0, NAVY});
            b.add(new float[]{2.64F, 0.18F, 5.8F, 0, 0.39F, 0, DARK});
            b.add(new float[]{2.62F, 0.32F, 6.02F, 0, 1.22F, 0, PEARL});
            b.add(new float[]{2.5F, 0.08F, 1.6F, 0, 1.4F, FRONT - 0.8F, PEARL});
            b.add(new float[]{2.3F, 0.78F, 2.9F, 0, 1.77F, -0.65F, GLASS});
            b.add(new float[]{2.42F, 0.12F, 3.06F, 0, 2.22F, -0.65F, PEARL});
            for (int x : new int[]{-1, 1}) {
                for (float z : new float[]{1.45F, 0.2F, -1.45F}) {
                    b.add(new float[]{0.12F, 0.8F, 0.12F, x * 1.12F, 1.77F, -0.65F + z, PEARL});
                }

                b.add(new float[]{0.03F, 0.05F, 5.7F, x * 1.32F, 1.06F, 0, CHROME});
                b.add(new float[]{0.84F, 0.4F, 0.05F, x * 0.8F, 1.1F, FRONT + 0.01F, CHROME});
                b.add(new float[]{0.7F, 0.22F, 0.05F, x * 0.8F, 1.12F, FRONT + 0.04F, LIGHT});
                b.add(new float[]{0.6F, 0.2F, 0.05F, x * 0.9F, 1.12F, -FRONT - 0.02F, TAIL});
            }

            b.add(new float[]{0.9F, 1.06F, 0.16F, 0, 0.96F, FRONT + 0.02F, CHROME});
            b.add(new float[]{0.74F, 0.92F, 0.04F, 0, 0.96F, FRONT + 0.1F, DARK});
            b.add(new float[]{2.6F, 0.3F, 0.12F, 0, 0.56F, FRONT + 0.02F, DARK});
            b.add(new float[]{2.4F, 0.04F, 0.14F, 0, 0.72F, FRONT + 0.03F, CHROME});
            return b.toArray(new float[0][]);
        }

        private static BlockState block(int kind) {
            return switch (kind) {
                case NAVY -> Blocks.BLUE_CONCRETE.defaultBlockState();
                case DARK -> Blocks.BLACK_CONCRETE.defaultBlockState();
                case PEARL -> Blocks.WHITE_CONCRETE.defaultBlockState();
                case CHROME -> Blocks.IRON_BLOCK.defaultBlockState();
                case GLASS -> Blocks.TINTED_GLASS.defaultBlockState();
                case LIGHT -> Blocks.SEA_LANTERN.defaultBlockState();
                case TAIL -> Blocks.REDSTONE_BLOCK.defaultBlockState();
                default -> Blocks.BLACK_CONCRETE.defaultBlockState();
            };
        }

        /** Arabanın ekseninden (ön +z, genişlik x) karakterin eksenine (gidiş +x): y etrafında 90°. */
        private Display.BlockDisplay part(ClientLevel level, float[] b, double carX) {
            Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
            if (d == null) {
                return null;
            }

            d.setBlockState(block((int)b[6]));
            float sx = b[2] * S, sy = b[1] * S, sz = b[0] * S;
            float cx = b[5] * S, cy = b[4] * S, cz = -b[3] * S;
            d.setTransformation(new Transformation(
                new Vector3f(cx - sx / 2.0F, cy - sy / 2.0F, cz - sz / 2.0F), new Quaternionf(), new Vector3f(sx, sy, sz), new Quaternionf()
            ));
            if (b[6] == LIGHT || b[6] == TAIL) {
                d.setBrightnessOverride(new Brightness(15, 15));
            }

            // Hızlı gider: oyunun konum yumuşatması bir adım geride bırakmasın.
            d.setPosRotInterpolationDuration(0);
            return spawn(level, d, carX, 0.0, 0.1, 0.0F);
        }

        /** Ön tamponu çarpma anında karakterin hizasındadır. */
        private static double carX(float t) {
            return -0.4 - FRONT * S + (t - HIT) * SPEED;
        }

        @Override
        void update(float t, ClientLevel level) {
            // Çizim konumu bir-iki oyun adımı geriden izler (adım arası + yumuşatma); araba o kadar önden hesaplanır.
            double x = carX(t + 0.15F);
            if (this.once(t, 0.0F)) {
                for (float[] b : BOXES) {
                    this.parts.add(this.part(level, b, x));
                }

                sound(level, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), -4.0, 1.0, 0.1, 1.0F, 1.0F);
            }

            if (t < 2.2F) {
                for (Display.BlockDisplay d : this.parts) {
                    moveTo(d, x, 0.0, 0.1);
                }
            }

            if (this.once(t, 0.45F)) {
                sound(level, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), -2.0, 1.0, 0.1, 1.0F, 1.19F);
            }

            // Arkasında lastik dumanı.
            while (t >= this.nextSmoke && this.nextSmoke < 1.9F) {
                double tail = carX(this.nextSmoke) - LENGTH * S / 2.0;
                particle(level, ParticleTypes.CLOUD, tail, 0.12, 0.1 + (this.r.nextDouble() - 0.5) * 1.4, -0.08, 0.02 + this.r.nextDouble() * 0.03, 0);
                this.nextSmoke += 0.03F;
            }

            if (this.once(t, HIT)) {
                poof(level, 0.2, 1.0, 0.5, this.r, 14, 0.8);
                sound(level, SoundEvents.IRON_GOLEM_DAMAGE, 0.0, 1.0, 0.0, 1.0F, 1.0F);
                sound(level, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.0, 1.0, 0.0, 1.0F, 0.8F);
            }

            if (this.once(t, 2.2F)) {
                remove(this.parts);
            }
        }
    }

    private static float smooth(float x) {
        float c = Math.min(1.0F, Math.max(0.0F, x));
        return c * c * (3.0F - 2.0F * c);
    }
}
