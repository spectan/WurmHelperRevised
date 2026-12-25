package net.encode.wurmesp.feature;

import com.wurmonline.client.game.PlayerPosition;
import net.encode.wurmesp.WurmEspMod;
import net.encode.wurmesp.util.RenderUtils;
import net.encode.wurmesp.util.TerrainUtils;

public class FeatureTilesCloseBy
extends Feature {
    // colours from esp.properties (colorTileFlat, colorTileSlope, tileAlpha)
    private static final int[] INDEXDATA = new int[]{1, 0, 0, 2, 2, 3, 3, 1};

    // all flat tiles in one primitive and all sloped ones in another; kept while the tiles stay the same
    private RenderUtils.LineBatch flat;
    private RenderUtils.LineBatch slope;

    @Override
    public void refresh() {
        RenderUtils.LineBatchBuilder flatBuilder = new RenderUtils.LineBatchBuilder();
        RenderUtils.LineBatchBuilder slopeBuilder = new RenderUtils.LineBatchBuilder();
        WurmEspMod._terrainBuffer = this.world.getNearTerrainBuffer();
        PlayerPosition pos = this.world.getPlayer().getPos();
        int px = pos.getTileX();
        int py = pos.getTileY();
        int size = 6;
        int sx = px - size / 2;
        int sy = py - size / 2;
        float ox = this.world.getRenderOriginX();
        float oy = this.world.getRenderOriginY();
        for (int x = 0; x < size + 1; ++x) {
            for (int y = 0; y < size + 1; ++y) {
                float tileX = x + sx;
                float tileY = y + sy;
                float curX = tileX * 4.0f - ox;
                float curY = tileY * 4.0f - oy;
                float nextX = (tileX + 1.0f) * 4.0f - ox;
                float nextY = (tileY + 1.0f) * 4.0f - oy;
                float x0 = curX + 0.1f;
                float y0 = curY + 0.1f;
                float x1 = nextX - 0.1f;
                float y1 = nextY - 0.1f;
                float z0 = WurmEspMod._terrainBuffer.getHeight((int)tileX, (int)tileY);
                float z1 = WurmEspMod._terrainBuffer.getHeight((int)tileX + 1, (int)tileY);
                float z2 = WurmEspMod._terrainBuffer.getHeight((int)tileX, (int)tileY + 1);
                float z3 = WurmEspMod._terrainBuffer.getHeight((int)tileX + 1, (int)tileY + 1);
                float[] t = new float[]{x0, z0, y0, x1, z1, y0, x0, z2, y1, x1, z3, y1};
                (TerrainUtils.isFlat(t) ? flatBuilder : slopeBuilder).add(t, INDEXDATA);
            }
        }
        RenderUtils.LineBatch nextFlat = RenderUtils.keepIfSame(this.flat, flatBuilder.build());
        RenderUtils.LineBatch nextSlope = RenderUtils.keepIfSame(this.slope, slopeBuilder.build());
        RenderUtils.release(this.flat, nextFlat);
        RenderUtils.release(this.slope, nextSlope);
        this.flat = nextFlat;
        this.slope = nextSlope;
    }

    @Override
    public void queue() {
        if (this.flat != null) {
            this.flat.render(this.queuePick, WurmEspMod.withAlpha(WurmEspMod.colorTileFlat, WurmEspMod.tileAlpha), null);
        }
        if (this.slope != null) {
            this.slope.render(this.queuePick, WurmEspMod.withAlpha(WurmEspMod.colorTileSlope, WurmEspMod.tileAlpha), null);
        }
    }

    @Override
    protected void deleteBuffers() {
        if (this.flat != null) {
            this.flat.delete();
            this.flat = null;
        }
        if (this.slope != null) {
            this.slope.delete();
            this.slope = null;
        }
    }
}
