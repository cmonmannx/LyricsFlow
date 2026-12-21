package dev.lyricsflow.cape;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * Pelerinler (launcher'daki "Launcher Capes" modunun LyricsFlow'a taşınmış hali).
 * Seçilen pelerin sadece bu bilgisayardaki oyuncunun kendisine giydirilir;
 * başka oyuncular görmez, hesaba pelerin kazandırmaz.
 *
 * Kaynaklar:
 * - launcher'ın oyun klasörüne yazdığı kütüphane: `launcher-capes/capes.txt`
 *   (her satır "kimlik&lt;TAB&gt;ad") ve `launcher-capes/&lt;kimlik&gt;.png`;
 * - Minecraft'ın resmi pelerin kataloğu: ilk istekte `textures.minecraft.net`'ten
 *   indirilir, `config/lyricsflow/capes/` altında saklanır.
 * Seçim launcher'la aynı dosyadadır (`launcher-capes/selected.txt`), böylece
 * launcher oyun kapanınca seçimi Skin sayfasına geri yazabilir.
 */
public final class Capes {
    public record Cape(String id, String name, Path file) {}

    private record Tex(Identifier id, int w, int h) {}

    /** Minecraft'ın resmi pelerinleri: (kimlik, ad, doku sunucusundaki dosya). Launcher'daki listeyle aynı. */
    private static final String[][] CATALOG = {
        {"migrator", "Migrator", "2340c0e03dd24a11b15a8b33c2a7e9e32abb2051b2481d0ba7defd635ca7a933"},
        {"vanilla", "Vanilla", "f9a76537647989f9a0b6d001e320dac591c359e9e61a31f4ce11c88f207f0ad4"},
        {"cherry-blossom", "Cherry Blossom", "afd553b39358a24edfe3b8a9a939fa5fa4faa4d9a9c3d6af8eafb377fa05c2bb"},
        {"15th-anniversary", "15th Anniversary", "cd9d82ab17fd92022dbd4a86cde4c382a7540e117fae7b9a2853658505a80625"},
        {"purple-heart", "Purple Heart", "cb40a92e32b57fd732a00fc325e7afb00a7ca74936ad50d8e860152e482cfbde"},
        {"followers", "Follower's", "569b7f2a1d00d26f30efe3f9ab9ac817b1e6d35f4f3cfb0324ef2d328223d350"},
        {"pan", "Pan", "28de4a81688ad18b49e735a273e086c18f1e3966956123ccb574034c06f5d336"},
        {"minecon-2011", "MINECON 2011", "953cac8b779fe41383e675ee2b86071a71658f2180f56fbce8aa315ea70e2ed6"},
        {"minecon-2012", "MINECON 2012", "a2e8d97ec79100e90a75d369d1b3ba81273c4f82bc1b737e934eed4a854be1b6"},
        {"minecon-2013", "MINECON 2013", "153b1a0dfcbae953cdeb6f2c2bf6bf79943239b1372780da44bcbb29273131da"},
        {"minecon-2015", "MINECON 2015", "b0cc08840700447322d953a02b965f1d65a13a603bf64b17c803c21446fe1635"},
        {"minecon-2016", "MINECON 2016", "e7dfea16dc83c97df01a12fabbd1216359c0cd0ea42f9999b6e97c584963e980"},
        {"mojang-studios", "Mojang Studios", "9e507afc56359978a3eb3e32367042b853cddd0995d17d0da995662913fb00f7"},
        {"mojang", "Mojang", "5786fe99be377dfb6858859f926c4dbc995751e91cee373468c5fbf4865e7151"},
        {"mojang-classic", "Mojang (Classic)", "8f120319222a9f4a104e2f5cb97b2cda93199a2ee9e1585cb8d09d6f687cb761"},
        {"cobalt", "Cobalt", "ca35c56efe71ed290385f4ab5346a1826b546a54d519e6a3ff01efa01acce81"},
        {"scrolls", "Scrolls", "3efadf6510961830f9fcc077f19b4daf286d502b5f5aafbd807c7bbffcaca245"},
        {"realms-mapmaker", "Realms Mapmaker", "17912790ff164b93196f08ba71d0e62129304776d0f347334f8a6eae509f8a56"},
        {"menace", "Menace", "dbc21e222528e30dc88445314f7be6ff12d3aeebc3c192054fba7e3b3f8c77b1"},
        {"home", "Home", "1de21419009db483900da6298a1e6cbf9f1bc1523a0dcdc16263fab150693edd"},
        {"yearn", "Yearn", "308b32a9e303155a0b4262f9e5483ad4a22e3412e84fe8385a0bdd73dc41fa89"},
        {"common", "Common", "5ec930cdd2629c8771655c60eebeb867b4b6559b0e6d3bc71c40c96347fa03f0"},
        {"copper", "Copper", "99aba02ef05ec6aa4d42db8ee43796d6cd50e4b2954ab29f0caeb85f96bf52a1"},
        {"minecraft-experience", "Minecraft Experience", "7658c5025c77cfac7574aab3af94a46a8886e3b7722a895255fbf22ab8652434"},
        {"mojira-moderator", "Mojira Moderator", "ae677f7d98ac70a533713518416df4452fe5700365c09cf45d0d156ea9396551"},
        {"translator", "Translator", "1bf91499701404e21bd46b0191d63239a4ef76ebde88d27e4d430ac211df681e"},
        {"turtle", "Turtle", "5048ea61566353397247d2b7d946034de926b997d5e66c86483dfb1e031aee95"},
        {"prismarine", "Prismarine", "d8f8d13a1adf9636a16c31d47f3ecc9bb8d8533108aa5ad2a01b13b1a0c55eac"},
        {"birthday", "Birthday", "2056f2eebd759cce93460907186ef44e9192954ae12b227d817eb4b55627a7fc"},
        {"db", "dB", "bcfbe84c6542a4a5c213c1cacf8979b5e913dcb4ad783a8b80e3c4a7d5c8bdac"},
        {"millionth-customer", "Millionth Customer", "70efffaf86fe5bc089608d3cb297d3e276b9eb7a8f9f2fe6659c23a2d8b18edf"},
        {"snowman", "Snowman", "23ec737f18bfe4b547c95935fc297dd767bb84ee55bfd855144d279ac9bfd9fe"},
        {"spade", "Spade", "2e002d5e1758e79ba51d08d92a0f3a95119f2f435ae7704916507b6c565a7da8"},
    };
    private static final String CATALOG_PREFIX = "catalog-";
    private static final int MAX_BYTES = 256 * 1024;

    private static Path launcherDir;
    private static Path cacheDir;
    private static volatile List<Cape> capes = List.of();
    private static volatile String selected;
    private static final Map<String, Tex> textures = new HashMap<>();
    private static final Set<String> broken = ConcurrentHashMap.newKeySet();
    private static volatile boolean downloading;

    private Capes() {
    }

    public static void init() {
        Path game = FabricLoader.getInstance().getGameDir();
        launcherDir = game.resolve("launcher-capes");
        cacheDir = game.resolve("config").resolve("lyricsflow").resolve("capes");
        reload();
        // Seçili bir katalog pelerini henüz inmediyse hemen indir.
        Cape sel = selected();
        if (sel != null && !Files.isRegularFile(sel.file())) {
            ensureCatalog();
        }
    }

    /** Listeyi ve seçimi dosyalardan yeniden okur (launcher oyun açıkken de yazmış olabilir). */
    public static synchronized void reload() {
        if (launcherDir == null) {
            return;
        }

        List<Cape> list = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        try {
            for (String line : Files.readAllLines(launcherDir.resolve("capes.txt"), StandardCharsets.UTF_8)) {
                String[] parts = line.split("\t", 2);
                String id = parts[0].trim();
                // Kimlik dosya adına girer: sadece güvenli karakterler.
                if (!id.isEmpty() && id.matches("[a-z0-9_-]+") && seen.add(id)) {
                    Path file = launcherDir.resolve(id + ".png");
                    if (Files.isRegularFile(file)) {
                        list.add(new Cape(id, parts.length > 1 ? parts[1].trim() : id, file));
                    }
                }
            }
        } catch (IOException ignored) {
            // Launcher yoksa kütüphane boş; katalog yine de var.
        }

        for (String[] c : CATALOG) {
            String id = CATALOG_PREFIX + c[0];
            if (seen.add(id)) {
                Path fromLauncher = launcherDir.resolve(id + ".png");
                list.add(new Cape(id, c[1], Files.isRegularFile(fromLauncher) ? fromLauncher : cacheDir.resolve(c[0] + ".png")));
            }
        }

        capes = List.copyOf(list);
        try {
            String value = Files.readString(launcherDir.resolve("selected.txt"), StandardCharsets.UTF_8).trim();
            selected = list.stream().anyMatch(c -> c.id().equals(value)) ? value : null;
        } catch (IOException e) {
            selected = null;
        }
    }

    public static List<Cape> all() {
        return capes;
    }

    /** Seçili pelerin; yoksa `null` (pelerinsiz). */
    public static Cape selected() {
        String id = selected;
        if (id == null) {
            return null;
        }

        for (Cape cape : capes) {
            if (cape.id().equals(id)) {
                return cape;
            }
        }

        return null;
    }

    public static void select(String id) {
        selected = id;
        try {
            Files.createDirectories(launcherDir);
            Files.writeString(launcherDir.resolve("selected.txt"), id == null ? "" : id, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
            // Yazılamazsa seçim sadece bu oturumda geçerli olur.
        }

        syncLauncherMod();
    }

    /**
     * Launcher kendi pelerin modunu da kurduysa onun da seçimi yeniden okuması
     * gerekir; yoksa bellekteki eski seçimi bizimkinin üstüne yazabilir.
     */
    private static void syncLauncherMod() {
        if (!FabricLoader.getInstance().isModLoaded("launcher_capes")) {
            return;
        }

        try {
            Object store = Class.forName("dev.launcher.capes.LauncherCapes").getField("store").get(null);
            if (store != null) {
                store.getClass().getMethod("reload").invoke(store);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
        }
    }

    public static boolean ready(Cape cape) {
        return Files.isRegularFile(cape.file()) && !broken.contains(cape.id());
    }

    public static boolean downloading() {
        return downloading;
    }

    /** Eksik katalog pelerinlerini arka planda indirir (bir kez; bitince yeniden çağrılabilir). */
    public static synchronized void ensureCatalog() {
        if (downloading || cacheDir == null) {
            return;
        }

        List<String[]> missing = new ArrayList<>();
        for (String[] c : CATALOG) {
            if (!Files.isRegularFile(cacheDir.resolve(c[0] + ".png")) && !Files.isRegularFile(launcherDir.resolve(CATALOG_PREFIX + c[0] + ".png"))) {
                missing.add(c);
            }
        }

        if (missing.isEmpty()) {
            return;
        }

        downloading = true;
        Thread t = new Thread(() -> {
            try {
                Files.createDirectories(cacheDir);
                HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
                for (String[] c : missing) {
                    try {
                        HttpRequest req = HttpRequest.newBuilder(URI.create("https://textures.minecraft.net/texture/" + c[2]))
                            .timeout(Duration.ofSeconds(15))
                            .GET()
                            .build();
                        HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
                        byte[] body = res.body();
                        if (res.statusCode() != 200 || body.length > MAX_BYTES || body.length < 8 || body[0] != (byte)0x89 || body[1] != 'P') {
                            continue;
                        }

                        Path tmp = cacheDir.resolve(c[0] + ".png.part");
                        Files.write(tmp, body);
                        Files.move(tmp, cacheDir.resolve(c[0] + ".png"), StandardCopyOption.REPLACE_EXISTING);
                    } catch (IOException e) {
                        // Çevrimdışıysa bu pelerin listede "yükleniyor" olarak kalır.
                    }
                }
            } catch (IOException | InterruptedException ignored) {
            } finally {
                downloading = false;
            }
        }, "LyricsFlow cape download");
        t.setDaemon(true);
        t.start();
    }

    /** Pelerinin dokusu; ilk istekte dosyadan yüklenir (sadece çizim iş parçacığında). Yoksa `null`. */
    public static Identifier texture(Cape cape) {
        Tex tex = tex(cape);
        return tex == null ? null : tex.id();
    }

    private static Tex tex(Cape cape) {
        Tex tex = textures.get(cape.id());
        if (tex != null) {
            return tex;
        }

        if (!RenderSystem.isOnRenderThread() || !ready(cape)) {
            return null;
        }

        Identifier id = Identifier.fromNamespaceAndPath("lyricsflow", "capes/" + cape.id());
        try (InputStream in = Files.newInputStream(cape.file())) {
            NativeImage image = NativeImage.read(in);
            int w = image.getWidth();
            int h = image.getHeight();
            String label = "lyricsflow/cape/" + cape.id();
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> label, image));
            tex = new Tex(id, w, h);
            textures.put(cape.id(), tex);
            return tex;
        } catch (Exception e) {
            broken.add(cape.id());
            return null;
        }
    }

    /** Doku boyutu (piksel); yüklenmediyse 64x32. */
    public static int texW(Cape cape) {
        Tex tex = textures.get(cape.id());
        return tex == null ? 64 : tex.w();
    }

    public static int texH(Cape cape) {
        Tex tex = textures.get(cape.id());
        return tex == null ? 32 : tex.h();
    }

    /** Oyuncunun görünüşü istendiğinde: kendi oyuncumuzsa seçili pelerini tak. */
    public static PlayerSkin apply(AbstractClientPlayer player, PlayerSkin skin) {
        if (selected == null) {
            return skin;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !player.getUUID().equals(mc.player.getUUID())) {
            return skin;
        }

        Cape cape = selected();
        if (cape == null) {
            return skin;
        }

        Identifier id = texture(cape);
        if (id == null) {
            return skin;
        }

        ClientAsset.ResourceTexture asset = new ClientAsset.ResourceTexture(id, id);
        return new PlayerSkin(skin.body(), asset, asset, skin.model(), skin.secure());
    }
}
