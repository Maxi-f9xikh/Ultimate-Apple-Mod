package de.maxi.ultimate_apple_mod.event;

import net.minecraft.entity.boss.EntityDragon;
import net.minecraftforge.event.world.GetCollisionBoxesEvent;
import net.minecraftforge.event.world.ChunkDataEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import de.maxi.ultimate_apple_mod.item.AmberEntity;
import de.maxi.ultimate_apple_mod.block.CooledLavaBlock;
import de.maxi.ultimate_apple_mod.Amber;
import de.maxi.ultimate_apple_mod.AirBubble;
import de.maxi.ultimate_apple_mod.DecayHelper;
import de.maxi.ultimate_apple_mod.FrozenMobCache;
import de.maxi.ultimate_apple_mod.Magnet;
import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.RewindPositionCache;
import de.maxi.ultimate_apple_mod.ShakeBook;
import de.maxi.ultimate_apple_mod.config.ModOption;
import de.maxi.ultimate_apple_mod.item.TntAppleEntity;
import de.maxi.ultimate_apple_mod.util.Advancements;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityEvoker;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.lang.reflect.Method;
import java.util.Random;
import java.util.WeakHashMap;

/** All the server side reactions of the mod. */
public class ModEvents {
    private static final Random RNG = new Random();
    private static final WeakHashMap<EntityPlayer, Boolean> ROTTEN_STATE = new WeakHashMap<>();
    private static int tickCounter = 0;
    private static Method setSize;

    // ---- Curse of Rotten: the player is only 0.25 x 0.6 blocks big --------------------------

    private static void shrink(EntityPlayer player, boolean on) {
        if (!on) return;
        if (player.width != 0.25f || player.height != 0.6f) callSetSize(player, 0.25f, 0.6f);
    }

    private static void callSetSize(Entity entity, float width, float height) {
        try {
            if (setSize == null) {
                try {
                    setSize = Entity.class.getDeclaredMethod("func_70105_a", float.class, float.class);
                } catch (NoSuchMethodException e) {
                    setSize = Entity.class.getDeclaredMethod("setSize", float.class, float.class);
                }
                setSize.setAccessible(true);
            }
            setSize.invoke(entity, width, height);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        boolean rotten = player.isPotionActive(ModRegistries.CURSE_OF_ROTTEN.get());
        if (event.phase == TickEvent.Phase.START) {
            Boolean prev = ROTTEN_STATE.get(player);
            if (prev == null || prev != rotten) {
                ROTTEN_STATE.put(player, rotten);
                if (!rotten) callSetSize(player, 0.6f, 1.8f);
            }
            shrink(player, rotten);
            return;
        }
        // END
        shrink(player, rotten);
        if (player.world.isRemote) return;

        // Decay of the vanilla apples in the inventory, once per second
        if (player.world.getTotalWorldTime() % 20 == 0) decay(player);
    }

    private void decay(EntityPlayer player) {
        long now = player.world.getTotalWorldTime();
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            long threshold = DecayHelper.getDecayThreshold(stack);
            if (threshold == 0) continue;
            if (!ModOption.APPLE_DECAY.isOn()) {
                DecayHelper.removeTimer(stack);
                continue;
            }
            NBTTagCompound tag = stack.getTagCompound();
            if (tag == null) {
                tag = new NBTTagCompound();
                stack.setTagCompound(tag);
            }
            if (!tag.hasKey(DecayHelper.DECAY_TAG)) {
                tag.setLong(DecayHelper.DECAY_TAG, now);
                continue;
            }
            if (now - tag.getLong(DecayHelper.DECAY_TAG) < threshold) continue;
            player.inventory.setInventorySlotContents(i, DecayHelper.getDecayReplacement(stack));
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Magnet.collectMined();
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) return;
        // Time Freeze: when the effect has gone, mobs get their AI back
        FrozenMobCache.tick(server);
        AirBubble.tick(server);
        Amber.afterDamage(server);
        if (++tickCounter % 20 != 0) return;
        for (WorldServer level : server.worlds) RewindPositionCache.recordAll(level.playerEntities);
    }

    /** Magnet Apple: the drops of a mined block go straight into the inventory. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof EntityPlayerMP) Magnet.breaking((EntityPlayerMP) event.getPlayer(), event.getPos());
    }

    @SubscribeEvent
    public void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.player instanceof EntityPlayerMP) ShakeBook.onJoin((EntityPlayerMP) event.player);
    }

    @SubscribeEvent
    public void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        MinecraftServer server = event.player.getServer();
        if (server != null) FrozenMobCache.releaseAll(server, event.player.getUniqueID());
        RewindPositionCache.clearPlayer(event.player.getUniqueID());
    }

    /** A frozen mob whose cache got lost (restart, unloaded chunk) would stand still forever. */
    @SubscribeEvent
    public void onEntityJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityLiving)) return;
        EntityLiving mob = (EntityLiving) event.getEntity();
        if (!mob.getTags().contains(FrozenMobCache.PERSIST_TAG)) return;
        if (FrozenMobCache.isFrozen(mob.getUniqueID())) return;
        mob.setNoAI(false);
        mob.removeTag(FrozenMobCache.PERSIST_TAG);
    }

    // ---- Totem Apple: cancels a death --------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerTotemDeath(LivingDeathEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        if (!player.isPotionActive(ModRegistries.TOTEM_PROTECTION.get())) return;
        event.setCanceled(true);
        player.removePotionEffect(ModRegistries.TOTEM_PROTECTION.get());
        player.setHealth(1.0f);
        Amber.removeOtherEffects(player);
        player.addPotionEffect(new PotionEffect(MobEffects.REGENERATION, 20 * 45, 1));
        player.addPotionEffect(new PotionEffect(MobEffects.FIRE_RESISTANCE, 20 * 40, 0));
        player.addPotionEffect(new PotionEffect(MobEffects.ABSORPTION, 20 * 15, 3));
        player.world.setEntityState(player, (byte) 35);
        player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.totem_apple_triggered"), true);
    }

    // ---- Amber Apple ---------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDamage(LivingDamageEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) Amber.hurt((EntityPlayerMP) event.getEntityLiving());
    }

    /** Last: nothing has stopped the death. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerDies(LivingDeathEvent event) {
        if (event.getEntityLiving() instanceof EntityPlayerMP) Amber.dying((EntityPlayerMP) event.getEntityLiving());
    }

    /** First: grave mods and others only get what the amber does not take. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerDrops(PlayerDropsEvent event) {
        if (event.getEntityPlayer() instanceof EntityPlayerMP) Amber.preserve((EntityPlayerMP) event.getEntityPlayer(), event.getDrops());
    }

    /** Arrows fly through the amber. */
    @SubscribeEvent
    public void onProjectile(ProjectileImpactEvent event) {
        if (event.getRayTraceResult() != null && event.getRayTraceResult().entityHit instanceof AmberEntity) event.setCanceled(true);
    }

    // ---- Sponge Apple and Magma Apple ----------------------------------------------------------

    /** The depth of the sea does not count for the fall. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onFall(LivingFallEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        if (!AirBubble.hasBubble(player)) return;
        AirBubble.limitFall(player);
        event.setDistance(Math.min(event.getDistance(), player.fallDistance));
    }

    /** A plant that breaks by itself next to an air bubble. An explosion has a lower chance, a player is the harvester. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlantBreaks(BlockEvent.HarvestDropsEvent event) {
        if (event.getHarvester() != null || event.getDropChance() < 1) return;
        if (AirBubble.savePlant(event.getWorld(), event.getPos(), event.getState())) event.getDrops().clear();
    }

    @SubscribeEvent
    public void onChunkSave(ChunkDataEvent.Save event) {
        AirBubble.onChunkSaved(event.getWorld(), event.getChunk().getPos());
    }

    /** On both sides: lava carries players with the Magma Apple's effect. */
    @SubscribeEvent
    public void onCollisionBoxes(GetCollisionBoxesEvent event) {
        if (event.getCollisionBoxesList() != null) {
            CooledLavaBlock.addFloor(event.getWorld(), event.getEntity(), event.getAabb(), event.getCollisionBoxesList());
        }
    }

    // ---- Lifesteal and the Ghast advancement ---------------------------------------------------

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        EntityLivingBase dying = event.getEntityLiving();
        if (dying.world.isRemote) return;
        if (dying instanceof EntityDragon) LootRolls.dropFromDragon(dying);

        if (dying instanceof EntityGhast && event.getSource().getImmediateSource() instanceof TntAppleEntity) {
            Entity owner = ((TntAppleEntity) event.getSource().getImmediateSource()).getThrower();
            if (owner instanceof EntityPlayerMP) Advancements.grant((EntityPlayerMP) owner, "tnt_apple_ghast");
        }

        if (!(dying.world instanceof WorldServer) || dying instanceof EntityPlayer) return;
        WorldServer level = (WorldServer) dying.world;
        EntityPlayerMP recipient = null;
        Entity attacker = event.getSource().getTrueSource();
        if (attacker instanceof EntityPlayerMP && ((EntityPlayerMP) attacker).isPotionActive(ModRegistries.LIFESTEAL.get())) {
            recipient = (EntityPlayerMP) attacker;
        }
        if (recipient == null) {
            double best = Double.MAX_VALUE;
            for (EntityPlayer p : level.playerEntities) {
                double dist = p.getDistanceSq(dying);
                if (p instanceof EntityPlayerMP && dist <= 32.0 * 32.0 && dist < best && p.isPotionActive(ModRegistries.LIFESTEAL.get())) {
                    recipient = (EntityPlayerMP) p;
                    best = dist;
                }
            }
        }
        if (recipient == null) return;
        recipient.heal(2.0f);
        recipient.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.lifesteal_heal"), true);
        level.playSound(null, recipient.posX, recipient.posY, recipient.posZ, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.8f, 0.4f);
        level.spawnParticle(EnumParticleTypes.REDSTONE, recipient.posX, recipient.posY + 1.0, recipient.posZ, 14, 0.5, 0.9, 0.5, 0.04);
        level.spawnParticle(EnumParticleTypes.HEART, recipient.posX, recipient.posY + 2.1, recipient.posZ, 4, 0.4, 0.15, 0.4, 0.0);
    }

    // ---- Mob drops that need more than a loot table ------------------------------------------------

    private static void addDrop(LivingDropsEvent event, ItemStack stack) {
        EntityLivingBase e = event.getEntityLiving();
        EntityItem drop = new EntityItem(e.world, e.posX, e.posY, e.posZ, stack);
        drop.setDefaultPickupDelay();
        event.getDrops().add(drop);
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote) return;
        if (entity instanceof EntityWither) {
            if (RNG.nextDouble() < LootRolls.mobDropChance(0.5)) {
                addDrop(event, new ItemStack(ModRegistries.WITHER_APPLE.get()));
                addDrop(event, new ItemStack(ModRegistries.NETHER_STAR_APPLE.get()));
            }
        } else if (entity instanceof EntityEvoker) {
            // The Totem of Undying is replaced by a Totem Apple with a 30 % chance
            event.getDrops().removeIf(drop -> drop.getItem().getItem() == Items.TOTEM_OF_UNDYING);
            addDrop(event, RNG.nextDouble() < LootRolls.mobDropChance(0.3)
                ? new ItemStack(ModRegistries.TOTEM_APPLE.get()) : new ItemStack(Items.TOTEM_OF_UNDYING));
        } else if (entity instanceof EntityZombie && ((EntityZombie) entity).isChild()) {
            // Baby zombies: a Rotten Apple, 10 %
            if (RNG.nextDouble() < LootRolls.mobDropChance(0.1)) addDrop(event, new ItemStack(ModRegistries.ROTTEN_APPLE.get()));
        }
    }
}
