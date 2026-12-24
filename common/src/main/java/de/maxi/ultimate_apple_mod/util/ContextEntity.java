package de.maxi.ultimate_apple_mod.util;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** Whose collision is being asked for. Vanilla 1.16 does not remember it, see EntityContextMixin. */
public interface ContextEntity {

    @Nullable Entity uam_entity();
}
