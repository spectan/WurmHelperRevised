package net.ildar.wurm.bot;

import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class BotKeysTest {
    private enum TestKey implements Bot.InputKey {
        c("Clicks", "Set the clicks", "<clicks>"),
        an("Action Number", "Old key", "<n>", "num", "Old Full Name"),
        ss("Set Skill", "Set the skill", "<skill>", "skill");

        private final Bot.KeyInfo keyInfo;

        TestKey(String fullName, String description, String usage, String... aliases) {
            keyInfo = new Bot.KeyInfo(fullName, description, usage, aliases);
        }

        @Override
        public Bot.KeyInfo keyInfo() {
            return keyInfo;
        }
    }

    private static class TestBot extends Bot {
        final List<String> calls = new ArrayList<>();

        TestBot() {
            for (TestKey key : TestKey.values())
                registerInputHandler(key, input -> calls.add(key.name() + (input == null ? "" : " " + String.join(" ", input))));
        }

        @Override
        void work() {
        }
    }

    @Test
    public void keysResolveByNameAliasAndFullName() {
        TestBot bot = new TestBot();
        bot.handleInput(new String[]{"an", "5"});
        bot.handleInput(new String[]{"num", "6"});
        bot.handleInput(new String[]{"NUM"});
        bot.handleInput(new String[]{"action", "number", "7"});
        bot.handleInput(new String[]{"old", "full", "name", "8"});
        bot.handleInput(new String[]{"skill", "m"});
        assertEquals(Arrays.asList("an 5", "an 6", "an", "an 7", "an 8", "ss m"), bot.calls);
    }

    @Test
    public void aRealKeyNameWinsOverAnAlias() {
        TestBot bot = new TestBot();
        bot.handleInput(new String[]{"c", "3"});
        assertEquals(Arrays.asList("c 3"), bot.calls);
    }

    @Test
    public void staminaAcceptsFractionsAndPercentages() {
        assertEquals(0.9f, Bot.parseStaminaThreshold("0.9"), 0.0001f);
        assertEquals(0.9f, Bot.parseStaminaThreshold("90"), 0.0001f);
        assertEquals(1.5f, Bot.parseStaminaThreshold("1.5"), 0.0001f);
        assertEquals(1f, Bot.parseStaminaThreshold("100"), 0.0001f);
        assertNull(Bot.parseStaminaThreshold("101"));
        assertNull(Bot.parseStaminaThreshold("-1"));
        assertNull(Bot.parseStaminaThreshold("abc"));
        assertNull(Bot.parseStaminaThreshold(null));
    }

    @Test
    public void staminaIsShownAsAPercentage() {
        assertEquals("96%", Bot.formatStamina(0.96f));
        assertEquals("50%", Bot.formatStamina(0.5f));
    }

    @Test
    public void togglesUseOneStyle() {
        assertEquals("Digging: on", Bot.toggleText("Digging", true, null));
        assertEquals("Digging: off (to height 5)", Bot.toggleText("Digging", false, "to height 5"));
    }

    @Test
    public void infoShowsUsageNamesAndDescription() {
        List<String> lines = Bot.describeKey(TestKey.an, "x");
        assertEquals("Usage: bot x an <n>", lines.get(0));
        assertEquals("Action Number; also typed as: num, Old Full Name", lines.get(1));
        assertEquals("Old key", lines.get(2));
    }

    @Test
    public void sharedDescriptionsStateTheRange() {
        assertTrue(Bot.STAMINA_DESCRIPTION.contains("0 to 2"));
        assertTrue(Bot.STAMINA_DESCRIPTION.contains("3 to 100"));
        assertTrue(Bot.CLICKS_DESCRIPTION.contains("1 to 100"));
    }

    /**
     * Within a bot, no alias may shadow another key's name or alias, so every existing key keeps working
     */
    @Test
    public void aliasesNeverCollideWithinABot() throws Exception {
        File dir = new File("java/net/ildar/wurm/bot");
        if (!dir.isDirectory())
            dir = new File("main/java/net/ildar/wurm/bot");
        assertTrue("bot sources not found from " + new File(".").getAbsolutePath(), dir.isDirectory());
        List<Bot.InputKey> baseKeys = enumKeys("net.ildar.wurm.bot.Bot$InputKeyBase");
        List<Bot.InputKey> areaKeys = enumKeys("net.ildar.wurm.bot.AreaAssistant$InputKey");
        int checked = 0;
        for (String file : dir.list()) {
            if (!file.endsWith("Bot.java") && !file.equals("PileCollector.java"))
                continue;
            String className = "net.ildar.wurm.bot." + file.replace(".java", "");
            for (Class<?> nested : Class.forName(className, false, getClass().getClassLoader()).getDeclaredClasses()) {
                if (!nested.isEnum() || !Bot.InputKey.class.isAssignableFrom(nested) || nested.getName().endsWith("InputKeyBase"))
                    continue;
                List<Bot.InputKey> keys = new ArrayList<>(baseKeys);
                keys.addAll(enumKeys(nested.getName()));
                List<Bot.InputKey> withArea = new ArrayList<>(keys);
                for (Bot.InputKey areaKey : areaKeys)
                    if (keys.stream().noneMatch(k -> k.getName().equals(areaKey.getName())))
                        withArea.add(areaKey);
                checkNoCollisions(nested.getName(), withArea);
                checked++;
            }
        }
        assertTrue("expected to check the bots' key enums, checked " + checked, checked > 20);
    }

    private static void checkNoCollisions(String owner, List<Bot.InputKey> keys) {
        Map<String, String> seen = new HashMap<>();
        for (Bot.InputKey key : keys)
            seen.put(key.getName().toLowerCase(), key.getName());
        for (Bot.InputKey key : keys) {
            for (String alias : key.getAliases()) {
                String norm = Bot.normalizeName(alias);
                String owned = seen.get(alias.toLowerCase());
                if (owned != null && !owned.equals(key.getName()))
                    fail(owner + ": alias \"" + alias + "\" of " + key.getName() + " hides key " + owned);
                for (Bot.InputKey other : keys) {
                    if (other == key)
                        continue;
                    if (other.getFullName() != null && Bot.normalizeName(other.getFullName()).equals(norm))
                        fail(owner + ": alias \"" + alias + "\" of " + key.getName() + " equals the full name of " + other.getName());
                    for (String otherAlias : other.getAliases())
                        if (Bot.normalizeName(otherAlias).equals(norm))
                            fail(owner + ": alias \"" + alias + "\" is used by both " + key.getName() + " and " + other.getName());
                }
            }
        }
    }

    private static List<Bot.InputKey> enumKeys(String className) throws ClassNotFoundException {
        List<Bot.InputKey> keys = new ArrayList<>();
        for (Object constant : Class.forName(className).getEnumConstants())
            keys.add((Bot.InputKey) constant);
        return keys;
    }
}
