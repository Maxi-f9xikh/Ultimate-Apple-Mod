package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;

/** A thrown shake: the whole stack, with its tag, is kept in the entity. */
public class ShakeBombEntity extends EntityThrowable {
    private static final DataParameter<ItemStack> STACK = EntityDataManager.createKey(ShakeBombEntity.class, DataSerializers.ITEM_STACK);

    public ShakeBombEntity(World world) {
        super(world);
    }

    public ShakeBombEntity(World world, EntityLivingBase thrower, ItemStack shake) {
        super(world, thrower);
        setItem(shake);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(STACK, ItemStack.EMPTY);
    }

    public void setItem(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        dataManager.set(STACK, copy);
    }

    public ItemStack getItem() {
        ItemStack stack = dataManager.get(STACK);
        return stack.isEmpty() ? new ItemStack(ModRegistries.SHAKE_ITEM.get()) : stack;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setTag("Shake", getItem().writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        if (tag.hasKey("Shake")) setItem(new ItemStack(tag.getCompoundTag("Shake")));
    }

    @Override
    protected void onImpact(RayTraceResult result) {
        if (world.isRemote) return;
        NBTTagCompound tag = shakeTag();
        if (result.entityHit instanceof EntityLivingBase) {
            applyToTarget((EntityLivingBase) result.entityHit, tag);
            applyOnImpact(tag, result.hitVec);
        } else {
            for (EntityLivingBase e : world.getEntitiesWithinAABB(EntityLivingBase.class, getEntityBoundingBox().grow(4.0))) {
                applyToTarget(e, tag);
            }
            applyOnImpact(tag, result.hitVec);
        }
        explode(tag);
    }

    private void applyToTarget(EntityLivingBase target, @Nullable NBTTagCompound tag) {
        if (tag == null) return;
        ShakeEffects.applyPotionEffects(tag, target);
        if (tag.getBoolean("witherCurse")) target.addPotionEffect(new PotionEffect(MobEffects.WITHER, 20 * 30, 1));
        if (tag.getBoolean("voidLaunch")) VoidAppleItem.launch(target, 20 * 15, true);
        if (target instanceof EntityPlayerMP) {
            EntityPlayerMP player = (EntityPlayerMP) target;
            if (tag.getBoolean("rewindEffect") && ShakeEffects.rewind(player)) {
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentTranslation("message.ultimate_apple_mod.rewind"), true);
            }
            if (tag.getBoolean("enderTeleport")) {
                ShakeEffects.enderTeleport(player, tag.hasKey("enderTeleportRange") ? tag.getInteger("enderTeleportRange") : 256);
            }
        }
    }

    private void applyOnImpact(@Nullable NBTTagCompound tag, Vec3d impact) {
        if (tag == null || !(world instanceof WorldServer)) return;
        if (tag.getBoolean("orchardSpawn")) {
            OrchardCallerItem.plantTrees((WorldServer) world, new BlockPos(impact.x, impact.y, impact.z), world.rand, 6);
        }
        Entity owner = getThrower();
        if (owner instanceof EntityPlayerMP) {
            EntityPlayerMP thrower = (EntityPlayerMP) owner;
            int dragonCharges = tag.getInteger("dragonCharges");
            if (dragonCharges > 0) DragonChargesCache.addCharges(thrower.getUniqueID(), dragonCharges);
            if (tag.getBoolean("lifesteal")) thrower.addPotionEffect(new PotionEffect(ModRegistries.LIFESTEAL.get(), 20 * 60, 0));
        }
    }

    private void explode(@Nullable NBTTagCompound tag) {
        if (!(world instanceof WorldServer)) return;
        WorldServer sl = (WorldServer) world;
        if (tag != null && tag.getBoolean("isTntExplosion")) {
            float power = tag.hasKey("tntExplosionPower") ? tag.getFloat("tntExplosionPower") : 4.8f;
            world.createExplosion(this, posX, posY, posZ, power, ModOption.TNT_BLOCK_DAMAGE.isOn());
        } else {
            sl.spawnParticle(EnumParticleTypes.WATER_SPLASH, posX, posY, posZ, 40, 0.5, 0.5, 0.5, 0.15);
            sl.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, posX, posY, posZ, 12, 0.4, 0.4, 0.4, 0.08);
            world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_SPLASH_POTION_BREAK, SoundCategory.PLAYERS, 1.0f, 1.0f);
        }
        setDead();
    }

    @Nullable
    private NBTTagCompound shakeTag() {
        ItemStack stack = getItem();
        return stack.hasTagCompound() ? stack.getTagCompound() : null;
    }
}
