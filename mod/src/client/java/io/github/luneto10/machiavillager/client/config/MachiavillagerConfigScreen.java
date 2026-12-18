package io.github.luneto10.machiavillager.client.config;

import dev.isxander.yacl3.api.ButtonOption;
import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.EnumControllerBuilder;
import io.github.luneto10.machiavillager.client.settings.ServerSettingsState;
import io.github.luneto10.machiavillager.domain.language.NpcLanguage;
import io.github.luneto10.machiavillager.domain.language.Profanity;
import io.github.luneto10.machiavillager.minecraft.config.MachiavillagerConfig;
import io.github.luneto10.machiavillager.minecraft.settings.SettingsSyncPayload;
import io.github.luneto10.machiavillager.minecraft.settings.SettingsUpdatePayload;
import io.github.luneto10.machiavillager.minecraft.story.MemoryWipePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The config screen, built with YACL. Only loaded when Mod Menu opens it, so the mod runs without YACL.
 * On the title screen it edits the file, the default for new worlds. In a world it edits that world: an operator's
 * change goes to the server, and anyone else sees the values locked.
 */
final class MachiavillagerConfigScreen {

    private MachiavillagerConfigScreen() {}

    static Screen create(Screen parent) {
        boolean inWorld = Minecraft.getInstance().level != null;
        Draft draft = inWorld ? Draft.ofWorld() : Draft.ofConfig();
        boolean canEdit = !inWorld || ServerSettingsState.latest().map(SettingsSyncPayload::canEdit).orElse(false);
        NpcLanguage languageBefore = draft.language;
        Profanity profanityBefore = draft.profanity;

        Option<NpcLanguage> language = Option.<NpcLanguage>createBuilder()
                .name(Component.translatable("machiavillager.config.npc_language"))
                .description(OptionDescription.of(Component.translatable("machiavillager.config.scope")))
                .binding(NpcLanguage.ENGLISH, () -> draft.language, value -> draft.language = value)
                .controller(option -> EnumControllerBuilder.create(option)
                        .enumClass(NpcLanguage.class)
                        .formatValue(MachiavillagerConfigScreen::languageLabel))
                .available(canEdit)
                .build();

        Option<Profanity> profanity = Option.<Profanity>createBuilder()
                .name(Component.translatable("machiavillager.config.profanity"))
                .description(OptionDescription.of(
                        Component.translatable("machiavillager.config.profanity.tooltip"),
                        Component.translatable("machiavillager.config.scope")))
                .binding(Profanity.MILD, () -> draft.profanity, value -> draft.profanity = value)
                .controller(option -> EnumControllerBuilder.create(option)
                        .enumClass(Profanity.class)
                        .formatValue(MachiavillagerConfigScreen::profanityLabel))
                .available(canEdit)
                .build();

        // Only in a world, and only for someone who may change its settings: the wipe is refused on the server otherwise.
        ButtonOption eraseMemory = ButtonOption.createBuilder()
                .name(Component.translatable("machiavillager.config.memory_wipe"))
                .description(OptionDescription.of(Component.translatable("machiavillager.config.memory_wipe.tooltip")))
                .text(Component.translatable("machiavillager.config.memory_wipe.button"))
                .action((screen, button) -> Minecraft.getInstance().setScreenAndShow(new ConfirmScreen(
                        yes -> {
                            if (yes) {
                                ClientPlayNetworking.send(new MemoryWipePayload());
                            }
                            Minecraft.getInstance().setScreenAndShow(screen);
                        },
                        Component.translatable("machiavillager.config.memory_wipe.confirm_title"),
                        Component.translatable("machiavillager.config.memory_wipe.confirm_message"))))
                .build();

        ConfigCategory.Builder category = ConfigCategory.createBuilder()
                .name(Component.translatable("machiavillager.config.title"))
                .option(language)
                .option(profanity);
        if (inWorld && canEdit) {
            category.option(eraseMemory);
        }
        if (inWorld && !canEdit) {
            category.tooltip(Component.translatable("machiavillager.config.operators_only"));
        }

        return YetAnotherConfigLib.createBuilder()
                .title(Component.translatable("machiavillager.config.title"))
                .category(category.build())
                .save(() -> saved(inWorld, canEdit, draft, languageBefore, profanityBefore))
                .build()
                .generateScreen(parent);
    }

    private static void saved(
            boolean inWorld,
            boolean canEdit,
            Draft draft,
            NpcLanguage languageBefore,
            Profanity profanityBefore) {
        if (!inWorld) {
            MachiavillagerConfig.setLanguage(draft.language);
            MachiavillagerConfig.setProfanity(draft.profanity);
            MachiavillagerConfig.save();
            return;
        }
        boolean changed = draft.language != languageBefore || draft.profanity != profanityBefore;
        // The server applies it: an integrated server in this JVM takes the same path as a remote one.
        if (canEdit && changed) {
            ClientPlayNetworking.send(new SettingsUpdatePayload(draft.language.tag(), draft.profanity.wire()));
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

    /** The values the screen edits: the file's on the title screen, the joined world's in a world. */
    private static final class Draft {
        NpcLanguage language;
        Profanity profanity;

        private Draft(NpcLanguage language, Profanity profanity) {
            this.language = language;
            this.profanity = profanity;
        }

        static Draft ofConfig() {
            return new Draft(MachiavillagerConfig.language(), MachiavillagerConfig.profanity());
        }

        // Before the first sync arrives, the file's values are shown, and they are locked.
        static Draft ofWorld() {
            return ServerSettingsState.latest()
                    .map(sync -> new Draft(NpcLanguage.fromTag(sync.language()), Profanity.fromWire(sync.profanity())))
                    .orElseGet(Draft::ofConfig);
        }
    }
}
