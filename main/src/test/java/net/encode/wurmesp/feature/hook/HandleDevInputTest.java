package net.encode.wurmesp.feature.hook;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The words the esp command takes. */
public class HandleDevInputTest {
    @Test
    public void everyCheckboxOfTheEspWindowHasAWord() {
        // Players, Aggro Mobs, Animals, Specials, Items, Flower Tiles, Uniques, Conditioned, Xray, Tiles, Rideable Tiles, Deed
        for (String word : new String[]{"players", "mobs", "animals", "specials", "items", "tilesflower", "uniques",
                "conditioned", "xray", "tilescloseby", "tilesnotrideable", "deedsize"})
            assertEquals(word, HandleDevInput.toggleName(word));
    }

    @Test
    public void otherSpellingsAndTheConfigNamesWork() {
        assertEquals("tilesnotrideable", HandleDevInput.toggleName("tilesclosebynotrideable"));
        assertEquals("tilesnotrideable", HandleDevInput.toggleName("rideable"));
        assertEquals("tilesflower", HandleDevInput.toggleName("Tiles_Flower"));
        assertEquals("tilesflower", HandleDevInput.toggleName("flowers"));
        assertEquals("animals", HandleDevInput.toggleName("ANIMALS"));
        assertEquals("items", HandleDevInput.toggleName("item"));
        assertEquals("conditioned", HandleDevInput.toggleName("champions"));
        assertNull(HandleDevInput.toggleName("search"));
        assertNull(HandleDevInput.toggleName("reload"));
        assertNull(HandleDevInput.toggleName("nonsense"));
    }

    @Test
    public void conditionedIsNotCalledChampions() {
        assertEquals("conditioned creatures", HandleDevInput.label("conditioned"));
    }

    @Test
    public void theUsageNamesEverySubcommand() {
        StringBuilder all = new StringBuilder();
        for (String line : HandleDevInput.usage())
            all.append(line).append('\n');
        for (String word : new String[]{"players", "animals", "items", "tilesflower", "tilesnotrideable", "search",
                "planner", "reload"})
            assertTrue("usage lacks " + word, all.indexOf(word) >= 0);
    }
}
