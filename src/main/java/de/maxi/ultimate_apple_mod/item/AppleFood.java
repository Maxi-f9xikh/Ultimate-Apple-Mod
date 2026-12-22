package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModTab;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Food of this mod. Minecraft 1.12.2 lets a food give only one effect, so this class gives
 * a whole list. It also knows whether the item survives fire and lava (Netherite and Nuclear Apple).
 */
public class AppleFood extends ItemFood {
    /** Makes a fresh effect every time the food is eaten. */
    public interface Eff {
        PotionEffect make();
    }

    private final List<Eff> effects = new ArrayList<>();
    private boolean fireproof;

    public AppleFood(String name, int nutrition, float saturation, boolean alwaysEat, int stack, Eff... effects) {
        super(nutrition, saturation, false);
        setRegistryName(name);
        setTranslationKey("ultimate_apple_mod." + name);
        setCreativeTab(ModTab.TAB);
        setMaxStackSize(stack);
        if (alwaysEat) setAlwaysEdible();
        for (Eff effect : effects) this.effects.add(effect);
    }

    public AppleFood fireproof() {
        this.fireproof = true;
        return this;
    }

    /** What the food gives, for the tooltip. */
    public List<PotionEffect> effects() {
        List<PotionEffect> list = new ArrayList<>();
        for (Eff effect : effects) list.add(effect.make());
        return list;
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return;
        for (Eff effect : effects) player.addPotionEffect(effect.make());
    }

    @Override
    public boolean hasCustomEntity(ItemStack stack) {
        return fireproof;
    }

    @Override
    public net.minecraft.entity.Entity createEntity(World world, net.minecraft.entity.Entity location, ItemStack stack) {
        if (!fireproof) return null;
        EntityItem item = new FireproofItem(world, location.posX, location.posY, location.posZ, stack);
        item.motionX = location.motionX;
        item.motionY = location.motionY;
        item.motionZ = location.motionZ;
        item.setPickupDelay(10);
        if (location instanceof EntityItem) {
            item.setThrower(((EntityItem) location).getThrower());
            item.setOwner(((EntityItem) location).getOwner());
        }
        return item;
    }

    /** An item that lies in lava or fire without burning, like netherite. */
    public static class FireproofItem extends EntityItem {
        public FireproofItem(World world) {
            super(world);
            isImmuneToFire = true;
        }

        public FireproofItem(World world, double x, double y, double z, ItemStack stack) {
            super(world, x, y, z, stack);
            isImmuneToFire = true;
        }
    }
}
