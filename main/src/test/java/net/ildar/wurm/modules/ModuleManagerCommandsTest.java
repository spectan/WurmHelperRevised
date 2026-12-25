package net.ildar.wurm.modules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

/** The module commands that "modules" and "info" list. */
public class ModuleManagerCommandsTest {
    private final ModuleManager manager = new ModuleManager();

    @Test
    public void commandNameIsTheWordsBeforeTheArguments() {
        assertEquals("toggle livemap", ModuleManager.commandName("toggle livemap - open/close the map window"));
        assertEquals("livemap zoom", ModuleManager.commandName("livemap zoom {in|out} - zoom the map"));
        assertEquals("timelock", ModuleManager.commandName("timelock {HH[:MM]|off} - lock"));
        assertEquals("uifade", ModuleManager.commandName("uifade [on|off|status] - fade"));
        assertEquals("esp planner", ModuleManager.commandName("esp planner ... - tile planner"));
        assertEquals("weather", ModuleManager.commandName("weather - open the weather controls"));
    }

    @Test
    public void everyModuleCommandOfTheReadmeIsListed() {
        StringBuilder all = new StringBuilder();
        for (String line : manager.commandLines())
            all.append(line).append('\n');
        for (String command : new String[]{"uifade", "esp ", "togglefreecam", "toggle livemap", "livemap zoom", "livemap view",
                "toggle_gain_tracker", "timelock", "weather", "toggleGrass", "toggleTrees", "ezbulk_reload", "ezbulk_debug",
                "ezbulk_stop"})
            assertTrue("missing " + command, all.indexOf(command) >= 0);
    }

    @Test
    public void infoFindsAModuleByIdOrByAnyOfItsCommandsInAnySpelling() {
        List<String> esp = manager.commandHelp("esp");
        assertNotNull(esp);
        assertTrue(esp.get(0).startsWith("esp "));
        assertNotNull(manager.commandHelp("livemap"));
        assertNotNull(manager.commandHelp("toggleGainTracker"));
        assertNotNull(manager.commandHelp("toggle_livemap"));
        assertNotNull(manager.commandHelp("TOGGLEFREECAM"));
        assertNotNull(manager.commandHelp("ezbulk-reload"));
        assertNull("a module without commands", manager.commandHelp("toolbelt"));
        assertNull(manager.commandHelp("nonsense"));
    }

    @Test
    public void modulesListsTheCommandsUnderEachModule() {
        List<String> lines = manager.describe();
        int esp = -1;
        for (int i = 0; i < lines.size(); i++)
            if (lines.get(i).contains("(esp)"))
                esp = i;
        assertTrue(esp >= 0);
        assertTrue(lines.get(esp + 1).trim().startsWith("esp {"));
        assertFalse(lines.get(lines.size() - 1).isEmpty());
    }
}
