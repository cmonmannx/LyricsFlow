package dev.lyricsflow.util;

import java.io.File;
import java.util.Locale;

public final class Device {
    public static final boolean MOBILE = detect();

    private Device() {
    }

    private static boolean detect() {
        try {
            String p = (System.getProperty("java.vendor", "")
                    + " "
                    + System.getProperty("java.vm.vendor", "")
                    + " "
                    + System.getProperty("os.name", "")
                    + " "
                    + System.getProperty("java.home", ""))
                .toLowerCase(Locale.ROOT);
            if (p.contains("android")) {
                return true;
            } else if (System.getenv("POJAV_NATIVEDIR") != null || System.getenv("POJAV_RENDERER") != null) {
                return true;
            } else {
                return System.getProperty("pojav.path.minecraft") != null ? true : new File("/system/build.prop").exists();
            }
        } catch (Throwable t) {
            return false;
        }
    }
}
