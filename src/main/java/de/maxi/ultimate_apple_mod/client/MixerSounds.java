package de.maxi.ultimate_apple_mod.client;

import de.maxi.ultimate_apple_mod.ModSounds;
import de.maxi.ultimate_apple_mod.block.MixerTileEntity;
import de.maxi.ultimate_apple_mod.config.ModOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.ITickableSound;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;

/** The hum of a running Mixer and the bell at the end. Every player plays them on their own. */
public final class MixerSounds {
    private static final SoundEvent MIXING = ModSounds.MIXING;
    private static final SoundEvent FINISHED = ModSounds.FINISHED;

    /** Hums until the Mixer stops. */
    public static void start(MixerTileEntity mixer) {
        if (ModOption.MIXER_SOUND.isOn()) Minecraft.getMinecraft().getSoundHandler().playSound(new Hum(mixer));
    }

    public static void finished(MixerTileEntity mixer) {
        if (!ModOption.MIXER_SOUND.isOn()) return;
        BlockPos pos = mixer.getPos();
        Minecraft.getMinecraft().getSoundHandler().playSound(new PositionedSoundRecord(FINISHED.getSoundName(),
            SoundCategory.BLOCKS, 1.0f, 1.2f, false, 0, ISound.AttenuationType.LINEAR,
            pos.getX() + 0.5f, pos.getY() + 0.5f, pos.getZ() + 0.5f));
    }

    private static final class Hum extends MovingSound {
        private final MixerTileEntity mixer;

        Hum(MixerTileEntity mixer) {
            super(MIXING, SoundCategory.BLOCKS);
            this.mixer = mixer;
            this.xPosF = mixer.getPos().getX() + 0.5f;
            this.yPosF = mixer.getPos().getY() + 0.5f;
            this.zPosF = mixer.getPos().getZ() + 0.5f;
            this.repeat = true;
            follow();
        }

        @Override
        public void update() {
            if (mixer.isInvalid() || !mixer.isMixing() || !ModOption.MIXER_SOUND.isOn()) donePlaying = true;
            else follow();
        }

        /** Louder and higher the faster the Mixer turns. */
        private void follow() {
            float speed = mixer.motion(0).speed();
            volume = 0.25f + 0.55f * speed;
            pitch = 0.60f + 0.28f * speed;
        }
    }

    private MixerSounds() {}
}
