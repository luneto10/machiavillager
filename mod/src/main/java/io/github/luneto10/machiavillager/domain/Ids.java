package io.github.luneto10.machiavillager.domain;

import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;

/** Makes random ids of the shape the contract uses: a prefix plus 16 hex digits. Pure: no Minecraft types. */
public final class Ids {
    // 8 random bytes are 16 hex digits.
    private static final int ID_BYTES = 8;

    private Ids() {}

    /** A new id such as "evt_0123456789abcdef". Random rather than sequential: ids only need to be unique. */
    public static String random(String prefix) {
        byte[] bytes = new byte[ID_BYTES];
        ThreadLocalRandom.current().nextBytes(bytes);
        return prefix + HexFormat.of().formatHex(bytes);
    }
}
