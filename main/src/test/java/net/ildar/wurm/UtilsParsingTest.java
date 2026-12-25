package net.ildar.wurm;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class UtilsParsingTest {
    @Test
    public void plainNumberIsMilliseconds() {
        assertEquals(500, Utils.parseDuration("500"));
        assertEquals(1500000, Utils.parseDuration("1500000"));
        assertEquals(250, Utils.parseDuration("250ms"));
    }

    @Test
    public void suffixesAreSecondsMinutesHours() {
        assertEquals(30_000, Utils.parseDuration("30s"));
        assertEquals(25 * 60_000, Utils.parseDuration("25m"));
        assertEquals(90_000, Utils.parseDuration("1.5m"));
        assertEquals(3_600_000, Utils.parseDuration("1h"));
        assertEquals(2_000, Utils.parseDuration(" 2S "));
    }

    @Test
    public void invalidDurationsAreRejected() {
        assertEquals(-1, Utils.parseDuration(null));
        assertEquals(-1, Utils.parseDuration(""));
        assertEquals(-1, Utils.parseDuration("s"));
        assertEquals(-1, Utils.parseDuration("-5"));
        assertEquals(-1, Utils.parseDuration("abc"));
        assertEquals(-1, Utils.parseDuration("5x"));
        assertEquals(-1, Utils.parseDuration("1e9"));
    }

    @Test
    public void durationsAreFormattedReadably() {
        assertEquals("500 ms", Utils.formatDuration(500));
        assertEquals("30 s", Utils.formatDuration(30_000));
        assertEquals("2.5 s", Utils.formatDuration(2_500));
        assertEquals("25 min", Utils.formatDuration(1_500_000));
        assertEquals("20 min 30 s", Utils.formatDuration(1_230_000));
        assertEquals("1 h 5 min", Utils.formatDuration(3_900_000));
    }

    @Test
    public void rgbParsing() {
        assertArrayEquals(new float[]{1f, 0.4f, 0.4f}, Utils.parseRgb("1.0,0.4,0.4"), 0.0001f);
        assertArrayEquals(new float[]{0f, 0.5f, 1f}, Utils.parseRgb(" 0, 0.5 , 1 "), 0.0001f);
        assertNull(Utils.parseRgb("1,1"));
        assertNull(Utils.parseRgb("255,0,0"));
        assertNull(Utils.parseRgb("a,b,c"));
        assertNull(Utils.parseRgb(null));
    }

    @Test
    public void sameItemNameIsExactIgnoringCaseAndPluralS() {
        assertTrue(Utils.sameItemName("rock shards", "rock shard"));
        assertTrue(Utils.sameItemName("rock shards", "Rock Shards"));
        assertTrue(Utils.sameItemName("dirt", " dirt "));
        assertFalse(Utils.sameItemName("rock shards", "shards"));
        assertFalse(Utils.sameItemName("marble shards", "rock shard"));
        assertFalse(Utils.sameItemName("pile of dirt", "dirt"));
        assertFalse(Utils.sameItemName("dirt", ""));
        assertFalse(Utils.sameItemName(null, "dirt"));
    }

    @Test
    public void alertsGetOnePrefix() {
        assertEquals("[!] Bot stopped", Utils.alertText("Bot stopped"));
        assertEquals("[!] Bot stopped", Utils.alertText("[!] Bot stopped"));
    }
}
