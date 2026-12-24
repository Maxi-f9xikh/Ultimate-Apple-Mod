package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.util.Give;
import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.ModTab;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.block.PuddleBlock;
import de.maxi.ultimate_apple_mod.util.EffectText;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEndermite;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;

/** A shake: drunk like a potion (and leaves the cup), or thrown when it is a bomb. */
public class ShakeItem extends ItemFood {
    public ShakeItem() {
        super(4, 0.5f, false);
        setRegistryName("shake");
        setTranslationKey("ultimate_apple_mod.shake");
        setCreativeTab(ModTab.TAB);
        setAlwaysEdible();
        setMaxStackSize(1);
    }

    /** The burn time of a coal shake, 0 for every other shake. */
    public static int burnTimeOf(@Nullable NBTTagCompound tag) {
        if (tag == null || !tag.getBoolean("isCoalFuel")) return 0;
        int burnTime = tag.hasKey("coalFuelBurnTime") ? tag.getInteger("coalFuelBurnTime") : CoalAppleItem.SHAKE_BURN_TIME;
        return Math.min(burnTime, CoalAppleItem.MAX_BURN_TIME);
    }

    @Override
    public int getItemBurnTime(ItemStack stack) {
        return burnTimeOf(stack.getTagCompound());
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.DRINK;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.getBoolean("isBomb")) {
            world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_SNOWBALL_THROW,
                SoundCategory.NEUTRAL, 0.5f, 0.4f / (world.rand.nextFloat() * 0.4f + 0.8f));
            if (!world.isRemote) {
                ShakeBombEntity bomb = new ShakeBombEntity(world, player, stack.copy());
                bomb.shoot(player, player.rotationPitch, player.rotationYaw, 0.0f, 1.5f, 1.0f);
                world.spawnEntity(bomb);
            }
            if (player.capabilities.isCreativeMode) return new ActionResult<>(EnumActionResult.SUCCESS, stack);
            return new ActionResult<>(EnumActionResult.SUCCESS, new ItemStack(ModRegistries.CUP_ITEM.get()));
        }
        return super.onItemRightClick(world, player, hand);
    }

    /** Remember the shake for the Shake Book while it is in the inventory. */
    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) {
        if (entity instanceof EntityPlayerMP && !world.isRemote && (world.getTotalWorldTime() + slot) % 10 == 0) {
            ShakeBook.discover((EntityPlayerMP) entity, stack.getTagCompound());
        }
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
        NBTTagCompound savedTag = stack.hasTagCompound() ? stack.getTagCompound().copy() : null;
        ItemStack result = super.onItemUseFinish(stack, world, entity);
        if (!world.isRemote && entity instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) entity;
            applyShakeEffects(savedTag, player, world);
            if (savedTag != null && savedTag.getBoolean("appleCore")) {
                // The cup comes into the hand below, so the core must not go there
                if (result.isEmpty()) player.setHeldItem(player.getActiveHand(), new ItemStack(ModRegistries.CUP_ITEM.get()));
                Give.orDrop(player, AppleCoreItem.empty());
            }
        }
        if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isCreativeMode) return result;
        return new ItemStack(ModRegistries.CUP_ITEM.get());
    }

    private void applyShakeEffects(@Nullable NBTTagCompound tag, EntityPlayerMP player, World world) {
        if (tag == null) return;
        PuddleBlock.spill(player, tag);
        ShakeEffects.applyPotionEffects(tag, player);

        int dragonCharges = tag.getInteger("dragonCharges");
        if (dragonCharges > 0) {
            DragonChargesCache.addCharges(player.getUniqueID(), dragonCharges);
            player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.dragon_charges_added", dragonCharges), true);
        }
        if (tag.getBoolean("lifesteal")) player.addPotionEffect(new PotionEffect(ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
        if (tag.getBoolean("witherCurse")) {
            List<EntityLivingBase> mobs = world.getEntitiesWithinAABB(EntityLivingBase.class,
                player.getEntityBoundingBox().grow(8.0), e -> e != player && e instanceof IMob);
            for (EntityLivingBase mob : mobs) mob.addPotionEffect(new PotionEffect(MobEffects.WITHER, 20 * 60, 1));
            if (!mobs.isEmpty()) player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.wither_curse_applied"), true);
        }
        if (tag.getBoolean("voidLaunch")) VoidAppleItem.launch(player, 20 * 15, true);
        if (tag.getBoolean("rewindEffect")) {
            player.sendStatusMessage(new TextComponentTranslation(ShakeEffects.rewind(player)
                ? "message.ultimate_apple_mod.rewind" : "message.ultimate_apple_mod.rewind_no_history"), true);
        }
        if (tag.getBoolean("orchardSpawn") && world instanceof WorldServer) {
            OrchardCallerItem.plantTrees((WorldServer) world, player.getPosition(), world.rand, 6);
        }
        if (tag.getBoolean("enderTeleport")) {
            int range = tag.hasKey("enderTeleportRange") ? tag.getInteger("enderTeleportRange") : 256;
            ShakeEffects.enderTeleport(player, range);
            if (world instanceof WorldServer && world.rand.nextFloat() < 0.003f) {
                EntityEndermite endermite = new EntityEndermite(world);
                endermite.setLocationAndAngles(player.posX, player.posY, player.posZ, world.rand.nextFloat() * 360.0f, 0.0f);
                world.spawnEntity(endermite);
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || tag.isEmpty()) {
            tooltip.add(UamItem.tr(TextFormatting.GRAY, "tooltip.ultimate_apple_mod.shake.no_effects"));
            return;
        }
        String names = ShakeBook.names(tag);
        if (names != null) tooltip.add(TextFormatting.GRAY + names);

        NBTTagList list = tag.getTagList("effects", 10);
        if (list.tagCount() > 0) {
            tooltip.add(UamItem.tr(TextFormatting.GOLD, "tooltip.ultimate_apple_mod.shake.effects"));
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound et = list.getCompoundTagAt(i);
                Potion potion = ForgeRegistries.POTIONS.getValue(new ResourceLocation(et.getString("id")));
                if (potion != null) tooltip.add(EffectText.line(potion, et.getInteger("amplifier"), et.getInteger("duration")));
            }
        }
        int dragonCharges = tag.getInteger("dragonCharges");
        if (dragonCharges > 0) tooltip.add(line(TextFormatting.GOLD, "", "dragon_charges", dragonCharges));
        if (tag.getBoolean("lifesteal")) tooltip.add(EffectText.line(ModRegistries.LIFESTEAL.get(), 0, 20 * 60));
        if (tag.getBoolean("witherCurse")) tooltip.add(line(TextFormatting.DARK_PURPLE, "", "wither_curse"));
        if (tag.getBoolean("clearsEffects")) tooltip.add(line(TextFormatting.AQUA, "", "clears_effects"));
        if (tag.getBoolean("voidLaunch")) tooltip.add(line(TextFormatting.BLUE, "\u2191 ", "void_launch"));
        if (tag.getBoolean("rewindEffect")) tooltip.add(line(TextFormatting.AQUA, "\u00ab ", "rewind"));
        if (tag.getBoolean("orchardSpawn")) tooltip.add(line(TextFormatting.DARK_GREEN, "", "orchard"));
        if (tag.getBoolean("enderTeleport")) tooltip.add(line(TextFormatting.DARK_PURPLE, "\u00bb ", "ender_teleport"));
        if (tag.getBoolean("isCoalFuel")) tooltip.add(line(TextFormatting.GOLD, "", "fuel", burnTimeOf(tag) / 200));
        if (tag.getBoolean("appleCore")) tooltip.add(line(TextFormatting.GOLD, "", "apple_core"));
        if (tag.getBoolean("isTntExplosion")) tooltip.add(line(TextFormatting.RED, "", "tnt"));
        if (tag.getBoolean("isBomb")) {
            tooltip.add(line(TextFormatting.RED, "! ", "throw"));
            tooltip.add(line(TextFormatting.GRAY, "", "impact"));
        } else {
            tooltip.add(line(TextFormatting.DARK_GRAY, "", "bonus"));
        }
    }

    @SideOnly(Side.CLIENT)
    private static String line(TextFormatting color, String icon, String key, Object... args) {
        return color + icon + net.minecraft.client.resources.I18n.format("tooltip.ultimate_apple_mod.shake." + key, args);
    }
}
