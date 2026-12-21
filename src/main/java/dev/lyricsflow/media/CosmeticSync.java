package dev.lyricsflow.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.ConfigManager;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.util.Http;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;

public final class CosmeticSync {
    private static final String TOPIC = "https://ntfy.sh/lyricsflow-cosmetics-v1-7f3a9c";
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LyricsFlow cosmetics");
        t.setDaemon(true);
        return t;
    });
    private static final Map<UUID, String> others = new ConcurrentHashMap<>();
    private static final Set<UUID> users = ConcurrentHashMap.newKeySet();
    private static final Set<String> names = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> pUsers = ConcurrentHashMap.newKeySet();
    private static final Set<String> pNames = ConcurrentHashMap.newKeySet();
    private static int lastCount = -1;
    private static int knownLog = -1;
    private static final ExecutorService SEND = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LyricsFlow cosmetics send");
        t.setDaemon(true);
        return t;
    });
    private static volatile boolean busy;
    private static volatile boolean sending;
    private static volatile String sent = null;
    private static long sentAt;
    private static long readAt;
    public static final String PRESENCE = "https://lyricsflow.only-2016real.workers.dev";
    private static final Map<String, Integer> tries = new ConcurrentHashMap<>();
    private static final Map<String, Long> lastAsk = new ConcurrentHashMap<>();
    private static volatile boolean helloDue;
    private static volatile boolean syncing;
    private static volatile long syncAt;
    private static volatile String helloCos;
    private static long helloAt;
    private static final ExecutorService PRES = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LyricsFlow presence");
        t.setDaemon(true);
        return t;
    });
    private static String pending;
    private static long pendingAt;
    private static volatile boolean live;
    /** Worker'a iki istek arası en az bu kadar beklenir (ücretsiz Cloudflare planı günde 100k istek). */
    private static final long MIN_GAP = 20000L;
    private static volatile long lastSyncAt;
    /** 429/5xx sonrası beklenecek süre; her hatada ikiye katlanır, başarıda sıfırlanır. */
    private static volatile long backoff;
    private static volatile long blockedUntil;
    private static volatile boolean liveStarted;

    private CosmeticSync() {
    }

    public static String of(UUID id) {
        return others.getOrDefault(id, "none");
    }

    public static boolean has(UUID id) {
        return has(id, null);
    }

    public static boolean has(UUID id, String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getUser() != null) {
            if (id != null && id.equals(mc.getUser().getProfileId())) {
                return true;
            }

            if (name != null && name.equalsIgnoreCase(mc.getUser().getName())) {
                return true;
            }
        }

        if (id == null || !users.contains(id) && !pUsers.contains(id)) {
            if (name == null) {
                return false;
            }

            String n = name.toLowerCase(Locale.ROOT);
            return names.contains(n) || pNames.contains(n);
        } else {
            return true;
        }
    }

    public static void onJoin() {
        sent = null;
        readAt = 0L;
        lastCount = -1;
        tries.clear();
        lastAsk.clear();
        pNames.clear();
        pUsers.clear();
        helloDue = true;
        syncAt = System.currentTimeMillis() + 1500L;
    }

    private static void presence(Minecraft mc, String mine, long now) {
        if (!"https://lyricsflow.only-2016real.workers.dev".isEmpty() && !syncing) {
            if (helloCos != null && !mine.equals(helloCos)) {
                helloDue = true;
                if (syncAt == 0L) {
                    syncAt = now + 1000L;
                }
            }

            if (now - helloAt > 21600000L && helloAt != 0L) {
                helloDue = true;
                if (syncAt == 0L) {
                    syncAt = now;
                }
            }

            if (syncAt != 0L && now < blockedUntil) {
                syncAt = blockedUntil;
            }

            if (syncAt != 0L && now - lastSyncAt < MIN_GAP && lastSyncAt != 0L) {
                syncAt = lastSyncAt + MIN_GAP;
            }

            if (syncAt != 0L && now >= syncAt) {
                ClientPacketListener conn = mc.getConnection();
                List<String> ask = new ArrayList<>();
                if (conn != null) {
                    for (PlayerInfo pi : conn.getOnlinePlayers()) {
                        String n = pi.getProfile().name();
                        if (n != null && n.matches("[A-Za-z0-9_]{1,16}")) {
                            n = n.toLowerCase(Locale.ROOT);
                            if (!pNames.contains(n)) {
                                int t = tries.getOrDefault(n, 0);
                                if (t < 2 && (t <= 0 || now - lastAsk.getOrDefault(n, 0L) >= 60000L)) {
                                    ask.add(n);
                                    if (ask.size() >= 200) {
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }

                syncAt = 0L;
                if (helloDue || !ask.isEmpty()) {
                    UUID me = mc.getUser().getProfileId();
                    String myName = mc.getUser().getName();
                    boolean hello = helloDue;
                    JsonObject o = new JsonObject();
                    if (hello) {
                        o.addProperty("hello", true);
                        if (me != null) {
                            o.addProperty("id", me.toString().replace("-", ""));
                        }

                        if (myName != null) {
                            o.addProperty("name", myName);
                        }

                        o.addProperty("cos", mine);
                    }

                    JsonArray a = new JsonArray();

                    for (String n : ask) {
                        a.add(n);
                        tries.merge(n, 1, Integer::sum);
                        lastAsk.put(n, now);
                    }

                    o.add("ask", a);
                    helloDue = false;
                    syncing = true;
                    lastSyncAt = now;
                    String body = o.toString();
                    PRES.execute(() -> {
                        try {
                            Http.Response r = Http.postJson("https://lyricsflow.only-2016real.workers.dev/sync", body);
                            if (r.code() == 200) {
                                backoff = 0L;
                                if (hello) {
                                    helloCos = mine;
                                    helloAt = System.currentTimeMillis();
                                }

                                JsonObject res = JsonParser.parseString(r.body()).getAsJsonObject();
                                if (res.has("p")) {
                                    for (JsonElement e : res.getAsJsonArray("p")) {
                                        JsonArray row = e.getAsJsonArray();
                                        String nxx = row.get(0).getAsString();
                                        pNames.add(nxx);
                                        if (row.size() > 2 && !row.get(1).isJsonNull()) {
                                            String hex = row.get(1).getAsString();
                                            String cos = row.get(2).getAsString();
                                            if (hex.matches("[0-9a-f]{32}") && !hex.equals(me == null ? "" : me.toString().replace("-", ""))) {
                                                UUID id = UUID.fromString(hex.replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
                                                pUsers.add(id);
                                                if ("none".equals(cos)) {
                                                    others.remove(id);
                                                } else if (cos.matches("[a-z0-9_,]{1,220}")) {
                                                    others.put(id, cos);
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                if (hello) {
                                    helloDue = true;
                                }

                                if (r.code() == 429 || r.code() >= 500) {
                                    backOff(r.code());
                                }
                            }
                        } catch (Throwable e) {
                            if (hello) {
                                helloDue = true;
                            }

                            backOff(-1);
                        } finally {
                            syncing = false;
                            long t = System.currentTimeMillis();

                            for (String nx : ask) {
                                if (!pNames.contains(nx) && tries.getOrDefault(nx, 0) < 2) {
                                    if (syncAt == 0L) {
                                        syncAt = Math.max(t + 61000L, blockedUntil);
                                    }
                                    break;
                                }
                            }

                            if (helloDue && syncAt == 0L) {
                                syncAt = Math.max(t + 60000L, blockedUntil);
                            }
                        }
                    });
                }
            }
        }
    }

    /** Sunucu sınır koyduysa ya da ulaşılamıyorsa: 5 dk, 10 dk, 20 dk ... en çok 1 saat bekle. */
    private static void backOff(int code) {
        backoff = backoff == 0L ? 300000L : Math.min(3600000L, backoff * 2L);
        blockedUntil = System.currentTimeMillis() + backoff;
        LyricsFlow.LOG.info("[LyricsFlow] Presence server {} — retrying in {} min", code == 429 ? "rate limited (429)" : code < 0 ? "unreachable" : "error " + code, backoff / 60000L);
    }

    public static void tick(Minecraft mc) {
        LFConfig c = ConfigManager.get();
        if (mc.player != null && mc.level != null) {
            startLive(mc.getUser().getProfileId());
            long now = System.currentTimeMillis();
            List<String> w = new ArrayList<>();

            for (String x : c.worn()) {
                // mini karakterler ad ve duruş bilgisiyle gider (bud_...)
                x = dev.lyricsflow.render.Buddies.wire(x);
                if (x != null && x.matches("[a-z0-9_]{1,40}")) {
                    w.add(x);
                }
            }

            String knives = dev.lyricsflow.render.Knives.wire();
            if (knives != null) {
                w.add(knives);
            }

            String mine = w.isEmpty() ? "none" : String.join(",", w);
            UUID me = mc.getUser().getProfileId();
            presence(mc, mine, now);
            if (me != null && (!mine.equals(sent) || now - sentAt > 18000000L)) {
                if (!mine.equals(pending)) {
                    pending = mine;
                    pendingAt = now;
                    return;
                }

                if (now - pendingAt < 250L || sending) {
                    return;
                }

                sending = true;
                sentAt = now;
                String send = mine;
                String id = me.toString().replace("-", "");
                String myName = mc.getUser().getName();
                SEND.execute(
                    () -> {
                        try {
                            Http.Response r = Http.send(
                                "POST", "https://ntfy.sh/lyricsflow-cosmetics-v1-7f3a9c", Map.of("Content-Type", "text/plain"), "lf1 " + id + " " + send
                            );
                            if (myName != null && myName.matches("[A-Za-z0-9_]{1,16}")) {
                                Http.send("POST", "https://ntfy.sh/lyricsflow-cosmetics-v1-7f3a9c", Map.of("Content-Type", "text/plain"), "lf2 " + myName);
                            }

                            if (r.code() == 200) {
                                sent = send;
                            }
                        } catch (Throwable e) {
                            LyricsFlow.LOG.info("[LyricsFlow] Could not share the cosmetic: {}", e.toString());
                        } finally {
                            sending = false;
                        }
                    }
                );
            }

            int known = users.size() + pUsers.size() + names.size() + pNames.size();
            if (known != knownLog) {
                knownLog = known;
                LyricsFlow.LOG
                    .info(
                        "[LyricsFlow] badge sync: {} others seen (server={}, ntfy ids={}, ntfy names={})",
                        known,
                        "https://lyricsflow.only-2016real.workers.dev".isEmpty() ? "off" : pUsers.size() + pNames.size() + " via worker",
                        users.size(),
                        names.size()
                    );
            }

            long every = live ? 20000L : 5000L;
            ClientPacketListener conn = mc.getConnection();
            int count = conn == null ? 0 : conn.getOnlinePlayers().size();
            if (count != lastCount) {
                if (lastCount >= 0) {
                    readAt = Math.min(readAt, now - every + 3000L);
                }

                if (lastCount >= 0 && count > lastCount && syncAt == 0L) {
                    syncAt = now + 8000L;
                }

                lastCount = count;
            }

            if (!busy) {
                if (now - readAt > every) {
                    readAt = now;
                    busy = true;
                    EXEC.execute(() -> {
                        try {
                            read(me);
                        } finally {
                            busy = false;
                        }
                    });
                }
            }
        }
    }

    private static synchronized void startLive(UUID me) {
        if (!liveStarted && me != null) {
            liveStarted = true;
            Thread t = new Thread(
                () -> {
                    HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
                    long wait = 2000L;

                    while (true) {
                        try {
                            HttpRequest req = HttpRequest.newBuilder(URI.create("https://ntfy.sh/lyricsflow-cosmetics-v1-7f3a9c/json?since=12h"))
                                .header("User-Agent", "LyricsFlow/1.0 (Minecraft mod; https://modrinth.com/mod/lyricsflow)")
                                .GET()
                                .build();
                            HttpResponse<Stream<String>> r = client.send(req, BodyHandlers.ofLines());
                            if (r.statusCode() == 200) {
                                live = true;
                                wait = 2000L;
                                r.body().forEach(line -> take(line, me));
                            }
                        } catch (Throwable var11) {
                        } finally {
                            live = false;
                        }

                        try {
                            Thread.sleep(wait);
                        } catch (InterruptedException e) {
                            return;
                        }

                        wait = Math.min(60000L, wait * 2L);
                    }
                },
                "LyricsFlow cosmetics live"
            );
            t.setDaemon(true);
            t.start();
        }
    }

    private static void take(String line, UUID me) {
        try {
            if (line == null || line.isBlank()) {
                return;
            }

            JsonObject o = JsonParser.parseString(line).getAsJsonObject();
            if (!o.has("event") || !"message".equals(o.get("event").getAsString()) || !o.has("message")) {
                return;
            }

            String[] p = o.get("message").getAsString().trim().split(" ");
            if (p.length == 2 && p[0].equals("lf2") && p[1].matches("[A-Za-z0-9_]{1,16}")) {
                names.add(p[1].toLowerCase(Locale.ROOT));
                return;
            }

            if (p.length != 3 || !p[0].equals("lf1") || !p[1].matches("[0-9a-f]{32}") || !p[2].matches("[a-z0-9_,]{1,220}")) {
                return;
            }

            UUID id = UUID.fromString(p[1].replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
            if (id.equals(me)) {
                return;
            }

            users.add(id);
            if ("none".equals(p[2])) {
                others.remove(id);
            } else {
                others.put(id, p[2]);
            }
        } catch (Throwable var5) {
        }
    }

    private static void read(UUID me) {
        try {
            Http.Response r = Http.get("https://ntfy.sh/lyricsflow-cosmetics-v1-7f3a9c/json?poll=1&since=12h", null);
            if (r.code() != 200) {
                return;
            }

            Map<UUID, String> next = new ConcurrentHashMap<>();
            Set<UUID> seen = ConcurrentHashMap.newKeySet();
            Set<String> seenNames = ConcurrentHashMap.newKeySet();

            for (String line : r.body().split("\n")) {
                if (!line.isBlank()) {
                    JsonObject o = JsonParser.parseString(line).getAsJsonObject();
                    if (o.has("event") && "message".equals(o.get("event").getAsString()) && o.has("message")) {
                        String[] p = o.get("message").getAsString().trim().split(" ");
                        if (p.length == 2 && p[0].equals("lf2") && p[1].matches("[A-Za-z0-9_]{1,16}")) {
                            seenNames.add(p[1].toLowerCase(Locale.ROOT));
                        } else if (p.length == 3 && p[0].equals("lf1") && p[1].matches("[0-9a-f]{32}") && p[2].matches("[a-z0-9_,]{1,220}")) {
                            UUID id = UUID.fromString(p[1].replaceFirst("(.{8})(.{4})(.{4})(.{4})(.{12})", "$1-$2-$3-$4-$5"));
                            if (!id.equals(me)) {
                                seen.add(id);
                                next.put(id, p[2]);
                            }
                        }
                    }
                }
            }

            next.values().removeIf("none"::equals);
            others.keySet().retainAll(next.keySet());
            others.putAll(next);
            users.retainAll(seen);
            users.addAll(seen);
            names.retainAll(seenNames);
            names.addAll(seenNames);
        } catch (Throwable var12) {
        }
    }
}
