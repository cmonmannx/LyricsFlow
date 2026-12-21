package dev.lyricsflow.render;

import dev.lyricsflow.media.CosmeticSync;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** LyricsFlow kullananların isim etiketinde görünen küçük nota rozeti (sekme listesinde yok). */
public final class UserBadge {
    private static final Style STYLE = Style.EMPTY
        .withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("lyricsflow", "badge")))
        .withColor(0xFFFFFF)
        .withBold(false)
        .withItalic(false);

    private UserBadge() {
    }

    /** Oyuncu LyricsFlow kullanıyorsa adının önüne rozet ekler, yoksa adı olduğu gibi döner. */
    public static Component decorate(Component name, UUID id, String plainName) {
        if (name == null || !uses(id, plainName)) {
            return name;
        }

        MutableComponent c = Component.empty();
        c.append(Component.literal("").withStyle(STYLE));
        c.append(Component.literal(" "));
        c.append(name);
        return c;
    }

    public static boolean uses(UUID id, String name) {
        try {
            return CosmeticSync.has(id, name);
        } catch (Throwable e) {
            return false;
        }
    }
}
