package io.github.luneto10.machiavillager.client.config;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.minecraft.BridgeLifecycle;
import io.github.luneto10.machiavillager.minecraft.config.MachiavillagerConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

/**
 * The config screen, built with YACL. Only loaded when Mod Menu opens it, so the mod runs without YACL.
 * Saving writes the file; a changed setting is handed to the server thread, which clears the cached lines and tells
 * the backend.
 */
final class MachiavillagerConfigScreen {

    private MachiavillagerConfigScreen() {}

    static Screen create(Screen parent) {
        NpcLanguage languageBefore = MachiavillagerConfig.language();
        Profanity profanityBefore = MachiavillagerConfig.profanity();

        Option<NpcLanguage> language = Option.<NpcLanguage>createBuilder()
                .name(Component.translatable("machiavillager.config.npc_language"))
                .binding(NpcLanguage.ENGLISH, MachiavillagerConfig::language, MachiavillagerConfig::setLanguage)
                .controller(option -> EnumControllerBuilder.create(option)
                        .enumClass(NpcLanguage.class)
                        .formatValue(MachiavillagerConfigScreen::languageLabel))
                .build();

        Option<Profanity> profanity = Option.<Profanity>createBuilder()
                .name(Component.translatable("machiavillager.config.profanity"))
                .description(OptionDescription.of(Component.translatable("machiavillager.config.profanity.tooltip")))
                .binding(Profanity.MILD, MachiavillagerConfig::profanity, MachiavillagerConfig::setProfanity)
                .controller(option -> EnumControllerBuilder.create(option)
                        .enumClass(Profanity.class)
                        .formatValue(MachiavillagerConfigScreen::profanityLabel))
                .build();

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("machiavillager.config.title"))
                .category(ConfigCategory.createBuilder()
                        .name(Component.translatable("machiavillager.config.title"))
                        .option(language)
                        .option(profanity)
                        .build())
                .save(() -> saved(languageBefore, profanityBefore))
                .build()
                .generateScreen(parent);
    }

    private static void saved(NpcLanguage languageBefore, Profanity profanityBefore) {
        MachiavillagerConfig.save();
        NpcLanguage language = MachiavillagerConfig.language();
        Profanity profanity = MachiavillagerConfig.profanity();
        if (language == languageBefore && profanity == profanityBefore) {
            return;
        }
        // Only an integrated server runs in this JVM; a remote server reads its own config.
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server != null) {
            server.execute(() -> BridgeLifecycle.settingsChanged(language, profanity));
        }
    }

    private static Component languageLabel(NpcLanguage language) {
        return switch (language) {
            case ENGLISH -> Component.translatable("machiavillager.language.en");
            case PORTUGUESE_BR -> Component.translatable("machiavillager.language.pt_br");
        };
    }

    private static Component profanityLabel(Profanity profanity) {
        return switch (profanity) {
            case OFF -> Component.translatable("machiavillager.profanity.off");
            case MILD -> Component.translatable("machiavillager.profanity.mild");
            case FULL -> Component.translatable("machiavillager.profanity.full");
        };
    }
}
