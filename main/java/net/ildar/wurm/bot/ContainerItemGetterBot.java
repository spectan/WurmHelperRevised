package net.ildar.wurm.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.wurmonline.client.game.inventory.InventoryMetaItem;
import com.wurmonline.client.renderer.gui.InventoryListComponent;
import com.wurmonline.client.renderer.gui.InventoryWindow;
import com.wurmonline.client.renderer.gui.ItemListWindow;
import com.wurmonline.client.renderer.gui.WurmComponent;

import net.ildar.wurm.Utils;
import net.ildar.wurm.WurmHelper;
import net.ildar.wurm.annotations.BotInfo;

@BotInfo(name = "Container Item Getter", description = "Retrieves items from containers", abbreviation = "cig")
public class ContainerItemGetterBot extends Bot
{
    final Set<String> items = ConcurrentHashMap.newKeySet();
    final Set<InventoryListComponent> sources = ConcurrentHashMap.newKeySet();
    volatile boolean verbose = false;
    
    public ContainerItemGetterBot()
    {
        timeout = 5000;
        registerInputHandler(Inputs.a, this::addItem);
        registerInputHandler(Inputs.c, input -> clearItems());
        registerInputHandler(Inputs.ss, input -> addSource());
        registerInputHandler(Inputs.cs, input -> clearSources());
        registerInputHandler(Inputs.v, input -> toggleVerbose());
    }
    
    @Override
    public void work() throws Exception
    {
        InventoryListComponent playerInv = WurmHelper.hud.getInventoryWindow().getInventoryListComponent();
        InventoryMetaItem playerInvRoot = Utils.getRootItem(playerInv);
        if (playerInvRoot == null) {
            Utils.consolePrint("Could not get player inventory root item!");
            deactivate();
            return;
        }
        long playerInvID = playerInvRoot.getId();
        
        List<InventoryMetaItem> srcItems = new ArrayList<>();
        while(isActive())
        {
            waitOnPause();
            
            while(isActive() && (items.size() == 0 || sources.size() == 0))
            {
                if(verbose)
                    Utils.consolePrint(
                        "Bot waiting for items/sources (items empty? %s, sources empty? %s)",
                        items.size() == 0,
                        sources.size() == 0
                    );
                
                sleep(2500);
            }
            if(!isActive()) break;
            
            for(InventoryListComponent src: sources)
            {
                InventoryMetaItem srcRoot = Utils.getRootItem(src);
                if(srcRoot == null)
                {
                    // the source window was closed
                    sources.remove(src);
                    Utils.consolePrint("A source container is no longer available and was removed");
                    continue;
                }
                
                if(verbose)
                    Utils.consolePrint(
                        "Checking container %s for items to grab",
                        srcRoot.getBaseName()
                    );
                
                srcItems.clear();
                for(String name: items)
                    for(InventoryMetaItem found: Utils.getInventoryItems(src, name))
                        // not the container itself, and not twice when several names match
                        if(found.getId() != srcRoot.getId() && srcItems.stream().noneMatch(have -> have.getId() == found.getId()))
                            srcItems.add(found);
                
                if(verbose)
                    Utils.consolePrint(
                        "=> %s",
                        srcItems
                            .stream()
                            .map(item -> item.getBaseName())
                            .collect(Collectors.groupingBy(x -> x, Collectors.counting()))
                            .entrySet()
                            .stream()
                            // backwards for desceneding count
                            .sorted((l, r) -> r.getValue().compareTo(l.getValue()))
                            .map(e -> String.format(
                                "%dx %s",
                                e.getValue(),
                                e.getKey()
                            ))
                            .collect(Collectors.joining(", "))
                    );
                
                long[] ids = Utils.getItemIds(srcItems);
                if(ids.length == 0)
                    continue;
                WurmHelper.hud.getWorld().getServerConnection().sendMoveSomeItems(playerInvID, ids);
                if(verbose)
                    Utils.consolePrint("Requested move of %d items", ids.length);
            }
            
            sleep(timeout);
        }
    }
    
    void addItem(String[] args)
    {
        List<String> itemNames = parseNameList(args);
        if(itemNames.isEmpty())
        {
            printInputKeyUsageString(Inputs.a);
            return;
        }
        
        items.addAll(itemNames);
        Utils.consolePrint(
            "Getting: %s",
            String.join(", ", items)
        );
    }
    
    void clearItems()
    {
        items.clear();
        reportSetting("Items", "none");
    }
    
    void addSource()
    {
        WurmComponent inventoryComponent = Utils.getTargetComponent(c -> c instanceof ItemListWindow || c instanceof InventoryWindow);
        if(inventoryComponent == null)
        {
            Utils.consolePrint("Couldn't find an open container");
            return;
        }
        
        InventoryListComponent listComponent;
        try
        {
            listComponent = Utils.getField(inventoryComponent, "component");
        }
        catch(Exception err)
        {
            Utils.consolePrint("Couldn't get container's ListComponent");
            err.printStackTrace();
            return;
        }
        
        if(Utils.getRootItem(listComponent) == null)
        {
            Utils.consolePrint("ListComponent has no root item?");
            return;
        }
        
        sources.add(listComponent);
        Utils.feedback("Added source container \"%s\"", Utils.getRootItem(listComponent).getBaseName());
        Utils.consolePrint("Source containers are: %s", describeSources());
    }
    
    void clearSources()
    {
        sources.clear();
        reportSetting("Sources", "none");
    }
    
    void toggleVerbose()
    {
        verbose = !verbose;
        reportToggle("Verbose", verbose);
    }
    
    String describeSources()
    {
        List<String> names = new ArrayList<>();
        for(InventoryListComponent lc: sources)
        {
            InventoryMetaItem root = Utils.getRootItem(lc);
            if(root != null)
                names.add(root.getBaseName());
        }
        return names.isEmpty() ? "none" : String.join(", ", names);
    }
    
    @Override
    void describeSettings(List<String> lines)
    {
        lines.add("Items: " + (items.isEmpty() ? "none" : String.join(", ", items)));
        lines.add("Sources: " + describeSources());
        lines.add("Verbose: " + onOff(verbose));
    }
    
    enum Inputs implements InputKey
    {
        a("Add Item", "Add item names to be pulled. Separate several names with commas", "<item name>"),
        c("Clear Items", "Clear list of items to pull (\"c\" means clicks in most other bots; \"clear\" also works here)", "", "clear"),
        ss("Add Source", "Add the container window under the mouse to the sources to pull from (several can be added; \"as\" also works)", "", "as"),
        cs("Clear Sources", "Clear list of source containers", ""),
        v("Verbose", "Toggle verbose messages", ""),
        ;

        private final KeyInfo keyInfo;

        Inputs(String fullName, String description, String usage, String... aliases) {
            keyInfo = new KeyInfo(fullName, description, usage, aliases);
        }

        @Override
        public KeyInfo keyInfo() {
            return keyInfo;
        }
    }
}
