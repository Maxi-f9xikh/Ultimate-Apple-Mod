package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.config.ModConfig;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** The settings window: one button per option, a click goes to the next value. */
public class ModConfigScreen extends GuiScreen {
    private static final int ROW = 24;
    private final GuiScreen parent;
    private final List<GuiButton> optionButtons = new ArrayList<>();

    public ModConfigScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        optionButtons.clear();
        ModOption[] options = ModOption.values();
        int rows = (options.length + 1) / 2;
        int top = Math.max(32, (height - rows * ROW - 40) / 2);
        for (int i = 0; i < options.length; i++) {
            int x = width / 2 - 155 + (i % 2) * 160;
            int y = top + (i / 2) * ROW;
            GuiButton button = new GuiButton(i, x, y, 150, 20, label(options[i]));
            buttonList.add(button);
            optionButtons.add(button);
        }
        buttonList.add(new GuiButton(100, width / 2 - 155, height - 30, 100, 20, I18n.format("controls.reset")));
        buttonList.add(new GuiButton(101, width / 2 + 5, height - 30, 150, 20, I18n.format("gui.done")));
    }

    private String label(ModOption option) {
        return option.title() + ": " + option.valueText();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id < ModOption.values().length) {
            ModOption option = ModOption.values()[button.id];
            option.next();
            button.displayString = label(option);
        } else if (button.id == 100) {
            for (ModOption option : ModOption.values()) option.reset();
            for (int i = 0; i < optionButtons.size(); i++) optionButtons.get(i).displayString = label(ModOption.values()[i]);
        } else if (button.id == 101) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    public void onGuiClosed() {
        ModConfig.save();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, I18n.format("config.ultimate_apple_mod.title"), width / 2, 12, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        for (int i = 0; i < optionButtons.size(); i++) {
            if (optionButtons.get(i).isMouseOver()) {
                List<String> lines = new ArrayList<>();
                lines.add(ModOption.values()[i].description());
                drawHoveringText(fontRenderer.listFormattedStringToWidth(lines.get(0), 200), mouseX, mouseY);
            }
        }
    }
}
