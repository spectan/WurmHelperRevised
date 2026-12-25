package net.encode.wurmesp.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Properties;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import net.encode.wurmesp.Unit;
import net.encode.wurmesp.WurmEspMod;

/** Renamed settings, both colour formats and the tile colours of esp.properties. */
public class EspConfigConventionsTest {
    private static final float EPS = 1e-3f;
    private boolean conditionedAlways, championAlways;
    private float[] flat, slope, notRideable, flower, highlight, players;
    private float alpha;

    @Before
    public void setUp() {
        conditionedAlways = WurmEspMod.conditionedcolorsallways;
        championAlways = WurmEspMod.championmcoloralways;
        flat = WurmEspMod.colorTileFlat;
        slope = WurmEspMod.colorTileSlope;
        notRideable = WurmEspMod.colorTileNotRideable;
        flower = WurmEspMod.colorTileFlower;
        highlight = WurmEspMod.colorTileHighlight;
        alpha = WurmEspMod.tileAlpha;
        players = Unit.colorPlayers;
    }

    @After
    public void tearDown() {
        WurmEspMod.conditionedcolorsallways = conditionedAlways;
        WurmEspMod.championmcoloralways = championAlways;
        WurmEspMod.colorTileFlat = flat;
        WurmEspMod.colorTileSlope = slope;
        WurmEspMod.colorTileNotRideable = notRideable;
        WurmEspMod.colorTileFlower = flower;
        WurmEspMod.colorTileHighlight = highlight;
        WurmEspMod.tileAlpha = alpha;
        Unit.colorPlayers = players;
    }

    @Test
    public void theOldMisspelledNamesAreStillRead() {
        Properties old = new Properties();
        old.setProperty("conditionedcolorsallways", "true");
        old.setProperty("championmcoloralways", "false");
        WurmEspMod.conditionedcolorsallways = false;
        WurmEspMod.championmcoloralways = true;
        ConfigUtils.DoConfig(old);
        assertTrue(WurmEspMod.conditionedcolorsallways);
        assertFalse(WurmEspMod.championmcoloralways);
    }

    @Test
    public void theNewNamesAreReadAndWinOverTheOldOnes() {
        Properties both = new Properties();
        both.setProperty("conditionedcolorsallways", "false");
        both.setProperty("conditionedColorsAlways", "true");
        both.setProperty("championColorAlways", "false");
        WurmEspMod.conditionedcolorsallways = false;
        WurmEspMod.championmcoloralways = true;
        ConfigUtils.DoConfig(both);
        assertTrue(WurmEspMod.conditionedcolorsallways);
        assertFalse(WurmEspMod.championmcoloralways);
    }

    @Test
    public void theFileIsSavedUnderTheNewNames() {
        Properties saved = ConfigUtils.toProperties();
        assertTrue(saved.containsKey("conditionedColorsAlways"));
        assertTrue(saved.containsKey("championColorAlways"));
        assertFalse(saved.containsKey("conditionedcolorsallways"));
        for (String key : new String[]{"colorTileFlat", "colorTileSlope", "colorTileNotRideable", "colorTileFlower",
                "colorTileHighlight", "tileAlpha"})
            assertTrue("missing " + key, saved.containsKey(key));
    }

    @Test
    public void aFileFromBeforeTheTileColoursKeepsTheDefaults() {
        float[] defaultFlat = WurmEspMod.colorTileFlat;
        float defaultAlpha = WurmEspMod.tileAlpha;
        ConfigUtils.DoConfig(new Properties());
        assertArrayEquals(defaultFlat, WurmEspMod.colorTileFlat, EPS);
        assertEquals(defaultAlpha, WurmEspMod.tileAlpha, EPS);
    }

    @Test
    public void tileColoursAndAlphaAreRead() {
        Properties p = new Properties();
        p.setProperty("colorTileFlat", "0,0,255");
        p.setProperty("colorTileSlope", "1.0,0.5,0");
        p.setProperty("colorTileNotRideable", "not a colour");
        p.setProperty("tileAlpha", "0.8");
        float[] notRideableBefore = WurmEspMod.colorTileNotRideable;
        ConfigUtils.DoConfig(p);
        assertArrayEquals(new float[]{0, 0, 1}, WurmEspMod.colorTileFlat, EPS);
        assertArrayEquals(new float[]{1, 0.5f, 0}, WurmEspMod.colorTileSlope, EPS);
        assertArrayEquals("a bad value keeps the colour", notRideableBefore, WurmEspMod.colorTileNotRideable, EPS);
        assertEquals(0.8f, WurmEspMod.tileAlpha, EPS);
    }

    @Test
    public void tileColoursSurviveASaveAndLoad() {
        WurmEspMod.colorTileFlower = new float[]{0.2f, 0.4f, 0.6f};
        WurmEspMod.tileAlpha = 0.3f;
        Properties saved = ConfigUtils.toProperties();
        WurmEspMod.colorTileFlower = new float[]{1, 1, 1};
        WurmEspMod.tileAlpha = 1.0f;
        ConfigUtils.DoConfig(saved);
        assertArrayEquals(new float[]{0.2f, 0.4f, 0.6f}, WurmEspMod.colorTileFlower, 0.01f);
        assertEquals(0.3f, WurmEspMod.tileAlpha, EPS);
    }

    @Test
    public void creatureColoursAcceptBothFormats() {
        assertArrayEquals(new float[]{1.0f, 0.0f, 0.0f}, ConfigUtils.colorStringToFloatA("255,0,0"), EPS);
        assertArrayEquals(new float[]{1.0f, 0.5f, 0.0f}, ConfigUtils.colorStringToFloatA("1.0,0.5,0.0"), EPS);
        assertArrayEquals("bad colour: white", new float[]{1, 1, 1}, ConfigUtils.colorStringToFloatA("oops"), EPS);
        Properties p = new Properties();
        p.setProperty("colorPlayers", "0.0,0.5,1.0");
        ConfigUtils.DoConfig(p);
        assertArrayEquals(new float[]{0.0f, 0.5f, 1.0f}, Unit.colorPlayers, EPS);
    }
}
