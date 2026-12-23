package de.maxi.ultimate_apple_mod.item;

import de.maxi.ultimate_apple_mod.ModRegistries;
import de.maxi.ultimate_apple_mod.block.MixerRecipes;
import de.maxi.ultimate_apple_mod.util.EffectText;
import de.maxi.ultimate_apple_mod.util.NbtCompat;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Made of nine different apples from {@link #INGREDIENTS}, whose potion effects it
 * gives all at once. Of the same effect only the strongest counts. What an apple does
 * besides potion effects (dragon breath, lifesteal, ...) is not passed on.
 *
 * The effects are stored in the stack's tag. A stack without them (creative tab,
 * /give) acts like one made of {@link #STANDARD}.
 */
public class RainbowAppleItem extends Item {

    /** The apples that can go into a Rainbow Apple. */
    public static final List<String> INGREDIENTS = List.of(
        "diamond_apple", "netherite_apple", "emerald_apple", "lapislazuli_apple", "redstone_apple",
        "iron_apple", "copper_apple", "blaze_apple", "wither_apple", "dragon_apple",
        "nether_star_apple", "totem_apple", "longevity_apple", "prism_apple", "moon_apple");

    private static final List<String> STANDARD = List.of(
        "diamond_apple", "netherite_apple", "emerald_apple", "lapislazuli_apple", "dragon_apple",
        "nether_star_apple", "totem_apple", "longevity_apple", "prism_apple");

    private static final String EFFECTS = "effects";

    /** Resistance V (Nether Star Apple, 2 seconds) would make players invulnerable for minutes. */
    private static final int MAX_RESISTANCE = 2;

    private final boolean enchanted;
    private final int duration;

    public RainbowAppleItem(ResourceLocation id, boolean enchanted) {
        super(new AppleProperties(id)
            .food(new AppleFood()
                .nutrition(10)
                .saturationModifier(1.0f)
                .alwaysEdible())
            .stacksTo(64));
        this.enchanted = enchanted;
        this.duration  = 20 * 60 * (enchanted ? 8 : 3);
    }

    // ── Crafting ─────────────────────────────────────────────────────────────

    public static boolean isIngredient(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals("ultimate_apple_mod") && INGREDIENTS.contains(id.getPath());
    }

    /** Nine different ingredients in a 3×3 grid become a Rainbow Apple, anything else nothing. */
    public static ItemStack craft(List<ItemStack> grid) {
        if (grid.size() != 9) return ItemStack.EMPTY;
        List<Item> apples = new ArrayList<>();
        for (ItemStack stack : grid) {
            if (!isIngredient(stack.getItem()) || apples.contains(stack.getItem())) return ItemStack.EMPTY;
            apples.add(stack.getItem());
        }
        ListTag list = new ListTag();
        strongest(apples).forEach((id, amplifier) -> {
            CompoundTag effect = new CompoundTag();
            effect.putString("id", id);
            effect.putInt("amplifier", amplifier);
            list.add(effect);
        });
        CompoundTag tag = new CompoundTag();
        tag.put(EFFECTS, list);
        ItemStack result = new ItemStack(ModRegistries.RAINBOW_APPLE.get());
        NbtCompat.setTag(result, tag);
        return result;
    }

    /** Rainbow Apple in the middle, an Enchanted Golden Apple on each side, corners empty. */
    public static ItemStack enchant(List<ItemStack> grid) {
        if (grid.size() != 9 || grid.get(4).getItem() != ModRegistries.RAINBOW_APPLE.get()) return ItemStack.EMPTY;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = grid.get(slot);
            boolean side = slot % 2 == 1;
            if (slot != 4 && (side ? stack.getItem() != Items.ENCHANTED_GOLDEN_APPLE : !stack.isEmpty())) {
                return ItemStack.EMPTY;
            }
        }
        ItemStack result = new ItemStack(ModRegistries.ENCHANTED_RAINBOW_APPLE.get());
        CompoundTag tag = NbtCompat.getTag(grid.get(4));
        if (tag != null) NbtCompat.setTag(result, tag);
        return result;
    }

    /**
     * What a recipe viewer shows in a slot of the grid. It goes through all stacks of a slot,
     * every slot starts with another apple, so the nine are different at any time.
     */
    public static List<ItemStack> shownIn(int slot, boolean enchanted) {
        if (enchanted) {
            return slot == 4 ? List.of(new ItemStack(ModRegistries.RAINBOW_APPLE.get()))
                : slot % 2 == 1 ? List.of(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE)) : List.of();
        }
        List<ItemStack> apples = new ArrayList<>();
        for (int i = 0; i < INGREDIENTS.size(); i++) {
            apples.add(new ItemStack(apple(INGREDIENTS.get((slot + i) % INGREDIENTS.size()))));
        }
        return apples;
    }

    private static Item apple(String name) {
        return BuiltInRegistries.ITEM.getValue(ResourceLocation.tryParse("ultimate_apple_mod:" + name));
    }

    // ── Effects ──────────────────────────────────────────────────────────────

    /** Effect id → highest amplifier, in alphabetical order so that equal apples stack. */
    private static Map<String, Integer> strongest(List<Item> apples) {
        Map<String, Integer> result = new TreeMap<>();
        for (Item apple : apples) {
            for (MixerRecipes.EffectData effect : MixerRecipes.getContribution(apple).orElseThrow().effects()) {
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
        CompoundTag tag = NbtCompat.getTag(stack);
        if (tag != null && tag.contains(EFFECTS)) {
            ListTag list = tag.getListOrEmpty(EFFECTS);
            for (int i = 0; i < list.size(); i++) {
                CompoundTag effect = list.getCompoundOrEmpty(i);
                found.put(effect.getStringOr("id", ""), effect.getIntOr("amplifier", 0));
            }
        } else {
            List<Item> apples = new ArrayList<>();
            for (String name : STANDARD) apples.add(apple(name));
            found = strongest(apples);
        }

        List<MixerRecipes.EffectData> effects = new ArrayList<>();
        found.forEach((name, amplifier) -> {
            ResourceLocation id = ResourceLocation.tryParse(name);
            if (id != null && BuiltInRegistries.MOB_EFFECT.containsKey(id)) {
                effects.add(new MixerRecipes.EffectData(id, duration, amplifier));
            }
        });
        return effects;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        List<MixerRecipes.EffectData> effects = effects(stack);
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide()) {
            for (MixerRecipes.EffectData effect : effects) {
                BuiltInRegistries.MOB_EFFECT.get(effect.id()).ifPresent(holder ->
                    entity.addEffect(new MobEffectInstance(holder, effect.duration(), effect.amplifier())));
            }
        }
        return result;
    }

    // ── Look ─────────────────────────────────────────────────────────────────

    @Override
    public boolean isFoil(ItemStack stack) {
        return enchanted || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> components, TooltipFlag flag) {
        String key = "tooltip.ultimate_apple_mod.rainbow_apple.line";
        components.accept(Component.translatable(key + 1).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (!enchanted) {
            components.accept(Component.translatable(key + 2).withStyle(ChatFormatting.GRAY));
            components.accept(Component.translatable(key + 3).withStyle(ChatFormatting.GRAY));
        }
        components.accept(Component.translatable("tooltip.ultimate_apple_mod.shake.effects")
            .withStyle(ChatFormatting.GOLD));
        for (MixerRecipes.EffectData effect : effects(stack)) {
            components.accept(EffectText.line(BuiltInRegistries.MOB_EFFECT.getValue(effect.id()),
                effect.amplifier(), effect.duration()));
        }
    }
}
