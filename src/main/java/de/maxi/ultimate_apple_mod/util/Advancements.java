package de.maxi.ultimate_apple_mod.util;

import de.maxi.ultimate_apple_mod.ultimate_apple_mod;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;

/** Grants the advancements that no vanilla trigger can grant. */
public final class Advancements {
    public static void grant(EntityPlayerMP player, String name) {
        if (player.getServer() == null) return;
        Advancement advancement = player.getServer().getAdvancementManager()
            .getAdvancement(new ResourceLocation(ultimate_apple_mod.MOD_ID, name));
        if (advancement == null) return;
        AdvancementProgress progress = player.getAdvancements().getProgress(advancement);
        for (String criterion : progress.getRemaningCriteria()) {
            player.getAdvancements().grantCriterion(advancement, criterion);
        }
    }

    private Advancements() {}
}
