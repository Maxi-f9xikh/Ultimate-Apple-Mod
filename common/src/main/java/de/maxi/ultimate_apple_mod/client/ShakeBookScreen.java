package de.maxi.ultimate_apple_mod.client;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.item.RainbowAppleItem;
import de.maxi.ultimate_apple_mod.item.ShakeBookItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The open Shake Book. Left page: all ingredients. Right page: every shake with
 * the chosen ingredient, the second ingredient small in the corner. Shakes the
 * player never had are only a dark shape.
 */
@Environment(EnvType.CLIENT)
public class ShakeBookScreen extends Screen {

    private static final ResourceLocation TEXTURE =
        ResourceLocation.tryParse("ultimate_apple_mod:textures/gui/shake_book.png");
    private static final String KEY = "book.ultimate_apple_mod.";

    private static final int WIDTH = 304, HEIGHT = 206;
    private static final int COLUMNS = 7, ROWS = 7, CELL = 18;
    private static final int LEFT_PAGE = 15, RIGHT_PAGE = 163, GRID_TOP = 32, PAGE_WIDTH = COLUMNS * CELL;
    private static final int INK = 0x4A2F18, FADED_INK = 0x8A6A48;

    /** Stays chosen while the game runs. */
    private static int selected;

    private final InteractionHand hand;
    private final List<Item> ingredients = ShakeBook.ingredients();
    private final Map<String, ItemStack> shakes = new HashMap<>();
    private final ItemStack unknown = new ItemStack(ModRegistries.SHAKE_ITEM.get());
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
    public void renderBackground(PoseStack pose) {
        super.renderBackground(pose);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShaderTexture(0, TEXTURE);
        blit(pose, left, top, 0, 0, WIDTH, HEIGHT, 512, 256);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        readBook();
        Item chosen = ingredients.get(selected);

        heading(pose, title, "", LEFT_PAGE);
        heading(pose, name(chosen), " + ...", RIGHT_PAGE);
        for (int i = 0; i < ingredients.size(); i++) {
            drawIngredient(pose, i);
            drawShake(pose, i, chosen);
        }
        count(pose, new TranslatableComponent(KEY + "total", known.cardinality(), ShakeBook.total()),
            known.cardinality(), ShakeBook.total(), LEFT_PAGE);
        count(pose, new TranslatableComponent(KEY + "mixed", mixed[selected], possible[selected]),
            mixed[selected], possible[selected], RIGHT_PAGE);

        int cell = cellAt(mouseX, mouseY, LEFT_PAGE);
        if (cell >= 0) {
            highlight(pose, cell, LEFT_PAGE);
            renderComponentTooltip(pose, List.of(name(ingredients.get(cell)),
                new TranslatableComponent(KEY + "mixed", mixed[cell], possible[cell]).withStyle(ChatFormatting.GRAY)),
                mouseX, mouseY);
        }
        cell = cellAt(mouseX, mouseY, RIGHT_PAGE);
        if (cell >= 0 && cell != selected) {
            highlight(pose, cell, RIGHT_PAGE);
            renderComponentTooltip(pose, describe(chosen, ingredients.get(cell)), mouseX, mouseY);
        }
    }

    private void drawIngredient(PoseStack pose, int i) {
        int x = cellX(i, LEFT_PAGE), y = cellY(i);
        if (i == selected) fill(pose, x, y, x + CELL, y + CELL, 0x60A0703C);
        itemRenderer.renderGuiItem(new ItemStack(ingredients.get(i)), x + 1, y + 1);
        if (mixed[i] == possible[i]) outline(pose, x, y, CELL, CELL, 0xFFE3A91B); // all done
        if (i == selected) outline(pose, x, y, CELL, CELL, 0xFF6B4524);
    }

    private void drawShake(PoseStack pose, int i, Item chosen) {
        if (i == selected) return;
        int x = cellX(i, RIGHT_PAGE), y = cellY(i);
        Item other = ingredients.get(i);
        if (ShakeBook.contains(known, chosen, other)) {
            itemRenderer.renderGuiItem(shake(chosen, other), x + 1, y + 1);
        } else if (ShakeBook.canMix(chosen, other)) {
            drawShape(unknown, x + 1, y + 1);
        } else {
            font.draw(pose, "✕", x + 4, y + 3, 0xB03A2E);
        }
        // Second ingredient, half as big and in front of the shake
        PoseStack view = RenderSystem.getModelViewStack();
        view.pushPose();
        view.translate(x + 9, y + 9, 200);
        view.scale(0.5f, 0.5f, 0.5f);
        RenderSystem.applyModelViewMatrix();
        itemRenderer.renderGuiItem(new ItemStack(other), 0, 0);
        view.popPose();
        RenderSystem.applyModelViewMatrix();
    }

    /** Only the dark shape of the item. The game resets the shader colour, so the vertices get the colour. */
    private void drawShape(ItemStack stack, int x, int y) {
        PoseStack pose = new PoseStack();
        pose.translate(x + 8, y + 8, 100);
        pose.scale(16, -16, 16);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        Lighting.setupForFlatItems();
        itemRenderer.renderStatic(stack, ItemTransforms.TransformType.GUI, LightTexture.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY, pose,
            type -> new TintedVertices(buffers.getBuffer(type), 0.30f, 0.17f, 0.10f, 0.5f), 0);
        buffers.endBatch();
        RenderSystem.enableDepthTest();
        Lighting.setupFor3DItems();
    }

    private static void outline(PoseStack pose, int x, int y, int width, int height, int color) {
        fill(pose, x, y, x + width, y + 1, color);
        fill(pose, x, y + height - 1, x + width, y + height, color);
        fill(pose, x, y + 1, x + 1, y + height - 1, color);
        fill(pose, x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private void highlight(PoseStack pose, int cell, int page) {
        int x = cellX(cell, page), y = cellY(cell);
        // Over the items, like the highlighted slot of a chest
        RenderSystem.disableDepthTest();
        RenderSystem.colorMask(true, true, true, false);
        fill(pose, x + 1, y + 1, x + 17, y + 17, 0x60FFFFFF);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.enableDepthTest();
    }

    /** One line at the top of a page; the text is shortened if the page is too narrow. */
    private void heading(PoseStack pose, Component text, String end, int page) {
        String line = text.getString();
        int room = PAGE_WIDTH - font.width(end);
        if (font.width(line) > room) {
            line = font.plainSubstrByWidth(line, room - font.width("...")).stripTrailing() + "...";
        }
        line += end;
        font.draw(pose, line, left + page + (PAGE_WIDTH - font.width(line)) / 2, top + 16, INK);
    }

    /** Number of shakes with a bar below the grid. */
    private void count(PoseStack pose, Component text, int value, int maximum, int page) {
        int x = left + page, y = top + GRID_TOP + ROWS * CELL + 7;
        font.draw(pose, text, x + (PAGE_WIDTH - font.width(text)) / 2, y, FADED_INK);
        fill(pose, x, y + 11, x + PAGE_WIDTH, y + 14, 0x508A6A48);
        if (value > 0) fill(pose, x, y + 11, x + Math.max(1, PAGE_WIDTH * value / maximum), y + 14, 0xFF7DA02C);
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
            shake.setTag(MixerBlockEntityBase.mix(new ItemStack(a), new ItemStack(b), null));
            return shake;
        });
    }

    private List<Component> describe(Item a, Item b) {
        if (ShakeBook.contains(known, a, b)) {
            List<Component> lines = new ArrayList<>(getTooltipFromItem(shake(a, b)));
            if (a == ModRegistries.QUANTUM_APPLE.get() || b == ModRegistries.QUANTUM_APPLE.get()) {
                lines.add(new TranslatableComponent("tooltip.ultimate_apple_mod.quantum_apple.line1")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (a instanceof RainbowAppleItem || b instanceof RainbowAppleItem) {
                lines.add(new TranslatableComponent("tooltip.ultimate_apple_mod.rainbow_apple.line1")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            return lines;
        }
        return List.of(
            new TextComponent("").append(name(a)).append(" + ").append(name(b)),
            new TranslatableComponent(KEY + (ShakeBook.canMix(a, b) ? "not_yet" : "impossible"))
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
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int cell = Math.max(cellAt(mouseX, mouseY, LEFT_PAGE), cellAt(mouseX, mouseY, RIGHT_PAGE));
        if (cell >= 0 && cell != selected) {
            selected = cell;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0f));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Closes with the inventory key, like a chest. */
    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
}
