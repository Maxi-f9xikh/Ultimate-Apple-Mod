package de.maxi.ultimate_apple_mod.config;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** Settings screen: one button per {@link ModOption}, a click switches to the next value. */
@Environment(EnvType.CLIENT)
public class ModConfigScreen extends Screen {

    /** The lowest top row that leaves room for the title and the line about servers. */
    private static final int MIN_TOP = 34;

    @Nullable
    private final Screen parent;

    /** The button under the mouse or chosen with the keyboard, and what its description says. */
    @Nullable
    private Button describedButton;
    @Nullable
    private ModOption described;

    public ModConfigScreen(@Nullable Screen parent) {
        super(new TranslatableComponent("config.ultimate_apple_mod.title"));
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
            addRenderableWidget(new Button(left + (i % 2) * (buttonWidth + 10), top + (i / 2) * row,
                buttonWidth, 20, label(option), button -> {
                    option.next();
                    button.setMessage(label(option));
                }, new Button.OnTooltip() {
                    @Override
                    public void onTooltip(Button button, PoseStack pose, int mouseX, int mouseY) {
                        describedButton = button;
                        described = option;
                    }

                    @Override
                    public void narrateTooltip(Consumer<Component> narrator) {
                        narrator.accept(option.description());
                    }
                }));
        }

        int bottom = top + rows() * row;
        bottom += Math.max(2, Math.min(12, height - bottom - 24));
        addRenderableWidget(new Button(left, bottom, buttonWidth, 20,
            new TranslatableComponent("config.ultimate_apple_mod.reset"), button -> {
                for (ModOption option : ModOption.values()) option.reset();
                init(minecraft, width, height);
            }));
        addRenderableWidget(new Button(left + buttonWidth + 10, bottom, buttonWidth, 20,
            CommonComponents.GUI_DONE, button -> onClose()));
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
        return new TextComponent("").append(option.title()).append(": ").append(option.valueText());
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        describedButton = null;
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partialTick);
        drawCenteredString(pose, font, title, width / 2, topOfButtons() - 28, 0xFFFFFF);
        // On someone else's server these settings have no effect
        if (minecraft != null && minecraft.level != null && !minecraft.hasSingleplayerServer()) {
            drawCenteredString(pose, font, new TranslatableComponent("config.ultimate_apple_mod.server")
                .withStyle(ChatFormatting.YELLOW), width / 2, topOfButtons() - 15, 0xFFFFFF);
        }
        if (describedButton != null) drawDescription(pose, mouseX, mouseY);
    }

    /** In front of everything, and above or below the button so that its text stays readable. */
    private void drawDescription(PoseStack pose, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = font.split(described.description(), 170);
        int tipWidth = lines.stream().mapToInt(font::width).max().orElse(0);
        int tipHeight = lines.size() == 1 ? 8 : lines.size() * 10;
        int buttonTop = describedButton.y, buttonHeight = describedButton.getHeight();
        int x, y;
        if (describedButton.isMouseOver(mouseX, mouseY)) {
            x = mouseX + 12 + tipWidth > width - 5 ? Math.max(mouseX - 12 - tipWidth, 9) : mouseX + 12;
            y = mouseY + 3;
            if (buttonTop + 2 * buttonHeight + tipHeight + 6 <= height - 5) {
                y += gap(y - buttonTop, buttonHeight);
            } else {
                y -= tipHeight + 6 + gap(y - buttonTop - buttonHeight, buttonHeight);
            }
        } else {
            x = describedButton.x + 3;
            y = buttonTop + buttonHeight + 4;
            if (y + tipHeight + 3 > height) y = buttonTop - tipHeight - 4;
        }
        renderTooltip(pose, lines, x - 12, y + 12); // moves them back by the same amount
    }

    private static int gap(int distance, int buttonHeight) {
        return Math.round(Mth.lerp(Math.min(Math.abs(distance), buttonHeight) / (float) buttonHeight,
            buttonHeight - 3, 5));
    }

    @Override
    public void onClose() {
        ModConfig.save();
        minecraft.setScreen(parent);
    }
}
