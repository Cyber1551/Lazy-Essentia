package com.cyber.lazyessentia;

import java.util.List;

import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

/** Multi-line item descriptions read from numbered lang keys. */
public final class Tooltips {

    private Tooltips() {}

    /** Adds {@code base.1}, {@code base.2}, ... until a key has no translation. */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public static void addLines(List list, String base, Object... args) {
        for (int line = 1;; line++) {
            var key = base + "." + line;
            if (!StatCollector.canTranslate(key)) {
                return;
            }
            list.add(EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(key, args));
        }
    }
}
