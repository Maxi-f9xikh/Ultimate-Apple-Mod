package de.maxi.ultimate_apple_mod.client;

import com.mojang.serialization.MapCodec;
import de.maxi.ultimate_apple_mod.item.ShakeColors;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Chooses the model of a shake by its rainbow layers, named in {@code assets/ultimate_apple_mod/items/shake.json}. */
@Environment(EnvType.CLIENT)
public record ShakeRainbow() implements RangeSelectItemModelProperty {

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ultimate_apple_mod.MOD_ID, "rainbow");
    public static final MapCodec<ShakeRainbow> CODEC = MapCodec.unit(new ShakeRainbow());

    @Override
    public float get(ItemStack shake, @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed) {
        return ShakeColors.rainbowLayers(shake);
    }

    @Override
    public MapCodec<ShakeRainbow> type() {
        return CODEC;
    }
}
