package org.gotti.wurmonline.clientmods.livehudmap;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.gotti.wurmonline.clientmods.livehudmap.renderer.MapRendererCave;
import org.gotti.wurmonline.clientmods.livehudmap.renderer.RenderType;
import org.gotti.wurmunlimited.modloader.ReflectionUtil;
import org.gotti.wurmunlimited.modloader.classhooks.HookManager;
import org.gotti.wurmunlimited.modloader.classhooks.InvocationHandlerFactory;
import org.gotti.wurmunlimited.modloader.interfaces.Configurable;
import org.gotti.wurmunlimited.modloader.interfaces.Initable;
import org.gotti.wurmunlimited.modloader.interfaces.PreInitable;
import org.gotti.wurmunlimited.modloader.interfaces.WurmClientMod;
import org.gotti.wurmunlimited.modsupport.console.ConsoleListener;
import org.gotti.wurmunlimited.modsupport.console.ModConsole;

import com.wurmonline.client.game.World;
import com.wurmonline.client.renderer.gui.HeadsUpDisplay;
import com.wurmonline.client.renderer.gui.LiveMapWindow;
import com.wurmonline.client.renderer.gui.MainMenu;
import com.wurmonline.client.renderer.gui.WurmComponent;
import com.wurmonline.client.settings.SavePosManager;

public class LiveHudMapMod implements WurmClientMod, Initable, PreInitable, Configurable, ConsoleListener {

	private static Logger logger = Logger.getLogger(LiveHudMapMod.class.getName());
	
	private boolean hiResMap = false;
	private boolean showHiddenOre = false;
	private int mapSize = LiveMapWindow.DEFAULT_SIZE;
	
	private Object liveMap;
	
	@Override
	public void configure(Properties properties) {
		hiResMap = Boolean.valueOf(properties.getProperty("hiResMap", String.valueOf(hiResMap)));
		showHiddenOre = Boolean.valueOf(properties.getProperty("showHiddenOre", String.valueOf(showHiddenOre)));
		
		logger.log(Level.INFO, "hiResMap: " + hiResMap);
		logger.log(Level.INFO, "showHiddenOre: " + showHiddenOre);

		RenderType.highRes = hiResMap;
		MapRendererCave.showHiddenOre = showHiddenOre;

		mapSize = LiveHudMapCommands.parseMapSize(properties.getProperty("mapSize"));
		java.awt.Color marker = LiveHudMapCommands.parseMarkerColor(properties.getProperty("markerColor"));
		if (marker != null) {
			RenderType.markerColor = marker;
		} else if (properties.getProperty("markerColor") != null) {
			logger.log(Level.WARNING, "markerColor=" + properties.getProperty("markerColor") + " is not R,G,B; the marker stays red");
		}
		logger.log(Level.INFO, "mapSize: " + mapSize + ", markerColor: " + RenderType.markerColor);
	}

	@Override
	public void preInit() {
	}

	@Override
	public void init() {

		// com.wurmonline.client.renderer.gui.HeadsUpDisplay.init(int, int)
		HookManager.getInstance().registerHook("com.wurmonline.client.renderer.gui.HeadsUpDisplay", "init", "(II)V",
				new InvocationHandlerFactory() {

					@Override
					public InvocationHandler createInvocationHandler() {
						return new InvocationHandler() {

							@Override
							public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
								method.invoke(proxy, args);

								initLiveMap((HeadsUpDisplay) proxy);

								return null;
							}
						};
					}
				});

		ModConsole.addConsoleListener(this);
	}
	
	private void initLiveMap(HeadsUpDisplay hud) {
		try {
			World world = ReflectionUtil.getPrivateField(hud, ReflectionUtil.getField(hud.getClass(), "world"));

			LiveMapWindow liveMapWindow = new LiveMapWindow(world, mapSize);
			liveMap = liveMapWindow;

			MainMenu mainMenu = ReflectionUtil.getPrivateField(hud, ReflectionUtil.getField(hud.getClass(), "mainMenu"));
			mainMenu.registerComponent("Live map", liveMapWindow);

			List<WurmComponent> components = ReflectionUtil.getPrivateField(hud, ReflectionUtil.getField(hud.getClass(), "components"));
			components.add(liveMapWindow);

			SavePosManager savePosManager = ReflectionUtil.getPrivateField(hud, ReflectionUtil.getField(hud.getClass(), "savePosManager"));
			savePosManager.registerAndRefresh(liveMapWindow, "livemapwindow");
			liveMapWindow.hideOnStart(hud);
		}
		catch (IllegalArgumentException | IllegalAccessException | ClassCastException | NoSuchFieldException e) {
			throw new RuntimeException(e);
		}
	}
	
	@Override
	public boolean handleInput(String string, Boolean silent) {
		if (!(liveMap instanceof LiveMapWindow)) {
			return false;
		}
		LiveMapWindow window = (LiveMapWindow) liveMap;
		LiveHudMapCommands.Command command = LiveHudMapCommands.parse(string);
		if (command == null) {
			return false;
		}
		switch (command.action) {
		case TOGGLE:
			window.toggle();
			break;
		case ZOOM_IN:
			window.zoom(true);
			window.printToConsole("Live map: zoomed in");
			break;
		case ZOOM_OUT:
			window.zoom(false);
			window.printToConsole("Live map: zoomed out");
			break;
		case VIEW:
			window.setSurfaceView(command.view);
			window.printToConsole("Live map: " + LiveHudMapCommands.viewName(command.view) + " view");
			break;
		default:
			for (String line : LiveHudMapCommands.USAGE) {
				window.printToConsole(line);
			}
		}
		return true;
	}

}
