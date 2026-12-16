package de.maxi.ultimate_apple_mod.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import de.maxi.ultimate_apple_mod.config.ModConfigScreen;

/** Settings button in Mod Menu. Only loaded when the player has Mod Menu installed. */
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ModConfigScreen::new;
    }
}
