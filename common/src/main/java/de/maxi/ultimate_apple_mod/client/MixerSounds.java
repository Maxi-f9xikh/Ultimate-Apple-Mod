package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.block.MixerBlockEntityBase;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** The hum of a running Mixer and the bell at the end. Every player plays them on their own. */
@Environment(EnvType.CLIENT)
public final class MixerSounds {

    private static final SoundEvent MIXING   = sound("block.mixer.mixing");
    private static final SoundEvent FINISHED = sound("block.mixer.finished");

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.tryParse("ultimate_apple_mod:" + name));
    }

    /** Hums until the Mixer stops. */
    public static void start(MixerBlockEntityBase mixer) {
        if (ModOption.MIXER_SOUND.isOn()) Minecraft.getInstance().getSoundManager().play(new Hum(mixer));
    }

    public static void finished(MixerBlockEntityBase mixer) {
        if (!ModOption.MIXER_SOUND.isOn()) return;
        BlockPos pos = mixer.getBlockPos();
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(FINISHED, SoundSource.BLOCKS,
            1.0f, 1.2f, SoundInstance.createUnseededRandom(), pos));
    }

    private static final class Hum extends AbstractTickableSoundInstance {

        private final MixerBlockEntityBase mixer;

        Hum(MixerBlockEntityBase mixer) {
            super(MIXING, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.mixer = mixer;
            this.x = mixer.getBlockPos().getX() + 0.5;
            this.y = mixer.getBlockPos().getY() + 0.5;
            this.z = mixer.getBlockPos().getZ() + 0.5;
            this.looping = true;
            follow();
        }

        @Override
        public void tick() {
            if (mixer.isRemoved() || !mixer.isMixing() || !ModOption.MIXER_SOUND.isOn()) stop();
            else follow();
        }

        /** Louder and higher the faster the Mixer turns. */
        private void follow() {
            float speed = mixer.motion(0).speed();
            volume = 0.25f + 0.55f * speed;
            pitch  = 0.60f + 0.28f * speed;
        }
    }

    private MixerSounds() {}
}
