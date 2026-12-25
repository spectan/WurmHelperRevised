package net.ildar.wurm.bot;

import java.io.Serializable;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.RMISocketFactory;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

import com.wurmonline.client.console.WurmConsole;
import com.wurmonline.client.game.World;
import com.wurmonline.client.game.inventory.InventoryMetaItem;
import com.wurmonline.client.renderer.PickableUnit;
import com.wurmonline.client.renderer.TilePicker;
import com.wurmonline.client.renderer.cave.CaveWallPicker;
import com.wurmonline.client.renderer.cell.CreatureCellRenderable;
import com.wurmonline.client.renderer.gui.CreationFrame;
import com.wurmonline.client.renderer.gui.CreationWindow;
import com.wurmonline.client.renderer.gui.HeadsUpDisplay;
import com.wurmonline.client.renderer.gui.TargetWindow;
import com.wurmonline.mesh.Tiles;
import com.wurmonline.shared.constants.PlayerAction;

import net.ildar.wurm.BotController;
import net.ildar.wurm.Utils;
import net.ildar.wurm.WurmHelper;
import net.ildar.wurm.annotations.BotInfo;
import net.ildar.wurm.bot.MinerBot.Direction;

import static net.ildar.wurm.Utils.printExceptions;

@BotInfo(name = "RMI", description = "Remotely control other clients", abbreviation = "rmi")
public class RMIBot extends Bot implements BotServer, BotClient, Executor
{
    final HeadsUpDisplay hud = WurmHelper.hud;
    
    // looked up when needed so that constructing the bot (e.g. to configure it before it starts) has no side effects
    World world()
    {
        return hud.getWorld();
    }
    
    static final String registryPrefix = RMIBot.class.getSimpleName();
    String registryHost = "127.0.43.7";
    int registryPort = 0x2B07;
    
    ArrayBlockingQueue<Runnable> oneshotTasks = new ArrayBlockingQueue<>(32, false);
    ArrayList<ScheduledTask> scheduledTasks = new ArrayList<>();
    
    // server fields
    ClientSet clients;
    Registry serverRegistry;
    
    boolean syncTarget;
    static final long syncTargetDelay = 500; // doesn't need to be as fine grained
    boolean syncPosition;
    boolean syncHeading;
    boolean syncTargetRunning; // guards against scheduling more than one syncTargetTask loop
    private boolean syncTargetRescheduled;
    boolean syncPositionRunning; // guards against scheduling more than one syncPositionTask loop
    long syncDelay = 50;
    
    // client fields
    Registry clientRegistry;
    long shovelID = -10;
    long pickaxeID = -10;
    
    boolean isServer()
    {
        return serverRegistry != null;
    }
    
    boolean isClient()
    {
        return clientRegistry != null;
    }
    
    static RegistryAddress parseRegistryAddress(String value) {
        String[] pair = value.split(":", 2);
        if(pair.length != 2 || pair[0].isEmpty() || pair[1].isEmpty())
            throw new IllegalArgumentException("Expected host:port");

        return new RegistryAddress(pair[0], Integer.parseInt(pair[1]));
    }

    static class RegistryAddress {
        final String host;
        final int port;

        RegistryAddress(String host, int port) {
            this.host = host;
            this.port = port;
        }
    }
    
    public RMIBot()
    {
        registerInputHandler(
            Inputs.s,
            input -> { if(requireRunning()) printExceptions(
                () -> toggleServerMode(),
                "Got %s when toggling server mode: %s"
            ); }
        );
        registerInputHandler(
            Inputs.c,
            input -> { if(requireRunning()) printExceptions(
                () -> toggleClientMode(),
                "Got %s when toggling client mode: %s"
            ); }
        );
        registerInputHandler(
            Inputs.sl,
            input -> { if(requireRunning()) printExceptions(
                () -> serverListClients(),
                "Got %s when listing clients: %s"
            ); }
        );
        registerInputHandler(
            Inputs.slr,
            input -> { if(requireRunning()) printExceptions(
                () -> serverRefreshClients(),
                "Got %s when refreshing clients: %s"
            ); }
        );
        registerInputHandler(
            Inputs.sr,
            input -> { if(requireRunning()) printExceptions(
                () -> serverRun(input),
                "Got %s when running server command: %s"
            ); }
        );
        registerInputHandler(Inputs.regaddr, this::setRegistryAddress);
    }
    
    @Override
    void describeSettings(List<String> lines)
    {
        lines.add(String.format("Registry address: %s:%d", registryHost, registryPort));
        lines.add("Mode: " + (isServer() ? "server" : isClient() ? "client" : "off"));
        lines.add("Target sync: " + onOff(syncTarget));
        lines.add("Position sync: " + onOff(syncPosition));
        lines.add("Heading sync: " + onOff(syncHeading));
        lines.add("Sync delay: " + syncDelay + " ms");
    }
    
    @Override
    public void setPaused()
    {
        Utils.consolePrint("%s cannot be paused", getClass().getSimpleName());
    }
    
    @Override
    public synchronized void setResumed()
    {
        Utils.consolePrint("%s cannot be paused", getClass().getSimpleName());
    }
    
    @Override
    public void execute(Runnable task)
    {
        tryExecute(task);
    }
    
    // queue the task, returning false when the queue is full and the task was dropped
    synchronized boolean tryExecute(Runnable task)
    {
        if(!oneshotTasks.offer(task))
        {
            Utils.consolePrint("%s: task queue is full, dropping task", getClass().getSimpleName());
            return false;
        }
        notify();
        return true;
    }
    
    synchronized void schedule(Runnable task, long msecs)
    {
        // Utils.consolePrint("Scheduling %s for %sms from now", task, msecs);
        final long now = System.currentTimeMillis();
        scheduledTasks.add(new ScheduledTask(task, now + msecs));
        notify();
    }
    
    @Override
    void work() throws Exception
    {
        try
        {
            ArrayList<ScheduledTask> expiredTasks = new ArrayList<>();
            
            while(isActive())
            {
                try
                {
                    synchronized(this)
                    {
                        while(scheduledTasks.isEmpty() && oneshotTasks.isEmpty())
                            wait();
                    
                        long now = System.currentTimeMillis();
                        expiredTasks.clear();
                        for(ScheduledTask task: scheduledTasks)
                            if(task.triggerTime <= now)
                                // copy tasks so we can remove them while iterating
                                expiredTasks.add(task);
                        for(ScheduledTask task: expiredTasks)
                        {
                            scheduledTasks.remove(task);
                            task.task.run();
                        }
                        
                        // current oneshots may queue subsequent oneshots, but those should be run next iteration
                        int oneshotsToRun = oneshotTasks.size();
                        while(oneshotsToRun-- > 0)
                            oneshotTasks.remove().run();
                        
                        final long nextTaskTime = scheduledTasks
                            .stream()
                            .map(task -> task.triggerTime)
                            .min(Comparator.comparingLong(x -> x))
                            .orElse(Long.MAX_VALUE)
                        ;
                        now = System.currentTimeMillis();
                        while(
                            oneshotTasks.size() == 0 && // don't sleep if there are pending oneshots
                            nextTaskTime - now > 0
                        )
                        {
                            // there should probably be a synchronized block around here
                            wait(Math.max(0, nextTaskTime - now));
                            now = System.currentTimeMillis();
                        }
                    }
                }
                catch(InterruptedException err)
                {
                    break;
                }
                catch(Exception err)
                {
                    Utils.consolePrint(
                        "%s: Got %s when running tasks: %s",
                        getClass().getSimpleName(),
                        err.getClass().getName(),
                        err.getMessage()
                    );
                    err.printStackTrace();
                }
            }
        }
        finally
        {
            printExceptions(() -> {
                if(isClient()) toggleClientMode();
                if(isServer()) toggleServerMode();
            }, "Got %1$s when deactivating: %2$s");
            Utils.consolePrint("%s shut down", getClass().getSimpleName());
        }
    }
    
    void toggleServerMode() throws Exception
    {
        if(isClient())
        {
            Utils.consolePrint("Can't enable server mode while client mode is enabled");
            return;
        }
        
        if(isServer())
        {
            for(String name: serverRegistry.list())
            {
                if(!name.startsWith(registryPrefix))
                    continue; // the server's own binding is removed below
                printExceptions(
                    () -> serverRegistry.unbind(name),
                    "Got %1$s when unbinding client %3$s: %2$s",
                    name
                );
            }
            
            clients = null;
            syncTarget = false; // kill syncTargetTask
            syncPosition = false; // kill syncPositionTask
            syncHeading = false;
            
            printExceptions(
                () -> serverRegistry.unbind("BotServer"),
                "Got %s when unbinding server: %s"
            );
            printExceptions(
                () -> UnicastRemoteObject.unexportObject(this, true),
                "Got %s when unexporting server: %s"
            );
            
            printExceptions(
                () -> UnicastRemoteObject.unexportObject(serverRegistry, true),
                "Got %s when unexporting registry: %s"
            );
            serverRegistry = null;
            
            reportToggle("Server mode", false, "RMI registry shut down");
            return;
        }
        
        serverRegistry = LocateRegistry.createRegistry(
            registryPort,
            RMISocketFactory.getDefaultSocketFactory(),
            port -> new ServerSocket(port, 16, InetAddress.getByName(registryHost))
        );
        
        try
        {
            Remote stub = UnicastRemoteObject.exportObject(this, 0);
            serverRegistry.bind("BotServer", stub);
            
            clients = new ClientSet();
        }
        catch(Exception err)
        {
            // don't stay half-enabled: isServer() would be true with nothing registered
            printExceptions(() -> UnicastRemoteObject.unexportObject(this, true), "Got %s when unexporting server: %s");
            printExceptions(() -> UnicastRemoteObject.unexportObject(serverRegistry, true), "Got %s when unexporting registry: %s");
            serverRegistry = null;
            clients = null;
            throw err;
        }
        
        reportToggle("Server mode", true, String.format("RMI registry running at %s:%d", registryHost, registryPort));
    }
    
    void toggleClientMode() throws Exception
    {
        if(isServer())
        {
            Utils.consolePrint("Can't enable client mode while server mode is enabled");
            return;
        }
        
        final String regName = String.format("%s_%s", registryPrefix, getPlayerName());
        
        if(isClient())
        {
            printExceptions(
                () -> clientRegistry.unbind(regName),
                "Got %s when unbinding client: %s"
            );
            printExceptions(
                () -> UnicastRemoteObject.unexportObject(this, true),
                "Got %s when unexporting client: %s"
            );
            printExceptions(
                () -> ((BotServer)clientRegistry.lookup("BotServer")).onClientLeave(getPlayerName()),
                "Got %s when notifying server about client disconnect: %s"
            );
            clientRegistry = null;
            
            reportToggle("Client mode", false);
            return;
        }
        
        clientRegistry = LocateRegistry.getRegistry(registryHost, registryPort);
        try
        {
            Remote stub = UnicastRemoteObject.exportObject(this, 0);
            clientRegistry.bind(regName, stub);
            reportToggle("Client mode", true);
            ((BotServer)clientRegistry.lookup("BotServer")).onClientJoin(getPlayerName());
        }
        catch(Exception err)
        {
            // e.g. no server running: don't stay half-enabled
            printExceptions(() -> clientRegistry.unbind(regName), "Got %s when unbinding client: %s");
            printExceptions(() -> UnicastRemoteObject.unexportObject(this, true), "Got %s when unexporting client: %s");
            clientRegistry = null;
            throw err;
        }
    }
    
    void serverRefreshClients() throws Exception
    {
        if(!isServer())
        {
            Utils.consolePrint("This command can only be used in server mode");
            return;
        }
        assert clients != null;
        
        clients.refreshRemotes(serverRegistry);
    }
    
    void serverListClients() throws Exception
    {
        if(!isServer())
        {
            Utils.consolePrint("This command can only be used in server mode");
            return;
        }
        assert clients != null;
        
        String allNames = clients.getPlayerName();
        if(allNames.length() > 0)
            Utils.consolePrint("Clients: %s", allNames);
        else
            Utils.consolePrint("No clients");
    }
    
    void serverRun(String[] args) throws Exception
    {
        if(!isServer())
        {
            Utils.consolePrint("This command can only be used in server mode");
            return;
        }
        
        if(args == null || args.length == 0)
        {
            Utils.consolePrint("Must specify a subcommand");
            return;
        }
        
        final int mouseX = Utils.getGuiMouseX();
        final int mouseY = Utils.getGuiMouseY();
        final PickableUnit hoveredUnit = world().getCurrentHoveredObject();
        
        switch(args[0].toLowerCase())
        {
            case "help":
            {
                final String botKeyword = BotController.getInstance().getBotRegistration(this.getClass()).getAbbreviation();
                final String cmdKeyword = Inputs.sr.getName();
                
                Utils.consolePrint(
                    "bot %s %s exec [@characterName] <cmd1 [# cmd2...]> (## for a literal #) -- clients (or only named client,) but not master, execute given commands",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s action <action id> [target id] -- everyone performs action on target (defaults to hovered item/creature/tile)",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s attack -- everyone targets hovered creature",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s synctarget -- everyone continuously targets one creature, from list of all creatures anybody is attacking (ignores synctime)",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s syncpos -- clients have position continuously synced with master",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s synclook -- clients have orientation continuously synced with master",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s synctime -- set interval (msecs) for position/heading synchronization",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s embark -- clients (+ master as driver) embark onto hovered vehicle",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s disembark -- everyone disembarks their current vehicle",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s dig -- everyone shovels up resources",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s level -- everyone levels out hovered tile",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s mine <f/u/d/v> -- everyone mines hovered wall in specified direction " +
                    "(as in MinerBot, or floor/ceiling with `v`)",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s eat -- everyone eats the hovered food item",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s drink -- everyone drinks the hovered water tile/item",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s addtocrafting -- everyone adds the hovered item to crafting window",
                    botKeyword, cmdKeyword
                );
                Utils.consolePrint(
                    "bot %s %s clearcrafting -- everyone clears both slots in crafting window",
                    botKeyword, cmdKeyword
                );
                break;
            }
            
            case "exec":
            {
                String[] cmdBits = Arrays.copyOfRange(args, 1, args.length);
                String target = null;
                
                if(cmdBits.length > 0 && cmdBits[0].startsWith("@"))
                {
                    target = cmdBits[0].substring(1).toLowerCase();
                    cmdBits = Arrays.copyOfRange(cmdBits, 1, cmdBits.length);
                }
                
                if(cmdBits.length == 0 || target != null && target.length() == 0)
                {
                    Utils.consolePrint("Bad arguments");
                    break;
                }
                
                String[] commands = String.join(" ", cmdBits).split("(?<!#)#(?!#)");
                for(int index = 0; index < commands.length; index++)
                    commands[index] = commands[index].replace("##", "#");
                
                if(target == null)
                    clients.execCmds(commands);
                else
                {
                    boolean found = false;
                    for(BotClient remote: clients.remotes)
                        if(remote.getPlayerName().equalsIgnoreCase(target))
                        {
                            found = true;
                            remote.execCmds(commands);
                        }
                    
                    if(!found)
                        Utils.consolePrint("Couldn't find a player with name `%s`", target);
                }
                break;
            }
            
            case "action":
            {
                if(args.length < 2)
                {
                    Utils.consolePrint("Expected action number");
                    return;
                }
                
                short actionID;
                try
                {
                    actionID = Short.parseShort(args[1]);
                }
                catch(NumberFormatException err)
                {
                    Utils.consolePrint("`%s` is not a 16 bit integer", args[1]);
                    break;
                }
                
                long[] targets = hud.getCommandTargetsFrom(mouseX, mouseY);
                if(targets == null || targets.length == 0)
                {
                    if(hoveredUnit != null)
                        targets = new long[]{hoveredUnit.getId()};
                    else
                    {
                        Utils.consolePrint("Not hovering over any item/creature/tile");
                        break;
                    }
                }
                
                genericAction(actionID, targets[0]);
                clients.genericAction(actionID, targets[0]);
                
                break;
            }
            
            // case "select": // TODO: sync everyone's selection (select bar) with server, for commands
            
            // TODO: everyone cancels all actions
            // it might be better to hook into the stop binding directly (somehow) and relay them
            // case "stop":
            
            case "attack":
            {
                if(hoveredUnit == null || !(hoveredUnit instanceof CreatureCellRenderable))
                {
                    Utils.consolePrint("Not hovering over creature");
                    break;
                }
                
                attack(hoveredUnit.getId());
                clients.attack(hoveredUnit.getId());
                break;
            }
            
            case "synctarget":
            {
                syncTarget = !syncTarget;
                if(syncTarget)
                    startSyncTargetTask();
                
                Utils.feedback(
                    "Target synchronization %s",
                    onOff(syncTarget)
                );
                break;
            }
            
            case "syncpos":
            {
                syncPosition = !syncPosition;
                if(syncPosition)
                    startSyncPositionTask();
                
                Utils.feedback(
                    "Position synchronization %s",
                    onOff(syncPosition)
                );
                break;
            }
            
            case "synclook":
            {
                syncHeading = !syncHeading;
                if(syncHeading)
                    startSyncPositionTask();
                
                Utils.feedback(
                    "Heading synchronization %s",
                    onOff(syncHeading)
                );
                break;
            }
            
            case "synctime":
            {
                if(args.length < 2)
                {
                    Utils.consolePrint("Current sync delay is %dms", syncDelay);
                    break;
                }
                
                try
                {
                    long newDelay = Long.parseLong(args[1]);
                    if(newDelay <= 0)
                    {
                        Utils.consolePrint("Timeout must be > 0!");
                        break;
                    }
                    syncDelay = newDelay;
                    reportSetting("Sync delay", syncDelay + " ms");
                }
                catch(NumberFormatException err)
                {
                    Utils.consolePrint("`%s` is not an integer", args[1]);
                    break;
                }
                break;
            }
            
            case "embark":
            {
                if(hoveredUnit == null || !(hoveredUnit instanceof CreatureCellRenderable))
                {
                    Utils.consolePrint("Not hovering over vehicle");
                    break;
                }
                
                long id = hoveredUnit.getId();
                hud.sendAction(PlayerAction.EMBARK_DRIVER, id);
                clients.embark(id);
                break;
            }
            
            case "disembark":
            {
                disembark();
                clients.disembark();
                break;
            }
            
            case "dig":
            {
                dig();
                clients.dig();
                break;
            }
            
            case "level":
            {
                if(hoveredUnit == null || !(hoveredUnit instanceof TilePicker))
                {
                    Utils.consolePrint("Not hovering over any tile");
                    return;
                }
                
                final long tileID = hoveredUnit.getId();
                level(tileID);
                clients.level(tileID);
                
                break;
            }
            
            case "mine":
            {
                final String strDir = args.length >= 2 ? args[1].toLowerCase() : "f";
                final Direction direction = Direction.getByAbbreviation(strDir);
                
                // vertical mining has its own "direction" to guard against wayward mining actions mucking up e.g. smooth floors
                final boolean targetingVertical = strDir.equalsIgnoreCase("v"); // what the user *wants* to target
                
                if(direction == Direction.UNKNOWN && !targetingVertical)
                {
                    Utils.consolePrint("Unkown mining direction `%s` (expecting f/u/d/v)", args[1]);
                    return;
                }
                
                if(hoveredUnit == null || !(hoveredUnit instanceof CaveWallPicker))
                {
                    Utils.consolePrint("Not hovering over any cave tile");
                    return;
                }
                
                // what the user is *actually* hovering over
                final boolean targetedVertical = ((CaveWallPicker)hoveredUnit).getWallId() < 2; // ids 0,1 are floor/ceiling
                
                // FIXME: even with this check there's been unwanted floor mining
                // possibly need to also check on clients, the wall ID may get reused for the floor?
                // reminder: a similar fix should also apply to MinerBot
                if(targetingVertical != targetedVertical)
                {
                    Utils.consolePrint(
                        "Direction mismatch: direction is %s but hovering over %s%s",
                        targetingVertical ? "floor/ceiling" : "walls",
                        targetedVertical ? "floor/ceiling" : "a wall",
                        targetedVertical ? " (did you mean to use `v` as the direction?)" : ""
                    );
                    return;
                }
                
                final long wallID = hoveredUnit.getId();
                mine(wallID, direction);
                clients.mine(wallID, direction);
                break;
            }
            
            case "eat":
            {
                long[] targets = hud.getCommandTargetsFrom(mouseX, mouseY);
                if(targets == null || targets.length == 0)
                {
                    Utils.consolePrint("Not hovering over any items");
                    break;
                }
                
                genericAction((short)182, targets[0]); // no PlayerAction constant for eat/drink for some reason
                clients.genericAction((short)182, targets[0]);
                break;
            }
            
            case "drink":
            {
                long[] targets = hud.getCommandTargetsFrom(mouseX, mouseY);
                long target;
                if(targets != null && targets.length > 0)
                    target = targets[0];
                else
                {
                    if(hoveredUnit != null)
                        target = hoveredUnit.getId();
                    else
                    {
                        Utils.consolePrint("Not hovering over any item/tile");
                        break;
                    }
                }
                
                genericAction((short)183, target);
                clients.genericAction((short)183, target);
                break;
            }
            
            // TODO: clients answer a question (BML window)
            // need to investigate whether this is even feasible
            // case "bml": // maybe "question"
            
            case "addtocrafting":
            {
                if(hoveredUnit == null)
                {
                    Utils.consolePrint("Not hovering over anything");
                    return;
                }
                
                final short actionID = PlayerAction.ADD_TO_CRAFTING_WINDOW.getId();
                final long target = hoveredUnit.getId();
                genericAction(actionID, target);
                clients.genericAction(actionID, target);
                break;
            }
            
            case "clearcrafting":
            {
                clearCrafting();
                clients.clearCrafting();
                break;
            }
            
            default:
                Utils.consolePrint("Unknown subcommand `%s`", args[0]);
        }
    }
    
    void setRegistryAddress(String[] args)
    {
        if(isServer() || isClient())
        {
            Utils.consolePrint(
                "Can't change registry address while server/client mode is enabled"
            );
            return;
        }
        
        if(args == null || args.length != 1)
        {
            printInputKeyUsageString(Inputs.regaddr);
            return;
        }
        
        try
        {
            RegistryAddress address = parseRegistryAddress(args[0]);
            registryPort = address.port;
            registryHost = address.host;
            reportSetting("Registry address", registryHost + ":" + registryPort);
        }
        catch(IllegalArgumentException err)
        {
            Utils.consolePrint("Couldn't parse registry address: %s", err.getMessage());
        }
    }

    private enum Inputs implements Bot.InputKey
    {
        s("Server", "Toggle server mode, allowing sending commands to other characters. Needs the bot running. (\"s\" means stamina in most other bots; \"server\" also works)", "", "srv"),
        c("Client", "Toggle client mode, allowing remote control of this character. Needs the bot running. (\"c\" means clicks in most other bots; \"client\" also works)", "", "cli"),
        
        sl("Server List", "Server mode: list known clients", ""),
        slr("Server Refresh", "Server mode: refresh list of clients", ""),
        sr("Server Dispatch", "Server mode: dispatch a command to every character. Use `sr help` to list the subcommands", "<subcommand> [<args>]"),
        
        regaddr("Registry Address", "Set hostname and port of RMI registry. Change it before turning on server/client mode", "<host>:<port>"),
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
    
    // tasks run while holding this object's monitor (see work()), so this check can't race with the loop ending
    synchronized void startSyncTargetTask()
    {
        if(syncTargetRunning)
            return;
        syncTargetRunning = tryExecute(this::syncTargetTask);
    }
    
    private void scheduleSyncTarget(long msecs)
    {
        schedule(this::syncTargetTask, msecs);
        syncTargetRescheduled = true;
    }
    
    void syncTargetTask()
    {
        syncTargetRescheduled = false;
        try
        {
            syncTargetStep();
        }
        finally
        {
            // let synctarget start the loop again if it ended for any reason
            if(!syncTargetRescheduled)
                syncTargetRunning = false;
        }
    }
    
    private void syncTargetStep()
    {
        if(!syncTarget) return;
        printExceptions(
            () -> {
                ArrayList<CombatInfo> infos = new ArrayList<>();
                infos.add(getCombatInfo());
                for(BotClient remote: clients.remotes)
                {
                    // a client that closed without leaving would otherwise end the whole synchronization
                    try
                    {
                        infos.add(remote.getCombatInfo());
                    }
                    catch(RemoteException e)
                    {
                        Utils.consolePrint("Skipping an unreachable client in target synchronization: %s", e.getMessage());
                    }
                }

                final Set<Long> targetSet = infos
                    .stream()
                    .map(info -> info.target)
                    .collect(Collectors.toSet())
                ;
                final boolean allTargetingSame = targetSet.size() == 1;
                targetSet.removeIf(x -> x < 0);
                if(allTargetingSame || targetSet.size() == 0)
                {
                    scheduleSyncTarget(syncTargetDelay);
                    return;
                }
                
                // TODO: everyone should target the creature damaging the most hurt player
                // but need to parse `CombatInfo.opponent`
                /*CombatInfo mostHurtPlayer = infos
                    .stream()
                    .min((l, r) -> Float.compare(l.playerHealth, r.playerHealth))
                    .get()
                ;
                long target = mostHurtPlayer.opponent;
                if(target == -10) // the most hurt player isn't actually fighting anything
                {
                    Utils.consolePrint("Choosing semi random target");
                    target = targetSet.iterator().next();
                }*/
                // temp: prefer master's target
                long target = infos.get(0).target;
                if(target < 0)
                    target = targetSet.iterator().next();
                
                attack(target);
                clients.attack(target);
                scheduleSyncTarget(syncTargetDelay + 1000); // wait for network roundtrip
            },
            "Got %s when running target synchronization: %s"
        );
    }
    
    // tasks run while holding this object's monitor (see work()), so this check can't race with the loop ending
    synchronized void startSyncPositionTask()
    {
        if(syncPositionRunning)
            return;
        syncPositionRunning = tryExecute(this::syncPositionTask);
    }
    
    void syncPositionTask()
    {
        boolean rescheduled = false;
        try
        {
            if(!syncPosition && !syncHeading)
                return;
            final float px = syncPosition ? world().getPlayerPosX() : -1;
            final float py = syncPosition ? world().getPlayerPosY() : -1;
            final float rx = syncHeading ? world().getPlayerRotX() : Float.NaN;
            final float ry = syncHeading ? world().getPlayerRotY() : Float.NaN;
            printExceptions(
                () -> clients.setPosAndHeading(px, py, rx, ry),
                "Got %s when setting clients' position: %s"
            );
            
            schedule(this::syncPositionTask, syncDelay);
            rescheduled = true;
        }
        finally
        {
            // let syncpos/synclook start the loop again if it ended for any reason
            if(!rescheduled)
                syncPositionRunning = false;
        }
    }
    
    @Override
    public void onClientJoin(String name)
    {
        Utils.consolePrint("Got new client: %s", name);
        printExceptions(
            () -> clients.refreshRemotes(serverRegistry),
            "Got %s when registering that client: %s"
        );
    }
    
    @Override
    public void onClientLeave(String name)
    {
        Utils.consolePrint("Client `%s` disconnected", name);
        printExceptions(
            () -> clients.refreshRemotes(serverRegistry),
            "Got %s when unregistering that client: %s"
        );
    }
    
    @Override
    public String getPlayerName()
    {
        return world().getPlayer().getPlayerName();
    }
    
    @Override
    public CombatInfo getCombatInfo() throws RemoteException
    {
        CreatureCellRenderable targetCreature;
        try
        {
            TargetWindow window = Utils.getField(hud, "targetWindow");
            targetCreature = Utils.getField(window, "creature");
        }
        catch(Exception err)
        {
            throw new RemoteException("Couldn't get target window or creature", err);
        }
        
        CombatInfo result = new CombatInfo();
        result.target = targetCreature == null ? -10 : targetCreature.getId();
        result.playerHealth = 1f - world().getPlayer().getDamage();
        return result;
    }
    
    @Override
    public void execCmds(String[] cmds) throws RemoteException
    {
        execute(() -> {
            WurmConsole console = world().getClient().getConsole();
            for(int index = 0; index < cmds.length; index++)
                console.handleInput(cmds[index], false);
        });
    }
    
    @Override
    public void genericAction(short actionID, long targetID) throws RemoteException
    {
        // remote calls arrive on an RMI thread; the game is touched from the bot thread
        execute(() -> {
            PlayerAction action = new PlayerAction(actionID, PlayerAction.ANYTHING, "", false);
            hud.sendAction(action, targetID);
        });
    }
    
    @Override
    public void setPosAndHeading(float x, float y, float rx, float ry) throws RemoteException
    {
        execute(() -> {
            if(x >= 0 && y >= 0)
                Utils.movePlayer(x, y);
            if(!Float.isNaN(rx) && !Float.isNaN(ry))
                Utils.turnPlayer(rx, ry);
        });
    }
    
    @Override
    public void embark(long vehicleID) throws RemoteException
    {
        execute(() -> hud.sendAction(PlayerAction.EMBARK_PASSENGER, vehicleID));
    }
    
    @Override
    public void disembark() throws RemoteException
    {
        execute(() -> {
            CreatureCellRenderable vehicle = world().getPlayer().getCarrierCreature();
            if(vehicle == null)
            {
                Utils.consolePrint("Got disembark request but not riding anything");
                return;
            }
            
            hud.sendAction(PlayerAction.DISEMBARK, vehicle.getId());
        });
    }

    @Override
    public void attack(long creatureID)
    {
        execute(() -> {
            hud.sendAction(PlayerAction.TARGET, creatureID);
            Utils.consolePrint("Attacking creature %s", creatureID);
        });
    }
    
    boolean locateShovel()
    {
        if(shovelID == -10)
        {
            InventoryMetaItem tool = Utils.locateToolItem("shovel");
            if(tool == null)
                return false;
            shovelID = tool.getId();
        }
        return true;
    }
    
    @Override
    public void dig() throws RemoteException
    {
        execute(() -> {
            if(!locateShovel())
                return;
            
            final int tx = (int) Math.floor(world().getPlayerPosX() / 4f);
            final int ty = (int) Math.floor(world().getPlayerPosY() / 4f);
            final long tileID = Tiles.getTileId(tx, ty, 0);
            world().getServerConnection().sendAction(shovelID, new long[]{tileID}, PlayerAction.DIG);
        });
    }
    
    @Override
    public void level(long tileID) throws RemoteException
    {
        execute(() -> {
            if(!locateShovel())
                return;
            
            world().getServerConnection().sendAction(shovelID, new long[]{tileID}, PlayerAction.LEVEL);
        });
    }
    
    @Override
    public void mine(long wallID, Direction direction) throws RemoteException
    {
        execute(() -> {
            if(pickaxeID == -10)
            {
                InventoryMetaItem tool = Utils.locateToolItem("pickaxe");
                if(tool == null)
                    return;
                else
                    pickaxeID = tool.getId();
            }
            
            world().getServerConnection().sendAction(
                pickaxeID,
                new long[]{wallID},
                direction.action
            );
        });
    }
    
    @Override
    public void clearCrafting() throws RemoteException
    {
        // the crafting window is only touched from the bot thread, so a failure is reported here, not to the caller
        execute(() -> {
            try
            {
                CreationWindow creationWindow = hud.getCreationWindow();
                CreationFrame source = Utils.getField(creationWindow, "source");
                CreationFrame target = Utils.getField(creationWindow, "target");
                
                source.clearGroundItem();
                target.clearGroundItem();
                source.clearItemList();
                target.clearItemList();
                source.clearTexture();
                target.clearTexture();
            }
            catch(Exception err)
            {
                Utils.consolePrint("Failed to clear crafting source/target: %s", err);
            }
        });
    }
}

final class ScheduledTask
{
    public Runnable task;
    public long triggerTime;
    
    public ScheduledTask(Runnable task, long triggerTime)
    {
        this.task = task;
        this.triggerTime = triggerTime;
    }
}

final class CombatInfo implements Serializable
{
    public long target;
    // TODO: have to parse this from event window status bar string
    // public long opponent;
    public float playerHealth; // (0 .. 1]
}

interface BotServer extends Remote
{
    void onClientJoin(String name) throws RemoteException;
    void onClientLeave(String name) throws RemoteException;
}

interface BotClient extends Remote
{
    String getPlayerName() throws RemoteException;
    CombatInfo getCombatInfo() throws RemoteException;
    
    void execCmds(String[] consoleCommands) throws RemoteException;
    void genericAction(short actionID, long targetID) throws RemoteException;
    void setPosAndHeading(float x, float y, float rx, float ry) throws RemoteException;
    
    void embark(long vehicleID) throws RemoteException;
    void disembark(/* tile ID? */) throws RemoteException;
    void attack(long creatureID) throws RemoteException;
    void dig() throws RemoteException;
    void level(long tileID) throws RemoteException;
    void mine(long wallID, MinerBot.Direction direction) throws RemoteException;
    void clearCrafting() throws RemoteException;
}

final class ClientSet implements BotClient
{
    // refreshed from RMI threads while being iterated by the bot thread, so swap in a whole new list
    public volatile List<BotClient> remotes = new CopyOnWriteArrayList<>();
    
    public void refreshRemotes(Registry registry) throws Exception
    {
        ArrayList<BotClient> newRemotes = new ArrayList<>();
        
        String[] names = registry.list();
        for(String name: names)
        {
            if(!name.startsWith(RMIBot.registryPrefix))
                continue;
            newRemotes.add((BotClient)registry.lookup(name));
        }
        remotes = new CopyOnWriteArrayList<>(newRemotes);
    }
    
    @Override
    public String getPlayerName() throws RemoteException
    {
        final List<BotClient> snapshot = remotes;
        String[] names = new String[snapshot.size()];
        
        int index = 0;
        for(BotClient remote: snapshot)
            names[index++] = remote.getPlayerName();
        
        return String.join(", ", names);
    }
    
    @Override
    public CombatInfo getCombatInfo() throws RemoteException
    {
        CombatInfo result = new CombatInfo();
        result.target = -10;
        result.playerHealth = 1f;

        boolean firstRemote = true;
        for(BotClient remote: remotes)
        {
            CombatInfo remoteInfo = remote.getCombatInfo();
            if(firstRemote)
            {
                result.target = remoteInfo.target;
                firstRemote = false;
            }
            else if(result.target != remoteInfo.target)
                result.target = -10;
            result.playerHealth = Math.min(result.playerHealth, remoteInfo.playerHealth);
        }

        return result;
    }
    
    @Override
    public void execCmds(String[] commands) throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.execCmds(commands);
    }
    
    @Override
    public void genericAction(short actionID, long targetID) throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.genericAction(actionID, targetID);
    }
    
    @Override
    public void setPosAndHeading(float x, float y, float rx, float ry) throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.setPosAndHeading(x, y, rx, ry);
    }
    
    @Override
    public void embark(long vehicleID) throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.embark(vehicleID);
    }
    
    @Override
    public void disembark() throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.disembark();
    }
    
    @Override
    public void attack(long creatureID) throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.attack(creatureID);
    }
    
    @Override
    public void dig() throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.dig();
    }
    
    @Override
    public void level(long tileID) throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.level(tileID);
    }
    
    @Override
    public void mine(long wallID, Direction direction) throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.mine(wallID, direction);
    }
    
    @Override
    public void clearCrafting() throws RemoteException
    {
        for(BotClient remote: remotes)
            remote.clearCrafting();
    }
}
