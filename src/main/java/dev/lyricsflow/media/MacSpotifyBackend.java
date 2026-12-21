package dev.lyricsflow.media;

import com.sun.jna.Platform;
import dev.lyricsflow.LyricsFlow;
import dev.lyricsflow.config.LFConfig;
import dev.lyricsflow.util.Http;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * macOS: çalan şarkıyı Spotify masaüstü uygulamasından AppleScript ile okur.
 * Windows'taki SMTC'nin karşılığı; Spotify Web API girişi (Client ID) gerektirmez.
 *
 * İlk kullanımda macOS "Java, Spotify'ı denetlemek istiyor" izni sorar. Reddedilirse
 * Sistem Ayarları → Gizlilik ve Güvenlik → Otomasyon'dan açılması gerekir.
 */
public final class MacSpotifyBackend implements MediaBackend {
    /** Spotify'a sorma aralığı; aradaki konum Track saatiyle ilerletilir. */
    private static final long QUERY_EVERY_MS = 700L;
    private static final char SEP = '\u001f';
    private static final String QUERY = String.join("\n",
        "if application id \"com.spotify.client\" is not running then return \"NOTRUNNING\"",
        "tell application id \"com.spotify.client\"",
        "  set pState to player state as string",
        "  if pState is \"stopped\" then return \"STOPPED\"",
        "  set fieldSep to character id 31",
        "  set trk to current track",
        "  set posMs to ((player position) * 1000) div 1",
        "  return pState & fieldSep & (name of trk) & fieldSep & (artist of trk) & fieldSep & (album of trk) & fieldSep & (duration of trk) & fieldSep & posMs & fieldSep & (artwork url of trk) & fieldSep & (repeating as string)",
        "end tell"
    );

    private String status = "lyricsflow.status.open_spotify";
    private Track last;
    private long lastQueryMs;
    private long sampleSeq;
    private volatile String coverUrl = "";
    private volatile int repeat = -1;
    private boolean warned;
    private boolean connected;
    private long retryAt;
    private String lastLogged = "";

    public static boolean supported() {
        return Platform.isMac();
    }

    @Override
    public boolean available() {
        return supported();
    }

    @Override
    public Track poll(LFConfig.Source source) {
        long now = System.currentTimeMillis();
        if (this.last != null && now - this.lastQueryMs < QUERY_EVERY_MS) {
            return this.last;
        }

        if (now < this.retryAt) {
            return null;
        }

        this.lastQueryMs = now;
        long t0 = System.nanoTime();
        Result r = run(QUERY, 2500L);
        long t1 = System.nanoTime();
        if (!r.ok()) {
            this.last = null;
            this.connected = false;
            // Hata olunca hemen tekrar deneme; izin penceresi açıkken üst üste osascript başlatmasın
            this.retryAt = now + 3000L;
            // "timeout" çoğunlukla macOS izin penceresinin cevap beklediği anlamına gelir
            if (r.err().contains("-1743") || r.err().toLowerCase(Locale.ROOT).contains("not authorized") || r.err().equals("timeout")) {
                this.status = "lyricsflow.status.mac_permission";
            } else {
                this.status = "lyricsflow.status.open_spotify";
            }

            if (!this.warned) {
                this.warned = true;
                LyricsFlow.LOG.warn("[LyricsFlow] Spotify (AppleScript) okunamadı: {}", r.err().trim());
            }

            return null;
        }

        this.warned = false;
        if (!this.connected) {
            this.connected = true;
            LyricsFlow.LOG.info("[LyricsFlow] Spotify uygulamasına bağlandı (AppleScript).");
        }

        String out = r.out().strip();
        this.logState(out);
        if (out.equals("NOTRUNNING")) {
            this.status = "lyricsflow.status.open_spotify";
            this.last = null;
            return null;
        }

        if (out.equals("STOPPED")) {
            this.status = "lyricsflow.status.nothing";
            this.last = null;
            return null;
        }

        String[] p = out.split(String.valueOf(SEP), -1);
        if (p.length < 8 || p[1].isBlank()) {
            this.status = "lyricsflow.status.nothing";
            this.last = null;
            return null;
        }

        boolean playing = "playing".equalsIgnoreCase(p[0].trim());
        long duration = parseLong(p[4]);
        long pos = parseLong(p[5]);
        this.coverUrl = p[6].trim();
        this.repeat = "true".equalsIgnoreCase(p[7].trim()) ? 2 : 0;
        this.status = playing ? "lyricsflow.status.playing" : "lyricsflow.status.paused";
        // Konum, osascript çalışırken bir anda okundu; ortasını örnek zamanı say.
        long sampledAt = t0 + (t1 - t0) / 2L;
        this.last = new Track(p[1], p[2], p[3], duration, Math.max(0L, pos), playing, "Spotify", Math.max(0L, pos), ++this.sampleSeq, sampledAt);
        return this.last;
    }

    /** Spotify durumu ya da şarkı değişince log'a bir satır yazar (teşhis için). */
    private void logState(String out) {
        String[] p = out.split(String.valueOf(SEP), -1);
        String key = p.length >= 3 ? p[0] + " | " + p[2] + " - " + p[1] : out;
        if (!key.equals(this.lastLogged)) {
            this.lastLogged = key;
            LyricsFlow.LOG.info("[LyricsFlow] Spotify: {}{}", key, p.length >= 3 && p.length < 8 ? " (eksik alan: " + p.length + ")" : "");
        }
    }

    @Override
    public byte[] cover() {
        String u = this.coverUrl;
        if (u == null || u.isEmpty()) {
            return null;
        }

        try {
            return Http.getBytes(u);
        } catch (Throwable e) {
            return null;
        }
    }

    @Override
    public void playPause() {
        this.command("playpause");
    }

    @Override
    public void next() {
        this.command("next track");
    }

    @Override
    public void previous() {
        this.command("previous track");
    }

    @Override
    public int repeatMode() {
        return this.repeat;
    }

    @Override
    public void setRepeat(int mode) {
        this.command("set repeating to " + (mode != 0));
    }

    @Override
    public void seek(long ms) {
        this.command(String.format(Locale.ROOT, "set player position to %.3f", Math.max(0L, ms) / 1000.0));
    }

    private void command(String cmd) {
        run("if application id \"com.spotify.client\" is running then tell application id \"com.spotify.client\" to " + cmd, 2500L);
        this.last = null;
    }

    @Override
    public String statusKey() {
        return this.status;
    }

    @Override
    public void close() {
        this.last = null;
    }

    private static long parseLong(String s) {
        try {
            String v = s.trim();
            int dot = v.indexOf('.');
            int comma = v.indexOf(',');
            int cut = dot >= 0 ? dot : comma;
            return Long.parseLong(cut >= 0 ? v.substring(0, cut) : v);
        } catch (Exception e) {
            return 0L;
        }
    }

    private static String read(InputStream in) throws Exception {
        try (in) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private record Result(boolean ok, String out, String err) {
    }

    private static Result run(String script, long timeoutMs) {
        Process proc = null;
        try {
            proc = new ProcessBuilder("/usr/bin/osascript", "-e", script).start();
            proc.getOutputStream().close();
            // Çıktı birkaç yüz bayt; boru tamponunu doldurmaz, önce bitmesini beklemek güvenli.
            if (!proc.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                proc.destroyForcibly();
                return new Result(false, "", "timeout");
            }

            String out = read(proc.getInputStream());
            String err = read(proc.getErrorStream());
            return new Result(proc.exitValue() == 0, out, err);
        } catch (Exception e) {
            if (proc != null) {
                proc.destroyForcibly();
            }

            return new Result(false, "", e.toString());
        }
    }
}
