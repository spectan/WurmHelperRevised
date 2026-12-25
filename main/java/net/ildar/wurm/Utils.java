package net.ildar.wurm;

import com.wurmonline.shared.constants.PlayerAction;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import uiscale.UiScale;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

import org.gotti.wurmunlimited.modloader.ReflectionUtil;

import com.wurmonline.client.WurmClientBase;
import com.wurmonline.client.comm.ServerConnectionListenerClass;
import com.wurmonline.client.game.PlayerObj;
import com.wurmonline.client.game.SkillLogicSet;
import com.wurmonline.client.game.World;
import com.wurmonline.client.game.inventory.InventoryMetaItem;
import com.wurmonline.client.renderer.CreatureData;
import com.wurmonline.client.renderer.cell.CellRenderable;
import com.wurmonline.client.renderer.cell.CreatureCellRenderable;
import com.wurmonline.client.renderer.gui.InventoryListComponent;
import com.wurmonline.client.renderer.gui.InventoryWindow;
import com.wurmonline.client.renderer.gui.ItemListWindow;
import com.wurmonline.client.renderer.gui.MindLogicCalculator;
import com.wurmonline.client.renderer.gui.PaperDollInventory;
import com.wurmonline.client.renderer.gui.PaperDollSlot;
import com.wurmonline.client.renderer.gui.WurmComponent;
import com.wurmonline.client.renderer.gui.WurmTreeList;

public class Utils {
    //used to synchronize server calls
    @SuppressWarnings("unused")
    public static ReentrantLock serverCallLock = new ReentrantLock();
    //console messages queue
    public static Queue<String> consoleMessages = new ConcurrentLinkedQueue<>();
    /**
     * Print the message to the console
     */
    public static void consolePrint(String fmt, Object... args) {
        if (fmt == null)
            return;
        
        fmt = args.length == 0 ? fmt : String.format(fmt, args);
        for(String line: fmt.split("\n"))
            consoleMessages.add(line);
    }

    /**
     * Report a state change (a bot or a feature turned on/off, paused...). Always printed to the console,
     * and also shown on screen when the OnscreenFeedback option is on, so keybind users see it with the console closed
     */
    public static void feedback(String fmt, Object... args) {
        String message = args.length == 0 ? fmt : String.format(fmt, args);
        consolePrint(message);
        if (WurmHelper.onscreenFeedback && WurmHelper.hud != null)
            WurmHelper.hud.addOnscreenMessage(message, 1, 1, 1, (byte)1);
    }

    /**
     * Report something the player must notice, like a bot that stopped by itself. Always shown on screen,
     * and plays the alarm sound when the AlarmOnStop option is on
     */
    public static void alert(String message) {
        showAlert(message);
        if (WurmHelper.alarmOnStop)
            playAlarm();
    }

    /**
     * Like {@link #alert(String)} (always on screen, alert colour, "[!]" prefix) but without the alarm sound.
     * For warnings the player triggered himself, like turning on a mode that destroys items
     */
    public static void warn(String message) {
        showAlert(message);
    }

    /** Colour of the on-screen alerts, r,g,b between 0 and 1. Set by the AlertColor option */
    public static volatile float[] alertColor = {1f, 0.4f, 0.4f};

    static final String ALERT_PREFIX = "[!] ";

    static String alertText(String message) {
        return message.startsWith(ALERT_PREFIX) ? message : ALERT_PREFIX + message;
    }

    private static void showAlert(String message) {
        String text = alertText(message);
        consolePrint(text);
        float[] c = alertColor;
        if (WurmHelper.hud != null)
            WurmHelper.hud.addOnscreenMessage(text, c[0], c[1], c[2], (byte)1);
    }

    /**
     * Parse "r,g,b" with each part between 0 and 1
     * @return the colour, or null when the text is not a valid colour
     */
    public static float[] parseRgb(String text) {
        if (text == null)
            return null;
        String[] bits = text.split(",");
        if (bits.length != 3)
            return null;
        float[] rgb = new float[3];
        try {
            for (int i = 0; i < 3; i++) {
                rgb[i] = Float.parseFloat(bits[i].trim());
                if (Float.isNaN(rgb[i]) || rgb[i] < 0 || rgb[i] > 1)
                    return null;
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return rgb;
    }

    /**
     * Parse a duration: a plain number is milliseconds (as before), or a number with a unit -
     * "ms", "s", "m" (minutes) or "h", e.g. "500", "30s", "25m", "1.5m"
     * @return the duration in milliseconds, or -1 when the text is not a valid duration
     */
    public static long parseDuration(String text) {
        if (text == null)
            return -1;
        String t = text.trim().toLowerCase();
        double factor = 1;
        if (t.endsWith("ms")) {
            t = t.substring(0, t.length() - 2);
        } else if (t.endsWith("s")) {
            factor = 1000;
            t = t.substring(0, t.length() - 1);
        } else if (t.endsWith("m")) {
            factor = 60_000;
            t = t.substring(0, t.length() - 1);
        } else if (t.endsWith("h")) {
            factor = 3_600_000;
            t = t.substring(0, t.length() - 1);
        }
        t = t.trim();
        if (t.isEmpty() || !t.matches("\\d+(\\.\\d+)?|\\.\\d+"))
            return -1;
        double value = Double.parseDouble(t) * factor;
        if (value > Long.MAX_VALUE / 2)
            return -1;
        return Math.round(value);
    }

    /** Show milliseconds in a readable way: "500 ms", "30 s", "25 min", "1 h 5 min" */
    public static String formatDuration(long ms) {
        if (ms < 1000)
            return ms + " ms";
        if (ms < 60_000)
            return (ms % 1000 == 0 ? String.valueOf(ms / 1000) : String.format(java.util.Locale.ROOT, "%.1f", ms / 1000.0)) + " s";
        if (ms < 3_600_000) {
            long min = ms / 60_000;
            long sec = (ms % 60_000) / 1000;
            return min + " min" + (sec != 0 ? " " + sec + " s" : "");
        }
        long h = ms / 3_600_000;
        long min = (ms % 3_600_000) / 60_000;
        return h + " h" + (min != 0 ? " " + min + " min" : "");
    }

    private static void playAlarm() {
        try {
            InputStream resource = WurmHelper.class.getResourceAsStream("/alarm_sound.wav");
            if (resource == null) {
                consolePrint("Couldn't find the alarm sound");
                return;
            }
            try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(resource))) {
                Clip clip = AudioSystem.getClip();
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP)
                        clip.close();
                });
                clip.open(audio);
                clip.start();
            }
        } catch (Exception e) {
            consolePrint("Couldn't play the alarm sound: " + e);
        }
    }

    public static void showOnScreenMessage(String message) {
        showOnScreenMessage(message, 1, 1, 1);
    }
    public static void showOnScreenMessage(String message, float r, float g, float b) {
        if (WurmHelper.hud != null)
            WurmHelper.hud.addOnscreenMessage(message, r, g, b, (byte)1);
        consolePrint(message);
    }
    
    //cache of ReflectionUtil.getField lookups, keyed by class and field name
    private static final Map<Class<?>, Map<String, Field>> fieldCache = new ConcurrentHashMap<>();

    private static Field lookupField(Class<?> cls, String field) throws NoSuchFieldException {
        Map<String, Field> classFields = fieldCache.computeIfAbsent(cls, c -> new ConcurrentHashMap<>());
        Field result = classFields.get(field);
        if (result == null) {
            result = ReflectionUtil.getField(cls, field);
            // made accessible once: the cached Field is shared by every thread, so it must not be toggled per access
            result.setAccessible(true);
            classFields.put(field, result);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static <Cls, Ret> Ret getField(Cls what, String field) throws IllegalAccessException, NoSuchFieldException {
        return (Ret) lookupField(what.getClass(), field).get(what);
    }

    public static <Cls, Val> void setField(Cls what, String field, Val value) throws IllegalAccessException, NoSuchFieldException {
        lookupField(what.getClass(), field).set(what, value);
    }

    /**
     * Turn player by specified angle
     * @param dxRot angle in degrees
     */
    public static void turnPlayer(float dxRot) {
        try{
            final PlayerObj ply = WurmHelper.hud.getWorld().getPlayer();
            float xRot = getField(ply, "xRotUsed");
            xRot = (xRot + dxRot)%360;
            if (xRot < 0 ) xRot = (xRot + 360)%360;
            setField(ply, "xRotUsed", xRot);
        } catch (Exception e) {
            consolePrint("Unexpected error while turning - " + e.getMessage());
        }
    }

    /**
     * Turn player at exact angle.
     * @param xRot the horizontal angle. Between 0 and 359, clockwise, 0 is north
     * @param yRot the vertical angle, 0 is center, 90 is bottom, -90 is top
     */
    public static void turnPlayer(float xRot, float yRot) {
        try{
            final PlayerObj ply = WurmHelper.hud.getWorld().getPlayer();
            if(!Float.isNaN(xRot)) setField(ply, "xRotUsed", xRot);
            if(!Float.isNaN(yRot)) setField(ply, "yRotUsed", yRot);
        } catch (Exception e) {
            consolePrint("Unexpected error while turning - " + e.getMessage());
        }
    }

    /**
     * Move player at specified distance in current direction
     * @param d distance in meters
     */
    public static void movePlayer(float d) {
        try{
            float x = WurmHelper.hud.getWorld().getPlayerPosX();
            float y = WurmHelper.hud.getWorld().getPlayerPosY();
            float xr = getField(WurmHelper.hud.getWorld().getPlayer(), "xRotUsed");
            float dx = (float)(d*Math.sin((double)xr/180*Math.PI));
            float dy = (float)(-d*Math.cos((double)xr/180*Math.PI));
            movePlayer(x+dx, y+dy);
        } catch (Exception e) {
            consolePrint("Unexpected error while moving - " + e.getMessage());
            consolePrint( e.toString());
        }
    }

    public static void movePlayerBySteps(float d, int steps, long duration) throws InterruptedException{
        try{
            float x = WurmHelper.hud.getWorld().getPlayerPosX();
            float y = WurmHelper.hud.getWorld().getPlayerPosY();
            float xr = getField(WurmHelper.hud.getWorld().getPlayer(), "xRotUsed");
            float dx = (float)(d*Math.sin((double)xr/180*Math.PI));
            float dy = (float)(-d*Math.cos((double)xr/180*Math.PI));
            movePlayerBySteps(x+dx, y+dy, steps, duration);
        } catch (InterruptedException e) {
            throw e;
        } catch (Exception e) {
            consolePrint("Unexpected error while moving - " + e.getMessage());
            consolePrint( e.toString());
        }
    }

    public static void movePlayerBySteps(float x, float y, int steps, long duration) throws InterruptedException{
        if (steps <= 0)
            return;
        float curX = WurmHelper.hud.getWorld().getPlayerPosX();
        float curY = WurmHelper.hud.getWorld().getPlayerPosY();
        float xStep = (x - curX) / steps;
        float yStep = (y - curY) / steps;
        for (int stepIndex = 0; stepIndex < steps; stepIndex++) {
            movePlayer(curX + xStep * (stepIndex + 1), curY + yStep * (stepIndex + 1));
            Thread.sleep(duration / steps);
        }
    }

    public static void movePlayer(float x, float y) {
        try{
            World world = WurmHelper.hud.getWorld();
            PlayerObj ply = world.getPlayer();
            setField(ply, "xPosUsed", x);
            setField(ply, "yPosUsed", y);
            
            float z;
            if(ply.getLayer() >= 0)
                z = Math.max(-1, world.getNearTerrainBuffer().getInterpolatedHeight(x, y));
            else
                z = Math.min(-1, world.getCaveBuffer().getInterpolatedFloor(x, y));
            setField(ply, "hPosUsed", z);
        } catch (Exception e) {
            consolePrint("Unexpected error while moving - " + e.getMessage());
            consolePrint( e.toString());
        }
    }

    /**
     * Place the player at the center of the tile and turn the look towards nearest cardinal direction
     */
    public static void stabilizePlayer() {
        moveToCenter();
        stabilizeLook();
    }

    /**
     * Turns the look towards nearest cardinal direction
     */
    public static void stabilizeLook() {
        try{
            float xRot = getField(WurmHelper.hud.getWorld().getPlayer(), "xRotUsed");
            xRot = Math.round(xRot/90)*90 % 360;
            setField(WurmHelper.hud.getWorld().getPlayer(), "xRotUsed", xRot);
            setField(WurmHelper.hud.getWorld().getPlayer(), "yRotUsed", (float)0.0);
        } catch (Exception e) {
            consolePrint("Unexpected error while turning - " + e.getMessage());
        }
    }

    public static void moveToCenter() {
        try{
            float x = WurmHelper.hud.getWorld().getPlayerPosX();
            float y = WurmHelper.hud.getWorld().getPlayerPosY();
            x = (float)(Math.floor((double)x/4)*4 + 2);
            y = (float)(Math.floor((double)y/4)*4 + 2);
            setField(WurmHelper.hud.getWorld().getPlayer(), "xPosUsed", x);
            setField(WurmHelper.hud.getWorld().getPlayer(), "yPosUsed", y);

        } catch (Exception e) {
            consolePrint("Unexpected error while moving - " + e.getMessage());
        }
    }

    public static void moveToNearestCorner() {
        try {
            float x = WurmHelper.hud.getWorld().getPlayerPosX();
            float y = WurmHelper.hud.getWorld().getPlayerPosY();
            x = Math.round(x / 4) * 4;
            y = Math.round(y / 4) * 4;
            setField(WurmHelper.hud.getWorld().getPlayer(), "xPosUsed", x);
            setField(WurmHelper.hud.getWorld().getPlayer(), "yPosUsed", y);
        } catch(Exception e) {
            consolePrint("Error on moving to the corner");
        }
    }

    public static float itemFavor(InventoryMetaItem item, float c) {
        float quality = item.getQuality() * (1- item.getDamage()/100);
        return quality * quality / 500 * c;
    }

    private static Object getInventoryRootNode(InventoryListComponent ilc) throws NoSuchFieldException, IllegalAccessException {
        WurmTreeList wtl = getField(ilc, "itemList");
        return getField(wtl, "rootNode");
    }

    private static List<Object> getNodeChildren(Object node) throws NoSuchFieldException, IllegalAccessException {
        return new ArrayList<>(getField(node, "children"));
    }

    //returns the "inventory" line among the root lines of the main inventory, falling back to the second line
    private static Object getInventoryNode(List<Object> rootLines) throws NoSuchFieldException, IllegalAccessException {
        int lineNum = 1;
        for (int i = 0; i < rootLines.size(); i++) {
            Object item = getField(rootLines.get(i), "item");
            String itemName = getField(item, "itemName");
            if (itemName.equals("inventory")) {
                lineNum = i;
                break;
            }
        }
        if (lineNum >= rootLines.size())
            throw new IllegalStateException("Couldn't find the \"inventory\" line in the inventory window");
        return rootLines.get(lineNum);
    }

    public static List<InventoryMetaItem>  getSelectedItems() {
        return getSelectedItems(false, true);
    }
    public static List<InventoryMetaItem> getSelectedItems(boolean getAll, boolean recursive) {
        InventoryListComponent ilc = WurmHelper.hud.getInventoryWindow().getInventoryListComponent();
        List<InventoryMetaItem> selItems = new ArrayList<>();
        try {
            Object invNode = getInventoryNode(getNodeChildren(getInventoryRootNode(ilc)));
            List invLines = getNodeChildren(invNode);
            selItems =  getSelectedItems(invLines, getAll, recursive);
        } catch(Exception e){
            consolePrint("Unexpected error while getting selected items - " + e.getMessage());
            consolePrint(e.toString());
        }
        return selItems;
    }
    public static List<InventoryMetaItem> getSelectedItems(InventoryListComponent ilc) {
        return getSelectedItems(ilc, false, true);
    }
    public static List<InventoryMetaItem> getSelectedItems(InventoryListComponent ilc, boolean getAll, boolean recursive) {
        List<InventoryMetaItem> selItems = new ArrayList<>();
        try {
            Object rootNode = getInventoryRootNode(ilc);
            selItems =  getSelectedItems(getNodeChildren(rootNode), getAll, recursive);
        } catch(Exception e){
            consolePrint("Unexpected error while getting selected items - " + e.getMessage());
            consolePrint(e.toString());
        }
        return selItems;
    }
    public static List<InventoryMetaItem> getSelectedItems(List nodes, boolean getAll, boolean recursive) {
        //List<WTreeListNode<InventoryListComponent.InventoryTreeListItem>> nodes
        List<InventoryMetaItem> selItems = new ArrayList<>();
        for (Object currentNode : nodes) {
            try {
                boolean isSelected = getField(currentNode, "isSelected");
                List children = getNodeChildren(currentNode);
                Object lineItem = getField(currentNode, "item");
                InventoryMetaItem item = getField(lineItem, "item");
                if (item == null) continue;
                boolean isContainer = getField(lineItem, "isContainer");
                boolean isInventoryGroup = getField(lineItem, "isInventoryGroup");
                if (children.size() > 0) {
                    if (isContainer && !isInventoryGroup && (getAll || isSelected)) {
                        Object firstChildrenLineItem = getField(children.get(0), "item");
                        InventoryMetaItem firstChildrenItem = getField(firstChildrenLineItem, "item");
                        if (firstChildrenItem == null || firstChildrenItem.getId() != item.getId())
                            selItems.add(item);
                        if (recursive || getAll)
                            selItems.addAll(getSelectedItems(children, true, true));
                    } else
                        selItems.addAll(getSelectedItems(children, getAll || isSelected, recursive));
                } else if (!isInventoryGroup && (getAll || isSelected))
                    selItems.add(item);
            } catch(Exception e){
                consolePrint("Unexpected error while getting selected items - " + e.getMessage());
                consolePrint(e.toString());
            }
        }
        return selItems;
    }

    public static InventoryMetaItem getInventoryItem(String itemName) {
        List<InventoryMetaItem> allItems = getSelectedItems(true, true);
        return getInventoryItem(allItems, itemName);
    }
    public static InventoryMetaItem getInventoryItem(InventoryListComponent ilc, String itemName) {
        List<InventoryMetaItem> allItems = getSelectedItems(ilc, true, true);
        return getInventoryItem(allItems, itemName);
    }
    public static InventoryMetaItem getInventoryItem(List<InventoryMetaItem> items, String itemName) {
        try {
            if (items == null || items.size() == 0) {
                return null;
            }

            // first try to find by startsWith
            for (InventoryMetaItem invItem : items) {
                if (normalizeBaseName(invItem).startsWith(itemName)) {
                    return invItem;
                }
            }

            // if not found by startsWith lets try to find by contains
            for (InventoryMetaItem invItem : items) {
                if (invItem.getBaseName().contains(itemName) || displayNameMatches(invItem, itemName)) {
                    return invItem;
                }
            }

        } catch (Exception e) {
            consolePrint("Got error while searching for " + itemName + " in your inventory. Error - " + e.getMessage());
            consolePrint( e.toString());
        }
        return null;
    }

    /**
     * Check whether an item's display name matches a quoted pattern.
     * Quoted patterns like "'lump, iron'" are split by comma and each
     * part must be present in the display name. This handles parenthetical
     * modifiers like "lump (glowing), iron".
     */
    public static boolean displayNameMatches(InventoryMetaItem item, String itemName) {
        if (!itemName.contains("'")) return false;
        String stripped = itemName.replaceAll("'", "");
        String displayName = item.getDisplayName();
        boolean anyPart = false;
        for (String part : stripped.split(",")) {
            part = part.trim();
            // an empty part (from "''" or "a,,b") would match every item
            if (part.isEmpty()) continue;
            anyPart = true;
            if (!displayName.contains(part)) return false;
        }
        return anyPart;
    }

    /**
     * Strip the "(glowing) " prefix from item base names so that hot metal items
     * can be matched by their normal name (e.g. "iron lump" instead of "(glowing) iron lump").
     */
    public static String normalizeBaseName(InventoryMetaItem item) {
        String baseName = item.getBaseName();
        if (baseName.startsWith("(glowing) ")) {
            return baseName.substring("(glowing) ".length());
        }
        return baseName;
    }

    public static List<InventoryMetaItem> getInventoryItems(String itemName) {
        List<InventoryMetaItem> allItems = getSelectedItems(true, true);
        return getInventoryItems(allItems, itemName);
    }
    public static List<InventoryMetaItem> getInventoryItems(InventoryListComponent ilc, String itemName) {
        List<InventoryMetaItem> allItems = getSelectedItems(ilc, true, true);
        return getInventoryItems(allItems, itemName);
    }
    public static List<InventoryMetaItem> getInventoryItems(List<InventoryMetaItem> items, String itemName) {
        return getInventoryItems(
            items,
            item ->
                item.getBaseName().contains(itemName) ||
                displayNameMatches(item, itemName)
        );
    }
    
    public static List<InventoryMetaItem> getInventoryItems(Predicate<InventoryMetaItem> filter) {
        List<InventoryMetaItem> allItems = getSelectedItems(true, true);
        return getInventoryItems(allItems, filter);
    }
    
    public static List<InventoryMetaItem> getInventoryItems(InventoryListComponent ilc, Predicate<InventoryMetaItem> filter) {
        List<InventoryMetaItem> allItems = getSelectedItems(ilc, true, true);
        return getInventoryItems(allItems, filter);
    }
    
    public static List<InventoryMetaItem> getInventoryItems(List<InventoryMetaItem> items, Predicate<InventoryMetaItem> filter) {
        List<InventoryMetaItem> targets = new ArrayList<>();
        try {
            if (items == null || items.size() == 0) {
                return targets;
            }
            for (InventoryMetaItem invItem : items) {
                if (filter.test(invItem)) {
                    targets.add(invItem);
                }
            }
        } catch (Exception e) {
            consolePrint("Got error while searching for items: %s", e.getMessage());
            consolePrint(e.toString());
        }
        return targets;
    }

    public static List<InventoryMetaItem> getInventoryItemsAtPoint(int x, int y) {
        return getInventoryItemsAtPoint(WurmHelper.hud.getInventoryWindow().getInventoryListComponent(), x, y);
    }
    public static List<InventoryMetaItem> getInventoryItemsAtPoint(InventoryListComponent ilc, int x, int y) {
        List<InventoryMetaItem> itemList = new ArrayList<>();
        try {
            WurmTreeList wtl = getField(ilc, "itemList");
            Method getNodeAt = ReflectionUtil.getMethod(wtl.getClass(), "getNodeAt");
            getNodeAt.setAccessible(true);
            Object hoveredNode = getNodeAt.invoke(wtl, x, y);
            if (hoveredNode != null) {
                List childLines = getNodeChildren(hoveredNode);
                itemList = Utils.getSelectedItems(childLines, true, true);
                Object lineItem = getField(hoveredNode, "item");
                InventoryMetaItem item = getField(lineItem, "item");
                boolean isContainer = getField(lineItem, "isContainer");
                if (item != null && (childLines.size() == 0 || isContainer))
                    itemList.add(item);
            }
        } catch (NoSuchMethodException | IllegalAccessException | NoSuchFieldException | InvocationTargetException e) {
            e.printStackTrace();
        }
        return itemList;
    }

    public static List<InventoryMetaItem> getFirstLevelItems() {
        InventoryListComponent ilc = WurmHelper.hud.getInventoryWindow().getInventoryListComponent();
        try {
            Object invNode = getInventoryNode(getNodeChildren(getInventoryRootNode(ilc)));
            Object nodeLineItem = getField(invNode, "item");
            InventoryMetaItem nodeItem = getField(nodeLineItem, "item");
            return new ArrayList<>(nodeItem.getChildren());
        } catch (Exception e) {
            Utils.consolePrint("getFirstLevelItems() has encountered an error - " + e.getMessage());
            Utils.consolePrint( e.toString());
        }
        return new ArrayList<>();
    }
    
    public static InventoryMetaItem locateToolItem(String toolName) {
        InventoryListComponent mainInventory = WurmHelper.hud.getInventoryWindow().getInventoryListComponent();
        List<InventoryMetaItem> allItems = getSelectedItems(mainInventory, true, true);
        Pattern regex = Pattern.compile(String.format("\\b%s\\b", toolName));
        List<InventoryMetaItem> items = getInventoryItems(
            allItems,
            item -> regex.matcher(item.getBaseName()).find()
        );
        
        if (items.size() == 0) {
            consolePrint("Error: Couldn't find any tools matching `%s`!", toolName);
            return null;
        } else if (items.size() > 1)
            consolePrint("Warning: search for tool `%s` matched %d items", toolName, items.size());
        
        return items.get(0);
    }

    /**
     * Select a tool from the player's currently-selected inventory item.
     * Validates that the selected item's base name matches one of the allowed tools.
     * @param validToolNames array of acceptable tool base names (e.g. "hatchet", "pickaxe")
     * @return the selected InventoryMetaItem if valid, null otherwise
     */
    public static InventoryMetaItem selectInventoryTool(String[] validToolNames) {
        List<InventoryMetaItem> selectedItems = getSelectedItems();
        if (selectedItems == null || selectedItems.isEmpty()) {
            consolePrint("Select a tool in your inventory first!");
            return null;
        }
        InventoryMetaItem item = selectedItems.get(0);
        String baseName = normalizeBaseName(item).toLowerCase();
        for (String validName : validToolNames) {
            if (baseName.equals(validName.toLowerCase())) {
                return item;
            }
        }
        consolePrint("'%s' is not a valid tool. Valid tools: %s",
                item.getBaseName(), String.join(", ", validToolNames));
        return null;
    }

    public static InventoryMetaItem getRootItem(InventoryListComponent ilc) {
        if (ilc == null)
            return null;
        try {
            Object listRootItem = getField(ilc, "rootItem");
            return getField(listRootItem, "item");
        } catch (IllegalAccessException | NoSuchFieldException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Mouse position in the interface's own coordinates. With the UI scale module active the windows live in
     * scaled coordinates while the client reports raw screen pixels; without it the two are the same.
     * Use this, not the client's getXMouse, for anything that looks up windows or command targets.
     */
    public static int getGuiMouseX() {
        WurmClientBase client = WurmHelper.hud.getWorld().getClient();
        try {
            return UiScale.guiMouseX(client);
        } catch (Throwable t) {
            return client.getXMouse();
        }
    }

    public static int getGuiMouseY() {
        WurmClientBase client = WurmHelper.hud.getWorld().getClient();
        try {
            return UiScale.guiMouseY(client);
        } catch (Throwable t) {
            return client.getYMouse();
        }
    }

    public static WurmComponent getTargetComponent(Predicate<WurmComponent> filter) {
        final int x = Utils.getGuiMouseX();
        final int y = Utils.getGuiMouseY();
        return getComponentAtPoint(x, y, filter);
    }
    
    /**
     * A copy of the HUD's current component list. The list cached in WurmHelper is only refreshed by a few hooks,
     * so it can miss windows that were opened or raised some other way. Falls back to the cache.
     */
    public static List<WurmComponent> getLiveComponents() {
        if (WurmHelper.hud != null) {
            for (int attempt = 0; attempt < 3; attempt++) {
                try {
                    List<WurmComponent> live = getField(WurmHelper.hud, "components");
                    if (live != null)
                        return new ArrayList<>(live);
                } catch (ConcurrentModificationException e) {
                    // the render thread changed the list mid-copy, try again
                } catch (IllegalAccessException | NoSuchFieldException e) {
                    break;
                }
            }
        }
        return WurmHelper.getInstance().components;
    }

    /**
     * Describe every window under the mouse cursor, topmost first, for failure messages
     */
    public static String describeComponentsAtMouse() {
        try {
            int x = Utils.getGuiMouseX();
            int y = Utils.getGuiMouseY();
            List<WurmComponent> components = getLiveComponents();
            StringBuilder sb = new StringBuilder("mouse=(" + x + "," + y + "), " +
                    (components == null ? 0 : components.size()) + " windows, under cursor: ");
            boolean any = false;
            if (components != null)
                for (int i = components.size() - 1; i >= 0; i--)
                    if (components.get(i).contains(x, y)) {
                        sb.append(any ? ", " : "").append(components.get(i).getClass().getSimpleName());
                        any = true;
                    }
            return any ? sb.toString() : sb.append("none").toString();
        } catch (Exception e) {
            return "can't describe windows - " + e;
        }
    }

    public static WurmComponent getComponentAtPoint(int x, int y, Predicate<WurmComponent> filter) {
        try {
            List<WurmComponent> components = getLiveComponents();
            if (components == null)
                return null;
            for (int i = components.size() - 1; i >= 0; i--) {
                WurmComponent wurmComponent = components.get(i);
                if (wurmComponent.contains(x, y)) {
                    if (filter != null && !filter.test(wurmComponent))
                        continue;
                    return wurmComponent;
                }
            }
        } catch (Exception e) {
            Utils.consolePrint("Can't get target component! Error - " + e.getMessage());
            Utils.consolePrint( e.toString());
        }
        return null;
    }
    
    public static InventoryListComponent getInventoryForComponent(WurmComponent component) {
        if(component == null) {
            Utils.consolePrint("Couldn't find an open container under the cursor");
            return null;
        }
        
        InventoryListComponent invComponent;
        try {
            invComponent = getField(component, "component");
        } catch(Exception err) {
            Utils.consolePrint("Couldn't get container's ListComponent");
            err.printStackTrace();
            return null;
        }
        if(Utils.getRootItem(invComponent) == null) {
            Utils.consolePrint("Found a ListComponent but it has no root item(?!)");
            return null;
        }
        
        return invComponent;
    }
    
    public static InventoryListComponent getTargetInventory() {
        final int x = Utils.getGuiMouseX();
        final int y = Utils.getGuiMouseY();
        return getInventoryAtPoint(x, y);
    }
    
    public static InventoryListComponent getInventoryAtPoint(int x, int y) {
        WurmComponent invWindow = Utils.getComponentAtPoint(x, y, c -> c instanceof ItemListWindow || c instanceof InventoryWindow);
        return invWindow == null ? null : getInventoryForComponent(invWindow);
    }

    public static int[][] getAreaCoordinates() {
        int[][] area = new int[9][2];
        int x = WurmHelper.hud.getWorld().getPlayerCurrentTileX();
        int y = WurmHelper.hud.getWorld().getPlayerCurrentTileY();
        int direction = Math.round(WurmHelper.hud.getWorld().getPlayerRotX() / 90);
        switch (direction) {
            case 1:
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++) {
                        area[i * 3 + j][0] = x + i - 1;
                        area[i * 3 + j][1] = y + j - 1;
                    }
                break;
            case 2:
                for (int j = 0; j < 3; j++)
                    for (int i = 0; i < 3; i++) {
                        area[j * 3 + i][0] = x - i + 1;
                        area[j * 3 + i][1] = y + j - 1;
                    }
                break;
            case 3:
                for (int i = 0; i < 3; i++)
                    for (int j = 0; j < 3; j++) {
                        area[i * 3 + j][0] = x - i + 1;
                        area[i * 3 + j][1] = y - j + 1;
                    }
                break;
            default:
                for (int j = 0; j < 3; j++)
                    for (int i = 0; i < 3; i++) {
                        area[j * 3 + i][0] = x + i - 1;
                        area[j * 3 + i][1] = y - j + 1;
                    }
        }
        return area;
    }

    public static float getTotalWeight() {
        PaperDollInventory paperDollInventory = WurmHelper.hud.getPaperDollInventory();
        try {
            PaperDollSlot equippedWeightItem = getField(paperDollInventory, "equippedWeightItem");
            InventoryMetaItem inventoryItem = getField(paperDollInventory, "inventoryItem");
            if (equippedWeightItem == null || inventoryItem == null)
                return 0; // the inventory has not been received yet
            return equippedWeightItem.getWeight() + inventoryItem.getWeight();
        } catch (IllegalAccessException | NoSuchFieldException e) {
            e.printStackTrace();
        }
        return 0;
    }
    public static float getMaxWeight() {
        float bs = SkillLogicSet.getSkill("Body strength").getValue();
        return bs * 7;
    }

    /** Inventory items whose base name is exactly the given name (ignoring case), e.g. "dirt" but not "pile of dirt". */
    public static List<InventoryMetaItem> getInventoryItemsNamed(String name) {
        return getInventoryItems(item -> baseNameIs(item.getBaseName(), name));
    }

    /**
     * Items lying directly in the inventory (not inside containers) whose base name is the given name, ignoring case
     * and a plural s (see {@link #sameItemName}). That's where digging and mining put their dirt and shards
     */
    public static List<InventoryMetaItem> getTopLevelInventoryItemsNamed(String name) {
        return getInventoryItems(getFirstLevelItems(), item -> sameItemName(item.getBaseName(), name));
    }

    /**
     * True when the names are the same ignoring case, surrounding spaces and a plural s on either side:
     * "rock shard" matches "rock shards", but "shards" does not match "rock shards" and "dirt" does not match "pile of dirt"
     */
    public static boolean sameItemName(String itemName, String wanted) {
        if (itemName == null || wanted == null)
            return false;
        String a = itemName.trim().toLowerCase();
        String b = wanted.trim().toLowerCase();
        if (a.isEmpty() || b.isEmpty())
            return false;
        return a.equals(b) || a.equals(b + "s") || b.equals(a + "s");
    }

    static boolean baseNameIs(String baseName, String name) {
        return baseName != null && name != null && baseName.trim().equalsIgnoreCase(name.trim());
    }

    /** Destroys the items for good (the game's Destroy action). Returns how many were sent. */
    public static int destroyItems(List<InventoryMetaItem> items) {
        if (items == null || items.isEmpty()) return 0;
        WurmHelper.hud.sendAction(PlayerAction.DESTROY_ITEM, getItemIds(items));
        return items.size();
    }

    public static long[] getItemIds(List<InventoryMetaItem> container) {
        if (container == null)
            return null;
        long[] ids = new long[container.size()];
        for (int i = 0; i < container.size(); i++) {
            ids[i] = container.get(i).getId();
        }
        return ids;
    }

    public static int getMaxActionNumber() {
        MindLogicCalculator mlc;
        try {
            mlc = getField(WurmHelper.hud, "mindLogicCalculator");
        } catch (IllegalAccessException | NoSuchFieldException e) {
            e.printStackTrace();
            return 0;
        }
        return mlc.getMaxNumberOfActions();
    }
    
    public static float getPlayerStamina() {
        final PlayerObj ply = WurmHelper.hud.getWorld().getPlayer();
        return ply.getStamina() + ply.getDamage();
    }

    public static void writeToConsoleInputLine(String s) {
        if (!WurmHelper.prefillConsoleInput)
            return;
        try {
            Object consoleComponent = getField(WurmHelper.hud, "consoleComponent");
            Object inputField = getField(consoleComponent, "inputField");
            Method method = inputField.getClass().getDeclaredMethod("setTextMoveToEnd", String.class);
            method.setAccessible(true);
            method.invoke(inputField, s);
        } catch (IllegalAccessException | NoSuchFieldException | NoSuchMethodException | InvocationTargetException e) {
            e.printStackTrace();
        }
    }
    
    @FunctionalInterface
    public static interface ThrowingRunnable {
        void run() throws Exception;
    }
    
    public static boolean printExceptions(ThrowingRunnable fn, String fmt, Object... args) {
        try {
            fn.run();
            return true;
        } catch (Exception err) {
            StackTraceElement[] trace = new Throwable().getStackTrace();
            String callingClass = trace.length > 1 ? trace[1].getClassName() : Utils.class.getName();
            callingClass = callingClass.substring(callingClass.lastIndexOf('.') + 1);
            Object[] fmtArgs = new Object[args.length + 2];
            fmtArgs[0] = err.getClass().getName();
            fmtArgs[1] = err.getMessage();
            System.arraycopy(args, 0, fmtArgs, 2, args.length);
            Utils.consolePrint(
                String.format("%s: %s", callingClass, fmt), // preserve format arg numbering
                fmtArgs
            );
            err.printStackTrace();
            return false;
        }
    }
    
    public static void rethrow(ThrowingRunnable fn) {
		try {
            fn.run();
        } catch(Exception err) {
            throw new RuntimeException(err);
        }
	}
    
    @FunctionalInterface
    public static interface ThrowingProducer<T> {
        T get() throws Exception;
    }
    
    public static <T> T rethrow(ThrowingProducer<T> fn) {
		try {
            return fn.get();
        } catch(Exception err) {
            throw new RuntimeException(err);
        }
	}
    
    public static List<CreatureCellRenderable> findCreatures(BiPredicate<CreatureCellRenderable, CreatureData> predicate) {
        List<CreatureCellRenderable> creatures = new ArrayList<>();
        try {
            ServerConnectionListenerClass sscc = WurmHelper.hud.getWorld().getServerConnection().getServerConnectionListener();
            Map<Long, CreatureCellRenderable> creaturesMap = getField(sscc, "creatures");
            for(CreatureCellRenderable creature: new ArrayList<>(creaturesMap.values())) {
                CreatureData data;
                try {
                    data = getField(creature, "creature");
                } catch (Exception e) {
                    consolePrint(e.toString());
                    continue;
                }
                
                if(predicate.test(creature, data))
                    creatures.add(creature);
            }
        } catch (Exception e) {
            Utils.consolePrint(e.toString());
        }
        return creatures;
    }
    
    /** Squared distance from player to given object. */
    public static float sqdistFromPlayer(CellRenderable obj) {
        final float px = WurmHelper.hud.getWorld().getPlayerPosX();
        final float py = WurmHelper.hud.getWorld().getPlayerPosY();
        return (float)(
            Math.pow(px - obj.getXPos(), 2f) +
            Math.pow(py - obj.getYPos(), 2f)
        );
    }
    
    private static final float maxActionSqDistance = 5 * 5;
    public static boolean isNearbyPlayer(CellRenderable obj) {
        return sqdistFromPlayer(obj) < maxActionSqDistance;
    }
    
    private static final String[] groomableCreatureNames = {
        "bison",
        "bull",
        "calf",
        "chicken",
        "cow",
        "deer",
        "dog",
        "foal",
        "hen",
        "horse",
        "lamb",
        "pig",
        "ram",
        "rooster",
        "sheep",
        "unicorn",
    };
    public static boolean isGroomableCreature(CreatureCellRenderable creature) {
        final String name = creature.getHoverName().toLowerCase();
        // ignore hell horse, hell chick, etc
        if(name.contains("hell ")) return false;
        return Arrays
            .stream(groomableCreatureNames)
            .anyMatch(allowed -> name.contains(allowed))
        ;
    }

    public static class Cell<T> {
        public T val;
        public Cell(T val) { this.val = val; }
    }

    public static class Vec2i
    {
        public int x;
        public int y;
        
        public Vec2i()
        {
            x = 0;
            y = 0;
        }
        
        public Vec2i(int x, int y)
        {
            this.x = x;
            this.y = y;
        }
        
        @Override
        public int hashCode()
        {
            return 31 * Integer.hashCode(x) + Integer.hashCode(y);
        }
        
        @Override
        public boolean equals(Object obj)
        {
            if(this == obj) return true;
            if(obj == null || !(obj instanceof Vec2i)) return false;
            Vec2i rhs = (Vec2i)obj;
            return x == rhs.x && y == rhs.y;
        }
        
        @Override
        public String toString()
        {
            return String.format("Vec2i(%d, %d)", x, y);
        }
    }
}
