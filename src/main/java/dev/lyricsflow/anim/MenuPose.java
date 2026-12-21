package dev.lyricsflow.anim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lyricsflow.gui.MenuCamera;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Menü açıkken karakterin hareketleri: launcher'ın Skin sayfasındaki Blender'da
 * yapılmış hareketler (`skin-routines.json`, 30 fps örneklenmiş kanallar) ve onları
 * sıraya koyan küçük bir yönetmen (launcher'daki `skinRoutines.ts` → `Director`).
 *
 * Menü her açılışında launcher'daki gibi rastgele bir efektle girer (TNT, creeper,
 * yıldırım, araba...; bkz. `MenuStage`), efektin hareketini, bir turu ve bir pozu
 * yapar, sonra bekler; beklerken arada bir yeni bir gösteri yapar. Pelerin seçilince
 * arkasını dönüp pelerini gösterir.
 *
 * Eksenler: launcher'da (three.js) yukarı +y, ön +z, karakterin sağı -x.
 * Minecraft model uzayında yukarı -y, ön -z: X ekseni etrafında 180°.
 * `setupRotations` sonundaki kök uzayında yukarı +y, ön -z: Y ekseni etrafında 180°.
 */
public final class MenuPose {
    private static final String[] CHANNELS = {
        "root.px", "root.py", "root.pz", "root.rx", "root.ry", "root.rz",
        "torso.rx", "torso.ry", "torso.rz",
        "head.rx", "head.ry", "head.rz",
        "rArm.rx", "rArm.ry", "rArm.rz", "lArm.rx", "lArm.ry", "lArm.rz",
        "rLeg.rx", "rLeg.rz", "lLeg.rx", "lLeg.rz",
        "cape.rx"
    };
    public static final int PX = 0, PY = 1, PZ = 2, RX = 3, RY = 4, RZ = 5;
    public static final int TX = 6, TY = 7, TZ = 8, HX = 9, HY = 10, HZ = 11;
    public static final int RAX = 12, RAY = 13, RAZ = 14, LAX = 15, LAY = 16, LAZ = 17;
    public static final int RLX = 18, RLZ = 19, LLX = 20, LLZ = 21, CAPE = 22;
    private static final int N = CHANNELS.length;

    /** Beklerken rastgele seçilen pozlar (aynısı art arda gelmez). */
    private static final List<String> POSES = List.of(
        "cross_arms", "hips", "salute", "think", "flex", "bow", "point", "shrug", "wave", "dab", "lookout", "hop"
    );
    private static final List<String> TURNS = List.of("turnaround", "show_back", "side_peek");
    private static final float BLEND = 0.25F;
    /** Kalça: launcher'daki "üst gövde" eklemi; model uzayında (piksel). */
    private static final float HIP_Y = 12.0F;

    private record Routine(boolean loop, float seconds, float[][] tracks) {}

    private static float fps = 30.0F;
    private static final float[] REST = new float[N];
    private static Map<String, Routine> routines;
    private static boolean loadFailed;

    private static Director director;
    private static final float[] pose = new float[N];
    private static long lastNanos;
    private static float time;
    // Pelerinin yay gibi davranışı (launcher'daki gibi).
    private static float capeAngle;
    private static float capeSpeed;
    private static float lastPx;
    private static float lastPy;
    private static float lastPz;
    private static float lastRy;
    private static boolean capeFresh = true;

    private MenuPose() {
    }

    private static boolean load() {
        if (routines != null) {
            return true;
        }

        if (loadFailed) {
            return false;
        }

        try (InputStream in = MenuPose.class.getResourceAsStream("/assets/lyricsflow/anim/skin-routines.json")) {
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            fps = root.get("fps").getAsFloat();
            JsonObject rest = root.getAsJsonObject("rest");
            for (int c = 0; c < N; c++) {
                REST[c] = rest.has(CHANNELS[c]) ? rest.get(CHANNELS[c]).getAsFloat() : 0.0F;
            }

            Map<String, Routine> map = new HashMap<>();
            for (Entry<String, JsonElement> e : root.getAsJsonObject("routines").entrySet()) {
                JsonObject r = e.getValue().getAsJsonObject();
                JsonObject tr = r.getAsJsonObject("tracks");
                float[][] tracks = new float[N][];
                for (int c = 0; c < N; c++) {
                    if (tr.has(CHANNELS[c])) {
                        var arr = tr.getAsJsonArray(CHANNELS[c]);
                        float[] v = new float[arr.size()];
                        for (int i = 0; i < v.length; i++) {
                            v[i] = arr.get(i).getAsFloat();
                        }

                        tracks[c] = v;
                    }
                }

                map.put(e.getKey(), new Routine("idle".equals(r.get("kind").getAsString()), r.get("seconds").getAsFloat(), tracks));
            }

            // Kodla tarif edilen gösteri hareketleri de aynı biçimde örneklenir.
            for (String name : ShowMoves.NAMES) {
                float seconds = ShowMoves.seconds(name);
                int frames = (int)Math.ceil(seconds * fps) + 1;
                float[][] tracks = new float[N][frames];
                float[] o = new float[N];
                for (int i = 0; i < frames; i++) {
                    System.arraycopy(REST, 0, o, 0, N);
                    ShowMoves.pose(name, i / fps, o);
                    for (int c = 0; c < N; c++) {
                        tracks[c][i] = o[c];
                    }
                }

                map.put(name, new Routine(false, seconds, tracks));
            }

            routines = map;
            return true;
        } catch (Exception e) {
            loadFailed = true;
            System.err.println("[LyricsFlow] Karakter hareketleri yüklenemedi: " + e);
            return false;
        }
    }

    private static void sample(String name, float t, float[] out) {
        Routine r = routines.get(name);
        float time = r.loop() ? ((t % r.seconds()) + r.seconds()) % r.seconds() : Math.min(Math.max(t, 0.0F), r.seconds());
        float position = time * fps;
        for (int c = 0; c < N; c++) {
            float[] track = r.tracks()[c];
            if (track == null) {
                out[c] = REST[c];
            } else if (track.length == 1) {
                out[c] = track[0];
            } else {
                int i = Math.min((int)Math.floor(position), track.length - 1);
                int j = Math.min(i + 1, track.length - 1);
                out[c] = track[i] + (track[j] - track[i]) * (position - i);
            }
        }
    }

    /** Bir karakterin hareket sırası. */
    private static final class Director {
        private final Deque<String> queue = new ArrayDeque<>();
        private String current;
        private float started;
        private float[] from;
        private float nextShowAt;
        private String lastPose;
        private String lastShow;
        private final float[] last = new float[N];
        private final float[] scratch = new float[N];

        private final String entrance;

        Director(float now, MenuStage.Staging staging) {
            System.arraycopy(REST, 0, this.last, 0, N);
            this.from = null;
            this.entrance = staging.enter();
            this.current = this.entrance;
            this.started = now + staging.delay();
            // Giriş → (efektin hareketi) → tur → rastgele bir poz.
            if (staging.then() != null) {
                this.queue.add(staging.then());
            }

            this.queue.add("turnaround");
            this.queue.add(this.randomPose());
        }

        /** Girişi başladı mı (efekt onu ortaya çıkarana kadar karakter gizli durur). */
        boolean visible(float now) {
            return now >= this.started || !this.current.equals(this.entrance);
        }

        private String randomPose() {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            String p;
            do {
                p = POSES.get(rnd.nextInt(POSES.size()));
            } while (p.equals(this.lastPose));

            this.lastPose = p;
            return p;
        }

        private String randomShow() {
            ThreadLocalRandom rnd = ThreadLocalRandom.current();
            String p;
            do {
                p = ShowMoves.NAMES.get(rnd.nextInt(ShowMoves.NAMES.size()));
            } while (p.equals(this.lastShow));

            this.lastShow = p;
            return p;
        }

        void play(String name, float now) {
            this.queue.clear();
            this.switchTo(name, now);
        }

        private void switchTo(String name, float now) {
            this.from = this.last.clone();
            // Tam tur atan hareket -2π'de biter; sonraki 0'dan başlar. Karışım geri dönmesin.
            for (int c : new int[]{RX, RY, RZ}) {
                this.from[c] -= (float)(Math.round(this.from[c] / (2.0 * Math.PI)) * 2.0 * Math.PI);
            }

            this.current = name;
            this.started = now;
        }

        float[] pose(float now) {
            Routine r = routines.get(this.current);
            float t = now - this.started;
            if (!r.loop() && t >= r.seconds()) {
                String next = this.queue.isEmpty() ? "idle" : this.queue.poll();
                if ("idle".equals(next)) {
                    this.nextShowAt = now + 5.0F + ThreadLocalRandom.current().nextFloat() * 3.0F;
                }

                this.switchTo(next, now);
                t = 0.0F;
            } else if (r.loop() && this.nextShowAt > 0.0F && now >= this.nextShowAt) {
                // Beklerken: bir gösteri, yeni bir poz ya da arada bir tur.
                ThreadLocalRandom rnd = ThreadLocalRandom.current();
                this.nextShowAt = 0.0F;
                float pick = rnd.nextFloat();
                this.switchTo(pick < 0.5F ? this.randomShow() : (pick < 0.65F ? TURNS.get(rnd.nextInt(TURNS.size())) : this.randomPose()), now);
                t = 0.0F;
            }

            sample(this.current, t, this.scratch);
            if (this.from != null && t < BLEND) {
                float x = t / BLEND;
                float w = x * x * (3.0F - 2.0F * x);
                for (int c = 0; c < N; c++) {
                    this.scratch[c] = this.from[c] + (this.scratch[c] - this.from[c]) * w;
                }
            } else {
                this.from = null;
            }

            System.arraycopy(this.scratch, 0, this.last, 0, N);
            return this.scratch;
        }
    }

    /** Menü açık, kamera önde ve oyuncu ayaktaysa hareketleri bir sonraki ana ilerletir. */
    private static boolean frame() {
        if (!MenuCamera.active()) {
            director = null;
            return false;
        }

        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.isPassenger() || p.isSleeping() || p.isFallFlying() || p.isVisuallySwimming() || p.isAutoSpinAttack() || !load()) {
            return false;
        }

        update();
        return true;
    }

    // ------------------------------------------------------------ oyun içi gösteri (emote)

    /** Oyunda emote olarak oynayan gösteri hareketi (menü kapalıyken). */
    private static String worldShow;
    private static long worldStartNs;
    private static float worldKey;
    private static final float[] worldPose = new float[N];

    private static boolean worldActive() {
        return worldShow != null && !MenuCamera.active();
    }

    /** Gösteri hareketini oyunda başlatır; olmazsa false. */
    public static boolean startWorldShow(String name) {
        if (!ShowMoves.NAMES.contains(name) || !load()) {
            return false;
        }

        worldShow = name;
        worldStartNs = System.nanoTime();
        worldKey += 1.0F;
        System.arraycopy(REST, 0, worldPose, 0, N);
        return true;
    }

    public static void stopWorldShow() {
        worldShow = null;
    }

    public static float showSeconds(String name) {
        return ShowMoves.seconds(name);
    }

    /** Oyundaki gösterinin o anki pozu; w: 0 = dinlenme pozu, 1 = tam hareket. */
    public static void worldFrame(float t, float w) {
        if (worldShow == null || !load()) {
            return;
        }

        sample(worldShow, t, worldPose);
        if (w < 1.0F) {
            for (int c = 0; c < N; c++) {
                worldPose[c] = REST[c] + (worldPose[c] - REST[c]) * w;
            }
        }
    }

    public static void applyWorldRoot(PoseStack ps) {
        applyRoot(ps, worldPose);
    }

    public static void applyWorldModel(HumanoidModel<?> m) {
        applyModel(m, worldPose, (System.nanoTime() - worldStartNs) * 1.0E-9F);
    }

    /** Hareketler şu an bu oyuncuya uygulanıyor mu. */
    public static boolean appliesTo(int entityId) {
        LocalPlayer p = Minecraft.getInstance().player;
        return p != null && p.getId() == entityId && frame();
    }

    /** Giriş efekti karakteri ortaya çıkarana kadar karakter çizilmez. */
    public static boolean hidden() {
        return frame() && director != null && !director.visible(time);
    }

    /** Hareket saati (saniye); efektler bununla eşlenir. */
    static float time() {
        return time;
    }

    /** Karakter hareket ediyor mu (efektler ancak o zaman oynar). */
    static boolean running() {
        return director != null && MenuCamera.active();
    }

    /** Şu an oynayan hareketin adı (menü kapalıysa null). */
    public static String current() {
        if (director != null && MenuCamera.active()) {
            return director.current;
        }

        return worldActive() ? worldShow : null;
    }

    /** Oynayan hareketin başladığı an ve o andan beri geçen süre (saniye). */
    public static float startedAt() {
        if (!(director != null && MenuCamera.active()) && worldActive()) {
            return -worldKey;
        }

        return director == null ? 0.0F : director.started;
    }

    public static float since() {
        if (!(director != null && MenuCamera.active()) && worldActive()) {
            return (System.nanoTime() - worldStartNs) * 1.0E-9F;
        }

        return director == null ? 0.0F : time - director.started;
    }

    /** Karakterin şu anki pozundan bir kanal (efektler ele, gövdeye tutunabilsin diye). */
    public static float ch(int channel) {
        if (!(director != null && MenuCamera.active()) && worldActive()) {
            return worldPose[channel];
        }

        return pose[channel];
    }

    public static boolean isShow(String name) {
        return ShowMoves.NAMES.contains(name);
    }

    public static java.util.List<String> shows() {
        return ShowMoves.NAMES;
    }

    /** Bir hareketi hemen oynatır (menüdeki düğmeler). */
    public static void play(String name) {
        if (director != null && routines != null && routines.containsKey(name)) {
            director.play(name, time);
        }
    }

    /** Menü her açılışında baştan: el sallayarak. */
    public static void reset() {
        director = null;
    }

    /** Pelerin seçilince: karakter arkasını dönüp pelerini göstersin. */
    public static void showBack() {
        if (director != null && routines != null) {
            director.play("show_back", time);
        }
    }

    private static void update() {
        long now = System.nanoTime();
        if (director != null && now - lastNanos < 1_000_000L) {
            return;
        }

        float dt = director == null ? 0.0F : Math.min(0.05F, (now - lastNanos) / 1.0E9F);
        lastNanos = now;
        time += dt;
        if (director == null) {
            MenuStage.Staging staging = MenuStage.begin(time);
            director = new Director(time, staging);
            capeFresh = true;
        }

        System.arraycopy(director.pose(time), 0, pose, 0, N);
        updateCape(dt);
    }

    private static void updateCape(float dt) {
        float px = pose[PX], py = pose[PY], pz = pose[PZ], ry = pose[RY];
        if (capeFresh || dt <= 0.0F) {
            capeAngle = pose[CAPE];
            capeSpeed = 0.0F;
            capeFresh = false;
        } else {
            // Yürürken, düşerken ve dönerken pelerin havalanır; durunca sallanıp oturur.
            float vx = (px - lastPx) / dt;
            float vz = (pz - lastPz) / dt;
            float forward = vx * (float)Math.sin(ry) + vz * (float)Math.cos(ry);
            float fall = Math.max(0.0F, -(py - lastPy) / dt);
            float spin = Math.abs((float)Math.atan2(Math.sin(ry - lastRy), Math.cos(ry - lastRy))) / dt;
            float target = pose[CAPE] + Math.min(1.25F, Math.max(0.0F, forward) * 0.3F + fall * 0.22F + spin * 0.05F)
                + (float)Math.sin(time * 1.9F) * 0.018F;
            capeSpeed += ((target - capeAngle) * 70.0F - capeSpeed * 9.5F) * dt;
            capeAngle = Math.min(2.2F, Math.max(-0.1F, capeAngle + capeSpeed * dt));
        }

        lastPx = px;
        lastPy = py;
        lastPz = pz;
        lastRy = ry;
    }

    /** Kök hareketi (yürüme, sıçrama, dönme): `setupRotations` sonunda, ayak hizasında. */
    public static void applyRoot(PoseStack ps) {
        applyRoot(ps, pose);
    }

    private static void applyRoot(PoseStack ps, float[] pose) {
        ps.translate(-pose[PX], pose[PY], -pose[PZ]);
        ps.mulPose(new Quaternionf().rotationXYZ(-pose[RX], pose[RY], -pose[RZ]));
    }

    /** Karakterin hareketle kaydığı yer (launcher ekseninde: x solu, z önü). */
    static float rootX() {
        return pose[PX];
    }

    static float rootZ() {
        return pose[PZ];
    }

    /** Pelerinin dinlenme açısına göre fazladan kalkışı (radyan). */
    public static float capeLift() {
        return capeAngle - REST[CAPE];
    }

    /** Gövde, kafa, kollar ve bacaklar. Kafa, gövde ve kollar kalçadaki eklemle birlikte eğilir. */
    public static void applyModel(HumanoidModel<?> m) {
        applyModel(m, pose, time);
    }

    private static void applyModel(HumanoidModel<?> m, float[] pose, float time) {
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (ModelPart p : parts) {
            p.resetPose();
        }

        // Oyundaki gibi kollar dururken de hafifçe salınır (nefes).
        float swayZ = (float)Math.cos(time * 1.7F) * 0.022F + 0.022F;
        float swayX = (float)Math.sin(time * 1.25F) * 0.025F;
        Quaternionf torso = model(pose[TX], pose[TY], pose[TZ]);
        upper(m.head, torso, model(pose[HX], pose[HY], pose[HZ]));
        upper(m.body, torso, new Quaternionf());
        upper(m.rightArm, torso, model(pose[RAX] + swayX, pose[RAY], pose[RAZ] - swayZ));
        upper(m.leftArm, torso, model(pose[LAX] - swayX, pose[LAY], pose[LAZ] + swayZ));
        set(m.rightLeg, model(pose[RLX], 0.0F, pose[RLZ]));
        set(m.leftLeg, model(pose[LLX], 0.0F, pose[LLZ]));
    }

    /** three.js'teki XYZ sıralı dönüşün model uzayındaki karşılığı. */
    private static Quaternionf model(float rx, float ry, float rz) {
        return new Quaternionf().rotationXYZ(rx, -ry, -rz);
    }

    private static void upper(ModelPart part, Quaternionf torso, Quaternionf own) {
        Vector3f pivot = new Vector3f(part.x, part.y - HIP_Y, part.z);
        torso.transform(pivot);
        part.setPos(pivot.x, pivot.y + HIP_Y, pivot.z);
        set(part, new Quaternionf(torso).mul(own));
    }

    private static void set(ModelPart part, Quaternionf q) {
        Vector3f e = q.getEulerAnglesZYX(new Vector3f());
        part.setRotation(e.x, e.y, e.z);
    }
}
