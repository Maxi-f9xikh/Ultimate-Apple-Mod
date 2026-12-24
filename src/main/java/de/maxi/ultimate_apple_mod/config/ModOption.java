package de.maxi.ultimate_apple_mod.config;

import net.minecraft.client.resources.I18n;

/** All settings. Switches have the values on/off, the others a list of choices. */
public enum ModOption {
    NUCLEAR_APPLE("nuclearApple"),
    NUCLEAR_BEDROCK("nuclearAppleBreaksBedrock"),
    BLACK_HOLE("blackHole"),
    BLACK_HOLE_BLOCKS("blackHoleBlocks"),
    TNT_BLOCK_DAMAGE("tntAppleBreaksBlocks"),
    APPLE_DECAY("applesRot"),
    COPPER_OXIDATION("copperApplesOxidize"),
    BANANA_PEEL("bananaPeelsSlip"),
    START_BOOK("startWithShakeBook"),
    MIXER_SECONDS("mixerSeconds", 5, 1, 2, 3, 5, 8, 10, 15, 20),
    MIXER_ANIMATION("mixerAnimation"),
    MIXER_SOUND("mixerSound"),
    MOB_DROPS("mobDropPercent", 100, 0, 25, 50, 75, 100, 150, 200, 300),
    CHEST_LOOT("chestLootPercent", 100, 0, 25, 50, 75, 100, 150, 200, 300),
    /** Only counts for the own game: short messages above the hotbar about what an apple just did. */
    EFFECT_MESSAGES("effectMessages");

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

    public void set(int newValue) {
        value = isSwitch ? (newValue != 0 ? 1 : 0)
            : Math.max(choices[0], Math.min(choices[choices.length - 1], newValue));
    }

    /** The next choice, back to the first one after the last. */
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

    /** Client only. */
    public String title() {
        return I18n.format("config.ultimate_apple_mod." + key);
    }

    /** Client only. */
    public String description() {
        return I18n.format("config.ultimate_apple_mod." + key + ".info");
    }

    /** Client only. */
    public String valueText() {
        if (isSwitch) return I18n.format(isOn() ? "options.on" : "options.off");
        return this == MIXER_SECONDS ? value + " s" : value + " %";
    }
}
