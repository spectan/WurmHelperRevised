package net.ildar.wurm.bot;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AreaAssistantTest {
    private static final long PLAIN_WALK = (long) (4000f / (0.08f * 24f));

    @Test
    public void plainWalkingSpeedTakesAboutTwoSecondsATile() {
        assertEquals(2083L, PLAIN_WALK);
        assertEquals(PLAIN_WALK, AreaAssistant.tileMillisFor(1f));
    }

    @Test
    public void fasterModifierTakesLess() {
        assertEquals((long) (4000f / (0.08f * 24f * 1.5f)), AreaAssistant.tileMillisFor(1.5f));
    }

    @Test
    public void resultIsClampedToOneToSixSeconds() {
        assertEquals(6000L, AreaAssistant.tileMillisFor(0.2f));
        assertEquals(1000L, AreaAssistant.tileMillisFor(5f));
    }

    @Test
    public void oddModifierFallsBackToPlainWalking() {
        assertEquals(PLAIN_WALK, AreaAssistant.tileMillisFor(0f));
        assertEquals(PLAIN_WALK, AreaAssistant.tileMillisFor(-1f));
        assertEquals(PLAIN_WALK, AreaAssistant.tileMillisFor(Float.NaN));
        assertEquals(PLAIN_WALK, AreaAssistant.tileMillisFor(0.01f));
    }
}
