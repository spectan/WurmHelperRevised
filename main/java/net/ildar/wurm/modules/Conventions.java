package net.ildar.wurm.modules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

/**
 * The conventions the merged modules share for console commands and settings files (see modules/README.md):
 * <ul>
 * <li>a command matches however it is written: case, '-', '_' and spaces are ignored, so
 * {@code toggle_gain_tracker}, {@code toggleGainTracker} and {@code toggle gain tracker} are the same command;</li>
 * <li>a colour is "R,G,B" either as 0-255 integers or as 0-1 decimals;</li>
 * <li>a renamed setting is read under its new name first and its old spelling(s) after, so old files keep working;</li>
 * <li>a switch reads true/false, on/off, yes/no or 1/0.</li>
 * </ul>
 * Pure helpers: no game classes, so they can be unit tested.
 */
public final class Conventions {
    private Conventions() {
    }

    /** The command as compared: lower case, without a leading '/', '-', '_' or whitespace. Never null. */
    public static String normalize(String command) {
        if (command == null)
            return "";
        String t = command.trim();
        if (t.startsWith("/"))
            t = t.substring(1);
        StringBuilder sb = new StringBuilder(t.length());
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '-' || c == '_' || Character.isWhitespace(c))
                continue;
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    /** Whether what was typed is the command, written any of the accepted ways. */
    public static boolean sameCommand(String typed, String command) {
        String n = normalize(typed);
        return !n.isEmpty() && n.equals(normalize(command));
    }

    /** The words of a console line (split on whitespace, empty words dropped). Never null. */
    public static String[] words(String line) {
        if (line == null)
            return new String[0];
        String t = line.trim();
        return t.isEmpty() ? new String[0] : t.split("\\s+");
    }

    /**
     * How many words, from {@code start} on, spell the (possibly multi-word) command: "toggle livemap",
     * "togglelivemap" and "toggle_live_map" all spell {@code toggle livemap}. 0 when they do not.
     */
    public static int matchWords(String[] words, int start, String command) {
        String target = normalize(command);
        if (words == null || target.isEmpty())
            return 0;
        StringBuilder sofar = new StringBuilder();
        for (int i = start; i < words.length; i++) {
            sofar.append(normalize(words[i]));
            String s = sofar.toString();
            if (s.equals(target))
                return i - start + 1;
            if (!target.startsWith(s))
                return 0;
        }
        return 0;
    }

    /** The words after the command when the line starts with it (any spelling), or null when it does not. */
    public static String[] argsAfter(String line, String command) {
        String[] w = words(line);
        int n = matchWords(w, 0, command);
        if (n == 0)
            return null;
        String[] rest = new String[w.length - n];
        System.arraycopy(w, n, rest, 0, rest.length);
        return rest;
    }

    /** The name in {@code names} that was typed (exactly, else in another spelling), or null. */
    public static String resolve(String typed, Collection<String> names) {
        if (typed == null || names == null)
            return null;
        for (String name : names)
            if (name.equalsIgnoreCase(typed))
                return name;
        String n = normalize(typed);
        if (n.isEmpty())
            return null;
        for (String name : names)
            if (normalize(name).equals(n))
                return name;
        return null;
    }

    /**
     * The value of a setting that may be written under its current name or an older spelling.
     * The current name wins when both are present. A blank value counts as missing.
     */
    public static String property(Properties properties, String key, String... oldKeys) {
        String value = properties.getProperty(key);
        if (value != null && !value.trim().isEmpty())
            return value.trim();
        for (String old : oldKeys) {
            value = properties.getProperty(old);
            if (value != null && !value.trim().isEmpty())
                return value.trim();
        }
        return null;
    }

    /** {@link #property} with a default for when no spelling is present. */
    public static String propertyOr(Properties properties, String defaultValue, String key, String... oldKeys) {
        String value = property(properties, key, oldKeys);
        return value == null ? defaultValue : value;
    }

    /** A switch: true/false, on/off, yes/no, 1/0 (any case); anything else gives the default. */
    public static boolean parseSwitch(String value, boolean defaultValue) {
        if (value == null)
            return defaultValue;
        String v = value.trim().toLowerCase(Locale.ROOT);
        if (v.equals("true") || v.equals("on") || v.equals("yes") || v.equals("1"))
            return true;
        if (v.equals("false") || v.equals("off") || v.equals("no") || v.equals("0"))
            return false;
        return defaultValue;
    }

    /**
     * A colour "R,G,B" (an optional fourth part is alpha), as 0-1 floats.
     * <p>
     * Either scale is accepted: any part above 1 means 0-255 integers ("255,128,0"); otherwise a part with a
     * decimal point means 0-1 decimals ("1.0,0.5,0"). A value made only of 0s and 1s ("1,0,0") is ambiguous and
     * is read in the scale the setting has always used ({@code unitScale} true: 0-1, false: 0-255), so existing
     * files read exactly as before.
     *
     * @return 3 or 4 values clamped to 0..1, or null when the text is not a colour
     */
    public static float[] parseColor(String text, boolean unitScale) {
        if (text == null)
            return null;
        String[] parts = text.trim().split("\\s*[,;]\\s*|\\s+");
        List<String> kept = new ArrayList<>();
        for (String p : parts)
            if (!p.isEmpty())
                kept.add(p);
        if (kept.size() < 3 || kept.size() > 4)
            return null;
        float[] values = new float[kept.size()];
        boolean anyAboveOne = false, anyDecimal = false;
        try {
            for (int i = 0; i < values.length; i++) {
                String p = kept.get(i);
                values[i] = Float.parseFloat(p);
                if (Float.isNaN(values[i]) || Float.isInfinite(values[i]) || values[i] < 0)
                    return null;
                if (values[i] > 1.0f)
                    anyAboveOne = true;
                if (p.indexOf('.') >= 0)
                    anyDecimal = true;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        boolean bytes = anyAboveOne || (!anyDecimal && !unitScale);
        for (int i = 0; i < values.length; i++) {
            float v = bytes ? values[i] / 255.0f : values[i];
            values[i] = Math.max(0.0f, Math.min(1.0f, v));
        }
        return values;
    }

    /** {@link #parseColor} giving {@code fallback} for a missing or bad value; always 3 values (alpha dropped). */
    public static float[] parseColor(String text, boolean unitScale, float[] fallback) {
        float[] c = parseColor(text, unitScale);
        if (c == null)
            return fallback;
        return c.length == 3 ? c : new float[]{c[0], c[1], c[2]};
    }
}
