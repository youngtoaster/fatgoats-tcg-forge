package com.fatgoats.tcg.client.screen;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Keep one coordinate space for layouts, widgets, tooltips and hit testing at every GUI scale. */
abstract class VaultScreen extends Screen {
    private float scale;
    private long previous;
    private float dt;
    private int viewportWidth, viewportHeight;

    protected VaultScreen(Component title) { super(title); }

    @Override protected final void init() {
        if (width != viewportWidth || height != viewportHeight) {
            scale = Math.min(1f, Math.min(width / 524f, height / 300f));
            viewportWidth = width = (int)Math.ceil(width / scale);
            viewportHeight = height = (int)Math.ceil(height / scale);
        }
        layout();
    }

    protected abstract void layout();

    @Override public final void render(GuiGraphics g, int x, int y, float partial) {
        long now = Util.getMillis();
        dt = previous == 0 ? 1f / 60f : Math.min(.1f, (now - previous) * .001f);
        previous = now;
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1);
        try {
            paint(g, (int)(x / scale), (int)(y / scale), partial);
        } finally {
            g.pose().popPose();
        }
    }

    protected float smooth(float speed) { return 1f - (float)Math.exp(-dt * speed); }

    protected void paint(GuiGraphics g, int x, int y, float partial) { super.render(g, x, y, partial); }
    @Override public final boolean mouseClicked(double x, double y, int b) { return vaultClicked(x/scale, y/scale, b); }
    @Override public final boolean mouseReleased(double x, double y, int b) { return vaultReleased(x/scale, y/scale, b); }
    @Override public final boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        return vaultDragged(x/scale, y/scale, b, dx/scale, dy/scale);
    }
    @Override public final boolean mouseScrolled(double x, double y, double d) { return vaultScrolled(x/scale, y/scale, d); }
    protected boolean vaultClicked(double x, double y, int b) { return super.mouseClicked(x,y,b); }
    protected boolean vaultReleased(double x, double y, int b) { return super.mouseReleased(x,y,b); }
    protected boolean vaultDragged(double x, double y, int b, double dx, double dy) { return super.mouseDragged(x,y,b,dx,dy); }
    protected boolean vaultScrolled(double x, double y, double d) { return super.mouseScrolled(x,y,d); }
}
