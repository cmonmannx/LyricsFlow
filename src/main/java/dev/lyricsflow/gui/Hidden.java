package dev.lyricsflow.gui;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import net.minecraft.client.Minecraft;

/**
 * Arama çubuğuna yazılan metni kayıtlı bir özetle karşılaştırır. Metnin kendisi hiçbir yerde tutulmaz;
 * yavaş (PBKDF2) özet, denemeyle bulmayı zorlaştırır. Hesap arka planda yapılır, yazarken takılma olmaz.
 */
final class Hidden {
    private static final byte[] SALT = HexFormat.of().parseHex("6f5361082ba77abd4e1b5b08ad860ce5");
    private static final byte[] DIGEST = HexFormat.of().parseHex("37252d4f4a93c6a65ad22ab9dc3419d3577092cd426898df34fca5bcdf1e17e3");
    private static final int ROUNDS = 200000;
    private static final ExecutorService EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "LyricsFlow search");
        t.setDaemon(true);
        return t;
    });
    private static volatile String latest = "";

    private Hidden() {
    }

    /** Arama metni değişti: kısa bir beklemeden sonra kontrol eder, eşleşirse onMatch ana iş parçacığında çalışır. */
    static void check(String query, Runnable onMatch) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        latest = q;
        if (q.isEmpty() || q.length() > 32) {
            return;
        }

        EXEC.execute(() -> {
            try {
                Thread.sleep(250L);
                if (!q.equals(latest)) {
                    return;
                }

                byte[] h = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(q.toCharArray(), SALT, ROUNDS, 256))
                    .getEncoded();
                if (MessageDigest.isEqual(h, DIGEST) && q.equals(latest)) {
                    Minecraft.getInstance().execute(onMatch);
                }
            } catch (Throwable ignored) {
            }
        });
    }

    /** Gizli sayfanın içeriği. */
    static List<Ui.Widget> page() {
        return List.of(new Ui.Spacer(8.0F));
    }
}
