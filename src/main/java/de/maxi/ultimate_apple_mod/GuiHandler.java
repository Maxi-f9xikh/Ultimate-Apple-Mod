package de.maxi.ultimate_apple_mod;

import de.maxi.ultimate_apple_mod.block.MixerBlock;
import de.maxi.ultimate_apple_mod.block.MixerContainer;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import javax.annotation.Nullable;

public class GuiHandler implements IGuiHandler {
    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != MixerBlock.GUI_ID) return null;
        TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
        return te instanceof MixerTileEntity ? new MixerContainer(player.inventory, (MixerTileEntity) te) : null;
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != MixerBlock.GUI_ID) return null;
        TileEntity te = world.getTileEntity(new BlockPos(x, y, z));
        return te instanceof MixerTileEntity ? de.maxi.ultimate_apple_mod.client.ClientScreens.mixer(player, (MixerTileEntity) te) : null;
    }
}
