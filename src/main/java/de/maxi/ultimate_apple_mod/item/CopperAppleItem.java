package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Copper Apple: oxidises over time in the inventory, four stages (0 to 3). Oxidation is
 * probabilistic and stores no NBT, so stacks of one stage stay stackable. Each apple has a
 * small chance to advance every second (about 15 to 20 minutes per stage); rain doubles it.
 * Waxed apples never advance. One apple of a stack at a time changes.
 */
public class CopperAppleItem extends AppleFood {
    public static final int OXIDATION_MIN_SECONDS = 900;
    public static final int OXIDATION_MAX_SECONDS = 1_200;
    private static final double OXIDATION_AVG_SECONDS = (OXIDATION_MIN_SECONDS + OXIDATION_MAX_SECONDS) / 2.0;

    private static final String[] NEXT_STAGE_IDS = {"exposed_copper_apple", "weathered_copper_apple", "oxidized_copper_apple"};
    private static final String[] OXIDATION_MESSAGES = {
        "message.ultimate_apple_mod.copper_apple.stage1",
        "message.ultimate_apple_mod.copper_apple.stage2",
        "message.ultimate_apple_mod.copper_apple.stage3"
    };

    private final int stage;
    private final boolean waxed;

    public CopperAppleItem(String name, int nutrition, float saturation, int stage, boolean waxed, Eff... effects) {
        super(name, nutrition, saturation, true, 64, effects);
        this.stage = stage;
        this.waxed = waxed;
    }

    public int getStage()    { return stage; }
    public boolean isWaxed() { return waxed; }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (world.isRemote || waxed || stage >= 3 || !ModOption.COPPER_OXIDATION.isOn()) return;
        if (!(entity instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) entity;
        if (world.getTotalWorldTime() % 20 != 0) return;
        double p = 1.0 / OXIDATION_AVG_SECONDS;
        if (world.isRainingAt(player.getPosition())) p *= 2.0;
        double pAny = 1.0 - Math.pow(1.0 - p, stack.getCount());
        if (world.rand.nextDouble() < pAny) {
            Item next = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ultimate_apple_mod.MOD_ID, NEXT_STAGE_IDS[stage]));
            if (next != null && next != Items.AIR) {
                stack.shrink(1);
                ItemStack nextStack = new ItemStack(next, 1);
                if (!player.inventory.addItemStackToInventory(nextStack)) player.dropItem(nextStack, false);
                player.sendStatusMessage(new TextComponentTranslation(OXIDATION_MESSAGES[stage]), true);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String k = "tooltip.ultimate_apple_mod.copper_apple.";
        if (waxed) {
            tooltip.add(UamItem.tr(TextFormatting.YELLOW, k + "waxed"));
        } else if (stage < 3) {
            tooltip.add(UamItem.tr(TextFormatting.GRAY, k + "time_to_oxidize"));
            if (GuiScreen.isShiftKeyDown()) {
                tooltip.add(UamItem.tr(TextFormatting.GRAY, k + "oxidizes_slowly"));
                tooltip.add(UamItem.tr(TextFormatting.GRAY, k + "rain_doubles"));
                tooltip.add(UamItem.tr(TextFormatting.DARK_GRAY, k + "wax_to_stop"));
            }
        } else {
            tooltip.add(UamItem.tr(TextFormatting.DARK_GREEN, k + "fully_oxidized"));
        }
    }
}
