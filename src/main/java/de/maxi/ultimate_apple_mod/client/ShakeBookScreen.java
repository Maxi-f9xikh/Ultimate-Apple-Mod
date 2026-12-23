package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.block.MixerRecipes;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.item.ShakeBookItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The open Shake Book. Left page: all ingredients. Right page: every shake with the chosen
 * ingredient, the second ingredient small in the corner. Shakes the player never had are only dark.
 */
public class ShakeBookScreen extends GuiScreen {
    private static final ResourceLocation TEXTURE = new ResourceLocation("ultimate_apple_mod", "textures/gui/shake_book.png");
    private static final String KEY = "book.ultimate_apple_mod.";
    private static final int WIDTH = 304, HEIGHT = 206;
    private static final int COLUMNS = 7, ROWS = 7, CELL = 18;
    private static final int LEFT_PAGE = 15, RIGHT_PAGE = 163, GRID_TOP = 32, PAGE_WIDTH = COLUMNS * CELL;
    private static final int INK = 0x4A2F18, FADED_INK = 0x8A6A48;
    /** Stays chosen while the game runs. */
    private static int selected;

    private final EnumHand hand;
    private final List<ResourceLocation> ingredients = ShakeBook.ingredients();
    private final Map<String, ItemStack> shakes = new HashMap<>();
    private final ItemStack unknown = new ItemStack(ModRegistries.SHAKE_ITEM.get());
    private final int[] possible = new int[ingredients.size()], mixed = new int[ingredients.size()];
    private BitSet known = new BitSet();
    private int left, top;

    public ShakeBookScreen(EnumHand hand) {
        this.hand = hand;
        for (int i = 0; i < possible.length; i++) {
            for (ResourceLocation other : ingredients) if (ShakeBook.canMix(ingredients.get(i), other)) possible[i]++;
        }
    }

    @Override
    public void initGui() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        selected = Math.min(selected, ingredients.size() - 1);
    }

    @Override
    public void updateScreen() {
        if (!(mc.player.getHeldItem(hand).getItem() instanceof ShakeBookItem)) mc.displayGuiScreen(null);
    }

    /** The server has to keep running: it fills the book right after it was opened. */
    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        GlStateManager.color(1, 1, 1, 1);
        mc.getTextureManager().bindTexture(TEXTURE);
        drawModalRectWithCustomSizedTexture(left, top, 0, 0, WIDTH, HEIGHT, 512, 256);
        readBook();
        ResourceLocation chosen = ingredients.get(selected);
        heading(I18n.format("item.ultimate_apple_mod.shake_book.name"), "", LEFT_PAGE);
        heading(name(chosen), " + ...", RIGHT_PAGE);
        for (int i = 0; i < ingredients.size(); i++) {
            drawIngredient(i);
            drawShake(i, chosen);
        }
        count(I18n.format(KEY + "total", known.cardinality(), ShakeBook.total()), known.cardinality(), ShakeBook.total(), LEFT_PAGE);
        count(I18n.format(KEY + "mixed", mixed[selected], possible[selected]), mixed[selected], possible[selected], RIGHT_PAGE);
        List<String> tip = null;
        int cell = cellAt(mouseX, mouseY, LEFT_PAGE);
        if (cell >= 0) {
            highlight(cell, LEFT_PAGE);
            tip = new ArrayList<>();
            tip.add(name(ingredients.get(cell)));
            tip.add(TextFormatting.GRAY + I18n.format(KEY + "mixed", mixed[cell], possible[cell]));
        }
        cell = cellAt(mouseX, mouseY, RIGHT_PAGE);
        if (cell >= 0 && cell != selected) {
            highlight(cell, RIGHT_PAGE);
            tip = describe(chosen, ingredients.get(cell));
        }
        if (tip != null) drawHoveringText(tip, mouseX, mouseY);
    }

    private void drawIngredient(int i) {
        int x = cellX(i, LEFT_PAGE), y = cellY(i);
        if (i == selected) Gui.drawRect(x, y, x + CELL, y + CELL, 0x60A0703C);
        item(MixerRecipes.stackOf(ingredients.get(i)), x + 1, y + 1);
        if (mixed[i] == possible[i]) outline(x, y, CELL, CELL, 0xFFE3A91B);
        if (i == selected) outline(x, y, CELL, CELL, 0xFF6B4524);
    }

    private void drawShake(int i, ResourceLocation chosen) {
        if (i == selected) return;
        int x = cellX(i, RIGHT_PAGE), y = cellY(i);
        ResourceLocation other = ingredients.get(i);
        if (ShakeBook.contains(known, chosen, other)) {
            item(shake(chosen, other), x + 1, y + 1);
        } else if (ShakeBook.canMix(chosen, other)) {
            // Unknown shakes: the shake in the dark
            item(unknown, x + 1, y + 1);
            Gui.drawRect(x + 2, y + 1, x + 16, y + 17, 0xE04A2F18);
        } else {
            fontRenderer.drawString("x", x + 6, y + 5, 0xB03A2E);
        }
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 9, y + 9, 100);
        GlStateManager.scale(0.5f, 0.5f, 0.5f);
        item(MixerRecipes.stackOf(other), 0, 0);
        GlStateManager.popMatrix();
    }

    private void item(ItemStack stack, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    private static void outline(int x, int y, int width, int height, int color) {
        Gui.drawRect(x, y, x + width, y + 1, color);
        Gui.drawRect(x, y + height - 1, x + width, y + height, color);
        Gui.drawRect(x, y + 1, x + 1, y + height - 1, color);
        Gui.drawRect(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private void highlight(int cell, int page) {
        int x = cellX(cell, page), y = cellY(cell);
        GlStateManager.disableDepth();
        GlStateManager.colorMask(true, true, true, false);
        Gui.drawRect(x + 1, y + 1, x + 17, y + 17, 0x60FFFFFF);
        GlStateManager.colorMask(true, true, true, true);
        GlStateManager.enableDepth();
    }

    /** One line at the top of a page; the text is shortened if the page is too narrow. */
    private void heading(String text, String end, int page) {
        int room = PAGE_WIDTH - fontRenderer.getStringWidth(end);
        String line = text;
        if (fontRenderer.getStringWidth(line) > room) {
            line = fontRenderer.trimStringToWidth(line, room - fontRenderer.getStringWidth("...")).trim() + "...";
        }
        line += end;
        fontRenderer.drawString(line, left + page + (PAGE_WIDTH - fontRenderer.getStringWidth(line)) / 2, top + 16, INK);
    }

    /** Number of shakes with a bar below the grid. */
    private void count(String text, int value, int maximum, int page) {
        int x = left + page, y = top + GRID_TOP + ROWS * CELL + 7;
        fontRenderer.drawString(text, x + (PAGE_WIDTH - fontRenderer.getStringWidth(text)) / 2, y, FADED_INK);
        Gui.drawRect(x, y + 11, x + PAGE_WIDTH, y + 14, 0x508A6A48);
        if (value > 0 && maximum > 0) Gui.drawRect(x, y + 11, x + Math.max(1, PAGE_WIDTH * value / maximum), y + 14, 0xFF7DA02C);
    }

    private static String name(ResourceLocation ingredient) {
        return MixerRecipes.stackOf(ingredient).getDisplayName();
    }

    private void readBook() {
        BitSet now = ShakeBook.read(mc.player.getHeldItem(hand));
        if (now.equals(known)) return;
        known = now;
        for (int i = 0; i < mixed.length; i++) {
            mixed[i] = 0;
            for (ResourceLocation other : ingredients) if (ShakeBook.contains(known, ingredients.get(i), other)) mixed[i]++;
        }
    }

    private ItemStack shake(ResourceLocation a, ResourceLocation b) {
        String pair = ShakeBook.pair(a, b);
        ItemStack shake = shakes.get(pair);
        if (shake == null) {
            shake = new ItemStack(ModRegistries.SHAKE_ITEM.get());
            shake.setTagCompound(MixerTileEntity.mix(MixerRecipes.stackOf(a), MixerRecipes.stackOf(b), null));
            shakes.put(pair, shake);
        }
        return shake;
    }

    private List<String> describe(ResourceLocation a, ResourceLocation b) {
        if (ShakeBook.contains(known, a, b)) {
            List<String> lines = new ArrayList<>(shake(a, b).getTooltip(mc.player, ITooltipFlag.TooltipFlags.NORMAL));
            ResourceLocation quantum = new ResourceLocation("ultimate_apple_mod", "quantum_apple");
            if (a.equals(quantum) || b.equals(quantum)) {
                lines.add(TextFormatting.LIGHT_PURPLE + I18n.format("tooltip.ultimate_apple_mod.quantum_apple.line1"));
            }
            if (MixerRecipes.stackOf(a).getItem() instanceof RainbowAppleItem || MixerRecipes.stackOf(b).getItem() instanceof RainbowAppleItem) {
                lines.add(TextFormatting.LIGHT_PURPLE + I18n.format("tooltip.ultimate_apple_mod.rainbow_apple.line1"));
            }
            return lines;
        }
        List<String> lines = new ArrayList<>();
        lines.add(name(a) + " + " + name(b));
        lines.add((ShakeBook.canMix(a, b) ? TextFormatting.GRAY : TextFormatting.RED)
            + I18n.format(KEY + (ShakeBook.canMix(a, b) ? "not_yet" : "impossible")));
        return lines;
    }

    private int cellX(int i, int page) { return left + page + i % COLUMNS * CELL; }
    private int cellY(int i)           { return top + GRID_TOP + i / COLUMNS * CELL; }

    private int cellAt(double mouseX, double mouseY, int page) {
        double x = mouseX - left - page, y = mouseY - top - GRID_TOP;
        if (x < 0 || y < 0 || x >= PAGE_WIDTH) return -1;
        int cell = (int) (y / CELL) * COLUMNS + (int) (x / CELL);
        return cell < ingredients.size() ? cell : -1;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        int cell = Math.max(cellAt(mouseX, mouseY, LEFT_PAGE), cellAt(mouseX, mouseY, RIGHT_PAGE));
        if (cell >= 0 && cell != selected) {
            selected = cell;
            mc.getSoundHandler().playSound(net.minecraft.client.audio.PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    /** Closes with the inventory key, like a chest. */
    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == mc.gameSettings.keyBindInventory.getKeyCode()) {
            mc.displayGuiScreen(null);
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }
}
