package de.maxi.ultimate_apple_mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import de.maxi.ultimate_apple_mod.ModRegistries;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.world.entity.player.Player;

/** Draws a player with the Curse of Rotten as small as its hitbox. */
@Environment(EnvType.CLIENT)
public final class RottenPlayer {

    /** Called before the player is drawn. The render state knows no effects, but the player's id. */
    public static void scale(PlayerRenderState state, PoseStack pose) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.level.getEntity(state.id) instanceof Player player
                && player.hasEffect(ModRegistries.CURSE_OF_ROTTEN.get())) {
            pose.scale(0.35f, 0.35f, 0.35f);
        }
    }

    private RottenPlayer() {}
}
