package net.ildar.wurm.bot;

import com.wurmonline.client.comm.ServerConnectionListenerClass;
import com.wurmonline.client.game.World;
import com.wurmonline.client.game.inventory.InventoryMetaItem;
import com.wurmonline.client.renderer.GroundItemData;
import com.wurmonline.client.renderer.cell.GroundItemCellRenderable;
import com.wurmonline.client.renderer.gui.CreationWindow;
import com.wurmonline.mesh.FoliageAge;
import com.wurmonline.mesh.Tiles;
import com.wurmonline.mesh.TreeData;
import com.wurmonline.shared.constants.PlayerAction;
import net.ildar.wurm.Pair;
import net.ildar.wurm.WurmHelper;
import net.ildar.wurm.Utils;
import net.ildar.wurm.annotations.BotInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.ConcurrentModificationException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@BotInfo(name = "Tree Cutter", description =
        "Cuts trees and chops up the felled ones",
        abbreviation = "tc")
public class TreeCutterBot extends Bot{
    private volatile int maxActions;

    private volatile TreeAge minTreeAge;
    private volatile String treeType;
    private volatile boolean bushCutting;
    private volatile boolean sproutingTreeCutting;
    private volatile boolean chopFelled;
    private volatile float distance = 4;
    /** When chops were last queued on each felled tree, so a tree is not chopped at again while they run. */
    private final Map<Long, Long> chopSentAt = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long CHOP_RETRY_MS = 15000;
    /** How long the progress bar must stay empty after the last queued action before everything queued counts as over. */
    private static final long SETTLE_MS = 2000;
    /** When the progress bar went empty after the last queued action, 0 while something runs (bot thread only). */
    private long idleSince;
    /** The felled tree the last chops were queued on, -1 once they are over; and whether anything ran since. */
    private long choppingTree = -1;
    private boolean choppingProgressed;

    private volatile long toolId;
    private InventoryMetaItem selectedTool;
    private volatile long lastActionFinishedTime;
    private static final int[] SPROUTING_AGE_IDS = {7,9,11,13};
    private static final String[] VALID_TOOLS = {"hatchet", "small axe", "axe", "huge axe", "longsword", "two handed sword", "short sword", "shovel", "pickaxe", "sickle", "rake", "scythe"};

    private AreaAssistant areaAssistant = new AreaAssistant(this);
    // modified from both the bot thread and chat callbacks; compound operations synchronize on the list
    private final List<Pair<Integer, Integer>> queuedTiles = Collections.synchronizedList(new ArrayList<>());

    public TreeCutterBot(){
        registerStaminaThresholdHandler(InputKey.s);
        registerClicksHandler(InputKey.c, () -> maxActions, value -> maxActions = value);
        registerInputHandler(InputKey.a, this::setMinAge);
        registerInputHandler(InputKey.tool, input -> selectTool());
        registerInputHandler(InputKey.al, input-> showAgesList());
        registerInputHandler(InputKey.tt, this::setTreeType);
        registerInputHandler(InputKey.b, input-> toggleBushCutting());
        registerInputHandler(InputKey.sp, input-> toggleSproutingTreeCutting());
        registerInputHandler(InputKey.ch, input -> toggleChopFelled());
        registerInputHandler(InputKey.d, this::setDistance);

        areaAssistant.setMoveAheadDistance(1);
        areaAssistant.setMoveRightDistance(1);

        bushCutting = true;
        sproutingTreeCutting = true;
        chopFelled = true;
        minTreeAge=TreeAge.any;
        treeType="";
        staminaThreshold = 0.96f;
        maxActions = Utils.getMaxActionNumber();
    }

    @Override
    void describeSettings(List<String> lines) {
        lines.add("Tree types: " + (treeType.isEmpty() ? "all" : treeType));
        lines.add("Minimal tree age: " + minTreeAge.name);
        lines.add("Bush cutting: " + onOff(bushCutting));
        lines.add("Sprouting trees cutting: " + onOff(sproutingTreeCutting));
        lines.add("Chop up felled trees: " + onOff(chopFelled) + " within " + distance + " meters");
        lines.add(toolLine(selectedTool, "a hatchet from the inventory"));
        areaAssistant.describeSettings(lines);
    }

    @Override
    public void work() throws Exception {
        World world = WurmHelper.hud.getWorld();
        lastActionFinishedTime = System.currentTimeMillis();

        if (selectedTool == null) {
            InventoryMetaItem hatchet = Utils.locateToolItem("hatchet");
            if (hatchet == null) {
                Utils.consolePrint("You don't have a valid cutting tool! " + this.getClass().getSimpleName() + " won't start");
                deactivate();
                return;
            }
            selectedTool = hatchet;
            toolId = hatchet.getId();
        }
        Utils.consolePrint(this.getClass().getSimpleName() + " will use " + selectedTool.getDisplayName() + " with QL:" + selectedTool.getQuality() + " DMG:" + selectedTool.getDamage());
        CreationWindow creationWindow = WurmHelper.hud.getCreationWindow();
        Object progressBar = Utils.getField(creationWindow, "progressBar");

        ServerConnectionListenerClass sscc = WurmHelper.hud.getWorld().getServerConnection().getServerConnectionListener();
        registerEventProcessors();
        idleSince = 0;
        choppingTree = -1;
        while (isActive()) {
            waitOnPause();
            float progress = Utils.getField(progressBar, "progress");
            long now = System.currentTimeMillis();

            if (Math.abs(lastActionFinishedTime - now) > 10000 && hasStamina(staminaThreshold))
                queuedTiles.clear();

            // The bar is briefly empty between queued actions, so only when it stayed empty for SETTLE_MS after the
            // last one is everything queued over. Then the queued cuts are forgotten, and the felled tree chopped last
            // is chopped again at once if it is still there (it may need more than one round of chops). A tree whose
            // chops never ran at all (out of reach?) waits CHOP_RETRY_MS instead. The area tour waits for all this.
            if (progress != 0f) {
                idleSince = 0;
                choppingProgressed = true;
            } else if (idleSince == 0) {
                idleSince = now;
            }
            boolean settled = idleSince != 0 && now - idleSince >= SETTLE_MS;
            if (settled) {
                queuedTiles.clear();
                if (choppingTree != -1 && choppingProgressed)
                    chopSentAt.remove(choppingTree);
                choppingTree = -1;
            }

            if (chopFelled && settled && hasStamina(staminaThreshold) && chopNearestFelledTree(sscc)) {
                idleSince = System.currentTimeMillis();
                sleep(timeout);
                continue;
            }

            if (hasStamina(staminaThreshold) && queuedTiles.size() == 0) {
                int checkedtiles[][] = Utils.getAreaCoordinates();
                int tileIndex = -1;
                Set<Long> hiveTiles = getHiveTileIds(sscc);

                while (++tileIndex < 9 && queuedTiles.size() < maxActions){
                    Pair<Integer, Integer> coordsPair = new Pair<>(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1]);
                    if (queuedTiles.contains(coordsPair))
                        continue;

                    Tiles.Tile tileType = world.getNearTerrainBuffer().getTileType(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1]);
                    byte tileData = world.getNearTerrainBuffer().getData(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1]);

                    if (tileType.isTree() || tileType.isBush() && bushCutting) {
                        FoliageAge fage = FoliageAge.getFoliageAge(tileData);
                        TreeData.TreeType ttype = tileType.getTreeType(tileData);

                        boolean isRightAge=fage.getAgeId() >= minTreeAge.id;
                        boolean isCutSprouts = sproutingTreeCutting || !isSproutingAge(fage.getAgeId());
                        boolean isRightType = treeType.equals("") || treeType.contains(ttype.toString().toLowerCase());
                        boolean isHive = hiveTiles.contains(Tiles.getTileId(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1], 0));
                        if(isRightAge && isCutSprouts && isRightType && !isHive){
                            world.getServerConnection().sendAction(toolId,
                                    new long[]{Tiles.getTileId(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1], 0)},
                                    PlayerAction.CUT_DOWN);
                            lastActionFinishedTime = System.currentTimeMillis();
                            idleSince = lastActionFinishedTime;
                            queuedTiles.add(coordsPair);
                        }
                    }
                }
                // with chopping on, move on only once nothing is queued and no felled tree here is left to chop
                boolean idle = chopFelled ? settled && choppingTree == -1 : progress == 0f;
                if (queuedTiles.size() == 0 && areaAssistant.areaTourActivated() && idle)
                    areaAssistant.areaNextPosition();

            }
            sleep(timeout);
        }
    }

    /**
     * Chop up the first felled tree within the lookup distance
     * @return true if a chop was queued
     */
    private boolean chopNearestFelledTree(ServerConnectionListenerClass sscc) throws Exception {
        Map<Long, GroundItemCellRenderable> groundItems = Utils.getField(sscc, "groundItems");
        if (groundItems == null || groundItems.isEmpty())
            return false;
        World world = WurmHelper.hud.getWorld();
        float x = world.getPlayerPosX();
        float y = world.getPlayerPosY();
        float range = distance;
        long now = System.currentTimeMillis();
        chopSentAt.values().removeIf(sentAt -> now - sentAt > CHOP_RETRY_MS);
        GroundItemData nearest = null;
        float nearestSquared = range * range;
        try {
            for (GroundItemCellRenderable groundItem : groundItems.values()) {
                GroundItemData data = Utils.getField(groundItem, "item");
                if (data == null || data.getName() == null || !data.getName().contains("felled tree"))
                    continue;
                // chops already queued for this tree; one it can't reach is retried after a while, not at once
                if (chopSentAt.containsKey(data.getId()))
                    continue;
                float dx = data.getX() - x;
                float dy = data.getY() - y;
                float squared = dx * dx + dy * dy;
                if (squared <= nearestSquared) {
                    nearestSquared = squared;
                    nearest = data;
                }
            }
        } catch (ConcurrentModificationException e) {
            // the ground items changed under us; look again on the next pass
            return false;
        }
        if (nearest == null)
            return false;
        for (int i = 0; i < maxActions; i++)
            world.getServerConnection().sendAction(toolId, new long[]{nearest.getId()}, PlayerAction.CHOP_UP);
        chopSentAt.put(nearest.getId(), now);
        choppingTree = nearest.getId();
        choppingProgressed = false;
        return true;
    }

    /**
     * Collect tile ids of all hives lying on the ground nearby
     */
    private Set<Long> getHiveTileIds(ServerConnectionListenerClass sscc) throws Exception {
        Map<Long, GroundItemCellRenderable> groundItems = Utils.getField(sscc, "groundItems");
        for(int tries = 0; tries < 5; tries++) {
            try {
                Set<Long> hiveTiles = new HashSet<>();
                for (GroundItemCellRenderable groundItem : groundItems.values()) {
                    try {
                        GroundItemData groundItemData = Utils.getField(groundItem, "item");
                        if (groundItemData.getName().contains("hive"))
                            hiveTiles.add(Tiles.getTileId((int) (groundItem.getXPos() / 4.0f), (int) (groundItem.getYPos() / 4.0f), 0));
                    } catch (Exception e) {
                        Utils.consolePrint(e.getMessage());
                    }
                }
                return hiveTiles;
            } catch(ConcurrentModificationException ignored) {
            }
        }
        Utils.consolePrint(
            "%s: Unable to find beehive items due to repeated ConcurrentModificationException",
            TreeCutterBot.class.getSimpleName()
        );
        return Collections.emptySet();
    }

    private static boolean isSproutingAge(int ageId) {
        for (int sproutingAgeId : SPROUTING_AGE_IDS)
            if (sproutingAgeId == ageId)
                return true;
        return false;
    }

    private void registerEventProcessors() {
        registerEventProcessor(message -> message.contains("You are too far away") ,
                this::actionNotQueued);
        registerEventProcessor(message -> (message.contains("You stop cutting down.")
                        || message.contains("You cut down the ")
                        || message.contains("You chip away some wood")),
                this::actionFinished);
    }

    private void actionFinished() {
        synchronized (queuedTiles) {
            if (queuedTiles.size() > 0) {
                queuedTiles.remove(0);
                lastActionFinishedTime = System.currentTimeMillis();
            }
        }
    }

    private void actionNotQueued() {
        synchronized (queuedTiles) {
            if (queuedTiles.size() > 0) {
                queuedTiles.remove(queuedTiles.size()  - 1);
                lastActionFinishedTime = System.currentTimeMillis();
            }
        }
    }

    private void toggleChopFelled() {
        chopFelled = !chopFelled;
        reportToggle("Chop up felled trees", chopFelled);
    }

    private void setDistance(String[] input) {
        Float value = parseFloatArg(input, InputKey.d, 0.1f, 100);
        if (value == null)
            return;
        distance = value;
        reportSetting("Felled tree distance", distance + " meters");
    }

    private void setTreeType(String[] strings) {
        String types = joinArgs(strings);
        if (types == null) {
            printInputKeyUsageString(TreeCutterBot.InputKey.tt);
            return;
        }
        types = types.toLowerCase();
        if (types.equals("all") || types.equals("any")) {
            treeType = "";
            reportSetting("Tree types", "all");
            return;
        }
        treeType = types;
        reportSetting("Tree types", treeType);
    }
    private void toggleBushCutting() {
        bushCutting=!bushCutting;
        reportToggle("Bush cutting", bushCutting);
    }
    private void toggleSproutingTreeCutting() {
        sproutingTreeCutting = !sproutingTreeCutting;
        reportToggle("Sprouting trees cutting", sproutingTreeCutting);
    }
    private void setMinAge(String[] input) {
        String ageName = joinArgs(input);
        if (ageName == null) {
            printInputKeyUsageString(TreeCutterBot.InputKey.a);
            return;
        }
        TreeAge age = TreeAge.getByNameOrAbbreviation(ageName.toLowerCase());
        if (age == null) {
            Utils.consolePrint("Unknown tree age \"" + ageName + "\". Use the \"" + InputKey.al.name() + "\" key to list the ages");
            return;
        }
        minTreeAge = age;
        reportSetting("Minimal tree age", minTreeAge.name);
    }

    private void selectTool() {
        InventoryMetaItem tool = Utils.selectInventoryTool(VALID_TOOLS);
        if (tool != null) {
            selectedTool = tool;
            toolId = tool.getId();
            reportSetting("Tool", tool.getDisplayName() + " (QL:" + tool.getQuality() + " DMG:" + tool.getDamage() + ")");
        }
    }

    private void showAgesList() {
        Utils.consolePrint("Age abbreviation");
        for(TreeAge age : TreeAge.values())
            Utils.consolePrint(age.name + " " + age.name());
    }

    private enum InputKey implements Bot.InputKey {
        s("Stamina", Bot.STAMINA_DESCRIPTION + " Default 0.96 (96%)",
                "<threshold>"),
        tt("Tree Type", "Set tree types for chopping, e.g. \"birch oak\" or \"birch, oak\". Use \"all\" to chop all trees again (the default)", "<tree types>"),
        c("Clicks", Bot.CLICKS_DESCRIPTION + " Default: your action queue size", "<clicks>"),
        a("Age Limit", "Set minimal tree age for chopping by name or abbreviation, e.g. \"oa\" or \"old\" (see the \"al\" key). Chop all trees by default", "<age>"),
        tool("Tool", "Use the item selected in your inventory as the cutting tool (a hatchet is looked up on start otherwise)", ""),
        al("Age List", "Show the tree ages and their abbreviations", ""),
        b("Bush Cutting", "Toggle bush cutting. Enabled by default", ""),
        sp("Sprout Cutting", "Toggle sprouting trees cutting. Enabled by default", ""),
        ch("Chop Felled", "Toggle chopping up the felled trees near the player with the same tool. Enabled by default", ""),
        d("Distance", "Set the distance (in meters) the bot should look around the player in search for a felled tree", "<distance>");

        private final KeyInfo keyInfo;

        InputKey(String fullName, String description, String usage, String... aliases) {
            keyInfo = new KeyInfo(fullName, description, usage, aliases);
        }

        @Override
        public KeyInfo keyInfo() {
            return keyInfo;
        }
    }

    private enum TreeAge {
        //any, mature, old, very old, overaged, shivered
        any(0,"any"),
        m(4,"mature"),
        o(8,"old"),
        vo(12,"very old"),
        oa(14,"overaged"),
        s(15,"shriveled");

        TreeAge(int id, String name){
            this.id=id;
            this.name=name;
        }

        public int id;
        public String name;

        static TreeAge getByNameOrAbbreviation(String input) {
            for (TreeAge treeAge : values())
                if (treeAge.name().equals(input) || treeAge.name.equals(input))//name() is collection element name, not name parameter
                    return treeAge;
            return null;
        }
    }

}
