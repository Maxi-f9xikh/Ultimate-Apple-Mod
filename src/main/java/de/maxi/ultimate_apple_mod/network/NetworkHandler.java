package de.maxi.ultimate_apple_mod.network;

import de.maxi.ultimate_apple_mod.DragonChargesCache;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityDragonFireball;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class NetworkHandler {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(ultimate_apple_mod.MOD_ID);

    public static void register() {
        CHANNEL.registerMessage(FireDragonBreathHandler.class, FireDragonBreathPacket.class, 0, Side.SERVER);
    }

    /** Client to server: the player pressed the dragon breath key. */
    public static class FireDragonBreathPacket implements IMessage {
        @Override public void fromBytes(ByteBuf buf) {}
        @Override public void toBytes(ByteBuf buf) {}
    }

    public static class FireDragonBreathHandler implements IMessageHandler<FireDragonBreathPacket, IMessage> {
        @Override
        public IMessage onMessage(FireDragonBreathPacket message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    fire(player);
                }
            });
            return null;
        }
    }

    public static void fire(EntityPlayerMP player) {
        int charges = DragonChargesCache.getCharges(player.getUniqueID());
        if (charges <= 0) return;
        Vec3d look = player.getLookVec();
        EntityDragonFireball fireball = new EntityDragonFireball(player.world, player, look.x, look.y, look.z);
        fireball.setPosition(player.posX + look.x * 1.5, player.posY + player.getEyeHeight() - 0.1, player.posZ + look.z * 1.5);
        player.world.spawnEntity(fireball);
        int remaining = charges - 1;
        DragonChargesCache.setCharges(player.getUniqueID(), remaining);
        player.sendStatusMessage(new TextComponentTranslation("message.ultimate_apple_mod.dragon_breath_remaining", remaining), true);
    }

    private NetworkHandler() {}
}
