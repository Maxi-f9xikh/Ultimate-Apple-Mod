package de.maxi.ultimate_apple_mod.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Colour of one layer of the shake, named in {@code assets/ultimate_apple_mod/items/shake.json}. */
@Environment(EnvType.CLIENT)
public record ShakeTint(int layer) implements ItemTintSource {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "shake");
    public static final MapCodec<ShakeTint> CODEC =
        Codec.INT.fieldOf("layer").xmap(ShakeTint::new, ShakeTint::layer);

    @Override
    public int calculate(ItemStack shake, @Nullable ClientLevel level, @Nullable LivingEntity holder) {
        return ShakeColors.itemTint(shake, layer);
    }

    @Override
    public MapCodec<ShakeTint> type() {
        return CODEC;
    }
}
