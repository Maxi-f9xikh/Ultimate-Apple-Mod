package de.maxi.ultimate_apple_mod.fabric.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import de.maxi.ultimate_apple_mod.fabric.FabricModClient;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Vanilla tells only one key binding about a click, and which one depends on the number of bindings.
 * The dragon breath shares the left mouse button with "attack" and reads the mouse itself
 * (see FabricClientHandler), so the other binding always comes first. Otherwise a player could not attack.
 */
@Mixin(KeyMapping.class)
public class KeyMappingMixin {

    @Shadow @Final private static Map<String, KeyMapping> ALL;
    @Shadow @Final private static Map<InputConstants.Key, KeyMapping> MAP;
    @Shadow private InputConstants.Key key;

    @Inject(method = "resetMapping", at = @At("TAIL"))
    private static void uam_leaveClickToOthers(CallbackInfo ci) {
        KeyMapping breath = FabricModClient.FIRE_DRAGON_BREATH_KEY;
        if (breath == null) return;
        InputConstants.Key shared = ((KeyMappingMixin) (Object) breath).key;
        if (MAP.get(shared) != breath) return;
        for (KeyMapping other : ALL.values()) {
            if (other != breath && ((KeyMappingMixin) (Object) other).key.equals(shared)) MAP.put(shared, other);
        }
    }
}
