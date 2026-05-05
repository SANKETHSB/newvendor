package com.infosys.vms.util;

import java.util.regex.Pattern;

/**
 * Lightweight defense-in-depth against XSS / script injection in free-text fields.
 *
 * JPA parameter binding already prevents SQL injection. This utility strips HTML tags,
 * script/style payloads, and control characters from user-submitted strings before they are
 * persisted or echoed back.
 *
 * NOT a replacement for proper output encoding (HTML escaping at render time); it is an
 * additional server-side cleanse so that stored values remain safe regardless of how any
 * future consumer renders them.
 */
public final class InputSanitizer {

    private static final Pattern SCRIPT_BLOCK =
            Pattern.compile("<\\s*script[^>]*>.*?<\\s*/\\s*script\\s*>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern STYLE_BLOCK =
            Pattern.compile("<\\s*style[^>]*>.*?<\\s*/\\s*style\\s*>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cntrl}&&[^\\r\\n\\t]]");
    private static final Pattern JS_URI = Pattern.compile("(?i)javascript\\s*:");

    private InputSanitizer() { }

    /**
     * Return a cleansed copy of {@code value}: trims, drops script/style blocks, strips HTML tags,
     * removes control chars, and neuters inline {@code javascript:} URIs. Returns {@code null} if
     * input is {@code null}; returns empty string for blank input.
     */
    public static String clean(String value) {
        if (value == null) return null;
        String s = value.trim();
        if (s.isEmpty()) return s;
        s = SCRIPT_BLOCK.matcher(s).replaceAll("");
        s = STYLE_BLOCK.matcher(s).replaceAll("");
        s = HTML_TAG.matcher(s).replaceAll("");
        s = JS_URI.matcher(s).replaceAll("blocked:");
        s = CONTROL_CHARS.matcher(s).replaceAll("");
        return s;
    }
}
