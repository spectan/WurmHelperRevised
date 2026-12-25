package org.gotti.wurmonline.clientmods.livehudmap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.awt.Color;

import org.gotti.wurmonline.clientmods.livehudmap.LiveHudMapCommands.Action;
import org.gotti.wurmonline.clientmods.livehudmap.renderer.RenderType;
import org.junit.Test;

public class LiveHudMapCommandsTest {
    private static Action action(String line) {
        LiveHudMapCommands.Command c = LiveHudMapCommands.parse(line);
        return c == null ? null : c.action;
    }

    @Test
    public void toggleLivemapStillWorksAndInOtherSpellings() {
        assertEquals(Action.TOGGLE, action("toggle livemap"));
        assertEquals(Action.TOGGLE, action("toggle livemap now"));
        assertEquals(Action.TOGGLE, action("toggle_livemap"));
        assertEquals(Action.TOGGLE, action("Toggle LiveMap"));
        assertEquals(Action.TOGGLE, action("livemap toggle"));
    }

    @Test
    public void zoomAndView() {
        assertEquals(Action.ZOOM_IN, action("livemap zoom in"));
        assertEquals(Action.ZOOM_OUT, action("livemap zoom out"));
        assertEquals(Action.ZOOM_IN, action("livemap zoom +"));
        assertEquals(Action.ZOOM_OUT, action("live_map zoom_out"));
        assertEquals(Action.VIEW, action("livemap view flat"));
        assertEquals(RenderType.FLAT, LiveHudMapCommands.parse("livemap view flat").view);
        assertEquals(RenderType.ISOMETRIC, LiveHudMapCommands.parse("livemap view 3d").view);
        assertEquals(RenderType.TOPOGRAPHIC, LiveHudMapCommands.parse("livemap view Topo").view);
    }

    @Test
    public void wrongArgumentsShowTheUsage() {
        assertEquals(Action.USAGE, action("livemap"));
        assertEquals(Action.USAGE, action("livemap zoom"));
        assertEquals(Action.USAGE, action("livemap view cave"));
    }

    @Test
    public void otherLinesAreNotLiveMapCommands() {
        assertNull(action("toggle inventory"));
        assertNull(action("livemapper"));
        assertNull(action(""));
        assertNull(action(null));
    }

    @Test
    public void mapSizeAndMarkerColour() {
        assertEquals(256, LiveHudMapCommands.parseMapSize(null));
        assertEquals(256, LiveHudMapCommands.parseMapSize("big"));
        assertEquals(512, LiveHudMapCommands.parseMapSize("512"));
        assertEquals(160, LiveHudMapCommands.parseMapSize("64"));
        assertEquals(1024, LiveHudMapCommands.parseMapSize("5000"));
        assertEquals(new Color(255, 0, 0), LiveHudMapCommands.parseMarkerColor("255,0,0"));
        assertEquals(new Color(0, 255, 255), LiveHudMapCommands.parseMarkerColor("0,1.0,1.0"));
        assertNull(LiveHudMapCommands.parseMarkerColor(null));
        assertNull(LiveHudMapCommands.parseMarkerColor("red"));
    }
}
