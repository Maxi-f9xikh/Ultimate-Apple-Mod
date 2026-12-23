package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.item.ShakeBookItem;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import de.maxi.ultimate_apple_mod.util.NbtCompat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The open Shake Book. Left page: all ingredients. Right page: every shake with
 * the chosen ingredient, the second ingredient small in the corner. Shakes the
 * player never had are only a dark shape.
 */
@Environment(EnvType.CLIENT)
public class ShakeBookScreen extends Screen {

    private static final ResourceLocation TEXTURE =
        ResourceLocation.tryParse("ultimate_apple_mod:textures/gui/shake_book.png");
    /** The layers of the shake item model. */
    private static final List<ResourceLocation> SHAKE_LAYERS = Stream.of("cup", "shake_foam", "shake_top", "shake_bottom")
        .map(name -> ResourceLocation.tryParse("ultimate_apple_mod:textures/item/" + name + ".png")).toList();
    private static final String KEY = "book.ultimate_apple_mod.";

    private static final int WIDTH = 304, HEIGHT = 206;
    private static final int COLUMNS = 7, ROWS = 7, CELL = 18;
    private static final int LEFT_PAGE = 15, RIGHT_PAGE = 163, GRID_TOP = 32, PAGE_WIDTH = COLUMNS * CELL;
    private static final int INK = 0xFF4A2F18, FADED_INK = 0xFF8A6A48;
    /** Colour of a shake the player never had. */
    private static final int UNKNOWN = 0x804D2B1A;

    /** Stays chosen while the game runs. */
    private static int selected;

    private final InteractionHand hand;
    private final List<Item> ingredients = ShakeBook.ingredients();
    private final Map<String, ItemStack> shakes = new HashMap<>();
    /** Number of shakes each ingredient can make, and how many of them the player had. */
    private final int[] possible = new int[ingredients.size()], mixed = new int[ingredients.size()];
    private BitSet known = new BitSet();
    private int left, top;

    public ShakeBookScreen(InteractionHand hand) {
        super(new ItemStack(ModRegistries.SHAKE_BOOK.get()).getHoverName());
        this.hand = hand;
        for (int i = 0; i < possible.length; i++) {
            for (Item other : ingredients) if (ShakeBook.canMix(ingredients.get(i), other)) possible[i]++;
        }
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        selected = Math.min(selected, ingredients.size() - 1);
    }

    @Override
    public void tick() {
        if (!(minecraft.player.getItemInHand(hand).getItem() instanceof ShakeBookItem)) onClose();
    }

    /** The server has to keep running: it fills the book right after it was opened. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ── Drawing ────────────────────────────────────────────────────────────

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, left, top, 0, 0, WIDTH, HEIGHT, 512, 256);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        readBook();
        Item chosen = ingredients.get(selected);

        heading(graphics, title, "", LEFT_PAGE);
        heading(graphics, name(chosen), " + ...", RIGHT_PAGE);
        for (int i = 0; i < ingredients.size(); i++) {
            drawIngredient(graphics, i);
            drawShake(graphics, i, chosen);
        }
        count(graphics, Component.translatable(KEY + "total", known.cardinality(), ShakeBook.total()),
            known.cardinality(), ShakeBook.total(), LEFT_PAGE);
        count(graphics, Component.translatable(KEY + "mixed", mixed[selected], possible[selected]),
            mixed[selected], possible[selected], RIGHT_PAGE);

        int cell = cellAt(mouseX, mouseY, LEFT_PAGE);
        if (cell >= 0) {
            highlight(graphics, cell, LEFT_PAGE);
            graphics.setComponentTooltipForNextFrame(font, List.of(name(ingredients.get(cell)),
                Component.translatable(KEY + "mixed", mixed[cell], possible[cell]).withStyle(ChatFormatting.GRAY)),
                mouseX, mouseY);
        }
        cell = cellAt(mouseX, mouseY, RIGHT_PAGE);
        if (cell >= 0 && cell != selected) {
            highlight(graphics, cell, RIGHT_PAGE);
            graphics.setComponentTooltipForNextFrame(font, describe(chosen, ingredients.get(cell)), mouseX, mouseY);
        }
    }

    private void drawIngredient(GuiGraphics graphics, int i) {
        int x = cellX(i, LEFT_PAGE), y = cellY(i);
        if (i == selected) graphics.fill(x, y, x + CELL, y + CELL, 0x60A0703C);
        graphics.renderItem(new ItemStack(ingredients.get(i)), x + 1, y + 1);
        if (mixed[i] == possible[i]) graphics.submitOutline(x, y, CELL, CELL, 0xFFE3A91B); // all done
        if (i == selected) graphics.submitOutline(x, y, CELL, CELL, 0xFF6B4524);
    }

    private void drawShake(GuiGraphics graphics, int i, Item chosen) {
        if (i == selected) return;
        int x = cellX(i, RIGHT_PAGE), y = cellY(i);
        Item other = ingredients.get(i);
        if (ShakeBook.contains(known, chosen, other)) {
            graphics.renderItem(shake(chosen, other), x + 1, y + 1);
        } else if (ShakeBook.canMix(chosen, other)) {
            drawUnknownShake(graphics, x + 1, y + 1);
        } else {
            graphics.drawString(font, "✕", x + 4, y + 3, 0xFFB03A2E, false);
        }
        // Second ingredient, half as big and in front of the shake
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 9, y + 9);
        graphics.pose().scale(0.5f, 0.5f);
        graphics.renderItem(new ItemStack(other), 0, 0);
        graphics.pose().popMatrix();
    }

    /** Items cannot be drawn in another colour, so this draws the layers of the shake one by one. */
    private static void drawUnknownShake(GuiGraphics graphics, int x, int y) {
        for (int layer = 0; layer < SHAKE_LAYERS.size(); layer++) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, SHAKE_LAYERS.get(layer), x, y, 0, 0, 16, 16, 16, 16,
                ARGB.multiply(ShakeColors.itemTint(ItemStack.EMPTY, layer), UNKNOWN));
        }
    }

    private void highlight(GuiGraphics graphics, int cell, int page) {
        int x = cellX(cell, page), y = cellY(cell);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x60FFFFFF);
    }

    /** One line at the top of a page; the text is shortened if the page is too narrow. */
    private void heading(GuiGraphics graphics, Component text, String end, int page) {
        String line = text.getString();
        int room = PAGE_WIDTH - font.width(end);
        if (font.width(line) > room) {
            line = font.plainSubstrByWidth(line, room - font.width("...")).stripTrailing() + "...";
        }
        line += end;
        graphics.drawString(font, line, left + page + (PAGE_WIDTH - font.width(line)) / 2, top + 16, INK, false);
    }

    /** Number of shakes with a bar below the grid. */
    private void count(GuiGraphics graphics, Component text, int value, int maximum, int page) {
        int x = left + page, y = top + GRID_TOP + ROWS * CELL + 7;
        graphics.drawString(font, text, x + (PAGE_WIDTH - font.width(text)) / 2, y, FADED_INK, false);
        graphics.fill(x, y + 11, x + PAGE_WIDTH, y + 14, 0x508A6A48);
        if (value > 0) graphics.fill(x, y + 11, x + Math.max(1, PAGE_WIDTH * value / maximum), y + 14, 0xFF7DA02C);
    }

    // ── Content ────────────────────────────────────────────────────────────

    private static Component name(Item item) {
        return new ItemStack(item).getHoverName();
    }

    private void readBook() {
        BitSet now = ShakeBook.read(minecraft.player.getItemInHand(hand));
        if (now.equals(known)) return;
        known = now;
        for (int i = 0; i < mixed.length; i++) {
            mixed[i] = 0;
            for (Item other : ingredients) if (ShakeBook.contains(known, ingredients.get(i), other)) mixed[i]++;
        }
    }

    private ItemStack shake(Item a, Item b) {
        return shakes.computeIfAbsent(ShakeBook.pair(a, b), pair -> {
            ItemStack shake = new ItemStack(ModRegistries.SHAKE_ITEM.get());
            NbtCompat.setTag(shake, MixerBlockEntityBase.mix(new ItemStack(a), new ItemStack(b), null));
            return shake;
        });
    }

    private List<Component> describe(Item a, Item b) {
        if (ShakeBook.contains(known, a, b)) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(minecraft, shake(a, b)));
            if (a == ModRegistries.QUANTUM_APPLE.get() || b == ModRegistries.QUANTUM_APPLE.get()) {
                lines.add(Component.translatable("tooltip.ultimate_apple_mod.quantum_apple.line1")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (a instanceof RainbowAppleItem || b instanceof RainbowAppleItem) {
                lines.add(Component.translatable("tooltip.ultimate_apple_mod.rainbow_apple.line1")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            return lines;
        }
        return List.of(
            Component.empty().append(name(a)).append(" + ").append(name(b)),
            Component.translatable(KEY + (ShakeBook.canMix(a, b) ? "not_yet" : "impossible"))
                .withStyle(ShakeBook.canMix(a, b) ? ChatFormatting.GRAY : ChatFormatting.RED));
    }

    // ── Mouse and keys ─────────────────────────────────────────────────────

    private int cellX(int i, int page) { return left + page + i % COLUMNS * CELL; }
    private int cellY(int i)           { return top + GRID_TOP + i / COLUMNS * CELL; }

    /** Number of the ingredient under the mouse on this page, -1 for none. */
    private int cellAt(double mouseX, double mouseY, int page) {
        double x = mouseX - left - page, y = mouseY - top - GRID_TOP;
        if (x < 0 || y < 0 || x >= PAGE_WIDTH) return -1;
        int cell = (int) (y / CELL) * COLUMNS + (int) (x / CELL);
        return cell < ingredients.size() ? cell : -1;
    }

    /** A click on either page opens the shakes of that ingredient. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int cell = Math.max(cellAt(event.x(), event.y(), LEFT_PAGE), cellAt(event.x(), event.y(), RIGHT_PAGE));
        if (cell >= 0 && cell != selected) {
            selected = cell;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** Closes with the inventory key, like a chest. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
