package net.ildar.wurm.modules;

import net.ildar.wurm.Utils;
import org.gotti.wurmunlimited.modloader.interfaces.Configurable;
import org.gotti.wurmunlimited.modloader.interfaces.Initable;
import org.gotti.wurmunlimited.modloader.interfaces.PreInitable;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Runs the client mods that were merged into WurmHelper (see the modules/ folder of the repository).
 * Each module is the original mod's main class; WurmHelper creates it and forwards the mod loader's
 * configure/preInit/init calls, the same calls the loader would make if the mod was installed on its own.
 * <p>
 * A module can be switched off with "module.&lt;id&gt;=false" in WurmHelper.properties. Its own settings
 * are read from mods/WurmHelper/&lt;id&gt;.properties. A module that is still installed as a separate mod
 * (its mods/&lt;name&gt;.properties exists and the jar(s) named by its "classpath" entry are present in
 * mods/) is skipped, so its hooks are not applied twice. A leftover .properties whose jar was deleted
 * does not count as installed.
 */
public final class ModuleManager {
    private static final Logger logger = Logger.getLogger("WurmHelper");
    static final File MODS_DIR = new File("mods");
    static final File CONFIG_DIR = new File(MODS_DIR, "WurmHelper");

    private static final File SKLOGRAPHICS_JAR = new File(new File(MODS_DIR, "skloGraphics"), "SkloGraphics.jar");
    private static final List<String> EARLY_INIT = Arrays.asList("uiscale", "sklographics");

    public enum State { DISABLED, SEPARATELY_INSTALLED, FAILED, LOADED }

    public static final class Module {
        public final String id;
        public final String name;
        public final String description;
        final String className;
        // file names (without .properties) the mod used when installed on its own
        final List<String> standaloneNames;
        // console commands with their arguments, shown by "modules" and "info"
        List<String> commands = new ArrayList<>();
        // the module's settings as read from mods/WurmHelper/<id>.properties (empty until configure)
        Properties settings = new Properties();
        Object instance;
        State state;
        String problem;

        Module(String id, String name, String description, String className, String... standaloneNames) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.className = className;
            this.standaloneNames = Arrays.asList(standaloneNames);
        }

        public State getState() {
            return state;
        }

        public String getProblem() {
            return problem;
        }

        public List<String> getCommands() {
            return commands;
        }

        Module withCommands(String... commands) {
            this.commands = Arrays.asList(commands);
            return this;
        }
    }

    // UI Scale comes first, then SkloGraphics: their inits rewrite game classes and skip any class that is
    // already loaded, so they must run before the other mods (and WurmHelper) make the game load them
    private final List<Module> modules = Arrays.asList(
            new Module("uiscale", "UI Scale", "Scales the whole interface for high-resolution screens",
                    "uiscale.UiScaleMod", "uiscale")
                    .withCommands("uifade [on|off|status] - fade chat and idle windows (no argument toggles)"),
            new Module("sklographics", "SkloGraphics", "Graphics overhaul: shadows, water, sky, trees and post-processing (settings: quality preset)",
                    "com.sklotopolis.mod.client.graphics.SkloGraphics", "skloGraphics"),
            new Module("archeogroup", "Archeology Grouping", "Groups archaeology fragments in the inventory",
                    "net.bdew.wurm.archeogroup.ArcheoGroupMod", "archeogroup"),
            new Module("compass", "Improved Compass", "Improved compass on the HUD",
                    "net.bdew.wurm.compass.CompassMod", "compass"),
            new Module("esp", "ESP", "Highlights players, creatures, items and tiles",
                    "net.encode.wurmesp.WurmEspMod", "wurmesp", "WurmEsp", "esp")
                    .withCommands("esp {players|mobs|animals|specials|items|uniques|conditioned|xray|tilescloseby|tilesnotrideable|tilesflower|deedsize} - switch one on/off",
                            "esp search {h|m|hm} <name> | esp search off - outline what matches the name",
                            "esp planner ... - tile planner (\"esp planner\" lists its forms)",
                            "esp reload - re-read esp.properties"),
            new Module("ezbulk", "EZBulk", "Fast bulk container transfers without the quantity dialog (CTRL/SHIFT while dragging)",
                    "net.roselyndsshadow.ezbulk.EZBulk", "ezbulk")
                    .withCommands("ezbulk - show the settings", "ezbulk_reload - re-read ezbulk.properties",
                            "ezbulk_debug - log file on/off", "ezbulk_stop - stop a transfer (also ezbulk_cancel)"),
            new Module("fishbuddy", "Fish Buddy", "Fishing helper window",
                    "net.bdew.wurm.fishbuddy.FishBuddy", "fishbuddy"),
            new Module("freecam", "Freecam", "Free camera",
                    "freecammod.FreecamMod", "freecam", "freecammod", "FreecamMod")
                    .withCommands("togglefreecam - free camera on/off",
                            "lockcam {x|y|z|rotx|roty|all} - while the free camera is on (also unlockcam, setcam, dumpcam, qscam, qlcam)"),
            new Module("improvedimprove", "Improved Improve", "Improve actions use the right tool from the toolbelt",
                    "org.gotti.wurmonline.clientmods.improvedImprove.ImprovedImprove", "improvedimprove", "ImprovedImprove"),
            new Module("livemap", "Live HUD Map", "Live map window on the HUD",
                    "org.gotti.wurmonline.clientmods.livehudmap.LiveHudMapMod", "livemap", "livehudmap")
                    .withCommands("toggle livemap - open/close the map window",
                            "livemap zoom {in|out} - zoom the map",
                            "livemap view {flat|3d|topo} - style of the surface map"),
            new Module("skilltrack", "Skill Gain Tracker", "Skill gain tracker window",
                    "net.bdew.wurm.skilltrack.SkillTrackMod", "skilltrack")
                    .withCommands("toggle_gain_tracker - open/close the tracker window"),
            new Module("timelock", "Time Lock", "Locks the time of day shown by the client",
                    "net.bdew.wurm.timelock.TimeLockMod", "timelock")
                    .withCommands("timelock {HH[:MM]|off} - lock the shown time of day, or unlock it"),
            new Module("toolbelt", "Max Toolbelt", "Unlocks all toolbelt slots",
                    "net.bdew.wurm.toolbelt.ToolbeltMod", "toolbelt"),
            new Module("tooltips", "Better Tooltips", "Extra information in tooltips",
                    "net.bdew.wurm.tooltip.TooltipMod", "tooltips"),
            new Module("rendertweaks", "Render Tweaks", "Hide grass and trees, change the weather",
                    "org.tmarchuk.wurmunlimited.client.rendertweaks.ClientRenderTweaksMod", "rendertweaks", "ClientRenderTweaks")
                    .withCommands("toggleGrass - hide/show grass", "toggleTrees - hide/show trees",
                            "weather - open the weather controls")
    );

    public List<Module> getModules() {
        return modules;
    }

    /**
     * Create the enabled modules and pass each its settings. Called from WurmHelper.configure
     */
    public void configure(Properties wurmHelperProperties) {
        for (Module module : modules) {
            if (!Boolean.parseBoolean(wurmHelperProperties.getProperty("module." + module.id, "true").trim())) {
                module.state = State.DISABLED;
                continue;
            }
            String standalone = findStandaloneInstall(module);
            if (standalone != null) {
                module.state = State.SEPARATELY_INSTALLED;
                module.problem = "mods/" + standalone + ".properties is installed. Remove the separate mod to use the built-in one";
                logger.warning("[WurmHelper] Module " + module.id + " skipped: " + module.problem);
                continue;
            }
            if (module.id.equals("sklographics") && !SKLOGRAPHICS_JAR.isFile()) {
                // it adds this jar to the game as a resource pack and crashes the client at startup without it
                fail(module, "configure", new IOException(SKLOGRAPHICS_JAR.getPath() + " is missing, install WurmHelper.zip again"));
                continue;
            }
            try {
                module.instance = Class.forName(module.className).getDeclaredConstructor().newInstance();
                Properties settings = loadModuleConfig(module);
                // a copy for WurmHelper's own use (the SkloGraphics prompt options) before the module sees it
                module.settings = (Properties) settings.clone();
                if (module.instance instanceof Configurable)
                    ((Configurable) module.instance).configure(withOverrides(module, settings));
                module.state = State.LOADED;
            } catch (Throwable t) {
                fail(module, "configure", t);
            }
        }
    }

    public void preInit() {
        for (Module module : modules) {
            if (module.state != State.LOADED || !(module.instance instanceof PreInitable))
                continue;
            try {
                ((PreInitable) module.instance).preInit();
            } catch (Throwable t) {
                fail(module, "preInit", t);
            }
        }
        for (Module module : modules) {
            if (module.id.equals("sklographics") && module.state == State.LOADED) {
                try {
                    SkloKeys.install(module.settings);
                } catch (Throwable t) {
                    logger.log(Level.WARNING, "[WurmHelper] SkloGraphics prompts keep E and R", t);
                }
            }
        }
    }

    /**
     * Init the modules that must run before WurmHelper's own init (UI Scale). Called first in WurmHelper.init
     */
    public void initEarly() {
        init(true);
    }

    /**
     * Init the remaining modules. Called last in WurmHelper.init
     */
    public void init() {
        init(false);
    }

    private void init(boolean early) {
        for (Module module : modules) {
            if (module.state != State.LOADED || !(module.instance instanceof Initable))
                continue;
            if (early != EARLY_INIT.contains(module.id))
                continue;
            try {
                ((Initable) module.instance).init();
            } catch (Throwable t) {
                fail(module, "init", t);
            }
        }
    }

    private static Properties withOverrides(Module module, Properties properties) {
        // the built-in copy cannot replace its own jar, so SkloGraphics' updater stays off
        if (module.id.equals("sklographics"))
            properties.setProperty("autoUpdate", "false");
        return properties;
    }

    private void fail(Module module, String phase, Throwable t) {
        module.state = State.FAILED;
        module.problem = phase + " failed: " + t;
        logger.log(Level.SEVERE, "[WurmHelper] Module " + module.id + " " + phase + " failed", t);
        Utils.consolePrint("WurmHelper: module %s failed (%s), see the client log", module.name, module.problem);
    }

    private static String findStandaloneInstall(Module module) {
        for (String name : module.standaloneNames) {
            File propFile = new File(MODS_DIR, name + ".properties");
            if (!propFile.isFile())
                continue;
            // the mod loader loads a mod from its .properties, which names the jar(s) in "classpath";
            // a leftover .properties whose jar was deleted loads nothing
            Properties properties = new Properties();
            try (InputStream in = new FileInputStream(propFile)) {
                properties.load(in);
            } catch (IOException e) {
                logger.log(Level.WARNING, "[WurmHelper] Cannot read " + propFile + ", ignoring it", e);
                continue;
            }
            String classpath = properties.getProperty("classpath");
            if (classpath == null || classpath.trim().isEmpty()) {
                logger.fine("[WurmHelper] " + propFile + " names no classpath, treating the mod as not installed");
                continue;
            }
            boolean jarMissing = false;
            for (String jar : classpath.split(",")) {
                jar = jar.trim();
                // the loader resolves the classpath inside mods/<name>/ (mods/<name>.properties + mods/<name>/<jar>)
                if (!jar.isEmpty() && !new File(new File(MODS_DIR, name), jar).isFile() && !new File(MODS_DIR, jar).isFile()) {
                    logger.fine("[WurmHelper] " + propFile + " references mods/" + jar + " which is missing, treating the mod as not installed");
                    jarMissing = true;
                }
            }
            if (!jarMissing)
                return name;
        }
        return null;
    }

    private static Properties loadModuleConfig(Module module) throws IOException {
        Properties properties = new Properties();
        File file = new File(CONFIG_DIR, module.id + ".properties");
        String source;
        if (!file.isFile()) {
            // first run: write the bundled defaults so the settings can be edited (an update never overwrites them)
            byte[] bundled = readBundledDefaults(module);
            if (bundled != null) {
                try {
                    CONFIG_DIR.mkdirs();
                    java.nio.file.Files.write(file.toPath(), bundled);
                } catch (IOException e) {
                    logger.log(Level.WARNING, "[WurmHelper] Cannot write the default settings " + file, e);
                }
                // read-only install folder: use the bundled defaults directly
                try (InputStream in = new java.io.ByteArrayInputStream(bundled)) {
                    properties.load(in);
                }
                source = file.isFile() ? "bundled defaults, written to " + file : "bundled defaults (" + file + " not writable)";
            } else {
                source = "NOTHING: no " + file + " and no bundled defaults found";
                logger.warning("[WurmHelper] " + module.id + ": " + source);
            }
        } else {
            try (InputStream in = new FileInputStream(file)) {
                properties.load(in);
            }
            source = file.getPath();
        }
        logger.info("[WurmHelper] Module " + module.id + " settings from " + source + " (" + properties.size() + " entries)");
        return properties;
    }

    /** The module's default settings from WurmHelper.jar: the class loader first, then the jar itself. */
    private static byte[] readBundledDefaults(Module module) {
        String name = "default-config/" + module.id + ".properties";
        try (InputStream in = ModuleManager.class.getResourceAsStream("/" + name)) {
            if (in != null)
                return readAll(in);
        } catch (IOException e) {
            logger.log(Level.WARNING, "[WurmHelper] Cannot read bundled " + name, e);
        }
        // the mod loader's class loader does not serve resources and gives its classes no code source,
        // so open the jar the loader named in WurmHelper.properties ("classpath=WurmHelper.jar", in mods/WurmHelper/)
        List<File> jars = new ArrayList<>();
        try {
            java.security.CodeSource source = ModuleManager.class.getProtectionDomain().getCodeSource();
            if (source != null)
                jars.add(new File(source.getLocation().toURI()));
        } catch (Exception ignored) {
            // fall through to the known location
        }
        jars.add(new File(CONFIG_DIR, "WurmHelper.jar"));
        for (File jarFile : jars) {
            if (!jarFile.isFile())
                continue;
            try (java.util.zip.ZipFile jar = new java.util.zip.ZipFile(jarFile)) {
                java.util.zip.ZipEntry entry = jar.getEntry(name);
                if (entry != null) {
                    try (InputStream in = jar.getInputStream(entry)) {
                        return readAll(in);
                    }
                }
            } catch (Exception e) {
                logger.log(Level.WARNING, "[WurmHelper] Cannot read " + name + " from " + jarFile, e);
            }
        }
        return null;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[16384];
        for (int n; (n = in.read(buffer)) > 0; )
            out.write(buffer, 0, n);
        return out.toByteArray();
    }

    /**
     * Lines for the "modules" console command
     */
    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (Module module : modules) {
            String state;
            if (module.state == null)
                state = "not loaded";
            else switch (module.state) {
                case LOADED: state = "on"; break;
                case DISABLED: state = "off (module." + module.id + "=false)"; break;
                default: state = module.state.name().toLowerCase().replace('_', ' ') + " - " + module.problem;
            }
            lines.add(String.format("  %s (%s) [%s] - %s", module.name, module.id, state, module.description));
            for (String command : module.commands)
                lines.add("      " + command);
        }
        lines.add("Commands ignore case, '-', '_' and spaces: toggle_gain_tracker, toggleGainTracker and toggle gain tracker are the same.");
        return lines;
    }

    /** One line per module command, for the list the "info" command prints. */
    public List<String> commandLines() {
        List<String> lines = new ArrayList<>();
        for (Module module : modules)
            for (String command : module.commands)
                lines.add("  " + command + "  [" + module.id + (module.state == State.LOADED ? "" : ", not on") + "]");
        return lines;
    }

    /**
     * The commands of the module that has {@code typed} as its id or as one of its commands (any spelling),
     * or null. "info esp", "info livemap" and "info toggle_gain_tracker" use it.
     */
    public List<String> commandHelp(String typed) {
        return commandHelp(modules, typed);
    }

    static List<String> commandHelp(List<Module> modules, String typed) {
        for (Module module : modules) {
            if (module.commands.isEmpty())
                continue;
            if (Conventions.sameCommand(typed, module.id))
                return module.commands;
            for (String command : module.commands)
                if (Conventions.sameCommand(typed, commandName(command)))
                    return module.commands;
        }
        return null;
    }

    /** The command word(s) at the start of a command line, before its arguments and its " - " description. */
    static String commandName(String commandLine) {
        String s = commandLine;
        int dash = s.indexOf(" - ");
        if (dash >= 0)
            s = s.substring(0, dash);
        StringBuilder name = new StringBuilder();
        for (String word : Conventions.words(s)) {
            char c = word.charAt(0);
            if (c == '{' || c == '[' || c == '<' || c == '(' || c == '|' || word.equals("..."))
                break;
            if (name.length() > 0)
                name.append(' ');
            name.append(word);
        }
        return name.toString();
    }
}
