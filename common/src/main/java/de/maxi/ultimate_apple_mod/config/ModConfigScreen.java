package de.maxi.ultimate_apple_mod.config;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** Settings screen: one button per {@link ModOption}, a click switches to the next value. */
@Environment(EnvType.CLIENT)
public class ModConfigScreen extends Screen {

    /** The lowest top row that leaves room for the title and the line about servers. */
    private static final int MIN_TOP = 34;

    @Nullable
    private final Screen parent;

    public ModConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("config.ultimate_apple_mod.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(200, (width - 30) / 2);
        int left = width / 2 - buttonWidth - 5;
        int top = topOfButtons();
        int row = rowHeight();

        ModOption[] options = ModOption.values();
        for (int i = 0; i < options.length; i++) {
            ModOption option = options[i];
            addRenderableWidget(Button.builder(label(option), button -> {
                    option.next();
                    button.setMessage(label(option));
                })
                .bounds(left + (i % 2) * (buttonWidth + 10), top + (i / 2) * row, buttonWidth, 20)
                .tooltip(Tooltip.create(option.description()))
                .build());
        }

        int bottom = top + rows() * row;
        bottom += Math.max(2, Math.min(12, height - bottom - 24));
        addRenderableWidget(Button.builder(Component.translatable("config.ultimate_apple_mod.reset"), button -> {
                for (ModOption option : ModOption.values()) option.reset();
                rebuildWidgets();
            })
            .bounds(left, bottom, buttonWidth, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
            .bounds(left + buttonWidth + 10, bottom, buttonWidth, 20).build());
    }

    private int topOfButtons() {
        int needed = rows() * rowHeight() + 40;
        return Math.max(MIN_TOP, Math.min(height / 4, (height - needed) / 2 + 14));
    }

    private static int rows() {
        return (ModOption.values().length + 1) / 2;
    }

    /** Closer together when the window is small, so that the last row still fits. */
    private int rowHeight() {
        return Math.max(21, Math.min(24, (height - MIN_TOP - 28) / rows()));
    }

    private static Component label(ModOption option) {
        return Component.empty().append(option.title()).append(": ").append(option.valueText());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, topOfButtons() - 28, 0xFFFFFF);
        // On someone else's server these settings have no effect
        if (minecraft != null && minecraft.level != null && !minecraft.hasSingleplayerServer()) {
            graphics.drawCenteredString(font, Component.translatable("config.ultimate_apple_mod.server")
                .withStyle(ChatFormatting.YELLOW), width / 2, topOfButtons() - 15, 0xFFFFFF);
        }
    }

    @Override
    public void onClose() {
        ModConfig.save();
        minecraft.setScreen(parent);
    }
}
