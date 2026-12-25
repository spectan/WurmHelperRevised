package net.ildar.wurm.modules;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Test;

public class SkloKeysTest {
    @Test
    public void plainKeysStayAsTheyAre() {
        assertEquals("E", SkloKeys.abbreviate("E"));
        assertEquals("F", SkloKeys.abbreviate("f"));
        assertEquals("F12", SkloKeys.abbreviate("F12"));
        assertEquals("TAB", SkloKeys.abbreviate("Tab"));
    }

    @Test
    public void longKeyNamesAreAbbreviatedNotCut() {
        // the client names mouse buttons "Mouse<n>" (WurmConsole.normalizeKeyString)
        assertEquals("M4", SkloKeys.abbreviate("Mouse4"));
        assertEquals("M4", SkloKeys.abbreviate("MOUSE BUTTON 4"));
        assertEquals("NUM5", SkloKeys.abbreviate("Numpad5"));
        assertEquals("NUM5", SkloKeys.abbreviate("NUMPAD 5"));
        assertEquals("PGDN", SkloKeys.abbreviate("Page_down"));
        assertEquals("PGUP", SkloKeys.abbreviate("PAGE_UP"));
        assertEquals("ESC", SkloKeys.abbreviate("Escape"));
        assertEquals("NUM+", SkloKeys.abbreviate("Add"));
        assertEquals("LALT", SkloKeys.abbreviate("Lmenu"));
    }

    @Test
    public void modifiersAreKeptAndShortenedWhenTheLabelIsTooLong() {
        assertEquals("SHIFT+F", SkloKeys.abbreviate("Shift+F"));
        assertEquals("CTRL+M4", SkloKeys.abbreviate("Ctrl+Mouse4"));
        assertEquals("C+S+NUM5", SkloKeys.abbreviate("Ctrl+Shift+Numpad5"));
        assertEquals("ALT+PGDN", SkloKeys.abbreviate("Alt+Page_down"));
        assertEquals("C+A+PGDN", SkloKeys.abbreviate("Ctrl+Alt+Page_down"));
    }

    @Test
    public void labelsNeverExceedTheLimit() {
        for (String name : new String[]{"Ctrl+Shift+Alt+Scroll", "Somethingverylong", "Ctrl+Shift+Alt+Mouse12"})
            assertTrue(name, SkloKeys.abbreviate(name).length() <= SkloKeys.MAX_LABEL);
    }

    @Test
    public void anUnboundActionShowsAQuestionMark() {
        assertEquals("?", SkloKeys.abbreviate(null));
        assertEquals("?", SkloKeys.abbreviate(" "));
        assertEquals("?", SkloKeys.pickLabel(Collections.<String>emptyList()));
        assertEquals("?", SkloKeys.pickLabel(null));
    }

    @Test
    public void anActionBoundToSeveralKeysAlwaysShowsTheSameOne() {
        // fewest modifiers first, then the shortest label, then alphabetical - whatever order the map gives
        assertEquals("F", SkloKeys.pickLabel(Arrays.asList("Shift+E", "F", "Mouse4")));
        assertEquals("F", SkloKeys.pickLabel(Arrays.asList("Mouse4", "Shift+E", "F")));
        assertEquals("M4", SkloKeys.pickLabel(Arrays.asList("Numpad5", "Mouse4")));
        assertEquals("E", SkloKeys.pickLabel(Arrays.asList("F", "E")));
        assertEquals("E", SkloKeys.pickLabel(Arrays.asList("E", "F")));
        assertEquals("SHIFT+E", SkloKeys.pickLabel(Arrays.asList("Shift+E", null)));
    }

    @Test
    public void promptPositionDefaultsToBelowLeft() {
        SkloKeys.Position p = SkloKeys.parsePosition(null);
        assertTrue(p.moved);
        assertTrue(p.below);
        assertEquals(-1, p.side);
        assertEquals("below-left", p.toString());
        assertEquals("below-left", SkloKeys.parsePosition("").toString());
        assertEquals("below-left", SkloKeys.parsePosition(SkloKeys.DEFAULT_POSITION).toString());
    }

    @Test
    public void otherPromptPositions() {
        assertEquals("below-right", SkloKeys.parsePosition("Below_Right").toString());
        assertEquals("below", SkloKeys.parsePosition("below-centre").toString());
        assertEquals("above-left", SkloKeys.parsePosition("above left").toString());
        assertEquals("above", SkloKeys.parsePosition("above").toString());
        SkloKeys.Position original = SkloKeys.parsePosition("original");
        assertFalse(original.moved);
        assertEquals("original", original.toString());
        assertNull(SkloKeys.parsePosition("sideways"));
    }

    @Test
    public void promptOffset() {
        assertEquals(16, SkloKeys.parseOffset(null));
        assertEquals(16, SkloKeys.parseOffset("abc"));
        assertEquals(40, SkloKeys.parseOffset(" 40 "));
        assertEquals(0, SkloKeys.parseOffset("-5"));
        assertEquals(400, SkloKeys.parseOffset("9999"));
    }
}
