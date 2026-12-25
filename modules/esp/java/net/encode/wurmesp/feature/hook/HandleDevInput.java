package net.encode.wurmesp.feature.hook;

import com.wurmonline.client.game.PlayerPosition;
import java.util.logging.Level;
import java.util.logging.Logger;
import javassist.CannotCompileException;
import javassist.ClassPool;
import javassist.CtClass;
import javassist.NotFoundException;
import net.encode.wurmesp.WurmEspMod;
import net.encode.wurmesp.util.ConfigUtils;
import net.ildar.wurm.modules.Conventions;
import org.gotti.wurmunlimited.modloader.classhooks.HookManager;

public class HandleDevInput {
    public HandleDevInput() {
        try {
            ClassPool classPool = HookManager.getInstance().getClassPool();
            CtClass ctWurmConsole = classPool.getCtClass("com.wurmonline.client.console.WurmConsole");
            ctWurmConsole.getMethod("handleDevInput", "(Ljava/lang/String;[Ljava/lang/String;)Z").insertBefore("if (net.encode.wurmesp.feature.hook.HandleDevInput.handleInput($1,$2)) return true;");
            WurmEspMod.logger.log(Level.INFO, "[WurmEspMod] Return inserted on handleDevInput");
        }
        catch (CannotCompileException | NotFoundException ex) {
            Logger.getLogger(HandleDevInput.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /** The esp switches: the word after "esp", and what the console reply calls it. */
    private static final String[][] TOGGLES = {
            {"players", "players"}, {"mobs", "aggro mobs"}, {"animals", "animals"}, {"specials", "specials"},
            {"items", "items"}, {"uniques", "uniques"}, {"conditioned", "conditioned creatures"}, {"xray", "xray"},
            {"tilescloseby", "tiles close by"}, {"tilesnotrideable", "not rideable tiles"},
            {"tilesflower", "flower tiles"}, {"deedsize", "deed size"},
    };

    private static void say(String text) {
        WurmEspMod.hud.consoleOutput(text);
    }

    /** What bare "esp" (or a wrong word after it) prints, one line per entry. */
    static String[] usage() {
        StringBuilder names = new StringBuilder();
        for (String[] t : TOGGLES) {
            if (names.length() > 0)
                names.append('|');
            names.append(t[0]);
        }
        return new String[]{
                "Usage: esp {" + names + "} - switch one on/off",
                "       esp search {h|m|hm} <name> | esp search off - outline what matches the name",
                "       esp planner ... - tile planner (\"esp planner\" lists its forms)",
                "       esp reload - re-read mods/WurmHelper/esp.properties",
        };
    }

    private static void printUsage() {
        for (String line : usage())
            say(line);
    }

    private static void printPlannerUsage() {
        say("Usage: esp planner {n/s/e/w} <tiles> <times> <space>");
        say("Usage: esp planner square <startX> <startY> <endX> <endY>");
        say("Usage: esp planner square <radius>");
        say("Usage: esp planner tile [<tileX> <tileY>]");
        say("Usage: esp planner clear");
    }

    /**
     * The switch a word after "esp" names (its TOGGLES name), or null. Any spelling (case, '-', '_'), plus the
     * names the window and the config file use: tilesclosebynotrideable, rideable, flowers, champions, deed...
     */
    static String toggleName(String word) {
        String n = Conventions.normalize(word);
        switch (n) {
            case "tilesclosebynotrideable": case "notrideable": case "rideable": case "tilesrideable": case "rideabletiles":
                return "tilesnotrideable";
            case "flower": case "flowers": case "flowertiles": case "tilesflowers":
                return "tilesflower";
            case "conditions": case "condition": case "champions":
                return "conditioned";
            case "deed": case "deeds":
                return "deedsize";
            case "tiles": case "closeby":
                return "tilescloseby";
            case "aggro": case "aggromobs": case "mob":
                return "mobs";
            case "player": case "animal": case "special": case "item": case "unique":
                return n + "s";
            default:
                for (String[] t : TOGGLES)
                    if (t[0].equals(n))
                        return n;
                return null;
        }
    }

    /** Flips the switch and returns its new state. */
    private static boolean flip(String name) {
        switch (name) {
            case "players": return WurmEspMod.players = !WurmEspMod.players;
            case "mobs": return WurmEspMod.mobs = !WurmEspMod.mobs;
            case "animals": return WurmEspMod.animals = !WurmEspMod.animals;
            case "specials": return WurmEspMod.specials = !WurmEspMod.specials;
            case "items": return WurmEspMod.items = !WurmEspMod.items;
            case "uniques": return WurmEspMod.uniques = !WurmEspMod.uniques;
            case "conditioned": return WurmEspMod.conditioned = !WurmEspMod.conditioned;
            case "xray": return WurmEspMod.xray = !WurmEspMod.xray;
            case "tilescloseby": return WurmEspMod.tilescloseby = !WurmEspMod.tilescloseby;
            case "tilesnotrideable": return WurmEspMod.tilesclosebynotrideable = !WurmEspMod.tilesclosebynotrideable;
            case "tilesflower": return WurmEspMod.tilesFlower = !WurmEspMod.tilesFlower;
            case "deedsize": return WurmEspMod.deedsize = !WurmEspMod.deedsize;
            default: throw new IllegalArgumentException(name);
        }
    }

    static String label(String name) {
        for (String[] t : TOGGLES)
            if (t[0].equals(name))
                return t[1];
        return name;
    }

    public static boolean handleInput(String cmd, String[] data) {
        if (Conventions.sameCommand(cmd, "esp")) {
            if (data.length == 2) {
                String toggle = toggleName(data[1]);
                if (toggle != null) {
                    boolean on = flip(toggle);
                    WurmEspMod.invalidate();
                    // the reply as before ("ESP players changed to: true"), naming the switch that changed
                    say("ESP " + label(toggle) + " changed to: " + on);
                    ConfigUtils.saveProperties("esp");
                    return true;
                }
                switch (Conventions.normalize(data[1])) {
                    case "search": {
                        say("Usage: esp search {h|m|hm} <name> | esp search off");
                        break;
                    }
                    case "planner": {
                        printPlannerUsage();
                        break;
                    }
                    case "reload": {
                        try {
                            ConfigUtils.loadProperties("esp");
                            ConfigUtils.DoConfig(WurmEspMod.modProperties);
                            say("[WurmEspMod] Config Reloaded");
                        }
                        catch (Exception e) {
                            say("[WurmEspMod] Config reload failed: " + e.getMessage());
                        }
                        break;
                    }
                    case "help": {
                        printUsage();
                        break;
                    }
                    default: {
                        say("esp: unknown setting \"" + data[1] + "\"");
                        printUsage();
                    }
                }
                return true;
            }
            if (data.length > 2) {
                switch (Conventions.normalize(data[1])) {
                    case "search": {
                        if (data[2].equals("off")) {
                            WurmEspMod.search = "defaultnosearch";
                            WurmEspMod.searchType = WurmEspMod.SEARCHTYPE.NONE;
                            WurmEspMod.invalidate();
                            WurmEspMod.hud.consoleOutput("Searching off");
                            break;
                        }
                        if (data.length < 4) {
                            WurmEspMod.hud.consoleOutput("Usage: esp search {h/m/hm/off} <name>");
                            break;
                        }
                        if (data[2].equals("h")) {
                            WurmEspMod.search = data[3];
                            WurmEspMod.searchType = WurmEspMod.SEARCHTYPE.HOVER;
                            WurmEspMod.invalidate();
                            WurmEspMod.hud.consoleOutput("Searching for " + WurmEspMod.search + " in HoverName");
                            break;
                        }
                        if (data[2].equals("m")) {
                            WurmEspMod.search = data[3];
                            WurmEspMod.searchType = WurmEspMod.SEARCHTYPE.MODEL;
                            WurmEspMod.invalidate();
                            WurmEspMod.hud.consoleOutput("Searching for " + WurmEspMod.search + " in ModelName");
                            break;
                        }
                        if (data[2].equals("hm")) {
                            WurmEspMod.search = data[3];
                            WurmEspMod.searchType = WurmEspMod.SEARCHTYPE.BOTH;
                            WurmEspMod.invalidate();
                            WurmEspMod.hud.consoleOutput("Searching for " + WurmEspMod.search + " in HoverName and ModelName");
                            break;
                        }
                        WurmEspMod.hud.consoleOutput("Usage: esp search {h/m/hm/off} <name>");
                        break;
                    }
                    case "planner": {
                        try {
                            if (data.length == 3 && data[2].equals("clear")) {
                                WurmEspMod._tilesHighlightBase.clear();
                                WurmEspMod.tileshighlight = false;
                                WurmEspMod.hud.consoleOutput("Planner data cleared.");
                                break;
                            }
                            if (data.length == 3 && data[2].equals("tile")) {
                                PlayerPosition pos = WurmEspMod.hud.getWorld().getPlayer().getPos();
                                int tileX = pos.getTileX();
                                int tileY = pos.getTileY();
                                WurmEspMod.tilesHighlightManager.addData(tileX, tileY);
                                WurmEspMod.tileshighlight = true;
                                WurmEspMod.hud.consoleOutput("Added planner data. [TileX: " + String.valueOf(tileX) + "][tileY: " + String.valueOf(tileY) + "]");
                                break;
                            }
                            if (data.length == 4 && data[2].equals("square")) {
                                int radius = Integer.parseInt(data[3]);
                                WurmEspMod.tilesHighlightManager.addData(radius);
                                WurmEspMod.tileshighlight = true;
                                WurmEspMod.hud.consoleOutput("Added planner data. [radius: " + data[3] + "]");
                                break;
                            }
                            if (data.length == 5 && data[2].equals("tile")) {
                                int tileX = Integer.parseInt(data[3]);
                                int tileY = Integer.parseInt(data[4]);
                                WurmEspMod.tilesHighlightManager.addData(tileX, tileY);
                                WurmEspMod.tileshighlight = true;
                                WurmEspMod.hud.consoleOutput("Added planner data. [TileX: " + data[3] + "][tileY: " + data[4] + "]");
                                break;
                            }
                            if (data.length == 6 && "nsew".contains(data[2])) {
                                String direction = data[2];
                                int tiles = Integer.parseInt(data[3]);
                                int times = Integer.parseInt(data[4]);
                                int space = Integer.parseInt(data[5]);
                                WurmEspMod.tilesHighlightManager.addData(direction, tiles, times, space);
                                WurmEspMod.tileshighlight = true;
                                WurmEspMod.hud.consoleOutput("Added planner data. [direction: " + direction + "][tiles: " + data[3] + "][times: " + data[4] + "][space: " + data[5] + "]");
                                break;
                            }
                            if (data.length == 7 && data[2].equals("square")) {
                                int startX = Integer.parseInt(data[3]);
                                int startY = Integer.parseInt(data[4]);
                                int endX = Integer.parseInt(data[5]);
                                int endY = Integer.parseInt(data[6]);
                                WurmEspMod.tilesHighlightManager.addData(startX, startY, endX, endY);
                                WurmEspMod.tileshighlight = true;
                                WurmEspMod.hud.consoleOutput("Added planner data. [startX: " + data[3] + "][startY: " + data[4] + "][endX: " + data[5] + "][endY: " + data[6] + "]");
                                break;
                            }
                            printPlannerUsage();
                        }
                        catch (NumberFormatException e) {
                            printPlannerUsage();
                        }
                        break;
                    }
                    default: {
                        say("esp: unknown command \"" + data[1] + "\"");
                        printUsage();
                    }
                }
                return true;
            }
            // bare "esp": what it can do
            printUsage();
            return true;
        }
        return false;
    }
}

