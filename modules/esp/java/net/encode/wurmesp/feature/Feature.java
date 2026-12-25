package net.encode.wurmesp.feature;

import com.wurmonline.client.game.World;
import com.wurmonline.client.renderer.backend.Queue;

public abstract class Feature {
    protected Queue queuePick;
    protected World world;
    public boolean first = true;
    /** Set while the feature runs, so {@link #release()} frees its buffers once rather than every frame. */
    private boolean live;

    public void setWorldQueue(World world, Queue queue) {
        this.world = world;
        this.queuePick = queue;
        this.live = true;
    }

    public abstract void refresh();

    public abstract void queue();

    /** The feature was switched off or the player left the layer it works in: frees its GL buffers
     *  once, and has it refresh straight away when it runs again. Render thread only. */
    public void release() {
        if (this.live) {
            this.live = false;
            this.first = true;
            this.deleteBuffers();
        }
    }

    /** Deletes the cached LineBatch buffers and clears the fields holding them. Render thread only. */
    protected abstract void deleteBuffers();
}

