package de.maxi.ultimate_apple_mod.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Base of the effects of the mod: own 18x18 icon from textures/mob_effect/. */
public abstract class UamPotion extends Potion {
    private final ResourceLocation icon;

    protected UamPotion(String name, boolean bad, int color) {
        super(bad, color);
        setPotionName("effect.ultimate_apple_mod." + name);
        this.icon = new ResourceLocation("ultimate_apple_mod", "textures/mob_effect/" + name + ".png");
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        draw(mc, x + 6, y + 7);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        draw(mc, x + 3, y + 3);
    }

    @SideOnly(Side.CLIENT)
    private void draw(Minecraft mc, int x, int y) {
        mc.getTextureManager().bindTexture(icon);
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 18, 18, 18, 18);
    }
}
