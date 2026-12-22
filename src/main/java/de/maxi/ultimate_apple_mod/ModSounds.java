package de.maxi.ultimate_apple_mod;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

/** The sound events of the Mixer (see sounds.json). */
public final class ModSounds {
    public static final SoundEvent MIXING = sound("block.mixer.mixing");
    public static final SoundEvent FINISHED = sound("block.mixer.finished");

    private static SoundEvent sound(String name) {
        ResourceLocation id = new ResourceLocation(ultimate_apple_mod.MOD_ID, name);
        return new SoundEvent(id).setRegistryName(id);
    }

    private ModSounds() {}
}
