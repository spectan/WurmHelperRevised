package net.ildar.wurm.bot;

import com.wurmonline.client.game.inventory.InventoryMetaItem;
import net.ildar.wurm.Utils;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The shared "destroy items of a name from the inventory" setting behind the Digger's {@code dd} and the Miner's
 * {@code ds} keys, so both behave the same:
 * <ul>
 *     <li>{@code key} alone shows the state and the usage, it never flips anything</li>
 *     <li>{@code key on [<name>]} or {@code key <name>} turns it on (and sets the name), {@code key off} turns it off</li>
 *     <li>turning it on shows a red alert, repeated when the bot starts</li>
 *     <li>only items named exactly the name (ignoring case and a plural s) lying loose in the inventory are destroyed,
 *     and only while the bot has a work mode set</li>
 *     <li>what was destroyed is reported as "Destroyed N x name", at most every {@link #REPORT_INTERVAL_MS}</li>
 * </ul>
 */
final class ItemDiscarder {
    static final long REPORT_INTERVAL_MS = 30_000;

    enum Action {SHOW, ON, OFF}

    static final class Command {
        final Action action;
        final String name;

        Command(Action action, String name) {
            this.action = action;
            this.name = name;
        }
    }

    private final String label;
    private final String scope;
    private volatile boolean enabled;
    private volatile String itemName;
    // ids already sent to be destroyed, so an item the server has not removed yet is not counted twice
    private final Set<Long> sentIds = new HashSet<>();
    private final Tally tally = new Tally();

    /**
     * @param label       the setting's name as the status shows it, e.g. "Discard dirt"
     * @param defaultName the item name used until the user gives one
     * @param scope       when items are destroyed, e.g. "while a dig mode is active"
     */
    ItemDiscarder(String label, String defaultName, String scope) {
        this.label = label;
        this.itemName = defaultName;
        this.scope = scope;
    }

    boolean isEnabled() {
        return enabled;
    }

    String getItemName() {
        return itemName;
    }

    /**
     * Set the item name without turning the setting on or off (the Miner's shard name key shares it)
     */
    void setItemName(String name) {
        itemName = name;
    }

    /**
     * Turn it off without the usual report, e.g. when another setting replaces it
     */
    void disableQuietly() {
        enabled = false;
    }

    String statusLine() {
        return Bot.toggleText(label, enabled, "item: " + itemName);
    }

    /**
     * Read the arguments of the key: nothing shows the state, "on [name]" or a name turns it on, "off" turns it off
     */
    static Command parse(String[] input) {
        String joined = Bot.joinArgs(input);
        if (joined == null)
            return new Command(Action.SHOW, null);
        String[] words = joined.split("\\s+", 2);
        String first = words[0].toLowerCase();
        String rest = words.length > 1 && !words[1].trim().isEmpty() ? words[1].trim() : null;
        if (first.equals("on"))
            return new Command(Action.ON, rest);
        if (first.equals("off"))
            return new Command(Action.OFF, rest);
        return new Command(Action.ON, joined);
    }

    /**
     * Handle the key's input
     * @param warning what destroying means, shown in red when the setting is turned on
     * @param note    an optional extra line printed after turning it on (null for none)
     * @return the action that was taken
     */
    Action handle(String[] input, String usage, String warning, String note) {
        Command command = parse(input);
        switch (command.action) {
            case SHOW:
                Utils.consolePrint(statusLine());
                Utils.consolePrint("Usage: " + usage);
                break;
            case ON:
                if (command.name != null)
                    itemName = command.name;
                enabled = true;
                Utils.warn(warning);
                if (note != null)
                    Utils.consolePrint(note);
                break;
            case OFF:
                if (command.name != null)
                    itemName = command.name;
                enabled = false;
                flushReport();
                Bot.reportToggle(label, false, "item: " + itemName);
                break;
        }
        return command.action;
    }

    /**
     * Repeat the warning when the bot starts with the setting on
     */
    void warnOnStart(String botName) {
        if (enabled)
            Utils.warn(label + " is ON: " + botName + " will destroy every \"" + itemName + "\" lying loose in your inventory " + scope);
    }

    /**
     * Destroy the matching items lying loose in the inventory, reporting the count every so often.
     * The caller checks that a work mode is active
     */
    void discard() {
        if (!enabled)
            return;
        String name = itemName;
        List<InventoryMetaItem> items = Utils.getTopLevelInventoryItemsNamed(name);
        if (items.isEmpty())
            return;
        int fresh = 0;
        synchronized (sentIds) {
            if (sentIds.size() > 10_000)
                sentIds.clear();
            for (InventoryMetaItem item : items)
                if (sentIds.add(item.getId()))
                    fresh++;
        }
        Utils.destroyItems(items);
        String report = tally.record(fresh, name, System.currentTimeMillis());
        if (report != null)
            Utils.consolePrint(report);
    }

    /**
     * Print what was destroyed since the last report, e.g. when the bot stops
     */
    void flushReport() {
        String report = tally.flush(itemName);
        if (report != null)
            Utils.consolePrint(report);
    }

    /**
     * Counts destroyed items and builds the rate-limited "Destroyed N x name" lines
     */
    static final class Tally {
        private int unreported;
        private int total;
        private long lastReport = Long.MIN_VALUE;

        /**
         * @return the report line when one is due, otherwise null
         */
        synchronized String record(int count, String name, long now) {
            if (count <= 0)
                return null;
            unreported += count;
            total += count;
            if (lastReport != Long.MIN_VALUE && now - lastReport < REPORT_INTERVAL_MS)
                return null;
            lastReport = now;
            return line(name);
        }

        synchronized String flush(String name) {
            if (unreported == 0)
                return null;
            return line(name);
        }

        private String line(String name) {
            String text = "Destroyed " + unreported + " x " + name + (total != unreported ? " (" + total + " in total)" : "");
            unreported = 0;
            return text;
        }
    }
}
