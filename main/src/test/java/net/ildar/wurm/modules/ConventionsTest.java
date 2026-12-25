package net.ildar.wurm.modules;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;

import org.junit.Test;

public class ConventionsTest {
    private static final float EPS = 1e-4f;

    @Test
    public void commandsMatchIgnoringCaseDashesUnderscoresAndSpaces() {
        assertEquals("togglegaintracker", Conventions.normalize("toggle_gain_tracker"));
        assertTrue(Conventions.sameCommand("toggleGainTracker", "toggle_gain_tracker"));
        assertTrue(Conventions.sameCommand("toggle gain tracker", "toggle_gain_tracker"));
        assertTrue(Conventions.sameCommand("Toggle-Gain-Tracker", "toggle_gain_tracker"));
        assertTrue(Conventions.sameCommand("TOGGLEFREECAM", "togglefreecam"));
        assertTrue(Conventions.sameCommand("/ezbulk_reload", "ezbulk_reload"));
        assertTrue(Conventions.sameCommand("ezbulkreload", "ezbulk_reload"));
    }

    @Test
    public void otherCommandsDoNotMatch() {
        assertFalse(Conventions.sameCommand("togglefreecams", "togglefreecam"));
        assertFalse(Conventions.sameCommand("esp", "espx"));
        assertFalse(Conventions.sameCommand("", "esp"));
        assertFalse(Conventions.sameCommand(null, "esp"));
        assertFalse(Conventions.sameCommand("  ", ""));
    }

    @Test
    public void multiWordCommandsMatchWrittenAsOneOrSeveralWords() {
        String[] w = Conventions.words("toggle livemap");
        assertEquals(2, Conventions.matchWords(w, 0, "toggle livemap"));
        assertEquals(1, Conventions.matchWords(Conventions.words("toggle_livemap"), 0, "toggle livemap"));
        assertEquals(1, Conventions.matchWords(Conventions.words("ToggleLiveMap"), 0, "toggle livemap"));
        assertEquals(3, Conventions.matchWords(Conventions.words("toggle live map"), 0, "toggle livemap"));
        assertEquals(0, Conventions.matchWords(Conventions.words("toggle inventory"), 0, "toggle livemap"));
        assertEquals(0, Conventions.matchWords(Conventions.words("toggle"), 0, "toggle livemap"));
    }

    @Test
    public void argsAfterTheCommand() {
        assertArrayEquals(new String[]{"zoom", "in"}, Conventions.argsAfter("livemap zoom in", "livemap"));
        assertArrayEquals(new String[]{"zoom", "in"}, Conventions.argsAfter("  Live_Map   zoom in ", "livemap"));
        assertArrayEquals(new String[0], Conventions.argsAfter("livemap", "livemap"));
        assertNull(Conventions.argsAfter("livemapzoom in", "livemap"));
        assertNull(Conventions.argsAfter("weatherman", "weather"));
        assertNull(Conventions.argsAfter(null, "weather"));
    }

    @Test
    public void resolvePrefersTheExactNameThenAnotherSpelling() {
        List<String> names = Arrays.asList("hidemount", "showcoords", "info");
        assertEquals("hidemount", Conventions.resolve("hide_mount", names));
        assertEquals("showcoords", Conventions.resolve("Show-Coords", names));
        assertEquals("info", Conventions.resolve("INFO", names));
        assertNull(Conventions.resolve("hidemounts", names));
        assertNull(Conventions.resolve("", names));
    }

    @Test
    public void renamedPropertiesAreReadUnderTheOldAndTheNewName() {
        Properties old = new Properties();
        old.setProperty("conditionedcolorsallways", "true");
        assertEquals("true", Conventions.property(old, "conditionedColorsAlways", "conditionedcolorsallways"));

        Properties both = new Properties();
        both.setProperty("conditionedcolorsallways", "true");
        both.setProperty("conditionedColorsAlways", "false");
        assertEquals("the new name wins", "false",
                Conventions.property(both, "conditionedColorsAlways", "conditionedcolorsallways"));

        Properties blankNew = new Properties();
        blankNew.setProperty("conditionedColorsAlways", "  ");
        blankNew.setProperty("conditionedcolorsallways", "true");
        assertEquals("true", Conventions.property(blankNew, "conditionedColorsAlways", "conditionedcolorsallways"));

        assertNull(Conventions.property(new Properties(), "a", "b"));
        assertEquals("x", Conventions.propertyOr(new Properties(), "x", "a", "b"));
    }

    @Test
    public void switchesReadTrueFalseOnOffYesNo() {
        assertTrue(Conventions.parseSwitch("on", false));
        assertTrue(Conventions.parseSwitch("TRUE", false));
        assertTrue(Conventions.parseSwitch(" yes ", false));
        assertTrue(Conventions.parseSwitch("1", false));
        assertFalse(Conventions.parseSwitch("off", true));
        assertFalse(Conventions.parseSwitch("False", true));
        assertTrue("default for nonsense", Conventions.parseSwitch("maybe", true));
        assertFalse(Conventions.parseSwitch(null, false));
    }

    @Test
    public void coloursAreReadAs0To255IntegersOr0To1Decimals() {
        assertArrayEquals(new float[]{1.0f, 128 / 255.0f, 0.0f}, Conventions.parseColor("255,128,0", false), EPS);
        assertArrayEquals(new float[]{1.0f, 128 / 255.0f, 0.0f}, Conventions.parseColor("255,128,0", true), EPS);
        assertArrayEquals(new float[]{0.5f, 1.0f, 1.0f}, Conventions.parseColor("0.5,1.0,1.0", true), EPS);
        assertArrayEquals(new float[]{0.5f, 1.0f, 1.0f}, Conventions.parseColor("0.5,1.0,1.0", false), EPS);
        assertArrayEquals(new float[]{1.0f, 0.5f, 0.0f}, Conventions.parseColor(" 1.0 , 0.5 , 0 ", false), EPS);
    }

    @Test
    public void anAmbiguousColourKeepsTheScaleTheSettingAlwaysUsed() {
        // "1,0,0": red for a 0-1 setting (ConsoleMsgColor), almost black for a 0-255 one (esp colours)
        assertArrayEquals(new float[]{1.0f, 0.0f, 0.0f}, Conventions.parseColor("1,0,0", true), EPS);
        assertArrayEquals(new float[]{1 / 255.0f, 0.0f, 0.0f}, Conventions.parseColor("1,0,0", false), EPS);
    }

    @Test
    public void colourAlphaAndBadColours() {
        assertArrayEquals(new float[]{1.0f, 0.0f, 0.0f, 0.5f}, Conventions.parseColor("1.0,0,0,0.5", true), EPS);
        assertArrayEquals(new float[]{1.0f, 0.0f, 0.0f}, Conventions.parseColor("1.0,0,0,0.5", true, null), EPS);
        assertArrayEquals("over 255 is clamped", new float[]{1.0f, 1.0f, 1.0f}, Conventions.parseColor("300,255,255", false), EPS);
        assertNull(Conventions.parseColor("255,128", false));
        assertNull(Conventions.parseColor("red", false));
        assertNull(Conventions.parseColor("255,-1,0", false));
        assertNull(Conventions.parseColor("", false));
        assertNull(Conventions.parseColor(null, false));
        float[] fallback = {0.1f, 0.2f, 0.3f};
        assertArrayEquals(fallback, Conventions.parseColor("nonsense", false, fallback), EPS);
    }
}
