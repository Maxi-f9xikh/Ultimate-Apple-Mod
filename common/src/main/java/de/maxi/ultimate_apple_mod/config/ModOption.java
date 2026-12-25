package de.maxi.ultimate_apple_mod.config;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Explosion;

/**
 * Every setting of the mod with its default and the values the settings screen
 * offers. Read a setting with {@link #isOn()} or {@link #get()}; the values are
 * loaded and saved by {@link ModConfig}.
 *
 * All settings but the three marked "own game" are used by the server. In singleplayer
 * that is the own game, on a dedicated server the file in the server's config folder counts.
 */
public enum ModOption {
    /** Off: the Nuclear Apple cannot be thrown. */
    NUCLEAR_APPLE("nuclearApple"),
    /** Off: bedrock and other unbreakable blocks survive the Nuclear Apple. */
    NUCLEAR_BEDROCK("nuclearAppleBreaksBedrock"),
    /** Off: the Black Hole Apple cannot be thrown. */
    BLACK_HOLE("blackHole"),
    /** Off: black holes only pull creatures and items, all blocks stay. */
    BLACK_HOLE_BLOCKS("blackHoleBlocks"),
    /** Off: TNT Apples and TNT shakes only hurt, they break no blocks. */
    TNT_BLOCK_DAMAGE("tntAppleBreaksBlocks"),
    /** Off: vanilla apples in the inventory do not rot. */
    APPLE_DECAY("applesRot"),
    /** Off: Copper Apples keep their stage. */
    COPPER_OXIDATION("copperApplesOxidize"),
    /** Off: banana peels are only decoration. */
    BANANA_PEEL("bananaPeelsSlip"),
    /** Off: players get no Shake Book when they join a world for the first time. */
    START_BOOK("startWithShakeBook"),
    /** How long the Mixer needs for one shake, in seconds. */
    MIXER_SECONDS("mixerSeconds", 5, 1, 2, 3, 5, 8, 10, 15, 20),
    /** Own game. Off: nothing moves in the Mixer, it stays still with an empty jar. */
    MIXER_ANIMATION("mixerAnimation"),
    /** Own game. Off: the Mixer makes no sound. */
    MIXER_SOUND("mixerSound"),
    /** Chance for apples dropped by mobs, in percent of the normal chance. */
    MOB_DROPS("mobDropPercent", 100, 0, 25, 50, 75, 100, 150, 200, 300),
    /** Chance for apples in structure chests, in percent of the normal chance. */
    CHEST_LOOT("chestLootPercent", 100, 0, 25, 50, 75, 100, 150, 200, 300),
    /** Own game. Off: no short messages like "+1 Lifesteal" above the hotbar, see EffectMessagesMixin. */
    EFFECT_MESSAGES("effectMessages");

    /** Name in the config file and in the translation keys. */
    public final String key;
    public final boolean isSwitch;
    private final int defaultValue;
    private final int[] choices;
    private volatile int value;

    ModOption(String key) {
        this.key = key;
        this.isSwitch = true;
        this.defaultValue = 1;
        this.choices = new int[] {1, 0};
        this.value = defaultValue;
    }

    ModOption(String key, int defaultValue, int... choices) {
        this.key = key;
        this.isSwitch = false;
        this.defaultValue = defaultValue;
        this.choices = choices;
        this.value = defaultValue;
    }

    public boolean isOn() { return value != 0; }
    public int get()      { return value; }
    public void reset()   { value = defaultValue; }

    /** Sets the value; numbers typed into the file are kept within the offered range. */
    public void set(int newValue) {
        value = isSwitch ? (newValue != 0 ? 1 : 0)
            : Math.max(choices[0], Math.min(choices[choices.length - 1], newValue));
    }

    /** Switches to the next offered value (the first one again after the last). */
    public void next() {
        if (isSwitch) {
            value = isOn() ? 0 : 1;
            return;
        }
        for (int choice : choices) {
            if (choice > value) {
                value = choice;
                return;
            }
        }
        value = choices[0];
    }

    /** How TNT Apples and TNT shakes treat blocks. */
    public static Explosion.BlockInteraction tntInteraction() {
        return TNT_BLOCK_DAMAGE.isOn() ? Explosion.BlockInteraction.BREAK : Explosion.BlockInteraction.NONE;
    }

    public Component title() {
        return new TranslatableComponent("config.ultimate_apple_mod." + key);
    }

    public Component description() {
        return new TranslatableComponent("config.ultimate_apple_mod." + key + ".info");
    }

    /** The current value as shown on the button. */
    public Component valueText() {
        if (isSwitch) return isOn() ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        return new TextComponent(this == MIXER_SECONDS ? value + " s" : value + " %");
    }
}
