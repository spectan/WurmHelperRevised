package net.ildar.wurm;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UtilsItemNameTest {
    @Test
    public void exactNameMatchesIgnoringCaseAndSpaces() {
        assertTrue(Utils.baseNameIs("dirt", "dirt"));
        assertTrue(Utils.baseNameIs("Dirt ", " dirt"));
    }

    @Test
    public void piecesAndContainersDoNotMatch() {
        assertFalse(Utils.baseNameIs("pile of dirt", "dirt"));
        assertFalse(Utils.baseNameIs("dirt wall", "dirt"));
        assertFalse(Utils.baseNameIs(null, "dirt"));
    }
}
