package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerRecipes;
import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import de.maxi.ultimate_apple_mod.util.EffectText;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Made of nine different apples from {@link #INGREDIENTS}, whose potion effects it
 * gives all at once. Of the same effect only the strongest counts. What an apple does
 * besides potion effects (dragon breath, lifesteal, ...) is not passed on.
 *
 * The effects are stored in the stack's tag. A stack without them (creative tab,
 * /give) acts like one made of {@link #STANDARD}.
 */
public class RainbowAppleItem extends ItemFood {
    /** The apples that can go into a Rainbow Apple. */
    public static final List<String> INGREDIENTS = Arrays.asList(
        "diamond_apple", "netherite_apple", "emerald_apple", "lapislazuli_apple", "redstone_apple",
        "iron_apple", "copper_apple", "blaze_apple", "wither_apple", "dragon_apple",
        "nether_star_apple", "totem_apple", "longevity_apple", "prism_apple", "moon_apple");

    private static final List<String> STANDARD = Arrays.asList(
        "diamond_apple", "netherite_apple", "emerald_apple", "lapislazuli_apple", "dragon_apple",
        "nether_star_apple", "totem_apple", "longevity_apple", "prism_apple");

    private static final String EFFECTS = "effects";
    /** Resistance V (Nether Star Apple, 2 seconds) would make players invulnerable for minutes. */
    private static final int MAX_RESISTANCE = 2;

    private final boolean enchanted;
    private final int duration;

    public RainbowAppleItem(boolean enchanted) {
        super(10, 1.0f, false);
        UamItem.setup(this, enchanted ? "enchanted_rainbow_apple" : "rainbow_apple", 64);
        setAlwaysEdible();
        this.enchanted = enchanted;
        this.duration = 20 * 60 * (enchanted ? 8 : 3);
    }

    // -- Crafting ---------------------------------------------------------------

    public static boolean isIngredient(Item item) {
        ResourceLocation id = item.getRegistryName();
        return id != null && id.getNamespace().equals(ultimate_apple_mod.MOD_ID) && INGREDIENTS.contains(id.getPath());
    }

    /** Nine different ingredients in a 3x3 grid become a Rainbow Apple, anything else nothing. */
    public static ItemStack craft(List<ItemStack> grid) {
        if (grid.size() != 9) return ItemStack.EMPTY;
        List<Item> apples = new ArrayList<>();
        for (ItemStack stack : grid) {
            if (!isIngredient(stack.getItem()) || apples.contains(stack.getItem())) return ItemStack.EMPTY;
            apples.add(stack.getItem());
        }
        NBTTagList list = new NBTTagList();
        for (Map.Entry<String, Integer> entry : strongest(apples).entrySet()) {
            NBTTagCompound effect = new NBTTagCompound();
            effect.setString("id", entry.getKey());
            effect.setInteger("amplifier", entry.getValue());
            list.appendTag(effect);
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag(EFFECTS, list);
        ItemStack result = new ItemStack(ModRegistries.RAINBOW_APPLE.get());
        result.setTagCompound(tag);
        return result;
    }

    /** Rainbow Apple in the middle, an Enchanted Golden Apple on each side, corners empty. */
    public static ItemStack enchant(List<ItemStack> grid) {
        if (grid.size() != 9 || grid.get(4).getItem() != ModRegistries.RAINBOW_APPLE.get()) return ItemStack.EMPTY;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = grid.get(slot);
            boolean side = slot % 2 == 1;
            boolean golden = stack.getItem() == Items.GOLDEN_APPLE && stack.getMetadata() == 1;
            if (slot != 4 && (side ? !golden : !stack.isEmpty())) return ItemStack.EMPTY;
        }
        ItemStack result = new ItemStack(ModRegistries.ENCHANTED_RAINBOW_APPLE.get());
        NBTTagCompound tag = grid.get(4).getTagCompound();
        if (tag != null) result.setTagCompound(tag.copy());
        return result;
    }

    private static Item apple(String name) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(ultimate_apple_mod.MOD_ID, name));
    }

    // -- Effects ----------------------------------------------------------------

    /** Effect id -> highest amplifier, in alphabetical order so that equal apples stack. */
    private static Map<String, Integer> strongest(List<Item> apples) {
        Map<String, Integer> result = new TreeMap<>();
        for (Item apple : apples) {
            for (MixerRecipes.EffectData effect : MixerRecipes.getContribution(new ItemStack(apple)).get().effects()) {
                String id = effect.id().toString();
                int amplifier = id.equals("minecraft:resistance")
                    ? Math.min(effect.amplifier(), MAX_RESISTANCE) : effect.amplifier();
                result.merge(id, amplifier, Math::max);
            }
        }
        return result;
    }

    /** What eating this stack gives. */
    public List<MixerRecipes.EffectData> effects(ItemStack stack) {
        Map<String, Integer> found = new TreeMap<>();
        NBTTagCompound tag = stack.getTagCompound();
        if (tag != null && tag.hasKey(EFFECTS)) {
            NBTTagList list = tag.getTagList(EFFECTS, 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound effect = list.getCompoundTagAt(i);
                found.put(effect.getString("id"), effect.getInteger("amplifier"));
            }
        } else {
            List<Item> apples = new ArrayList<>();
            for (String name : STANDARD) apples.add(apple(name));
            found = strongest(apples);
        }
        List<MixerRecipes.EffectData> effects = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : found.entrySet()) {
            ResourceLocation id = new ResourceLocation(entry.getKey());
            if (ForgeRegistries.POTIONS.containsKey(id)) {
                effects.add(new MixerRecipes.EffectData(id, duration, entry.getValue()));
            }
        }
        return effects;
    }

    @Override
    protected void onFoodEaten(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return;
        for (MixerRecipes.EffectData effect : effects(stack)) {
            player.addPotionEffect(new PotionEffect(ForgeRegistries.POTIONS.getValue(effect.id()),
                effect.duration(), effect.amplifier()));
        }
    }

    // -- Look -------------------------------------------------------------------

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack) {
        return enchanted || super.hasEffect(stack);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        String key = "tooltip.ultimate_apple_mod.rainbow_apple.line";
        tooltip.add(UamItem.tr(TextFormatting.LIGHT_PURPLE, key + 1));
        if (!enchanted) {
            tooltip.add(UamItem.tr(TextFormatting.GRAY, key + 2));
            tooltip.add(UamItem.tr(TextFormatting.GRAY, key + 3));
        }
        tooltip.add(UamItem.tr(TextFormatting.GOLD, "tooltip.ultimate_apple_mod.shake.effects"));
        for (MixerRecipes.EffectData effect : effects(stack)) {
            tooltip.add(EffectText.line(ForgeRegistries.POTIONS.getValue(effect.id()), effect.amplifier(), effect.duration()));
        }
    }
}
