package net.ildar.wurm.bot;

import com.wurmonline.client.game.World;
import com.wurmonline.client.game.inventory.InventoryMetaItem;
import com.wurmonline.mesh.FieldData;
import com.wurmonline.mesh.Tiles;
import com.wurmonline.shared.constants.PlayerAction;
import net.ildar.wurm.WurmHelper;
import net.ildar.wurm.Utils;
import net.ildar.wurm.annotations.BotInfo;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@BotInfo(name = "Farmer", description =
        "Tends the fields, plants the seeds, cultivates the ground, collects harvests",
        abbreviation = "f")
public class FarmerBot extends Bot {
    private AreaAssistant areaAssistant = new AreaAssistant(this);
    private volatile boolean farmTending;
    private volatile InventoryMetaItem rakeItem;
    private volatile boolean harvesting;
    private volatile InventoryMetaItem scytheItem;
    private volatile boolean planting;
    private volatile String seedsName;
    private volatile boolean cultivating;
    private volatile InventoryMetaItem shovelItem;
    private volatile boolean dropping;
    private volatile boolean repairing = true;
    private final List<String> dropNamesList = new CopyOnWriteArrayList<>();
    private volatile int dropLimit;
    private boolean noSeedsReported;

    public FarmerBot() {
        staminaThreshold = 0.9f;
        timeout = 500;
        registerStaminaThresholdHandler(FarmerBot.InputKey.s);
        registerInputHandler(FarmerBot.InputKey.ft, input -> toggleFarmTending());
        registerInputHandler(FarmerBot.InputKey.h, input -> toggleHarvesting());
        registerInputHandler(FarmerBot.InputKey.p, this::togglePlanting);
        registerInputHandler(FarmerBot.InputKey.c, input -> toggleCultivating());
        registerInputHandler(FarmerBot.InputKey.d, input -> toggleDropping());
        registerInputHandler(FarmerBot.InputKey.and, this::addDropItemName);
        registerInputHandler(FarmerBot.InputKey.r, input -> toggleRepairing());
        registerInputHandler(FarmerBot.InputKey.dl, this::setDropLimit);
    }

    @Override
    protected void work() throws Exception {
        int maxActions = Utils.getMaxActionNumber();
        World world = WurmHelper.hud.getWorld();
        Set<String> cultivatedTiles = new HashSet<>(Arrays.asList(
                Tiles.Tile.TILE_STEPPE.tilename, Tiles.Tile.TILE_MOSS.tilename, Tiles.Tile.TILE_DIRT_PACKED.tilename));
        while (isActive()) {
            waitOnPause();
            if (canDoWork(staminaThreshold)) {
                int checkedtiles[][] = Utils.getAreaCoordinates();
                int initiatedActions = 0;
                int tileIndex = -1;

                List<InventoryMetaItem> seeds = null;
                int usedSeeds = 0;
                if (planting) {
                    seeds = Utils.getInventoryItems(seedsName);
                    if (seeds == null || seeds.size() == 0) {
                        if (!noSeedsReported)
                            Utils.consolePrint("The player doesn't have any seeds left to plant");
                        noSeedsReported = true;
                    } else
                        noSeedsReported = false;
                }
                if (cultivating)
                    checkToolDamage(shovelItem);
                if (farmTending)
                    checkToolDamage(rakeItem);
                if (harvesting)
                    checkToolDamage(scytheItem);
                while(++tileIndex < checkedtiles.length && initiatedActions < maxActions) {
                    Tiles.Tile tileType = world.getNearTerrainBuffer().getTileType(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1]);
                    byte tileData = world.getNearTerrainBuffer().getData(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1]);
                    if (cultivating) {
                        if (!tileType.isTree() && !tileType.isBush() && (tileType.isGrass() || cultivatedTiles.contains(tileType.tilename))) {
                            world.getServerConnection().sendAction(shovelItem.getId(),
                                    new long[]{Tiles.getTileId(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1], 0)},
                                    PlayerAction.CULTIVATE);
                            initiatedActions++;
                            continue;
                        }
                    }
                    if (farmTending){
                        if (tileType == com.wurmonline.mesh.Tiles.Tile.TILE_FIELD || tileType == com.wurmonline.mesh.Tiles.Tile.TILE_FIELD2)
                            if (!com.wurmonline.mesh.FieldData.isTended(tileData)) {
                                world.getServerConnection().sendAction(rakeItem.getId(),
                                        new long[]{Tiles.getTileId(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1], 0)},
                                        PlayerAction.FARM);
                                initiatedActions++;
                                continue;
                            }
                    }
                    if (harvesting) {
                        if (tileType == com.wurmonline.mesh.Tiles.Tile.TILE_FIELD || tileType == com.wurmonline.mesh.Tiles.Tile.TILE_FIELD2)
                            if (FieldData.getAgeName(tileData).equals("ripe")) {
                                world.getServerConnection().sendAction(scytheItem.getId(),
                                        new long[]{Tiles.getTileId(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1], 0)},
                                        PlayerAction.HARVEST);
                                initiatedActions++;
                                continue;
                            }
                    }
                    if (planting && seeds != null && usedSeeds < seeds.size()) {
                        if (tileType == Tiles.Tile.TILE_DIRT) {
                            world.getServerConnection().sendAction(seeds.get(usedSeeds++).getId(),
                                    new long[]{Tiles.getTileId(checkedtiles[tileIndex][0], checkedtiles[tileIndex][1], 0)},
                                    PlayerAction.SOW);
                            initiatedActions++;
                            continue;
                        }
                    }
                }
                if (initiatedActions == 0)
                    areaAssistant.areaNextPosition();
            }
            if (dropping) {
                List<InventoryMetaItem> droplist = new ArrayList<>();
                Set<Long> droplistIds = new HashSet<>();
                List<InventoryMetaItem> inventoryItems = Utils.getSelectedItems(true, true);
                for(String dropName : dropNamesList) {
                    // the drop limit is kept per drop name, and an item matching two names is dropped once
                    List<InventoryMetaItem> matches = new ArrayList<>(Utils.getInventoryItems(inventoryItems, dropName));
                    if (dropLimit != 0)
                        matches = matches.size() > dropLimit ? matches.subList(dropLimit, matches.size()) : new ArrayList<>();
                    for (InventoryMetaItem match : matches)
                        if (droplistIds.add(match.getId()))
                            droplist.add(match);
                }
                if (droplist.size() > 0) {
                    droplist = droplist.stream().filter(item -> item.getRarity() == 0).collect(Collectors.toList());
                    if (droplist.size() > 0)
                        WurmHelper.hud.sendAction(PlayerAction.DROP, Utils.getItemIds(droplist));
                }
            }
            sleep(timeout);
        }
    }

    private void checkToolDamage(InventoryMetaItem toolItem) {
        if (repairing && toolItem.getDamage() > 10)
            WurmHelper.hud.sendAction(PlayerAction.REPAIR, toolItem.getId());
    }

    private void addDropItemName(String []input) {
        if (!dropping) {
            Utils.consolePrint("The dropping is off. Can't add new item name to drop");
            return;
        }
        List<String> names = parseNameList(input);
        if (names.isEmpty()) {
            printInputKeyUsageString(FarmerBot.InputKey.and);
            return;
        }
        for (String name : names)
            if (!dropNamesList.contains(name))
                dropNamesList.add(name);
        Utils.consolePrint("Items to drop: " + String.join(", ", dropNamesList));
    }
    private void toggleDropping() {
        dropping = !dropping;
        if (dropping)
            dropNamesList.clear();
        reportToggle("Dropping", dropping);
    }

    private void toggleCultivating() {
        if (!cultivating) {
            shovelItem = Utils.locateToolItem("shovel");
            if (shovelItem == null) {
                Utils.consolePrint("The player doesn't have a shovel!");
                return;
            }
            Utils.consolePrint(this.getClass().getSimpleName() + " will use " + shovelItem.getDisplayName() + " with QL:" + shovelItem.getQuality() + " DMG:" + shovelItem.getDamage());
            cultivating = true;
        } else {
            cultivating = false;
        }
        reportToggle("Cultivation", cultivating);
    }

    private void togglePlanting(String []input) {
        String seeds = joinArgs(input);
        if (seeds != null) {
            // with a name: set the seeds and make sure planting is on
            this.seedsName = seeds;
            noSeedsReported = false;
            planting = true;
            reportToggle("Planting", true, "seeds: " + this.seedsName);
        } else if (planting) {
            planting = false;
            reportToggle("Planting", false);
        } else {
            printInputKeyUsageString(FarmerBot.InputKey.p);
        }
    }

    private void toggleHarvesting() {
        if (!harvesting) {
            scytheItem = Utils.locateToolItem("scythe");
            if (scytheItem == null) {
                Utils.consolePrint("The player doesn't have a scythe!");
                return;
            }
            Utils.consolePrint(this.getClass().getSimpleName() + " will use " + scytheItem.getDisplayName() + " with QL:" + scytheItem.getQuality() + " DMG:" + scytheItem.getDamage());
            harvesting = true;
        } else {
            harvesting = false;
        }
        reportToggle("Harvesting", harvesting);
    }

    private void toggleFarmTending() {
        if (!farmTending) {
            rakeItem = Utils.locateToolItem("rake");
            if (rakeItem == null) {
                Utils.consolePrint("The player doesn't have a rake!");
                return;
            }
            Utils.consolePrint(this.getClass().getSimpleName() + " will use " + rakeItem.getDisplayName() + " with QL:" + rakeItem.getQuality() + " DMG:" + rakeItem.getDamage());
            farmTending = true;
        } else {
            farmTending = false;
        }
        reportToggle("Farm tending", farmTending);
    }

    private void toggleRepairing() {
        repairing = !repairing;
        reportToggle("Repair", repairing);
    }

    private void setDropLimit(String[] input) {
        Integer limit = parseIntArg(input, FarmerBot.InputKey.dl, 0, 100000);
        if (limit == null)
            return;
        dropLimit = limit;
        reportSetting("Drop limit", dropLimit);
    }

    private static String toolName(InventoryMetaItem tool) {
        return tool != null ? tool.getDisplayName() : "no tool";
    }

    @Override
    void describeSettings(List<String> lines) {
        lines.add("Farm tending: " + onOff(farmTending) + (farmTending ? " (" + toolName(rakeItem) + ")" : ""));
        lines.add("Harvesting: " + onOff(harvesting) + (harvesting ? " (" + toolName(scytheItem) + ")" : ""));
        lines.add("Planting: " + onOff(planting) + (seedsName != null ? " (seeds: " + seedsName + ")" : ""));
        lines.add("Cultivation: " + onOff(cultivating) + (cultivating ? " (" + toolName(shovelItem) + ")" : ""));
        lines.add("Dropping: " + onOff(dropping) + (dropping ? " (items: " + (dropNamesList.isEmpty() ? "none" : String.join(", ", dropNamesList)) + ")" : ""));
        lines.add("Drop limit: " + dropLimit);
        lines.add("Repair: " + onOff(repairing));
        if (areaAssistant != null)
            areaAssistant.describeSettings(lines);
    }

    enum InputKey implements Bot.InputKey {
        s("Stamina", Bot.STAMINA_DESCRIPTION + " Default 0.9 (90%)",
                "<threshold>"),
        r("Repair", "Toggle the tool repairing", ""),
        ft("Farm Tending", "Toggle the farm tending", ""),
        h("Harvest Mode", "Toggle the harvesting", ""),
        p("Planting", "Turn the planting on with the name of the seeds to plant (or change the seeds), or turn it off without a name", "[seeds name]"),
        c("Cultivation", "Toggle the dirt cultivation (\"c\" means clicks in most other bots; \"cu\" also works here)", "", "cu"),
        and("Add Drop Item", "Add item names to drop on the ground. Separate several names with commas", "<item name>", "a"),
        d("Dropping", "Toggle the dropping of harvested items. Add item names to drop by \"" + and.name() + "\" key", ""),
        dl("Drop Limit", "Set the drop limit, configured number of harvests won't be dropped", "<count>");

        private final KeyInfo keyInfo;

        InputKey(String fullName, String description, String usage, String... aliases) {
            keyInfo = new KeyInfo(fullName, description, usage, aliases);
        }

        @Override
        public KeyInfo keyInfo() {
            return keyInfo;
        }
    }
}
