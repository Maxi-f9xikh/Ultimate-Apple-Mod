package de.maxi.ultimate_apple_mod.block;

import net.minecraft.network.chat.TranslatableComponent;
import com.mojang.blaze3d.vertex.PoseStack;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

/**
 * Pure-Java Mixer GUI — no external texture PNG required.
 *
 * Layout (176 × 166):
 *
 *   ┌──────────────────────────────────────────────────┐
 *   │               Mixer                              │  y=6  (title)
 *   │                                                  │
 *   │  [CUP]    [ING1]  ████►  [OUTPUT]               │
 *   │           [ING2]                                 │
 *   │  ─────────────────────────────────────────────  │  y=82 (separator)
 *   │  Inventory                                       │  y=72
 *   │  [  ][  ][  ][  ][  ][  ][  ][  ][  ]           │  y=84  (row 0)
 *   │  [  ][  ][  ][  ][  ][  ][  ][  ][  ]           │  y=102 (row 1)
 *   │  [  ][  ][  ][  ][  ][  ][  ][  ][  ]           │  y=120 (row 2)
 *   │  ─────────────────────────────────────────────  │  y=139 (hotbar divider)
 *   │  [  ][  ][  ][  ][  ][  ][  ][  ][  ]           │  y=142 (hotbar)
 *   └──────────────────────────────────────────────────┘
 */
@Environment(EnvType.CLIENT)
public class MixerScreen extends AbstractContainerScreen<MixerMenu> {

    // ── Colours (ARGB) ─────────────────────────────────────────────────────
    private static final int BG            = 0xFFC6C6C6;
    private static final int BORDER_OUTER  = 0xFF373737; // very dark outer ring (matches vanilla PNG edge)
    private static final int BORDER_LIGHT  = 0xFFFFFFFF; // inner bevel highlight — top + left
    private static final int BORDER_SHADOW = 0xFF555555; // inner bevel shadow — bottom + right
    private static final int SLOT_DARK    = 0xFF373737;
    private static final int SLOT_INNER   = 0xFF8B8B8B;
    private static final int SLOT_LIGHT   = 0xFFFFFFFF;
    private static final int SEP_LINE     = 0xFF888888;
    private static final int ARROW_BG     = 0xFF8B8B8B;
    private static final int ARROW_LINE   = 0xFF373737;
    private static final int TEXT_COLOR   = 0x404040;

    // ── Mixer slot positions (relative to GUI top-left) ────────────────────
    private static final int CUP_X  = 26,  CUP_Y  = 35;
    private static final int ING1_X = 62,  ING1_Y = 17;
    private static final int ING2_X = 62,  ING2_Y = 53;
    /**
     * Output slot: x=130 gives 10 px clearance after the arrowhead.
     * Must match MixerMenu.SLOT_OUTPUT_X.
     */
    static final int OUT_X  = 130, OUT_Y  = 35;

    // ── Progress arrow ─────────────────────────────────────────────────────
    private static final int ARROW_X = 88, ARROW_Y = 34;
    private static final int ARROW_W = 22, ARROW_H = 16;

    // ── Player inventory positions ─────────────────────────────────────────
    private static final int INV_X       = 8;
    private static final int INV_ROW_Y   = 84;   // first row
    private static final int HOTBAR_Y    = 142;
    private static final int SLOT_STRIDE = 18;

    public MixerScreen(MixerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth      = 176;
        this.imageHeight     = 166;
        this.inventoryLabelY = 72;  // "Inventory" label just above player slots
    }

    // ── Render ─────────────────────────────────────────────────────────────

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        renderTooltip(pose, mouseX, mouseY);
    }

    @Override
    protected void renderBg(PoseStack pose, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // ── Panel background ─────────────────────────────────────────────
        fill(pose, x, y, x + imageWidth, y + imageHeight, BG);

        // ── Outer frame (1 px, very dark) — matches vanilla PNG outer edge ──
        fill(pose, x,                  y,                   x + imageWidth,   y + 1,             BORDER_OUTER); // top
        fill(pose, x,                  y + imageHeight - 1, x + imageWidth,   y + imageHeight,   BORDER_OUTER); // bottom
        fill(pose, x,                  y,                   x + 1,            y + imageHeight,   BORDER_OUTER); // left
        fill(pose, x + imageWidth - 1, y,                   x + imageWidth,   y + imageHeight,   BORDER_OUTER); // right

        // ── Inner bevel (1 px): light on top+left, shadow on bottom+right ─
        // Together with the outer ring this reproduces the raised-panel look
        // of the Crafting Table and all standard vanilla container GUIs.
        fill(pose, x + 1, y + 1, x + imageWidth - 1, y + 2,                BORDER_LIGHT);  // top-inner highlight
        fill(pose, x + 1, y + 1, x + 2,              y + imageHeight - 1,   BORDER_LIGHT);  // left-inner highlight
        fill(pose, x + 1, y + imageHeight - 2, x + imageWidth - 1, y + imageHeight - 1, BORDER_SHADOW); // bottom-inner shadow
        fill(pose, x + imageWidth - 2, y + 1,  x + imageWidth - 1, y + imageHeight - 1, BORDER_SHADOW); // right-inner shadow

        // ── Mixer area slots ──────────────────────────────────────────────
        drawSlot(pose, x + CUP_X,  y + CUP_Y);
        drawSlot(pose, x + ING1_X, y + ING1_Y);
        drawSlot(pose, x + ING2_X, y + ING2_Y);

        // Output slot — larger frame to visually distinguish it (like crafting output)
        drawOutputSlot(pose, x + OUT_X, y + OUT_Y);

        // ── Progress arrow ────────────────────────────────────────────────
        int progress    = menu.getProgress();
        int maxProgress = menu.getMaxProgress();

        // Track outline + background
        fill(pose, x + ARROW_X - 1,          y + ARROW_Y - 1,
             x + ARROW_X + ARROW_W + 1, y + ARROW_Y + ARROW_H + 1, ARROW_LINE);
        fill(pose, x + ARROW_X, y + ARROW_Y,
             x + ARROW_X + ARROW_W, y + ARROW_Y + ARROW_H, ARROW_BG);
        if (maxProgress > 0 && progress > 0) {
            drawLiquid(pose, x + ARROW_X, y + ARROW_Y, Math.min(progress + partialTick, maxProgress), maxProgress);
        }
        // Arrowhead ">" — pixel-by-pixel diagonals, capped at 7 steps
        int ax = x + ARROW_X + ARROW_W + 3;
        int ay = y + ARROW_Y;
        int half = ARROW_H / 2;           // = 8
        int steps = Math.min(half, 6);    // limit width so head doesn't overlap output
        for (int i = 0; i < steps; i++) {
            fill(pose, ax + i, ay + i,          ax + i + 1, ay + i + 1,          ARROW_LINE); // upper
            fill(pose, ax + i, ay + ARROW_H - 1 - i, ax + i + 1, ay + ARROW_H - i, ARROW_LINE); // lower
        }

        // ── Player inventory slot backgrounds (3 rows × 9) ───────────────
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlot(pose,
                    x + INV_X + col * SLOT_STRIDE,
                    y + INV_ROW_Y + row * SLOT_STRIDE);
            }
        }

        // ── Hotbar slot backgrounds (9 slots) ────────────────────────────
        for (int col = 0; col < 9; col++) {
            drawSlot(pose, x + INV_X + col * SLOT_STRIDE, y + HOTBAR_Y);
        }

    }

    @Override
    protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {
        // Title — centred
        int titleX = (imageWidth - font.width(title)) / 2;
        font.draw(pose, title, titleX, 6, TEXT_COLOR);

        // "Inventory" label
        font.draw(pose, inventory.getDisplayName(), 8, inventoryLabelY, TEXT_COLOR);

        // Cup label (left of cup slot, well below title)
        font.draw(pose,
            new TranslatableComponent("gui.ultimate_apple_mod.mixer.cup"),
            5, CUP_Y + 18, 0x606060);
    }

    // ── Liquid in the progress bar ─────────────────────────────────────────

    /** Fills the bar from the left with both colours of the shake, sloshing while the Mixer runs. */
    private void drawLiquid(PoseStack pose, int x, int y, float time, int maxTime) {
        CompoundTag colors = new CompoundTag();
        ShakeColors.store(colors, menu.getSlot(MixerBlockEntityBase.SLOT_ING1).getItem(),
            menu.getSlot(MixerBlockEntityBase.SLOT_ING2).getItem());
        int top = ShakeColors.top(colors), bottom = ShakeColors.bottom(colors);
        boolean moving = ModOption.MIXER_ANIMATION.isOn();
        float flow = moving ? time * 0.05f : 0;

        for (int row = 0; row < ARROW_H; row++) {
            float slosh = moving ? 1.3f * Mth.sin(row * 0.7f + time * 0.4f) : 0;
            int end = Mth.clamp(Math.round(time * ARROW_W / maxTime + slosh), 0, ARROW_W);
            if (time >= maxTime) end = ARROW_W;
            float light = row < 2 ? 1.2f : row >= ARROW_H - 2 ? 0.8f : 1.0f;
            for (int from = 0, to; from < end; from = to) {
                boolean upper = isUpperStripe(from, row, flow);
                int color = upper ? top : bottom;
                to = from + 1;
                if (ShakeColors.isRainbow(color)) { // every pixel has its own colour
                    color = ShakeColors.rainbow((from + row * 0.6f) / ARROW_W - flow * 0.15f);
                } else {
                    while (to < end && isUpperStripe(to, row, flow) == upper) to++;
                }
                fill(pose, x + from, y + row, x + to, y + row + 1, shade(color, light));
            }
            // Small bubbles rising to the top
            for (int bubble = 0; moving && bubble < 4; bubble++) {
                int column = 3 + bubble * 5;
                if (column < end - 1 && row == ARROW_H - 1 - (int) (time * 0.6f + bubble * 7) % ARROW_H) {
                    fill(pose, x + column, y + row, x + column + 1, y + row + 1, shade(top, 1.45f));
                }
            }
        }
    }

    private static boolean isUpperStripe(int column, int row, float flow) {
        return Mth.frac((column + row * 0.6f) / 11 - flow) < 0.5f;
    }

    private static int shade(int color, float light) {
        int red   = Math.min(255, (int) ((color >> 16 & 255) * light));
        int green = Math.min(255, (int) ((color >> 8 & 255) * light));
        int blue  = Math.min(255, (int) ((color & 255) * light));
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    // ── Slot drawing helpers ───────────────────────────────────────────────

    /** Standard vanilla-style recessed slot (16 × 16 inner area). */
    private void drawSlot(PoseStack pose, int x, int y) {
        fill(pose, x - 1, y - 1, x + 17, y,      SLOT_DARK);   // top edge
        fill(pose, x - 1, y - 1, x,      y + 17, SLOT_DARK);   // left edge
        fill(pose, x - 1, y + 16, x + 17, y + 17, SLOT_LIGHT); // bottom edge
        fill(pose, x + 16, y - 1, x + 17, y + 17, SLOT_LIGHT); // right edge
        fill(pose, x, y, x + 16, y + 16, SLOT_INNER);           // floor
    }

    /**
     * Larger output slot with an extra frame ring — visually matches the
     * crafting table's oversized output slot.
     */
    private void drawOutputSlot(PoseStack pose, int x, int y) {
        // Outer decorative ring (3 px around the slot)
        fill(pose, x - 4, y - 4, x + 20, y + 20, SEP_LINE);
        fill(pose, x - 3, y - 3, x + 19, y + 19, BG);
        // Standard slot inset on top of the ring
        drawSlot(pose, x, y);
    }
}
