package io.github.luneto10.machiavillager.client.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/** Mod Menu's entrypoint. Mod Menu loads it only when installed; the config button needs YACL too. */
public final class MachiavillagerModMenu implements ModMenuApi {
    private static final String YACL_ID = "yet_another_config_lib_v3";

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        // Without YACL there is no screen; returning null makes Mod Menu show no config button.
        if (!FabricLoader.getInstance().isModLoaded(YACL_ID)) {
            return null;
        }
        return MachiavillagerModMenu::openConfig;
    }

    private static Screen openConfig(Screen parent) {
        return MachiavillagerConfigScreen.create(parent);
    }
}
