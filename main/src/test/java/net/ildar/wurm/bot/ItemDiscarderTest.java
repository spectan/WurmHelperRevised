package net.ildar.wurm.bot;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class ItemDiscarderTest {
    @Test
    public void noArgumentsOnlyShowsTheState() {
        ItemDiscarder.Command command = ItemDiscarder.parse(null);
        assertEquals(ItemDiscarder.Action.SHOW, command.action);
        assertNull(command.name);
        assertEquals(ItemDiscarder.Action.SHOW, ItemDiscarder.parse(new String[0]).action);
        assertEquals(ItemDiscarder.Action.SHOW, ItemDiscarder.parse(new String[]{" "}).action);
    }

    @Test
    public void onAndOffAreExplicit() {
        ItemDiscarder.Command on = ItemDiscarder.parse(new String[]{"on"});
        assertEquals(ItemDiscarder.Action.ON, on.action);
        assertNull(on.name);
        ItemDiscarder.Command off = ItemDiscarder.parse(new String[]{"OFF"});
        assertEquals(ItemDiscarder.Action.OFF, off.action);
        assertNull(off.name);
    }

    @Test
    public void onWithANameSetsTheName() {
        ItemDiscarder.Command command = ItemDiscarder.parse(new String[]{"on", "rock", "shards"});
        assertEquals(ItemDiscarder.Action.ON, command.action);
        assertEquals("rock shards", command.name);
    }

    @Test
    public void aBareNameTurnsItOnLikeBefore() {
        ItemDiscarder.Command command = ItemDiscarder.parse(new String[]{"sand"});
        assertEquals(ItemDiscarder.Action.ON, command.action);
        assertEquals("sand", command.name);
        ItemDiscarder.Command twoWords = ItemDiscarder.parse(new String[]{"marble", "shards"});
        assertEquals("marble shards", twoWords.name);
    }

    @Test
    public void reportsAreRateLimited() {
        ItemDiscarder.Tally tally = new ItemDiscarder.Tally();
        assertEquals("Destroyed 3 x dirt", tally.record(3, "dirt", 1000));
        assertNull(tally.record(2, "dirt", 2000));
        assertNull(tally.record(1, "dirt", 1000 + ItemDiscarder.REPORT_INTERVAL_MS - 1));
        assertEquals("Destroyed 4 x dirt (7 in total)", tally.record(1, "dirt", 1000 + ItemDiscarder.REPORT_INTERVAL_MS));
        assertNull(tally.flush("dirt"));
    }

    @Test
    public void nothingDestroyedNothingReported() {
        ItemDiscarder.Tally tally = new ItemDiscarder.Tally();
        assertNull(tally.record(0, "dirt", 1000));
        assertNull(tally.flush("dirt"));
    }

    @Test
    public void flushReportsWhatIsPending() {
        ItemDiscarder.Tally tally = new ItemDiscarder.Tally();
        tally.record(5, "dirt", 0);
        tally.record(2, "dirt", 10);
        assertEquals("Destroyed 2 x dirt (7 in total)", tally.flush("dirt"));
        assertNull(tally.flush("dirt"));
    }
}
