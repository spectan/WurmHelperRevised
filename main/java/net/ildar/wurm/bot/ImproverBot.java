package net.ildar.wurm.bot;

import com.wurmonline.client.game.inventory.InventoryMetaItem;
import com.wurmonline.client.renderer.CreatureData;
import com.wurmonline.client.renderer.GroundItemData;
import com.wurmonline.client.renderer.PickableUnit;
import com.wurmonline.client.renderer.cell.CreatureCellRenderable;
import com.wurmonline.client.renderer.cell.GroundItemCellRenderable;
import com.wurmonline.client.renderer.gui.*;
import com.wurmonline.shared.constants.PlayerAction;
import com.wurmonline.shared.util.MaterialUtilities;
import net.ildar.wurm.WurmHelper;
import net.ildar.wurm.Utils;
import net.ildar.wurm.annotations.BotInfo;

import java.util.*;

@BotInfo(name = "Improver", description =
        "Improves selected items in provided inventories. Tools searched from player's inventory. " +
                "Items like water or stone searched before each improve, " +
                "actual instruments searched one time before improve of the first item that must be improved with this tool. " +
                "Tool for improving is determined by improve icon that you see on the right side of item row in inventory. " +
                "For example improve icons for stone chisel and carving knife are equal, and sometimes bot can choose wrong tool. " +
                "Use \"ci\" key to change the chosen instrument.",
        abbreviation = "i")
public class ImproverBot extends Bot {
    private List<Tool> tools = new ArrayList<>();
    // changed from the console thread while the bot thread iterates it
    private final List<InventoryListComponent> targets = new java.util.concurrent.CopyOnWriteArrayList<>();
    private volatile boolean improveActionFinished;
    private volatile boolean groundMode;
    /**
     * The skill set by user. {@link ToolSkill#UNKNOWN} means the skill is determined by the material of improved item
     */
    private volatile ToolSkill toolSkill = ToolSkill.UNKNOWN;

    @SuppressWarnings("ArraysAsListWithZeroOrOneArgument")
    public ImproverBot() {
        registerStaminaThresholdHandler(ImproverBot.InputKey.s);
        registerInputHandler(ImproverBot.InputKey.at, input -> addTarget());
        registerInputHandler(ImproverBot.InputKey.ls, input -> listAvailableSkills());
        registerInputHandler(ImproverBot.InputKey.g, this::toggleGroundMode);
        registerInputHandler(ImproverBot.InputKey.ci, input -> changeInstrument());
        registerInputHandler(ImproverBot.InputKey.ss, this::setToolSkill);
        registerInputHandler(ImproverBot.InputKey.ct, input -> clearTargets());
        staminaThreshold = 0.8f;
        timeout = 300;

        tools.add(new Tool(1201, "carving knife", true, false, new HashSet<>(Arrays.asList(ToolSkill.CARPENTRY))));
        tools.add(new Tool(741, "mallet", true, false, new HashSet<>(Arrays.asList(ToolSkill.CARPENTRY, ToolSkill.LEATHERWORKING))));
        tools.add(new Tool(749, "file", true, false, new HashSet<>(Arrays.asList(ToolSkill.CARPENTRY))));
        tools.add(new Tool(602, "pelt", true, false, new HashSet<>(Arrays.asList(ToolSkill.CARPENTRY, ToolSkill.BLACKSMITHING))));
        tools.add(new Tool(606, "log", false, false, new HashSet<>(Arrays.asList(ToolSkill.CARPENTRY))));

        tools.add(new Tool(1201, "stone chisel", true, false, new HashSet<>(Arrays.asList(ToolSkill.MASONRY))));
        tools.add(new Tool(610, "shards", false, false, new HashSet<>(Arrays.asList(ToolSkill.MASONRY))));

        tools.add(new Tool(808, "spatula", true, false, new HashSet<>(Arrays.asList(ToolSkill.POTTERY))));
        tools.add(new Tool(802, "clay shaper", true, false, new HashSet<>(Arrays.asList(ToolSkill.POTTERY))));
        tools.add(new Tool(540, "water", false, false, new HashSet<>(Arrays.asList(ToolSkill.POTTERY, ToolSkill.CLOTH_TAILORING, ToolSkill.BLACKSMITHING))));
        tools.add(new Tool(591, "clay", false, true, new HashSet<>(Arrays.asList(ToolSkill.POTTERY))));
        tools.add(new Tool(4, "hand", true, false, new HashSet<>(Arrays.asList(ToolSkill.POTTERY))));

        tools.add(new Tool(788, "needle", true, false, new HashSet<>(Arrays.asList(ToolSkill.CLOTH_TAILORING, ToolSkill.LEATHERWORKING))));
        tools.add(new Tool(748, "scissors", true, false, new HashSet<>(Arrays.asList(ToolSkill.CLOTH_TAILORING))));
        tools.add(new Tool(620, "string of cloth", false, false, new HashSet<>(Arrays.asList(ToolSkill.CLOTH_TAILORING))));

        tools.add(new Tool(766, "leather knife", true, false, new HashSet<>(Arrays.asList(ToolSkill.LEATHERWORKING))));
        tools.add(new Tool(754, "awl", true, false, new HashSet<>(Arrays.asList(ToolSkill.LEATHERWORKING))));
        tools.add(new Tool(602, "leather", false, true, new HashSet<>(Arrays.asList(ToolSkill.LEATHERWORKING))));

        tools.add(new Tool(742, "hammer", true, true, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));
        tools.add(new Tool(803, "whetstone", true, true, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));

        tools.add(new Tool(633, "'lump, iron'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//iron
        tools.add(new Tool(636, "'lump, copper'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//copper
        tools.add(new Tool(632, "'lump, silver'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//silver
        tools.add(new Tool(631, "'lump, electrum'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//electrum
        tools.add(new Tool(631, "'lump, gold'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//gold
        tools.add(new Tool(637, "'lump, tin'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//tin
        tools.add(new Tool(635, "'lump, zinc'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//zinc
        tools.add(new Tool(634, "'lump, lead'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//lead

        tools.add(new Tool(672, "'lump, steel'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//steel
        tools.add(new Tool(673, "'lump, brass'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//brass
        tools.add(new Tool(671, "'lump, bronze'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//bronze

        tools.add(new Tool(638, "'lump, glimmersteel'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//glimmersteel
        tools.add(new Tool(639, "'lump, adamantine'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//adamantine
        tools.add(new Tool(630, "'lump, seryll'", false, false, new HashSet<>(Arrays.asList(ToolSkill.BLACKSMITHING))));//seryll

    }

    @Override
    void describeSettings(List<String> lines) {
        List<String> targetNames = new ArrayList<>();
        for (InventoryListComponent ilc : targets)
            targetNames.add(inventoryName(ilc));
        lines.add("Target inventories: " + (targetNames.isEmpty() ? "none" : String.join(", ", targetNames)));
        lines.add("Ground mode: " + onOff(groundMode));
        ToolSkill skill = toolSkill;
        lines.add("Skill: " + (skill == ToolSkill.UNKNOWN ? "by the material of the improved item" : skill.name()));
    }

    /**
     * @return the name of the inventory window's root item, for messages
     */
    private static String inventoryName(InventoryListComponent ilc) {
        InventoryMetaItem rootItem = ilc != null ? Utils.getRootItem(ilc) : null;
        return rootItem != null ? rootItem.getDisplayName() : "unknown inventory";
    }

    @Override
    public void work() throws Exception{
        registerEventProcessors();
        CreationWindow creationWindow = WurmHelper.hud.getCreationWindow();
        while (isActive()) {
            waitOnPause();
            if (targets.size() == 0 && !groundMode) {
                sleep(timeout);
                continue;
            }
            boolean improveInitiated = false;
            if (canDoWork(staminaThreshold) && creationWindow.getActionInUse() == 0) {
                if (!groundMode) {
                    List<InventoryMetaItem> selectedItems = new ArrayList<>();
                    for (InventoryListComponent ilc : targets)
                        selectedItems.addAll(Utils.getSelectedItems(ilc, false, true));
                    if (selectedItems.size() == 0) {
                        Utils.consolePrint("No selected items!");
                        sleep(timeout);
                        continue;
                    }
                    selectedItems.sort(Comparator.comparingDouble(item -> item.getQuality() * (1- item.getDamage()/100)));
                    for (InventoryMetaItem itemToImprove : selectedItems) {
                        if (itemToImprove.getImproveIconId() < 0) {
                            continue;
                        }
                        Tool tool = findToolForImprove(itemToImprove);
                        if (tool == null) {
                            Utils.consolePrint("Can't find a tool to improve " + itemToImprove.getBaseName() + " " + itemToImprove.getId());
                            continue;
                        }
                        // a fixed tool that was destroyed, dropped or moved away must be looked up again
                        if (tool.fixed && tool.itemId != 0) {
                            final long fixedToolId = tool.itemId;
                            if (Utils.getInventoryItems(tool.name).stream().noneMatch(item -> item.getId() == fixedToolId))
                                tool.itemId = 0;
                        }
                        if (tool.itemId == 0 || !tool.fixed) {
                            boolean toolItemFound = assignItemForTool(tool, itemToImprove.getWeight());
                            if (!toolItemFound)
                                continue;
                        }
                        if(MaterialUtilities.isMetal(itemToImprove.getMaterialId())){
                            if(itemToImprove.getTemperature()<5) {
                                Utils.consolePrint("Item \"" + itemToImprove.getBaseName() + "\" isn't hot enough");
                                continue;
                            }
                        }

                        if (itemToImprove.getDamage() > 0)
                            WurmHelper.hud.sendAction(PlayerAction.REPAIR, itemToImprove.getId());
                        improveActionFinished = false;
                        improveInitiated = true;
                        WurmHelper.hud.getWorld().getServerConnection().sendAction(tool.itemId,
                                new long[]{itemToImprove.getId()}, PlayerAction.IMPROVE);
                        break;
                    }
                } else {
                    PickableUnit pickableUnit = Utils.getField(WurmHelper.hud.getSelectBar(), "selectedUnit");
                    boolean isCreatureCell = pickableUnit instanceof CreatureCellRenderable && ((CreatureCellRenderable)pickableUnit).isItem();
                    boolean isGroundCell = pickableUnit instanceof GroundItemCellRenderable;
                    if (pickableUnit == null || (!isCreatureCell && !isGroundCell)) {
                        Utils.consolePrint("No selected item!");
                        sleep(timeout);
                        continue;
                    }
                    byte materialId=-1;
                    if(isCreatureCell){
                        CreatureData creatureItem=((CreatureCellRenderable)pickableUnit).getCreatureData();
                        materialId=creatureItem.getMaterialId();
                    }
                    if(isGroundCell){
                        GroundItemData pickableItem = Utils.getField(pickableUnit, "item");
                        materialId=pickableItem.getMaterialId();
                    }
                    if(materialId==-1){
                        sleep(timeout);
                        continue;
                    }

                    ToolSkill groundSkill = getEffectiveSkill(materialId);
                    if(groundSkill== ToolSkill.UNKNOWN){
                        sleep(timeout);
                        continue;
                    }

                    improveActionFinished = false;
                    // ground items carry no damage info client-side, so repair is unconditional here
                    WurmHelper.hud.sendAction(PlayerAction.REPAIR, pickableUnit.getId());
                    for (Tool tool : getToolsBySkill(groundSkill)) {
                        if (tool.itemId == 0 || !tool.fixed) {
                            //process metal lumps
                            if(MaterialUtilities.isMetal(materialId) && !tool.name.contains(MaterialUtilities.getMaterialString(materialId)) && tool.name.contains("lump"))
                                continue;

                            boolean toolItemFound = assignItemForTool(tool,-1);
                            if (!toolItemFound)
                                continue;
                        }
                        improveInitiated = true;
                        WurmHelper.hud.getWorld().getServerConnection().sendAction(tool.itemId,
                                new long[]{pickableUnit.getId()}, PlayerAction.IMPROVE);
                        // the tool that fits the item starts an action: the rest of the tools are not needed
                        boolean started = false;
                        for (int wait = 0; wait < 4 && !started; wait++) {
                            sleep(100);
                            started = creationWindow.getActionInUse() != 0 || !isProgressZero();
                        }
                        if (started)
                            break;
                    }
                }
                // wait for improve completion
                if (improveInitiated) {
                    int counter = 0;
                    while (!improveActionFinished && (counter < 10 || creationWindow.getActionInUse() != 0) && counter < 100) {
                        sleep(200);
                        counter++;
                    }
                    if (!improveActionFinished && creationWindow.getActionInUse() != 0)
                        Utils.consolePrint("Improve action didn't finish!");
                }
            }
            sleep(timeout);
        }
    }

    private List<Tool> getToolsBySkill(ToolSkill toolSkill) {
        if (toolSkill == null || toolSkill == ToolSkill.UNKNOWN)
            return tools;
        List<Tool> toolsBySkill = new ArrayList<>();
        for(Tool tool : tools) {
            if (tool.toolSkills.contains(toolSkill))
                toolsBySkill.add(tool);
        }
        return toolsBySkill;
    }

    /**
     * @return the skill set by user or, if it wasn't set, the skill for the given material
     */
    private ToolSkill getEffectiveSkill(byte materialId) {
        ToolSkill userSkill = toolSkill;
        return userSkill != ToolSkill.UNKNOWN ? userSkill : ToolSkill.getSkillForItem(materialId);
    }

    private Tool findToolForImprove(InventoryMetaItem item) {
        Tool returnTool = null;
        for(Tool tool : getToolsBySkill(getEffectiveSkill(item.getMaterialId())))
            if (tool.improveIconId == item.getImproveIconId()) {
                if(MaterialUtilities.isMetal(item.getMaterialId()) && !tool.name.contains(MaterialUtilities.getMaterialString(item.getMaterialId())) && tool.name.contains("lump"))
                    continue;

                if (tool.itemId == 0) {
                    returnTool = tool;
                    continue;
                }
                return tool;
            }
        return returnTool;
    }

    private void printShortToolInfo(InventoryMetaItem toolItem) {
        Utils.consolePrint("Item \"" + toolItem.getBaseName() + "\" will be used as the tool");
        Utils.consolePrint(" QL:" + String.format("%.2f", toolItem.getQuality()) + " DMG:" + String.format("%.2f", toolItem.getDamage()) + " Weight:" + toolItem.getWeight());
    }

    /**
     * @return true on success
     */
    private boolean assignItemForTool(Tool tool, float weight) {
        InventoryMetaItem toolItem = null;
        if (tool.exactName) {
            Optional<InventoryMetaItem> toolOptionalItem;
            toolOptionalItem = Utils.getInventoryItems(WurmHelper.hud.getInventoryWindow().getInventoryListComponent(), tool.name).stream().filter(item -> Utils.normalizeBaseName(item).equals(tool.name)).findFirst();
            if (toolOptionalItem.isPresent())
                toolItem = toolOptionalItem.get();
        } else if (!tool.fixed) {
            Optional<InventoryMetaItem> toolOptionalItem;
            if (weight != -1)
                toolOptionalItem = Utils.getInventoryItems(WurmHelper.hud.getInventoryWindow().getInventoryListComponent(), tool.name).stream().filter(item -> item.getWeight() > 0.5 || item.getWeight() > weight * 0.05).max((item1, item2) -> Float.compare(item1.getWeight(), item2.getWeight()));
            else
                toolOptionalItem = Utils.getInventoryItems(tool.name).stream().max((item1, item2) -> Float.compare(item1.getWeight(), item2.getWeight()));
            if (toolOptionalItem.isPresent())
                toolItem = toolOptionalItem.get();
        }
        else
            toolItem = Utils.getInventoryItem(WurmHelper.hud.getInventoryWindow().getInventoryListComponent(), tool.name);
        if (toolItem == null) {
            Utils.consolePrint("Can't find an item for a tool \"" + tool.name + "\"");
            return false;
        }
        //check lump heat
        if(MaterialUtilities.isMetal(toolItem.getMaterialId()) && toolItem.getBaseName().contains("lump")){
            if(toolItem.getTemperature()<5) {
                Utils.consolePrint("The \"" + toolItem.getDisplayName() + "\" isn't hot enough");
                return false;
            }
        }
        tool.itemId = toolItem.getId();
        if (tool.fixed)
            printShortToolInfo(toolItem);
        return true;
    }

    private void registerEventProcessors() {
        registerEventProcessor(message -> message.contains("You improve the")
                        || message.contains("You damage the")
                        || message.contains("You will want to polish the")
                        || message.contains("You need to polish the")
                        || message.contains("You must use a mallet on the ")
                        || message.contains("You must use a file to smooth ")
                        || message.contains("You notice some notches you must carve away")
                        || message.contains("could be improved with")
                        || message.contains("some irregularities that must be removed with a stone chisel")
                        || message.contains("has some stains that must be washed away")
                        || message.contains("has an open seam that must be backstitched with an iron needle to improve")
                        || message.contains("has a seam that needs to be hidden by slipstitching with an iron needle")
                        || message.contains("has some excess cloth that needs to be cut away with a scissors")
                        || message.contains("has some excess leather that needs to be cut away with a leather knife")
                        || message.contains("needs some holes punched with an awl")
                        || message.contains("has some holes and must be tailored with an iron needle to improve")
                        || message.contains("in order to smooth out a quirk")
                        || message.contains("some flaws that must be fixed")
                        || message.contains("some flaws that must be removed")
                        || message.contains("needs water")
                        || message.contains("needs to be sharpened")
                        || message.contains("has some dents that must be flattened")
                        || message.contains("dipping it in water")
                        || message.contains("doesn't need repairing")
                        || message.contains("You repair the"),
                () -> improveActionFinished = true);
    }



    private void changeInstrument() {
        List<InventoryMetaItem> selectedItems = Utils.getSelectedItems();
        if (selectedItems == null || selectedItems.size() == 0) {
            Utils.consolePrint("Select the instrument first!");
            return;
        }
        InventoryMetaItem instrument = selectedItems.get(0);
        for(Tool tool : tools) {
            // lump tools are named like 'lump, iron' (quoted), which only the display name matcher understands
            if(instrument.getBaseName().contains(tool.name) || Utils.displayNameMatches(instrument, tool.name)) {
                printShortToolInfo(instrument);
                reportSetting("Tool", "\"" + instrument.getDisplayName() + "\" used as " + tool.name);
                tool.itemId = instrument.getId();
                for(Tool anotherTool : tools)
                    if (!anotherTool.equals(tool) && anotherTool.improveIconId == tool.improveIconId)
                        anotherTool.itemId = 0;
                return;
            }
        }
        Utils.consolePrint("Unable to assign selected item to any known tool");
    }
    private void listAvailableSkills() {
        Utils.consolePrint(" skill_name \t\t abbreviation");
        for(ToolSkill toolSkill : ToolSkill.values()) {
            if (toolSkill == ToolSkill.UNKNOWN) continue;
            Utils.consolePrint(" " + toolSkill.name() + " \t\t " + toolSkill.abbreviation);
        }
    }

    private void setToolSkill(String[] input) {
        if (input == null || input.length != 1) {
            printInputKeyUsageString(ImproverBot.InputKey.ss);
            return;
        }
        if (ToolSkill.UNKNOWN.abbreviation.equals(input[0])) {
            this.toolSkill = ToolSkill.UNKNOWN;
            reportSetting("Skill", "by the material of the improved item");
            return;
        }
        ToolSkill toolSkill = ToolSkill.getByAbbreviation(input[0]);
        if (toolSkill == ToolSkill.UNKNOWN) {
            Utils.consolePrint("Unknown skill abbreviation! Use the \"" + ImproverBot.InputKey.ls.name() + "\" key to list the skills");
        } else {
            this.toolSkill = toolSkill;
            reportSetting("Skill", toolSkill.name());
        }
    }

    private void toggleGroundMode(String input[]) {
        groundMode = !groundMode;
        reportToggle("Ground mode", groundMode);
    }

    private void addTarget() {
        WurmComponent inventoryComponent = Utils.getTargetComponent(c -> c instanceof ItemListWindow || c instanceof InventoryWindow);
        if (inventoryComponent == null) {
            Utils.consolePrint("Didn't find an inventory");
            return;
        }
        InventoryListComponent ilc;
        try {
            ilc = Utils.getField(inventoryComponent, "component");
        } catch(Exception e) {
            Utils.consolePrint("Unable to get inventory information");
            return;
        }
        if (targets.contains(ilc)) {
            Utils.consolePrint("The inventory \"" + inventoryName(ilc) + "\" is already a target");
            return;
        }
        targets.add(ilc);
        Utils.feedback("Added the inventory \"" + inventoryName(ilc) + "\" (" + targets.size() + " target(s) now)");
    }

    private void clearTargets() {
        targets.clear();
        Utils.feedback("Cleared the target inventories");
    }

    enum InputKey implements Bot.InputKey {
        s("Stamina", Bot.STAMINA_DESCRIPTION + " Default 0.8 (80%)",
                "<threshold>"),
        at("Add Target", "Add the inventory under the mouse cursor. Selected items in this inventory will be improved.", ""),
        ct("Clear Targets", "Remove all target inventories", ""),
        ls("List Skills", "List available improving skills", ""),
        ss("Set Skill", "Set the skill (\"ss\" sets the source in other bots; \"skill\" also works here). Only tools from that skill will be used. You can list available skills using \"" + ls.name() + "\" key. " +
                "Use \"" + ToolSkill.UNKNOWN.abbreviation + "\" to determine the skill by the material of improved item (default)", "<skill abbreviation>", "skill"),
        g("Ground", "Toggle the ground mode. Set the skill first by \"" + ss.name() + "\" key", ""),
        ci("Change Instrument", "Use the tool selected in your inventory instead of the instrument chosen before (like the \"tool\" key of other bots)", "", "tool");

        private final KeyInfo keyInfo;

        InputKey(String fullName, String description, String usage, String... aliases) {
            keyInfo = new KeyInfo(fullName, description, usage, aliases);
        }

        @Override
        public KeyInfo keyInfo() {
            return keyInfo;
        }
    }

    static class Tool{
        int improveIconId;
        volatile long itemId;
        String name;
        //items like water or stone will be searched in player's inventory on each use and will have this value set to false
        boolean fixed;
        boolean exactName;
        Set<ToolSkill> toolSkills;

        Tool(int improveIconId, String name, boolean fixed, boolean exactName, Set<ToolSkill> toolSkills) {
            this.improveIconId = improveIconId;
            this.name = name;
            this.fixed = fixed;
            this.exactName = exactName;
            this.toolSkills = toolSkills;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    enum ToolSkill {
        UNKNOWN("?"),
        CARPENTRY("c"),
        MASONRY("m"),
        POTTERY("p"),
        CLOTH_TAILORING("ct"),
        BLACKSMITHING("b"),
        LEATHERWORKING("l");

        String abbreviation;
        ToolSkill(String abbreviation) {
            this.abbreviation = abbreviation;
        }

        static ToolSkill getByAbbreviation(String abbreviation) {
            for(ToolSkill toolSkill : values())
                if (toolSkill.abbreviation.equals(abbreviation))
                    return toolSkill;
            return UNKNOWN;
        }
        static ToolSkill getSkillForItem(byte materialId){
            if(MaterialUtilities.isWood(materialId))
                return ToolSkill.CARPENTRY;
            if(MaterialUtilities.isMetal(materialId))
                return ToolSkill.BLACKSMITHING;
            if(MaterialUtilities.isLeather(materialId))
                return ToolSkill.LEATHERWORKING;
            if(MaterialUtilities.isCloth(materialId))
                return ToolSkill.CLOTH_TAILORING;
            if(MaterialUtilities.isStone(materialId))
                return ToolSkill.MASONRY;
            if(MaterialUtilities.isClay(materialId))
                return ToolSkill.POTTERY;
            return UNKNOWN;
        }
    }
}
