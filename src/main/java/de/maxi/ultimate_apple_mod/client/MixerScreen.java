package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.block.MixerContainer;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.nbt.NBTTagCompound;

/** The Mixer window, drawn with plain rectangles (no texture needed). Layout 176 x 166. */
public class MixerScreen extends GuiContainer {
    private static final int BG = 0xFFC6C6C6;
    private static final int BORDER_OUTER = 0xFF373737;
    private static final int BORDER_LIGHT = 0xFFFFFFFF;
    private static final int BORDER_SHADOW = 0xFF555555;
    private static final int SLOT_DARK = 0xFF373737;
    private static final int SLOT_INNER = 0xFF8B8B8B;
    private static final int SLOT_LIGHT = 0xFFFFFFFF;
    private static final int SEP_LINE = 0xFF888888;
    private static final int ARROW_BG = 0xFF8B8B8B;
    private static final int ARROW_LINE = 0xFF373737;
    private static final int TEXT_COLOR = 0x404040;

    private static final int CUP_X = 26, CUP_Y = 35;
    private static final int ING1_X = 62, ING1_Y = 17;
    private static final int ING2_X = 62, ING2_Y = 53;
    private static final int OUT_X = MixerContainer.OUT_X, OUT_Y = MixerContainer.OUT_Y;
    private static final int ARROW_X = 88, ARROW_Y = 34, ARROW_W = 22, ARROW_H = 16;
    private static final int INV_X = 8, INV_ROW_Y = 84, HOTBAR_Y = 142, SLOT_STRIDE = 18;

    private final MixerContainer menu;

    public MixerScreen(InventoryPlayer inv, MixerContainer menu) {
        super(menu);
        this.menu = menu;
        this.xSize = 176;
        this.ySize = 166;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        super.drawScreen(mouseX, mouseY, partialTicks);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop, w = xSize, h = ySize;
        drawRect(x, y, x + w, y + h, BG);
        drawRect(x, y, x + w, y + 1, BORDER_OUTER);
        drawRect(x, y + h - 1, x + w, y + h, BORDER_OUTER);
        drawRect(x, y, x + 1, y + h, BORDER_OUTER);
        drawRect(x + w - 1, y, x + w, y + h, BORDER_OUTER);
        drawRect(x + 1, y + 1, x + w - 1, y + 2, BORDER_LIGHT);
        drawRect(x + 1, y + 1, x + 2, y + h - 1, BORDER_LIGHT);
        drawRect(x + 1, y + h - 2, x + w - 1, y + h - 1, BORDER_SHADOW);
        drawRect(x + w - 2, y + 1, x + w - 1, y + h - 1, BORDER_SHADOW);

        drawSlot(x + CUP_X, y + CUP_Y);
        drawSlot(x + ING1_X, y + ING1_Y);
        drawSlot(x + ING2_X, y + ING2_Y);
        drawOutputSlot(x + OUT_X, y + OUT_Y);

        int progress = menu.getProgress();
        int maxProgress = menu.getMaxProgress();
        drawRect(x + ARROW_X - 1, y + ARROW_Y - 1, x + ARROW_X + ARROW_W + 1, y + ARROW_Y + ARROW_H + 1, ARROW_LINE);
        drawRect(x + ARROW_X, y + ARROW_Y, x + ARROW_X + ARROW_W, y + ARROW_Y + ARROW_H, ARROW_BG);
        if (maxProgress > 0 && progress > 0) {
            drawLiquid(x + ARROW_X, y + ARROW_Y, Math.min(progress + partialTicks, maxProgress), maxProgress);
        }
        int ax = x + ARROW_X + ARROW_W + 3;
        int ay = y + ARROW_Y;
        int steps = Math.min(ARROW_H / 2, 6);
        for (int i = 0; i < steps; i++) {
            drawRect(ax + i, ay + i, ax + i + 1, ay + i + 1, ARROW_LINE);
            drawRect(ax + i, ay + ARROW_H - 1 - i, ax + i + 1, ay + ARROW_H - i, ARROW_LINE);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(x + INV_X + col * SLOT_STRIDE, y + INV_ROW_Y + row * SLOT_STRIDE);
            }
        }
        for (int col = 0; col < 9; col++) drawSlot(x + INV_X + col * SLOT_STRIDE, y + HOTBAR_Y);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.format("container.ultimate_apple_mod.mixer");
        fontRenderer.drawString(title, (xSize - fontRenderer.getStringWidth(title)) / 2, 6, TEXT_COLOR);
        fontRenderer.drawString(I18n.format("container.inventory"), 8, 72, TEXT_COLOR);
        fontRenderer.drawString(I18n.format("gui.ultimate_apple_mod.mixer.cup"), 5, CUP_Y + 18, 0x606060);
    }

    /** Fills the bar from the left with both colours of the shake, sloshing while the Mixer runs. */
    private void drawLiquid(int x, int y, float time, int maxTime) {
        NBTTagCompound colors = new NBTTagCompound();
        ShakeColors.store(colors, menu.getSlot(MixerTileEntity.SLOT_ING1).getStack(), menu.getSlot(MixerTileEntity.SLOT_ING2).getStack());
        int top = ShakeColors.top(colors), bottom = ShakeColors.bottom(colors);
        boolean moving = ModOption.MIXER_ANIMATION.isOn();
        float flow = moving ? time * 0.05f : 0;
        for (int row = 0; row < ARROW_H; row++) {
            float slosh = moving ? 1.3f * (float) Math.sin(row * 0.7f + time * 0.4f) : 0;
            int end = Math.max(0, Math.min(ARROW_W, Math.round(time * ARROW_W / maxTime + slosh)));
            if (time >= maxTime) end = ARROW_W;
            float light = row < 2 ? 1.2f : row >= ARROW_H - 2 ? 0.8f : 1.0f;
            int from = 0;
            while (from < end) {
                boolean upper = isUpperStripe(from, row, flow);
                int color = upper ? top : bottom;
                int to = from + 1;
                if (ShakeColors.isRainbow(color)) { // every pixel has its own colour
                    color = ShakeColors.rainbow((from + row * 0.6f) / ARROW_W - flow * 0.15f);
                } else {
                    while (to < end && isUpperStripe(to, row, flow) == upper) to++;
                }
                drawRect(x + from, y + row, x + to, y + row + 1, shade(color, light));
                from = to;
            }
            for (int bubble = 0; moving && bubble < 4; bubble++) {
                int column = 3 + bubble * 5;
                if (column < end - 1 && row == ARROW_H - 1 - (int) (time * 0.6f + bubble * 7) % ARROW_H) {
                    drawRect(x + column, y + row, x + column + 1, y + row + 1, shade(top, 1.45f));
                }
            }
        }
    }

    private static boolean isUpperStripe(int column, int row, float flow) {
        float v = (column + row * 0.6f) / 11 - flow;
        return v - (float) Math.floor(v) < 0.5f;
    }

    private static int shade(int color, float light) {
        int red = Math.min(255, (int) ((color >> 16 & 255) * light));
        int green = Math.min(255, (int) ((color >> 8 & 255) * light));
        int blue = Math.min(255, (int) ((color & 255) * light));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private void drawSlot(int x, int y) {
        drawRect(x - 1, y - 1, x + 17, y, SLOT_DARK);
        drawRect(x - 1, y - 1, x, y + 17, SLOT_DARK);
        drawRect(x - 1, y + 16, x + 17, y + 17, SLOT_LIGHT);
        drawRect(x + 16, y - 1, x + 17, y + 17, SLOT_LIGHT);
        drawRect(x, y, x + 16, y + 16, SLOT_INNER);
    }

    private void drawOutputSlot(int x, int y) {
        drawRect(x - 4, y - 4, x + 20, y + 20, SEP_LINE);
        drawRect(x - 3, y - 3, x + 19, y + 19, BG);
        drawSlot(x, y);
    }
}
