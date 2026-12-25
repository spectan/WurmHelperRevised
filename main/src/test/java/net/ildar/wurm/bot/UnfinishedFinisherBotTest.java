package net.ildar.wurm.bot;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UnfinishedFinisherBotTest {
    @Test
    public void sameNameMatches() {
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("small nails", "small nails"));
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("rock shards", "rock shards"));
    }

    @Test
    public void pluralSOnEitherSideMatches() {
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("small nails", "small nail"));
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("small nail", "small nails"));
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("rock shards", "rock shard"));
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("rock shard", "rock shards"));
    }

    @Test
    public void caseIsIgnored() {
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("Small Nails", "small nails"));
        assertTrue(UnfinishedFinisherBot.ingredientNameMatches("small nails", "SMALL NAIL"));
    }

    @Test
    public void otherItemsDoNotMatch() {
        assertFalse(UnfinishedFinisherBot.ingredientNameMatches("nails", "small nails"));
        assertFalse(UnfinishedFinisherBot.ingredientNameMatches("large nails", "small nails"));
        assertFalse(UnfinishedFinisherBot.ingredientNameMatches("small nails", "nails"));
        assertFalse(UnfinishedFinisherBot.ingredientNameMatches("rock shards", "rock"));
        assertFalse(UnfinishedFinisherBot.ingredientNameMatches(null, "rock shards"));
    }
}
