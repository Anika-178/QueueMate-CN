package queuemate.common;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class Protocol {
    private Protocol() {}
    public static String enc(String value) { return Base64.getUrlEncoder().withoutPadding().encodeToString(value.getBytes(StandardCharsets.UTF_8)); }
    public static String dec(String value) { return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8); }
    public static String join(String... fields) { return String.join("|", fields); }
}
