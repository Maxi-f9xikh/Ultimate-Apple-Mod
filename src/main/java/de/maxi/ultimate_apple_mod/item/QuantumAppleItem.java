package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.util.Give;
import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerRecipes;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Eating it gives the effect of a random other apple: 60 % a good one, 40 % a bad one. */
public class QuantumAppleItem extends AppleFood {
    private static final Random RNG = new Random();
    private static volatile List<MixerRecipes.ShakeContribution> positivePool = null;
    private static volatile List<MixerRecipes.ShakeContribution> negativePool = null;

    public QuantumAppleItem() {
        super("quantum_apple", 6, 0.6f, true, 64);
    }

    private static void ensurePools() {
        if (positivePool != null) return;
        List<MixerRecipes.ShakeContribution> pos = new ArrayList<>();
        List<MixerRecipes.ShakeContribution> neg = new ArrayList<>();
        for (MixerRecipes.ShakeContribution c : MixerRecipes.getRandomizableContributions()) {
            if (isNegative(c)) neg.add(c); else pos.add(c);
        }
        negativePool = neg;
        positivePool = pos;
    }

    private static boolean isNegative(MixerRecipes.ShakeContribution c) {
        for (MixerRecipes.EffectData e : c.effects()) {
            String path = e.id().getPath();
            if (path.equals("hunger") || path.equals("nausea") || path.equals("slowness") || path.equals("weakness")
                    || path.equals("blindness") || path.equals("curse_of_rotten")) return true;
        }
        return false;
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayerMP) {
            ensurePools();
            List<MixerRecipes.ShakeContribution> pool = RNG.nextDouble() < 0.6 ? positivePool : negativePool;
            if (pool != null && !pool.isEmpty()) applyContribution(pool.get(RNG.nextInt(pool.size())), (EntityPlayerMP) entity, world);
        }
        return result;
    }

    private static void applyContribution(MixerRecipes.ShakeContribution chosen, EntityPlayerMP player, World world) {
        if (MixerRecipes.givesAppleCore(chosen)) Give.orDrop(player, AppleCoreItem.empty());
        if (chosen.clearsEffects()) player.clearActivePotions();
        for (MixerRecipes.EffectData e : chosen.effects()) {
            Potion potion = ForgeRegistries.POTIONS.getValue(e.id());
            if (potion != null) player.addPotionEffect(new PotionEffect(potion, e.duration(), e.amplifier()));
        }
        if (chosen.dragonCharges() > 0) {
            DragonChargesCache.addCharges(player.getUniqueID(), chosen.dragonCharges());
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.dragon_charges_added", chosen.dragonCharges()), true);
        }
        if (chosen.lifesteal()) player.addPotionEffect(new PotionEffect(ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
        if (chosen.witherCurse()) {
            List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().grow(8.0), e -> e != player && e instanceof IMob);
            for (EntityLivingBase mob : mobs) mob.addPotionEffect(new PotionEffect(MobEffects.WITHER, 20 * 60, 1));
            if (!mobs.isEmpty()) player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.wither_curse_applied"), true);
        }
        if (chosen.voidLaunch()) VoidAppleItem.launch(player, 20 * 25, true);
        if (chosen.rewindEffect()) {
            player.sendStatusMessage(new TextComponentTranslation(ShakeEffects.rewind(player)
                ? "message.ultimate_apple_mod.rewind" : "message.ultimate_apple_mod.rewind_no_history"), true);
        }
        if (chosen.orchardSpawn() && world instanceof WorldServer) {
            OrchardCallerItem.plantTrees((WorldServer) world, player.getPosition(), world.rand, 4);
        }
        if (chosen.enderTeleport()) ShakeEffects.enderTeleport(player, 256);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(UamItem.tr(TextFormatting.GOLD, "tooltip.ultimate_apple_mod.quantum_apple.line1"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.quantum_apple.line2"));
        tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.quantum_apple.line3"));
        tooltip.add(UamItem.tr(TextFormatting.DARK_GRAY, "tooltip.ultimate_apple_mod.quantum_apple.line4"));
    }
}
