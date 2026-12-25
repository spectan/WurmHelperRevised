package net.ildar.wurm.modules;

import com.wurmonline.client.console.KeyBinding;
import com.wurmonline.client.console.WurmConsole;
import com.wurmonline.client.game.World;
import javassist.CtClass;
import javassist.CtMethod;
import javassist.expr.ExprEditor;
import javassist.expr.FieldAccess;
import javassist.expr.MethodCall;
import net.ildar.wurm.WurmHelper;
import org.gotti.wurmunlimited.modloader.classhooks.HookManager;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * SkloGraphics draws the key of its "default action" and "repeat action" prompts as the literal letters
 * E and R, whatever those actions are bound to. This makes the prompts show the keys the player has
 * actually bound to default_action and repeat_action. It also moves them from above the cursor to just
 * below and left of it, clear of the hover tooltip that sits below and to the right.
 * <p>
 * Settings (mods/WurmHelper/sklographics.properties, read by WurmHelper; SkloGraphics ignores them):
 * {@code promptPosition} = below-left (default) | below | below-right | above-left | above | above-right | original,
 * {@code promptOffset} = pixels between the cursor and the near edge of a left or right prompt (default 16).
 */
public final class SkloKeys {
    private static final Logger logger = Logger.getLogger("WurmHelper");
    private static final long REFRESH_MS = 500;
    /** After a failed read: try again this much later rather than giving up for the session. */
    private static final long RETRY_MS = 10000;
    static final int MAX_LABEL = 8;
    /** Shown for an action with no key bound to it. */
    static final String UNBOUND = "?";

    public static final String DEFAULT_POSITION = "below-left";
    public static final int DEFAULT_OFFSET = 16;

    private static Field keyBindsField;
    private static boolean failureLogged;
    private static long nextCheckAt;
    private static String defaultKey = "E";
    private static String repeatKey = "R";

    private SkloKeys() {
    }

    /** Where the prompts go: below the cursor (or SkloGraphics' own choice), and left of, centred on or right of it. */
    static final class Position {
        /** true: always below the cursor; false: SkloGraphics' rule (above it, below near the bottom of the screen) */
        final boolean below;
        /** -1 left of the cursor, 0 centred on it, 1 right of it */
        final int side;
        /** false: "original", the prompts are not moved at all */
        final boolean moved;

        Position(boolean below, int side, boolean moved) {
            this.below = below;
            this.side = side;
            this.moved = moved;
        }

        @Override
        public String toString() {
            if (!moved)
                return "original";
            String v = below ? "below" : "above";
            return side < 0 ? v + "-left" : side > 0 ? v + "-right" : v;
        }
    }

    /** The promptPosition setting; null for a value that is not one of the positions. */
    static Position parsePosition(String value) {
        String v = Conventions.normalize(value == null || value.trim().isEmpty() ? DEFAULT_POSITION : value)
                .replace("centre", "").replace("center", "").replace("middle", "");
        switch (v) {
            case "belowleft": case "leftbelow": return new Position(true, -1, true);
            case "below": return new Position(true, 0, true);
            case "belowright": case "rightbelow": return new Position(true, 1, true);
            case "aboveleft": case "leftabove": return new Position(false, -1, true);
            case "above": return new Position(false, 0, true);
            case "aboveright": case "rightabove": return new Position(false, 1, true);
            case "original": case "sklographics": case "default": return new Position(false, 0, false);
            default: return null;
        }
    }

    /** The promptOffset setting, 0..400 px; the default for a missing or bad value. */
    static int parseOffset(String value) {
        if (value == null || value.trim().isEmpty())
            return DEFAULT_OFFSET;
        try {
            return Math.max(0, Math.min(400, Integer.parseInt(value.trim())));
        } catch (NumberFormatException e) {
            return DEFAULT_OFFSET;
        }
    }

    /** Patches the prompt drawing in SkloGraphics' WorldOverlay. Must run before that class is loaded. */
    static void install(Properties settings) throws Exception {
        Properties s = settings == null ? new Properties() : settings;
        Position position = parsePosition(s.getProperty("promptPosition"));
        if (position == null) {
            logger.warning("[WurmHelper] sklographics.properties: promptPosition=" + s.getProperty("promptPosition")
                    + " is not one of below-left, below, below-right, above-left, above, above-right, original; using " + DEFAULT_POSITION);
            position = parsePosition(DEFAULT_POSITION);
        }
        final int offset = parseOffset(s.getProperty("promptOffset"));

        CtClass overlay = HookManager.getInstance().getClassPool().get("com.wurmonline.client.renderer.gui.WorldOverlay");
        if (overlay.isFrozen()) {
            logger.warning("[WurmHelper] SkloGraphics prompts keep their letters: WorldOverlay is already loaded");
            return;
        }
        CtMethod prompts = overlay.getDeclaredMethod("promptCmds");
        final int[] patched = {0};
        prompts.instrument(new ExprEditor() {
            @Override
            public void edit(MethodCall call) throws javassist.CannotCompileException {
                if (call.getMethodName().equals("promptCmd")) {
                    call.replace("$_ = $proceed($1, $2, net.ildar.wurm.modules.SkloKeys.label($3), $4, $5, $6);");
                    patched[0]++;
                }
            }
        });
        logger.info("[WurmHelper] SkloGraphics key prompts follow your keybinds (" + patched[0] + " call sites)");

        if (!position.moved) {
            logger.info("[WurmHelper] SkloGraphics key prompts stay where SkloGraphics puts them (promptPosition=original)");
            return;
        }
        // below the cursor: drawPrompts puts the prompts under it when it is in the bottom 160 px of the
        // screen, above it otherwise; reading the screen height as 0 makes that always the case
        final int[] below = {0};
        if (position.below) {
            overlay.getDeclaredMethod("drawPrompts").instrument(new ExprEditor() {
                @Override
                public void edit(FieldAccess field) throws javassist.CannotCompileException {
                    if (field.isStatic() && field.isReader() && field.getFieldName().equals("promptScreenH")) {
                        field.replace("$_ = 0;");
                        below[0]++;
                    }
                }
            });
        }
        // left or right of the cursor: drawPrompt centres a prompt of width w on the cursor, as
        // max(4, min(screenW - w - 4, x - w / 2)); shift the centre so the prompt's near edge is offset px from the cursor
        final int[] side = {0};
        if (position.side != 0) {
            final String shifted = position.side < 0 ? "$2 - w / 2 - " + offset : "$2 + w / 2 + " + offset;
            overlay.getDeclaredMethod("drawPrompt").instrument(new ExprEditor() {
                @Override
                public void edit(MethodCall call) throws javassist.CannotCompileException {
                    if (call.getClassName().equals("java.lang.Math") && call.getMethodName().equals("min")) {
                        call.replace("{ int w = promptScreenW - 4 - $1; $_ = $proceed($1, " + shifted + "); }");
                        side[0]++;
                    }
                }
            });
        }
        logger.info("[WurmHelper] SkloGraphics key prompts at " + position + ", offset " + offset + " px ("
                + below[0] + " + " + side[0] + " sites)");
    }

    /** The key shown in a prompt: the letter SkloGraphics asked for, or the key bound to that prompt's action. */
    public static String label(String letter) {
        refresh();
        if ("E".equals(letter))
            return defaultKey;
        if ("R".equals(letter))
            return repeatKey;
        return letter;
    }

    @SuppressWarnings("unchecked")
    private static void refresh() {
        long now = System.currentTimeMillis();
        if (now < nextCheckAt)
            return;
        nextCheckAt = now + REFRESH_MS;
        try {
            World world = WurmHelper.hud == null ? null : WurmHelper.hud.getWorld();
            if (world == null)
                return;
            WurmConsole console = world.getClient().getConsole();
            if (keyBindsField == null) {
                Field field = WurmConsole.class.getDeclaredField("keyBinds");
                field.setAccessible(true);
                keyBindsField = field;
            }
            List<String> forDefault = new ArrayList<>(), forRepeat = new ArrayList<>();
            for (KeyBinding binding : ((Map<Integer, KeyBinding>) keyBindsField.get(console)).values()) {
                String command = binding.getStrCommand();
                if (command == null)
                    continue;
                command = command.replace("\"", "").trim();
                if (command.equalsIgnoreCase("default_action"))
                    forDefault.add(binding.getStrName());
                else if (command.equalsIgnoreCase("repeat_action"))
                    forRepeat.add(binding.getStrName());
            }
            defaultKey = pickLabel(forDefault);
            repeatKey = pickLabel(forRepeat);
        } catch (Throwable t) {
            // the labels stay as they were until a later read works
            nextCheckAt = now + RETRY_MS;
            if (!failureLogged) {
                failureLogged = true;
                logger.log(Level.WARNING, "[WurmHelper] Cannot read the keybinds, SkloGraphics prompts keep their keys and retry every "
                        + RETRY_MS / 1000 + " s", t);
            }
        }
    }

    /**
     * The label for an action bound to these keys (the client's names, e.g. "F", "Shift+F", "Mouse4"),
     * the same whatever order the keybind map hands them out in: the key with the fewest modifiers, then the
     * shortest label, then the first alphabetically. {@link #UNBOUND} when there is none.
     */
    static String pickLabel(Collection<String> keyNames) {
        String best = null;
        int bestMods = 0;
        if (keyNames != null) {
            for (String name : keyNames) {
                String label = abbreviate(name);
                if (label.equals(UNBOUND))
                    continue;
                int mods = modifierCount(name);
                if (best == null || mods < bestMods
                        || mods == bestMods && (label.length() < best.length()
                        || label.length() == best.length() && label.compareTo(best) < 0)) {
                    best = label;
                    bestMods = mods;
                }
            }
        }
        return best == null ? UNBOUND : best;
    }

    private static int modifierCount(String keyName) {
        if (keyName == null)
            return 0;
        String[] parts = keyName.trim().split("\\s*\\+\\s*");
        return Math.max(0, parts.length - 1);
    }

    private static final Map<String, String> KEY_NAMES = new HashMap<>();

    static {
        String[][] names = {
                {"ESCAPE", "ESC"}, {"RETURN", "ENTER"}, {"NUMPADENTER", "NUMENT"}, {"SPACE", "SPACE"},
                {"BACK", "BKSP"}, {"BACKSPACE", "BKSP"}, {"DELETE", "DEL"}, {"INSERT", "INS"},
                {"PAGEUP", "PGUP"}, {"PRIOR", "PGUP"}, {"PAGEDOWN", "PGDN"}, {"NEXT", "PGDN"},
                {"HOME", "HOME"}, {"END", "END"}, {"CAPITAL", "CAPS"}, {"CAPSLOCK", "CAPS"},
                {"SCROLL", "SCRL"}, {"SCROLLLOCK", "SCRL"}, {"NUMLOCK", "NUML"}, {"PAUSE", "PAUSE"},
                {"LCONTROL", "LCTRL"}, {"RCONTROL", "RCTRL"}, {"CONTROL", "CTRL"}, {"CTRL", "CTRL"},
                {"LSHIFT", "LSHIFT"}, {"RSHIFT", "RSHIFT"}, {"LMENU", "LALT"}, {"RMENU", "RALT"},
                {"LMETA", "LWIN"}, {"RMETA", "RWIN"}, {"APPS", "MENU"},
                {"MULTIPLY", "NUM*"}, {"ADD", "NUM+"}, {"SUBTRACT", "NUM-"}, {"DIVIDE", "NUM/"},
                {"DECIMAL", "NUM."}, {"NUMPADCOMMA", "NUM,"}, {"NUMPADEQUALS", "NUM="},
                {"GRAVE", "`"}, {"MINUS", "-"}, {"EQUALS", "="}, {"LBRACKET", "["}, {"RBRACKET", "]"},
                {"SEMICOLON", ";"}, {"APOSTROPHE", "'"}, {"BACKSLASH", "\\"}, {"COMMA", ","},
                {"PERIOD", "."}, {"SLASH", "/"},
        };
        for (String[] n : names)
            KEY_NAMES.put(n[0], n[1]);
    }

    /**
     * A key name short enough for a prompt: "Mouse4" or "MOUSE BUTTON 4" -> "M4", "Numpad5" -> "NUM5",
     * "Page_down" -> "PGDN", "Ctrl+Shift+Numpad5" -> "C+S+NUM5". At most {@link #MAX_LABEL} characters;
     * {@link #UNBOUND} for no key.
     */
    static String abbreviate(String keyName) {
        if (keyName == null || keyName.trim().isEmpty())
            return UNBOUND;
        String upper = keyName.trim().toUpperCase(Locale.ROOT);
        // "Ctrl+Shift+F": the modifiers, then the key (a lone "+" key stays a key)
        List<String> parts = new ArrayList<>();
        for (String p : upper.split("\\+"))
            if (!p.trim().isEmpty())
                parts.add(p.trim());
        if (parts.isEmpty())
            return upper.length() > MAX_LABEL ? upper.substring(0, MAX_LABEL) : upper;
        String key = shortKey(parts.get(parts.size() - 1));
        List<String> mods = parts.subList(0, parts.size() - 1);
        String full = join(mods, false) + key;
        if (full.length() <= MAX_LABEL)
            return full;
        String brief = join(mods, true) + key;
        return brief.length() <= MAX_LABEL ? brief : brief.substring(0, MAX_LABEL);
    }

    private static String join(List<String> mods, boolean initials) {
        StringBuilder sb = new StringBuilder();
        for (String m : mods) {
            String name = shortModifier(m);
            sb.append(initials ? name.substring(0, 1) : name).append('+');
        }
        return sb.toString();
    }

    private static String shortModifier(String m) {
        String n = m.replace(" ", "").replace("_", "");
        if (n.endsWith("CONTROL") || n.endsWith("CTRL"))
            return "CTRL";
        if (n.endsWith("SHIFT"))
            return "SHIFT";
        if (n.endsWith("ALT") || n.endsWith("MENU"))
            return "ALT";
        return n.isEmpty() ? "?" : n;
    }

    private static String shortKey(String key) {
        String compact = key.replace(" ", "").replace("_", "");
        if (compact.startsWith("MOUSEBUTTON") && compact.length() > 11)
            return "M" + compact.substring(11);
        if (compact.startsWith("MOUSE") && compact.length() > 5)
            return "M" + compact.substring(5);
        if (compact.startsWith("NUMPAD") && compact.length() > 6 && !KEY_NAMES.containsKey(compact))
            return "NUM" + compact.substring(6);
        String known = KEY_NAMES.get(compact);
        if (known != null)
            return known;
        return compact.length() > MAX_LABEL ? compact.substring(0, MAX_LABEL) : compact;
    }
}
