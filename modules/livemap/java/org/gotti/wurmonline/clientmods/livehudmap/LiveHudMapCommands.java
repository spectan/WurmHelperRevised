package org.gotti.wurmonline.clientmods.livehudmap;

import java.awt.Color;

import org.gotti.wurmonline.clientmods.livehudmap.renderer.RenderType;

import net.ildar.wurm.modules.Conventions;

/**
 * The live map's console commands and settings, parsed without touching the game (added in WurmHelper):
 * "toggle livemap" (the original command), "livemap zoom in|out", "livemap view flat|3d|topo",
 * and the mapSize / markerColor entries of livemap.properties.
 */
public final class LiveHudMapCommands {

	public enum Action { TOGGLE, ZOOM_IN, ZOOM_OUT, VIEW, USAGE }

	public static final class Command {
		public final Action action;
		/** for VIEW */
		public final RenderType view;

		Command(Action action, RenderType view) {
			this.action = action;
			this.view = view;
		}
	}

	public static final String[] USAGE = {
			"Usage: toggle livemap - open/close the live map window",
			"       livemap zoom {in|out} - zoom the map",
			"       livemap view {flat|3d|topo} - style of the surface map",
	};

	private LiveHudMapCommands() {
	}

	/** The command on the console line, or null when the line is not a live map command. */
	public static Command parse(String line) {
		if (line == null) {
			return null;
		}
		// "toggle livemap" as before (anything after it is ignored, as the original's startsWith did)
		if (Conventions.argsAfter(line, "toggle livemap") != null) {
			return new Command(Action.TOGGLE, null);
		}
		String[] args = Conventions.argsAfter(line, "livemap");
		if (args == null) {
			return null;
		}
		if (args.length == 0) {
			return new Command(Action.USAGE, null);
		}
		String first = Conventions.normalize(args[0]);
		String second = args.length > 1 ? args[1].trim().toLowerCase(java.util.Locale.ROOT) : "";
		if (first.equals("toggle") && args.length == 1) {
			return new Command(Action.TOGGLE, null);
		}
		if (first.equals("zoom") && args.length == 2) {
			if (second.equals("in") || second.equals("+")) {
				return new Command(Action.ZOOM_IN, null);
			}
			if (second.equals("out") || second.equals("-")) {
				return new Command(Action.ZOOM_OUT, null);
			}
		}
		if (args.length == 1 && first.equals("zoomin")) {
			return new Command(Action.ZOOM_IN, null);
		}
		if (args.length == 1 && first.equals("zoomout")) {
			return new Command(Action.ZOOM_OUT, null);
		}
		if (first.equals("view") && args.length == 2) {
			RenderType view = parseView(second);
			if (view != null) {
				return new Command(Action.VIEW, view);
			}
		}
		return new Command(Action.USAGE, null);
	}

	/** flat, 3d (iso, isometric), topo (topographic); null for anything else. */
	static RenderType parseView(String word) {
		switch (Conventions.normalize(word)) {
		case "flat":
			return RenderType.FLAT;
		case "3d":
		case "pseudo3d":
		case "iso":
		case "isometric":
			return RenderType.ISOMETRIC;
		case "topo":
		case "topographic":
			return RenderType.TOPOGRAPHIC;
		default:
			return null;
		}
	}

	public static String viewName(RenderType type) {
		switch (type) {
		case ISOMETRIC:
			return "3D";
		case TOPOGRAPHIC:
			return "topographic";
		default:
			return "flat";
		}
	}

	/** mapSize: side of the map in pixels, 160..1024; 256 (the original size) when missing or not a number. */
	public static int parseMapSize(String value) {
		if (value == null || value.trim().isEmpty()) {
			return 256;
		}
		try {
			return Math.max(160, Math.min(1024, Integer.parseInt(value.trim())));
		} catch (NumberFormatException e) {
			return 256;
		}
	}

	/** markerColor: R,G,B (0-255 or 0-1 decimals); null when missing or not a colour. */
	public static Color parseMarkerColor(String value) {
		float[] c = Conventions.parseColor(value, false);
		if (c == null) {
			return null;
		}
		return new Color(c[0], c[1], c[2]);
	}
}
